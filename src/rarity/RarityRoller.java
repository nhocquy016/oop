package rarity;

import java.util.Random;

public class RarityRoller {

    private static final Random random = new Random();

    // Common, Uncommon, Rare, Epic, Legendary
    private static final int[] WEAPON_WEIGHTS = {
        65, 22, 9, 3, 1
    };

    // Upgrade probabilities for each 3-level bracket
    private static final int[][] UPGRADE_WEIGHTS = {
        {60, 25, 10, 4, 1},  // Levels 1-3
        {50, 27, 14, 7, 2},  // Levels 4-6
        {40, 28, 17, 10, 5}, // Levels 7-9
        {30, 28, 20, 14, 8}, // Levels 10-12
        {20, 28, 22, 18, 12} // Levels 13+
    };

    public static Rarity rollWeaponRarity() {
        return roll(WEAPON_WEIGHTS);
    }

    public static Rarity rollUpgradeRarity(int level) {
        int bracket = Math.min((level - 1) / 3, 4);
        return roll(UPGRADE_WEIGHTS[bracket]);
    }

    private static Rarity roll(int[] weights) {
        int total = 0;

        for (int weight : weights) {
            total += weight;
        }

        int result = random.nextInt(total);

        for (int i = 0; i < weights.length; i++) {
            result -= weights[i];

            if (result < 0) {
                return Rarity.values()[i];
            }
        }

        return Rarity.COMMON;
    }
}