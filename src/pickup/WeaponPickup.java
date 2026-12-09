package pickup;

import entities.Player;
import weapon.Weapon;
import weapon.WeaponConfig;

import java.awt.image.BufferedImage;

public class WeaponPickup extends Pickup {

    private final WeaponConfig config;

    public WeaponPickup(
        double x,
        double y,
        WeaponConfig config
    ) {
        super(x, y, config.sprite);
        this.config = config;
    }

    @Override
    public void onCollect(Player player) {

        if (collected) return;

        Weapon weapon = new Weapon(
            config,
            player.getWeaponStats(config.id)
        );

        player.addWeapon(weapon);

        collected = true;
    }
}
