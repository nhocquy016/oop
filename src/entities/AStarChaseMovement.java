package entities;

import core.MonsterContext;
import core.Waypoint;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import systems.AStarPathfinder;

/**
 * Chiến lược di chuyển đuổi theo mục tiêu dùng thuật toán tìm đường A* kết hợp kiểm tra tầm nhìn:
 * <ul>
 *   <li>Nếu đường thẳng tới mục tiêu không vướng {@link Obstacle} ({@link AStarPathfinder#hasLineOfSight}),
 *       quái đi thẳng trực tiếp.</li>
 *   <li>Nếu bị vật cản chắn đường, quái dùng {@link AStarPathfinder#findPath} và tính lại lộ trình
 *       định kỳ mỗi {@value #REPATH_INTERVAL}s hoặc khi mục tiêu dịch chuyển quá {@value #TARGET_MOVE_REPATH_DIST}px.</li>
 * </ul>
 */
public class AStarChaseMovement implements MovementStrategy {

    private static final double REPATH_INTERVAL = 0.25;
    private static final double TARGET_MOVE_REPATH_DIST = 28.0;

    private List<Waypoint> currentPath = Collections.emptyList();
    private int waypointIndex = 0;
    private double repathTimer = 0.0;
    private double lastGoalX = Double.NaN;
    private double lastGoalY = Double.NaN;

    @Override
    public void move(Monster self, double dt, MonsterContext ctx) {
        if (self == null || ctx == null || dt <= 0.0) {
            return;
        }

        double targetX = ctx.getTargetX();
        double targetY = ctx.getTargetY();
        double dx = targetX - self.getX();
        double dy = targetY - self.getY();
        double dist = Math.hypot(dx, dy);

        if (dist < 1e-6) {
            return;
        }

        double speed = self.getEffectiveSpeed();
        if (speed <= 0.0) {
            return;
        }

        // Kiểm tra tầm nhìn tới mép tiếp xúc an toàn trước mặt mục tiêu (không tính đè xuyên thân mục tiêu)
        double safeGap = ctx.getTargetRadius() + self.getRadius() + 2.0;
        double approachX = targetX;
        double approachY = targetY;
        if (dist > safeGap) {
            double ratio = (dist - safeGap) / dist;
            approachX = self.getX() + dx * ratio;
            approachY = self.getY() + dy * ratio;
        }

        // Nhánh nhanh: nếu đường thẳng hoàn toàn thông thoáng -> lao thẳng không cần dựng lưới A*
        if (AStarPathfinder.hasLineOfSight(
                self.getX(),
                self.getY(),
                approachX,
                approachY,
                self.getRadius(),
                ctx.getObstacles())) {
            clearPath();
            moveDirectly(self, dx, dy, dist, speed * dt);
            return;
        }

        // Nhánh A*: có vật cản chắn đường -> tính lại lộ trình định kỳ hoặc khi mục tiêu dời xa
        repathTimer -= dt;
        boolean targetMoved = Double.isNaN(lastGoalX)
                || Math.hypot(targetX - lastGoalX, targetY - lastGoalY) > TARGET_MOVE_REPATH_DIST;
        boolean needRepath = repathTimer <= 0.0 || targetMoved || waypointIndex >= currentPath.size();

        if (needRepath) {
            currentPath = AStarPathfinder.findPath(
                    self.getX(),
                    self.getY(),
                    targetX,
                    targetY,
                    self.getRadius(),
                    ctx
            );
            waypointIndex = 0;
            repathTimer = REPATH_INTERVAL;
            lastGoalX = targetX;
            lastGoalY = targetY;
        }

        if (currentPath.isEmpty()) {
            // Dự phòng khi đích bị bít kín hoàn toàn: nhích về hướng đích để áp sát tường gần nhất
            moveDirectly(self, dx, dy, dist, speed * dt);
            return;
        }

        double stepBudget = speed * dt;
        double intermediateReach = Math.max(6.0, stepBudget * 1.1);

        // Bỏ qua các điểm trung gian đã đi tới rất gần
        while (waypointIndex < currentPath.size() - 1) {
            Waypoint wp = currentPath.get(waypointIndex);
            if (Math.hypot(wp.getX() - self.getX(), wp.getY() - self.getY()) <= intermediateReach) {
                waypointIndex++;
            } else {
                break;
            }
        }

        Waypoint nextTarget = currentPath.get(waypointIndex);
        double wdx = nextTarget.getX() - self.getX();
        double wdy = nextTarget.getY() - self.getY();
        double wdist = Math.hypot(wdx, wdy);

        if (wdist <= 3.0) {
            waypointIndex++;
            return;
        }

        moveDirectly(self, wdx, wdy, wdist, stepBudget);
        if (wdist <= stepBudget + 1e-6) {
            waypointIndex++;
        }
    }

    /** Xóa lộ trình A* đang lưu (dùng khi chuyển sang đi thẳng hoặc ngắm bắn trực tiếp). */
    public void clearPath() {
        if (!currentPath.isEmpty()) {
            currentPath = Collections.emptyList();
        }
        waypointIndex = 0;
        repathTimer = 0.0;
        lastGoalX = Double.NaN;
        lastGoalY = Double.NaN;
    }

    @Override
    public List<Waypoint> getDebugPath() {
        if (waypointIndex >= currentPath.size()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(
                new ArrayList<>(currentPath.subList(waypointIndex, currentPath.size()))
        );
    }

    private static void moveDirectly(Monster self, double dx, double dy, double dist, double maxStep) {
        if (dist < 1e-6 || maxStep <= 0.0) {
            return;
        }
        double step = Math.min(dist, maxStep);
        self.setPosition(self.getX() + (dx / dist) * step, self.getY() + (dy / dist) * step);
    }
}
