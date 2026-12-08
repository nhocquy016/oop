package monsters;

import core.MonsterContext;
import core.Waypoint;
import data.MonsterType;
import data.SpawnZone;
import entities.BurnEffect;
import entities.CircleObstacle;
import entities.GuardZoneMovement;
import entities.Monster;
import entities.MonsterFactory;
import entities.Obstacle;
import entities.RectObstacle;
import entities.SlowEffect;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import systems.MonsterCollisionSystem;
import systems.WaveSpawner;
import ui.MonsterRenderer;

/**
 * Màn hình chạy thử tương tác (Sandbox Demo) giúp bạn quan sát trực tiếp hành vi 5 loại quái vật,
 * hệ thống va chạm không chồng lấn và đường tìm đường A* trực tiếp trên màn hình.
 *
 * <p><b>Điều khiển khi chạy demo:</b>
 * <ul>
 *   <li>Di chuyển chuột: điều khiển vị trí Player giả lập (có hitbox tròn bán kính 14px).</li>
 *   <li>Phím {@code 1..5}: sinh Chaser / Runner / Tank / Ranged / Frost Boss ở rìa màn hình.</li>
 *   <li>Phím {@code C}: sinh chùm 6 quái bên trong hốc tường chữ U để xem chúng tự tách nhau và chạy vòng ra ngoài!</li>
 *   <li>Phím {@code Z}: sinh thêm một bãi quái canh khu vực ({@link SpawnZone} + {@link GuardZoneMovement}) tại góc trên trái.</li>
 *   <li>Phím {@code A}: bật/tắt chế độ tự động sinh quái theo Wave ({@link WaveSpawner}).</li>
 *   <li>Phím {@code P}: bật/tắt hiển thị đường tìm đường A* (các đường nét mảnh màu xanh băng).</li>
 *   <li>Phím {@code SPACE}: tung đòn AoE gây 45 sát thương lên quái gần chuột (dùng để test Boss Phase 2).</li>
 *   <li>Phím {@code F}: gắn hiệu ứng đóng băng làm chậm {@link SlowEffect} lên mọi quái.</li>
 *   <li>Phím {@code B}: gắn hiệu ứng thiêu đốt {@link BurnEffect} lên mọi quái.</li>
 *   <li>Phím {@code W}: tăng Wave hiện tại (+1) để thấy quái trâu/đau hơn.</li>
 *   <li>Phím {@code R}: xóa hết và đặt lại thống kê.</li>
 * </ul>
 */
public class MonsterSandboxDemo implements MonsterContext {

    private static final int WIDTH = 1080;
    private static final int HEIGHT = 720;
    private static final double PLAYFIELD_TOP = 58.0;
    private static final double PLAYER_RADIUS = 14.0;

    private static final class DemoProjectile {
        double x, y, vx, vy, radius, life = 4.0;

