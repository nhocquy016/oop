package upgrade;

import entities.Player;
import rarity.Rarity;
import rarity.RarityRoller;
import java.util.*;


public class UpgradeManager {

    private final List<Upgrade> allUpgrades;

    private List<Upgrade> availableChoices =
        new ArrayList<>();

    private final Random random = new Random();

    public UpgradeManager(List<Upgrade> upgrades) {
        this.allUpgrades = new ArrayList<>(upgrades);
    }

    public void generateChoices(int count, int playerLevel) {

        availableChoices.clear();

        List<Upgrade> pool = new ArrayList<>(allUpgrades);
        Random random = new Random();

        while (availableChoices.size() < count && !pool.isEmpty()) {

            Rarity rarity = RarityRoller.rollUpgradeRarity(playerLevel);

            List<Upgrade> matching = new ArrayList<>();

            for (Upgrade upgrade : pool) {
                if (upgrade.getRarity() == rarity) {
                    matching.add(upgrade);
                }
            }

            // If this rarity has no available upgrades,
            // choose from the remaining pool instead.
            if (matching.isEmpty()) {
                matching = pool;
            }

            Upgrade selected = matching.get(
                random.nextInt(matching.size())
            );

            availableChoices.add(selected);
            pool.remove(selected);
        }
    }

    public void selectUpgrade(
        int index,
        Player player
    ) {
        if (index < 0 ||
            index >= availableChoices.size()) {
            return;
        }

        Upgrade selected = availableChoices.get(index);

        selected.apply(player);

        availableChoices.clear();
    }

    public List<Upgrade> getAvailableChoices() {
        return availableChoices;
    }
}
