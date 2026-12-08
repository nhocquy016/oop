package entities;

import core.MonsterContext;

/**
 * Lớp cha trừu tượng cho mọi thực thể có vị trí và hitbox hình tròn trên bản đồ 2D Top-Down.
 *
 * <p><b>1. Tác dụng:</b>
 * Quản lý tọa độ tâm {@code (x, y)}, bán kính va chạm {@code radius}, trạng thái sống/chết
 * {@code alive}, và các phép toán khoảng cách / kiểm tra va chạm hình tròn.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Abstraction (Tính trừu tượng):</b> Lớp {@code abstract} định nghĩa phương thức
 *       trừu tượng {@link #update(double, MonsterContext)} — buộc mọi lớp con (như {@link Monster},
 *       hoặc sau này là {@code Player}, {@code Projectile}) đều phải tự cài đặt cách cập nhật theo frame.</li>
 *   <li><b>Inheritance (Tính kế thừa):</b> Dùng chung logic vị trí và hitbox thay vì viết lại ở từng lớp.</li>
 *   <li><b>Encapsulation (Tính đóng gói):</b> Trạng thái {@code alive} chỉ thay đổi qua các hàm
 *       kiểm soát hợp lệ của lớp con hoặc {@code setPosition}, tránh sửa bừa bãi.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Nếu thành viên làm {@code Player} hoặc {@code Projectile} muốn tái sử dụng hitbox hình tròn,
 *       chỉ cần cho lớp đó {@code extends Entity}.</li>
 * </ul>
 */
public abstract class Entity {

    /** Tọa độ tâm thực thể theo trục X (đơn vị: pixel). */
    protected double x;

    /** Tọa độ tâm thực thể theo trục Y (đơn vị: pixel). */
    protected double y;

    /** Bán kính vùng va chạm hình tròn (đơn vị: pixel). */
    protected double radius;

    /** Cờ đánh dấu thực thể còn tồn tại trên bản đồ hay đã bị tiêu diệt. */
    protected boolean alive;

    protected Entity(double x, double y, double radius) {
        if (radius < 0) {
            throw new IllegalArgumentException("Ban kinh hitbox khong duoc am: " + radius);
        }
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.alive = true;
    }

    /**
     * Cập nhật trạng thái thực thể sau mỗi khung hình (frame).
     *
     * @param dt  delta time — thời gian trôi qua giữa 2 frame (tính bằng giây, ví dụ 0.016s cho 60 FPS)
     * @param ctx cổng giao tiếp với thế giới bên ngoài
     */
    public abstract void update(double dt, MonsterContext ctx);

    /**
     * Tính BÌNH PHƯƠNG khoảng cách Euclid từ tâm thực thể đến điểm {@code (tx, ty)}.
     *
     * <p><b>Tại sao dùng bình phương khoảng cách?</b>
     * Hàm {@code Math.sqrt(...)} khá tốn CPU khi hàng trăm con quái kiểm tra va chạm mỗi frame.
     * Khi chỉ cần so sánh hai khoảng cách, so sánh \(d^2\) cho kết quả chính xác y hệt so sánh \(d\).
     *
     * @param tx tọa độ X của điểm đích
     * @param ty tọa độ Y của điểm đích
     * @return \((x - tx)^2 + (y - ty)^2\)
     */
    public double distanceSquaredTo(double tx, double ty) {
        double dx = this.x - tx;
        double dy = this.y - ty;
        return dx * dx + dy * dy;
    }

    /**
     * Tính khoảng cách Euclid thực tế (pixel) từ tâm thực thể đến điểm {@code (tx, ty)}.
     * Dùng khi cần độ dài chính xác để chuẩn hóa vector hoặc kiểm tra tầm đánh.
     *
     * @param tx tọa độ X của điểm đích
     * @param ty tọa độ Y của điểm đích
     * @return \(\sqrt{(x - tx)^2 + (y - ty)^2}\)
     */
    public double distanceTo(double tx, double ty) {
        return Math.sqrt(distanceSquaredTo(tx, ty));
    }

