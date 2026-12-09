package data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

// Cấu hình cho 1 đợt quái (wave): thời gian kéo dài, nhịp sinh quái, giới hạn quái sống và tỉ lệ từng loại
public final class WaveConfig {

    // Một loại quái kèm trọng số xuất hiện trong wave (ví dụ Chaser 70, Runner 30 -> 70% / 30%)
    public static final class SpawnEntry {
        private final MonsterType type;
        private final int weight;

        public SpawnEntry(MonsterType type, int weight) {
            if (type == null || weight <= 0) {
                throw new IllegalArgumentException("SpawnEntry khong hop le: type=" + type + ", weight=" + weight);
            }
            this.type = type;
            this.weight = weight;
        }

        public MonsterType getType() {
            return type;
        }

        public int getWeight() {
            return weight;
        }
    }

    private final int waveNumber;
    private final double durationSeconds;
    private final double spawnIntervalSeconds;
    private final int spawnCount;
    private final int maxAlive;
    private final MonsterType bossType;
    private final List<SpawnEntry> spawnPool;
    private final int totalWeight;

    public WaveConfig(
            int waveNumber,
            double durationSeconds,
            double spawnIntervalSeconds,
            int maxAlive,
            MonsterType bossType,
            List<SpawnEntry> spawnPool) {
        this(waveNumber, durationSeconds, spawnIntervalSeconds, 1, maxAlive, bossType, spawnPool);
    }

    public WaveConfig(
            int waveNumber,
            double durationSeconds,
            double spawnIntervalSeconds,
            int spawnCount,
            int maxAlive,
            MonsterType bossType,
            List<SpawnEntry> spawnPool) {
        if (waveNumber < 1 || durationSeconds <= 0.0 || spawnIntervalSeconds <= 0.0
                || spawnCount < 1 || maxAlive < 1) {
            throw new IllegalArgumentException("Tham so WaveConfig khong hop le cho wave " + waveNumber);
        }
        if (spawnPool == null || spawnPool.isEmpty()) {
            throw new IllegalArgumentException("spawnPool khong duoc rong");
        }
        this.waveNumber = waveNumber;
        this.durationSeconds = durationSeconds;
        this.spawnIntervalSeconds = spawnIntervalSeconds;
        this.spawnCount = spawnCount;
        this.maxAlive = maxAlive;
        this.bossType = bossType;
        this.spawnPool = Collections.unmodifiableList(new ArrayList<>(spawnPool));

        int sum = 0;
        for (SpawnEntry entry : this.spawnPool) {
            sum += entry.getWeight();
        }
        this.totalWeight = sum;
    }

    // Chọn ngẫu nhiên 1 loại quái dựa theo bảng trọng số của wave
    public MonsterType pickRandomType(Random random) {
        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (SpawnEntry entry : spawnPool) {
            cumulative += entry.getWeight();
            if (roll < cumulative) {
                return entry.getType();
            }
        }
        return spawnPool.get(spawnPool.size() - 1).getType();
    }

    // Lấy cấu hình mặc định cho từng wave — đồng bộ hoàn toàn theo src/data/waves.csv (0s, 45s, 100s, 175s, 260s)
    public static WaveConfig forWave(int wave) {
        int safeWave = Math.max(1, wave);
        List<SpawnEntry> pool = new ArrayList<>();

        if (safeWave == 1) {
            // Wave 1 (0s -> 45s): 100% Frost Walker
            pool.add(new SpawnEntry(MonsterType.CHASER, 100));
            return new WaveConfig(1, 45.0, 1.55, 1, 12, null, pool);
        }

        if (safeWave == 2) {
            // Wave 2 (45s -> 100s): thêm Ice Wolf (20%)
            pool.add(new SpawnEntry(MonsterType.CHASER, 80));
            pool.add(new SpawnEntry(MonsterType.RUNNER, 20));
            return new WaveConfig(2, 55.0, 1.40, 1, 18, null, pool);
        }

        if (safeWave == 3) {
            // Wave 3 (100s -> 175s): thêm Snow Golem (13%)
            pool.add(new SpawnEntry(MonsterType.CHASER, 65));
            pool.add(new SpawnEntry(MonsterType.RUNNER, 22));
            pool.add(new SpawnEntry(MonsterType.TANK, 13));
            return new WaveConfig(3, 75.0, 1.30, 1, 24, null, pool);
        }

        if (safeWave == 4) {
            // Wave 4 (175s -> 260s): thêm Ice Mage (10%), sinh 2 con mỗi nhịp
            pool.add(new SpawnEntry(MonsterType.CHASER, 53));
            pool.add(new SpawnEntry(MonsterType.RUNNER, 22));
            pool.add(new SpawnEntry(MonsterType.TANK, 15));
            pool.add(new SpawnEntry(MonsterType.RANGED, 10));
            return new WaveConfig(4, 85.0, 1.90, 2, 32, null, pool);
        }

        // Wave 5 trở đi (từ 260s tới hết lượt): thêm Winter Lord (1 lần mỗi lượt), giữ nguyên nhịp Wave 5
        pool.add(new SpawnEntry(MonsterType.CHASER, 46));
        pool.add(new SpawnEntry(MonsterType.RUNNER, 22));
        pool.add(new SpawnEntry(MonsterType.TANK, 17));
        pool.add(new SpawnEntry(MonsterType.RANGED, 15));
        return new WaveConfig(5, 60.0, 1.55, 2, 40, MonsterType.FROST_BOSS, pool);
    }

    public int getWaveNumber() {
        return waveNumber;
    }

    public double getDurationSeconds() {
        return durationSeconds;
    }

    public double getSpawnIntervalSeconds() {
        return spawnIntervalSeconds;
    }

    public int getSpawnCount() {
        return spawnCount;
    }

    public int getMaxAlive() {
        return maxAlive;
    }

    public MonsterType getBossType() {
        return bossType;
    }

    public List<SpawnEntry> getSpawnPool() {
        return spawnPool;
    }
}
