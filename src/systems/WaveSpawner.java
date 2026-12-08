package systems;

import core.MonsterContext;
import core.Waypoint;
import data.MonsterStats;
import data.MonsterType;
import data.SpawnZone;
import data.WaveConfig;
import entities.GuardZoneMovement;
import entities.Monster;
import entities.MonsterFactory;
import entities.Obstacle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Hệ thống điều phối sinh quái vật theo đợt (Wave Spawner): theo dõi thời gian sinh tồn để
 * chuyển Wave theo {@link WaveConfig}, sinh quái định kỳ dưới ngưỡng {@code maxAlive},
 * sinh Boss đúng 1 lần mỗi Wave có Boss, hỗ trợ sinh quái số lượng cố định theo {@link SpawnZone},
 * chọn tọa độ an toàn tránh đè Player/vật cản và hỗ trợ {@link #reset()} khi bắt đầu lượt mới.
 */
public class WaveSpawner {

    private static final double MIN_SPAWN_DISTANCE = 220.0;
    private static final double MAX_SPAWN_DISTANCE = 380.0;
    private static final double PLAYER_SAFETY_BUFFER = 48.0;
    private static final int MAX_SPAWN_ATTEMPTS = 24;

    private final List<WaveConfig> customSchedule;
    private final List<SpawnZone> spawnZones;
    private final Set<Integer> triggeredZoneIndices = new HashSet<>();
    private final Random random;

    private int currentWave;
    private double waveElapsedTime;
    private double totalElapsedTime;
    private double spawnTimer;
    private boolean bossSpawnedForCurrentWave;
    private boolean continuousSpawningEnabled = true;

    /**
     * Constructor mặc định cho gameplay thật: dùng lịch {@link WaveConfig#forWave(int)}
     * và bộ sinh số ngẫu nhiên mới cho mỗi lượt chơi.
     */
    public WaveSpawner() {
        this(null, null, new Random());
    }

    /**
     * Constructor cho phép truyền lịch Wave tùy chỉnh và/hoặc {@link Random}.
     *
     * @param customSchedule danh sách Wave định nghĩa sẵn (truyền {@code null} để dùng mặc định)
     * @param random         bộ sinh số ngẫu nhiên
     */
    public WaveSpawner(List<WaveConfig> customSchedule, Random random) {
        this(customSchedule, null, random);
    }

    /**
     * Constructor đầy đủ hỗ trợ cả lịch Wave lẫn các khu vực sinh quái cố định ({@link SpawnZone}).
     *
     * @param customSchedule danh sách Wave định nghĩa sẵn (truyền {@code null} để dùng mặc định)
     * @param spawnZones     danh sách khu vực sinh quái cố định trên map (truyền {@code null} nếu không dùng)
     * @param random         bộ sinh số ngẫu nhiên
     */
    public WaveSpawner(List<WaveConfig> customSchedule, List<SpawnZone> spawnZones, Random random) {
        this.customSchedule = (customSchedule == null || customSchedule.isEmpty())
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(customSchedule));
        this.spawnZones = (spawnZones == null || spawnZones.isEmpty())
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(spawnZones));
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
        this.triggeredZoneIndices.clear();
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

        // 0. Sinh quái số lượng cố định cho từng khu vực (SpawnZone) đến lượt kích hoạt
        for (int i = 0; i < spawnZones.size(); i++) {
            if (!triggeredZoneIndices.contains(i)) {
                SpawnZone zone = spawnZones.get(i);
                if (zone.getTriggerWave() <= currentWave) {
                    triggeredZoneIndices.add(i);
                    spawned.addAll(spawnZone(zone, ctx));
                }
            }
        }

        // 1. Sinh Boss nếu Wave hiện tại có cấu hình Boss và chưa sinh
        if (continuousSpawningEnabled && config.getBossType() != null && !bossSpawnedForCurrentWave) {
            Monster boss = spawnMonster(config.getBossType(), ctx);
            spawned.add(boss);
            bossSpawnedForCurrentWave = true;
        }

        // 2. Sinh quái thường theo chu kỳ spawnIntervalSeconds (nếu chưa chạm ngưỡng maxAlive)
        if (continuousSpawningEnabled) {
            spawnTimer -= dt;
            if (spawnTimer <= 0.0) {
                int aliveCount = countAlive(currentEnemies) + spawned.size();
                if (aliveCount < config.getMaxAlive()) {
                    MonsterType chosen = config.pickRandomType(random);
                    spawned.add(spawnMonster(chosen, ctx));
                }
                spawnTimer = config.getSpawnIntervalSeconds();
            }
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
     * Sinh toàn bộ số lượng quái cố định thuộc một khu vực {@link SpawnZone} trên bản đồ
     * và gắn {@link GuardZoneMovement} để quái đứng canh cho đến khi nhân vật tới gần.
     *
     * @param zone khu vực sinh quái cần kích hoạt
     * @param ctx  ngữ cảnh thế giới
     * @return danh sách các quái vật đã đặt trong khu vực đó
     */
    public List<Monster> spawnZone(SpawnZone zone, MonsterContext ctx) {
        if (zone == null || ctx == null) {
            return Collections.emptyList();
        }

        List<Monster> zoneMonsters = new ArrayList<>();
        for (Map.Entry<MonsterType, Integer> entry : zone.getQuotas().entrySet()) {
            MonsterType type = entry.getKey();
            int count = entry.getValue();
            double radius = MonsterStats.defaultsFor(type).getRadius();

            for (int i = 0; i < count; i++) {
                Waypoint pos = findSafePositionInZone(zone, radius, ctx);
                Monster monster = MonsterFactory.create(type, pos.getX(), pos.getY(), currentWave);
                monster.setMovementStrategy(new GuardZoneMovement(
                        pos.getX(),
                        pos.getY(),
                        zone.getAggroRadius(),
                        zone.getLeashRadius(),
                        false,
                        monster.getMovementStrategy()
                ));
                zoneMonsters.add(monster);
            }
        }
        return zoneMonsters;
    }

    /**
     * Tìm tọa độ hợp lệ bên trong hình tròn khu vực {@code zone} (tránh đè tường và nhân vật).
     */
    public Waypoint findSafePositionInZone(SpawnZone zone, double monsterRadius, MonsterContext ctx) {
        boolean hasBounds = ctx.getWorldMaxX() > ctx.getWorldMinX() && ctx.getWorldMaxY() > ctx.getWorldMinY();
        double minX = ctx.getWorldMinX() + monsterRadius + 2.0;
        double maxX = ctx.getWorldMaxX() - monsterRadius - 2.0;
        double minY = ctx.getWorldMinY() + monsterRadius + 2.0;
        double maxY = ctx.getWorldMaxY() - monsterRadius - 2.0;

        double usableRadius = Math.max(0.0, zone.getZoneRadius() - monsterRadius);
        double minFromPlayer = ctx.getTargetRadius() + monsterRadius + 16.0;
        Iterable<? extends Obstacle> obstacles = ctx.getObstacles();

        double fallbackX = zone.getCenterX();
        double fallbackY = zone.getCenterY();
        if (hasBounds) {
            if (maxX >= minX) {
                fallbackX = Math.max(minX, Math.min(maxX, fallbackX));
            }
            if (maxY >= minY) {
                fallbackY = Math.max(minY, Math.min(maxY, fallbackY));
            }
        }

        for (int attempt = 0; attempt < MAX_SPAWN_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = Math.sqrt(random.nextDouble()) * usableRadius;
            double cx = zone.getCenterX() + Math.cos(angle) * dist;
            double cy = zone.getCenterY() + Math.sin(angle) * dist;

            if (hasBounds) {
                if (maxX >= minX) {
                    cx = Math.max(minX, Math.min(maxX, cx));
                }
                if (maxY >= minY) {
                    cy = Math.max(minY, Math.min(maxY, cy));
                }
            }

            if (Math.hypot(cx - ctx.getTargetX(), cy - ctx.getTargetY()) < minFromPlayer) {
                continue;
            }
            if (isClearOfObstacles(cx, cy, monsterRadius + 2.0, obstacles)) {
                return new Waypoint(cx, cy);
            }
        }
        return new Waypoint(fallbackX, fallbackY);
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

    public boolean isContinuousSpawningEnabled() {
        return continuousSpawningEnabled;
    }

    /**
     * Bật/tắt chế độ sinh quái liên tục theo chu kỳ (nếu đặt {@code false}, {@link WaveSpawner}
     * chỉ sinh quái theo các khu vực {@link SpawnZone} đã khai báo).
     */
    public void setContinuousSpawningEnabled(boolean continuousSpawningEnabled) {
        this.continuousSpawningEnabled = continuousSpawningEnabled;
    }
}