    /**
     * Kiểm tra thực thể này có chạm (giao nhau) với một hình tròn bất kỳ {@code (cx, cy, cr)} hay không.
     *
     * <p><b>Logic toán học:</b> Hai hình tròn chạm nhau khi và chỉ khi khoảng cách giữa 2 tâm
     * nhỏ hơn hoặc bằng tổng 2 bán kính:
     * \(dx^2 + dy^2 \le (r_1 + r_2)^2\).
     *
     * @param cx tâm X hình tròn cần kiểm tra
     * @param cy tâm Y hình tròn cần kiểm tra
     * @param cr bán kính hình tròn cần kiểm tra
     * @return {@code true} nếu đang giao nhau và cả thực thể còn sống
     */
    public boolean intersectsCircle(double cx, double cy, double cr) {
        if (!alive || cr < 0) {
            return false;
        }
        double sumRadius = this.radius + cr;
        return distanceSquaredTo(cx, cy) <= sumRadius * sumRadius;
    }

    /**
     * Kiểm tra thực thể này có va chạm với một {@link Entity} khác hay không.
     *
     * @param other thực thể khác
     * @return {@code true} nếu cả hai còn sống và vùng tròn giao nhau (kể cả chạm mép)
     */
    public boolean intersects(Entity other) {
        if (other == null || !other.isAlive()) {
            return false;
        }
        return intersectsCircle(other.getX(), other.getY(), other.getRadius());
    }

    /**
     * Kiểm tra thực thể này có ĐÈ CHỒNG LẤN thực sự (lấn vào bên trong) một hình tròn khác hay không.
     *
     * <p><b>Phân biệt {@code intersectsCircle} và {@code overlapsCircle}:</b>
     * <ul>
     *   <li>{@link #intersectsCircle}: dùng dấu {@code <=} (chạm đúng mép cũng tính là va chạm,
     *       phù hợp kiểm tra đạn trúng hay đánh trúng).</li>
     *   <li>{@code overlapsCircle}: dùng dấu {@code <} trừ sai số {@code 1e-6} (chỉ trả về
     *       {@code true} khi 2 hitbox thực sự lấn sâu vào nhau, không báo nhầm khi 2 vật đang đứng sát mép).</li>
     * </ul>
     *
     * @param cx tâm X hình tròn cần kiểm tra
     * @param cy tâm Y hình tròn cần kiểm tra
     * @param cr bán kính hình tròn cần kiểm tra
     * @return {@code true} nếu vùng tròn lấn vào bên trong nhau
     */
    public boolean overlapsCircle(double cx, double cy, double cr) {
        if (!alive || cr < 0) {
            return false;
        }
        double sumRadius = this.radius + cr;
        if (sumRadius <= 1e-6) {
            return false;
        }
        double threshold = sumRadius - 1e-6;
        return distanceSquaredTo(cx, cy) < threshold * threshold;
    }

    /**
     * Kiểm tra hai {@link Entity} khác nhau có đang đè chồng lên nhau hay không.
     *
     * @param other thực thể khác
     * @return {@code true} nếu hai thực thể khác nhau, cùng còn sống và đang đè chồng lên nhau
     */
    public boolean overlaps(Entity other) {
        if (other == null || other == this || !other.isAlive()) {
            return false;
        }
        return overlapsCircle(other.getX(), other.getY(), other.getRadius());
    }

    /**
     * Trả về "khối lượng va chạm" của thực thể khi bị đẩy tách ra.
     *
     * <p><b>Ý nghĩa vật lý & OOP:</b>
     * Khối lượng tỷ lệ với diện tích hình tròn (\(r^2\)), giúp quái to (như {@code TANK},
     * {@code FROST_BOSS}) ít bị xê dịch hơn khi đụng phải quái nhỏ ({@code RUNNER}).
     * Các lớp con có thể ghi đè (override) hàm này nếu muốn nặng hơn nữa.
     *
     * @return giá trị khối lượng dương (\(\ge 1.0\))
     */
    public double getCollisionMass() {
        return Math.max(1.0, radius * radius);
    }

