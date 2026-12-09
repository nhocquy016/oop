
package upgrade;

import java.util.ArrayList;
import java.util.List;
import rarity.Rarity;

public class UpgradeDatabase {

    public static List<Upgrade> createUpgrades() {

        List<Upgrade> upgrades = new ArrayList<>();

        upgrades.add(new Upgrade(
            "faster_reload",
            "Quick Hands",
            "Reduce reload time by 15% for all weapons.",
            Rarity.RARE,
            player -> player.reduceAllReloadTimes(0.15)
        ));
        
        // ==================== FIRE RATE UPGRADES ====================

        upgrades.add(new Upgrade(
            "vile_acceleration",
            "Vile Acceleration",
            "Rifle fire rate +40%, damage -20%.",
            Rarity.RARE,
            player -> {
                player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                    .increaseFireRate(0.40);
                player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                    .reduceDamage(0.20);
            }
        ));

        upgrades.add(new Upgrade(
            "rapid_trigger",
            "Rapid Trigger",
            "Pistol fire rate +20%.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                .increaseFireRate(0.20)
        ));

        upgrades.add(new Upgrade(
            "accelerated_shells",
            "Accelerated Shells",
            "Shotgun fire rate +30%, damage -15%.",
            Rarity.RARE,
            player -> {
                player.getWeaponStatsByCategory(WeaponCategory.SHOTGUN)
                    .increaseFireRate(0.30);
                player.getWeaponStatsByCategory(WeaponCategory.SHOTGUN)
                    .reduceDamage(0.15);
            }
        ));

        upgrades.add(new Upgrade(
            "gunslinger",
            "Gunslinger",
            "Pistol fire rate +35%.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                .increaseFireRate(0.35)
        ));

        upgrades.add(new Upgrade(
            "overclocked_mechanism",
            "Overclocked Mechanism",
            "All weapon fire rates +25%.",
            Rarity.EPIC,
            player -> player.increaseAllFireRate(0.25)
        ));

        upgrades.add(new Upgrade(
            "unstable_cycling",
            "Unstable Cycling",
            "All weapon fire rates +50%, reload time +25%.",
            Rarity.RARE,
            player -> {
                player.increaseAllFireRate(0.50);
                player.increaseAllReloadTimes(0.25);
            }
        ));


        // ==================== DAMAGE UPGRADES ====================

        upgrades.add(new Upgrade(
            "serration",
            "Serration",
            "Rifle damage +30%.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                .increaseDamageMultiplier(0.30)
        ));

        upgrades.add(new Upgrade(
            "hornet_strike",
            "Hornet Strike",
            "Pistol damage +40%.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                .increaseDamageMultiplier(0.40)
        ));

        upgrades.add(new Upgrade(
            "point_blank",
            "Point Blank",
            "Shotgun damage +40%.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.SHOTGUN)
                .increaseDamageMultiplier(0.40)
        ));

        upgrades.add(new Upgrade(
            "heavy_caliber",
            "Heavy Caliber",
            "Rifle damage +60%, critical chance -10%.",
            Rarity.RARE,
            player -> {
                player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                    .increaseDamageMultiplier(0.60);
                player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                    .reduceCriticalChance(0.10);
            }
        ));

        upgrades.add(new Upgrade(
            "magnum_force",
            "Magnum Force",
            "Pistol damage +60%, fire rate -15%.",
            Rarity.RARE,
            player -> {
                player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                    .increaseDamageMultiplier(0.60);
                player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                    .reduceFireRate(0.15);
            }
        ));

        upgrades.add(new Upgrade(
            "primed_payload",
            "Primed Payload",
            "All weapon damage +75%.",
            Rarity.LEGENDARY,
            player -> player.increaseAllWeaponDamage(0.75)
        ));

        upgrades.add(new Upgrade(
            "sacrificial_pressure",
            "Sacrificial Pressure",
            "All weapon damage +50%, critical damage +0.5x.",
            Rarity.EPIC,
            player -> {
                player.increaseAllWeaponDamage(0.50);
                player.increaseAllCriticalDamage(0.5);
            }
        ));


        // ==================== CRITICAL CHANCE UPGRADES ====================

        upgrades.add(new Upgrade(
            "pistol_gambit",
            "Pistol Gambit",
            "Pistol critical chance +15%.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                .increaseCriticalChance(0.15)
        ));

        upgrades.add(new Upgrade(
            "critical_delay",
            "Critical Delay",
            "Rifle critical chance +30%, fire rate -15%.",
            Rarity.RARE,
            player -> {
                player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                    .increaseCriticalChance(0.30);
                player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                    .reduceFireRate(0.15);
            }
        ));

        upgrades.add(new Upgrade(
            "blunderbuss",
            "Blunderbuss",
            "Shotgun critical chance +15%.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.SHOTGUN)
                .increaseCriticalChance(0.15)
        ));

        upgrades.add(new Upgrade(
            "point_strike",
            "Point Strike",
            "Rifle critical chance +20%.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                .increaseCriticalChance(0.20)
        ));

        upgrades.add(new Upgrade(
            "creeping_bullseye",
            "Creeping Bullseye",
            "Pistol critical chance +30%, fire rate -20%.",
            Rarity.RARE,
            player -> {
                player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                    .increaseCriticalChance(0.30);
                player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                    .reduceFireRate(0.20);
            }
        ));

        upgrades.add(new Upgrade(
            "critical_focus",
            "Critical Focus",
            "All weapon critical chance +15%.",
            Rarity.EPIC,
            player -> player.increaseAllCriticalChance(0.15)
        ));

        upgrades.add(new Upgrade(
            "argon_scope",
            "Argon Scope",
            "All weapon critical chance +25%.",
            Rarity.LEGENDARY,
            player -> player.increaseAllCriticalChance(0.25)
        ));


        // ==================== CRITICAL DAMAGE UPGRADES ====================

        upgrades.add(new Upgrade(
            "target_cracker",
            "Target Cracker",
            "Pistol critical damage +0.5x.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                .increaseCriticalDamage(0.5)
        ));

        upgrades.add(new Upgrade(
            "vital_sense",
            "Vital Sense",
            "Rifle critical damage +0.5x.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                .increaseCriticalDamage(0.5)
        ));

        upgrades.add(new Upgrade(
            "ravage",
            "Ravage",
            "Shotgun critical damage +0.5x.",
            Rarity.UNCOMMON,
            player -> player.getWeaponStatsByCategory(WeaponCategory.SHOTGUN)
                .increaseCriticalDamage(0.5)
        ));

        upgrades.add(new Upgrade(
            "hammer_shot",
            "Hammer Shot",
            "Rifle critical damage +0.5x, damage +15%.",
            Rarity.RARE,
            player -> {
                player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                    .increaseCriticalDamage(0.5);
                player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                    .increaseDamageMultiplier(0.15);
            }
        ));

        upgrades.add(new Upgrade(
            "organ_shatter",
            "Organ Shatter",
            "Pistol critical damage +1.0x.",
            Rarity.RARE,
            player -> player.getWeaponStatsByCategory(WeaponCategory.PISTOL)
                .increaseCriticalDamage(1.0)
        ));

        upgrades.add(new Upgrade(
            "bladed_rounds",
            "Bladed Rounds",
            "Rifle critical damage +1.0x.",
            Rarity.EPIC,
            player -> player.getWeaponStatsByCategory(WeaponCategory.RIFLE)
                .increaseCriticalDamage(1.0)
        ));

        upgrades.add(new Upgrade(
            "critical_deceleration",
            "Critical Deceleration",
            "All weapon critical damage +1.0x.",
            Rarity.LEGENDARY,
            player -> player.increaseAllCriticalDamage(1.0)
        ));

        return upgrades;
    }
}
