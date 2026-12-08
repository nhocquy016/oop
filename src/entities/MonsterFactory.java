package entities;

import data.MonsterStats;
import data.MonsterType;

/**
 * Nhà máy tạo quái vật (Factory Method Pattern).
 *
 * <p><b>1. Tác dụng:</b>
 * Tập trung toàn bộ quy trình lắp ghép một con quái vật hoàn chỉnh vào một chỗ duy nhất:
 * <ol>
 *   <li>Lấy chỉ số gốc theo {@link MonsterType} rồi scale theo {@code wave}.</li>
 *   <li>Chọn cặp {@link MovementStrategy} và {@link AttackStrategy} phù hợp với từng loại quái.</li>
 *   <li>Trả về đúng instance {@link Monster} hoặc {@link BossMonster}.</li>
 * </ol>
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Simple Factory Pattern:</b> Người gọi (như {@code WaveManager} của nhóm làm sau này)
 *       chỉ cần gọi 1 dòng {@code MonsterFactory.create(type, x, y, wave)} mà KHÔNG cần biết
 *       {@code RANGED} dùng chiến lược di chuyển/tấn công gì hay {@code FROST_BOSS} là lớp con nào.</li>
 *   <li><b>Polymorphism:</b> Kiểu trả về là lớp cha {@link Monster}, nhưng khi {@code type == FROST_BOSS}
 *       thì đối tượng thực tế là {@link BossMonster}.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn đổi hành vi của một loại quái (ví dụ cho {@code TANK} dùng {@link ChaseMovement}
 *       chạy thẳng không né tường thay vì {@link AStarChaseMovement}): chỉ cần sửa đúng nhánh
 *       {@code case} tương ứng ở đây.</li>
 * </ul>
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
