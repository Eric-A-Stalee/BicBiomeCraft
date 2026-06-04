package com.bicbiomecraft.data;

/**
 * Zone weight distribution tables derived from original V7.0 BiomeGen class inventory.
 *
 * Each weight table reflects how many color variants the original author created for
 * that archetype. Archetypes with all 6 active colors get roughly even distribution.
 * Archetypes with only a Tung variant get ~50% TUNG with the rest spread across
 * cosmetic and exotic zones — completing the original author's unfinished vision
 * while keeping Tung as the most common encounter.
 *
 * Weights must sum to 1.0 for each table. These constants are referenced by BiomeType
 * enum constructors and must be in a separate class because Java enums cannot have
 * static fields referenced by enum constant constructors.
 */
final class ZoneWeightTables {

    private ZoneWeightTables() {}

    // -------------------------------------------------------------------------
    // TUNG_DOMINANT — shared by archetypes that had ONLY a Tung variant
    // -------------------------------------------------------------------------
    // Used by: GRASSLAND, JUNGLE, HILLS, MOUNTAIN, ISLAND, MEADOW, SAVANNA, RAINFOREST
    static final ZoneWeight[] TUNG_DOMINANT = {
        new ZoneWeight(ZoneType.TUNG,              0.50),
        new ZoneWeight(ZoneType.PURPLE,            0.06),
        new ZoneWeight(ZoneType.WHITE,             0.06),
        new ZoneWeight(ZoneType.YELLOW,            0.05),
        new ZoneWeight(ZoneType.BLUE,              0.03),
        new ZoneWeight(ZoneType.GREEN,             0.04),
        new ZoneWeight(ZoneType.ORANGE,            0.03),
        new ZoneWeight(ZoneType.RED,               0.03),
        new ZoneWeight(ZoneType.NETHER,            0.02),
        new ZoneWeight(ZoneType.GLASS,             0.01),
        new ZoneWeight(ZoneType.MUSHROOM,          0.01),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.06),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.04),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.03),
    };

    // -------------------------------------------------------------------------
    // FOREST — had 5 color-distinct definitions (WHITE, PURPLE, GREEN, YELLOW, TUNG)
    // -------------------------------------------------------------------------
    static final ZoneWeight[] FOREST = {
        new ZoneWeight(ZoneType.TUNG,              0.45),
        new ZoneWeight(ZoneType.WHITE,             0.07),   // BiomeGenTungSForest
        new ZoneWeight(ZoneType.YELLOW,            0.07),   // BiomeGenSYellowForest
        new ZoneWeight(ZoneType.PURPLE,            0.07),   // BiomeGenTungBTForest
        new ZoneWeight(ZoneType.GREEN,             0.06),   // BiomeGenTungATWoods
        new ZoneWeight(ZoneType.BLUE,              0.03),
        new ZoneWeight(ZoneType.ORANGE,            0.03),
        new ZoneWeight(ZoneType.RED,               0.03),
        new ZoneWeight(ZoneType.NETHER,            0.02),
        new ZoneWeight(ZoneType.GLASS,             0.01),
        new ZoneWeight(ZoneType.MUSHROOM,          0.01),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.06),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.04),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),
    };

    // -------------------------------------------------------------------------
    // MEGA_JUNGLE — had ALL 6 active colors + 6 dead-code colors
    // -------------------------------------------------------------------------
    // Designed for full color diversity. Every zone type represented.
    static final ZoneWeight[] MEGA_JUNGLE = {
        new ZoneWeight(ZoneType.TUNG,              0.12),
        new ZoneWeight(ZoneType.PURPLE,            0.09),   // BiomeGenTPurpleJungle
        new ZoneWeight(ZoneType.WHITE,             0.08),   // BiomeGenTWhiteJungle
        new ZoneWeight(ZoneType.YELLOW,            0.08),   // BiomeGenTYellowJungle
        new ZoneWeight(ZoneType.GREEN,             0.06),   // BiomeGenSBigJungle
        new ZoneWeight(ZoneType.BLUE,              0.05),   // dead-code BiomeGenBlueJungle
        new ZoneWeight(ZoneType.ORANGE,            0.05),   // dead-code BiomeGenOrangeJungle
        new ZoneWeight(ZoneType.RED,               0.05),   // dead-code BiomeGenRedJungle
        new ZoneWeight(ZoneType.NETHER,            0.10),   // BiomeGenTNetherJungle
        new ZoneWeight(ZoneType.GLASS,             0.08),   // BiomeGenTGlassJungle
        new ZoneWeight(ZoneType.CRYSTAL,           0.03),
        new ZoneWeight(ZoneType.MUSHROOM,          0.03),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.06),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.05),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.04),
    };

    // -------------------------------------------------------------------------
    // GEOMETRIC_PILLAR — had ALL 6 active color variants
    // -------------------------------------------------------------------------
    static final ZoneWeight[] GEOMETRIC_PILLAR = {
        new ZoneWeight(ZoneType.TUNG,              0.18),
        new ZoneWeight(ZoneType.NETHER,            0.14),   // BiomeGenNetherPillar
        new ZoneWeight(ZoneType.GLASS,             0.13),   // BiomeGenGlassPillar
        new ZoneWeight(ZoneType.PURPLE,            0.13),   // BiomeGenPurplePillar
        new ZoneWeight(ZoneType.WHITE,             0.13),   // BiomeGenWhitePillar
        new ZoneWeight(ZoneType.YELLOW,            0.13),   // BiomeGenYellowPillar
        new ZoneWeight(ZoneType.BLUE,              0.03),
        new ZoneWeight(ZoneType.GREEN,             0.03),
        new ZoneWeight(ZoneType.ORANGE,            0.03),
        new ZoneWeight(ZoneType.RED,               0.03),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.02),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
    };

    // -------------------------------------------------------------------------
    // GEOMETRIC_TRIANGLE — had ALL 6 active color variants
    // -------------------------------------------------------------------------
    static final ZoneWeight[] GEOMETRIC_TRIANGLE = {
        new ZoneWeight(ZoneType.TUNG,              0.18),
        new ZoneWeight(ZoneType.NETHER,            0.14),   // BiomeGenNetherTriangle
        new ZoneWeight(ZoneType.GLASS,             0.13),   // BiomeGenGlassTriangle
        new ZoneWeight(ZoneType.PURPLE,            0.13),   // BiomeGenPurpleTriangle
        new ZoneWeight(ZoneType.WHITE,             0.13),   // BiomeGenWhiteTriangle
        new ZoneWeight(ZoneType.YELLOW,            0.13),   // BiomeGenYellowTriangle
        new ZoneWeight(ZoneType.BLUE,              0.03),
        new ZoneWeight(ZoneType.GREEN,             0.03),
        new ZoneWeight(ZoneType.ORANGE,            0.03),
        new ZoneWeight(ZoneType.RED,               0.03),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.02),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
    };

    // -------------------------------------------------------------------------
    // DEATH — ONLY BiomeGenTungDeath, nether surface. This IS a nether biome.
    // -------------------------------------------------------------------------
    static final ZoneWeight[] DEATH = {
        new ZoneWeight(ZoneType.NETHER, 1.0),
    };

    // -------------------------------------------------------------------------
    // GLACIER — glass surface is core identity, cold-themed
    // -------------------------------------------------------------------------
    static final ZoneWeight[] GLACIER = {
        new ZoneWeight(ZoneType.GLASS,             0.35),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.18),
        new ZoneWeight(ZoneType.CRYSTAL,           0.12),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.08),
        new ZoneWeight(ZoneType.WHITE,             0.08),
        new ZoneWeight(ZoneType.BLUE,              0.05),
        new ZoneWeight(ZoneType.TUNG,              0.06),
        new ZoneWeight(ZoneType.PURPLE,            0.04),
        new ZoneWeight(ZoneType.GREEN,             0.02),
        new ZoneWeight(ZoneType.YELLOW,            0.01),
        new ZoneWeight(ZoneType.ORANGE,            0.01),
    };

    // -------------------------------------------------------------------------
    // WINTER — snowy/white dominated, tung grass surface
    // -------------------------------------------------------------------------
    static final ZoneWeight[] WINTER = {
        new ZoneWeight(ZoneType.TUNG,              0.40),
        new ZoneWeight(ZoneType.WHITE,             0.25),
        new ZoneWeight(ZoneType.CRYSTAL,           0.08),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.06),
        new ZoneWeight(ZoneType.PURPLE,            0.06),
        new ZoneWeight(ZoneType.BLUE,              0.05),
        new ZoneWeight(ZoneType.GREEN,             0.03),
        new ZoneWeight(ZoneType.YELLOW,            0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),
        new ZoneWeight(ZoneType.ORANGE,            0.01),
        new ZoneWeight(ZoneType.RED,               0.01),
    };

    // -------------------------------------------------------------------------
    // SWAMP — mushroom-friendly, GREEN definition exists
    // -------------------------------------------------------------------------
    static final ZoneWeight[] SWAMP = {
        new ZoneWeight(ZoneType.TUNG,              0.50),
        new ZoneWeight(ZoneType.MUSHROOM,          0.12),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.08),
        new ZoneWeight(ZoneType.GREEN,             0.06),   // BiomeGenTungGSwamp
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.05),
        new ZoneWeight(ZoneType.PURPLE,            0.05),
        new ZoneWeight(ZoneType.YELLOW,            0.04),
        new ZoneWeight(ZoneType.NETHER,            0.03),
        new ZoneWeight(ZoneType.WHITE,             0.03),
        new ZoneWeight(ZoneType.BLUE,              0.01),
        new ZoneWeight(ZoneType.ORANGE,            0.01),
        new ZoneWeight(ZoneType.RED,               0.01),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.01),
    };

    // -------------------------------------------------------------------------
    // WASTELAND — desolate, yellow/warm dominant
    // -------------------------------------------------------------------------
    static final ZoneWeight[] WASTELAND = {
        new ZoneWeight(ZoneType.TUNG,              0.45),
        new ZoneWeight(ZoneType.YELLOW,            0.22),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.10),
        new ZoneWeight(ZoneType.NETHER,            0.06),
        new ZoneWeight(ZoneType.ORANGE,            0.04),
        new ZoneWeight(ZoneType.RED,               0.04),
        new ZoneWeight(ZoneType.PURPLE,            0.03),
        new ZoneWeight(ZoneType.WHITE,             0.02),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),
        new ZoneWeight(ZoneType.GREEN,             0.01),
        new ZoneWeight(ZoneType.BLUE,              0.01),
    };

    // -------------------------------------------------------------------------
    // ALL_TREES — most diverse biome, every zone roughly equal
    // -------------------------------------------------------------------------
    static final ZoneWeight[] ALL_TREES = {
        new ZoneWeight(ZoneType.TUNG,              0.08),
        new ZoneWeight(ZoneType.PURPLE,            0.08),
        new ZoneWeight(ZoneType.WHITE,             0.08),
        new ZoneWeight(ZoneType.YELLOW,            0.08),
        new ZoneWeight(ZoneType.BLUE,              0.05),
        new ZoneWeight(ZoneType.GREEN,             0.05),
        new ZoneWeight(ZoneType.ORANGE,            0.05),
        new ZoneWeight(ZoneType.RED,               0.05),
        new ZoneWeight(ZoneType.NETHER,            0.08),
        new ZoneWeight(ZoneType.GLASS,             0.08),
        new ZoneWeight(ZoneType.CRYSTAL,           0.05),
        new ZoneWeight(ZoneType.MUSHROOM,          0.05),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.06),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.06),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.04),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.06),
    };

    // -------------------------------------------------------------------------
    // DESERT_MOUNTAIN — chromatic, warm-biased
    // -------------------------------------------------------------------------
    static final ZoneWeight[] DESERT_MOUNTAIN = {
        new ZoneWeight(ZoneType.TUNG,              0.08),
        new ZoneWeight(ZoneType.YELLOW,            0.18),
        new ZoneWeight(ZoneType.ORANGE,            0.08),
        new ZoneWeight(ZoneType.RED,               0.06),
        new ZoneWeight(ZoneType.PURPLE,            0.10),
        new ZoneWeight(ZoneType.WHITE,             0.10),
        new ZoneWeight(ZoneType.BLUE,              0.03),
        new ZoneWeight(ZoneType.GREEN,             0.03),
        new ZoneWeight(ZoneType.NETHER,            0.12),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.08),
        new ZoneWeight(ZoneType.GLASS,             0.06),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.04),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.02),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),
    };
}
