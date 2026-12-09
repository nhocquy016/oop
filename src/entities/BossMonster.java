package entities;

import core.MonsterContext;
import data.MonsterStats;
import data.MonsterType;

// Boss mùa đông (Winter Lord): Phase 1 bắn 3 tia; khi máu <= 50% sang Phase 2 chạy nhanh hơn, bắn 5 tia và gọi 3 Runner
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

    // Chuyển từ Phase 1 sang Phase 2 đúng 1 lần khi máu Boss còn <= 50%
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

    // Phase hiện tại của Boss (1 hoặc 2)
    public int getCurrentPhase() {
        return currentPhase;
    }
}
