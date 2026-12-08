package entities;

import core.MonsterContext;
import core.Waypoint;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import systems.AStarPathfinder;

/**
 * Chiến lược di chuyển đuổi theo mục tiêu sử dụng thuật toán tìm đường A* (kèm Line-of-Sight).
 *
 * <p><b>1. Tác dụng &amp; Quy trình 2 chế độ thông minh:</b>
 * <ol>
 *   <li><b>Đường thẳng thông thoáng (Line-of-Sight Fast Path):</b>
 *       Trước khi chạy lưới A*, quái kiểm tra xem đường thẳng tới vùng tiếp xúc mục tiêu có vướng
 *       {@link Obstacle} nào không. Nếu hoàn toàn trống (như giữa bãi đất trống), quái chạy thẳng
 *       như {@link ChaseMovement} mà không tốn chi phí dựng lưới A*!</li>
 *   <li><b>Vướng tường / mê cung (A* Pathfinding Mode):</b>
 *       Khi có vật cản chắn đường, quái gọi {@link AStarPathfinder#findPath} để tìm chuỗi
 *       {@link Waypoint} vòng qua tường và bám theo từng điểm. Lộ trình chỉ được tính lại mỗi
 *       {@value #REPATH_INTERVAL} giây hoặc khi mục tiêu dịch chuyển quá {@value #TARGET_MOVE_REPATH_DIST}px
 *       để tối ưu CPU khi có hàng trăm con quái trên bản đồ.</li>
 * </ol>
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Strategy Pattern &amp; Open/Closed Principle (OCP):</b> Thêm khả năng tìm đường A*
 *       cho mọi loại quái bằng cách tạo thêm một {@code MovementStrategy} mới và đổi ở
 *       {@link MonsterFactory} — không cần sửa bất kỳ dòng nào trong {@link Monster} hay {@link BossMonster}!</li>
 *   <li><b>Encapsulation:</b> Toàn bộ trạng thái lộ trình ({@code currentPath}, {@code waypointIndex},
 *       {@code repathTimer}) được đóng gói riêng cho từng con quái.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn quái phản ứng cực nhanh khi người chơi đổi hướng liên tục: giảm {@link #REPATH_INTERVAL}
 *       xuống {@code 0.15} hoặc {@link #TARGET_MOVE_REPATH_DIST} xuống {@code 16.0}.</li>
 *   <li>Muốn một loại quái nào đó đi xuyên/đuổi thẳng không cần A*: dùng lại {@link ChaseMovement}
 *       cho loại đó trong {@link MonsterFactory}.</li>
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
