package weapon;

import java.awt.image.BufferedImage;

public class WeaponConfig {

    public String id;
    public String name;
    public WeaponCategory category;

    public int damage;
    public int magazineSize;
    public int maxMagazines;
    public int projectilesPerShot;

    public double fireCooldown;
    public double reloadDuration;
    public double projectileSpeed;
    public double spreadAngle;
    public double baseCriticalChance;
    public double criticalDamageMultiplier;

    public BufferedImage sprite;

    public WeaponConfig(
        String id,
        String name,
        WeaponCategory category,
        int damage,
        int magazineSize,
        int projectilesPerShot,
        double baseCriticalChance,
        double criticalDamageMultiplier,
        double fireCooldown,
        double reloadDuration,
        double projectileSpeed,
        double spreadAngle,
        int maxMagazines,
        BufferedImage sprite
    ) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.damage = damage;
        this.magazineSize = magazineSize;
        this.projectilesPerShot = projectilesPerShot;
        this.baseCriticalChance = baseCriticalChance;
        this.criticalDamageMultiplier = criticalDamageMultiplier;
        this.fireCooldown = fireCooldown;
        this.reloadDuration = reloadDuration;
        this.projectileSpeed = projectileSpeed;
        this.spreadAngle = spreadAngle;
        this.maxMagazines = maxMagazines;
        this.sprite = sprite;
    }
}
