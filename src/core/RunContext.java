package core;

import entities.Player;
import java.util.ArrayList;
import java.util.List;

public class RunContext {
    public GamePhase phase = GamePhase.MENU;
    public double elapsedTime = 0.0;
    public int kills = 0;

    // Danh sách dùng chung để các module khác gắn vào
    public final List<Object> enemies = new ArrayList<>();
    public final List<Object> projectiles = new ArrayList<>();
    public final List<Object> pickups = new ArrayList<>();

    public void resetRun(Player player) {
        this.elapsedTime = 0.0;
        this.kills = 0;
        this.enemies.clear();
        this.projectiles.clear();
        this.pickups.clear();
        player.reset();
        this.phase = GamePhase.PLAYING;
    }
}