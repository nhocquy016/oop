package entities;

import core.MonsterContext;
import core.Waypoint;
import java.util.Collections;
import java.util.List;

// Interface quy định cách di chuyển cho từng loại quái
public interface MovementStrategy {

    // Cập nhật vị trí mới cho quái trong frame hiện tại
    void move(Monster self, double dt, MonsterContext ctx);

    // Trả về danh sách các điểm đường đi A* còn lại để vẽ debug (mặc định rỗng)
    default List<Waypoint> getDebugPath() {
        return Collections.emptyList();
    }

    // Kiểm tra quái đã phát hiện nhân vật chưa (mặc định true; quái canh khu vực trả về false khi đang chờ)
    default boolean isAggroed() {
        return true;
    }
}
