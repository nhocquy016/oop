package data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Cấu hình bất biến (Immutable Data) cho một đợt quái (Wave) trong Winter Survivors.
 *
 * <p><b>1. Tác dụng:</b>
 * Quy định nhịp độ thử thách của từng Wave dựa trên thời gian sinh tồn ({@code elapsed_time}):
 * <ul>
 *   <li>Thời lượng của Wave ({@code durationSeconds}, ví dụ 25s–35s).</li>
 *   <li>Chu kỳ sinh quái ({@code spawnIntervalSeconds}) — Wave càng cao sinh càng nhanh.</li>
 *   <li>Số quái sống tối đa cùng lúc ({@code maxAlive}) — tránh tràn màn hình gây giật lag.</li>
 *   <li>Bảng tỉ lệ xuất hiện có trọng số ({@link SpawnEntry}) cho từng {@link MonsterType}.</li>
 *   <li>Boss xuất hiện trong Wave này ({@code bossType}, có thể {@code null} ở wave thường).</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Single Responsibility Principle (SRP):</b> Tách dữ liệu cân bằng Wave vào
 *       package {@code data}, tách biệt khỏi thuật toán điều phối sinh quái trong {@code systems.WaveSpawner}.</li>
 *   <li><b>Immutable Object:</b> Danh sách {@code spawnPool} được copy và bọc
 *       {@link Collections#unmodifiableList(List)} để không thể bị sửa ngầm lúc đang chạy.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn chỉnh độ khó từng Wave (thêm quái, đổi thời gian Wave, hoặc cho Boss ra ở Wave 2 thay vì Wave 3):
 *       chỉ cần sửa trong {@link #forWave(int)}.</li>
 * </ul>
 */
public final class WaveConfig {

    /**
     * Một mục trong bảng tỉ lệ sinh quái (loại quái + trọng số xuất hiện).
     * Ví dụ: Chaser trọng số 70 và Runner trọng số 30 nghĩa là tỉ lệ 70% / 30%.
     */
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

    /**
     * Chọn ngẫu nhiên một loại quái theo trọng số của Wave (Roulette Wheel Selection).
     *
     * <p><b>Logic toán học:</b> Quay một số nguyên {@code roll} trong {@code [0, totalWeight)},
     * sau đó cộng dồn trọng số từng mục; mục nào làm tổng vượt {@code roll} sẽ được chọn.
     *
     * @param random nguồn ngẫu nhiên (mỗi lượt chơi khác nhau tạo ra trình tự quái khác nhau)
     * @return loại quái được chọn
     */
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

    /**
     * Trả về cấu hình Wave mặc định cho số Wave bất kỳ ({@code 1, 2, 3, ...}).
     * Wave 1–3 được thiết kế tay để người chơi làm quen dần; từ Wave 4 trở đi tự động
     * tăng mật độ theo chế độ sinh tồn vô tận (Endless Roguelike), cứ mỗi 3 Wave có 1 Boss.
     *
     * @param wave số thứ tự Wave (\(\ge 1\))
     * @return cấu hình {@link WaveConfig} tương ứng
     */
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
