package entities;

import core.MonsterContext;

/**
 * Hiệu ứng thiêu đốt theo thời gian (Burn / Damage Over Time - DoT).
 *
 * <p><b>1. Tác dụng:</b>
 * Gây sát thương liên tục mỗi giây ({@code damagePerSecond * dt}) cho quái vật trong suốt
 * {@code remainingDuration} giây, không làm chậm tốc độ di chuyển.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Polymorphism:</b> Dùng chung giao diện {@link StatusEffect} với {@link SlowEffect},
 *       nhưng thay vì giảm tốc độ, lớp này gọi {@link Monster#takeDamage(double, MonsterContext)}
 *       mỗi frame.</li>
 *   <li><b>Tính chính xác theo Delta Time:</b> Nếu frame cuối cùng có {@code dt} lớn hơn
 *       {@code remainingDuration} còn lại, hiệu ứng chỉ tính sát thương cho đúng phần thời gian
 *       {@code effectiveDt = Math.min(dt, remainingDuration)} để tổng sát thương không vượt quá mức thiết kế.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn tạo hiệu ứng độc ({@code PoisonEffect}) gây sát thương theo % máu tối đa:
 *       copy cấu trúc lớp này và đổi {@code damagePerSecond} thành {@code target.getMaxHp() * percentPerSec}.</li>
 * </ul>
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
