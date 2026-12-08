package core;

/**
 * Tọa độ điểm dừng (Waypoint) bất biến trong không gian 2D liên tục.
 *
 * <p><b>1. Tác dụng:</b>
 * Lưu cặp tọa độ {@code (x, y)} trên lộ trình mà thuật toán A* ({@link systems.AStarPathfinder})
 * trả về cho quái vật lần theo.
 *
 * <p><b>2. Nguyên lý OOP áp dụng:</b>
 * <ul>
 *   <li><b>Immutable Object &amp; Separation of Concerns:</b> Dùng class nhẹ tự định nghĩa trong
 *       {@code core} thay vì {@code java.awt.geom.Point2D}, giúp tầng logic/thuật toán không bị
 *       ràng buộc vào thư viện đồ họa AWT/Swing.</li>
 * </ul>
 */
public final class Waypoint {

    private final double x;
    private final double y;

    public Waypoint(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    @Override
    public String toString() {
        return String.format("(%.1f, %.1f)", x, y);
    }
}
