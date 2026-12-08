package core;

/**
 * Tọa độ điểm dừng (Waypoint) 2D bất biến trên lộ trình tìm đường A* ({@link systems.AStarPathfinder}).
 */
public final class Waypoint {

    private final double x;
    private final double y;

    public Waypoint(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    @Override
    public String toString() {
        return String.format("(%.1f, %.1f)", x, y);
    }
}
