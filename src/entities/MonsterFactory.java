package entities;

import data.MonsterStats;
import data.MonsterType;

/**
 * Factory tạo quái vật: lấy chỉ số từ {@link MonsterStats#defaultsFor(MonsterType)},
 * scale theo cấp {@code wave} và gắn {@link MovementStrategy} / {@link AttackStrategy}
 * tương ứng với từng {@link MonsterType}.
 */
public final class MonsterFactory {

    private MonsterFactory() {
        // Chặn khởi tạo object Factory vì chỉ dùng phương thức tĩnh create(...)
    }

    /**
     * Tạo một con quái vật mới tại tọa độ {@code (x, y)} với sức mạnh đã scale theo {@code wave}.
     *
     * @param type loại quái muốn tạo
     * @param x    tọa độ X ban đầu
     * @param y    tọa độ Y ban đầu
     * @param wave chỉ số wave hiện tại (từ 1 trở lên)
     * @return đối tượng {@link Monster} (hoặc {@link BossMonster}) sẵn sàng đưa vào game loop
     */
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
                return new Monster(
                        type,
                        x,
                        y,
                        scaledStats,
                        new KeepDistanceMovement(150.0, 230.0),
                        new RangedAttack(240.0, 5.0)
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
