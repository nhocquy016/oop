package entities;

import core.MonsterContext;
import data.MonsterStats;
import data.MonsterType;

// Boss mùa đông (Winter Lord) với 3 pha theo src/data/boss_phases.csv:
// - Pha 1 (> 60% HP): chỉ số gốc (1.00x), bắn tỏa 3 tia, chưa triệu hồi đệ
// - Pha 2 (<= 60% HP): tốc độ x1.15, sát thương x1.12, bắn tỏa 4 tia, gọi 2 CHASER mỗi 9.0s
// - Pha 3 (<= 30% HP): tốc độ x1.30, sát thương x1.25, bắn tỏa 5 tia, gọi 3 RUNNER mỗi 7.0s
public class BossMonster extends Monster {

    private static final double PHASE2_HP_RATIO = 0.60;
    private static final double PHASE2_DAMAGE_MULT = 1.12;
    private static final double PHASE2_SPEED_MULT = 1.15;
    private static final int PHASE2_SUMMON_COUNT = 2;
    private static final double PHASE2_SUMMON_INTERVAL = 9.0;

    private static final double PHASE3_HP_RATIO = 0.30;
    private static final double PHASE3_DAMAGE_MULT = 1.25;
    private static final double PHASE3_SPEED_MULT = 1.30;
    private static final int PHASE3_SUMMON_COUNT = 3;
    private static final double PHASE3_SUMMON_INTERVAL = 7.0;

    // Lưu chỉ số gốc ở Pha 1 để nhân hệ số trực tiếp theo từng pha (không nhân dồn)
    private final double initialBaseSpeed;
    private final double initialDamage;

    private int currentPhase = 1;
    private double summonTimer = 0.0;

    public BossMonster(
            MonsterType type,
            double x,
            double y,
            MonsterStats stats,
            MovementStrategy moveStrategy,
            AttackStrategy attackStrategy) {
        super(type, x, y, stats, moveStrategy, attackStrategy);
        this.initialBaseSpeed = Math.max(0.0, stats.getSpeed());
        this.initialDamage = Math.max(0.0, stats.getDamage());
    }

    // Kiểm tra chuyển pha trước khi hành động và chạy bộ đếm triệu hồi định kỳ ở Pha 2/3
    @Override
    protected void onBeforeAct(double dt, MonsterContext ctx) {
        checkPhaseTransition(ctx);
        if (!isAlive() || ctx == null || currentPhase < 2) {
            return;
        }

        double interval = (currentPhase == 2) ? PHASE2_SUMMON_INTERVAL : PHASE3_SUMMON_INTERVAL;
        int count = (currentPhase == 2) ? PHASE2_SUMMON_COUNT : PHASE3_SUMMON_COUNT;
        MonsterType minionType = (currentPhase == 2) ? MonsterType.CHASER : MonsterType.RUNNER;

        summonTimer += dt;
        while (summonTimer >= interval) {
            summonTimer -= interval;
            summonMinionsCircle(ctx, minionType, count);
        }
    }

    @Override
    public void takeDamage(double amount, MonsterContext ctx) {
        super.takeDamage(amount, ctx);
        if (ctx != null) {
            checkPhaseTransition(ctx);
        }
    }

    // Chuyển tuần tự (1 -> 2 -> 3) hoặc nhảy thẳng từ Pha 1 -> Pha 3 nếu 1 đòn tụt HP xuống <= 30%
    protected void checkPhaseTransition(MonsterContext ctx) {
        if (!isAlive()) {
            return;
        }
        int targetPhase = computeTargetPhase();
        if (targetPhase <= currentPhase) {
            return;
        }

        currentPhase = targetPhase;
        summonTimer = 0.0;

        if (currentPhase == 2) {
            setBaseSpeed(initialBaseSpeed * PHASE2_SPEED_MULT);
            setDamage(initialDamage * PHASE2_DAMAGE_MULT);
            setAttackCooldown(getAttackCooldown() * 0.90);
            setAttackStrategy(new SpreadShotAttack(4, 40.0, 215.0, 6.5));
        } else if (currentPhase == 3) {
            setBaseSpeed(initialBaseSpeed * PHASE3_SPEED_MULT);
            setDamage(initialDamage * PHASE3_DAMAGE_MULT);
            setAttackCooldown(getAttackCooldown() * 0.80);
            setAttackStrategy(new SpreadShotAttack(5, 50.0, 230.0, 7.0));
        }
    }

    private int computeTargetPhase() {
        double ratio = getHpRatio();
        if (ratio <= PHASE3_HP_RATIO) {
            return 3;
        }
        if (ratio <= PHASE2_HP_RATIO) {
            return 2;
        }
        return 1;
    }

    // Triệu hồi count quái đệ đứng thành vòng tròn quanh Boss (giới hạn max_alive do MonsterContext kiểm soát)
    private void summonMinionsCircle(MonsterContext ctx, MonsterType minionType, int count) {
        double summonRadius = getRadius() + 25.0;
        for (int i = 0; i < count; i++) {
            double angle = (2.0 * Math.PI * i) / count;
            double mx = getX() + Math.cos(angle) * summonRadius;
            double my = getY() + Math.sin(angle) * summonRadius;
            ctx.summonMinion(minionType, mx, my);
        }
    }

    // Phase hiện tại của Boss (1, 2 hoặc 3)
    public int getCurrentPhase() {
        return currentPhase;
    }

    // Lấy thời gian đang đếm tới lần triệu hồi kế tiếp (tiện theo dõi khi debug/test)
    public double getSummonTimer() {
        return summonTimer;
    }
}
