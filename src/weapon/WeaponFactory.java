package weapon;

import graphics.SpriteLoader;

public class WeaponFactory {

    public static WeaponConfig createBadPistol() {
        return new WeaponConfig(
            "bad_pistol",
            "Bad Pistol",
            WeaponCategory.PISTOL,
            10, 12, 1, 0.05, 2.0,
            0.35, 1.2, 450, 5, 10
        );
    }

    public static WeaponConfig createDesertEagle() {
        return new WeaponConfig(
            "desert_eagle",
            "Desert Eagle",
            WeaponCategory.PISTOL,
            22, 7, 1, 0.15, 2.5,
            0.65, 1.6, 500, 3, 10
        );
    }

    public static WeaponConfig createGlock18() {
        return new WeaponConfig(
            "glock_18",
            "Glock 18",
            WeaponCategory.PISTOL,
            8, 18, 1, 0.06, 2.0,
            0.15, 1.5, 420, 8, 10
        );
    }

    public static WeaponConfig createUzi() {
        return new WeaponConfig(
            "uzi",
            "Uzi",
            WeaponCategory.PISTOL,
            6, 24, 1, 0.04, 1.8,
            0.1, 1.8, 400, 12, 10
        );
    }

    public static WeaponConfig createMagnum() {
        return new WeaponConfig(
            "magnum",
            "Magnum",
            WeaponCategory.PISTOL,
            35, 6, 1, 0.12, 2.8,
            0.85, 2.0, 550, 2, 10
        );
    }

    public static WeaponConfig createUmp45() {
        return new WeaponConfig(
            "ump_45",
            "UMP-45",
            WeaponCategory.RIFLE,
            12, 30, 1, 0.08, 2.0,
            0.15, 2.0, 550, 6, 10
        );
    }

    public static WeaponConfig createM16() {
        return new WeaponConfig(
            "m16",
            "M16",
            WeaponCategory.RIFLE,
            15, 25, 1, 0.07, 2.0,
            0.12, 2.2, 550, 4, 10
        );
    }

    public static WeaponConfig createAK47() {
        return new WeaponConfig(
            "ak_47",
            "AK-47",
            WeaponCategory.RIFLE,
            18, 24, 1, 0.09, 2.2,
            0.15, 2.0, 520, 5, 10
        );
    }

    public static WeaponConfig createSKS() {
        return new WeaponConfig(
            "sks",
            "SKS",
            WeaponCategory.RIFLE,
            30, 10, 1, 0.18, 2.5,
            0.75, 2.4, 650, 1, 10
        );
    }

    public static WeaponConfig createAWM() {
        return new WeaponConfig(
            "awm",
            "AWM",
            WeaponCategory.RIFLE,
            75, 15, 1, 0.4, 3.0,
            1.5, 2.8, 1200, 3, 10
        );
    }

    public static WeaponConfig createPumpShotgun() {
        return new WeaponConfig(
            "pump_shotgun",
            "Pump Shotgun",
            WeaponCategory.SHOTGUN,
            8, 6, 8, 0.03, 2.0,
            0.8, 2.0, 350, 35, 10
        );
    }

    public static WeaponConfig createDoubleBarrel() {
        return new WeaponConfig(
            "double_barrel",
            "Double Barrel",
            WeaponCategory.SHOTGUN,
            15, 2, 8, 0.05, 2.0,
            0.9, 1.8, 350, 40, 10
        );
    }

    public static WeaponConfig createAA12() {
        return new WeaponConfig(
            "aa12",
            "AA-12",
            WeaponCategory.SHOTGUN,
            5, 12, 6, 0.03, 1.8,
            0.3, 2.5, 330, 30, 10
        );
    }

    public static WeaponConfig createKS23M() {
        return new WeaponConfig(
            "ks23m",
            "KS-23M",
            WeaponCategory.SHOTGUN,
            20, 5, 4, 0.12, 2.5,
            0.8, 2.2, 500, 20, 10
        );
    }

    public static WeaponConfig createSPAS12() {
        return new WeaponConfig(
            "spas_12",
            "SPAS-12",
            WeaponCategory.SHOTGUN,
            12, 4, 10, 0.04, 2.2,
            1.1, 2.8, 380, 45, 10
        );
    }
}
