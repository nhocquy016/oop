package systems;

import core.MonsterContext;
import entities.Monster;
import entities.Obstacle;
import java.util.List;

/**
 * Hệ thống giải quyết va chạm đa lượt (tối đa {@value #MAX_ITERATIONS} lượt, tự thoát sớm
 * khi hết va chạm) cho toàn bộ đàn quái vật: tách Quái–Quái, Quái–Nhân vật, Quái–Địa hình
 * và giữ trong giới hạn bản đồ.
 */
public final class MonsterCollisionSystem {

    private static final int MAX_ITERATIONS = 128;

    private MonsterCollisionSystem() {
        // Lớp tiện ích hệ thống tĩnh, không cần khởi tạo đối tượng
    }

    /**
     * Giải quyết va chạm cho toàn bộ danh sách quái vật (không giới hạn biên bản đồ).
     *
     * @param monsters danh sách quái vật đang hoạt động
     * @param ctx      ngữ cảnh thế giới cung cấp vị trí/bán kính nhân vật và danh sách địa hình
     */
    public static void resolveAll(List<Monster> monsters, MonsterContext ctx) {
        resolveAll(monsters, ctx, 0.0, 0.0, 0.0, 0.0);
    }

    /**
     * Giải quyết va chạm cho toàn bộ danh sách quái vật và giữ mọi con nằm trong khung bản đồ.
     *
     * <p><b>Thứ tự tách trong mỗi lượt (rất quan trọng):</b>
     * <ol>
     *   <li>Quái vs Quái (tách cặp theo trọng lượng).</li>
     *   <li>Quái vs Nhân vật (đẩy quái ra ngoài hitbox người chơi).</li>
     *   <li>Quái vs Địa hình ({@link Obstacle}) — chạy sau cùng để địa hình luôn bất khả xâm phạm.</li>
     *   <li>Giới hạn biên bản đồ ({@code clampToBounds}) nếu có truyền khung bản đồ hợp lệ.</li>
     * </ol>
     *
     * @param monsters danh sách quái vật đang hoạt động
     * @param ctx      ngữ cảnh thế giới
     * @param minX     biên trái bản đồ
     * @param minY     biên trên bản đồ
     * @param maxX     biên phải bản đồ (nếu {@code maxX <= minX} hoặc {@code maxY <= minY} sẽ bỏ qua clamp biên)
     * @param maxY     biên dưới bản đồ
     */
    public static void resolveAll(
            List<Monster> monsters,
            MonsterContext ctx,
            double minX,
            double minY,
            double maxX,
            double maxY) {
        if (monsters == null || monsters.isEmpty()) {
            return;
        }

        boolean hasBounds = (maxX > minX) && (maxY > minY);
        double targetX = (ctx != null) ? ctx.getTargetX() : 0.0;
        double targetY = (ctx != null) ? ctx.getTargetY() : 0.0;
        double targetRadius = (ctx != null) ? ctx.getTargetRadius() : 0.0;
        Iterable<? extends Obstacle> obstacles = (ctx != null) ? ctx.getObstacles() : null;

        for (int iter = 0; iter < MAX_ITERATIONS; iter++) {
            boolean moved = false;

            // 1. Tách từng cặp quái vật (Monster vs Monster)
            int size = monsters.size();
            for (int i = 0; i < size; i++) {
                Monster m1 = monsters.get(i);
                if (m1 == null || !m1.isAlive()) {
                    continue;
                }
                for (int j = i + 1; j < size; j++) {
                    Monster m2 = monsters.get(j);
                    if (m2 != null && m2.isAlive() && m1.resolveOverlapWithEntity(m2)) {
                        moved = true;
                    }
                }
            }

            // 2. Tách từng con quái khỏi Nhân vật, Địa hình và giữ trong biên bản đồ
            for (int i = 0; i < size; i++) {
                Monster m = monsters.get(i);
                if (m == null || !m.isAlive()) {
                    continue;
                }

                if (targetRadius > 0.0 && m.resolveOverlapWithStaticCircle(targetX, targetY, targetRadius)) {
                    moved = true;
                }

                if (obstacles != null) {
                    for (Obstacle obs : obstacles) {
                        if (obs != null && obs.resolveCollision(m)) {
                            moved = true;
                        }
                    }
                }

                if (hasBounds) {
                    m.clampToBounds(minX, minY, maxX, maxY);
                }
            }

            // Thoát sớm ngay khi không còn bất kỳ va chạm chồng lấn nào
            if (!moved) {
                break;
            }
        }
    }
}
