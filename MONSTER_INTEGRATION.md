# Hướng dẫn tích hợp Module Quái vật & Wave Spawner vào Game nhóm

Tài liệu này dùng để gửi cho các thành viên phụ trách **Core/GameState**, **Map/World**, **Player/Weapons/Pickups** và **UI** khi họp ghép code theo quy ước chung của nhóm.

> **Nguyên tắc thiết kế:** Toàn bộ phần Quái vật + Wave Spawner (`src/data`, `src/entities`, `src/systems`) chỉ giao tiếp ra ngoài qua interface `core.MonsterContext` và `entities.Obstacle`, **không phụ thuộc vào class cụ thể của các bạn khác**.

---

## 1. Sơ đồ kết nối theo Interface tối thiểu của nhóm

```mermaid
flowchart LR
    UI["Team UI: GameUI (MENU, LEVEL_UP, GAME_OVER)"] -->|"start / levelUp / reset"| CORE["Team Core: GameState (PLAYING) + Loop"]
    CORE -->|"reset(): enemies.clear() + waveSpawner.reset()"| WAVE["Phan cua ban: WaveSpawner + WaveConfig"]
    WAVE -->|"sinh enemies (Monster / BossMonster) theo elapsed_time"| LIST["enemies: List<Monster>"]
    WORLD["Team Map/Core: GameWorld implements MonsterContext"] <-->|"update(dt, ctx) + MonsterCollisionSystem.resolveAll(...)"| LIST
    PLAYER["Team Player/Weapons: x, y, radius, hp, damage_mult"] -->|"intersectsCircle & takeDamage(dmg, ctx)"| LIST
    LIST -->|"onMonsterKilled -> kills++, pickups (exp)"| WORLD
    CORE -->|"MonsterRenderer.render(g, m)"| LIST
```

---

## 2. Cách nối vào 4 đầu mối chung của nhóm

### A. Trạng thái game (`MENU`, `PLAYING`, `LEVEL_UP`, `GAME_OVER`) & Hàm `reset()`

- **Chỉ chạy Wave & Quái vật khi trạng thái là `PLAYING`!** Khi game đang ở `MENU`, `LEVEL_UP` (chọn nâng cấp ngẫu nhiên) hoặc `GAME_OVER`, **không gọi** `waveSpawner.updateAndAppend(...)` và `monster.update(...)` để quái đứng yên chờ người chơi chọn nâng cấp xong.
- **Khi bắt đầu lượt chơi mới (Reset roguelike sau `GAME_OVER`):**
  ```java
  public void resetGame() {
      elapsedTime = 0.0;
      kills = 0;
      enemies.clear();
      pendingSpawns.clear();
      projectiles.clear();
      pickups.clear();
      player.reset();
      waveSpawner.reset(); // Đưa về Wave 1, xóa bộ đếm thời gian & cờ Boss
  }
  ```

---

### B. Kết nối `GameWorld` với `WaveSpawner`, `Monster` và `MonsterCollisionSystem`

Bạn làm **Core/World** cho `GameWorld` `implements MonsterContext`, ánh xạ đúng các biến chung của nhân vật (`x`, `y`, `radius`, `hp`, `kills`, `elapsed_time`, `enemies`, `pickups`):

