package entities;

import core.MonsterContext;

/**
 * Chiến lược bắn đạn đơn về phía mục tiêu (dùng cho quái {@code RANGED}).
 *
 * <p><b>1. Tác dụng & Logic toán học:</b>
 * <ul>
 *   <li>Đếm ngược hồi chiêu {@code cooldownTimer} theo {@code dt}.</li>
 *   <li>Khi hồi chiêu về 0 và mục tiêu nằm trong {@code self.getAttackRange()}:
 *       tính vector đơn vị \((ux, uy)\) hướng từ quái đến mục tiêu, rồi nhân với
 *       {@code projectileSpeed} để ra vector vận tốc \((vx, vy) = (ux \cdot v,\; uy \cdot v)\).</li>
 *   <li>Gọi {@code ctx.spawnProjectile(...)} để thế giới bên ngoài sinh viên đạn thật.</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP áp dụng:</b>
 * <ul>
 *   <li><b>Strategy Pattern + DIP:</b> Không tạo phụ thuộc vào class {@code Projectile} cụ thể của
 *       thành viên khác — chỉ gửi thông số vận tốc và sát thương qua {@link MonsterContext}.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Đổi tốc độ bay hoặc độ lớn viên đạn bằng cách đổi tham số khi khởi tạo trong {@link MonsterFactory}.</li>
 * </ul>
 */
public class RangedAttack implements AttackStrategy {

    private final double projectileSpeed;
    private final double projectileRadius;
    private double cooldownTimer = 0.0;

    /**
     * @param projectileSpeed  tốc độ bay của viên đạn (pixel/giây)
     * @param projectileRadius bán kính hitbox của viên đạn (pixel)
     */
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
