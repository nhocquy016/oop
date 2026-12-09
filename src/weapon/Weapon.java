package weapon;

import rarity.Rarity;
import java.util.Random;

public class Weapon {

    private final WeaponConfig config;
    private static final Random random = new Random();
    
    private int currentAmmo;
    private int reserveAmmo;
    
    private double cooldownTimer;
    private double reloadTimer;

    private boolean reloading;
    
    private final WeaponStats stats;
    private final Rarity rarity;

    public Weapon(
        WeaponConfig config,
        WeaponStats stats,
        Rarity rarity
    ) {
        this.config = config;
        this.stats = stats;
        this.rarity = rarity;

        this.currentAmmo = config.magazineSize;
        this.reserveAmmo = config.magazineSize * (config.maxMagazines - 1);
        
    }

    public int getDamage() {
        double damage = stats.getDamage(config.damage);

        return (int) (damage * rarity.getDamageMultiplier());
    }
    
    public double getCriticalDamageMultiplier() {
        return stats.getCriticalDamageMultiplier(
            config.criticalDamageMultiplier
        );
    }
    
    public boolean isCriticalHit() {
        return random.nextDouble() < stats.getCriticalChance();
    }
    
    public int calculateDamage() {
        double damage = getDamage();

        if (isCriticalHit()) {
            damage *= getCriticalDamageMultiplier();
        }

        return (int) Math.round(damage);
    }
    
    public void update(double deltaTime) {
        if (cooldownTimer > 0) {
            cooldownTimer = Math.max(0, cooldownTimer - deltaTime);
        }

        if (reloading) {
            reloadTimer -= deltaTime;

            if (reloadTimer <= 0) {
                int needed = config.magazineSize - currentAmmo;
                int transferred = Math.min(needed, reserveAmmo);

                currentAmmo += transferred;
                reserveAmmo -= transferred;

                reloading = false;
                reloadTimer = 0;
            }
        }
    }

    public boolean tryFire() {

        if (reloading || cooldownTimer > 0 ||
            currentAmmo <= 0) {
            return false;
        }

        currentAmmo--;
        cooldownTimer = stats.getFireCooldown(config.fireCooldown);

        return true;
    }

    public void reload() {

    if (reloading ||
        currentAmmo == config.magazineSize ||
        reserveAmmo <= 0) {
        return;
    }

    reloading = true;
    reloadTimer = stats.getReloadTime(config.reloadDuration)
        * rarity.getReloadMultiplier();
}

    public WeaponConfig getConfig() {
        return config;
    }

    public int getCurrentAmmo() {
        return currentAmmo;
    }

    public boolean isReloading() {
        return reloading;
    }
    public Rarity getRarity() {
        return rarity;
    }
    public double getCriticalChance() {
        return stats.getCriticalChance(config.baseCriticalChance);
    }

}
