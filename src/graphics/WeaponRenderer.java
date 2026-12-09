package graphics;

import weapon.Weapon;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

public class WeaponRenderer {

    public static void draw(
        Graphics2D g,
        Weapon weapon,
        double playerX,
        double playerY,
        double mouseX,
        double mouseY
    ) {
        BufferedImage sprite = weapon.getSprite();

        if (sprite == null) return;

        // Calculate aiming angle
        double angle = Math.atan2(
            mouseY - playerY,
            mouseX - playerX
        );

        // Position weapon slightly away from player center
        double offset = 8;

        double weaponX =
            playerX + Math.cos(angle) * offset;

        double weaponY =
            playerY + Math.sin(angle) * offset;

        // Weapon pivot point (grip)
        double pivotX = 5;
        double pivotY = sprite.getHeight() / 2.0;

        AffineTransform oldTransform = g.getTransform();

        AffineTransform transform = new AffineTransform();

        transform.translate(weaponX, weaponY);
        transform.rotate(angle);
        transform.translate(-pivotX, -pivotY);

        g.drawImage(sprite, transform, null);

        g.setTransform(oldTransform);
    }
}
