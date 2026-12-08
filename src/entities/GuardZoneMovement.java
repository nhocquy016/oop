package entities;

import core.MonsterContext;
import core.Waypoint;
import java.util.Collections;
import java.util.List;
import systems.AStarPathfinder;

// Quái đứng canh ở (homeX, homeY); nhân vật vào trong aggroRadius hoặc bắn trúng thì đuổi đánh bằng activeStrategy
public class GuardZoneMovement implements MovementStrategy {

    private final double homeX;
    private final double homeY;
    private final double aggroRadius;
    private final double leashRadius;
    private final boolean requireLineOfSight;
    private final MovementStrategy activeStrategy;

    private boolean aggroed = false;
    private double lastHpSeen = -1.0;

    // Bản đơn giản: thấy nhân vật là đuổi mãi, không quay về chốt
    public GuardZoneMovement(
            double homeX,
            double homeY,
            double aggroRadius,
            MovementStrategy activeStrategy) {
        this(homeX, homeY, aggroRadius, 0.0, false, activeStrategy);
    }

    // Bản đầy đủ: có thêm tầm bỏ cuộc quay về (leashRadius) và kiểm tra tầm nhìn thẳng
    public GuardZoneMovement(
            double homeX,
            double homeY,
            double aggroRadius,
            double leashRadius,
            boolean requireLineOfSight,
            MovementStrategy activeStrategy) {
        if (aggroRadius < 0.0) {
            throw new IllegalArgumentException("aggroRadius khong duoc am: " + aggroRadius);
        }
        if (activeStrategy == null) {
            throw new IllegalArgumentException("activeStrategy khong duoc null");
        }
        this.homeX = homeX;
        this.homeY = homeY;
        this.aggroRadius = aggroRadius;
        this.leashRadius = Math.max(0.0, leashRadius);
        this.requireLineOfSight = requireLineOfSight;
        this.activeStrategy = activeStrategy;
    }

    @Override
    public void move(Monster self, double dt, MonsterContext ctx) {
        if (self == null || ctx == null || dt <= 0.0) {
            return;
        }

        if (lastHpSeen < 0.0) {
            lastHpSeen = self.getMaxHp();
        }
        boolean justDamaged = self.getHp() < lastHpSeen - 1e-6;
        lastHpSeen = self.getHp();

        double targetX = ctx.getTargetX();
        double targetY = ctx.getTargetY();
        double distToPlayer = self.distanceTo(targetX, targetY);

        if (aggroed && leashRadius > 0.0 && !justDamaged) {
            double playerDistFromHome = Math.hypot(targetX - homeX, targetY - homeY);
            if (playerDistFromHome > leashRadius && distToPlayer > aggroRadius) {
                aggroed = false;
            }
        }

        if (!aggroed) {
            boolean withinAggro = distToPlayer <= aggroRadius;
            if (withinAggro && requireLineOfSight) {
                withinAggro = AStarPathfinder.hasLineOfSight(
                        self.getX(),
                        self.getY(),
                        targetX,
                        targetY,
                        4.0,
                        ctx.getObstacles()
                );
            }

            if (withinAggro || justDamaged) {
                aggroed = true;
            } else {
                returnTowardHome(self, dt, ctx);
                return;
            }
        }

        activeStrategy.move(self, dt, ctx);
    }

    private void returnTowardHome(Monster self, double dt, MonsterContext ctx) {
        double dx = homeX - self.getX();
        double dy = homeY - self.getY();
        double distToHome = Math.hypot(dx, dy);
        if (distToHome <= 4.0) {
            return;
        }

        double speed = self.getEffectiveSpeed() * 0.85;
        if (speed <= 0.0) {
            return;
        }

        double stepBudget = speed * dt;
        if (AStarPathfinder.hasLineOfSight(
                self.getX(), self.getY(), homeX, homeY, self.getRadius(), ctx.getObstacles())) {
            double step = Math.min(distToHome, stepBudget);
            self.setPosition(self.getX() + (dx / distToHome) * step, self.getY() + (dy / distToHome) * step);
            return;
        }

        List<Waypoint> pathHome = AStarPathfinder.findPath(
                self.getX(), self.getY(), homeX, homeY, self.getRadius(), ctx);
        if (!pathHome.isEmpty()) {
            Waypoint next = pathHome.get(0);
            double wdx = next.getX() - self.getX();
            double wdy = next.getY() - self.getY();
            double wdist = Math.hypot(wdx, wdy);
            if (wdist > 1e-6) {
                double step = Math.min(wdist, stepBudget);
                self.setPosition(self.getX() + (wdx / wdist) * step, self.getY() + (wdy / wdist) * step);
            }
        }
    }

    @Override
    public boolean isAggroed() {
        return aggroed;
    }

    @Override
    public List<Waypoint> getDebugPath() {
        if (!aggroed) {
            return Collections.emptyList();
        }
        return activeStrategy.getDebugPath();
    }

    public double getHomeX() {
        return homeX;
    }

    public double getHomeY() {
        return homeY;
    }

    public double getAggroRadius() {
        return aggroRadius;
    }

    public double getLeashRadius() {
        return leashRadius;
    }

    public MovementStrategy getActiveStrategy() {
        return activeStrategy;
    }
}
