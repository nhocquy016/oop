package entities;

import core.MonsterContext;

/**
 * Hiệu ứng làm chậm (Frost Slow) — giảm tốc độ di chuyển của quái vật trong một khoảng thời gian.
 *
 * <p><b>1. Tác dụng:</b>
 * Rất phù hợp chủ đề mùa đông của Winter Survivors: khi người chơi dùng kỹ năng băng/tuyết,
 * gắn {@code SlowEffect} vào quái sẽ khiến tốc độ thực tế giảm theo hệ số {@code speedMultiplier}
 * cho đến khi hết {@code remainingDuration} giây.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Polymorphism & Encapsulation:</b> Cài đặt {@link StatusEffect}; tự đóng gói
 *       bộ đếm {@code remainingDuration} và tự giới hạn {@code speedMultiplier} nằm an toàn trong {@code [0.0, 1.0]}.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Dùng {@code new SlowEffect(0.5, 3.0)} để làm chậm 50% (chạy còn 0.5 lần tốc độ) trong 3 giây.</li>
 *   <li>Nếu truyền {@code speedMultiplier = 0.0}, hiệu ứng trở thành đóng băng đứng im tại chỗ.</li>
 * </ul>
 */
public class SlowEffect implements StatusEffect {

    private final double speedMultiplier;
    private double remainingDuration;

    /**
     * @param speedMultiplier hệ số tốc độ còn lại (0.0 = đứng im, 0.5 = chậm một nửa, 1.0 = bình thường)
     * @param durationSeconds thời gian hiệu lực tính bằng giây
     */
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
