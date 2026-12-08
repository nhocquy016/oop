package entities;

import core.MonsterContext;
import data.MonsterStats;
import data.MonsterType;

/**
 * Lớp Boss mùa đông (Winter Lord) với cơ chế chuyển giai đoạn (Multi-Phase) theo lượng máu.
 *
 * <p><b>1. Tác dụng:</b>
 * <ul>
 *   <li><b>Phase 1 (100% &gt; HP &gt; 50%):</b> Đuổi theo người chơi và bắn chùm 3 viên đạn.</li>
 *   <li><b>Phase 2 (HP &le; 50% — Cuồng nộ / Enraged):</b>
 *       Tăng tốc độ chạy thêm 35%, giảm hồi chiêu bắn còn 75% (bắn nhanh hơn),
 *       đổi sang {@link SpreadShotAttack} bắn 5 viên hình quạt rộng 50 độ,
 *       và triệu hồi 3 quái {@link MonsterType#RUNNER} xung quanh để gây áp lực.</li>
 * </ul>
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Inheritance (Kế thừa):</b> {@code BossMonster extends Monster}, tái sử dụng toàn bộ
 *       logic máu, hitbox, hiệu ứng trạng thái và vòng đời {@code update()}.</li>
 *   <li><b>Polymorphism & Method Overriding (Đa hình):</b> Ghi đè {@link #onBeforeAct} và
 *       {@link #takeDamage} để tự động kiểm tra ngưỡng máu chuyển phase.</li>
 *   <li><b>Strategy Pattern (Hoán đổi chiến lược động):</b> Khi sang Phase 2, Boss không cần
 *       tạo đối tượng mới — chỉ cần gọi {@code setAttackStrategy(new SpreadShotAttack(...))}
 *       ngay trong lúc chạy!</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn thêm <b>Phase 3</b> (ví dụ khi máu &le; 20%): thêm kiểm tra
 *       {@code if (currentPhase == 2 && getHpRatio() <= 0.20)} trong {@link #checkPhaseTransition(MonsterContext)},
 *       đổi {@code setAttackStrategy(new SpreadShotAttack(12, 330.0, 240.0, 7.0))} để bắn vòng tròn 360 độ!</li>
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
