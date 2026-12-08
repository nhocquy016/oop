package data;

// Bộ chỉ số gốc của từng loại quái (máu, tốc độ, sát thương, bán kính...) và hàm tăng chỉ số theo wave
public final class MonsterStats {

    private final double maxHp;
    private final double speed;
    private final double damage;
    private final double radius;
    private final double attackRange;
    private final double attackCooldown;
    private final int scoreValue;
    private final int expValue;

    public MonsterStats(
            double maxHp,
            double speed,
            double damage,
            double radius,
            double attackRange,
            double attackCooldown,
            int scoreValue,
            int expValue) {
        this.maxHp = maxHp;
        this.speed = speed;
        this.damage = damage;
        this.radius = radius;
        this.attackRange = attackRange;
        this.attackCooldown = attackCooldown;
        this.scoreValue = scoreValue;
        this.expValue = expValue;
    }

    // Tăng máu (+18%), sát thương (+10%) và điểm (+15%) theo mỗi wave; các chỉ số khác giữ nguyên
    public MonsterStats scaleForWave(int wave) {
        int safeWave = Math.max(1, wave);
        int steps = safeWave - 1;

        double hpMultiplier = 1.0 + 0.18 * steps;
        double damageMultiplier = 1.0 + 0.10 * steps;
        double scoreMultiplier = 1.0 + 0.15 * steps;

        int scaledScore = (int) Math.round(this.scoreValue * scoreMultiplier);

        return new MonsterStats(
                this.maxHp * hpMultiplier,
                this.speed,
                this.damage * damageMultiplier,
                this.radius,
                this.attackRange,
                this.attackCooldown,
                scaledScore,
                this.expValue
        );
    }

    // Chỉ số mặc định ở Wave 1 cho từng loại quái
    public static MonsterStats defaultsFor(MonsterType type) {
        if (type == null) {
            throw new IllegalArgumentException("MonsterType khong duoc phep null");
        }
        switch (type) {
            case CHASER:
                return new MonsterStats(60.0, 95.0, 10.0, 16.0, 24.0, 0.9, 10, 5);
            case RUNNER:
                return new MonsterStats(30.0, 165.0, 7.0, 12.0, 20.0, 0.6, 12, 5);
            case TANK:
                return new MonsterStats(180.0, 55.0, 22.0, 24.0, 32.0, 1.4, 25, 12);
            case RANGED:
                return new MonsterStats(45.0, 85.0, 12.0, 15.0, 260.0, 1.5, 20, 10);
            case FROST_BOSS:
                return new MonsterStats(600.0, 70.0, 25.0, 36.0, 340.0, 1.6, 200, 100);
            default:
                throw new IllegalArgumentException("Chua ho tro MonsterType: " + type);
        }
    }

    public double getMaxHp() {
        return maxHp;
    }

    public double getSpeed() {
        return speed;
    }

    public double getDamage() {
        return damage;
    }

    public double getRadius() {
        return radius;
    }

    public double getAttackRange() {
        return attackRange;
    }

    public double getAttackCooldown() {
        return attackCooldown;
    }

    public int getScoreValue() {
        return scoreValue;
    }

    public int getExpValue() {
        return expValue;
    }
}
