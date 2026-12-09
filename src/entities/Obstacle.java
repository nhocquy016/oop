package entities;

// Interface đại diện cho vật cản / địa hình cứng trên map (tường, đá, cây...)
public interface Obstacle {

    // Kiểm tra hình tròn (cx, cy, radius) có bị lấn vào vật cản không (dùng cho A* kiểm tra đường trống)
    boolean overlapsCircle(double cx, double cy, double radius);

    // Kiểm tra một thực thể có đang đè vào vật cản không
    boolean overlaps(Entity entity);

    // Đẩy thực thể ra khỏi vật cản nếu bị chồng lấn (trượt dọc theo bề mặt vật cản)
    boolean resolveCollision(Entity entity);
}
