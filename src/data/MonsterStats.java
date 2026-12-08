package data;

/**
 * Lưu trữ bộ chỉ số gốc của một loại quái vật và cung cấp công thức tăng sức mạnh theo Wave.
 *
 * <p><b>1. Tác dụng:</b>
 * Tách phần "dữ liệu cân bằng game" (Data) ra khỏi phần "hành vi" (Logic trong {@code entities}).
 * Bao gồm máu tối đa, tốc độ (pixel/giây), sát thương, bán kính hitbox, tầm đánh,
 * thời gian hồi chiêu, điểm số và kinh nghiệm khi bị tiêu diệt.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Single Responsibility Principle (SRP):</b> Class này chỉ giữ dữ liệu cấu hình và
 *       công thức scale chỉ số; không chứa logic di chuyển hay vẽ đồ họa.</li>
 *   <li><b>Immutable Object (Đối tượng bất biến):</b> Mọi field đều là {@code private final}
 *       và không có hàm setter. Khi gọi {@link #scaleForWave(int)}, hàm trả về một
 *       {@code MonsterStats} MỚI thay vì sửa đè dữ liệu gốc, đảm bảo chỉ số gốc không bao giờ
 *       bị biến dạng sau nhiều lần sinh quái.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn cân bằng lại game (tăng/giảm máu, tốc độ từng loại quái): chỉ cần sửa các con số
 *       trong {@link #defaultsFor(MonsterType)}.</li>
 *   <li>Muốn quái mạnh nhanh hơn hoặc chậm hơn qua từng wave: sửa các hệ số {@code 0.18}, {@code 0.10},
 *       {@code 0.15} trong {@link #scaleForWave(int)}.</li>
 * </ul>
 */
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

    /**
     * Tính toán bộ chỉ số mới đã được tăng sức mạnh theo số wave hiện tại.
     *
     * <p><b>Logic toán học:</b>
     * <ul>
     *   <li>Giới hạn {@code safeWave = Math.max(1, wave)} để tránh âm hoặc bằng 0.</li>
     *   <li>Ở Wave 1: {@code safeWave - 1 = 0} nên các hệ số nhân đều bằng {@code 1.0} (giữ nguyên chỉ số gốc).</li>
     *   <li>Mỗi wave tiếp theo: Máu tăng thêm +18%, Sát thương tăng +10%, Điểm thưởng tăng +15%.</li>
     *   <li>Tốc độ, bán kính hitbox, tầm đánh, hồi chiêu và EXP giữ nguyên để không làm hỏng cảm giác chơi.</li>
     * </ul>
     *
     * @param wave chỉ số wave hiện tại (bắt đầu từ 1)
     * @return một đối tượng {@code MonsterStats} mới đã scale cho wave đó
     */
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

    /**
     * Trả về bộ chỉ số mặc định (Wave 1) tương ứng với từng loại quái.
     *
     * @param type loại quái vật trong {@link MonsterType}
     * @return đối tượng {@code MonsterStats} gốc chưa scale
     */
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
