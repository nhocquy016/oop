package entities;

import core.MonsterContext;
import data.MonsterStats;
import data.MonsterType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

// Lớp quái vật: giữ chỉ số chiến đấu, hiệu ứng trạng thái, cách di chuyển, cách đánh và xử lý va chạm
public class Monster extends Entity {

    private final MonsterType type;
    private double hp;
    private final double maxHp;
    private double baseSpeed;
    private double damage;
    private final double attackRange;
    private double attackCooldown;
    private final int scoreValue;
    private final int expValue;

    private MovementStrategy moveStrategy;
    private AttackStrategy attackStrategy;
    private final List<StatusEffect> effects;
    private boolean deathNotified;

    // Trạng thái phục vụ animation (hướng nhìn, thời gian bước chân, nháy đỏ khi trúng đòn)
    private boolean facingRight = true;
    private double animTime = 0.0;
    private double hitFlashTimer = 0.0;
    private boolean moving = false;

    public Monster(
            MonsterType type,
            double x,
            double y,
            MonsterStats stats,
            MovementStrategy moveStrategy,
            AttackStrategy attackStrategy) {
        super(x, y, stats.getRadius());
        if (type == null) {
            throw new IllegalArgumentException("MonsterType khong duoc phep null");
        }
        this.type = type;
        this.maxHp = Math.max(1.0, stats.getMaxHp());
        this.hp = this.maxHp;
        this.baseSpeed = Math.max(0.0, stats.getSpeed());
        this.damage = Math.max(0.0, stats.getDamage());
        this.attackRange = Math.max(0.0, stats.getAttackRange());
        this.attackCooldown = Math.max(0.05, stats.getAttackCooldown());
        this.scoreValue = Math.max(0, stats.getScoreValue());
        this.expValue = Math.max(0, stats.getExpValue());
        this.moveStrategy = moveStrategy;
        this.attackStrategy = attackStrategy;
        this.effects = new ArrayList<>();
        this.deathNotified = false;
    }

    // Cập nhật quái mỗi frame: chạy hiệu ứng -> kiểm tra hook -> di chuyển -> tách va chạm -> tấn công
    @Override
    public void update(double dt, MonsterContext ctx) {
        if (dt <= 0) {
            return;
        }
        if (!alive) {
            notifyDeathIfNeeded(ctx);
            return;
        }

        // Bước 2: Cập nhật và dọn dẹp các hiệu ứng trạng thái (dùng Iterator để xóa an toàn khi đang duyệt)
        Iterator<StatusEffect> iterator = effects.iterator();
        while (iterator.hasNext()) {
            StatusEffect effect = iterator.next();
            effect.updateEffect(this, dt, ctx);
            if (effect.isExpired()) {
                iterator.remove();
            }
            if (!alive) {
                break;
            }
        }

        // Bước 3: Nếu hiệu ứng Burn vừa kết liễu quái -> báo thưởng và dừng hành động
        if (!alive) {
            notifyDeathIfNeeded(ctx);
            return;
        }

        if (hitFlashTimer > 0.0) {
            hitFlashTimer = Math.max(0.0, hitFlashTimer - dt);
        }

        // Bước 4: Hook cho lớp con xử lý trước khi di chuyển & tấn công
        onBeforeAct(dt, ctx);

        // Bước 5: Di chuyển theo Strategy hiện tại và cập nhật hướng + bộ đếm animation
        double prevX = this.x;
        double prevY = this.y;
        if (moveStrategy != null && getEffectiveSpeed() > 0.0) {
            moveStrategy.move(this, dt, ctx);
        }
        double dxMove = this.x - prevX;
        double dyMove = this.y - prevY;
        if (dxMove > 1e-3) {
            facingRight = true;
        } else if (dxMove < -1e-3) {
            facingRight = false;
        } else if (ctx != null && (moveStrategy == null || moveStrategy.isAggroed())) {
            double toTargetX = ctx.getTargetX() - this.x;
            if (Math.abs(toTargetX) > 1.0) {
                facingRight = toTargetX >= 0.0;
            }
        }
        moving = Math.hypot(dxMove, dyMove) > 1e-3;
        if (moving) {
            double speedRatio = (baseSpeed > 0.0) ? (getEffectiveSpeed() / baseSpeed) : 1.0;
            animTime += dt * Math.max(0.25, speedRatio);
        } else {
            animTime = 0.0;
        }

        // Bước 5.5: Tách va chạm (không cho đè lên quái khác, nhân vật hay địa hình)
        // Phải chạy TRƯỚC bước tấn công để tầm đánh luôn đo từ vị trí hợp lệ sau khi tách!
        resolveCollisions(ctx);

        // Bước 6: Tấn công theo Strategy hiện tại (chỉ đánh khi đã phát hiện mục tiêu / aggro)
        if (attackStrategy != null && (moveStrategy == null || moveStrategy.isAggroed())) {
            attackStrategy.attack(this, dt, ctx);
        }
    }

