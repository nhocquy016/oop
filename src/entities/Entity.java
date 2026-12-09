package entities;

import core.MonsterContext;

// Lớp cha chung cho các thực thể có tọa độ (x, y), bán kính hitbox tròn và kiểm tra va chạm
public abstract class Entity {

    protected double x;
    protected double y;
    protected double radius;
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

    // Cập nhật trạng thái thực thể mỗi frame theo delta time dt (giây)
    public abstract void update(double dt, MonsterContext ctx);

    // Tính bình phương khoảng cách tới (tx, ty) để so sánh nhanh mà không cần căn bậc 2
    public double distanceSquaredTo(double tx, double ty) {
        double dx = this.x - tx;
        double dy = this.y - ty;
        return dx * dx + dy * dy;
    }

    // Tính khoảng cách thực tế (pixel) tới (tx, ty)
    public double distanceTo(double tx, double ty) {
        return Math.sqrt(distanceSquaredTo(tx, ty));
    }

    // Kiểm tra có chạm vùng tròn (cx, cy, cr) hay không (kể cả chạm mép)
    public boolean intersectsCircle(double cx, double cy, double cr) {
        if (!alive || cr < 0) {
            return false;
        }
        double sumRadius = this.radius + cr;
        return distanceSquaredTo(cx, cy) <= sumRadius * sumRadius;
    }

    // Kiểm tra có va chạm với thực thể khác hay không
    public boolean intersects(Entity other) {
        if (other == null || !other.isAlive()) {
            return false;
        }
        return intersectsCircle(other.getX(), other.getY(), other.getRadius());
    }

    // Kiểm tra có bị lấn sâu vào bên trong vùng tròn (cx, cy, cr) hay không (không tính chạm mép)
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

    // Kiểm tra 2 thực thể có đang đè chồng lên nhau không
    public boolean overlaps(Entity other) {
        if (other == null || other == this || !other.isAlive()) {
            return false;
        }
        return overlapsCircle(other.getX(), other.getY(), other.getRadius());
    }

    // Khối lượng va chạm theo diện tích hình tròn (quái to ít bị đẩy hơn quái nhỏ)
    public double getCollisionMass() {
        return Math.max(1.0, radius * radius);
    }

    // Đẩy tách 2 thực thể đang chồng lấn nhau ra theo tỉ lệ nghịch khối lượng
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

    // Đẩy thực thể này ra khỏi một vật tròn đứng yên (hitbox nhân vật hoặc tảng đá)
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

    // Giữ thực thể nằm gọn trong ranh giới map [minX, maxX] x [minY, maxY]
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

    // Đặt lại vị trí trực tiếp cho thực thể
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
