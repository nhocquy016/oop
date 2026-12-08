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
        if (waveNumber < 1 || durationSeconds <= 0.0 || spawnIntervalSeconds <= 0.0 || maxAlive < 1) {
            throw new IllegalArgumentException("Tham so WaveConfig khong hop le cho wave " + waveNumber);
        }
        if (spawnPool == null || spawnPool.isEmpty()) {
            throw new IllegalArgumentException("spawnPool khong duoc rong");
        }
        this.waveNumber = waveNumber;
        this.durationSeconds = durationSeconds;
        this.spawnIntervalSeconds = spawnIntervalSeconds;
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

    // Lấy cấu hình mặc định cho từng wave (wave 1-3 thiết kế sẵn, từ wave 4 tự tăng độ khó và mỗi 3 wave ra 1 Boss)
    public static WaveConfig forWave(int wave) {
        int safeWave = Math.max(1, wave);
        List<SpawnEntry> pool = new ArrayList<>();

        if (safeWave == 1) {
            pool.add(new SpawnEntry(MonsterType.CHASER, 70));
            pool.add(new SpawnEntry(MonsterType.RUNNER, 30));
            return new WaveConfig(1, 25.0, 1.5, 12, null, pool);
        }

        if (safeWave == 2) {
            pool.add(new SpawnEntry(MonsterType.CHASER, 45));
            pool.add(new SpawnEntry(MonsterType.RUNNER, 35));
            pool.add(new SpawnEntry(MonsterType.TANK, 10));
            pool.add(new SpawnEntry(MonsterType.RANGED, 10));
            return new WaveConfig(2, 30.0, 1.2, 18, null, pool);
        }

        if (safeWave == 3) {
            pool.add(new SpawnEntry(MonsterType.CHASER, 30));
            pool.add(new SpawnEntry(MonsterType.RUNNER, 35));
            pool.add(new SpawnEntry(MonsterType.TANK, 15));
            pool.add(new SpawnEntry(MonsterType.RANGED, 20));
            return new WaveConfig(3, 35.0, 1.0, 24, MonsterType.FROST_BOSS, pool);
        }

        // Từ Wave 4 trở đi: tăng độ khó tuyến tính có giới hạn sàn để luôn chơi được
        int extra = safeWave - 3;
        double duration = 35.0 + Math.min(15.0, extra * 2.5);
        double interval = Math.max(0.45, 1.0 - extra * 0.08);
        int maxAlive = Math.min(60, 24 + extra * 5);
        MonsterType boss = (safeWave % 3 == 0) ? MonsterType.FROST_BOSS : null;

        pool.add(new SpawnEntry(MonsterType.CHASER, 25));
        pool.add(new SpawnEntry(MonsterType.RUNNER, 35));
        pool.add(new SpawnEntry(MonsterType.TANK, 20));
        pool.add(new SpawnEntry(MonsterType.RANGED, 20));
        return new WaveConfig(safeWave, duration, interval, maxAlive, boss, pool);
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
