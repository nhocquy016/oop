package entities;

import core.MonsterContext;

/**
 * Hiệu ứng thiêu đốt theo thời gian (Burn / DoT): trừ máu liên tục mỗi frame theo
 * {@code damagePerSecond * effectiveDt} và tự thông báo chết nếu làm HP về 0.
 */
public class BurnEffect implements StatusEffect {

    private final double damagePerSecond;
    private double remainingDuration;

    /**
     * @param damagePerSecond lượng sát thương gây ra mỗi giây
     * @param durationSeconds thời gian thiêu đốt tính bằng giây
     */
    public BurnEffect(double damagePerSecond, double durationSeconds) {
        this.damagePerSecond = Math.max(0.0, damagePerSecond);
        this.remainingDuration = Math.max(0.0, durationSeconds);
    }

    @Override
    public void updateEffect(Monster target, double dt, MonsterContext ctx) {
        if (dt <= 0 || isExpired() || target == null || !target.isAlive()) {
            return;
        }
        // Chỉ gây sát thương cho đúng khoảng thời gian hiệu ứng còn hiệu lực
        double effectiveDt = Math.min(dt, remainingDuration);
        double dotDamage = damagePerSecond * effectiveDt;

        remainingDuration = Math.max(0.0, remainingDuration - dt);
        if (dotDamage > 0) {
            // Truyền ctx để nếu cháy đến chết thì Monster tự báo onMonsterKilled cho hệ thống
            target.takeDamage(dotDamage, ctx);
        }
    }

    @Override
    public double getSpeedMultiplier() {
        // Thiêu đốt không làm thay đổi tốc độ di chuyển
        return 1.0;
    }

    @Override
    public boolean isExpired() {
        return remainingDuration <= 0.0;
    }

    @Override
    public String getEffectName() {
        return "BURN";
    }
}
