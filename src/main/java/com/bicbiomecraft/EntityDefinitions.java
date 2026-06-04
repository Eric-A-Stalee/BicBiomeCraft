package com.bicbiomecraft.data;

/**
 * All mob entities consolidated from the original mod's individual entity classes.
 *
 * Original pattern: Each mob was a separate Entity class — EntityTungMonster, EntityTungSoulEater,
 * EntityWonderer, EntityNinja, EntityTung (boss), EntityGiantNinja.
 * Turrets are in TurretDefinitions. Projectiles are in ProjectileDefinitions.
 *
 * Values extracted from: Entity*.java (V7.0 decompile)
 */
public final class EntityDefinitions {

    private EntityDefinitions() {}

    // === Hostile Mobs ===

    // Consolidated from: EntityTungMonster.java — flying hostile, burns in sunlight
    public static final EntityDefinition TUNG_MONSTER = new EntityDefinition(
        "bicbiome:tung_monster", "Tung Monster",
        new String[]{"EntityTungMonster", "EntityEvilMob (base class)"},
        EntityDefinition.EntityCategory.HOSTILE,
        50, 6, 1.0f,
        "/TungMonster.png",
        new String[]{"bicbiome:tung_chops", "minecraft:arrow"},
        new String[]{"bicbiome:tung_sword", "bicbiome:tung_helmet", "bicbiome:tung_chestplate", "bicbiome:tung_leggings"},
        "bicbiome:tung_sword",
        true, true,
        "mob.ghast.moan", "mob.ghast.scream", "mob.zombiedeath"
    );

    // Consolidated from: EntityTungSoulEater.java — flying hostile, shoots ghast-style fireballs
    public static final EntityDefinition TUNG_SOUL_EATER = new EntityDefinition(
        "bicbiome:tung_soul_eater", "Tung Soul Eater",
        new String[]{"EntityTungSoulEater", "EntityEvilMob (base class)"},
        EntityDefinition.EntityCategory.HOSTILE,
        50, 10, 0.8f,
        "/TungSoulEater.png",
        new String[]{"bicbiome:tung_chops", "minecraft:arrow"},
        new String[]{"minecraft:arrow", "bicbiome:tung_chops"},
        "minecraft:fire",
        true, true,
        "mob.ghast.moan", "mob.ghast.scream", "mob.zombiedeath"
    );

    // Consolidated from: EntityWonderer.java — appears passive but targets players (7-21 dmg!)
    public static final EntityDefinition WONDERER = new EntityDefinition(
        "bicbiome:wonderer", "Wonderer",
        new String[]{"EntityWonderer"},
        EntityDefinition.EntityCategory.HOSTILE,
        20, 21, 0.22f,
        "/Wonderer.png",
        new String[]{"minecraft:iron_ingot", "minecraft:red_flower"},
        new String[]{},
        "minecraft:iron_ingot",
        true, false,
        null, "mob.zombiehurt", "mob.irongolem.death"
    );

    // === Friendly Mobs ===

    // Consolidated from: EntityNinja.java — targets hostile mobs, tempted by NinjaEmblem
    public static final EntityDefinition NINJA = new EntityDefinition(
        "bicbiome:ninja", "Ninja",
        new String[]{"EntityNinja", "EntityGoodMob (base class)"},
        EntityDefinition.EntityCategory.FRIENDLY,
        50, 8, 1.0f,
        "/Ninja.png",
        new String[]{"bicbiome:tung_chops", "minecraft:arrow"},
        new String[]{"bicbiome:tung_sword", "bicbiome:tung_helmet", "bicbiome:tung_chestplate", "bicbiome:tung_leggings"},
        "bicbiome:tung_sword",
        true, false,
        "mob.ghast.moan", "mob.ghast.scream", "mob.zombiedeath"
    );

    // Consolidated from: EntityGiantNinja.java — 6x scale Ninja, identical stats
    public static final EntityDefinition GIANT_NINJA = new EntityDefinition(
        "bicbiome:giant_ninja", "Giant Ninja",
        new String[]{"EntityGiantNinja", "EntityGoodMob (base class)"},
        EntityDefinition.EntityCategory.FRIENDLY,
        50, 8, 1.0f,
        "/Ninja.png",
        new String[]{"bicbiome:tung_chops", "minecraft:arrow"},
        new String[]{"bicbiome:tung_sword", "bicbiome:tung_helmet", "bicbiome:tung_chestplate", "bicbiome:tung_leggings"},
        "bicbiome:tung_sword",
        true, false,
        "mob.ghast.moan", "mob.ghast.scream", "mob.zombiedeath"
    );

    // === Boss ===

    // Consolidated from: EntityTung.java — 5000 HP flying boss, fires custom TungFireball
    public static final EntityDefinition TUNG_BOSS = new EntityDefinition(
        "bicbiome:tung_boss", "Tung",
        new String[]{"EntityTung"},
        EntityDefinition.EntityCategory.BOSS,
        5000, 10, 0.8f,
        "/TungEvil.png",
        new String[]{"bicbiome:tung_chops", "minecraft:arrow"},
        new String[]{"bicbiome:tung_sword", "bicbiome:tung_ingot", "minecraft:diamond"},
        "bicbiome:penium_portal",
        true, true,
        "mob.ghast.moan", "mob.ghast.scream", "mob.zombiedeath"
    );

    public static final EntityDefinition[] ALL = {
        TUNG_MONSTER, TUNG_SOUL_EATER, WONDERER,
        NINJA, GIANT_NINJA,
        TUNG_BOSS
    };
}
