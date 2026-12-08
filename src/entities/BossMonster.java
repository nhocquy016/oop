package entities;

import core.MonsterContext;
import data.MonsterStats;
import data.MonsterType;

/**
 * Boss mùa đông (Winter Lord) với 2 giai đoạn chiến đấu theo ngưỡng máu:
 * <ul>
 *   <li><b>Phase 1 (HP &gt; 50%):</b> Đuổi theo mục tiêu và bắn chùm 3 tia.</li>
 *   <li><b>Phase 2 (HP &le; 50%):</b> Tăng 35% tốc độ, giảm hồi chiêu còn 75%,
 *       chuyển sang bắn 5 tia hình quạt 50 độ và triệu hồi 3 {@link MonsterType#RUNNER}.</li>
 * </ul>
 */
public class BossMonster extends Monster {

    private static final double ENRAGE_HP_THRESHOLD = 0.50;
    private static final int MINION_COUNT = 3;

    private int currentPhase = 1;

    public BossMonster(
            MonsterType type,
            double x,
            double y,
            MonsterStats stats,
            MovementStrategy moveStrategy,
            AttackStrategy attackStrategy) {
        super(type, x, y, stats, moveStrategy, attackStrategy);
    }

    @Override
    protected void onBeforeAct(double dt, MonsterContext ctx) {
        checkPhaseTransition(ctx);
    }

    @Override
    public void takeDamage(double amount, MonsterContext ctx) {
        super.takeDamage(amount, ctx);
        if (ctx != null) {
            checkPhaseTransition(ctx);
        }
    }

    /**
     * Kiểm tra điều kiện chuyển từ Phase 1 sang Phase 2.
     * Chỉ kích hoạt đúng 1 lần khi Boss còn sống và tỉ lệ máu tụt xuống {@code <= 50%}.
     */
    protected void checkPhaseTransition(MonsterContext ctx) {
        if (currentPhase == 1 && isAlive() && getHpRatio() <= ENRAGE_HP_THRESHOLD) {
            currentPhase = 2;

            // Tăng tốc độ di chuyển (+35%) và bắn nhanh hơn (cooldown còn 75%)
            setBaseSpeed(getBaseSpeed() * 1.35);
            setAttackCooldown(getAttackCooldown() * 0.75);

            // Hoán đổi Strategy sang bắn tỏa 5 tia rộng hơn (50 độ)
            setAttackStrategy(new SpreadShotAttack(5, 50.0, 230.0, 7.0));

            // Triệu hồi 3 Ice Wolf (RUNNER) đứng đều thành vòng tròn quanh Boss
            if (ctx != null) {
                double summonRadius = getRadius() + 25.0;
                for (int i = 0; i < MINION_COUNT; i++) {
                    double angle = (2.0 * Math.PI * i) / MINION_COUNT;
                    double mx = getX() + Math.cos(angle) * summonRadius;
                    double my = getY() + Math.sin(angle) * summonRadius;
                    ctx.summonMinion(MonsterType.RUNNER, mx, my);
                }
            }
        }
    }

    /**
     * @return giai đoạn hiện tại của Boss ({@code 1} hoặc {@code 2})
     */
    public int getCurrentPhase() {
        return currentPhase;
    }
}
