package entities;

import core.MonsterContext;

/**
 * Chiến lược di chuyển đuổi thẳng về phía mục tiêu bằng vector đơn vị chuẩn hóa
 * (đảm bảo tốc độ đồng đều theo mọi hướng và tránh chia cho 0 khi trùng tâm).
 */
public class ChaseMovement implements MovementStrategy {

    @Override
    public void move(Monster self, double dt, MonsterContext ctx) {
        if (self == null || ctx == null || dt <= 0) {
            return;
        }

        double dx = ctx.getTargetX() - self.getX();
        double dy = ctx.getTargetY() - self.getY();
        double dist = Math.sqrt(dx * dx + dy * dy);

        // Bảo vệ tránh chia cho 0 sinh ra NaN khi quái đã nằm đè lên tâm người chơi
        if (dist < 1e-6) {
            return;
        }

        double step = Math.min(dist, self.getEffectiveSpeed() * dt);
        double ux = dx / dist;
        double uy = dy / dist;

        self.setPosition(self.getX() + ux * step, self.getY() + uy * step);
    }
}
