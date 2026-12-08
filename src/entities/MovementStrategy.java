package entities;

import core.MonsterContext;
import core.Waypoint;
import java.util.Collections;
import java.util.List;

/**
 * Chiến lược di chuyển (Strategy Pattern) cho quái vật.
 *
 * <p><b>1. Tác dụng:</b>
 * Đóng gói thuật toán di chuyển thành một đối tượng riêng biệt thay vì viết cứng
 * trong {@link Monster}. Nhờ vậy các loại quái khác nhau có thể dùng chung hoặc thay đổi
 * cách di chuyển ngay cả khi game đang chạy.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Strategy Pattern + Composition (Hợp thành):</b> {@link Monster} "có một" (HAS-A)
 *       {@code MovementStrategy} thay vì "là một" (IS-A) từng lớp di chuyển cứng nhắc.</li>
 *   <li><b>Single Responsibility Principle (SRP):</b> Tách riêng logic toán học di chuyển
 *       khỏi logic máu, sát thương và render.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn tạo quái đi lượn hình sin hoặc lao thẳng (Dash) định kỳ: tạo class mới
 *       {@code DashMovement implements MovementStrategy} rồi gán cho quái trong {@link MonsterFactory}.</li>
 * </ul>
 */
public interface MovementStrategy {

    /**
     * Tính toán và cập nhật tọa độ {@code (x, y)} mới của quái vật trong frame hiện tại.
     *
     * @param self chính con quái đang thực hiện di chuyển
     * @param dt   delta time (giây)
     * @param ctx  ngữ cảnh để đọc vị trí mục tiêu {@code (getTargetX(), getTargetY())}
     */
    void move(Monster self, double dt, MonsterContext ctx);

    /**
     * Trả về danh sách các điểm dừng ({@link Waypoint}) còn lại trên đường đi A* để phục vụ
     * vẽ minh họa/debug (mặc định rỗng đối với chiến lược không dùng đường dẫn đa điểm).
     *
     * @return danh sách chỉ đọc các {@link Waypoint} phía trước
     */
    default List<Waypoint> getDebugPath() {
        return Collections.emptyList();
    }
}
