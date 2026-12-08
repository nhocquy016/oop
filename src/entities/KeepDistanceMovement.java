package entities;

import core.MonsterContext;
import core.Waypoint;
import java.util.List;
import systems.AStarPathfinder;

/**
 * Chiến lược giữ khoảng cách chiến thuật kết hợp tìm đường A* (dùng cho quái đánh xa {@code RANGED}).
 *
 * <p><b>1. Tác dụng &amp; Logic toán học:</b>
 * <ul>
 *   <li><b>Kiểm tra tầm nhìn bắn thẳng ({@code hasShotLineOfSight}):</b> Nếu giữa quái đánh xa và
 *       người chơi có tường chắn, hoặc quái đang ở xa hơn {@code maxRange}, quái ủy quyền cho
 *       {@link AStarChaseMovement} để đi vòng qua tường vào vị trí ngắm bắn thông thoáng.</li>
 *   <li><b>Khi đã có tầm nhìn thẳng và nằm trong tầm ({@code dist <= maxRange}):</b>
 *       <ul>
 *         <li>Nếu {@code dist < minRange}: lùi lại theo hướng \((-ux, -uy)\) với 75% tốc độ.</li>
 *         <li>Nếu {@code minRange <= dist <= maxRange}: đứng yên giữ vị trí ngắm bắn ổn định.</li>
 *       </ul>
 *   </li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP áp dụng:</b>
 * <ul>
 *   <li><b>Strategy Pattern + Composition (Tái sử dụng bằng hợp thành):</b>
 *       {@code KeepDistanceMovement} giữ bên trong một {@link AStarChaseMovement} để tái sử dụng
 *       toàn bộ thuật toán tìm đường A* mà không cần viết lại code A* hay kế thừa chéo!</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Điều chỉnh khoảng cách đứng bắn của quái {@code RANGED} ngay tại {@link MonsterFactory},
 *       ví dụ {@code new KeepDistanceMovement(150.0, 230.0)}.</li>
 *   <li>Lưu ý: Nên để {@code maxRange <= attackRange} của quái để quái dừng lại trong đúng tầm bắn.</li>
 * </ul>
 */
public class KeepDistanceMovement implements MovementStrategy {

    private final double minRange;
    private final double maxRange;
    private final AStarChaseMovement pathApproach = new AStarChaseMovement();

    /**
     * @param minRange khoảng cách tối thiểu; gần hơn mức này quái sẽ lùi lại
     * @param maxRange khoảng cách tối đa; xa hơn mức này quái sẽ tiến lên
     */
    public KeepDistanceMovement(double minRange, double maxRange) {
        if (minRange < 0 || maxRange < minRange) {
            throw new IllegalArgumentException("Khoang giu vi tri khong hop le: [" + minRange + ", " + maxRange + "]");
        }
        this.minRange = minRange;
        this.maxRange = maxRange;
    }

    @Override
    public void move(Monster self, double dt, MonsterContext ctx) {
        if (self == null || ctx == null || dt <= 0) {
            return;
        }

        double dx = ctx.getTargetX() - self.getX();
        double dy = ctx.getTargetY() - self.getY();
        double dist = Math.sqrt(dx * dx + dy * dy);

        // Bảo vệ tránh chia cho 0; nếu trùng khít vị trí Player thì không xác định được hướng lùi
        if (dist < 1e-6) {
            return;
        }

        boolean hasShotLineOfSight = AStarPathfinder.hasLineOfSight(
                self.getX(),
                self.getY(),
                ctx.getTargetX(),
                ctx.getTargetY(),
                4.0,
                ctx.getObstacles()
        );

        // Nếu còn xa hơn maxRange HOẶC bị tường che mất tầm bắn -> dùng A* tìm đường vòng vào vị trí đẹp
        if (dist > maxRange || !hasShotLineOfSight) {
            pathApproach.move(self, dt, ctx);
            return;
        }

        // Đã thấy thẳng mục tiêu trong tầm -> xóa path A* và giữ cự ly an toàn
        pathApproach.clearPath();
        if (dist < minRange) {
            double ux = dx / dist;
            double uy = dy / dist;
            double retreatStep = self.getEffectiveSpeed() * 0.75 * dt;
            self.setPosition(self.getX() - ux * retreatStep, self.getY() - uy * retreatStep);
        }
    }

    @Override
    public List<Waypoint> getDebugPath() {
        return pathApproach.getDebugPath();
    }
}
