package entities;

import core.MonsterContext;

// Kiểu đánh xa: hết hồi chiêu và đủ tầm nhìn thì bắn 1 viên đạn về phía nhân vật
public class RangedAttack implements AttackStrategy {

    private final double projectileSpeed;
    private final double projectileRadius;
    private double cooldownTimer = 0.0;

    public RangedAttack(double projectileSpeed, double projectileRadius) {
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
                // Nếu trùng tâm mục tiêu (dist ~ 0), mặc định bắn theo hướng phải (1, 0) để tránh chia cho 0
                double ux = (dist < 1e-6) ? 1.0 : (dx / dist);
                double uy = (dist < 1e-6) ? 0.0 : (dy / dist);

                ctx.spawnProjectile(
                        self.getX(),
                        self.getY(),
                        ux * projectileSpeed,
                        uy * projectileSpeed,
                        self.getDamage(),
                        projectileRadius
                );
                cooldownTimer = self.getAttackCooldown();
            }
        }
    }
}