```java
import core.MonsterContext;
import data.MonsterType;
import entities.Monster;
import entities.MonsterFactory;
import entities.Obstacle;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import systems.MonsterCollisionSystem;
import systems.WaveSpawner;

public class GameWorld implements MonsterContext {

    private final WaveSpawner waveSpawner = new WaveSpawner();
    private final List<Monster> enemies = new ArrayList<>();
    private final List<Monster> pendingSpawns = new ArrayList<>();
    private final List<Obstacle> obstacles = new ArrayList<>();

    private double elapsedTime = 0.0; // elapsed_time
    private int kills = 0;

    // Chỉ gọi trong Game Loop khi gameState == GameState.PLAYING
    public void updatePlaying(double dt) {
        elapsedTime += dt;

        // 1. WaveSpawner tự sinh quái theo elapsed_time (tránh đè Player và Obstacle)
        waveSpawner.updateAndAppend(dt, enemies, this);

        // 2. Cập nhật từng con quái (AI A*, hiệu ứng Slow/Burn, tấn công)
        for (Monster m : enemies) {
            m.update(dt, this);
        }

        // 3. Thêm đệ tử Boss vừa triệu hồi (nếu có) sau khi duyệt xong vòng lặp
        if (!pendingSpawns.isEmpty()) {
            enemies.addAll(pendingSpawns);
            pendingSpawns.clear();
        }

        // 4. Dọn quái đã chết
        Iterator<Monster> it = enemies.iterator();
        while (it.hasNext()) {
            if (!it.next().isAlive()) {
                it.remove();
            }
        }

        // 5. Tách va chạm đa lượt: Quái-Quái, Quái-Player, Quái-Địa hình và Biên bản đồ
        MonsterCollisionSystem.resolveAll(
                enemies, this,
                getWorldMinX(), getWorldMinY(),
                getWorldMaxX(), getWorldMaxY()
        );
    }

    @Override
    public double getTargetX() { return player.getX(); }

    @Override
    public double getTargetY() { return player.getY(); }

    @Override
    public double getTargetRadius() { return player.getRadius(); }

    @Override
    public Iterable<Monster> getMonsters() { return enemies; }

    @Override
    public Iterable<? extends Obstacle> getObstacles() { return obstacles; }

    @Override
    public double getWorldMinX() { return 0.0; }

    @Override
    public double getWorldMinY() { return 0.0; }

    @Override
    public double getWorldMaxX() { return mapWidth; }

    @Override
    public double getWorldMaxY() { return mapHeight; }

    @Override
    public void dealMeleeDamage(double damage) {
        player.takeDamage(damage); // Trừ vào hp của nhân vật
    }

    @Override
    public void spawnProjectile(double x, double y, double vx, double vy, double damage, double radius) {
        // Thêm vào danh sách projectiles chung (đạn thuộc phe quái)
        projectiles.add(new Projectile(false, x, y, vx, vy, damage, radius));
    }

    @Override
    public void summonMinion(MonsterType type, double x, double y) {
        pendingSpawns.add(MonsterFactory.create(type, x, y, waveSpawner.getCurrentWave()));
    }

    @Override
    public void onMonsterKilled(Monster monster, int scoreValue, int expValue) {
        this.kills++;
        // Rơi ngọc EXP vào danh sách pickups chung tại (monster.getX(), monster.getY())
        pickups.add(new ExpPickup(monster.getX(), monster.getY(), expValue));
    }
}
```

---

### C. Bộ phận Player / Vũ khí / Pickups (`src/entities`, `src/systems`)

- Đạn hoặc đòn đánh của Player (đã nhân với `damage_mult`) kiểm tra va chạm với `enemies`:
  ```java
  double finalDamage = baseWeaponDamage * player.getDamageMult();
  if (enemy.isAlive() && enemy.intersectsCircle(bullet.getX(), bullet.getY(), bullet.getRadius())) {
      enemy.takeDamage(finalDamage, worldContext);
      // Nếu vũ khí có hiệu ứng băng / lửa:
      // enemy.addStatusEffect(new SlowEffect(0.5, 2.5));
      // enemy.addStatusEffect(new BurnEffect(10.0, 3.0));
  }
  ```
- Khi Player nhặt pickup trong `pickup_range`, cộng `exp`; nếu `exp >= next_level_exp` thì tăng `level` và chuyển trạng thái game sang `LEVEL_UP`.

---

### D. Bộ phận Hiển thị & Quy trình Git nhóm

1. **Vẽ quái vật (`MonsterRenderer`):**
   - Trong `paintComponent`: duyệt `enemies` và gọi `monsterRenderer.render(g2d, enemy)`.
   - Khi có ảnh pixel art đặt vào `assets/sprites/` (`chaser.png`, `runner.png`, `tank.png`, `ranged.png`, `frost_boss.png`), `MonsterRenderer` tự động nạp ảnh thay cho hình tròn fallback.
2. **Hiển thị HUD & `GAME_OVER`:**
   - Lấy trực tiếp `waveSpawner.getCurrentWave()`, `elapsedTime` (`elapsed_time`), `kills` để hiển thị trên HUD và truyền vào màn hình `GAME_OVER`.
3. **Quy tắc Git nhóm (từ mục 1 của tài liệu nhóm):**
   - `main`: bản ổn định đã kiểm thử.
   - `dev`: nhánh tích hợp code của cả nhóm.
   - Mỗi thành viên làm trên nhánh riêng dạng `feat/...`, pull `dev` mới nhất về trước khi push và gộp qua Pull Request có kiểm tra.

---

## 3. Chạy thử & Kiểm thử độc lập

- Kiểm thử tự động 18 kịch bản (`WaveSpawner`, `A*`, va chạm, `BossMonster`, hiệu ứng): chạy `test_monsters.bat`
- Demo tương tác Swing (có sẵn Auto-Wave `[A]`, phím `[W]` tua wave, phím `[P]` xem tia A\*, phím `[C]` sinh cụm trong hốc chữ U): chạy `demo_monsters.bat` (code mẫu tại `tests/monsters/MonsterSandboxDemo.java`)
