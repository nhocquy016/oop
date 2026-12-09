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

// Bộ điều phối sinh quái theo wave (dựa vào thời gian sống sót), sinh Boss, sinh các bãi quái cố định (SpawnZone) và hỗ trợ reset khi chơi lại
public class WaveSpawner {

    private static final double MIN_SPAWN_DISTANCE = 220.0;
    private static final double MAX_SPAWN_DISTANCE = 380.0;
    private static final double PLAYER_SAFETY_BUFFER = 48.0;
    private static final int MAX_SPAWN_ATTEMPTS = 24;
    private static final int DEFAULT_FINAL_WAVE = 5;

    private final List<WaveConfig> customSchedule;
    private final List<SpawnZone> spawnZones;
    private final Set<Integer> triggeredZoneIndices = new HashSet<>();
    private final Random random;

    private int currentWave;
    private double waveElapsedTime;
    private double totalElapsedTime;
    private double spawnTimer;
    private boolean bossSpawnedForCurrentWave;
    private boolean bossSpawnedInRun;
    private boolean continuousSpawningEnabled = true;

    // Khởi tạo mặc định cho game chạy thật (dùng cấu hình wave sẵn và random mới mỗi lượt)
    public WaveSpawner() {
        this(null, null, new Random());
    }

    // Khởi tạo có thể truyền lịch wave riêng và Random (tiện cho việc viết test)
    public WaveSpawner(List<WaveConfig> customSchedule, Random random) {
        this(customSchedule, null, random);
    }

    // Khởi tạo đầy đủ cả lịch wave theo thời gian lẫn danh sách khu vực quái cố định trên map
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

    // Đưa toàn bộ wave, thời gian và các khu vực về lại Wave 1 khi bắt đầu lượt mới
    public final void reset() {
        this.currentWave = 1;
        this.waveElapsedTime = 0.0;
        this.totalElapsedTime = 0.0;
        this.spawnTimer = 0.0;
        this.bossSpawnedForCurrentWave = false;
        this.bossSpawnedInRun = false;
        this.triggeredZoneIndices.clear();
    }

    // Cập nhật tiến trình wave theo dt và trả về danh sách quái mới sinh trong frame này (không tự sửa currentEnemies)
    public List<Monster> update(double dt, List<Monster> currentEnemies, MonsterContext ctx) {
        if (dt <= 0.0 || ctx == null) {
            return Collections.emptyList();
        }

        totalElapsedTime += dt;
        waveElapsedTime += dt;

        // Kiểm tra chuyển Wave theo mốc thời gian (dùng schedule mặc định dừng ở Wave 5 theo waves.csv)
        WaveConfig config = getCurrentWaveConfig();
        if (customSchedule.isEmpty()) {
            while (currentWave < DEFAULT_FINAL_WAVE && waveElapsedTime >= config.getDurationSeconds()) {
                waveElapsedTime -= config.getDurationSeconds();
                currentWave++;
                bossSpawnedForCurrentWave = false;
                config = getCurrentWaveConfig();
            }
        } else {
            while (waveElapsedTime >= config.getDurationSeconds()) {
                waveElapsedTime -= config.getDurationSeconds();
                currentWave++;
                bossSpawnedForCurrentWave = false;
                config = getCurrentWaveConfig();
            }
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

        // 1. Ưu tiên dành 1 chỗ cho Boss nếu Wave hiện tại có Boss và chưa sinh trong lượt (hoặc trong wave với customSchedule)
        boolean bossEligible = continuousSpawningEnabled
                && config.getBossType() != null
                && (customSchedule.isEmpty() ? !bossSpawnedInRun : !bossSpawnedForCurrentWave);
        if (bossEligible) {
            int aliveWithSpawned = countAlive(currentEnemies) + spawned.size();
            if (aliveWithSpawned < config.getMaxAlive()) {
                Monster boss = spawnMonster(config.getBossType(), ctx);
                spawned.add(boss);
                bossSpawnedForCurrentWave = true;
                bossSpawnedInRun = true;
                bossEligible = false;
            }
        }

        // 2. Sinh quái thường theo chu kỳ spawnIntervalSeconds với số lượng spawnCount (nếu chưa chạm maxAlive)
        if (continuousSpawningEnabled) {
            spawnTimer -= dt;
            if (spawnTimer <= 0.0) {
                int maxRegularAllowed = config.getMaxAlive() - (bossEligible ? 1 : 0);
                int aliveWithSpawned = countAlive(currentEnemies) + spawned.size();
                int toSpawn = Math.min(config.getSpawnCount(), Math.max(0, maxRegularAllowed - aliveWithSpawned));
                for (int i = 0; i < toSpawn; i++) {
                    MonsterType chosen = config.pickRandomType(random);
                    spawned.add(spawnMonster(chosen, ctx));
                }
                spawnTimer = config.getSpawnIntervalSeconds();
            }
        }

        return spawned;
    }

    // Cập nhật wave và tự động thêm luôn quái mới sinh vào danh sách enemies
    public List<Monster> updateAndAppend(double dt, List<Monster> enemies, MonsterContext ctx) {
        List<Monster> spawned = update(dt, enemies, ctx);
        if (enemies != null && !spawned.isEmpty()) {
            enemies.addAll(spawned);
        }
        return spawned;
    }

    // Sinh 1 con quái ở vị trí an toàn quanh người chơi theo wave hiện tại
    public Monster spawnMonster(MonsterType type, MonsterContext ctx) {
        double radius = MonsterStats.defaultsFor(type).getRadius();
        Waypoint pos = findSafeSpawnPosition(radius, ctx);
        return MonsterFactory.create(type, pos.getX(), pos.getY(), currentWave);
    }

    // Sinh đúng số lượng quái cố định trong một khu vực SpawnZone và cho tụi nó đứng canh khu vực đó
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

    // Tìm 1 tọa độ trống bên trong vòng tròn khu vực zone (không đè tường và nhân vật)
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

    // Tìm tọa độ sinh quái xung quanh người chơi (cách đủ xa, nằm trong map và không đè lên vật cản)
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

    // Lấy cấu hình của Wave hiện tại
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
        if (customSchedule.isEmpty() && currentWave >= DEFAULT_FINAL_WAVE) {
            return 0.0;
        }
        return Math.max(0.0, getCurrentWaveConfig().getDurationSeconds() - waveElapsedTime);
    }

    public boolean isBossSpawnedForCurrentWave() {
        return bossSpawnedForCurrentWave;
    }

    public boolean isBossSpawnedInRun() {
        return bossSpawnedInRun;
    }

    public boolean isContinuousSpawningEnabled() {
        return continuousSpawningEnabled;
    }

    // Bật/tắt chế độ sinh quái liên tục theo thời gian (false = chỉ sinh quái ở các SpawnZone cố định)
    public void setContinuousSpawningEnabled(boolean continuousSpawningEnabled) {
        this.continuousSpawningEnabled = continuousSpawningEnabled;
    }
}
