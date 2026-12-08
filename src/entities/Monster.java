package entities;

import core.MonsterContext;
import data.MonsterStats;
import data.MonsterType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Lớp đại diện cho một con quái vật hoàn chỉnh trong Winter Survivors.
 *
 * <p><b>1. Tác dụng:</b>
 * Kết hợp dữ liệu chỉ số ({@link MonsterStats}), loại quái ({@link MonsterType}),
 * danh sách hiệu ứng bất lợi ({@link StatusEffect}), chiến lược di chuyển ({@link MovementStrategy})
 * và chiến lược tấn công ({@link AttackStrategy}) thành một thực thể sống có vòng đời đầy đủ:
 * nhận sát thương, chạy hiệu ứng, di chuyển, tấn công và báo thưởng khi chết.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Inheritance (Kế thừa):</b> {@code Monster extends Entity}, thừa hưởng toàn bộ
 *       tọa độ, hitbox hình tròn và hàm {@code intersects()}.</li>
 *   <li><b>Encapsulation (Đóng gói):</b> {@code hp} và {@code deathNotified} là {@code private}.
 *       Mọi sát thương đều đi qua {@link #takeDamage(double, MonsterContext)} để đảm bảo
 *       máu không âm và sự kiện chết {@code onMonsterKilled} chỉ bắn ra <b>đúng 1 lần</b>.</li>
 *   <li><b>Composition + Strategy Pattern:</b> Thay vì tạo 5 lớp con rời rạc cho từng hành vi,
 *       {@code Monster} giữ tham chiếu {@code moveStrategy} và {@code attackStrategy}, cho phép
 *       hoán đổi linh hoạt cả lúc khởi tạo lẫn khi đang chiến đấu (như Boss chuyển phase).</li>
 *   <li><b>Template Method Hook:</b> Phương thức {@link #onBeforeAct(double, MonsterContext)}
 *       để lớp con (như {@link BossMonster}) chèn thêm logic kiểm tra chuyển pha trước khi di chuyển/bắn.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn đổi hành vi của một con quái bất kỳ trong lúc chơi: gọi
 *       {@link #setMovementStrategy(MovementStrategy)} hoặc {@link #setAttackStrategy(AttackStrategy)}.</li>
 *   <li>Muốn tạo quái chuẩn thay vì tự gọi {@code new Monster(...)}: hãy dùng
 *       {@link MonsterFactory#create(MonsterType, double, double, int)}.</li>
 * </ul>
 */
public class Monster extends Entity {

    private final MonsterType type;
    private double hp;
    private final double maxHp;
    private double baseSpeed;
    private final double damage;
    private final double attackRange;
    private double attackCooldown;
    private final int scoreValue;
    private final int expValue;

    private MovementStrategy moveStrategy;
    private AttackStrategy attackStrategy;
    private final List<StatusEffect> effects;
    private boolean deathNotified;

    public Monster(
            MonsterType type,
            double x,
            double y,
            MonsterStats stats,
            MovementStrategy moveStrategy,
            AttackStrategy attackStrategy) {
        super(x, y, stats.getRadius());
        if (type == null) {
            throw new IllegalArgumentException("MonsterType khong duoc phep null");
        }
        this.type = type;
        this.maxHp = Math.max(1.0, stats.getMaxHp());
        this.hp = this.maxHp;
        this.baseSpeed = Math.max(0.0, stats.getSpeed());
        this.damage = Math.max(0.0, stats.getDamage());
        this.attackRange = Math.max(0.0, stats.getAttackRange());
        this.attackCooldown = Math.max(0.05, stats.getAttackCooldown());
        this.scoreValue = Math.max(0, stats.getScoreValue());
        this.expValue = Math.max(0, stats.getExpValue());
        this.moveStrategy = moveStrategy;
        this.attackStrategy = attackStrategy;
        this.effects = new ArrayList<>();
        this.deathNotified = false;
    }

    /**
     * Vòng đời cập nhật chuẩn của quái vật trong mỗi frame.
     *
     * <p>Thứ tự xử lý:
     * <ol>
     *   <li>Kiểm tra {@code dt <= 0} hoặc quái đã chết thì dừng sớm.</li>
     *   <li>Cập nhật các {@link StatusEffect} và gỡ bỏ hiệu ứng hết hạn bằng {@link Iterator}.</li>
     *   <li>Kiểm tra lại xem hiệu ứng rút máu (như {@link BurnEffect}) có vừa làm quái chết không.</li>
     *   <li>Gọi hook {@link #onBeforeAct(double, MonsterContext)} (để {@link BossMonster} kiểm tra phase).</li>
     *   <li>Thực hiện {@code moveStrategy.move(...)} nếu tốc độ hiệu dụng {@code > 0}.</li>
     *   <li>Thực hiện {@code attackStrategy.attack(...)}.</li>
     * </ol>
     */
    @Override
    public void update(double dt, MonsterContext ctx) {
        if (dt <= 0) {
            return;
        }
        if (!alive) {
            notifyDeathIfNeeded(ctx);
            return;
        }

        // Bước 2: Cập nhật và dọn dẹp các hiệu ứng trạng thái (dùng Iterator để xóa an toàn khi đang duyệt)
        Iterator<StatusEffect> iterator = effects.iterator();
        while (iterator.hasNext()) {
            StatusEffect effect = iterator.next();
            effect.updateEffect(this, dt, ctx);
            if (effect.isExpired()) {
                iterator.remove();
            }
            if (!alive) {
                break;
            }
        }

        // Bước 3: Nếu hiệu ứng Burn vừa kết liễu quái -> báo thưởng và dừng hành động
        if (!alive) {
            notifyDeathIfNeeded(ctx);
            return;
        }

        // Bước 4: Hook cho lớp con xử lý trước khi di chuyển & tấn công
        onBeforeAct(dt, ctx);

        // Bước 5: Di chuyển theo Strategy hiện tại
        if (moveStrategy != null && getEffectiveSpeed() > 0.0) {
            moveStrategy.move(this, dt, ctx);
        }

        // Bước 5.5: Tách va chạm (không cho đè lên quái khác, nhân vật hay địa hình)
        // Phải chạy TRƯỚC bước tấn công để tầm đánh luôn đo từ vị trí hợp lệ sau khi tách!
        resolveCollisions(ctx);

        // Bước 6: Tấn công theo Strategy hiện tại
        if (attackStrategy != null) {
            attackStrategy.attack(this, dt, ctx);
        }
    }

    /**
     * Giải quyết va chạm tức thời cho con quái này với:
     * (1) các quái vật khác, (2) hitbox nhân vật, và (3) địa hình/vật cản.
     *
     * <p><b>Tại sao giải quyết Địa hình (Obstacle) ở BƯỚC CUỐI CÙNG?</b>
     * Vì nếu tách tường trước rồi mới bị quái khác hoặc nhân vật đẩy ra, con quái có thể bị đẩy
     * ngược vào bên trong tường! Đặt {@code Obstacle} sau cùng đảm bảo địa hình luôn bất khả xâm phạm.
     *
     * @param ctx ngữ cảnh thế giới cung cấp danh sách quái, nhân vật và vật cản
     */
    public void resolveCollisions(MonsterContext ctx) {
        if (!alive || ctx == null) {
            return;
        }

        // 1. Tách khỏi các quái vật khác (Monster vs Monster)
        Iterable<Monster> allMonsters = ctx.getMonsters();
        if (allMonsters != null) {
            for (Monster other : allMonsters) {
                if (other != null && other != this && other.isAlive()) {
                    resolveOverlapWithEntity(other);
                }
            }
        }

        // 2. Tách khỏi hitbox Nhân vật (Monster vs Player)
        double targetRadius = ctx.getTargetRadius();
        if (targetRadius > 0.0) {
            resolveOverlapWithStaticCircle(ctx.getTargetX(), ctx.getTargetY(), targetRadius);
        }

        // 3. Tách khỏi Địa hình / Vật cản (Monster vs Terrain) — chạy cuối cùng để không bị đẩy lọt tường
        // Lặp 2 lượt để xử lý mượt trường hợp quái chạm góc giao giữa 2 bức tường cùng lúc
        Iterable<? extends Obstacle> obstacles = ctx.getObstacles();
        if (obstacles != null) {
            for (int pass = 0; pass < 2; pass++) {
                boolean moved = false;
                for (Obstacle obstacle : obstacles) {
                    if (obstacle != null && obstacle.resolveCollision(this)) {
                        moved = true;
                    }
                }
                if (!moved) {
                    break;
                }
            }
        }
    }

    /**
     * Hook dành cho lớp con (ví dụ {@link BossMonster}) ghi đè để thực hiện hành động
     * đặc biệt trước khi quái di chuyển và tấn công.
     */
    protected void onBeforeAct(double dt, MonsterContext ctx) {
        // Mặc định quái thường không làm gì thêm
    }

    /**
     * Trừ máu quái vật (phiên bản tiện lợi khi nơi gọi không cầm sẵn {@link MonsterContext}).
     * Nếu đòn này kết liễu quái, sự kiện chết vẫn sẽ được báo ở lần {@link #update(double, MonsterContext)} kế tiếp.
     */
    public void takeDamage(double amount) {
        takeDamage(amount, null);
    }

    /**
     * Trừ máu quái vật và thông báo ngay cho {@link MonsterContext} nếu quái vừa bị tiêu diệt.
     *
     * @param amount lượng sát thương nhận vào (bỏ qua nếu <= 0 hoặc quái đã chết)
     * @param ctx    cổng ngữ cảnh thế giới (có thể null)
     */
    public void takeDamage(double amount, MonsterContext ctx) {
        if (!alive || amount <= 0.0) {
            return;
        }
        this.hp = Math.max(0.0, this.hp - amount);
        if (this.hp <= 0.0) {
            this.alive = false;
            notifyDeathIfNeeded(ctx);
        }
    }

    /**
     * Đảm bảo {@code ctx.onMonsterKilled(...)} chỉ được gọi tối đa 1 lần duy nhất
     * cho mỗi con quái (tránh cộng trùng điểm/kills khi bị trúng nhiều đạn cùng lúc).
     */
    protected final void notifyDeathIfNeeded(MonsterContext ctx) {
        if (!alive && !deathNotified && ctx != null) {
            deathNotified = true;
            ctx.onMonsterKilled(this, scoreValue, expValue);
        }
    }

    /**
     * Gắn thêm một hiệu ứng trạng thái (ví dụ {@link SlowEffect}, {@link BurnEffect}) lên quái.
     */
    public void addStatusEffect(StatusEffect effect) {
        if (effect != null && alive && !effect.isExpired()) {
            effects.add(effect);
        }
    }

    /**
     * Kiểm tra quái có đang chịu một loại hiệu ứng nào đó hay không (phục vụ render hoặc AI).
     */
    public boolean hasEffect(Class<? extends StatusEffect> effectType) {
        if (effectType == null) {
            return false;
        }
        for (StatusEffect effect : effects) {
            if (!effect.isExpired() && effectType.isInstance(effect)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return danh sách chỉ đọc (unmodifiable) các hiệu ứng đang gắn trên quái
     */
    public List<StatusEffect> getActiveEffects() {
        return Collections.unmodifiableList(effects);
    }

    /**
     * Tính tốc độ di chuyển thực tế sau khi tính đến các hiệu ứng làm chậm.
     *
     * <p><b>Logic:</b> Lấy hệ số làm chậm mạnh nhất (nhỏ nhất) trong số các hiệu ứng đang có
     * để tránh cộng dồn làm chậm âm hoặc vượt mức.
     *
     * @return tốc độ thực tế (pixel/giây)
     */
    public double getEffectiveSpeed() {
        double minMultiplier = 1.0;
        for (StatusEffect effect : effects) {
            if (!effect.isExpired()) {
                minMultiplier = Math.min(minMultiplier, effect.getSpeedMultiplier());
            }
        }
        return baseSpeed * Math.max(0.0, minMultiplier);
    }

    public MonsterType getType() {
        return type;
    }

    public double getHp() {
        return hp;
    }

    public double getMaxHp() {
        return maxHp;
    }

    /**
     * @return tỉ lệ máu hiện tại trong khoảng {@code [0.0, 1.0]}
     */
    public double getHpRatio() {
        return hp / maxHp;
    }

    public double getBaseSpeed() {
        return baseSpeed;
    }

    public void setBaseSpeed(double baseSpeed) {
        this.baseSpeed = Math.max(0.0, baseSpeed);
    }

    public double getDamage() {
        return damage;
    }

    public double getAttackRange() {
        return attackRange;
    }

    public double getAttackCooldown() {
        return attackCooldown;
    }

    public void setAttackCooldown(double attackCooldown) {
        this.attackCooldown = Math.max(0.05, attackCooldown);
    }

    public int getScoreValue() {
        return scoreValue;
    }

    public int getExpValue() {
        return expValue;
    }

    public MovementStrategy getMovementStrategy() {
        return moveStrategy;
    }

    public void setMovementStrategy(MovementStrategy moveStrategy) {
        this.moveStrategy = moveStrategy;
    }

    public AttackStrategy getAttackStrategy() {
        return attackStrategy;
    }

    public void setAttackStrategy(AttackStrategy attackStrategy) {
        this.attackStrategy = attackStrategy;
    }
}
