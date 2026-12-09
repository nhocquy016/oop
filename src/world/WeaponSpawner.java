package world;

import pickup.PickupManager;
import pickup.WeaponPickup;
import weapon.WeaponConfig;
import rarity.Rarity;
import rarity.RarityRoller;

import java.awt.Point;
import java.util.List;
import java.util.Random;

public class WeaponSpawner {

    private static final Random random = new Random();

    public static void spawnRandomWeapon(
        PickupManager manager,
        List<WeaponConfig> weaponPool,
        List<Point> validSpawnTiles,
        int tileSize
    ) {

        if (weaponPool.isEmpty() || validSpawnTiles.isEmpty()) {
            return;
        }

        // Select a random weapon
        WeaponConfig config = weaponPool.get(
            random.nextInt(weaponPool.size())
        );

        // Select a valid floor tile
        Point tile = validSpawnTiles.get(
            random.nextInt(validSpawnTiles.size())
        );

        // Convert tile coordinates to world coordinates
        double x = tile.x * tileSize + tileSize / 2.0;
        double y = tile.y * tileSize + tileSize / 2.0;
        
        Rarity rarity = RarityRoller.rollWeaponRarity();
        
        manager.addPickup(
            new WeaponPickup(x, y, config)
        );
    }
}
