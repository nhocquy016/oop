package entities;

import core.MonsterContext;

/**
 * Chiến lược tấn công cận chiến: đếm ngược hồi chiêu theo {@code dt} và gây sát thương
 * khi khoảng cách tới mép hitbox mục tiêu nằm trong {@code attackRange}.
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
