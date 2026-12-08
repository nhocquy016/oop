package entities;

import core.MonsterContext;

/**
 * Giao diện biểu diễn hiệu ứng trạng thái tạm thời gắn lên quái vật (làm chậm, thiêu đốt, v.v.).
 */
public interface StatusEffect {

    /**
     * Cập nhật bộ đếm thời gian và áp dụng tác động của hiệu ứng lên quái vật trong frame hiện tại.
     *
     * @param target quái vật đang chịu hiệu ứng
     * @param dt     thời gian trôi qua trong frame (giây)
     * @param ctx    cổng ngữ cảnh thế giới (dùng để báo chết nếu hiệu ứng rút máu làm quái về 0 HP)
     */
    void updateEffect(Monster target, double dt, MonsterContext ctx);

    /**
     * Hệ số nhân lên tốc độ di chuyển của quái vật khi hiệu ứng còn tác dụng.
     *
     * @return giá trị trong khoảng {@code [0.0, 1.0]} (ví dụ {@code 0.5} là chậm 50%; {@code 1.0} là không ảnh hưởng)
     */
    double getSpeedMultiplier();

    /**
     * @return {@code true} nếu hiệu ứng đã hết thời gian và cần gỡ bỏ khỏi quái vật
     */
    boolean isExpired();

    /**
     * @return tên ngắn gọn của hiệu ứng phục vụ hiển thị/debug (ví dụ {@code "SLOW"}, {@code "BURN"})
     */
    String getEffectName();
}
