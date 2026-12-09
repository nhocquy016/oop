package pickup;

import entities.Player;


import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;

public class PickupManager {

    private ArrayList<Pickup> pickups = new ArrayList<>();

    private final double pickupRadius = 20;

    public void addPickup(Pickup pickup) {
        pickups.add(pickup);
    }

    public void update(Player player) {

        Iterator<Pickup> iterator = pickups.iterator();

        while (iterator.hasNext()) {

            Pickup pickup = iterator.next();

            double dx = player.getX() - pickup.getX();
            double dy = player.getY() - pickup.getY();

            double distance = Math.sqrt(dx * dx + dy * dy);

            if (distance <= pickupRadius) {
                pickup.onCollect(player);
            }

            if (pickup.isCollected()) {
                iterator.remove();
            }
        }
    }

    public void draw(Graphics2D g) {

        for (Pickup pickup : pickups) {
            pickup.draw(g);
        }
    }
}
