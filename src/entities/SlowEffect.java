package entities;

import core.MonsterContext;

// Hiệu ứng làm chậm do băng tuyết: giảm tốc độ chạy của quái theo speedMultiplier trong vài giây
public class SlowEffect implements StatusEffect {

    private final double speedMultiplier;
    private double remainingDuration;

    public SlowEffect(double speedMultiplier, double durationSeconds) {
        // Kẹp giá trị an toàn trong [0.0, 1.0] để tránh tốc độ âm (quái chạy giật lùi) hoặc > 1.0
        this.speedMultiplier = Math.max(0.0, Math.min(1.0, speedMultiplier));
        this.remainingDuration = Math.max(0.0, durationSeconds);
    }

    @Override
    public void updateEffect(Monster target, double dt, MonsterContext ctx) {
        if (dt <= 0 || isExpired()) {
            return;
        }
        remainingDuration = Math.max(0.0, remainingDuration - dt);
    }

    @Override
    public double getSpeedMultiplier() {
        // Khi hiệu ứng đã hết hạn, trả về 1.0 để không làm chậm thêm nữa
        return isExpired() ? 1.0 : speedMultiplier;
    }

    @Override
    public boolean isExpired() {
        return remainingDuration <= 0.0;
    }

    @Override
    public String getEffectName() {
        return "SLOW";
    }
}
