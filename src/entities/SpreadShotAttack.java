package entities;

import core.MonsterContext;

/**
 * Chiến lược bắn chùm nhiều viên đạn hình quạt (Spread Shot) hướng về mục tiêu với góc xòe
 * {@code totalSpreadDegrees}, dùng cho {@link BossMonster}.
 */
public class SpreadShotAttack implements AttackStrategy {

    private final int bulletCount;
    private final double totalSpreadDegrees;
    private final double projectileSpeed;
    private final double projectileRadius;
    private double cooldownTimer = 0.0;

    /**
     * @param bulletCount        số lượng viên đạn bắn ra mỗi lần (>= 1)
     * @param totalSpreadDegrees tổng góc xòe hình quạt tính bằng độ (ví dụ 50 độ)
     * @param projectileSpeed    tốc độ bay của mỗi viên đạn (pixel/giây)
     * @param projectileRadius   bán kính hitbox của mỗi viên đạn (pixel)
     */
    public SpreadShotAttack(
            int bulletCount,
            double totalSpreadDegrees,
            double projectileSpeed,
            double projectileRadius) {
        if (bulletCount < 1) {
            throw new IllegalArgumentException("So luong dan phai >= 1");
        }
        this.bulletCount = bulletCount;
        this.totalSpreadDegrees = totalSpreadDegrees;
        this.projectileSpeed = projectileSpeed;
        this.projectileRadius = projectileRadius;
    }

    @Override
    public void attack(Monster self, double dt, MonsterContext ctx) {
        if (self == null || ctx == null || dt < 0) {
            return;
        }

        if (cooldownTimer > 0.0) {
            cooldownTimer = Math.max(0.0, cooldownTimer - dt);
        }

        if (cooldownTimer <= 0.0) {
            double dx = ctx.getTargetX() - self.getX();
            double dy = ctx.getTargetY() - self.getY();
            double dist = Math.sqrt(dx * dx + dy * dy);
            // Tính tầm bắn tới mép hitbox nhân vật để nhất quán với hệ thống hitbox không chồng lấn
            double distToTargetEdge = Math.max(0.0, dist - ctx.getTargetRadius());

            if (distToTargetEdge <= self.getAttackRange()) {
                double baseAngle = (dist < 1e-6) ? 0.0 : Math.atan2(dy, dx);
                double spreadRad = Math.toRadians(totalSpreadDegrees);

                if (bulletCount == 1) {
                    spawnAtAngle(self, ctx, baseAngle);
                } else {
                    double startAngle = baseAngle - spreadRad / 2.0;
                    double angleStep = spreadRad / (bulletCount - 1);
                    for (int i = 0; i < bulletCount; i++) {
                        spawnAtAngle(self, ctx, startAngle + i * angleStep);
                    }
                }
                cooldownTimer = self.getAttackCooldown();
            }
        }
    }

    private void spawnAtAngle(Monster self, MonsterContext ctx, double angleRad) {
        double vx = Math.cos(angleRad) * projectileSpeed;
        double vy = Math.sin(angleRad) * projectileSpeed;
        ctx.spawnProjectile(
                self.getX(),
                self.getY(),
                vx,
                vy,
                self.getDamage(),
                projectileRadius
        );
    }
}
