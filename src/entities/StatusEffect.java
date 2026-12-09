package entities;

import core.MonsterContext;

// Interface cho các hiệu ứng trạng thái tạm thời gắn lên quái (làm chậm, thiêu đốt...)
public interface StatusEffect {

    // Cập nhật thời gian hiệu lực và áp dụng hiệu ứng lên quái trong frame hiện tại
    void updateEffect(Monster target, double dt, MonsterContext ctx);

    // Hệ số nhân tốc độ chạy khi hiệu ứng còn tác dụng (0.0 = đứng im, 1.0 = bình thường)
    double getSpeedMultiplier();

    // Kiểm tra hiệu ứng đã hết giờ chưa để gỡ bỏ khỏi quái
    boolean isExpired();

    // Tên ngắn gọn của hiệu ứng (SLOW, BURN...)
    String getEffectName();
}
