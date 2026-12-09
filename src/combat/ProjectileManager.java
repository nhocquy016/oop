package combat;

import weapon.Weapon;
import entities.Monster;
import entities.SlowEffect;
import core.MonsterContext;
import entities.Player;

import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;

public class ProjectileManager {

    private final ArrayList<Projectile> projectiles =
        new ArrayList<>();

    public void fire(
        Weapon weapon,
        double playerX,
        double playerY,
        double mouseX,
        double mouseY
    ) {
        if (weapon == null || !weapon.tryFire()) {
            return;
        }

        double angle = Math.atan2(
            mouseY - playerY,
            mouseX - playerX
        );

        double speed = 350;

        double vx = Math.cos(angle) * speed;
        double vy = Math.sin(angle) * speed;

        double spawnX = playerX + Math.cos(angle) * 15;
        double spawnY = playerY + Math.sin(angle) * 15;

        int damage = weapon.calculateDamage();

        projectiles.add(
            new Projectile(
                spawnX,
                spawnY,
                vx,
                vy,
                damage
            )
        );
    }

    public void update(double deltaTime) {
        for (Projectile p : projectiles) {
            p.update(deltaTime);
        }

        projectiles.removeIf(
            p -> p.getX() < 0 || p.getX() > 1280
              || p.getY() < 0 || p.getY() > 720
        );
    }

    public void checkCollisions(
        ArrayList<Monster> monsters,
        Player player,
        MonsterContext worldContext
    ) {
        Iterator<Projectile> iterator = projectiles.iterator();

        while (iterator.hasNext()) {
            Projectile projectile = iterator.next();

            for (Monster enemy : monsters) {

                if (!enemy.isAlive()) {
                    continue;
                }

                if (enemy.intersectsCircle(
                    projectile.getX(),
                    projectile.getY(),
                    projectile.getRadius()
                )) {

                    double finalDamage = projectile.getDamage();

                    enemy.takeDamage(finalDamage, worldContext);

                    // Apply slow effect
                    if (Math.random() < player.getSlowChance()) {
                        enemy.addStatusEffect(
                            new SlowEffect(0.60, 3.0)
                        );
                    }

                    iterator.remove();
                    break;
                }
            }
        }
    }

    public void draw(Graphics2D g) {
        for (Projectile p : projectiles) {
            p.draw(g);
        }
    }
}