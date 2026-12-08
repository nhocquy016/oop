package systems;

import core.MonsterContext;
import entities.Monster;
import entities.Obstacle;
import java.util.List;

// Xử lý va chạm cho cả bầy quái (lặp nhiều lượt có thoát sớm): tách quái với quái, quái với nhân vật, quái với tường/đá và giữ trong map
public final class MonsterCollisionSystem {

    private static final int MAX_ITERATIONS = 128;

    private MonsterCollisionSystem() {
    }

    // Tách va chạm cho cả danh sách quái (không giới hạn biên map)
    public static void resolveAll(List<Monster> monsters, MonsterContext ctx) {
        resolveAll(monsters, ctx, 0.0, 0.0, 0.0, 0.0);
    }

    // Tách va chạm cho cả danh sách quái và giữ mọi con nằm trong biên map [minX, maxX] x [minY, maxY]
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
