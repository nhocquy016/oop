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

    // Chỉ số mặc định ở Wave 1 cho từng loại quái — đồng bộ theo src/data/enemies.csv & weapons.csv (snow_bolt = 10 dmg)
    public static MonsterStats defaultsFor(MonsterType type) {
        if (type == null) {
            throw new IllegalArgumentException("MonsterType khong duoc phep null");
        }
        switch (type) {
            case CHASER:
                // 27 HP = 3 phát snow_bolt (10 dmg), tốc độ 82, radius 8, dmg 8, cd 0.85s, 3 EXP
                return new MonsterStats(27.0, 82.0, 8.0, 8.0, 18.0, 0.85, 10, 3);
            case RUNNER:
                // 18 HP = 2 phát snow_bolt (10 dmg), tốc độ 145, radius 7, dmg 6, cd 0.65s, 2 EXP
                return new MonsterStats(18.0, 145.0, 6.0, 7.0, 16.0, 0.65, 12, 2);
            case TANK:
                // 70 HP = 7 phát snow_bolt (10 dmg), tốc độ 54, radius 12, dmg 19, cd 1.30s, 8 EXP
                return new MonsterStats(70.0, 54.0, 19.0, 12.0, 22.0, 1.30, 25, 8);
            case RANGED:
                // 37 HP = 4 phát snow_bolt (10 dmg), tốc độ 64, radius 9, dmg 11, tầm 210, cd 1.80s, 6 EXP
                return new MonsterStats(37.0, 64.0, 11.0, 9.0, 210.0, 1.80, 20, 6);
            case FROST_BOSS:
                // 480 HP = 48 phát snow_bolt (10 dmg), tốc độ 70, radius 20, dmg 24, cd 1.10s, 36 EXP
                return new MonsterStats(480.0, 70.0, 24.0, 20.0, 340.0, 1.10, 200, 36);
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
