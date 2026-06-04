package com.bicbiomecraft.data;

/**
 * All 12 turret variants consolidated from the original mod's individual entity classes.
 *
 * Original pattern: Each turret type × tier combination was a separate class
 * (EntityTurret, EntityTurret2, EntityTurret3, EntityExplosiveTurret, ...) — 12 classes total.
 * Consolidated here into 12 TurretDefinition records parameterized by type and tier.
 *
 * Values extracted from: EntityTurret*.java, EntityExplosiveTurret*.java, etc. (V7.0 decompile)
 */
public final class TurretDefinitions {

    private TurretDefinitions() {}

    // === Normal Turrets (fires EntityNormalBullet) ===
    public static final TurretDefinition NORMAL_T1 = new TurretDefinition(
        "bicbiome:turret_normal_1", "Turret",
        new String[]{"EntityTurret"}, TurretDefinition.TurretType.NORMAL,
        1, 6, 10, "bicbiome:normal_bullet", 30.0f, "/Turret/Turret.png"
    );
    public static final TurretDefinition NORMAL_T2 = new TurretDefinition(
        "bicbiome:turret_normal_2", "Turret Mk.II",
        new String[]{"EntityTurret2"}, TurretDefinition.TurretType.NORMAL,
        2, 14, 5, "bicbiome:normal_bullet", 30.0f, "/Turret/Turret.png"
    );
    public static final TurretDefinition NORMAL_T3 = new TurretDefinition(
        "bicbiome:turret_normal_3", "Turret Mk.III",
        new String[]{"EntityTurret3"}, TurretDefinition.TurretType.NORMAL,
        3, 24, 1, "bicbiome:normal_bullet", 30.0f, "/Turret/Turret.png"
    );

    // === Explosive Turrets (fires EntityExplosiveBullet) ===
    public static final TurretDefinition EXPLOSIVE_T1 = new TurretDefinition(
        "bicbiome:turret_explosive_1", "Explosive Turret",
        new String[]{"EntityExplosiveTurret"}, TurretDefinition.TurretType.EXPLOSIVE,
        1, 6, 10, "bicbiome:explosive_bullet", 30.0f, "/Turret/ExplosiveTurret.png"
    );
    public static final TurretDefinition EXPLOSIVE_T2 = new TurretDefinition(
        "bicbiome:turret_explosive_2", "Explosive Turret Mk.II",
        new String[]{"EntityExplosiveTurret2"}, TurretDefinition.TurretType.EXPLOSIVE,
        2, 14, 5, "bicbiome:explosive_bullet", 30.0f, "/Turret/ExplosiveTurret.png"
    );
    public static final TurretDefinition EXPLOSIVE_T3 = new TurretDefinition(
        "bicbiome:turret_explosive_3", "Explosive Turret Mk.III",
        new String[]{"EntityExplosiveTurret3"}, TurretDefinition.TurretType.EXPLOSIVE,
        3, 24, 1, "bicbiome:explosive_bullet", 30.0f, "/Turret/ExplosiveTurret.png"
    );

    // === Fire Turrets (fires EntityFirerarArrow) ===
    public static final TurretDefinition FIRE_T1 = new TurretDefinition(
        "bicbiome:turret_fire_1", "Fire Turret",
        new String[]{"EntityFireTurret"}, TurretDefinition.TurretType.FIRE,
        1, 6, 10, "bicbiome:firerar_arrow", 30.0f, "/Turret/FireTurret.png"
    );
    public static final TurretDefinition FIRE_T2 = new TurretDefinition(
        "bicbiome:turret_fire_2", "Fire Turret Mk.II",
        new String[]{"EntityFireTurret2"}, TurretDefinition.TurretType.FIRE,
        2, 14, 5, "bicbiome:firerar_arrow", 30.0f, "/Turret/FireTurret.png"
    );
    public static final TurretDefinition FIRE_T3 = new TurretDefinition(
        "bicbiome:turret_fire_3", "Fire Turret Mk.III",
        new String[]{"EntityFireTurret3"}, TurretDefinition.TurretType.FIRE,
        3, 24, 1, "bicbiome:firerar_arrow", 30.0f, "/Turret/FireTurret.png"
    );

    // === Glass Turrets (fires EntityGlassiumArrow) ===
    public static final TurretDefinition GLASS_T1 = new TurretDefinition(
        "bicbiome:turret_glass_1", "Glass Turret",
        new String[]{"EntityGlassTurret"}, TurretDefinition.TurretType.GLASS,
        1, 6, 10, "bicbiome:glassium_arrow", 30.0f, "/Turret/GlassTurret.png"
    );
    public static final TurretDefinition GLASS_T2 = new TurretDefinition(
        "bicbiome:turret_glass_2", "Glass Turret Mk.II",
        new String[]{"EntityGlassTurret2"}, TurretDefinition.TurretType.GLASS,
        2, 14, 5, "bicbiome:glassium_arrow", 30.0f, "/Turret/GlassTurret.png"
    );
    public static final TurretDefinition GLASS_T3 = new TurretDefinition(
        "bicbiome:turret_glass_3", "Glass Turret Mk.III",
        new String[]{"EntityGlassTurret3"}, TurretDefinition.TurretType.GLASS,
        3, 24, 1, "bicbiome:glassium_arrow", 30.0f, "/Turret/GlassTurret.png"
    );

    public static final TurretDefinition[] ALL = {
        NORMAL_T1, NORMAL_T2, NORMAL_T3,
        EXPLOSIVE_T1, EXPLOSIVE_T2, EXPLOSIVE_T3,
        FIRE_T1, FIRE_T2, FIRE_T3,
        GLASS_T1, GLASS_T2, GLASS_T3
    };

    /**
     * Looks up a TurretDefinition by its string ID.
     * @return the matching definition, or null if not found.
     */
    public static TurretDefinition byId(String id) {
        if (id == null) return null;
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].id().equals(id)) {
                return ALL[i];
            }
        }
        return null;
    }
}