    /**
     * Đẩy tách hai thực thể đang chồng lấn nhau ra hai phía ngược nhau dọc theo trục nối hai tâm.
     *
     * <p><b>Logic toán học:</b>
     * <ol>
     *   <li>Tính vector từ {@code other} sang {@code this}: \((dx, dy) = (x_1 - x_2,\; y_1 - y_2)\).</li>
     *   <li>Nếu \(dist < r_1 + r_2\), độ lấn là \(overlap = (r_1 + r_2) - dist\).</li>
     *   <li>Chia lực đẩy theo tỉ lệ nghịch khối lượng:
     *       \(\text{share}_1 = \frac{m_2}{m_1 + m_2}\), \(\text{share}_2 = \frac{m_1}{m_1 + m_2}\).
     *       Thực thể nhẹ hơn sẽ bị đẩy ra xa hơn!</li>
     *   <li>Nếu hai tâm trùng khít hoàn toàn (\(dist^2 \le 10^{-12}\)), dùng {@code System.identityHashCode}
     *       để tách theo hướng cố định trái/phải, tránh chia cho 0 gây {@code NaN}.</li>
     * </ol>
     *
     * @param other thực thể còn lại cần tách
     * @return {@code true} nếu có xảy ra chồng lấn và vị trí đã được đẩy tách
     */
    public boolean resolveOverlapWithEntity(Entity other) {
        if (other == null || other == this || !this.alive || !other.alive) {
            return false;
        }

        double dx = this.x - other.x;
        double dy = this.y - other.y;
        double distSq = dx * dx + dy * dy;
        double minDist = this.radius + other.radius;
        double threshold = minDist - 1e-7;

        if (minDist <= 0.0 || distSq >= threshold * threshold) {
            return false;
        }

        double dist;
        double nx;
        double ny;
        if (distSq > 1e-12) {
            dist = Math.sqrt(distSq);
            nx = dx / dist;
            ny = dy / dist;
        } else {
            // Hai tâm trùng khít: chọn hướng tách xác định để tránh lỗi 0/0 = NaN
            dist = 0.0;
            nx = (System.identityHashCode(this) >= System.identityHashCode(other)) ? 1.0 : -1.0;
            ny = 0.0;
        }

        double overlap = minDist - dist;
        double m1 = this.getCollisionMass();
        double m2 = other.getCollisionMass();
        double totalMass = m1 + m2;
        double share1 = m2 / totalMass;
        double share2 = m1 / totalMass;

        this.x += nx * overlap * share1;
        this.y += ny * overlap * share1;
        other.x -= nx * overlap * share2;
        other.y -= ny * overlap * share2;
        return true;
    }

    /**
     * Đẩy thực thể này ra khỏi một vật thể hình tròn đứng yên bất động (ví dụ hitbox Nhân vật hoặc tảng đá).
     *
     * <p>Khác với {@link #resolveOverlapWithEntity(Entity)}, vật thể đứng yên không bị dịch chuyển,
     * nên thực thể này sẽ nhận toàn bộ 100% độ đẩy {@code overlap}.
     *
     * @param cx tâm X của hình tròn tĩnh
     * @param cy tâm Y của hình tròn tĩnh
     * @param cr bán kính của hình tròn tĩnh
     * @return {@code true} nếu có chồng lấn và thực thể đã bị đẩy ra ngoài
     */
    public boolean resolveOverlapWithStaticCircle(double cx, double cy, double cr) {
        if (!alive || cr < 0.0) {
            return false;
        }

        double dx = this.x - cx;
        double dy = this.y - cy;
        double distSq = dx * dx + dy * dy;
        double minDist = this.radius + cr;
        double threshold = minDist - 1e-7;

        if (minDist <= 0.0 || distSq >= threshold * threshold) {
            return false;
        }

        double dist;
        double nx;
        double ny;
        if (distSq > 1e-12) {
            dist = Math.sqrt(distSq);
            nx = dx / dist;
            ny = dy / dist;
        } else {
            dist = 0.0;
            nx = 1.0;
            ny = 0.0;
        }

        double overlap = minDist - dist;
        this.x += nx * overlap;
        this.y += ny * overlap;
        return true;
    }

    /**
     * Giữ toàn bộ hitbox của thực thể nằm gọn trong khung giới hạn của bản đồ {@code [minX, maxX] x [minY, maxY]}.
     *
     * @param minX biên trái bản đồ
     * @param minY biên trên bản đồ
     * @param maxX biên phải bản đồ
     * @param maxY biên dưới bản đồ
     */
    public void clampToBounds(double minX, double minY, double maxX, double maxY) {
        if (maxX - minX >= 2.0 * radius) {
            this.x = Math.max(minX + radius, Math.min(maxX - radius, this.x));
        }
        if (maxY - minY >= 2.0 * radius) {
            this.y = Math.max(minY + radius, Math.min(maxY - radius, this.y));
        }
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /**
     * Đặt lại vị trí trực tiếp cho thực thể (ví dụ khi khởi tạo hoặc dịch chuyển).
     */
    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getRadius() {
        return radius;
    }

    public boolean isAlive() {
        return alive;
    }
}
