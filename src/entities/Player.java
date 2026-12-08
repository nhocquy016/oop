package entities;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.Set;

public class Player {
    private final double startX;
    private final double startY;

    public double x;
    public double y;
    public int radius = 16;
    public double speed = 200.0; // pixel / giây

    public double maxHp = 100.0;
    public double hp = 100.0;
    public double damageMult = 1.0;
    public double attackSpeedMult = 1.0;
    public double pickupRange = 80.0;

    public int level = 1;
    public int exp = 0;
    public int nextLevelExp = 20;

    public double invulnTimer = 0.0;
    public double invulnDuration = 0.4;

    public Player(double x, double y) {
        this.startX = x;
        this.startY = y;
        reset();
    }

    public void reset() {
        this.x = startX;
        this.y = startY;
        this.radius = 16;
        this.speed = 200.0;

        this.maxHp = 100.0;
        this.hp = this.maxHp;
        this.damageMult = 1.0;
        this.attackSpeedMult = 1.0;
        this.pickupRange = 80.0;

        this.level = 1;
        this.exp = 0;
        this.nextLevelExp = 20;
        this.invulnTimer = 0.0;
    }

    public void update(double dt, Set<Integer> pressedKeys, int worldWidth, int worldHeight) {
        if (invulnTimer > 0.0) {
            invulnTimer = Math.max(0.0, invulnTimer - dt);
        }

        double dx = 0.0;
        double dy = 0.0;

        if (pressedKeys.contains(KeyEvent.VK_A) || pressedKeys.contains(KeyEvent.VK_LEFT)) {
            dx -= 1.0;
        }
        if (pressedKeys.contains(KeyEvent.VK_D) || pressedKeys.contains(KeyEvent.VK_RIGHT)) {
            dx += 1.0;
        }
        if (pressedKeys.contains(KeyEvent.VK_W) || pressedKeys.contains(KeyEvent.VK_UP)) {
            dy -= 1.0;
        }
        if (pressedKeys.contains(KeyEvent.VK_S) || pressedKeys.contains(KeyEvent.VK_DOWN)) {
            dy += 1.0;
        }

        if (dx != 0.0 && dy != 0.0) {
            double invSqrt2 = 1.0 / Math.sqrt(2.0);
            dx *= invSqrt2;
            dy *= invSqrt2;
        }

        x += dx * speed * dt;
        y += dy * speed * dt;

        x = Math.max(radius, Math.min(worldWidth - radius, x));
        y = Math.max(radius, Math.min(worldHeight - radius, y));
    }

    public boolean takeDamage(double amount) {
        if (invulnTimer > 0.0 || amount <= 0.0) {
            return false;
        }
        hp = Math.max(0.0, hp - amount);
        invulnTimer = invulnDuration;
        return true;
    }

    public boolean isDead() {
        return hp <= 0.0;
    }

    public boolean gainExp(int amount) {
        exp += amount;
        boolean leveledUp = false;
        while (exp >= nextLevelExp) {
            exp -= nextLevelExp;
            level++;
            nextLevelExp = (int) (nextLevelExp * 1.35) + 10;
            leveledUp = true;
        }
        return leveledUp;
    }

    public void draw(Graphics2D g2, double cameraX, double cameraY) {
        if (invulnTimer > 0.0 && ((int) (invulnTimer * 20)) % 2 == 0) {
            return;
        }
        int drawX = (int) (x - cameraX) - radius;
        int drawY = (int) (y - cameraY) - radius;
        g2.setColor(new Color(70, 180, 255));
        g2.fillOval(drawX, drawY, radius * 2, radius * 2);
    }
}