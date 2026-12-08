package entities;

import core.MonsterContext;

/**
 * Chiến lược bắn chùm hình quạt (Spread Shot) — dùng cho {@link BossMonster} (cả Phase 1 và Phase 2).
 *
 * <p><b>1. Tác dụng & Logic toán học (Lượng giác với {@code Math.atan2}):</b>
 * <ul>
 *   <li>Tính góc tâm hướng về người chơi bằng {@code baseAngle = Math.atan2(dy, dx)} (radian).</li>
 *   <li>Đổi góc xòe {@code totalSpreadDegrees} sang radian: {@code spreadRad = Math.toRadians(totalSpreadDegrees)}.</li>
 *   <li>Nếu bắn {@code N} viên ({@code N > 1}), góc của viên thứ {@code i} chạy đều từ
 *       {@code baseAngle - spreadRad / 2} đến {@code baseAngle + spreadRad / 2} theo bước
 *       {@code step = spreadRad / (N - 1)}.</li>
 *   <li>Vận tốc từng viên: \(vx = \cos(\theta) \cdot speed,\; vy = \sin(\theta) \cdot speed\).</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP áp dụng:</b>
 * <ul>
 *   <li><b>Strategy Pattern + Reusability:</b> Chỉ một class {@code SpreadShotAttack} nhưng tái sử dụng
 *       được cho cả Phase 1 (bắn 3 tia hẹp) lẫn Phase 2 (bắn 5 tia rộng hơn) chỉ bằng cách truyền
 *       tham số khác nhau vào constructor!</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn Boss bắn vòng tròn 360 độ (12 viên quanh người): truyền
 *       {@code new SpreadShotAttack(12, 330.0, 220.0, 7.0)}.</li>
 * </ul>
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
