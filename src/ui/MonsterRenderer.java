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

/**
 * Bộ vẽ quái vật lên màn hình Swing ({@link Graphics2D}).
 *
 * <p><b>1. Tác dụng:</b>
 * Đảm nhận toàn bộ phần hiển thị hình ảnh của quái vật:
 * <ul>
 *   <li>Nếu trong {@code assets/sprites/} (hoặc classpath {@code /sprites/}) đã có file ảnh PNG
 *       tương ứng với {@link MonsterType#getSpriteFileName()}, renderer sẽ tải và cache ảnh để vẽ.</li>
 *   <li>Nếu chưa có file ảnh (như hiện tại), renderer tự động vẽ hình tròn fallback với màu
 *       phân biệt từng loại quái, vòng hiệu ứng {@code SlowEffect} (xanh băng) / {@code BurnEffect} (cam lửa),
 *       thanh máu và tên quái (kèm nhãn {@code [PHASE 2]} khi Boss nổi giận).</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Single Responsibility Principle (SRP):</b> {@link Monster} trong package {@code entities}
 *       hoàn toàn KHÔNG {@code import java.awt.Graphics2D}. Việc vẽ tách riêng sang {@code ui.MonsterRenderer}
 *       giúp logic quái vật nhẹ, test được ở chế độ headless và dễ thay skin sau này.</li>
 *   <li><b>Caching (Bộ nhớ đệm):</b> {@code spriteCache} lưu ảnh đã đọc trong {@link EnumMap}
 *       để không phải đọc file từ ổ cứng lại 60 lần mỗi giây!</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Khi bạn chọn được hình ảnh quái vật (ví dụ {@code chaser.png}, {@code runner.png}, ...),
 *       chỉ cần chép file vào {@code E:\OOP_project\assets\sprites\} đúng tên khai báo trong
 *       {@link MonsterType} — không cần sửa 1 dòng logic nào trong {@code entities}!</li>
 * </ul>
 */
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

    /**
     * Vẽ một con quái vật (thân/sprite, vòng hiệu ứng trạng thái, thanh máu và nhãn tên).
     *
     * @param g       đối tượng {@link Graphics2D} của Swing panel
     * @param monster con quái cần vẽ (bỏ qua nếu null hoặc đã chết)
     */
    public void render(Graphics2D g, Monster monster) {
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
            g.drawImage(sprite, cx - r, cy - r, diameter, diameter, null);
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
            label = label + " [PHASE 2]";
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

    /**
     * Đọc và lưu cache sprite từ ổ đĩa ({@code assets/sprites/}) hoặc classpath ({@code /sprites/}).
     * Chỉ thử đọc 1 lần cho mỗi {@link MonsterType}; nếu chưa có file ảnh thì trả về {@code null}
     * để dùng hình vẽ fallback.
     */
    private BufferedImage getOrLoadSprite(MonsterType type) {
        if (Boolean.TRUE.equals(spriteLookupDone.get(type))) {
            return spriteCache.get(type);
        }
        spriteLookupDone.put(type, Boolean.TRUE);

        String fileName = type.getSpriteFileName();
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
