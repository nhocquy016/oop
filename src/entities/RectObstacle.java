package entities;

/**
 * Địa hình / vật cản dạng hình chữ nhật trục thẳng (AABB: tường băng, vách đá, ô tile cứng).
 *
 * <p><b>1. Tác dụng & Toán học Circle vs AABB (trượt tường mượt - Wall Sliding):</b>
 * <ol>
 *   <li>Tìm điểm gần tâm hình tròn {@code (cx, cy)} nhất nằm trên hình chữ nhật {@code [x, x+w] x [y, y+h]}:
 *       {@code closestX = clamp(cx, x, x + width)}, {@code closestY = clamp(cy, y, y + height)}.</li>
 *   <li>Tính khoảng cách từ {@code (cx, cy)} đến {@code (closestX, closestY)}.</li>
 *   <li><b>Trường hợp A (tâm quái còn ở ngoài hình chữ nhật, {@code distSq > 1e-12}):</b>
 *       Đẩy tâm quái dọc theo pháp tuyến \((dx/dist,\; dy/dist)\) đúng một đoạn {@code r - dist}.
 *       Nhờ chỉ triệt tiêu phần lún theo phương vuông góc mặt tường, thành phần di chuyển song song
 *       với mặt tường vẫn được giữ nguyên -> quái sẽ <b>trượt dọc theo tường</b> chứ không bị kẹt cứng!</li>
 *   <li><b>Trường hợp B (tâm quái đã lọt hẳn vào trong hình chữ nhật, {@code distSq <= 1e-12}):</b>
 *       Tính khoảng cách tới 4 cạnh trái/phải/trên/dưới, chọn cạnh gần nhất và đẩy hẳn tâm ra ngoài
 *       cạnh đó một đoạn bằng đúng bán kính {@code r}.</li>
 * </ol>
 *
 * <p><b>2. Nguyên lý OOP áp dụng:</b>
 * <ul>
 *   <li><b>Polymorphism & Encapsulation:</b> Cài đặt {@link Obstacle}, đóng gói toàn bộ phép toán
 *       Circle-vs-AABB bên trong class này.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn dựng tường từ ô tile {@code (col, row)} kích thước {@code tileSize}: tạo
 *       {@code new RectObstacle(col * tileSize, row * tileSize, tileSize, tileSize)}.</li>
 * </ul>
 */
public class RectObstacle implements Obstacle {

    private final double x;
    private final double y;
    private final double width;
    private final double height;

    /**
     * @param x      tọa độ X góc trên bên trái hình chữ nhật
     * @param y      tọa độ Y góc trên bên trái hình chữ nhật
     * @param width  chiều rộng (&gt; 0)
     * @param height chiều cao (&gt; 0)
     */
    public RectObstacle(double x, double y, double width, double height) {
        if (width <= 0.0 || height <= 0.0) {
            throw new IllegalArgumentException("Kich thuoc RectObstacle phai duong: " + width + "x" + height);
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    @Override
    public boolean overlapsCircle(double cx, double cy, double r) {
        if (r < 0.0) {
            return false;
        }
        if (r <= 1e-6) {
            return cx > x + 1e-6 && cx < x + width - 1e-6 && cy > y + 1e-6 && cy < y + height - 1e-6;
        }
        double closestX = clamp(cx, x, x + width);
        double closestY = clamp(cy, y, y + height);
        double dx = cx - closestX;
        double dy = cy - closestY;
        double threshold = r - 1e-6;
        return (dx * dx + dy * dy) < threshold * threshold;
    }

    @Override
    public boolean overlaps(Entity entity) {
        if (entity == null || !entity.isAlive()) {
            return false;
        }
        return overlapsCircle(entity.getX(), entity.getY(), entity.getRadius());
    }

    @Override
    public boolean resolveCollision(Entity entity) {
        if (entity == null || !entity.isAlive()) {
            return false;
        }

        double cx = entity.getX();
        double cy = entity.getY();
        double r = entity.getRadius();

        double closestX = clamp(cx, x, x + width);
        double closestY = clamp(cy, y, y + height);
        double dx = cx - closestX;
        double dy = cy - closestY;
        double distSq = dx * dx + dy * dy;
        double threshold = r - 1e-7;

        if (r <= 0.0) {
            return false;
        }
        if (distSq >= threshold * threshold) {
            return false;
        }

        if (distSq > 1e-12) {
            // Trường hợp A: tâm nằm ngoài hình chữ nhật -> đẩy theo hướng pháp tuyến từ điểm gần nhất
            double dist = Math.sqrt(distSq);
            double overlap = r - dist;
            double nx = dx / dist;
            double ny = dy / dist;
            entity.setPosition(cx + nx * overlap, cy + ny * overlap);
        } else {
            // Trường hợp B: tâm lọt hẳn vào trong hình chữ nhật -> đẩy ra cạnh gần nhất
            double distLeft = cx - x;
            double distRight = (x + width) - cx;
            double distTop = cy - y;
            double distBottom = (y + height) - cy;

            double minEdgeDist = Math.min(Math.min(distLeft, distRight), Math.min(distTop, distBottom));
            if (minEdgeDist == distLeft) {
                entity.setPosition(x - r, cy);
            } else if (minEdgeDist == distRight) {
                entity.setPosition(x + width + r, cy);
            } else if (minEdgeDist == distTop) {
                entity.setPosition(cx, y - r);
            } else {
                entity.setPosition(cx, y + height + r);
            }
        }
        return true;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getWidth() {
        return width;
    }

    public double getHeight() {
        return height;
    }
}
