package core;

import entities.Player;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.HashSet;
import java.util.Set;
import javax.swing.JPanel;

public class GamePanel extends JPanel implements Runnable, KeyListener {
    public static final int WIDTH = 960;
    public static final int HEIGHT = 600;

    private final Player player;
    private final RunContext run;
    private final Set<Integer> pressedKeys = new HashSet<>();

    private Thread gameThread;
    private volatile boolean running = false;

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(new Color(24, 26, 34));
        setFocusable(true);
        addKeyListener(this);

        this.player = new Player(WIDTH / 2.0, HEIGHT / 2.0);
        this.run = new RunContext();
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        gameThread = new Thread(this, "RevenantRaiders-Loop");
        gameThread.start();
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        final double targetFrameTime = 1.0 / 60.0;

        while (running) {
            long now = System.nanoTime();
            double dt = (now - lastTime) / 1_000_000_000.0;
            lastTime = now;

            // Giới hạn dt để tránh nhảy vị trí khi chuyển cửa sổ/lag
            dt = Math.min(dt, 0.05);

            update(dt);
            repaint();

            long elapsedNanos = System.nanoTime() - now;
            long sleepMillis = Math.max(0L, (long) ((targetFrameTime * 1_000_000_000.0 - elapsedNanos) / 1_000_000.0));
            if (sleepMillis > 0L) {
                try {
                    Thread.sleep(sleepMillis);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private void update(double dt) {
        if (run.phase != GamePhase.PLAYING) {
            return;
        }
        run.elapsedTime += dt;
        player.update(dt, pressedKeys, WIDTH, HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setFont(new Font("Consolas", Font.PLAIN, 18));

        if (run.phase == GamePhase.MENU) {
            g2.setColor(new Color(255, 220, 100));
            g2.drawString("REVENANT RAIDERS - Nhan ENTER de bat dau", 200, HEIGHT / 2);
            return;
        }

        player.draw(g2, 0.0, 0.0);

        g2.setColor(new Color(240, 240, 240));
        g2.drawString("Phase: " + run.phase.name(), 16, 28);
        g2.drawString(
            String.format("HP: %.0f/%.0f | Lv.%d (EXP %d/%d)",
                player.hp, player.maxHp, player.level, player.exp, player.nextLevelExp),
            16, 52
        );
        g2.drawString(
            String.format("Time: %.1fs | Kills: %d", run.elapsedTime, run.kills),
            16, 76
        );

        if (run.phase == GamePhase.LEVEL_UP) {
            g2.setColor(new Color(120, 255, 160));
            g2.drawString("LEVEL UP! Nhan SPACE de tiep tuc", 250, HEIGHT / 2);
        } else if (run.phase == GamePhase.GAME_OVER) {
            g2.setColor(new Color(255, 100, 100));
            g2.drawString("GAME OVER! Nhan R de choi lai tu dau", 240, HEIGHT / 2);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        pressedKeys.add(code);

        if (run.phase == GamePhase.MENU && code == KeyEvent.VK_ENTER) {
            run.resetRun(player);
        } else if (run.phase == GamePhase.PLAYING) {
            if (code == KeyEvent.VK_H) {
                player.takeDamage(25.0);
                if (player.isDead()) {
                    run.phase = GamePhase.GAME_OVER;
                }
            } else if (code == KeyEvent.VK_E) {
                if (player.gainExp(10)) {
                    run.phase = GamePhase.LEVEL_UP;
                }
            }
        } else if (run.phase == GamePhase.LEVEL_UP && code == KeyEvent.VK_SPACE) {
            run.phase = GamePhase.PLAYING;
        } else if (run.phase == GamePhase.GAME_OVER && code == KeyEvent.VK_R) {
            run.resetRun(player);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        pressedKeys.remove(e.getKeyCode());
    }

    @Override
    public void keyTyped(KeyEvent e) {
        // Không cần xử lý ký tự rời
    }
}