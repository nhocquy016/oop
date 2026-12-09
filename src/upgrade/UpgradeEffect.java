package upgrade;

import entities.Player;

@FunctionalInterface
public interface UpgradeEffect {

    void apply(Player player);

}