package core;

import data.MonsterType;
import entities.Monster;
import entities.Obstacle;
import java.util.Collections;

/**
 * Giao diện cầu nối giữa Quái vật (package entities) và Thế giới/Hệ thống bên ngoài.
 *
 * <p><b>1. Tác dụng:</b>
 * Cung cấp các hàm tối thiểu mà một con quái cần để tương tác với game:
 * biết mục tiêu (Player) đang đứng ở đâu, báo gây sát thương cận chiến,
 * yêu cầu sinh đạn (cho quái đánh xa/Boss), triệu hồi quái con (cho Boss),
 * và báo khi quái bị tiêu diệt để hệ thống cộng điểm/kinh nghiệm/kills.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Abstraction (Tính trừu tượng):</b> Chỉ định nghĩa "quái cần làm gì",
 *       không quan tâm thế giới bên ngoài lưu Player hay đạn bằng cấu trúc gì.</li>
 *   <li><b>Dependency Inversion Principle (DIP - chữ D trong SOLID):</b>
 *       Module cấp cao/độc lập ({@code entities.Monster}) KHÔNG phụ thuộc trực tiếp vào
 *       class {@code World} hay {@code Player} cụ thể của thành viên khác. Cả hai bên
 *       cùng phụ thuộc vào interface {@code MonsterContext}. Nhờ vậy bạn có thể viết
 *       {@code MockMonsterContext} để test quái vật ngay cả khi nhóm chưa code xong bản đồ!</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Nếu sau này game cần quái vật né tường hoặc rơi vật phẩm, bạn chỉ cần thêm method
 *       vào đây (ví dụ: {@code boolean isWalkable(double x, double y)} hoặc
 *       {@code void dropLoot(double x, double y, MonsterType type)}).</li>
 *   <li>Khi ghép với code của bạn làm World/Systems, bảo bạn đó {@code implements MonsterContext}
 *       vào class {@code GameWorld} hoặc {@code GameplayController}.</li>
 * </ul>
 */
public interface MonsterContext {

    /**
     * Lấy tọa độ X hiện tại của mục tiêu (thường là Player).
     *
     * @return tọa độ X theo pixel trong không gian 2D Top-Down
     */
    double getTargetX();

    /**
     * Lấy tọa độ Y hiện tại của mục tiêu (thường là Player).
     *
     * @return tọa độ Y theo pixel trong không gian 2D Top-Down
     */
    double getTargetY();

    /**
     * Thông báo quái vật đã đánh trúng mục tiêu ở tầm cận chiến.
     *
     * @param damage lượng sát thương gây ra (sau khi đã scale theo wave)
     */
    void dealMeleeDamage(double damage);

    /**
     * Yêu cầu hệ thống thế giới tạo ra một viên đạn bay từ vị trí (x, y)
     * với vector vận tốc (vx, vy) theo đơn vị pixel/giây.
     *
     * @param x      tọa độ X xuất phát (thường là tâm con quái)
     * @param y      tọa độ Y xuất phát (thường là tâm con quái)
     * @param vx     vận tốc theo trục X (pixel/giây)
     * @param vy     vận tốc theo trục Y (pixel/giây)
     * @param damage sát thương khi viên đạn chạm Player
     * @param radius bán kính hitbox hình tròn của viên đạn
     */
    void spawnProjectile(double x, double y, double vx, double vy, double damage, double radius);

    /**
     * Yêu cầu hệ thống thế giới triệu hồi thêm quái con (thường dùng cho Boss chuyển phase).
     *
     * @param type loại quái muốn triệu hồi (ví dụ {@link MonsterType#RUNNER})
     * @param x    tọa độ X nơi quái con xuất hiện
     * @param y    tọa độ Y nơi quái con xuất hiện
     */
    void summonMinion(MonsterType type, double x, double y);

    /**
     * Sự kiện thông báo quái vật vừa bị tiêu diệt (chỉ gọi đúng 1 lần cho mỗi con quái).
     * Bên ngoài dùng hàm này để tăng {@code kills}, cộng {@code score} (khớp với GameUI),
     * hoặc rơi ngọc EXP.
     *
     * @param monster con quái vừa chết
     * @param score   điểm thưởng của con quái này
     * @param exp     kinh nghiệm rơi ra
     */
    void onMonsterKilled(Monster monster, int score, int exp);

    /**
     * Trả về bán kính hitbox của mục tiêu (Nhân vật/Player) để quái vật không đi đè lên người chơi.
     *
     * <p><b>Nguyên lý OOP (Java 8+ Interface Default Method):</b>
     * Cung cấp cài đặt mặc định {@code 0.0} để các lớp mock cũ hoặc bản test tối giản
     * không bị lỗi biên dịch khi chưa cần kiểm tra va chạm với thân nhân vật.
     *
     * @return bán kính hitbox của nhân vật (pixel); {@code 0.0} nếu coi nhân vật như điểm
     */
    default double getTargetRadius() {
        return 0.0;
    }

    /**
     * Cung cấp danh sách các quái vật đang tồn tại trên bản đồ để từng con quái
     * có thể tự tránh chồng chéo lên đồng loại ngay sau khi di chuyển.
     *
     * @return tập hợp các quái vật hiện có (mặc định rỗng)
     */
    default Iterable<Monster> getMonsters() {
        return Collections.emptyList();
    }

    /**
     * Cung cấp danh sách các địa hình/vật cản cứng trên bản đồ (tường, tảng đá, cây...).
     *
     * @return tập hợp các {@link Obstacle} hiện có (mặc định rỗng)
     */
    default Iterable<? extends Obstacle> getObstacles() {
        return Collections.emptyList();
    }

    /**
     * Giới hạn biên trái bản đồ phục vụ dựng lưới tìm đường A* (mặc định {@code 0.0}).
     * Nếu {@code getWorldMaxX() <= getWorldMinX()} hoặc {@code getWorldMaxY() <= getWorldMinY()},
     * A* sẽ tự động tính khung bao quanh quái vật, mục tiêu và các vật cản.
     */
    default double getWorldMinX() {
        return 0.0;
    }

    /** Giới hạn biên trên bản đồ cho lưới A* (mặc định {@code 0.0}). */
    default double getWorldMinY() {
        return 0.0;
    }

    /** Giới hạn biên phải bản đồ cho lưới A* (mặc định {@code 0.0} = tự suy luận). */
    default double getWorldMaxX() {
        return 0.0;
    }

    /** Giới hạn biên dưới bản đồ cho lưới A* (mặc định {@code 0.0} = tự suy luận). */
    default double getWorldMaxY() {
        return 0.0;
    }
}
