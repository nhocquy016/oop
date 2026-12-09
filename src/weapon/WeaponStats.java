package weapon;

public class WeaponStats {

    private double damageMultiplier = 1.0;
    private double reloadMultiplier = 1.0;
    private double fireRateMultiplier = 1.0;
    private double bonusDamage = 0;
    private double criticalChanceBonus = 0.0;
    private double criticalDamageBonus = 0.0;

    public double getDamage(double baseDamage) {
        return (baseDamage + bonusDamage) * damageMultiplier;
    }

    public double getReloadTime(double baseTime) {
        return baseTime * reloadMultiplier;
    }

    public double getFireCooldown(double baseCooldown) {
        return baseCooldown / fireRateMultiplier;
    }

    public double getCriticalChance(double baseChance) {
        return Math.min(baseChance + criticalChanceBonus, 1.0);
    }

    public void increaseCriticalChance(double amount) {
        criticalChanceBonus += amount;
    }
    
    public double getCriticalDamageMultiplier(double baseMultiplier) {
        return baseMultiplier + criticalDamageBonus;
    }

    public void increaseCriticalDamage(double amount) {
        criticalDamageBonus += amount;
    }

    public void increaseDamage(double amount) {
        bonusDamage += amount;
    }

    public void increaseDamageMultiplier(double amount) {
        damageMultiplier += amount;
    }

    public void reduceReloadTime(double percentage) {
        reloadMultiplier *= (1.0 - percentage);
    }

    public void reduceFireCooldown(double percentage) {
        fireRateMultiplier *= (1.0 - percentage);
    }
    
    public void increaseFireRate(double percentage) {
        fireRateMultiplier *= (1.0 + percentage);
    }

    public void reduceDamage(double amount) {
        damageMultiplier -= amount;
    }

}