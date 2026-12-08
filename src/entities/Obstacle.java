package entities;

/**
 * Giao diện biểu diễn một vật cản/địa hình cứng trên bản đồ (tường, tảng đá, thân cây, vách băng...).
 *
 * <p><b>1. Tác dụng:</b>
 * Cho phép quái vật và hệ thống va chạm xử lý đồng nhất mọi loại địa hình bất kể hình dạng
 * hình học bên dưới là hình tròn ({@link CircleObstacle}) hay hình chữ nhật ({@link RectObstacle}).
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Polymorphism (Tính đa hình):</b> Hệ thống va chạm chỉ cần duyệt {@code Iterable<? extends Obstacle>}
 *       và gọi {@code obstacle.resolveCollision(monster)} mà không cần {@code if (obs instanceof ...)}!</li>
 *   <li><b>Open/Closed Principle (OCP):</b> Sau này nhóm làm bản đồ muốn thêm loại địa hình mới
 *       (ví dụ đa giác hoặc Tilemap lưới), chỉ cần tạo class mới {@code implements Obstacle}
 *       mà không cần sửa code trong {@code Monster} hay {@code MonsterCollisionSystem}.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Khi thành viên làm World tạo xong bản đồ (Tilemap hoặc danh sách vật cản), chỉ cần
 *       tạo các {@code RectObstacle} / {@code CircleObstacle} (hoặc cho class Tile của họ cài đặt
 *       {@code Obstacle}) và trả về qua {@link core.MonsterContext#getObstacles()}.</li>
 * </ul>
 */
public interface Obstacle {

    /**
     * Kiểm tra một hình tròn bất kỳ {@code (cx, cy, cr)} có đè lấn vào bên trong vật cản này hay không.
     *
     * <p><b>Tại sao cần hàm này bên cạnh {@link #overlaps(Entity)}?</b>
     * Thuật toán tìm đường A* cần kiểm tra hàng trăm điểm ứng viên trên lưới theo bán kính hitbox
     * của từng loại quái ({@code agentRadius}) mà không cần tạo mới đối tượng {@code Entity} giả,
     * giúp giảm áp lực bộ nhớ (zero allocation).
     *
     * @param cx     tâm X hình tròn cần kiểm tra
     * @param cy     tâm Y hình tròn cần kiểm tra
     * @param radius bán kính khoảng trống (clearance radius)
     * @return {@code true} nếu hình tròn chạm lấn vào bên trong vật cản
     */
    boolean overlapsCircle(double cx, double cy, double radius);

    /**
     * Kiểm tra thực thể {@code entity} có đang đè lấn vào bên trong vật cản này hay không.
     *
     * @param entity thực thể cần kiểm tra
     * @return {@code true} nếu đang lấn vào bên trong vật cản
     */
    boolean overlaps(Entity entity);

    /**
     * Đẩy thực thể {@code entity} ra khỏi vật cản nếu đang xảy ra chồng lấn,
     * giữ nguyên thành phần vận tốc tiếp tuyến để thực thể trượt mượt dọc theo bề mặt vật cản.
     *
     * @param entity thực thể cần xử lý va chạm
     * @return {@code true} nếu có va chạm và vị trí của {@code entity} đã được đẩy ra ngoài
     */
    boolean resolveCollision(Entity entity);
}
