package rarity;

public enum Rarity {
    COMMON(1.0, 1.0),
    UNCOMMON(1.10, 0.98),
    RARE(1.25, 0.95),
    EPIC(1.45, 0.90),
    LEGENDARY(1.70, 0.85);

    private final double damageMultiplier;
    private final double reloadMultiplier;

    Rarity(double damageMultiplier, double reloadMultiplier) {
        this.damageMultiplier = damageMultiplier;
        this.reloadMultiplier = reloadMultiplier;
    }

    public double getDamageMultiplier() {
        return damageMultiplier;
    }

    public double getReloadMultiplier() {
        return reloadMultiplier;
    }
}