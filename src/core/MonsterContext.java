package core;

import data.MonsterType;
import entities.Monster;
import entities.Obstacle;
import java.util.Collections;

// Interface cầu nối để quái vật giao tiếp với map và nhân vật (lấy vị trí, báo đánh trúng, bắn đạn, báo chết...)
public interface MonsterContext {

    // Lấy vị trí hiện tại của nhân vật trên map
    double getTargetX();

    double getTargetY();

    // Báo cho game biết quái vừa đánh trúng nhân vật (cận chiến)
    void dealMeleeDamage(double damage);

    // Sinh đạn của quái (quái đánh xa hoặc Boss) tại (x, y) bay với vận tốc (vx, vy)
    void spawnProjectile(double x, double y, double vx, double vy, double damage, double radius);

    // Boss gọi thêm quái con ra hỗ trợ tại vị trí (x, y)
    void summonMinion(MonsterType type, double x, double y);

    // Báo quái vừa chết để bên ngoài cộng kills, score hoặc rơi EXP (chỉ gọi 1 lần)
    void onMonsterKilled(Monster monster, int score, int exp);

    // Bán kính hitbox nhân vật để quái không đi đè lên người (mặc định 0)
    default double getTargetRadius() {
        return 0.0;
    }

    // Danh sách quái đang có trên map để tụi nó tự tách nhau ra, không chồng lên nhau
    default Iterable<Monster> getMonsters() {
        return Collections.emptyList();
    }

    // Danh sách tường, đá trên map để quái né (A*) và trượt theo
    default Iterable<? extends Obstacle> getObstacles() {
        return Collections.emptyList();
    }

    // Ranh giới map dùng cho tìm đường A* (nếu max <= min thì A* tự ước lượng vùng quanh quái và nhân vật)
    default double getWorldMinX() {
        return 0.0;
    }

    default double getWorldMinY() {
        return 0.0;
    }

    default double getWorldMaxX() {
        return 0.0;
    }

    default double getWorldMaxY() {
        return 0.0;
    }
}
