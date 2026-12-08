package entities;

import core.MonsterContext;

/**
 * Chiến lược tấn công cận chiến (dùng cho Chaser, Runner, Tank).
 *
 * <p><b>1. Tác dụng & Logic hồi chiêu (Cooldown theo Delta Time):</b>
 * <ul>
 *   <li>Mỗi đối tượng {@code MeleeAttack} tự giữ biến {@code cooldownTimer} (giây).</li>
 *   <li>Mỗi frame trừ {@code cooldownTimer -= dt}. Nhờ dùng {@code dt} thay vì đếm số frame,
 *       tốc độ đánh của quái luôn chính xác bất kể máy chạy 30 FPS hay 144 FPS!</li>
 *   <li>Khi {@code cooldownTimer <= 0} VÀ khoảng cách tới mục tiêu nhỏ hơn hoặc bằng
 *       {@code self.getAttackRange()}, quái gọi {@code ctx.dealMeleeDamage(self.getDamage())}
 *       rồi đặt lại {@code cooldownTimer = self.getAttackCooldown()}.</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP áp dụng:</b>
 * <ul>
 *   <li><b>Encapsulation & Strategy Pattern:</b> Biến {@code cooldownTimer} là {@code private},
 *       nằm gọn trong chiến lược tấn công của từng con quái (mỗi con quái giữ 1 instance riêng).</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn đổi tốc độ ra đòn hay tầm chém của quái: chỉnh {@code attackCooldown} và
 *       {@code attackRange} trong {@link data.MonsterStats}.</li>
 * </ul>
 */
public class MeleeAttack implements AttackStrategy {

    private double cooldownTimer = 0.0;

    @Override
    public void attack(Monster self, double dt, MonsterContext ctx) {
        if (self == null || ctx == null || dt < 0) {
            return;
        }

        if (cooldownTimer > 0.0) {
            cooldownTimer = Math.max(0.0, cooldownTimer - dt);
        }

        if (cooldownTimer <= 0.0) {
            double dist = self.distanceTo(ctx.getTargetX(), ctx.getTargetY());
            // Đo khoảng cách tới MÉP hitbox của nhân vật (trừ targetRadius).
            // Lý do: Khi quái và nhân vật không được đè lên nhau, khoảng cách hai tâm luôn >= (rQuái + rNgười).
            // Nếu không trừ targetRadius, quái to (như Tank r=24, range=32) đứng sát người (r=14 -> tâm cách 38)
            // sẽ không bao giờ đánh trúng được! Khi targetRadius=0, phép tính vẫn giữ nguyên như cũ.
            double distToTargetEdge = Math.max(0.0, dist - ctx.getTargetRadius());
            if (distToTargetEdge <= self.getAttackRange()) {
                ctx.dealMeleeDamage(self.getDamage());
                cooldownTimer = self.getAttackCooldown();
            }
        }
    }
}
