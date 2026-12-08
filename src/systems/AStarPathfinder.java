package systems;

import core.MonsterContext;
import core.Waypoint;
import entities.Obstacle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Bộ giải thuật tìm đường A* (A-Star Pathfinding) trên không gian 2D Top-Down có vật cản.
 *
 * <p><b>1. Tác dụng &amp; Thuật toán A* chi tiết:</b>
 * <ul>
 *   <li><b>Rời rạc hóa không gian (Grid Discretization):</b> Chia bản đồ liên tục thành lưới ô vuông
 *       cạnh {@code cellSize} (mặc định {@value #DEFAULT_CELL_SIZE}px).</li>
 *   <li><b>Mở rộng vật cản theo bán kính quái (Obstacle Inflation / Clearance):</b>
 *       Mỗi ô được đánh dấu đi qua được nếu tâm ô đó cách mọi {@link Obstacle} tối thiểu
 *       {@code agentRadius + 1.0}. Nhờ đó {@code RUNNER} nhỏ ({@code r=12}) có thể lách qua khe hẹp
 *       mà {@code FROST_BOSS} to ({@code r=36}) sẽ tự động né để đi đường vòng rộng hơn!</li>
 *   <li><b>Hàm đánh giá \(f(n) = g(n) + h(n)\):</b>
 *       <ul>
 *         <li>\(g(n)\): chi phí thực tế từ ô xuất phát tới ô \(n\) (đi ngang/dọc tốn {@code 1.0}, đi chéo tốn \(\sqrt{2}\)).</li>
 *         <li>\(h(n)\): ước lượng chi phí còn lại tới đích bằng <b>Octile Heuristic</b>:
 *             \(h = (\max(|dx|, |dy|) - \min(|dx|, |dy|)) + \sqrt{2} \cdot \min(|dx|, |dy|)\) —
 *             chuẩn xác và chấp nhận được (admissible) cho lưới 8 hướng.</li>
 *       </ul>
 *   <li><b>Chống cắt góc tường (No Corner-Cutting):</b> Khi đi chéo từ {@code (c, r)} sang
 *       {@code (c+dc, r+dr)}, bắt buộc CẢ HAI ô kề ngang/dọc {@code (c+dc, r)} và {@code (c, r+dr)}
 *       cũng phải thông thoáng, tránh quái bị vướng mép tường.</li>
 *   <li><b>Làm mượt đường đi (String-Pulling Smoothing):</b> Sau khi A* tìm được chuỗi ô lưới,
 *       dùng {@link #hasLineOfSight} để bỏ các điểm trung gian thừa thãi, biến đường bậc thang
 *       thành các đoạn thẳng mượt mà qua các góc cua.</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Single Responsibility Principle (SRP):</b> Tách thuật toán đồ thị/lưới ra package
 *       {@code systems} thay vì nhồi vào {@code Monster} hay {@code AStarChaseMovement}.</li>
 *   <li><b>Polymorphism:</b> Làm việc qua {@link Obstacle#overlapsCircle(double, double, double)},
 *       hỗ trợ mọi hình dạng địa hình.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn lưới mịn hơn (cho bản đồ có khe cực nhỏ): giảm {@link #DEFAULT_CELL_SIZE} xuống {@code 12.0}.</li>
 *   <li>Muốn bản đồ cực lớn chạy nhanh hơn: tăng {@link #DEFAULT_CELL_SIZE} lên {@code 24.0} hoặc
 *       tăng {@link #MAX_EXPANDED_NODES}.</li>
 * </ul>
 */
public final class AStarPathfinder {

    public static final double DEFAULT_CELL_SIZE = 16.0;

    private static final double DIAGONAL_COST = Math.sqrt(2.0);
    private static final int MAX_GRID_DIM = 120;
    private static final int MAX_EXPANDED_NODES = 4000;
    private static final double AUTO_BOUNDS_MARGIN = 320.0;

    /** 8 hướng di chuyển trên lưới: 4 hướng thẳng + 4 hướng chéo. */
    private static final int[][] DIRECTIONS = {
        { 1,  0}, {-1,  0}, { 0,  1}, { 0, -1},
        { 1,  1}, { 1, -1}, {-1,  1}, {-1, -1}
    };

    private static final class Node {
        final int col;
        final int row;
        final double gCost;
        final double hCost;
        final double fCost;

        Node(int col, int row, double gCost, double hCost) {
            this.col = col;
            this.row = row;
            this.gCost = gCost;
            this.hCost = hCost;
            this.fCost = gCost + hCost;
        }
    }

    private AStarPathfinder() {
        // Lớp thuật toán tĩnh, không cần khởi tạo instance
    }

    /**
     * Kiểm tra đoạn thẳng nối {@code (x1, y1)} tới {@code (x2, y2)} có thông thoáng (không bị vật cản
     * chắn ngang khi xét khoảng trống bán kính {@code clearanceRadius}) hay không.
     *
     * @param x1              tọa độ X điểm đầu
     * @param y1              tọa độ Y điểm đầu
     * @param x2              tọa độ X điểm cuối
     * @param y2              tọa độ Y điểm cuối
     * @param clearanceRadius bán kính cần thông thoáng quanh tia kiểm tra
     * @param obstacles       danh sách vật cản trên bản đồ
     * @return {@code true} nếu có tầm nhìn/đường đi thẳng không vướng vật cản
     */
    public static boolean hasLineOfSight(
            double x1,
            double y1,
            double x2,
            double y2,
            double clearanceRadius,
            Iterable<? extends Obstacle> obstacles) {
        List<Obstacle> obstacleList = collectObstacles(obstacles);
        return hasLineOfSight(x1, y1, x2, y2, clearanceRadius, obstacleList);
    }

    private static boolean hasLineOfSight(
            double x1,
            double y1,
            double x2,
            double y2,
            double clearanceRadius,
            List<Obstacle> obstacleList) {
        if (obstacleList.isEmpty()) {
            return true;
        }
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dist = Math.hypot(dx, dy);
        if (dist < 1e-6) {
            return true;
        }

        double safeRadius = Math.max(0.0, clearanceRadius);
        // Bước lấy mẫu khoảng 4..8 px để không bỏ lọt tường mỏng
        double stepSize = Math.max(4.0, Math.min(8.0, Math.max(4.0, safeRadius * 0.5)));
        int steps = Math.max(1, (int) Math.ceil(dist / stepSize));

        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double px = x1 + dx * t;
            double py = y1 + dy * t;
            for (Obstacle obs : obstacleList) {
                if (obs.overlapsCircle(px, py, safeRadius)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Tìm đường đi ngắn nhất từ {@code (startX, startY)} tới {@code (goalX, goalY)} bằng thuật toán A*
     * sử dụng kích thước ô lưới mặc định {@value #DEFAULT_CELL_SIZE}px.
     *
     * @param startX      tọa độ X hiện tại của quái
     * @param startY      tọa độ Y hiện tại của quái
     * @param goalX       tọa độ X đích (thường là Player)
     * @param goalY       tọa độ Y đích
     * @param agentRadius bán kính hitbox của quái để né tường không bị kẹt thân
     * @param ctx         ngữ cảnh thế giới cung cấp vật cản và giới hạn bản đồ
     * @return danh sách {@link Waypoint} nối tới đích (rỗng nếu hoàn toàn bị bít kín)
     */
    public static List<Waypoint> findPath(
            double startX,
            double startY,
            double goalX,
            double goalY,
            double agentRadius,
            MonsterContext ctx) {
        return findPath(startX, startY, goalX, goalY, agentRadius, ctx, DEFAULT_CELL_SIZE);
    }

    /**
     * Phiên bản đầy đủ cho phép tùy chỉnh kích thước ô lưới {@code cellSize}.
     */
    public static List<Waypoint> findPath(
            double startX,
            double startY,
            double goalX,
            double goalY,
            double agentRadius,
            MonsterContext ctx,
            double cellSize) {
        List<Obstacle> obstacleList = collectObstacles(ctx != null ? ctx.getObstacles() : null);
        if (obstacleList.isEmpty()) {
            return Collections.singletonList(new Waypoint(goalX, goalY));
        }

        // 1. Xác định khung bản đồ dựng lưới
        double minX;
        double minY;
        double maxX;
        double maxY;
        if (ctx != null && ctx.getWorldMaxX() > ctx.getWorldMinX() && ctx.getWorldMaxY() > ctx.getWorldMinY()) {
            minX = Math.min(ctx.getWorldMinX(), Math.min(startX, goalX) - cellSize);
            minY = Math.min(ctx.getWorldMinY(), Math.min(startY, goalY) - cellSize);
            maxX = Math.max(ctx.getWorldMaxX(), Math.max(startX, goalX) + cellSize);
            maxY = Math.max(ctx.getWorldMaxY(), Math.max(startY, goalY) + cellSize);
        } else {
            minX = Math.min(startX, goalX) - AUTO_BOUNDS_MARGIN;
            minY = Math.min(startY, goalY) - AUTO_BOUNDS_MARGIN;
            maxX = Math.max(startX, goalX) + AUTO_BOUNDS_MARGIN;
            maxY = Math.max(startY, goalY) + AUTO_BOUNDS_MARGIN;
        }

        double baseCellSize = Math.max(4.0, cellSize);
        double effectiveCellSize = Math.max(
                baseCellSize,
                Math.max((maxX - minX) / MAX_GRID_DIM, (maxY - minY) / MAX_GRID_DIM)
        );

        int cols = Math.max(1, (int) Math.ceil((maxX - minX) / effectiveCellSize));
        int rows = Math.max(1, (int) Math.ceil((maxY - minY) / effectiveCellSize));
        double clearance = Math.max(0.0, agentRadius + 1.0);

        // 2. Xây dựng bản đồ lưới đi được (walkable grid) đã mở rộng theo bán kính quái
        boolean[][] walkable = new boolean[cols][rows];
        for (int c = 0; c < cols; c++) {
            double cx = minX + (c + 0.5) * effectiveCellSize;
            for (int r = 0; r < rows; r++) {
                double cy = minY + (r + 0.5) * effectiveCellSize;
                walkable[c][r] = isPointClear(cx, cy, clearance, obstacleList);
            }
        }

        int startCol = clampInt((int) Math.floor((startX - minX) / effectiveCellSize), 0, cols - 1);
        int startRow = clampInt((int) Math.floor((startY - minY) / effectiveCellSize), 0, rows - 1);
        int goalCol = clampInt((int) Math.floor((goalX - minX) / effectiveCellSize), 0, cols - 1);
        int goalRow = clampInt((int) Math.floor((goalY - minY) / effectiveCellSize), 0, rows - 1);

        if (!walkable[startCol][startRow]) {
            int[] snappedStart = findNearestWalkableCell(walkable, cols, rows, startCol, startRow, 5);
            if (snappedStart == null) {
                return Collections.emptyList();
            }
            startCol = snappedStart[0];
            startRow = snappedStart[1];
        }

        boolean goalSnapped = false;
        if (!walkable[goalCol][goalRow]) {
            int[] snappedGoal = findNearestWalkableCell(walkable, cols, rows, goalCol, goalRow, 6);
            if (snappedGoal == null) {
                return Collections.emptyList();
            }
            goalCol = snappedGoal[0];
            goalRow = snappedGoal[1];
            goalSnapped = true;
        }

        // 3. Chạy thuật toán A* 8 hướng với Octile Heuristic
        double[][] gScore = new double[cols][rows];
        boolean[][] closed = new boolean[cols][rows];
        int[][] parentCol = new int[cols][rows];
        int[][] parentRow = new int[cols][rows];

        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                gScore[c][r] = Double.POSITIVE_INFINITY;
                parentCol[c][r] = -1;
                parentRow[c][r] = -1;
            }
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>(new Comparator<Node>() {
            @Override
            public int compare(Node a, Node b) {
                int fCmp = Double.compare(a.fCost, b.fCost);
                return (fCmp != 0) ? fCmp : Double.compare(a.hCost, b.hCost);
            }
        });

        double startH = octileHeuristic(startCol, startRow, goalCol, goalRow);
        gScore[startCol][startRow] = 0.0;
        openSet.add(new Node(startCol, startRow, 0.0, startH));

        int bestFallbackCol = startCol;
        int bestFallbackRow = startRow;
        double bestFallbackH = startH;
        boolean foundGoal = false;
        int expanded = 0;

        while (!openSet.isEmpty() && expanded < MAX_EXPANDED_NODES) {
            Node current = openSet.poll();
            int c = current.col;
            int r = current.row;

            if (closed[c][r]) {
                continue;
            }
            closed[c][r] = true;
            expanded++;

            if (current.hCost < bestFallbackH) {
                bestFallbackH = current.hCost;
                bestFallbackCol = c;
                bestFallbackRow = r;
            }

            if (c == goalCol && r == goalRow) {
                foundGoal = true;
                break;
            }

            for (int[] dir : DIRECTIONS) {
                int dc = dir[0];
                int dr = dir[1];
                int nc = c + dc;
                int nr = r + dr;

                if (nc < 0 || nc >= cols || nr < 0 || nr >= rows) {
                    continue;
                }
                if (!walkable[nc][nr] || closed[nc][nr]) {
                    continue;
                }
                // Chống cắt góc tường khi đi chéo
                if (dc != 0 && dr != 0 && (!walkable[c + dc][r] || !walkable[c][r + dr])) {
                    continue;
                }

                double stepCost = (dc != 0 && dr != 0) ? DIAGONAL_COST : 1.0;
                double tentativeG = gScore[c][r] + stepCost;
                if (tentativeG + 1e-9 < gScore[nc][nr]) {
                    gScore[nc][nr] = tentativeG;
                    parentCol[nc][nr] = c;
                    parentRow[nc][nr] = r;
                    double h = octileHeuristic(nc, nr, goalCol, goalRow);
                    openSet.add(new Node(nc, nr, tentativeG, h));
                }
            }
        }

        // 4. Truy vết ngược từ đích (hoặc ô gần đích nhất nếu đường bị chặn kín) về điểm xuất phát
        int endCol = foundGoal ? goalCol : bestFallbackCol;
        int endRow = foundGoal ? goalRow : bestFallbackRow;
        if (!foundGoal && endCol == startCol && endRow == startRow) {
            return Collections.emptyList();
        }

        List<Waypoint> reversed = new ArrayList<>();
        int curC = endCol;
        int curR = endRow;
        while (curC != -1 && curR != -1) {
            double wx = minX + (curC + 0.5) * effectiveCellSize;
            double wy = minY + (curR + 0.5) * effectiveCellSize;
            reversed.add(new Waypoint(wx, wy));
            if (curC == startCol && curR == startRow) {
                break;
            }
            int pc = parentCol[curC][curR];
            int pr = parentRow[curC][curR];
            curC = pc;
            curR = pr;
        }
        Collections.reverse(reversed);

        // Nếu tới được đích thật và vị trí chính xác của đích không đè tường -> dùng tọa độ đích chính xác
        if (foundGoal && !goalSnapped && isPointClear(goalX, goalY, clearance, obstacleList)) {
            if (!reversed.isEmpty()) {
                reversed.set(reversed.size() - 1, new Waypoint(goalX, goalY));
            } else {
                reversed.add(new Waypoint(goalX, goalY));
            }
        }

        // 5. Làm mượt đường đi (String-Pulling) để loại bỏ các điểm bậc thang dư thừa
        return smoothPath(startX, startY, reversed, clearance, obstacleList);
    }

    /**
     * Thuật toán String-Pulling: từ điểm neo hiện tại, kiểm tra tầm nhìn thẳng tới điểm xa nhất
     * có thể trên lộ trình A* để rút gọn đường đi chỉ còn các góc cua thực sự cần thiết.
     */
    private static List<Waypoint> smoothPath(
            double startX,
            double startY,
            List<Waypoint> rawPath,
            double clearance,
            List<Obstacle> obstacleList) {
        if (rawPath.isEmpty()) {
            return Collections.emptyList();
        }
        if (rawPath.size() == 1) {
            return Collections.unmodifiableList(rawPath);
        }

        List<Waypoint> smoothed = new ArrayList<>();
        double anchorX = startX;
        double anchorY = startY;
        int idx = 0;

        while (idx < rawPath.size()) {
            int farthest = idx;
            for (int candidate = rawPath.size() - 1; candidate > idx; candidate--) {
                Waypoint wp = rawPath.get(candidate);
                if (hasLineOfSight(anchorX, anchorY, wp.getX(), wp.getY(), clearance, obstacleList)) {
                    farthest = candidate;
                    break;
                }
            }
            Waypoint chosen = rawPath.get(farthest);
            smoothed.add(chosen);
            anchorX = chosen.getX();
            anchorY = chosen.getY();
            idx = farthest + 1;
        }

        return Collections.unmodifiableList(smoothed);
    }

    /**
     * Octile Heuristic cho lưới 8 hướng: luôn nhỏ hơn hoặc bằng chi phí thực tế (admissible).
     */
    private static double octileHeuristic(int c1, int r1, int c2, int r2) {
        int dx = Math.abs(c1 - c2);
        int dy = Math.abs(r1 - r2);
        int minD = Math.min(dx, dy);
        int maxD = Math.max(dx, dy);
        return (maxD - minD) + DIAGONAL_COST * minD;
    }

    private static boolean isPointClear(double x, double y, double clearance, List<Obstacle> obstacleList) {
        for (Obstacle obs : obstacleList) {
            if (obs.overlapsCircle(x, y, clearance)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Tìm ô thông thoáng gần nhất quanh {@code (originCol, originRow)} theo vòng bán kính tăng dần
     * (dùng khi tâm quái hoặc Player đứng sát mép tường khiến ô chứa nó bị đánh dấu kẹt).
     */
    private static int[] findNearestWalkableCell(
            boolean[][] walkable,
            int cols,
            int rows,
            int originCol,
            int originRow,
            int maxSearchRadius) {
        int bestCol = -1;
        int bestRow = -1;
        int bestDistSq = Integer.MAX_VALUE;

        for (int radius = 1; radius <= maxSearchRadius; radius++) {
            int minC = Math.max(0, originCol - radius);
            int maxC = Math.min(cols - 1, originCol + radius);
            int minR = Math.max(0, originRow - radius);
            int maxR = Math.min(rows - 1, originRow + radius);

            for (int c = minC; c <= maxC; c++) {
                for (int r = minR; r <= maxR; r++) {
                    if (walkable[c][r]) {
                        int dc = c - originCol;
                        int dr = r - originRow;
                        int dSq = dc * dc + dr * dr;
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            bestCol = c;
                            bestRow = r;
                        }
                    }
                }
            }
            if (bestCol != -1) {
                return new int[] {bestCol, bestRow};
            }
        }
        return null;
    }

    private static List<Obstacle> collectObstacles(Iterable<? extends Obstacle> obstacles) {
        if (obstacles == null) {
            return Collections.emptyList();
        }
        List<Obstacle> list = new ArrayList<>();
        for (Obstacle obs : obstacles) {
            if (obs != null) {
                list.add(obs);
            }
        }
        return list;
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
