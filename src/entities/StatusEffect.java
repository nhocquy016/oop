package entities;

import core.MonsterContext;

/**
 * Giao diện biểu diễn một hiệu ứng trạng thái tạm thời gắn lên quái vật (làm chậm, thiêu đốt, v.v.).
 *
 * <p><b>1. Tác dụng:</b>
 * Cho phép quái vật mang đồng thời nhiều hiệu ứng khác nhau (ví dụ vừa bị làm chậm bởi băng,
 * vừa bị thiêu đốt mất máu theo thời gian) mà không cần nhồi nhét hàng loạt biến boolean
 * như {@code isFrozen}, {@code isBurning}, {@code freezeTimer}, {@code burnTimer} vào class {@link Monster}.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Polymorphism (Tính đa hình):</b> {@link Monster} chỉ giữ một danh sách
 *       {@code List<StatusEffect>} và gọi {@code effect.updateEffect(...)} đồng nhất cho mọi hiệu ứng.</li>
 *   <li><b>Open/Closed Principle (OCP - chữ O trong SOLID):</b> Muốn thêm hiệu ứng mới
 *       (như {@code PoisonEffect}, {@code StunEffect}), bạn chỉ cần tạo class mới
 *       {@code implements StatusEffect}, KHÔNG cần sửa logic vòng lặp của {@code Monster}.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Tạo class mới ví dụ {@code StunEffect implements StatusEffect}: trả về
 *       {@code getSpeedMultiplier() = 0.0} để làm quái đứng im hoàn toàn trong vài giây.</li>
 * </ul>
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
