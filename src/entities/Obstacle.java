package entities;

/**
 * Giao diện biểu diễn một vật cản/địa hình cứng trên bản đồ (tường, tảng đá, thân cây, vách băng...).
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
