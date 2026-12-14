package ui;

import core.*;
import data.Balance;
import data.SnowMap;
import entities.Monster;
import systems.Combat;
import systems.CharacterSkill;
import java.awt.geom.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

public final class GameView {
    private static final Color INK = new Color(17,39,57), PANEL = new Color(21,48,67),
            WHITE = new Color(240,248,246), MINT = new Color(139,231,202), GOLD = new Color(255,210,124);
    private final Map<String,BufferedImage> images = new HashMap<>();
    private final MonsterRenderer monsters = new MonsterRenderer();

    public GameView() {
        try {
            java.util.List<String> manifest = Files.readAllLines(Path.of("assets/sprites/manifest.csv"));
            for (String line : manifest.subList(1,manifest.size())) {
                String[] row = line.split(",");
                images.put(row[0], ImageIO.read(Path.of("assets/sprites",row[2]).toFile()));
            }
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    private void sprite(Graphics2D g, String id, int frame, int x, int y, int scale) {
        BufferedImage image = images.get(id);
        int size = image.getHeight();
        g.drawImage(image,x,y,x+size*scale,y+size*scale,frame*size,0,(frame+1)*size,size,null);
    }

    private static void box(Graphics2D g,int x,int y,int w,int h,Color color) {
        g.setColor(color);
        g.fillRoundRect(x,y,w,h,14,14);
    }

    private static void label(Graphics2D g,String value,int x,int y,int size,Color color) {
        g.setFont(new Font("SansSerif",Font.BOLD,size));
        g.setColor(color);
        g.drawString(value,x,y);
    }

    public void draw(Graphics2D g, RunContext run, boolean moving) {
        draw(g,run,moving,0,0);
    }

    public void draw(Graphics2D g,RunContext run,boolean moving,double extraX,double extraY) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (run.phase == GamePhase.MENU) return;
        int cameraX = (int)Math.floor(run.player.x - SnowMap.WIDTH/2.0);
        int cameraY = (int)Math.floor(run.player.y - SnowMap.HEIGHT/2.0);
        int left = cameraX-(int)Math.ceil(extraX), top = cameraY-(int)Math.ceil(extraY);
        int right = cameraX+SnowMap.WIDTH+(int)Math.ceil(extraX);
        int bottom = cameraY+SnowMap.HEIGHT+(int)Math.ceil(extraY);
        AffineTransform screen = g.getTransform();
        g.translate(-cameraX,-cameraY);
        drawSnow(g,left,top,right,bottom);
        for (SnowMap.Prop prop : run.map.visibleProps(left-40,top-40,right+40,bottom+60)) {
            if (prop.getX() < left-40 || prop.getX() > right+40
                    || prop.getY() < top-40 || prop.getY() > bottom+60) continue;
            sprite(g,prop.sprite,0,(int)prop.getX()-32,(int)prop.getY()-54,2);
        }
        if (run.skill.kind() == CharacterSkill.Kind.VILLAGER) drawSkill(g,run.skill);
        for (Combat.Drop drop : run.pickups) sprite(g,drop.sprite,0,(int)drop.x-8,(int)drop.y-8,1);
        for (Monster enemy : run.enemies) monsters.render(g,enemy,run.elapsedTime);
        int frame = moving ? new int[]{1,0,2,0}[(int)(run.elapsedTime*8)&3] : 0;
        if (run.player.invulnTimer > 0) frame = 3;
        drawPlayer(g,run,frame);
        for (Combat.Shot shot : run.projectiles) {
            AffineTransform old = g.getTransform();
            g.translate(shot.x,shot.y);
            g.rotate(Math.atan2(shot.vy,shot.vx));
            sprite(g,shot.sprite,0,-8,-8,1);
            g.setTransform(old);
        }
        if (run.skill.kind() != CharacterSkill.Kind.VILLAGER) drawSkill(g,run.skill);
        drawSlash(g,run.combat);
        g.setTransform(screen);
        box(g,12,10,936,52,INK);
        label(g,"HP  "+(int)Math.ceil(run.player.hp)+"/"+(int)run.player.maxHp,26,34,16,WHITE);
        bar(g,26,43,139,run.player.hp/run.player.maxHp,new Color(247,124,111));
        label(g,"Cấp "+run.player.level+"   EXP "+run.player.exp+"/"+run.player.nextLevelExp,185,34,16,WHITE);
        bar(g,185,43,166,(double)run.player.exp/run.player.nextLevelExp,MINT);
        label(g,"Đợt "+run.waves.getCurrentWave()+"     "+clock(run.elapsedTime)+"     Hạ gục "+run.kills,650,43,18,WHITE);
        box(g,12,SnowMap.HEIGHT-44,700,34,INK);
        ability(g,"K/Chuột trái · "+run.combat.rangedName(),26,run.combat.rangedCooldown());
        ability(g,"J/Chuột phải · "+run.combat.meleeName(),260,run.combat.meleeCooldown());
        ability(g,"Space · "+run.skill.kind().label,510,run.skill.remaining());
        if (run.phase == GamePhase.LEVEL_UP) {
            overlay(g,left-cameraX,top-cameraY,right-left,bottom-top);
            label(g,"Chọn nâng cấp",110,177,48,WHITE);
            label(g,"Nhấn phím 1, 2 hoặc 3 để chọn",112,218,18,MINT);
            int i = 0;
            for (String choice : run.combat.choices) {
                int x = 110 + i * 250;
                box(g,x,257,232,145,PANEL);
                label(g,Integer.toString(i+1),x+16,295,24,GOLD);
                label(g,name(choice),x+16,338,20,WHITE);
                label(g,description(choice,run),x+16,373,14,MINT);
                i++;
            }
        }
    }

    private void drawSnow(Graphics2D g,int left,int top,int right,int bottom) {
        for (int y = Math.floorDiv(top,32); y*32 < bottom; y++) {
            for (int x = Math.floorDiv(left,32); x*32 < right; x++) {
                int hash = x * 73856093 ^ y * 19349663;
                g.drawImage(images.get(hash % 9 == 0 ? "snow_drift" : "snow"),x*32,y*32,null);
            }
        }
    }

    private void drawPlayer(Graphics2D g,RunContext run,int frame) {
        BufferedImage image = images.get(run.characterData().get("sprite_id"));
        int x = (int)run.player.x-32, y = (int)run.player.y-54;
        boolean left = Math.cos(run.player.direction()) < -0.1;
        g.drawImage(image,left ? x+64 : x,y,left ? x : x+64,y+64,
                frame*32,0,(frame+1)*32,32,null);
    }

    private static void ability(Graphics2D g,String name,int x,double remaining) {
        String value = remaining <= 0 ? "✓" : String.format(Locale.ROOT,"%.1fs",remaining);
        label(g,name+"  "+value,x,SnowMap.HEIGHT-22,14,remaining <= 0 ? MINT : WHITE);
    }

    private static void drawSlash(Graphics2D g,Combat combat) {
        if (combat.slashTime() <= 0) return;
        double r = combat.slashRange();
        double angle = Math.toDegrees(combat.slashAngle());
        double span = Math.toDegrees(combat.slashHalfAngle());
        Arc2D arc = new Arc2D.Double(combat.slashX()-r,combat.slashY()-r,2*r,2*r,
                -angle-span,2*span,Arc2D.PIE);
        g.setColor(new Color(255,204,94,110));
        g.fill(arc);
        g.setColor(new Color(255,243,183));
        g.draw(arc);
    }

    private static void drawSkill(Graphics2D g,CharacterSkill skill) {
        java.util.List<CharacterSkill.Point> points = skill.points();
        if (points.isEmpty()) return;
        Stroke old = g.getStroke();
        CharacterSkill.Point origin = points.get(0);
        switch (skill.kind()) {
            case KNIGHT:
                g.setColor(new Color(242,182,83,100));
                g.fill(new Ellipse2D.Double(origin.x-105,origin.y-105,210,210));
                g.setColor(GOLD);
                g.setStroke(new BasicStroke(3));
                g.draw(new Ellipse2D.Double(origin.x-105,origin.y-105,210,210));
                break;
            case SVBK:
                g.setColor(GOLD);
                g.setStroke(new BasicStroke(3));
                for (int i = 1; i < points.size(); i++) {
                    CharacterSkill.Point a = points.get(i-1), b = points.get(i);
                    g.draw(new Line2D.Double(a.x,a.y,b.x,b.y));
                    g.fill(new Rectangle2D.Double(b.x-4,b.y-5,8,10));
                }
                if (skill.bookBlastVisible()) {
                    CharacterSkill.Point blast = points.get(points.size()-1);
                    double radius = CharacterSkill.BOOK_BLAST_RADIUS;
                    Ellipse2D ring = new Ellipse2D.Double(blast.x-radius,blast.y-radius,2*radius,2*radius);
                    g.setColor(new Color(255,117,35,150));
                    g.fill(ring);
                    g.setColor(GOLD);
                    g.draw(ring);
                }
                break;
            case VILLAGER:
                CharacterSkill.Point end = points.get(1);
                g.setColor(new Color(58,172,227,130));
                g.setStroke(new BasicStroke(44,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(origin.x,origin.y,end.x,end.y));
                break;
        }
        g.setStroke(old);
    }

    private static void overlay(Graphics2D g,int x,int y,int width,int height) {
        g.setColor(new Color(12,34,50,220));
        g.fillRect(x,y,width,height);
    }
    private static void bar(Graphics2D g,int x,int y,int width,double fraction,Color color) {
        g.setColor(PANEL);
        g.fillRect(x,y,width,6);
        g.setColor(color);
        g.fillRect(x,y,(int)(width*fraction),6);
    }
    private static String clock(double seconds) {
        return String.format(Locale.ROOT,"%02d:%02d",(int)seconds/60,(int)seconds%60);
    }
    private static String description(String id,RunContext run) {
        Combat.WeaponUpgrade weapon = Combat.weaponUpgrade(id);
        if (weapon != null) return weapon.description;
        for (Balance.Row row : run.data.rows("upgrades")) {
            if (!row.get("id").equals(id)) continue;
            if (row.get("stat").endsWith("_mult")) return "+"+Math.round(row.number("amount")*100)+"% chỉ số gốc";
            return "+"+row.integer("amount")+" điểm";
        }
        throw new IllegalArgumentException(id);
    }
    private static String name(String id) {
        Combat.WeaponUpgrade weapon = Combat.weaponUpgrade(id);
        if (weapon != null) return weapon.label;
        switch (id) {
            case "sharper_attacks": return "Tăng sát thương";
            case "faster_attacks": return "Tăng tốc đánh";
            case "swift_steps": return "Tăng tốc chạy";
            case "wide_magnet": return "Tăng tầm nhặt";
            case "extra_health": return "Tăng máu tối đa";
            case "svbk": return "SVBK";
            default: return Character.toUpperCase(id.charAt(0))+id.substring(1).replace('_',' ');
        }
    }
}
