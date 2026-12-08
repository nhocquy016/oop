package entities;

/**
 * Địa hình / vật cản dạng hình chữ nhật trục thẳng (AABB: tường băng, vách đá, ô tile cứng).
 * Hỗ trợ kiểm tra giao nhau hình tròn - hình chữ nhật và đẩy trượt mượt dọc mặt tường.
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
