package systems;

import core.MonsterContext;
import core.Waypoint;
import data.MonsterStats;
import data.MonsterType;
import data.WaveConfig;
import entities.Monster;
import entities.MonsterFactory;
import entities.Obstacle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Hệ thống điều phối sinh quái vật theo đợt (Wave Spawner) cho game sinh tồn roguelike.
 *
 * <p><b>1. Tác dụng:</b>
 * <ul>
 *   <li>Theo dõi tiến trình thời gian sinh tồn ({@code totalElapsedTime} / {@code waveElapsedTime})
 *       để tự động chuyển Wave theo lịch {@link WaveConfig}.</li>
 *   <li>Sinh quái định kỳ theo {@code spawnIntervalSeconds} mà không vượt quá giới hạn {@code maxAlive}.</li>
 *   <li>Sinh Boss đúng 1 lần khi bước vào Wave có Boss (ví dụ Wave 3, 6, 9...).</li>
 *   <li>Tìm vị trí sinh hợp lệ ngoài vòng tròn an toàn quanh Player, nằm trong biên bản đồ
 *       và <b>không đè vào tường/đá ({@link Obstacle})</b>.</li>
 *   <li>Cung cấp hàm {@link #reset()} để đưa toàn bộ tiến trình Wave về trạng thái ban đầu khi người chơi
 *       thua và bắt đầu lượt mới (roguelike — mỗi lượt sinh ngẫu nhiên khác nhau).</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Single Responsibility Principle (SRP):</b> {@code WaveSpawner} chỉ lo "khi nào sinh,
 *       sinh con gì, sinh ở đâu"; việc lắp ghép AI/chỉ số giao cho {@link MonsterFactory}, còn
 *       dữ liệu cấu hình Wave lấy từ {@link WaveConfig}.</li>
 *   <li><b>Dependency Inversion Principle (DIP):</b> Lấy vị trí Player, vật cản và biên bản đồ
 *       thông qua {@link MonsterContext}, nên hoạt động độc lập và test được ngay cả khi nhóm
 *       chưa code xong màn chơi thật.</li>
 *   <li><b>Dependency Injection:</b> Có constructor nhận {@link Random} giúp unit test truyền seed
 *       cố định để kiểm thử chắc chắn, còn game thật dùng {@code new Random()} để mỗi lượt chơi
 *       đều có vị trí và loại quái ngẫu nhiên khác biệt.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn đổi khoảng cách sinh quái quanh người chơi: chỉnh {@link #MIN_SPAWN_DISTANCE} và
 *       {@link #MAX_SPAWN_DISTANCE}.</li>
 *   <li>Trong Game Loop của nhóm (chỉ gọi khi trạng thái game là {@code PLAYING}, KHÔNG gọi khi
 *       {@code MENU}, {@code LEVEL_UP} hay {@code GAME_OVER}):
 *       gọi {@code waveSpawner.updateAndAppend(dt, enemies, worldContext)}.</li>
 * </ul>
 */
public class WaveSpawner {

    private static final double MIN_SPAWN_DISTANCE = 220.0;
    private static final double MAX_SPAWN_DISTANCE = 380.0;
    private static final double PLAYER_SAFETY_BUFFER = 48.0;
    private static final int MAX_SPAWN_ATTEMPTS = 24;

    private final List<WaveConfig> customSchedule;
    private final Random random;

    private int currentWave;
    private double waveElapsedTime;
    private double totalElapsedTime;
    private double spawnTimer;
    private boolean bossSpawnedForCurrentWave;

    /**
     * Constructor mặc định cho gameplay thật: dùng lịch {@link WaveConfig#forWave(int)}
     * và bộ sinh số ngẫu nhiên mới cho mỗi lượt chơi roguelike.
     */
    public WaveSpawner() {
        this(null, new Random());
    }

    /**
     * Constructor cho phép truyền lịch Wave tùy chỉnh và/hoặc {@link Random} có seed cố định để test.
     *
     * @param customSchedule danh sách Wave định nghĩa sẵn (truyền {@code null} để dùng mặc định)
     * @param random         bộ sinh số ngẫu nhiên
     */
    public WaveSpawner(List<WaveConfig> customSchedule, Random random) {
        this.customSchedule = (customSchedule == null || customSchedule.isEmpty())
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(customSchedule));
        this.random = (random != null) ? random : new Random();
        reset();
    }

    /**
     * Đặt lại toàn bộ bộ đếm Wave về Wave 1 (dùng khi bắt đầu lượt chơi mới sau {@code GAME_OVER}).
     */
    public final void reset() {
        this.currentWave = 1;
        this.waveElapsedTime = 0.0;
        this.totalElapsedTime = 0.0;
        this.spawnTimer = 0.0;
        this.bossSpawnedForCurrentWave = false;
    }

    /**
     * Cập nhật bộ đếm Wave/sinh quái và trả về danh sách các quái vật MỚI được sinh ra trong frame này.
     *
     * <p>Hàm này <b>không tự sửa</b> danh sách {@code currentEnemies} truyền vào — rất an toàn nếu
     * hệ thống bên ngoài muốn kiểm soát thời điểm thêm quái vào danh sách chung.
     *
     * @param dt             delta time của frame (giây)
     * @param currentEnemies danh sách quái hiện có trên sân (dùng đếm số quái còn sống so với {@code maxAlive})
     * @param ctx            ngữ cảnh thế giới ({@link MonsterContext})
     * @return danh sách các quái vật mới sinh trong frame (có thể rỗng)
     */
    public List<Monster> update(double dt, List<Monster> currentEnemies, MonsterContext ctx) {
        if (dt <= 0.0 || ctx == null) {
            return Collections.emptyList();
        }

        totalElapsedTime += dt;
        waveElapsedTime += dt;

        // Kiểm tra chuyển Wave theo mốc thời gian (dùng while phòng trường hợp dt lớn nhảy qua 1 wave)
        WaveConfig config = getCurrentWaveConfig();
        while (waveElapsedTime >= config.getDurationSeconds()) {
            waveElapsedTime -= config.getDurationSeconds();
            currentWave++;
            bossSpawnedForCurrentWave = false;
            config = getCurrentWaveConfig();
        }

        List<Monster> spawned = new ArrayList<>();

        // 1. Sinh Boss nếu Wave hiện tại có cấu hình Boss và chưa sinh
        if (config.getBossType() != null && !bossSpawnedForCurrentWave) {
            Monster boss = spawnMonster(config.getBossType(), ctx);
            spawned.add(boss);
            bossSpawnedForCurrentWave = true;
        }

        // 2. Sinh quái thường theo chu kỳ spawnIntervalSeconds (nếu chưa chạm ngưỡng maxAlive)
        spawnTimer -= dt;
        if (spawnTimer <= 0.0) {
            int aliveCount = countAlive(currentEnemies) + spawned.size();
            if (aliveCount < config.getMaxAlive()) {
                MonsterType chosen = config.pickRandomType(random);
                spawned.add(spawnMonster(chosen, ctx));
            }
            spawnTimer = config.getSpawnIntervalSeconds();
        }

        return spawned;
    }

    /**
     * Phiên bản tiện lợi: cập nhật WaveSpawner và tự động thêm luôn quái mới sinh vào {@code enemies}.
     *
     * @param dt      delta time (giây)
     * @param enemies danh sách quái dùng chung của màn chơi
     * @param ctx     ngữ cảnh thế giới
     * @return danh sách các quái mới được thêm vào trong frame này
     */
    public List<Monster> updateAndAppend(double dt, List<Monster> enemies, MonsterContext ctx) {
        List<Monster> spawned = update(dt, enemies, ctx);
        if (enemies != null && !spawned.isEmpty()) {
            enemies.addAll(spawned);
        }
        return spawned;
    }

    /**
     * Tạo một con quái thuộc loại {@code type} ở vị trí an toàn theo {@code currentWave}.
     */
    public Monster spawnMonster(MonsterType type, MonsterContext ctx) {
        double radius = MonsterStats.defaultsFor(type).getRadius();
        Waypoint pos = findSafeSpawnPosition(radius, ctx);
        return MonsterFactory.create(type, pos.getX(), pos.getY(), currentWave);
    }

    /**
     * Tìm một tọa độ sinh quái hợp lệ xung quanh Player:
     * <ul>
     *   <li>Cách tâm Player tối thiểu {@code targetRadius + monsterRadius + PLAYER_SAFETY_BUFFER}
     *       để quái không xuất hiện ngay trên đầu người chơi gây mất máu oan.</li>
     *   <li>Nằm gọn trong khung bản đồ {@code [worldMinX, worldMaxX] x [worldMinY, worldMaxY]} (nếu có).</li>
     *   <li>Không chồng lấn lên bất kỳ {@link Obstacle} nào trên bản đồ.</li>
     * </ul>
     */
    public Waypoint findSafeSpawnPosition(double monsterRadius, MonsterContext ctx) {
        double targetX = ctx.getTargetX();
        double targetY = ctx.getTargetY();
        double minSafeFromPlayer = ctx.getTargetRadius() + monsterRadius + PLAYER_SAFETY_BUFFER;

        boolean hasBounds = ctx.getWorldMaxX() > ctx.getWorldMinX() && ctx.getWorldMaxY() > ctx.getWorldMinY();
        double minX = ctx.getWorldMinX() + monsterRadius + 2.0;
        double maxX = ctx.getWorldMaxX() - monsterRadius - 2.0;
        double minY = ctx.getWorldMinY() + monsterRadius + 2.0;
        double maxY = ctx.getWorldMaxY() - monsterRadius - 2.0;

        Iterable<? extends Obstacle> obstacles = ctx.getObstacles();
        double fallbackX = targetX + Math.max(MIN_SPAWN_DISTANCE, minSafeFromPlayer);
        double fallbackY = targetY;

        for (int attempt = 0; attempt < MAX_SPAWN_ATTEMPTS; attempt++) {
            double cx;
            double cy;

            if (hasBounds && attempt >= MAX_SPAWN_ATTEMPTS / 2 && maxX > minX && maxY > minY) {
                // Nửa sau số lần thử: lấy ngẫu nhiên rải khắp bản đồ trong trường hợp rìa gần Player bị tường chắn
                cx = minX + random.nextDouble() * (maxX - minX);
                cy = minY + random.nextDouble() * (maxY - minY);
            } else {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double dist = Math.max(minSafeFromPlayer, MIN_SPAWN_DISTANCE)
                        + random.nextDouble() * (MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE);
                cx = targetX + Math.cos(angle) * dist;
                cy = targetY + Math.sin(angle) * dist;
            }

            if (hasBounds) {
                if (maxX >= minX) {
                    cx = Math.max(minX, Math.min(maxX, cx));
                }
                if (maxY >= minY) {
                    cy = Math.max(minY, Math.min(maxY, cy));
                }
            }

            if (attempt == 0) {
                fallbackX = cx;
                fallbackY = cy;
            }

            double distToPlayer = Math.hypot(cx - targetX, cy - targetY);
            if (distToPlayer < minSafeFromPlayer) {
                continue;
            }

            if (isClearOfObstacles(cx, cy, monsterRadius + 2.0, obstacles)) {
                return new Waypoint(cx, cy);
            }
        }

        return new Waypoint(fallbackX, fallbackY);
    }

    private static boolean isClearOfObstacles(
            double x,
            double y,
            double clearanceRadius,
            Iterable<? extends Obstacle> obstacles) {
        if (obstacles == null) {
            return true;
        }
        for (Obstacle obs : obstacles) {
            if (obs != null && obs.overlapsCircle(x, y, clearanceRadius)) {
                return false;
            }
        }
        return true;
    }

    private static int countAlive(List<Monster> enemies) {
        if (enemies == null || enemies.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Monster m : enemies) {
            if (m != null && m.isAlive()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Lấy cấu hình {@link WaveConfig} của Wave hiện tại.
     */
    public WaveConfig getCurrentWaveConfig() {
        if (!customSchedule.isEmpty()) {
            int idx = Math.min(currentWave - 1, customSchedule.size() - 1);
            return customSchedule.get(idx);
        }
        return WaveConfig.forWave(currentWave);
    }

    public int getCurrentWave() {
        return currentWave;
    }

    public double getWaveElapsedTime() {
        return waveElapsedTime;
    }

    public double getTotalElapsedTime() {
        return totalElapsedTime;
    }

    public double getTimeUntilNextWave() {
        return Math.max(0.0, getCurrentWaveConfig().getDurationSeconds() - waveElapsedTime);
    }

    public boolean isBossSpawnedForCurrentWave() {
        return bossSpawnedForCurrentWave;
    }
}
