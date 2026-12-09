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
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

// Vẽ quái vật bằng Swing Graphics2D: đọc manifest.csv, cắt 4 frame (Idle, Step A, Step B, Hit),
// đi bộ theo chuỗi 1 -> 0 -> 2 -> 0, neo theo (anchor_x, anchor_y) và phóng nguyên lần bằng nearest-neighbor
public class MonsterRenderer {

    public static final double FRAME_DURATION_SEC = 0.13;
    public static final int DEFAULT_PIXEL_SCALE = 2;
    // Chuỗi khung khi di chuyển theo quy ước sprite của nhóm (0=Idle, 1=Step A, 2=Step B, 3=Hit)
    private static final int[] WALK_CYCLE = {1, 0, 2, 0};

    private static final Color CHASER_COLOR = new Color(82, 114, 158);
    private static final Color RUNNER_COLOR = new Color(56, 189, 248);
    private static final Color TANK_COLOR = new Color(67, 56, 202);
    private static final Color RANGED_COLOR = new Color(147, 51, 234);
    private static final Color BOSS_PHASE1_COLOR = new Color(37, 99, 235);
    private static final Color BOSS_PHASE2_COLOR = new Color(220, 38, 38);

    private static final Color SLOW_RING_COLOR = new Color(125, 211, 252);
    private static final Color BURN_RING_COLOR = new Color(249, 115, 22);

    private static final class SpriteSheetSpec {
        final String relativePath;
        final int frameWidth;
        final int frameHeight;
        final int frameCount;
        final int anchorX;
        final int anchorY;

        SpriteSheetSpec(
                String relativePath,
                int frameWidth,
                int frameHeight,
                int frameCount,
                int anchorX,
                int anchorY) {
            this.relativePath = relativePath;
            this.frameWidth = frameWidth;
            this.frameHeight = frameHeight;
            this.frameCount = frameCount;
            this.anchorX = anchorX;
            this.anchorY = anchorY;
        }
    }

    private static final class LoadedSpriteSheet {
        final BufferedImage[] frames;
        final int anchorX;
        final int anchorY;

        LoadedSpriteSheet(BufferedImage[] frames, int anchorX, int anchorY) {
            this.frames = frames;
            this.anchorX = anchorX;
            this.anchorY = anchorY;
        }
    }

    private final int pixelScale;
    private final Map<MonsterType, LoadedSpriteSheet> spriteCache = new EnumMap<>(MonsterType.class);
    private final Map<MonsterType, Boolean> spriteLookupDone = new EnumMap<>(MonsterType.class);
    private Map<String, SpriteSheetSpec> manifestSpecs;

    public MonsterRenderer() {
        this(DEFAULT_PIXEL_SCALE);
    }

    public MonsterRenderer(int pixelScale) {
        this.pixelScale = Math.max(1, pixelScale);
    }

    public int getPixelScale() {
        return pixelScale;
    }

    // Vẽ thân quái (ảnh pixel 4 frame có lật trái/phải quanh điểm neo hoặc hình tròn màu), vòng hiệu ứng, thanh máu và tên
    public void render(Graphics2D g, Monster monster) {
        if (g == null || monster == null || !monster.isAlive()) {
            return;
        }

        int cx = (int) Math.round(monster.getX());
        int cy = (int) Math.round(monster.getY());
        int r = Math.max(4, (int) Math.round(monster.getRadius()));
        int diameter = r * 2;
        int visualTopY = cy - r;

        // 1. Vẽ thân quái: ưu tiên sprite sheet khai báo trong manifest.csv / assets/sprites/enemies/
        LoadedSpriteSheet sheet = getOrLoadSheet(monster.getType());
        if (sheet != null && sheet.frames.length > 0) {
            int frameIdx = pickFrameIndex(monster, sheet.frames.length);
            BufferedImage frame = sheet.frames[frameIdx];
            int drawW = frame.getWidth() * pixelScale;
            int drawH = frame.getHeight() * pixelScale;
            int scaledAnchorX = sheet.anchorX * pixelScale;
            int scaledAnchorY = sheet.anchorY * pixelScale;
            int drawY = cy - scaledAnchorY;
            visualTopY = Math.min(visualTopY, drawY);

            Object oldInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
            );

            if (monster.isFacingRight()) {
                g.drawImage(frame, cx - scaledAnchorX, drawY, drawW, drawH, null);
            } else {
                // Phản chiếu ngang quanh điểm neo (anchor_x) khi quay mặt sang trái
                g.drawImage(frame, cx + scaledAnchorX, drawY, -drawW, drawH, null);
            }

            if (oldInterp != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
            }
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
        renderHealthBarAndLabel(g, monster, cx, visualTopY);
    }

