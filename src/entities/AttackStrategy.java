package entities;

import core.MonsterContext;

// Interface quy định cách tấn công của từng loại quái (đánh gần, bắn 1 viên, bắn tỏa...)
public interface AttackStrategy {

    // Kiểm tra hồi chiêu và tầm đánh để thực hiện tấn công trong frame hiện tại
    void attack(Monster self, double dt, MonsterContext ctx);
}
