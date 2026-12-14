package ui;

import data.MonsterType;
import entities.BossMonster;
import entities.BurnEffect;
import entities.Monster;
import entities.SlowEffect;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import javax.imageio.ImageIO;

// Vẽ quái vật bằng Swing Graphics2D: ưu tiên load ảnh sprite trong assets/sprites/, chưa có thì vẽ hình tròn màu kèm thanh máu
public class MonsterRenderer {

    private static final Color CHASER_COLOR = new Color(82, 114, 158);
    private static final Color RUNNER_COLOR = new Color(56, 189, 248);
    private static final Color TANK_COLOR = new Color(67, 56, 202);
    private static final Color RANGED_COLOR = new Color(147, 51, 234);
    private static final Color BOSS_PHASE1_COLOR = new Color(37, 99, 235);
    private static final Color BOSS_PHASE2_COLOR = new Color(220, 38, 38);

    private static final Color SLOW_RING_COLOR = new Color(125, 211, 252);
    private static final Color BURN_RING_COLOR = new Color(249, 115, 22);

    private final Map<MonsterType, BufferedImage> spriteCache = new EnumMap<>(MonsterType.class);
    private final Map<MonsterType, Boolean> spriteLookupDone = new EnumMap<>(MonsterType.class);

    // Vẽ thân quái (hoặc ảnh), vòng hiệu ứng trạng thái, thanh máu và tên
    public void render(Graphics2D g, Monster monster) {
        render(g, monster, System.nanoTime() / 1e9);
    }

    public void render(Graphics2D g, Monster monster, double elapsed) {
        if (g == null || monster == null || !monster.isAlive()) {
            return;
        }

        int cx = (int) Math.round(monster.getX());
        int cy = (int) Math.round(monster.getY());
        int r = Math.max(4, (int) Math.round(monster.getRadius()));
        int diameter = r * 2;

        // 1. Vẽ thân quái: ưu tiên sprite PNG nếu đã có trong assets/sprites/, ngược lại vẽ hình tròn màu
        BufferedImage sprite = getOrLoadSprite(monster.getType());
        if (sprite != null) {
            int size = sprite.getHeight();
            int[] walk = {1, 0, 2, 0};
            int frame = sprite.getWidth() >= size * 4 ? walk[(int)(elapsed * 6) & 3] : 0;
            int top = cy - size + 6;
            g.drawImage(sprite, cx - size / 2, top, cx + size / 2, top + size,
                    frame * size, 0, (frame + 1) * size, size, null);
        } else {
            Color fillColor = colorFor(monster);
            g.setColor(fillColor);
            g.fillOval(cx - r, cy - r, diameter, diameter);

            g.setColor(Color.WHITE);
            Stroke oldStroke = g.getStroke();
            g.setStroke(new BasicStroke(1.5f));
            g.drawOval(cx - r, cy - r, diameter, diameter);
            g.setStroke(oldStroke);
        }

        // 2. Vẽ vòng báo hiệu ứng trạng thái (Slow = xanh băng, Burn = cam lửa)
        renderStatusRings(g, monster, cx, cy, r);

        // 3. Vẽ thanh máu & tên phía trên đầu quái
        if (monster instanceof BossMonster || monster.getHpRatio() < 1)
            renderHealthBarAndLabel(g, monster, cx, cy, r);
    }

    private void renderStatusRings(Graphics2D g, Monster monster, int cx, int cy, int r) {
        Stroke oldStroke = g.getStroke();
        g.setStroke(new BasicStroke(2.2f));

        if (monster.hasEffect(SlowEffect.class)) {
            int ringR = r + 3;
            g.setColor(SLOW_RING_COLOR);
            g.drawOval(cx - ringR, cy - ringR, ringR * 2, ringR * 2);
        }
        if (monster.hasEffect(BurnEffect.class)) {
            int ringR = r + 6;
            g.setColor(BURN_RING_COLOR);
            g.drawOval(cx - ringR, cy - ringR, ringR * 2, ringR * 2);
        }

        g.setStroke(oldStroke);
    }

    private void renderHealthBarAndLabel(Graphics2D g, Monster monster, int cx, int cy, int r) {
        int barWidth = Math.max(32, r * 2 + 6);
        int barHeight = 5;
        int barX = cx - barWidth / 2;
        int barY = cy - r - 12;

        // Nền thanh máu
        g.setColor(new Color(20, 24, 33, 200));
        g.fillRect(barX, barY, barWidth, barHeight);

        // Phần máu còn lại
        double ratio = Math.max(0.0, Math.min(1.0, monster.getHpRatio()));
        int fillWidth = (int) Math.round(barWidth * ratio);
        g.setColor(ratio > 0.5 ? new Color(34, 197, 94) : new Color(239, 68, 68));
        g.fillRect(barX, barY, fillWidth, barHeight);

        // Viền thanh máu
        g.setColor(new Color(226, 232, 240));
        g.drawRect(barX, barY, barWidth, barHeight);

        // Tên loại quái (thêm [PHASE 2] nếu là Boss đang cuồng nộ)
        String label = monster.getType().getDisplayName();
        if (monster instanceof BossMonster && ((BossMonster) monster).getCurrentPhase() >= 2) {
            label = label + " [" + ((BossMonster) monster).getCurrentPhase() + "]";
        }

        Font oldFont = g.getFont();
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        FontMetrics fm = g.getFontMetrics();
        int textX = cx - fm.stringWidth(label) / 2;
        int textY = barY - 3;

        g.setColor(new Color(15, 23, 42, 200));
        g.drawString(label, textX + 1, textY + 1);
        g.setColor(Color.WHITE);
        g.drawString(label, textX, textY);
        g.setFont(oldFont);
    }

    private Color colorFor(Monster monster) {
        if (monster instanceof BossMonster && ((BossMonster) monster).getCurrentPhase() >= 2) {
            return BOSS_PHASE2_COLOR;
        }
        switch (monster.getType()) {
            case CHASER:
                return CHASER_COLOR;
            case RUNNER:
                return RUNNER_COLOR;
            case TANK:
                return TANK_COLOR;
            case RANGED:
                return RANGED_COLOR;
            case FROST_BOSS:
                return BOSS_PHASE1_COLOR;
            default:
                return Color.GRAY;
        }
    }

    // Thử load ảnh 1 lần từ assets/sprites/ hoặc classpath rồi cache lại để khỏi đọc ổ cứng mỗi frame
    private BufferedImage getOrLoadSprite(MonsterType type) {
        if (Boolean.TRUE.equals(spriteLookupDone.get(type))) {
            return spriteCache.get(type);
        }
        spriteLookupDone.put(type, Boolean.TRUE);

        String fileName = "enemies/" + type.getSpriteFileName();
        BufferedImage loaded = null;

        // Ưu tiên 1: đọc trực tiếp từ thư mục assets/sprites/ khi chạy ở local
        File localFile = new File("assets/sprites/" + fileName);
        if (localFile.isFile()) {
            try {
                loaded = ImageIO.read(localFile);
            } catch (IOException ignored) {
                loaded = null;
            }
        }

        // Ưu tiên 2: đọc qua classpath (khi đóng gói JAR hoặc chạy kèm -cp "bin;assets")
        if (loaded == null) {
            try (InputStream stream = MonsterRenderer.class.getResourceAsStream("/sprites/" + fileName)) {
                if (stream != null) {
                    loaded = ImageIO.read(stream);
                }
            } catch (IOException ignored) {
                loaded = null;
            }
        }

        if (loaded != null) {
            spriteCache.put(type, loaded);
        }
        return loaded;
    }
}