        DemoProjectile(double x, double y, double vx, double vy, double radius) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.radius = radius;
        }
    }

    private static final class SandboxPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final transient MonsterSandboxDemo demo;

        SandboxPanel(MonsterSandboxDemo demo) {
            this.demo = demo;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            demo.renderScene((Graphics2D) g0);
        }
    }

    private final MonsterRenderer renderer = new MonsterRenderer();
    private final WaveSpawner waveSpawner = new WaveSpawner(null, createDefaultZones(), new Random());
    private final List<Monster> monsters = new ArrayList<>();
    private final List<Monster> pendingSpawns = new ArrayList<>();
    private final List<Obstacle> obstacles = new ArrayList<>();
    private final List<DemoProjectile> projectiles = new ArrayList<>();
    private final SandboxPanel panel;

    private static List<SpawnZone> createDefaultZones() {
        return Arrays.asList(
                SpawnZone.builder("NorthGuardCamp", 105.0, 120.0, 45.0)
                        .aggroRadius(165.0)
                        .triggerWave(1)
                        .add(MonsterType.CHASER, 2)
                        .add(MonsterType.RANGED, 1)
                        .build(),
                SpawnZone.builder("SouthEastCamp", 830.0, 420.0, 55.0)
                        .aggroRadius(180.0)
                        .triggerWave(1)
                        .add(MonsterType.RUNNER, 2)
                        .add(MonsterType.TANK, 1)
                        .build()
        );
    }

    private double playerX = WIDTH / 2.0 + 90.0;
    private double playerY = HEIGHT / 2.0 + 20.0;
    private int kills = 0;
    private int score = 0;
    private int exp = 0;
    private double damageTakenByPlayer = 0.0;
    private boolean showPaths = true;
    private boolean autoWaveEnabled = true;
    private long lastNanos = System.nanoTime();

    public MonsterSandboxDemo() {
        this.panel = new SandboxPanel(this);
        initObstacles();
        spawnInitialWave();
    }

    private void initObstacles() {
        obstacles.clear();
        // Hốc tường chữ U bên trái (mở về bên trái) để quan sát A* dẫn quái đi vòng ra khỏi hốc
        obstacles.add(new RectObstacle(170.0, 165.0, 95.0, 28.0));
        obstacles.add(new RectObstacle(240.0, 193.0, 28.0, 164.0));
        obstacles.add(new RectObstacle(170.0, 357.0, 95.0, 28.0));

        // Bức tường băng bên phải
        obstacles.add(new RectObstacle(690.0, 175.0, 44.0, 190.0));

        // Hai tảng đá tuyết hình tròn (CircleObstacle)
        obstacles.add(new CircleObstacle(480.0, 145.0, 28.0));
        obstacles.add(new CircleObstacle(520.0, 395.0, 28.0));
    }

    private JPanel createInteractivePanel() {
        panel.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        panel.setBackground(new Color(15, 23, 42));
        panel.setFocusable(true);

        MouseAdapter mouseAdapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                playerX = e.getX();
                playerY = Math.max(PLAYFIELD_TOP + PLAYER_RADIUS, e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                playerX = e.getX();
                playerY = Math.max(PLAYFIELD_TOP + PLAYER_RADIUS, e.getY());
            }
        };
        panel.addMouseMotionListener(mouseAdapter);

        panel.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKey(e.getKeyCode());
            }
        });

        Timer loop = new Timer(16, e -> tick());
        loop.start();
        return panel;
    }

    private void handleKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_1:
                spawnAtEdge(MonsterType.CHASER);
                break;
            case KeyEvent.VK_2:
                spawnAtEdge(MonsterType.RUNNER);
                break;
            case KeyEvent.VK_3:
                spawnAtEdge(MonsterType.TANK);
                break;
            case KeyEvent.VK_4:
                spawnAtEdge(MonsterType.RANGED);
                break;
            case KeyEvent.VK_5:
                spawnAtEdge(MonsterType.FROST_BOSS);
                break;
            case KeyEvent.VK_C:
                spawnCluster(195.0, 275.0, 6);
                break;
            case KeyEvent.VK_Z:
                monsters.addAll(waveSpawner.spawnZone(
                        SpawnZone.builder("ManualCamp", 110.0, 440.0, 48.0)
                                .aggroRadius(165.0)
                                .add(MonsterType.CHASER, 2)
                                .add(MonsterType.RANGED, 1)
                                .build(),
                        this
                ));
                break;
            case KeyEvent.VK_P:
                showPaths = !showPaths;
                break;
            case KeyEvent.VK_A:
                autoWaveEnabled = !autoWaveEnabled;
                break;
            case KeyEvent.VK_SPACE:
                dealAoeAroundPlayer(45.0, 140.0);
                break;
            case KeyEvent.VK_F:
                for (Monster m : monsters) {
                    m.addStatusEffect(new SlowEffect(0.45, 3.0));
                }
                break;
            case KeyEvent.VK_B:
                for (Monster m : monsters) {
                    m.addStatusEffect(new BurnEffect(12.0, 3.0));
                }
                break;
            case KeyEvent.VK_W:
                // Tua nhanh sang Wave kế tiếp bằng cách đẩy thời gian qua hết phần còn lại của Wave hiện tại
                waveSpawner.updateAndAppend(waveSpawner.getTimeUntilNextWave() + 0.01, monsters, this);
                break;
            case KeyEvent.VK_R:
                resetDemo();
                break;
            default:
                break;
        }
    }

    private void spawnInitialWave() {
        int wave = waveSpawner.getCurrentWave();
        monsters.add(MonsterFactory.create(MonsterType.CHASER, 185, 275, wave));
        monsters.add(MonsterFactory.create(MonsterType.RUNNER, 840, 120, wave));
        monsters.add(MonsterFactory.create(MonsterType.TANK, 140, 460, wave));
        monsters.add(MonsterFactory.create(MonsterType.RANGED, 820, 420, wave));
    }

    private void spawnAtEdge(MonsterType type) {
        double angle = Math.random() * Math.PI * 2.0;
        double sx = WIDTH / 2.0 + Math.cos(angle) * 420.0;
        double sy = Math.max(PLAYFIELD_TOP + 40.0, HEIGHT / 2.0 + Math.sin(angle) * 210.0);
        monsters.add(MonsterFactory.create(type, sx, sy, waveSpawner.getCurrentWave()));
    }

    private void spawnCluster(double x, double y, int count) {
        MonsterType[] pool = {MonsterType.CHASER, MonsterType.RUNNER, MonsterType.TANK};
        int wave = waveSpawner.getCurrentWave();
        for (int i = 0; i < count; i++) {
            monsters.add(MonsterFactory.create(pool[i % pool.length], x, y, wave));
        }
    }

    private void dealAoeAroundPlayer(double dmg, double range) {
        double r2 = range * range;
        for (Monster m : monsters) {
            if (m.isAlive() && m.distanceSquaredTo(playerX, playerY) <= r2) {
                m.takeDamage(dmg, this);
            }
        }
    }

    private void resetDemo() {
        monsters.clear();
        pendingSpawns.clear();
        projectiles.clear();
        waveSpawner.reset();
        kills = 0;
        score = 0;
        exp = 0;
        damageTakenByPlayer = 0.0;
        spawnInitialWave();
    }

    private void tick() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastNanos) / 1_000_000_000.0);
        lastNanos = now;

        if (autoWaveEnabled) {
            waveSpawner.updateAndAppend(dt, monsters, this);
        }

        for (Monster m : monsters) {
            m.update(dt, this);
        }
        if (!pendingSpawns.isEmpty()) {
            monsters.addAll(pendingSpawns);
            pendingSpawns.clear();
        }
        Iterator<Monster> mIt = monsters.iterator();
        while (mIt.hasNext()) {
            if (!mIt.next().isAlive()) {
                mIt.remove();
            }
        }

        // Chạy bộ giải quyết va chạm đa lượt cho cả đàn quái (Quái-Quái, Quái-Player, Quái-Địa hình, Biên)
        MonsterCollisionSystem.resolveAll(monsters, this, 0.0, PLAYFIELD_TOP, WIDTH, HEIGHT);

        Iterator<DemoProjectile> pIt = projectiles.iterator();
        while (pIt.hasNext()) {
            DemoProjectile p = pIt.next();
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.life -= dt;
            if (p.life <= 0 || p.x < -50 || p.x > WIDTH + 50 || p.y < -50 || p.y > HEIGHT + 50) {
                pIt.remove();
            }
        }

        panel.repaint();
    }

    private void renderScene(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Vẽ địa hình (hốc tường chữ U, tường phải, đá tuyết)
        renderObstacles(g);

        // Vẽ lộ trình A* (khi bật [P]) phía dưới thân quái
        if (showPaths) {
            renderAStarPaths(g);
        }

        // Vẽ vùng AoE quanh Player (SPACE)
        g.setColor(new Color(56, 189, 248, 35));
        g.fillOval((int) playerX - 140, (int) playerY - 140, 280, 280);

        // Vẽ Player giả lập đúng theo PLAYER_RADIUS
        int pr = (int) Math.round(PLAYER_RADIUS);
        g.setColor(new Color(250, 204, 21));
        g.fillOval((int) playerX - pr, (int) playerY - pr, pr * 2, pr * 2);
        g.setColor(Color.WHITE);
        g.drawOval((int) playerX - pr, (int) playerY - pr, pr * 2, pr * 2);

        // Vẽ đạn của Ranged / Boss
        g.setColor(new Color(186, 230, 253));
        for (DemoProjectile p : projectiles) {
            int r = (int) Math.round(p.radius);
            g.fillOval((int) p.x - r, (int) p.y - r, r * 2, r * 2);
        }

        // Vẽ toàn bộ quái vật thông qua MonsterRenderer
        for (Monster m : monsters) {
            renderer.render(g, m);
        }

        // HUD hướng dẫn phím tắt
        g.setColor(new Color(15, 23, 42, 225));
        g.fillRect(10, 10, WIDTH - 20, 46);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        g.drawString(
                String.format(
                        "Wave %d (Next: %.1fs) | Time: %.1fs | Monsters: %d/%d | Kills: %d | Score: %d | AutoWave [A]: %s | A* [P]: %s",
                        waveSpawner.getCurrentWave(),
                        waveSpawner.getTimeUntilNextWave(),
                        waveSpawner.getTotalElapsedTime(),
                        monsters.size(),
                        waveSpawner.getCurrentWaveConfig().getMaxAlive(),
                        kills,
                        score,
                        autoWaveEnabled ? "ON" : "OFF",
                        showPaths ? "ON" : "OFF"
                ),
                20, 29);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.setColor(new Color(203, 213, 225));
        g.drawString(
                "Mouse: Player | [1..5]: Spawn | [C]: U-Trap | [Z]: GuardZone | [A]: AutoWave | [P]: A*/Aggro | [SPACE]: AoE 45 | [F]: Slow | [B]: Burn | [W]: Wave+ | [R]: Reset",
                20, 47);
    }

    private void renderAStarPaths(Graphics2D g) {
        g.setStroke(new BasicStroke(1.5f));
        for (Monster m : monsters) {
            if (!m.isAlive() || m.getMovementStrategy() == null) {
                continue;
            }
            if (m.getMovementStrategy() instanceof GuardZoneMovement) {
                GuardZoneMovement guard = (GuardZoneMovement) m.getMovementStrategy();
                if (!guard.isAggroed()) {
                    int ar = (int) Math.round(guard.getAggroRadius());
                    int mx = (int) Math.round(m.getX());
                    int my = (int) Math.round(m.getY());
                    g.setColor(new Color(250, 204, 21, 55));
                    g.drawOval(mx - ar, my - ar, ar * 2, ar * 2);
                }
            }
            List<Waypoint> path = m.getMovementStrategy().getDebugPath();
            if (path.isEmpty()) {
                continue;
            }
            g.setColor(new Color(56, 189, 248, 170));
            double prevX = m.getX();
            double prevY = m.getY();
            for (Waypoint wp : path) {
                int x1 = (int) Math.round(prevX);
                int y1 = (int) Math.round(prevY);
                int x2 = (int) Math.round(wp.getX());
                int y2 = (int) Math.round(wp.getY());
                g.drawLine(x1, y1, x2, y2);
                g.fillOval(x2 - 3, y2 - 3, 6, 6);
                prevX = wp.getX();
                prevY = wp.getY();
            }
        }
        g.setStroke(new BasicStroke(1.0f));
    }

    private void renderObstacles(Graphics2D g) {
        for (Obstacle obs : obstacles) {
            if (obs instanceof RectObstacle) {
                RectObstacle r = (RectObstacle) obs;
                int rx = (int) Math.round(r.getX());
                int ry = (int) Math.round(r.getY());
                int rw = (int) Math.round(r.getWidth());
                int rh = (int) Math.round(r.getHeight());
                g.setColor(new Color(51, 65, 85));
                g.fillRect(rx, ry, rw, rh);
                g.setColor(new Color(148, 163, 184));
                g.setStroke(new BasicStroke(2.0f));
                g.drawRect(rx, ry, rw, rh);
            } else if (obs instanceof CircleObstacle) {
                CircleObstacle c = (CircleObstacle) obs;
                int cr = (int) Math.round(c.getRadius());
                int cx = (int) Math.round(c.getX());
                int cy = (int) Math.round(c.getY());
                g.setColor(new Color(51, 65, 85));
                g.fillOval(cx - cr, cy - cr, cr * 2, cr * 2);
                g.setColor(new Color(148, 163, 184));
                g.setStroke(new BasicStroke(2.0f));
                g.drawOval(cx - cr, cy - cr, cr * 2, cr * 2);
            }
        }
        g.setStroke(new BasicStroke(1.0f));
    }

    @Override
    public double getTargetX() {
        return playerX;
    }

    @Override
    public double getTargetY() {
        return playerY;
    }

    @Override
    public double getTargetRadius() {
        return PLAYER_RADIUS;
    }

    @Override
    public Iterable<Monster> getMonsters() {
        return monsters;
    }

    @Override
    public Iterable<? extends Obstacle> getObstacles() {
        return obstacles;
    }

    @Override
    public double getWorldMinX() {
        return 0.0;
    }

    @Override
    public double getWorldMinY() {
        return PLAYFIELD_TOP;
    }

    @Override
    public double getWorldMaxX() {
        return WIDTH;
    }

    @Override
    public double getWorldMaxY() {
        return HEIGHT;
    }

    @Override
    public void dealMeleeDamage(double damage) {
        damageTakenByPlayer += damage;
    }

    @Override
    public void spawnProjectile(double x, double y, double vx, double vy, double damage, double radius) {
        projectiles.add(new DemoProjectile(x, y, vx, vy, radius));
    }

    @Override
    public void summonMinion(MonsterType type, double x, double y) {
        // Đưa vào hàng đợi để tránh ConcurrentModificationException khi Boss triệu hồi ngay trong vòng lặp update
        pendingSpawns.add(MonsterFactory.create(type, x, y, waveSpawner.getCurrentWave()));
    }

    @Override
    public void onMonsterKilled(Monster monster, int score, int exp) {
        this.kills++;
        this.score += score;
        this.exp += exp;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Winter Survivors - Monster OOP + A* Sandbox Demo");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            MonsterSandboxDemo demo = new MonsterSandboxDemo();
            JPanel content = demo.createInteractivePanel();
            frame.setContentPane(content);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            content.requestFocusInWindow();
        });
    }
}
