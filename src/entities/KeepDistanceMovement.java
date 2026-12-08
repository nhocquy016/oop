package entities;

import core.MonsterContext;
import core.Waypoint;
import java.util.List;
import systems.AStarPathfinder;

/**
 * Chiến lược giữ khoảng cách chiến thuật kết hợp A* cho quái đánh xa ({@code RANGED}):
 * tự tìm đường vòng qua tường khi bị khuất tầm nhìn hoặc quá {@code maxRange}, lùi lại với
 * 75% tốc độ khi quá gần dưới {@code minRange}, và đứng yên ngắm bắn trong khoảng {@code [minRange, maxRange]}.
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
