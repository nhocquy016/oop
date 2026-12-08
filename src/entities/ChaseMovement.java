package entities;

import core.MonsterContext;

/**
 * Chiến lược di chuyển đuổi thẳng theo mục tiêu (dùng cho Chaser, Runner, Tank, Frost Boss).
 *
 * <p><b>1. Tác dụng & Logic toán học (Chuẩn hóa Vector):</b>
 * <ul>
 *   <li>Tính hiệu tọa độ từ quái đến người chơi: \(dx = targetX - x\), \(dy = targetY - y\).</li>
 *   <li>Tính độ dài vector: \(dist = \sqrt{dx^2 + dy^2}\).</li>
 *   <li><b>Tại sao phải chuẩn hóa (chia cho {@code dist})?</b>
 *       Nếu cộng thẳng \(dx, dy\) hoặc đi theo \(\pm speed \times dt\) trên cả 2 trục,
 *       quái đi chéo sẽ nhanh hơn đi ngang/dọc \(\sqrt{2} \approx 1.414\) lần!
 *       Vector đơn vị \((ux, uy) = (dx / dist,\; dy / dist)\) có độ dài luôn bằng 1,
 *       đảm bảo quái luôn chạy đúng tốc độ {@code self.getEffectiveSpeed()} theo mọi hướng 360 độ.</li>
 *   <li><b>Chống lỗi chia cho 0 (NaN) và giật lắc:</b>
 *       Nếu {@code dist < 1e-6} (quái đã trùng tâm người chơi), dừng ngay để tránh {@code 0.0 / 0.0 = NaN}.
 *       Ngoài ra bước nhảy {@code step = Math.min(dist, speed * dt)} giúp quái không vượt quá mục tiêu rồi giật qua lại.</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP áp dụng:</b>
 * <ul>
 *   <li><b>Strategy Pattern:</b> Cài đặt {@link MovementStrategy}, tái sử dụng cho nhiều loại quái khác nhau.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Đây là hành vi không lưu trạng thái riêng (stateless), có thể gắn cho bất kỳ quái cận chiến nào.</li>
 * </ul>
 */
public class ChaseMovement implements MovementStrategy {

    @Override
    public void move(Monster self, double dt, MonsterContext ctx) {
        if (self == null || ctx == null || dt <= 0) {
            return;
        }

        double dx = ctx.getTargetX() - self.getX();
        double dy = ctx.getTargetY() - self.getY();
        double dist = Math.sqrt(dx * dx + dy * dy);

        // Bảo vệ tránh chia cho 0 sinh ra NaN khi quái đã nằm đè lên tâm người chơi
        if (dist < 1e-6) {
            return;
        }

        double step = Math.min(dist, self.getEffectiveSpeed() * dt);
        double ux = dx / dist;
        double uy = dy / dist;

        self.setPosition(self.getX() + ux * step, self.getY() + uy * step);
    }
}
