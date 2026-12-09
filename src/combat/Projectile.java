package combat;

import java.awt.*;

public class Projectile {

    private double x;
    private double y;

    private double velocityX;
    private double velocityY;

    private final int damage;
    private final int size;

    public Projectile(
        double x,
        double y,
        double velocityX,
        double velocityY,
        int damage
    ) {
        this.x = x;
        this.y = y;

        this.velocityX = velocityX;
        this.velocityY = velocityY;

        this.damage = damage;
        this.size = 3;
    }

    public void update(double deltaTime) {
        x += velocityX * deltaTime;
        y += velocityY * deltaTime;
    }

    public void draw(Graphics2D g) {
        g.fillOval(
            (int) x,
            (int) y,
            size,
            size
        );
    }

    public int getDamage() {
        return damage;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public int getRadius() {
        return size / 2;
    }
}