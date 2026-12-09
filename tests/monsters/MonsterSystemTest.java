package monsters;

import core.MonsterContext;
import core.Waypoint;
import data.MonsterStats;
import data.MonsterType;
import data.SpawnZone;
import data.WaveConfig;
import entities.BossMonster;
import entities.BurnEffect;
import entities.CircleObstacle;
import entities.GuardZoneMovement;
import entities.Monster;
import entities.MonsterFactory;
import entities.Obstacle;
import entities.RectObstacle;
import entities.SlowEffect;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import systems.AStarPathfinder;
import systems.MonsterCollisionSystem;
import systems.WaveSpawner;
import ui.MonsterRenderer;

// Bộ 21 bài test tự động cho toàn bộ phần quái vật, va chạm, tìm đường A*, WaveSpawner và SpawnZone
public class MonsterSystemTest {

    private static final class SpawnedProjectile {
        final double x;
        final double y;
        final double vx;
        final double vy;
        final double damage;
        final double radius;

        SpawnedProjectile(double x, double y, double vx, double vy, double damage, double radius) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.damage = damage;
            this.radius = radius;
        }
    }

    private static final class SummonedMinion {
        final MonsterType type;
        final double x;
        final double y;

        SummonedMinion(MonsterType type, double x, double y) {
            this.type = type;
            this.x = x;
            this.y = y;
        }
    }

    // Map giả lập để ghi nhận hành động của quái khi chạy test
    private static final class MockMonsterContext implements MonsterContext {
        double targetX = 0.0;
        double targetY = 0.0;
        double targetRadius = 0.0;
        double worldMinX = 0.0;
        double worldMinY = 0.0;
        double worldMaxX = 0.0;
        double worldMaxY = 0.0;
        double totalMeleeDamage = 0.0;
        int meleeHits = 0;
        int killCallbacks = 0;
        int totalScoreEarned = 0;
        int totalExpEarned = 0;
        final List<SpawnedProjectile> projectiles = new ArrayList<>();
        final List<SummonedMinion> minions = new ArrayList<>();
        final List<Monster> monsters = new ArrayList<>();
        final List<Obstacle> obstacles = new ArrayList<>();

        @Override
        public double getTargetX() {
            return targetX;
        }

        @Override
        public double getTargetY() {
            return targetY;
        }

        @Override
        public double getTargetRadius() {
            return targetRadius;
        }

        @Override
        public Iterable<Monster> getMonsters() {
            return monsters;
        }

        @Override
        public Iterable<? extends Obstacle> getObstacles() {
            return obstacles;
        }

        @Override
        public double getWorldMinX() {
            return worldMinX;
        }

        @Override
        public double getWorldMinY() {
            return worldMinY;
        }

        @Override
        public double getWorldMaxX() {
            return worldMaxX;
        }

        @Override
        public double getWorldMaxY() {
            return worldMaxY;
        }

        @Override
        public void dealMeleeDamage(double damage) {
            meleeHits++;
            totalMeleeDamage += damage;
        }

        @Override
        public void spawnProjectile(double x, double y, double vx, double vy, double damage, double radius) {
            projectiles.add(new SpawnedProjectile(x, y, vx, vy, damage, radius));
        }

        @Override
        public void summonMinion(MonsterType type, double x, double y) {
            minions.add(new SummonedMinion(type, x, y));
        }

        @Override
        public void onMonsterKilled(Monster monster, int score, int exp) {
            killCallbacks++;
            totalScoreEarned += score;
            totalExpEarned += exp;
        }
    }

    public static void main(String[] args) {
        testFactoryAndWaveScaling();
        testChaseMovementAndZeroDistanceGuard();
        testKeepDistanceAndRangedAttack();
        testMeleeAttackCooldown();
        testStatusEffectsSlowAndBurn();
        testBossPhaseTransition();
        testKillCallbackFiresOnce();
        testRendererHeadlessSmoke();
        testMonsterMonsterSeparationAndMassRatio();
        testMonsterPlayerNoOverlapAndMeleeReach();
        testMonsterTerrainSlidingAndDeflection();
        testCrowdCollisionSystemSolver();
        testAStarUShapedWallTrapEscape();
        testAStarRadiusAwareClearance();
        testRangedAStarRepositionAroundWall();
        testWaveSpawnerSafePlacementAndMaxAlive();
        testWaveProgressionAndBossSpawn();
        testWaveSpawnerResetAndRoguelikeVariance();
        testSpawnZoneExactQuantitiesAndObstacleClearance();
        testGuardZoneAggroAndAttackGating();
        testGuardZoneLeashAndResetRearmsZones();
        testSpriteAnimationAndManifestAlignment();
        System.out.println("ALL 22 MONSTER SYSTEM TESTS PASSED!");
    }

    private static void testFactoryAndWaveScaling() {
        for (MonsterType type : MonsterType.values()) {
            Monster w1 = MonsterFactory.create(type, 100, 100, 1);
            Monster w5 = MonsterFactory.create(type, 100, 100, 5);
            assertTrue(w1 != null && w5 != null, "Factory phai tao duoc " + type);
            assertTrue(w5.getMaxHp() > w1.getMaxHp(), "Wave 5 HP phai lon hon Wave 1 cho " + type);
            assertTrue(w5.getDamage() > w1.getDamage(), "Wave 5 Damage phai lon hon Wave 1 cho " + type);
        }
        Monster boss = MonsterFactory.create(MonsterType.FROST_BOSS, 0, 0, 1);
        assertTrue(boss instanceof BossMonster, "FROST_BOSS phai la instance cua BossMonster");
        MonsterStats s1 = MonsterStats.defaultsFor(MonsterType.CHASER).scaleForWave(1);
        assertClose(s1.getMaxHp(), 27.0, 1e-6, "Wave 1 giu nguyen HP goc cua enemies.csv (27 HP)");

        // Kiểm tra mốc số phát trúng của snow_bolt (10 damage) khớp DATA-02 (3, 2, 7, 4, 48 phát)
        double snowBoltDamage = 10.0;
        assertTrue((int) Math.ceil(MonsterStats.defaultsFor(MonsterType.CHASER).getMaxHp() / snowBoltDamage) == 3,
                "CHASER phai chet sau 3 phat snow_bolt");
        assertTrue((int) Math.ceil(MonsterStats.defaultsFor(MonsterType.RUNNER).getMaxHp() / snowBoltDamage) == 2,
                "RUNNER phai chet sau 2 phat snow_bolt");
        assertTrue((int) Math.ceil(MonsterStats.defaultsFor(MonsterType.TANK).getMaxHp() / snowBoltDamage) == 7,
                "TANK phai chet sau 7 phat snow_bolt");
        assertTrue((int) Math.ceil(MonsterStats.defaultsFor(MonsterType.RANGED).getMaxHp() / snowBoltDamage) == 4,
                "RANGED phai chet sau 4 phat snow_bolt");
        assertTrue((int) Math.ceil(MonsterStats.defaultsFor(MonsterType.FROST_BOSS).getMaxHp() / snowBoltDamage) == 48,
                "FROST_BOSS phai chet sau 48 phat snow_bolt");
        System.out.println("[PASS] 1. Factory creation & Wave scaling");
    }

    private static void testChaseMovementAndZeroDistanceGuard() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 300.0;
        ctx.targetY = 400.0;

        Monster chaser = MonsterFactory.create(MonsterType.CHASER, 0.0, 0.0, 1);
        double initialDist = chaser.distanceTo(ctx.targetX, ctx.targetY);

        chaser.update(0.5, ctx);
        double newDist = chaser.distanceTo(ctx.targetX, ctx.targetY);
        assertTrue(newDist < initialDist, "ChaseMovement phai giam khoang cach toi muc tieu");
        assertTrue(!Double.isNaN(chaser.getX()) && !Double.isNaN(chaser.getY()), "Toa do khong duoc NaN");

        // Kiểm tra khi quái đã đứng trùng khít tâm người chơi
        chaser.setPosition(ctx.targetX, ctx.targetY);
        chaser.update(0.016, ctx);
        assertTrue(!Double.isNaN(chaser.getX()) && !Double.isNaN(chaser.getY()), "Khong duoc NaN khi dist == 0");
        System.out.println("[PASS] 2. ChaseMovement & Zero-distance NaN guard");
    }

    private static void testKeepDistanceAndRangedAttack() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 0.0;
        ctx.targetY = 0.0;

        // Quái RANGED khởi tạo ở khoảng cách 400 (xa hơn maxRange=230) -> phải tiến lại gần
        Monster farRanged = MonsterFactory.create(MonsterType.RANGED, 400.0, 0.0, 1);
        farRanged.update(0.5, ctx);
        assertTrue(farRanged.getX() < 400.0, "Ranged qua xa phai tien lai gan");

        // Quái RANGED ở khoảng cách 50 (gần hơn minRange=150) -> phải lùi ra xa & vẫn bắn đạn
        Monster closeRanged = MonsterFactory.create(MonsterType.RANGED, 50.0, 0.0, 1);
        closeRanged.update(0.2, ctx);
        assertTrue(closeRanged.getX() > 50.0, "Ranged qua gan phai lui ra xa");
        assertTrue(ctx.projectiles.size() == 1, "Ranged trong tam phai ban 1 vien dan");
        assertTrue(ctx.projectiles.get(0).vx < 0.0, "Dan phai bay ve phia targetX=0 (vx < 0)");
        System.out.println("[PASS] 3. KeepDistanceMovement & RangedAttack");
    }

    private static void testMeleeAttackCooldown() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 10.0;
        ctx.targetY = 0.0;

        Monster chaser = MonsterFactory.create(MonsterType.CHASER, 0.0, 0.0, 1);
        // Frame 1: đủ gần và cooldown = 0 -> đánh ngay phát 1
        chaser.update(0.1, ctx);
        assertTrue(ctx.meleeHits == 1, "Phai danh trung phat dau tien");

        // Frame 2 sau 0.2s (chưa hết cooldown 0.9s) -> chưa được đánh thêm
        chaser.update(0.2, ctx);
        assertTrue(ctx.meleeHits == 1, "Chua het cooldown khong duoc danh");

        // Chờ qua 0.8s nữa (tổng 1.0s > 0.9s) -> đánh phát thứ 2
        chaser.update(0.8, ctx);
        assertTrue(ctx.meleeHits == 2, "Het cooldown phai danh phat thu 2");
        System.out.println("[PASS] 4. MeleeAttack cooldown timing");
    }

    private static void testStatusEffectsSlowAndBurn() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 1000.0;
        ctx.targetY = 0.0;

        Monster tank = MonsterFactory.create(MonsterType.TANK, 0.0, 0.0, 1);
        double normalSpeed = tank.getBaseSpeed();

        tank.addStatusEffect(new SlowEffect(0.5, 1.0));
        assertClose(tank.getEffectiveSpeed(), normalSpeed * 0.5, 1e-6, "Slow 0.5 phai giam mot nua toc do");

        // Sau 1.1s hiệu ứng Slow hết hạn -> tốc độ trở lại bình thường
        tank.update(0.6, ctx);
        tank.update(0.5, ctx);
        assertClose(tank.getEffectiveSpeed(), normalSpeed, 1e-6, "Het Slow toc do phai hoi phuc");

        // BurnEffect gây 100 dmg/s trong 2.5s trên Runner (30 HP) -> Runner phải chết và báo onMonsterKilled
        Monster runner = MonsterFactory.create(MonsterType.RUNNER, 0.0, 0.0, 1);
        runner.addStatusEffect(new BurnEffect(100.0, 2.5));
        runner.update(0.5, ctx);
        assertTrue(!runner.isAlive(), "Burn du sat thuong phai giet chet quai");
        assertTrue(ctx.killCallbacks == 1, "Chet do Burn van phai goi onMonsterKilled dung 1 lan");
        System.out.println("[PASS] 5. StatusEffects (SlowEffect & lethal BurnEffect)");
    }

    private static void testBossPhaseTransition() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 150.0;
        ctx.targetY = 0.0;

        BossMonster boss = (BossMonster) MonsterFactory.create(MonsterType.FROST_BOSS, 0.0, 0.0, 1);
        double p1Speed = boss.getBaseSpeed();
        double p1Damage = boss.getDamage();
        assertTrue(boss.getCurrentPhase() == 1, "Boss bat dau o Phase 1");

        // Phase 1 bắn 3 viên đạn và chưa gọi đệ
        boss.update(0.1, ctx);
        assertTrue(ctx.projectiles.size() == 3, "Boss Phase 1 phai ban 3 vien dan");
        assertTrue(ctx.minions.isEmpty(), "Boss Phase 1 khong duoc trieu hoi de");
        ctx.projectiles.clear();

        // Kéo máu xuống đúng 60% HP -> sang Phase 2: tốc độ x1.15, sát thương x1.12, chưa gọi đệ ngay lúc vào pha
        boss.takeDamage(boss.getMaxHp() * 0.40, ctx);
        assertTrue(boss.getCurrentPhase() == 2, "Boss <= 60% HP phai sang Phase 2");
        assertClose(boss.getBaseSpeed(), p1Speed * 1.15, 1e-6, "Phase 2 toc do phai la x1.15 chi so goc");
        assertClose(boss.getDamage(), p1Damage * 1.12, 1e-6, "Phase 2 sat thuong phai la x1.12 chi so goc");
        assertTrue(ctx.minions.isEmpty(), "Moi vao Phase 2 chua goi de ngay (phai cho du 9s)");

        // Đợi đủ 9.0s trong Phase 2 -> triệu hồi 2 CHASER (Frost Walker)
        boss.update(9.0, ctx);
        assertTrue(ctx.minions.size() == 2, "Phase 2 sau 9s phai trieu hoi 2 CHASER");
        for (SummonedMinion minion : ctx.minions) {
            assertTrue(minion.type == MonsterType.CHASER, "Minion Phase 2 phai la CHASER");
        }
        ctx.minions.clear();
        ctx.projectiles.clear();

        // Đánh tiếp xuống còn 30% HP -> sang Phase 3: tốc độ x1.30, sát thương x1.25 của chỉ số gốc (không nhân dồn)
        boss.takeDamage(boss.getMaxHp() * 0.30, ctx);
        assertTrue(boss.getCurrentPhase() == 3, "Boss <= 30% HP phai sang Phase 3");
        assertClose(boss.getBaseSpeed(), p1Speed * 1.30, 1e-6, "Phase 3 toc do phai la x1.30 chi so goc");
        assertClose(boss.getDamage(), p1Damage * 1.25, 1e-6, "Phase 3 sat thuong phai la x1.25 chi so goc");

        // Đợi đủ 7.0s trong Phase 3 -> triệu hồi 3 RUNNER (Ice Wolf) và bắn tỏa 5 tia
        boss.update(7.0, ctx);
        assertTrue(ctx.minions.size() == 3, "Phase 3 sau 7s phai trieu hoi 3 RUNNER");
        for (SummonedMinion minion : ctx.minions) {
            assertTrue(minion.type == MonsterType.RUNNER, "Minion Phase 3 phai la RUNNER");
        }
        assertTrue(ctx.projectiles.size() >= 5, "Boss Phase 3 phai ban 5 vien dan toa");

        // Kịch bản nhảy cóc: 1 đòn đưa Boss mới từ 100% xuống 25% HP -> nhảy thẳng Phase 3 với hệ số gốc
        MockMonsterContext jumpCtx = new MockMonsterContext();
        jumpCtx.targetX = 150.0;
        BossMonster jumpedBoss = (BossMonster) MonsterFactory.create(MonsterType.FROST_BOSS, 0.0, 0.0, 1);
        jumpedBoss.takeDamage(jumpedBoss.getMaxHp() * 0.75, jumpCtx);
        assertTrue(jumpedBoss.getCurrentPhase() == 3, "1 don tu >60% xuong <30% phai vao thang Phase 3");
        assertClose(jumpedBoss.getBaseSpeed(), p1Speed * 1.30, 1e-6, "Nhay coc Phase 3 phai giu he so x1.30 goc");
        assertClose(jumpedBoss.getDamage(), p1Damage * 1.25, 1e-6, "Nhay coc Phase 3 phai giu he so x1.25 goc");
        System.out.println("[PASS] 6. BossMonster 3-phase transition, periodic summons & direct Phase 3 skip");
    }

    private static void testKillCallbackFiresOnce() {
        MockMonsterContext ctx = new MockMonsterContext();
        Monster chaser = MonsterFactory.create(MonsterType.CHASER, 0.0, 0.0, 1);

        chaser.takeDamage(9999.0, ctx);
        chaser.takeDamage(9999.0, ctx);
        chaser.update(0.1, ctx);

        assertTrue(!chaser.isAlive(), "Quai da chet");
        assertTrue(ctx.killCallbacks == 1, "onMonsterKilled chi duoc phep goi dung 1 lan");
        assertTrue(ctx.totalScoreEarned == chaser.getScoreValue(), "Diem thuong chi cong 1 lan");
        System.out.println("[PASS] 7. onMonsterKilled idempotency (fires at most once)");
    }

    private static void testRendererHeadlessSmoke() {
        MonsterRenderer renderer = new MonsterRenderer();
        BufferedImage canvas = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        try {
            int x = 50;
            for (MonsterType type : MonsterType.values()) {
                Monster m = MonsterFactory.create(type, x, 150, 1);
                m.addStatusEffect(new SlowEffect(0.5, 2.0));
                m.addStatusEffect(new BurnEffect(1.0, 2.0));
                renderer.render(g, m);
                x += 70;
            }
        } finally {
            g.dispose();
        }
        System.out.println("[PASS] 8. MonsterRenderer headless smoke test");
    }

    private static void testMonsterMonsterSeparationAndMassRatio() {
        MockMonsterContext ctx = new MockMonsterContext();
        // Trường hợp 1: Hai quái sinh trùng khít tâm (100, 100) phải tự tách ra mà không lỗi NaN
        Monster c1 = MonsterFactory.create(MonsterType.CHASER, 100.0, 100.0, 1);
        Monster c2 = MonsterFactory.create(MonsterType.CHASER, 100.0, 100.0, 1);
        ctx.monsters.add(c1);
        ctx.monsters.add(c2);
        c1.resolveCollisions(ctx);
        assertTrue(!c1.overlaps(c2), "Hai quai sinh trung tam phai tach nhau ra");
        assertTrue(!Double.isNaN(c1.getX()) && !Double.isNaN(c2.getX()), "Khong duoc NaN khi tach trung tam");

        // Trường hợp 2: Tank (r=24, nặng hơn) đụng Runner (r=12, nhẹ hơn) -> Runner bị đẩy xa hơn Tank
        Monster tank = MonsterFactory.create(MonsterType.TANK, 200.0, 200.0, 1);
        Monster runner = MonsterFactory.create(MonsterType.RUNNER, 218.0, 200.0, 1);
        double tankStartX = tank.getX();
        double runnerStartX = runner.getX();
        tank.resolveOverlapWithEntity(runner);
        double tankMoved = Math.abs(tank.getX() - tankStartX);
        double runnerMoved = Math.abs(runner.getX() - runnerStartX);
        assertTrue(!tank.overlaps(runner), "Tank va Runner khong duoc chong len nhau");
        assertTrue(runnerMoved > tankMoved * 2.0, "Runner nhe hon phai bi day xa hon Tank");
        System.out.println("[PASS] 9. Monster-Monster separation & mass-weighted push");
    }

    private static void testMonsterPlayerNoOverlapAndMeleeReach() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 300.0;
        ctx.targetY = 300.0;
        ctx.targetRadius = 14.0;

        // Tank (r=24, range=32) đứng sát bên phải Player (310, 300) và đuổi trong nhiều frame
        Monster tank = MonsterFactory.create(MonsterType.TANK, 310.0, 300.0, 1);
        ctx.monsters.add(tank);
        for (int i = 0; i < 10; i++) {
            tank.update(0.05, ctx);
        }

        double distToPlayer = tank.distanceTo(ctx.targetX, ctx.targetY);
        assertTrue(!tank.overlapsCircle(ctx.targetX, ctx.targetY, ctx.targetRadius),
                "Quai khong duoc di chong len hitbox nhan vat");
        assertTrue(distToPlayer >= tank.getRadius() + ctx.targetRadius - 1e-5,
                "Khoang cach tam phai >= rQuai + rNhanVat");
        assertTrue(ctx.meleeHits >= 1,
                "Du khong de len nguoi choi, Tank dung sat mep van phai danh trung can chien");
        System.out.println("[PASS] 10. Monster-Player non-overlap & surface melee reach");
    }

    private static void testMonsterTerrainSlidingAndDeflection() {
        // Phần A: Trượt dọc theo tường chữ nhật (RectObstacle)
        MockMonsterContext wallCtx = new MockMonsterContext();
        wallCtx.targetX = 220.0;
        wallCtx.targetY = 180.0;
        wallCtx.targetRadius = 14.0;

        RectObstacle wall = new RectObstacle(100.0, 0.0, 40.0, 200.0);
        wallCtx.obstacles.add(wall);

        Monster chaserWall = MonsterFactory.create(MonsterType.CHASER, 80.0, 50.0, 1);
        wallCtx.monsters.add(chaserWall);

        for (int i = 0; i < 30; i++) {
            chaserWall.update(0.05, wallCtx);
            assertTrue(!wall.overlaps(chaserWall), "Quai khong duoc xuyen vao tuong RectObstacle");
        }
        assertTrue(chaserWall.getY() > 50.0, "Quai cham tuong phai truot doc xuong duoi ve phia Player");

        // Phần B: Lách quanh tảng đá hình tròn (CircleObstacle)
        MockMonsterContext rockCtx = new MockMonsterContext();
        rockCtx.targetX = 260.0;
        rockCtx.targetY = 115.0;
        rockCtx.targetRadius = 14.0;

        CircleObstacle rock = new CircleObstacle(150.0, 100.0, 25.0);
        rockCtx.obstacles.add(rock);

        Monster chaserRock = MonsterFactory.create(MonsterType.CHASER, 100.0, 105.0, 1);
        rockCtx.monsters.add(chaserRock);

        for (int i = 0; i < 30; i++) {
            chaserRock.update(0.05, rockCtx);
            assertTrue(!rock.overlaps(chaserRock), "Quai khong duoc xuyen vao tang da CircleObstacle");
        }
        assertTrue(chaserRock.getX() > 100.0, "Quai phai lach qua tang da tien ve phia Player");
        System.out.println("[PASS] 11. Monster-Terrain (Rect wall sliding & Circle deflection)");
    }

    private static void testCrowdCollisionSystemSolver() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 180.0;
        ctx.targetY = 200.0;
        ctx.targetRadius = 14.0;

        RectObstacle wall = new RectObstacle(230.0, 120.0, 35.0, 160.0);
        ctx.obstacles.add(wall);

        List<Monster> crowd = new ArrayList<>();
        // Sinh 10 con quái dồn cục trong hành lang chật (36px) giữa tường và người chơi
        for (int i = 0; i < 10; i++) {
            MonsterType type = (i % 2 == 0) ? MonsterType.CHASER : MonsterType.RUNNER;
            crowd.add(MonsterFactory.create(type, 205.0 + (i % 3) * 2.0, 195.0 + (i % 2) * 2.0, 1));
        }

        MonsterCollisionSystem.resolveAll(crowd, ctx, 0.0, 0.0, 800.0, 600.0);

        for (int i = 0; i < crowd.size(); i++) {
            Monster m1 = crowd.get(i);
            assertTrue(!m1.overlapsCircle(ctx.targetX, ctx.targetY, ctx.targetRadius),
                    "Khong con quai nao duoc de len Player");
            assertTrue(!wall.overlaps(m1), "Khong con quai nao duoc lot vao tuong");
            for (int j = i + 1; j < crowd.size(); j++) {
                Monster m2 = crowd.get(j);
                assertTrue(!m1.overlaps(m2), "Khong cap quai nao trong bay duoc chong len nhau");
            }
        }
        System.out.println("[PASS] 12. MonsterCollisionSystem crowd multi-pass solver");
    }

    private static void testAStarUShapedWallTrapEscape() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.worldMinX = 0.0;
        ctx.worldMinY = 0.0;
        ctx.worldMaxX = 500.0;
        ctx.worldMaxY = 400.0;
        ctx.targetX = 340.0;
        ctx.targetY = 200.0;
        ctx.targetRadius = 14.0;

        // Xây hốc tường chữ U quay miệng sang trái: tường lưng ở x=220, hai tay vươn về x=140
        RectObstacle backWall = new RectObstacle(220.0, 120.0, 30.0, 160.0);
        RectObstacle topArm = new RectObstacle(140.0, 120.0, 80.0, 25.0);
        RectObstacle bottomArm = new RectObstacle(140.0, 255.0, 80.0, 25.0);
        ctx.obstacles.add(backWall);
        ctx.obstacles.add(topArm);
        ctx.obstacles.add(bottomArm);

        // Chaser (r=16) nằm kẹt bên trong hốc chữ U tại (180, 200), Player ở phía bên kia (340, 200)
        Monster chaser = MonsterFactory.create(MonsterType.CHASER, 180.0, 200.0, 1);
        ctx.monsters.add(chaser);

        double minXVisited = chaser.getX();
        for (int i = 0; i < 160; i++) {
            chaser.update(0.05, ctx);
            minXVisited = Math.min(minXVisited, chaser.getX());
            assertTrue(!backWall.overlaps(chaser), "Chaser khong duoc xuyen tuong lung chu U");
            assertTrue(!topArm.overlaps(chaser), "Chaser khong duoc xuyen canh tren chu U");
            assertTrue(!bottomArm.overlaps(chaser), "Chaser khong duoc xuyen canh duoi chu U");
            if (ctx.meleeHits >= 1) {
                break;
            }
        }

        assertTrue(minXVisited < 128.0,
                "A* phai dan quai di lui ra khoi mieng chu U (minX=" + minXVisited + ")");
        assertTrue(ctx.meleeHits >= 1,
                "Sau khi vong qua chu U, Chaser phai toi danh trung Player");
        System.out.println("[PASS] 13. A* U-shaped dead-end trap escape");
    }

    private static void testAStarRadiusAwareClearance() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.worldMinX = 0.0;
        ctx.worldMinY = 0.0;
        ctx.worldMaxX = 480.0;
        ctx.worldMaxY = 400.0;

        // Hai bức tường chừa một khe hẹp rộng 40px ở chính giữa (y = [180, 220])
        ctx.obstacles.add(new RectObstacle(200.0, 60.0, 30.0, 120.0));
        ctx.obstacles.add(new RectObstacle(200.0, 220.0, 30.0, 120.0));

        // Runner (r=12, đường kính 24px) chui lọt khe 40px -> đi thẳng qua giữa (170 <= y <= 230)
        List<Waypoint> runnerPath = AStarPathfinder.findPath(100.0, 200.0, 350.0, 200.0, 12.0, ctx);
        assertTrue(!runnerPath.isEmpty(), "Runner phai tim duoc duong");
        for (Waypoint wp : runnerPath) {
            assertTrue(wp.getY() >= 170.0 && wp.getY() <= 230.0,
                    "Runner nho phai chui qua khe 40px thay vi di vong (y=" + wp.getY() + ")");
        }

        // Boss (r=36, đường kính 72px) KHÔNG lọt khe 40px -> bắt buộc tìm đường vòng bên ngoài tường
        List<Waypoint> bossPath = AStarPathfinder.findPath(100.0, 200.0, 350.0, 200.0, 36.0, ctx);
        assertTrue(!bossPath.isEmpty(), "Frost Boss phai tim duoc duong vong");
        boolean wentAroundOutside = false;
        for (Waypoint wp : bossPath) {
            if (wp.getY() < 60.0 || wp.getY() > 340.0) {
                wentAroundOutside = true;
                break;
            }
        }
        assertTrue(wentAroundOutside, "Frost Boss (r=36) phai di vong ra ngoai thay vi chui khe 40px");
        System.out.println("[PASS] 14. A* radius-aware clearance (Runner gap vs Boss detour)");
    }

    private static void testRangedAStarRepositionAroundWall() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.worldMinX = 0.0;
        ctx.worldMinY = 0.0;
        ctx.worldMaxX = 480.0;
        ctx.worldMaxY = 400.0;
        ctx.targetX = 260.0;
        ctx.targetY = 200.0;
        ctx.targetRadius = 14.0;

        // Tường chắn ngay giữa Ranged (140, 200) và Player (260, 200), dù khoảng cách 120 <= maxRange 230
        RectObstacle wall = new RectObstacle(190.0, 120.0, 30.0, 160.0);
        ctx.obstacles.add(wall);

        Monster ranged = MonsterFactory.create(MonsterType.RANGED, 140.0, 200.0, 1);
        ctx.monsters.add(ranged);

        boolean gainedClearShot = false;
        for (int i = 0; i < 120; i++) {
            ranged.update(0.05, ctx);
            assertTrue(!wall.overlaps(ranged), "Ranged khong duoc xuyen tuong");
            if (AStarPathfinder.hasLineOfSight(
                    ranged.getX(), ranged.getY(), ctx.targetX, ctx.targetY, 4.0, ctx.obstacles)) {
                gainedClearShot = true;
                break;
            }
        }

        assertTrue(gainedClearShot,
                "Ranged dung A* phai di vong qua tuong de lay tam nhin ban thang ve phia Player");
        System.out.println("[PASS] 15. Ranged A* repositioning around wall for line-of-sight");
    }

    private static void testWaveSpawnerSafePlacementAndMaxAlive() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.worldMinX = 0.0;
        ctx.worldMinY = 0.0;
        ctx.worldMaxX = 960.0;
        ctx.worldMaxY = 540.0;
        ctx.targetX = 480.0;
        ctx.targetY = 270.0;
        ctx.targetRadius = 14.0;

        RectObstacle wall = new RectObstacle(200.0, 140.0, 120.0, 160.0);
        CircleObstacle rock = new CircleObstacle(700.0, 270.0, 45.0);
        ctx.obstacles.add(wall);
        ctx.obstacles.add(rock);

        WaveSpawner spawner = new WaveSpawner(null, new Random(42L));
        List<Monster> enemies = new ArrayList<>();

        // Chạy 30 bước mỗi bước 0.5s (tổng 15s trong Wave 1, maxAlive=12, 100% CHASER)
        for (int i = 0; i < 30; i++) {
            List<Monster> newlySpawned = spawner.updateAndAppend(0.5, enemies, ctx);
            for (Monster m : newlySpawned) {
                assertTrue(m.getType() == MonsterType.CHASER, "Wave 1 chi duoc sinh CHASER theo waves.csv");
                assertTrue(!wall.overlaps(m), "Quai moi sinh khong duoc de len tuong");
                assertTrue(!rock.overlaps(m), "Quai moi sinh khong duoc de len tang da");
                assertTrue(!m.overlapsCircle(ctx.targetX, ctx.targetY, ctx.targetRadius),
                        "Quai moi sinh khong duoc de len Player");
                assertTrue(m.distanceTo(ctx.targetX, ctx.targetY) >= m.getRadius() + ctx.targetRadius + 40.0,
                        "Quai moi sinh phai giu khoang cach an toan quanh Player");
            }
        }

        int maxAllowed = WaveConfig.forWave(1).getMaxAlive();
        assertTrue(enemies.size() > 0 && enemies.size() <= maxAllowed,
                "So quai song phai nam trong gioi han maxAlive=" + maxAllowed + ", actual=" + enemies.size());
        System.out.println("[PASS] 16. WaveSpawner safe spawn placement & maxAlive cap");
    }

    private static void testWaveProgressionAndBossSpawn() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.worldMinX = 0.0;
        ctx.worldMinY = 0.0;
        ctx.worldMaxX = 960.0;
        ctx.worldMaxY = 540.0;
        ctx.targetX = 480.0;
        ctx.targetY = 270.0;
        ctx.targetRadius = 14.0;

        WaveSpawner spawner = new WaveSpawner(null, new Random(7L));
        List<Monster> enemies = new ArrayList<>();

        // Kiểm tra các mốc của waves.csv: 45s (Wave 2), 100s (Wave 3), 175s (Wave 4, spawn_count=2), 260s (Wave 5 + Winter Lord 1 lần)
        int bossCount = 0;
        int wave2TickCount = 0;
        int wave3TickCount = 0;
        int maxSpawnPerStepInWave4 = 0;

        // Chạy tới 320s (640 bước x 0.5s) để đi qua cả Wave 5 (260s+)
        for (int i = 0; i < 640; i++) {
            List<Monster> spawned = spawner.update(0.5, enemies, ctx);
            if (spawner.getCurrentWave() == 2) {
                wave2TickCount++;
            } else if (spawner.getCurrentWave() == 3) {
                wave3TickCount++;
            } else if (spawner.getCurrentWave() == 4) {
                maxSpawnPerStepInWave4 = Math.max(maxSpawnPerStepInWave4, spawned.size());
            }
            for (Monster m : spawned) {
                if (m.getType() == MonsterType.FROST_BOSS) {
                    bossCount++;
                }
            }
            enemies.addAll(spawned);
            if (enemies.size() > 10) {
                enemies.subList(0, 5).clear();
            }
        }

        assertTrue(wave2TickCount > 0 && wave3TickCount > 0, "Phai di qua cac moc Wave 2 (45s) va Wave 3 (100s)");
        assertTrue(maxSpawnPerStepInWave4 == 2, "Wave 4 phai sinh toi da spawn_count=2 quai/nhip");
        assertTrue(spawner.getCurrentWave() == 5,
                "Sau 260s (ke ca qua 320s) phai dung thong so Wave 5 (actual=" + spawner.getCurrentWave() + ")");
        assertTrue(bossCount == 1, "Moi luot chi sinh dung 1 FROST_BOSS o Wave 5 (actual=" + bossCount + ")");
        assertTrue(spawner.isBossSpawnedInRun(), "Co bao da sinh Boss trong luot phai bat");
        System.out.println("[PASS] 17. WaveSpawner time progression (0/45/100/175/260s), spawn_count & Wave 5 Boss");
    }

    private static void testWaveSpawnerResetAndRoguelikeVariance() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.worldMinX = 0.0;
        ctx.worldMinY = 0.0;
        ctx.worldMaxX = 960.0;
        ctx.worldMaxY = 540.0;
        ctx.targetX = 480.0;
        ctx.targetY = 270.0;
        ctx.targetRadius = 14.0;

        WaveSpawner spawner = new WaveSpawner();
        List<Monster> run1 = new ArrayList<>();
        // Chạy 48s (96 x 0.5s) để vượt mốc 45s sang Wave 2
        for (int i = 0; i < 96; i++) {
            spawner.updateAndAppend(0.5, run1, ctx);
        }
        assertTrue(spawner.getCurrentWave() >= 2, "Luot 1 sau 48s phai tien sang Wave >= 2");
        assertTrue(spawner.getTotalElapsedTime() > 45.0, "elapsed_time phai > 45s");

        // Reset khi thua và bắt đầu lượt mới
        spawner.reset();
        assertTrue(spawner.getCurrentWave() == 1, "Sau reset() phai ve Wave 1");
        assertClose(spawner.getTotalElapsedTime(), 0.0, 1e-6, "Sau reset() totalElapsedTime phai = 0");
        assertClose(spawner.getWaveElapsedTime(), 0.0, 1e-6, "Sau reset() waveElapsedTime phai = 0");
        assertTrue(!spawner.isBossSpawnedForCurrentWave(), "Sau reset() co Boss wave phai ve false");
        assertTrue(!spawner.isBossSpawnedInRun(), "Sau reset() co Boss trong luot phai ve false");

        List<Monster> run2 = spawner.update(0.1, new ArrayList<>(), ctx);
        assertTrue(run2.size() == 1, "Luot moi phai sinh quai ngay lai tu dau");
        assertTrue(Math.hypot(run2.get(0).getX() - run1.get(0).getX(), run2.get(0).getY() - run1.get(0).getY()) > 1e-3,
                "Luot choi moi roguelike phai sinh vi tri ngau nhien khac luot truoc");
        System.out.println("[PASS] 18. WaveSpawner reset() & roguelike run variance");
    }

    private static void testSpawnZoneExactQuantitiesAndObstacleClearance() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.worldMinX = 0.0;
        ctx.worldMinY = 0.0;
        ctx.worldMaxX = 960.0;
        ctx.worldMaxY = 540.0;
        ctx.targetX = 800.0;
        ctx.targetY = 450.0;
        ctx.targetRadius = 14.0;

        RectObstacle campWall = new RectObstacle(155.0, 120.0, 40.0, 90.0);
        ctx.obstacles.add(campWall);

        SpawnZone zone = SpawnZone.builder("NorthCamp", 160.0, 160.0, 95.0)
                .aggroRadius(180.0)
                .triggerWave(1)
                .add(MonsterType.CHASER, 3)
                .add(MonsterType.TANK, 1)
                .add(MonsterType.RANGED, 2)
                .build();

        WaveSpawner spawner = new WaveSpawner(null, Collections.singletonList(zone), new Random(123L));
        spawner.setContinuousSpawningEnabled(false);

        List<Monster> spawned = spawner.update(0.1, new ArrayList<>(), ctx);
        int chasers = 0;
        int tanks = 0;
        int ranged = 0;
        for (Monster m : spawned) {
            assertTrue(!campWall.overlaps(m), "Quai trong SpawnZone khong duoc de len tuong");
            assertTrue(m.getMovementStrategy() instanceof GuardZoneMovement,
                    "Quai tu SpawnZone phai mang GuardZoneMovement");
            assertTrue(!m.getMovementStrategy().isAggroed(),
                    "Khi Player o xa, quai canh khu vuc chua duoc aggro");
            if (m.getType() == MonsterType.CHASER) {
                chasers++;
            } else if (m.getType() == MonsterType.TANK) {
                tanks++;
            } else if (m.getType() == MonsterType.RANGED) {
                ranged++;
            }
        }
        assertTrue(spawned.size() == 6 && chasers == 3 && tanks == 1 && ranged == 2,
                "SpawnZone phai sinh dung so luong 3 CHASER, 1 TANK, 2 RANGED");

        // Gọi update thêm lần nữa trong cùng Wave -> không được sinh trùng lặp lại khu vực đã sinh
        List<Monster> secondTick = spawner.update(0.1, spawned, ctx);
        assertTrue(secondTick.isEmpty(), "Khu vuc da sinh roi khong duoc sinh lap lai");
        System.out.println("[PASS] 19. SpawnZone exact quantities & obstacle clearance");
    }

    private static void testGuardZoneAggroAndAttackGating() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 500.0;
        ctx.targetY = 100.0;
        ctx.targetRadius = 14.0;

        // Thử với RANGED (attackRange=260) nhưng aggroRadius=150: ở khoảng cách 400 và 200 chưa aggro -> không bắn
        Monster rangedGuard = MonsterFactory.create(MonsterType.RANGED, 100.0, 100.0, 1);
        rangedGuard.setMovementStrategy(new GuardZoneMovement(100.0, 100.0, 150.0, rangedGuard.getMovementStrategy()));
        ctx.monsters.add(rangedGuard);

        // Player đứng ở x=300 (cách 200px, trong tầm 260 của Ranged nhưng NGOÀI aggroRadius=150)
        ctx.targetX = 300.0;
        for (int i = 0; i < 10; i++) {
            rangedGuard.update(0.1, ctx);
        }
        assertTrue(!rangedGuard.getMovementStrategy().isAggroed(), "Ngoai aggroRadius quai van dang dung cho");
        assertClose(rangedGuard.getX(), 100.0, 1e-6, "Chua aggro quai khong duoc di chuyen khoi chot");
        assertTrue(ctx.projectiles.isEmpty(), "Chua aggro Ranged khong duoc ban len Player");

        // Player bước vào x=220 (cách 120px <= aggroRadius 150) -> quái tỉnh giấc và bắn
        ctx.targetX = 220.0;
        rangedGuard.update(0.1, ctx);
        assertTrue(rangedGuard.getMovementStrategy().isAggroed(), "Player vao aggroRadius quai phai tinh giac");
        assertTrue(ctx.projectiles.size() >= 1, "Sau khi aggro Ranged phai ban ve phia Player");

        // Kiểm tra thêm: Chaser đứng canh bị bắn từ xa (mất máu) dù Player ngoài aggroRadius vẫn phải tỉnh giấc!
        MockMonsterContext farCtx = new MockMonsterContext();
        farCtx.targetX = 600.0;
        farCtx.targetY = 100.0;
        Monster chaserGuard = MonsterFactory.create(MonsterType.CHASER, 100.0, 100.0, 1);
        chaserGuard.setMovementStrategy(new GuardZoneMovement(100.0, 100.0, 120.0, chaserGuard.getMovementStrategy()));
        chaserGuard.takeDamage(10.0, farCtx);
        chaserGuard.update(0.1, farCtx);
        assertTrue(chaserGuard.getMovementStrategy().isAggroed(), "Quai canh bi danh tu xa phai tinh giac duoi theo");
        assertTrue(chaserGuard.getX() > 100.0, "Sau khi tinh giac phai di chuyen ve phia ke tan cong");
        System.out.println("[PASS] 20. GuardZoneMovement aggro & attack gating");
    }

    private static void testGuardZoneLeashAndResetRearmsZones() {
        MockMonsterContext ctx = new MockMonsterContext();
        ctx.worldMinX = 0.0;
        ctx.worldMinY = 0.0;
        ctx.worldMaxX = 960.0;
        ctx.worldMaxY = 540.0;
        ctx.targetX = 180.0;
        ctx.targetY = 100.0;
        ctx.targetRadius = 14.0;

        Monster chaserGuard = MonsterFactory.create(MonsterType.CHASER, 100.0, 100.0, 1);
        chaserGuard.setMovementStrategy(
                new GuardZoneMovement(100.0, 100.0, 120.0, 220.0, false, chaserGuard.getMovementStrategy())
        );

        // Player vào tầm 80px -> quái aggro và đuổi sang phải
        for (int i = 0; i < 6; i++) {
            chaserGuard.update(0.1, ctx);
        }
        assertTrue(chaserGuard.getMovementStrategy().isAggroed(), "Quai da aggro");
        assertTrue(chaserGuard.getX() > 110.0, "Quai da lao ra khoi chot");

        // Player chạy tít sang x=600 (vượt quá leashRadius=220) -> quái bỏ cuộc và đi về (100, 100)
        ctx.targetX = 600.0;
        double distFromHomeBeforeReturn = Math.abs(chaserGuard.getX() - 100.0);
        for (int i = 0; i < 15; i++) {
            chaserGuard.update(0.1, ctx);
        }
        assertTrue(!chaserGuard.getMovementStrategy().isAggroed(), "Player ra khoi leashRadius quai phai ngung duoi");
        assertTrue(Math.abs(chaserGuard.getX() - 100.0) < distFromHomeBeforeReturn,
                "Quai phai quay tro ve chot cu (100, 100)");

        // Kiểm tra WaveSpawner.reset() kích hoạt lại SpawnZone ở lượt chơi mới
        SpawnZone zone = SpawnZone.builder("Camp", 200.0, 200.0, 60.0)
                .add(MonsterType.CHASER, 2)
                .build();
        WaveSpawner spawner = new WaveSpawner(null, Collections.singletonList(zone), new Random(99L));
        spawner.setContinuousSpawningEnabled(false);
        assertTrue(spawner.update(0.1, new ArrayList<>(), ctx).size() == 2, "Luot 1 sinh 2 quai");
        spawner.reset();
        assertTrue(spawner.update(0.1, new ArrayList<>(), ctx).size() == 2, "Sau reset() phai sinh lai 2 quai");
        System.out.println("[PASS] 21. GuardZone leash return & WaveSpawner.reset() rearms zones");
    }

    private static void testSpriteAnimationAndManifestAlignment() {
        MonsterRenderer renderer = new MonsterRenderer();
        for (MonsterType type : MonsterType.values()) {
            assertTrue(renderer.getLoadedFrameCount(type) == 4,
                    "Sprite " + type + " phai cat dung 4 frame theo manifest.csv");
        }

        MockMonsterContext ctx = new MockMonsterContext();
        ctx.targetX = 300.0;
        ctx.targetY = 100.0;
        Monster chaser = MonsterFactory.create(MonsterType.CHASER, 100.0, 100.0, 1);

        // Lúc đứng yên: dùng frame 0 (Idle)
        assertTrue(!chaser.isMoving(), "Quai moi tao chua di chuyen");
        assertTrue(renderer.pickFrameIndex(chaser, 4) == 0, "Luc dung yen phai dung frame 0 (Idle)");

        // Di chuyển sang phải theo chuỗi 1 -> 0 -> 2 -> 0
        double stepDt = MonsterRenderer.FRAME_DURATION_SEC;
        chaser.update(0.02, ctx);
        assertTrue(chaser.isMoving(), "Khi duoi theo Player quai phai dang di chuyen");
        assertTrue(chaser.isFacingRight(), "Di sang phai phai quay mat sang phai");
        assertTrue(renderer.pickFrameIndex(chaser, 4) == 1, "Buoc dau cua walk cycle phai la frame 1 (Step A)");

        chaser.update(stepDt, ctx);
        assertTrue(renderer.pickFrameIndex(chaser, 4) == 0, "Buoc thu 2 cua walk cycle phai la frame 0 (Idle)");

        chaser.update(stepDt, ctx);
        assertTrue(renderer.pickFrameIndex(chaser, 4) == 2, "Buoc thu 3 cua walk cycle phai la frame 2 (Step B)");

        chaser.update(stepDt, ctx);
        assertTrue(renderer.pickFrameIndex(chaser, 4) == 0, "Buoc thu 4 cua walk cycle phai la frame 0 (Idle)");

        // Quay đầu sang trái + trúng đòn hiện frame 3 (Hit) rồi tắt sau hitFlashTimer
        ctx.targetX = -500.0;
        chaser.update(0.05, ctx);
        assertTrue(!chaser.isFacingRight(), "Di sang trai phai quay mat sang trai");

        chaser.takeDamage(5.0, ctx);
        assertTrue(chaser.isHitFlashing(), "Sau khi trung don phai bat hitFlashTimer");
        assertTrue(renderer.pickFrameIndex(chaser, 4) == 3, "Khi dang nhay trung don phai dung frame 3 (Hit)");

        chaser.update(0.20, ctx);
        assertTrue(!chaser.isHitFlashing(), "Het thoi gian nhay do phai tat hitFlash");
        System.out.println("[PASS] 22. Sprite animation 4-frame manifest, walk cycle 1->0->2->0 & hit frame");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("TEST FAILED: " + message);
        }
    }

    private static void assertClose(double actual, double expected, double eps, String message) {
        if (Math.abs(actual - expected) > eps) {
            throw new AssertionError(
                    "TEST FAILED: " + message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }
}
