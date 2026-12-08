package entities;

/**
 * Địa hình / vật cản dạng hình tròn đứng yên (tảng đá băng, gốc cây, cột trụ).
 *
 * <p><b>1. Tác dụng:</b>
 * Ủy quyền toàn bộ tính toán va chạm hình tròn - hình tròn về
 * {@link Entity#overlapsCircle(double, double, double)} và
 * {@link Entity#resolveOverlapWithStaticCircle(double, double, double)}.
 *
 * <p><b>2. Nguyên lý OOP áp dụng:</b>
 * <ul>
 *   <li><b>Polymorphism & Encapsulation:</b> Cài đặt {@link Obstacle}, đóng gói tâm {@code (x, y)}
 *       và bán kính {@code radius} ở dạng bất biến ({@code private final}).</li>
 *   <li><b>Code Reuse (Tái sử dụng):</b> Không lặp lại công thức tách 2 hình tròn đã có sẵn trong {@link Entity}.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Tạo nhanh một tảng đá không thể đi xuyên: {@code new CircleObstacle(300, 220, 28)}.</li>
 * </ul>
 */
public class CircleObstacle implements Obstacle {

    private final double x;
    private final double y;
    private final double radius;

    /**
     * @param x      tọa độ X tâm vật cản
     * @param y      tọa độ Y tâm vật cản
     * @param radius bán kính vật cản (\(\ge 0\))
     */
    public CircleObstacle(double x, double y, double radius) {
        if (radius < 0.0) {
            throw new IllegalArgumentException("Ban kinh vat can khong duoc am: " + radius);
        }
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    @Override
    public boolean overlapsCircle(double cx, double cy, double cr) {
        if (cr < 0.0) {
            return false;
        }
        double sumRadius = this.radius + cr;
        if (sumRadius <= 1e-6) {
            return false;
        }
        double dx = cx - this.x;
        double dy = cy - this.y;
        double threshold = sumRadius - 1e-6;
        return (dx * dx + dy * dy) < threshold * threshold;
    }

    @Override
    public boolean overlaps(Entity entity) {
        return entity != null && entity.isAlive() && overlapsCircle(entity.getX(), entity.getY(), entity.getRadius());
    }

    @Override
    public boolean resolveCollision(Entity entity) {
        return entity != null && entity.resolveOverlapWithStaticCircle(x, y, radius);
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getRadius() {
        return radius;
    }
}
