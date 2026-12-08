package systems;

import core.MonsterContext;
import entities.Monster;
import entities.Obstacle;
import java.util.List;

/**
 * Hệ thống giải quyết va chạm đa lượt (Multi-pass Collision Solver) cho cả bầy quái vật.
 *
 * <p><b>1. Tác dụng & Tại sao cần chạy nhiều lượt (tối đa {@value #MAX_ITERATIONS} iterations, có thoát sớm)?</b>
 * Khi hàng chục con quái bu quanh người chơi hoặc kẹt sát góc tường cùng lúc:
 * nếu chỉ tách từng cặp 1 lần, việc đẩy con A ra khỏi con B có thể làm con A chớm đụng con C
 * hoặc chạm mép tường. Lặp tối đa {@value #MAX_ITERATIONS} lượt với cơ chế <b>thoát sớm (early exit)</b>
 * giúp đạt cả hai mục tiêu: bình thường chỉ mất 1–2 lượt đã xong, còn khi quái sinh dồn cục
 * thành một đám vẫn tách rời hoàn toàn (không chồng lên nhau, không đè nhân vật, không lọt tường).
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Single Responsibility Principle (SRP):</b> {@link Monster} xử lý hành vi của riêng
 *       từng con; {@code MonsterCollisionSystem} trong package {@code systems} chịu trách nhiệm
 *       điều phối va chạm cấp toàn cục cho cả danh sách quái trong Game Loop.</li>
 *   <li><b>Polymorphism:</b> Duyệt {@link Obstacle} qua interface chung nên hoạt động với mọi loại
 *       địa hình ({@code RectObstacle}, {@code CircleObstacle}, hay Tile của thành viên khác).</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Trong vòng lặp game chính của nhóm, sau khi gọi {@code monster.update(dt, ctx)} cho toàn bộ
 *       quái, chỉ cần gọi 1 dòng: {@code MonsterCollisionSystem.resolveAll(monsters, ctx, 0, 0, mapW, mapH)}.</li>
 *   <li>Nếu game có hàng nghìn quái cần tối ưu tốc độ hơn \(O(N^2)\), có thể thay vòng lặp cặp
 *       bên trong bằng Spatial Hash Grid mà không cần đổi chữ ký hàm {@code resolveAll}.</li>
 * </ul>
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
