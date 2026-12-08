package entities;

import core.MonsterContext;

/**
 * Giao diện chiến lược tấn công cho quái vật (đánh cận chiến, bắn đơn, bắn tỏa...).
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
