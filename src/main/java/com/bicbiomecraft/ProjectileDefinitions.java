package com.bicbiomecraft.data;

/**
 * All 14 projectile types consolidated from the original mod's individual entity classes.
 *
 * Original pattern: Each projectile was a separate Entity class extending the arrow/throwable base.
 * Consolidated here into 14 ProjectileDefinition records parameterized by effect type.
 *
 * Values extracted from: EntityBongikaArrow.java, EntityNormalBullet.java, etc. (V7.0 decompile)
 */
public final class ProjectileDefinitions {

    private ProjectileDefinitions() {}

    // === Turret Bullets ===
    public static final ProjectileDefinition NORMAL_BULLET = new ProjectileDefinition(
        "bicbiome:normal_bullet", "Normal Bullet",
        new String[]{"EntityNormalBullet"},
        2.0f, ProjectileDefinition.ProjectileEffect.NONE, 0, "smoke", false, null
    );
    public static final ProjectileDefinition EXPLOSIVE_BULLET = new ProjectileDefinition(
        "bicbiome:explosive_bullet", "Explosive Bullet",
        new String[]{"EntityExplosiveBullet"},
        2.0f, ProjectileDefinition.ProjectileEffect.EXPLOSION, 2.0f, "largesmoke", false, null
    );

    // === Bongika Line (escalating explosions) ===
    public static final ProjectileDefinition BONGIKA_ARROW = new ProjectileDefinition(
        "bicbiome:bongika_arrow", "Bongika Arrow",
        new String[]{"EntityBongikaArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.EXPLOSION, 3.0f, "largesmoke", false, null
    );
    public static final ProjectileDefinition WARSONG_BONGIKA_ARROW = new ProjectileDefinition(
        "bicbiome:warsong_bongika_arrow", "Warsong Bongika Arrow",
        new String[]{"EntityWarsongBongikaArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.EXPLOSION, 8.0f, "largesmoke", false, null
    );
    public static final ProjectileDefinition OMEGA_BONGIKA_ARROW = new ProjectileDefinition(
        "bicbiome:omega_bongika_arrow", "Omega Bongika Arrow",
        new String[]{"EntityOmegaBongikaArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.CUSTOM_EXPLOSION, 40.0f, "largesmoke", false, null
    );

    // === Firerar Line ===
    public static final ProjectileDefinition FIRERAR_ARROW = new ProjectileDefinition(
        "bicbiome:firerar_arrow", "Firerar Arrow",
        new String[]{"EntityFirerarArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.FIRE, 5, "flame", false, null
    );
    public static final ProjectileDefinition WARSONG_FIRERAR_ARROW = new ProjectileDefinition(
        "bicbiome:warsong_firerar_arrow", "Warsong Firerar Arrow",
        new String[]{"EntityWarsongFirerarArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.FIRE, 100, "flame", false, null
    );

    // === Glassium ===
    public static final ProjectileDefinition GLASSIUM_ARROW = new ProjectileDefinition(
        "bicbiome:glassium_arrow", "Glassium Arrow",
        new String[]{"EntityGlassiumArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.PLACE_BLOCK, 0, "reddust", false, null
    );

    // === Teleporium Line ===
    public static final ProjectileDefinition TELEPORIUM_ARROW = new ProjectileDefinition(
        "bicbiome:teleporium_arrow", "Teleporium Arrow",
        new String[]{"EntityTeleporiumArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.TELEPORT, 0, "enchantmenttable", true, null
    );
    public static final ProjectileDefinition WARSONG_TELEPORIUM_ARROW = new ProjectileDefinition(
        "bicbiome:warsong_teleporium_arrow", "Warsong Teleporium Arrow",
        new String[]{"EntityWarsongTeleporiumArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.TELEPORT, 0, "enchantmenttable", true, null
    );
    public static final ProjectileDefinition LEGENDARY_TELEPORIUM_ARROW = new ProjectileDefinition(
        "bicbiome:legendary_warsong_teleporium_arrow", "Legendary Warsong Teleporium Arrow",
        new String[]{"EntityLegendaryWarsongTeleporiumArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.SUMMON_ENTITY, 0, "enchantmenttable", true, "bicbiome:wonderer"
    );

    // === Forbidden Line ===
    public static final ProjectileDefinition FORBIDDEN_ARROW = new ProjectileDefinition(
        "bicbiome:forbidden_arrow", "Forbidden Arrow",
        new String[]{"EntityForbiddenArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.DESTROY_AND_REPLACE, 0, "reddust", true, null
    );
    public static final ProjectileDefinition WARSONG_FORBIDDEN_ARROW = new ProjectileDefinition(
        "bicbiome:warsong_forbidden_arrow", "Warsong Forbidden Arrow",
        new String[]{"EntityWarsongForbiddenArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.DESTROY_AND_REPLACE, 0, "reddust", true, null
    );
    public static final ProjectileDefinition LEGENDARY_FORBIDDEN_ARROW = new ProjectileDefinition(
        "bicbiome:legendary_warsong_forbidden_arrow", "Legendary Warsong Forbidden Arrow",
        new String[]{"EntityLegendaryWarsongForbiddenArrow"},
        2.0f, ProjectileDefinition.ProjectileEffect.SUMMON_ENTITY, 0, "reddust", true, "bicbiome:tung_boss"
    );

    public static final ProjectileDefinition[] ALL = {
        NORMAL_BULLET, EXPLOSIVE_BULLET,
        BONGIKA_ARROW, WARSONG_BONGIKA_ARROW, OMEGA_BONGIKA_ARROW,
        FIRERAR_ARROW, WARSONG_FIRERAR_ARROW,
        GLASSIUM_ARROW,
        TELEPORIUM_ARROW, WARSONG_TELEPORIUM_ARROW, LEGENDARY_TELEPORIUM_ARROW,
        FORBIDDEN_ARROW, WARSONG_FORBIDDEN_ARROW, LEGENDARY_FORBIDDEN_ARROW
    };
}
