package upgrade;

import rarity.Rarity;
import entities.Player;

public class Upgrade {

    private final String id;
    private final String name;
    private final String description;
    private final Rarity rarity;
    private final UpgradeEffect effect;

    public Upgrade(
        String id,
        String name,
        String description,
        Rarity rarity,
        UpgradeEffect effect
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.rarity = rarity;
        this.effect = effect;
    }

    public void apply(Player player) {
        effect.apply(player);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Rarity getRarity() {
        return rarity;
    }
}