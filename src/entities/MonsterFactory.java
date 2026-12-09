package entities;

import data.MonsterStats;
import data.MonsterType;

// Chỗ tạo quái vật theo từng loại: lấy chỉ số theo wave và gắn sẵn cách di chuyển + cách đánh phù hợp
public final class MonsterFactory {

    private MonsterFactory() {
    }

    // Tạo 1 con quái tại (x, y) với sức mạnh đã tăng theo wave
    public static Monster create(MonsterType type, double x, double y, int wave) {
        if (type == null) {
            throw new IllegalArgumentException("MonsterType khong duoc phep null");
        }

        MonsterStats scaledStats = MonsterStats.defaultsFor(type).scaleForWave(wave);

        switch (type) {
            case CHASER:
            case RUNNER:
            case TANK:
                return new Monster(
                        type,
                        x,
                        y,
                        scaledStats,
                        new AStarChaseMovement(),
                        new MeleeAttack()
                );

            case RANGED:
                // Giữ cự ly trong tầm bắn 210px và bắn ember_bolt tốc độ 235 px/s theo enemies.csv
                return new Monster(
                        type,
                        x,
                        y,
                        scaledStats,
                        new KeepDistanceMovement(140.0, 200.0),
                        new RangedAttack(235.0, 5.0)
                );

            case FROST_BOSS:
                return new BossMonster(
                        type,
                        x,
                        y,
                        scaledStats,
                        new AStarChaseMovement(),
                        new SpreadShotAttack(3, 28.0, 200.0, 6.0)
                );

            default:
                throw new IllegalArgumentException("Chua ho tro tao quai loai: " + type);
        }
    }
}
