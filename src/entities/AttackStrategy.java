package entities;

import core.MonsterContext;

/**
 * Chiến lược tấn công (Strategy Pattern) cho quái vật.
 *
 * <p><b>1. Tác dụng:</b>
 * Định nghĩa cách một con quái gây sát thương hoặc tung chiêu (đánh cận chiến, bắn 1 viên đạn,
 * bắn tỏa nhiều viên...). Mỗi con quái có một {@code AttackStrategy} riêng và có thể
 * thay đổi chiến lược này lúc đang chạy (ví dụ {@link BossMonster} đổi chiêu khi sang Phase 2).
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Strategy Pattern:</b> Tách hoàn toàn thuật toán tấn công và bộ đếm hồi chiêu (cooldown)
 *       ra khỏi class {@link Monster}.</li>
 *   <li><b>Polymorphism:</b> {@code Monster.update()} chỉ gọi {@code attackStrategy.attack(this, dt, ctx)}
 *       mà không cần {@code if/else} xem đây là quái cận chiến hay quái bắn xa.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn thêm chiêu mới (như tự nổ khi áp sát, hoặc bắn tia laser): tạo class mới
 *       {@code implements AttackStrategy}.</li>
 * </ul>
 */
public interface AttackStrategy {

    /**
     * Cập nhật hồi chiêu (cooldown) và thực hiện tấn công nếu đủ điều kiện về tầm đánh và thời gian.
     *
     * @param self chính con quái đang tấn công
     * @param dt   delta time (giây)
     * @param ctx  cổng ngữ cảnh để báo sát thương hoặc tạo đạn
     */
    void attack(Monster self, double dt, MonsterContext ctx);
}
