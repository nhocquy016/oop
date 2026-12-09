package pickup;

import java.awt.*;
import java.awt.image.BufferedImage;

public abstract class Pickup {

    protected double x;
    protected double y;

    protected BufferedImage sprite;

    protected boolean collected = false;

    public Pickup(
        double x,
        double y,
        BufferedImage sprite
    ) {
        this.x = x;
        this.y = y;
        this.sprite = sprite;
    }

    public abstract void onCollect(Player player);

    public void draw(Graphics2D g) {
        if (collected) return;

        if (sprite != null) {
            g.drawImage(
                sprite,
                (int) x - sprite.getWidth() / 2,
                (int) y - sprite.getHeight() / 2,
                null
            );
        }
    }

    public boolean isCollected() {
        return collected;
    }

    public void setCollected(boolean collected) {
        this.collected = collected;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }
}
