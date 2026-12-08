package entities;

import core.MonsterContext;
import core.Waypoint;
import java.util.Collections;
import java.util.List;

/**
 * Giao diện chiến lược di chuyển cho quái vật (cập nhật vị trí theo {@code dt} và trả về
 * lộ trình phục vụ hiển thị/debug nếu có).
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

    /**
     * Cho biết quái vật đã phát hiện mục tiêu và được phép tấn công hay chưa.
     *
     * @return {@code true} nếu đã phát hiện mục tiêu (mặc định {@code true})
     */
    default boolean isAggroed() {
        return true;
    }
}