    // Tách va chạm theo thứ tự: quái với quái -> quái với nhân vật -> quái với địa hình (cuối cùng để không bị đẩy lọt tường)
    public void resolveCollisions(MonsterContext ctx) {
        if (!alive || ctx == null) {
            return;
        }

        // 1. Tách khỏi các quái vật khác (Monster vs Monster)
        Iterable<Monster> allMonsters = ctx.getMonsters();
        if (allMonsters != null) {
            for (Monster other : allMonsters) {
                if (other != null && other != this && other.isAlive()) {
                    resolveOverlapWithEntity(other);
                }
            }
        }

        // 2. Tách khỏi hitbox Nhân vật (Monster vs Player)
        double targetRadius = ctx.getTargetRadius();
        if (targetRadius > 0.0) {
            resolveOverlapWithStaticCircle(ctx.getTargetX(), ctx.getTargetY(), targetRadius);
        }

        // 3. Tách khỏi Địa hình / Vật cản (Monster vs Terrain) — chạy cuối cùng để không bị đẩy lọt tường
        // Lặp 2 lượt để xử lý mượt trường hợp quái chạm góc giao giữa 2 bức tường cùng lúc
        Iterable<? extends Obstacle> obstacles = ctx.getObstacles();
        if (obstacles != null) {
            for (int pass = 0; pass < 2; pass++) {
                boolean moved = false;
                for (Obstacle obstacle : obstacles) {
                    if (obstacle != null && obstacle.resolveCollision(this)) {
                        moved = true;
                    }
                }
                if (!moved) {
                    break;
                }
            }
        }
    }

    // Hook cho lớp con (như BossMonster) xử lý thêm trước khi di chuyển và đánh
    protected void onBeforeAct(double dt, MonsterContext ctx) {
    }

    // Trừ máu quái (bản không cần truyền ctx ngay)
    public void takeDamage(double amount) {
        takeDamage(amount, null);
    }

    // Trừ máu quái và báo chết cho ctx nếu HP về 0
    public void takeDamage(double amount, MonsterContext ctx) {
        if (!alive || amount <= 0.0) {
            return;
        }
        this.hp = Math.max(0.0, this.hp - amount);
        this.hitFlashTimer = 0.14;
        if (this.hp <= 0.0) {
            this.alive = false;
            notifyDeathIfNeeded(ctx);
        }
    }

    // Đảm bảo chỉ báo onMonsterKilled đúng 1 lần cho mỗi con quái
    protected final void notifyDeathIfNeeded(MonsterContext ctx) {
        if (!alive && !deathNotified && ctx != null) {
            deathNotified = true;
            ctx.onMonsterKilled(this, scoreValue, expValue);
        }
    }

    // Gắn thêm hiệu ứng (làm chậm, thiêu đốt...) lên quái
    public void addStatusEffect(StatusEffect effect) {
        if (effect != null && alive && !effect.isExpired()) {
            effects.add(effect);
        }
    }

    // Kiểm tra quái có đang dính một loại hiệu ứng nào đó không
    public boolean hasEffect(Class<? extends StatusEffect> effectType) {
        if (effectType == null) {
            return false;
        }
        for (StatusEffect effect : effects) {
            if (!effect.isExpired() && effectType.isInstance(effect)) {
                return true;
            }
        }
        return false;
    }

    // Lấy danh sách các hiệu ứng đang có trên quái (chỉ đọc)
    public List<StatusEffect> getActiveEffects() {
        return Collections.unmodifiableList(effects);
    }

    // Tính tốc độ chạy thực tế sau khi áp hiệu ứng làm chậm (lấy mức chậm mạnh nhất)
    public double getEffectiveSpeed() {
        double minMultiplier = 1.0;
        for (StatusEffect effect : effects) {
            if (!effect.isExpired()) {
                minMultiplier = Math.min(minMultiplier, effect.getSpeedMultiplier());
            }
        }
        return baseSpeed * Math.max(0.0, minMultiplier);
    }

    public MonsterType getType() {
        return type;
    }

    public double getHp() {
        return hp;
    }

    public double getMaxHp() {
        return maxHp;
    }

    // Tỉ lệ máu hiện tại từ 0.0 đến 1.0
    public double getHpRatio() {
        return hp / maxHp;
    }

    public double getBaseSpeed() {
        return baseSpeed;
    }

    public void setBaseSpeed(double baseSpeed) {
        this.baseSpeed = Math.max(0.0, baseSpeed);
    }

    public double getDamage() {
        return damage;
    }

    public void setDamage(double damage) {
        this.damage = Math.max(0.0, damage);
    }

    public void setDamage() {
        this.damage = Math.max(0.0, damage);
    }

    public double getAttackRange() {
        return attackRange;
    }

    public double getAttackCooldown() {
        return attackCooldown;
    }

    public void setAttackCooldown(double attackCooldown) {
        this.attackCooldown = Math.max(0.05, attackCooldown);
    }

    public int getScoreValue() {
        return scoreValue;
    }

    public int getExpValue() {
        return expValue;
    }

    public MovementStrategy getMovementStrategy() {
        return moveStrategy;
    }

    public void setMovementStrategy(MovementStrategy moveStrategy) {
        this.moveStrategy = moveStrategy;
    }

    public AttackStrategy getAttackStrategy() {
        return attackStrategy;
    }

    public void setAttackStrategy(AttackStrategy attackStrategy) {
        this.attackStrategy = attackStrategy;
    }

    public boolean isFacingRight() {
        return facingRight;
    }

    public double getAnimTime() {
        return animTime;
    }

    public boolean isHitFlashing() {
        return hitFlashTimer > 0.0;
    }

    public boolean isMoving() {
        return moving;
    }
}