    // Chọn chỉ số frame theo trạng thái: trúng đòn (3) > đang đi (1 -> 0 -> 2 -> 0) > đứng yên (0)
    public int pickFrameIndex(Monster monster, int frameCount) {
        if (monster == null || frameCount <= 1) {
            return 0;
        }
        if (monster.isHitFlashing() && frameCount >= 4) {
            return 3;
        }
        if (monster.isMoving() && frameCount >= 3) {
            double t = Math.max(0.0, monster.getAnimTime());
            int step = (int) (t / FRAME_DURATION_SEC) % WALK_CYCLE.length;
            return WALK_CYCLE[step];
        }
        return 0;
    }

    public int getLoadedFrameCount(MonsterType type) {
        if (type == null) {
            return 0;
        }
        LoadedSpriteSheet sheet = getOrLoadSheet(type);
        return (sheet != null) ? sheet.frames.length : 0;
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

    private void renderHealthBarAndLabel(Graphics2D g, Monster monster, int cx, int visualTopY) {
        int r = Math.max(4, (int) Math.round(monster.getRadius()));
        int barWidth = Math.max(32, r * 2 + 6);
        int barHeight = 5;
        int barX = cx - barWidth / 2;
        int barY = visualTopY - 12;

        g.setColor(new Color(20, 24, 33, 200));
        g.fillRect(barX, barY, barWidth, barHeight);

        double ratio = Math.max(0.0, Math.min(1.0, monster.getHpRatio()));
        int fillWidth = (int) Math.round(barWidth * ratio);
        g.setColor(ratio > 0.5 ? new Color(34, 197, 94) : new Color(239, 68, 68));
        g.fillRect(barX, barY, fillWidth, barHeight);

        g.setColor(new Color(226, 232, 240));
        g.drawRect(barX, barY, barWidth, barHeight);

        String label = monster.getType().getDisplayName();
        if (monster instanceof BossMonster) {
            int phase = ((BossMonster) monster).getCurrentPhase();
            if (phase >= 2) {
                label = label + " [PHASE " + phase + "]";
            }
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

    // Load ảnh và cắt frame theo manifest.csv (x = i * frame_width_px, y = 0) rồi cache lại
    private LoadedSpriteSheet getOrLoadSheet(MonsterType type) {
        if (Boolean.TRUE.equals(spriteLookupDone.get(type))) {
            return spriteCache.get(type);
        }
        spriteLookupDone.put(type, Boolean.TRUE);

        SpriteSheetSpec spec = getManifestSpecs().get(type.name().toLowerCase(Locale.ROOT));
        BufferedImage rawSheet = null;
        if (spec != null && spec.relativePath != null && !spec.relativePath.isEmpty()) {
            rawSheet = loadImage(
                    "assets/sprites/" + spec.relativePath,
                    "/sprites/" + spec.relativePath
            );
        }

        String fileName = type.getSpriteFileName();
        if (rawSheet == null) {
            rawSheet = loadImage("assets/sprites/enemies/" + fileName, "/sprites/enemies/" + fileName);
        }
        if (rawSheet == null) {
            rawSheet = loadImage("assets/sprites/" + fileName, "/sprites/" + fileName);
        }
        if (rawSheet == null) {
            return null;
        }

        int sheetW = rawSheet.getWidth();
        int sheetH = rawSheet.getHeight();
        int frameW;
        int frameH;
        int count;
        int anchorX;
        int anchorY;

        if (spec != null
                && spec.frameWidth > 0
                && spec.frameHeight > 0
                && spec.frameCount > 0
                && spec.frameHeight <= sheetH
                && spec.frameWidth * spec.frameCount <= sheetW) {
            frameW = spec.frameWidth;
            frameH = spec.frameHeight;
            count = spec.frameCount;
            anchorX = spec.anchorX;
            anchorY = spec.anchorY;
        } else if (sheetH > 0 && sheetW >= sheetH * 2 && sheetW % sheetH == 0) {
            frameW = sheetH;
            frameH = sheetH;
            count = sheetW / sheetH;
            anchorX = frameW / 2;
            anchorY = frameH / 2;
        } else {
            frameW = sheetW;
            frameH = sheetH;
            count = 1;
            anchorX = frameW / 2;
            anchorY = frameH / 2;
        }

        BufferedImage[] frames = new BufferedImage[count];
        for (int i = 0; i < count; i++) {
            frames[i] = rawSheet.getSubimage(i * frameW, 0, frameW, frameH);
        }

        LoadedSpriteSheet loaded = new LoadedSpriteSheet(frames, anchorX, anchorY);
        spriteCache.put(type, loaded);
        return loaded;
    }

    private Map<String, SpriteSheetSpec> getManifestSpecs() {
        if (manifestSpecs != null) {
            return manifestSpecs;
        }
        Map<String, SpriteSheetSpec> parsed = new HashMap<>();
        try (InputStream stream = openTextStream("assets/sprites/manifest.csv", "/sprites/manifest.csv")) {
            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    boolean firstLine = true;
                    while ((line = reader.readLine()) != null) {
                        if (firstLine) {
                            firstLine = false;
                            continue;
                        }
                        String trimmed = line.trim();
                        if (trimmed.isEmpty()) {
                            continue;
                        }
                        String[] cols = trimmed.split(",");
                        if (cols.length < 8) {
                            continue;
                        }
                        String id = cols[0].trim().toLowerCase(Locale.ROOT);
                        String file = cols[2].trim();
                        int fw = Integer.parseInt(cols[3].trim());
                        int fh = Integer.parseInt(cols[4].trim());
                        int fc = Integer.parseInt(cols[5].trim());
                        int ax = Integer.parseInt(cols[6].trim());
                        int ay = Integer.parseInt(cols[7].trim());
                        parsed.put(id, new SpriteSheetSpec(file, fw, fh, fc, ax, ay));
                    }
                }
            }
        } catch (IOException | NumberFormatException ignored) {
            // Fallback về cắt tự động theo chiều cao ảnh nếu không đọc được manifest.csv
        }
        manifestSpecs = parsed;
        return manifestSpecs;
    }

    private static InputStream openTextStream(String localPath, String resourcePath) throws IOException {
        File localFile = new File(localPath);
        if (localFile.isFile()) {
            return new FileInputStream(localFile);
        }
        return MonsterRenderer.class.getResourceAsStream(resourcePath);
    }

    private static BufferedImage loadImage(String localPath, String resourcePath) {
        File localFile = new File(localPath);
        if (localFile.isFile()) {
            try {
                return ImageIO.read(localFile);
            } catch (IOException ignored) {
                return null;
            }
        }
        try (InputStream stream = MonsterRenderer.class.getResourceAsStream(resourcePath)) {
            if (stream != null) {
                return ImageIO.read(stream);
            }
        } catch (IOException ignored) {
            return null;
        }
        return null;
    }
}
