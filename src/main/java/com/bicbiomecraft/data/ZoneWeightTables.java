package com.bicbiomecraft.data;

/**
 * Zone weight distribution tables derived from original V7.0 BiomeGen class inventory.
 *
 * Each weight table reflects how many color variants the original author created for
 * that archetype. Archetypes with all 6 active colors get roughly even distribution.
 * Archetypes with only a Tung variant get ~40-45% TUNG with the rest spread
 * across cosmetic and exotic zones — completing the original author's unfinished
 * vision while keeping Tung as the most common encounter.
 *
 * Exotic zone weights (Nether, Glass) were reduced (2026-06-04) so that hellscape
 * and crystalline terrain are rare surprises rather than frequent encounters. The
 * DEATH biome is the dedicated nether experience; GLACIER is the dedicated glass
 * experience. Other archetypes get only trace exotic presence. Freed weight goes
 * to cosmetic zones to increase color diversity.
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
    // Nether: 4%, Glass: 3%
    static final ZoneWeight[] TUNG_DOMINANT = {
        new ZoneWeight(ZoneType.TUNG,              0.43),
        new ZoneWeight(ZoneType.PURPLE,            0.09),
        new ZoneWeight(ZoneType.WHITE,             0.08),
        new ZoneWeight(ZoneType.YELLOW,            0.07),
        new ZoneWeight(ZoneType.BLUE,              0.05),
        new ZoneWeight(ZoneType.GREEN,             0.05),
        new ZoneWeight(ZoneType.ORANGE,            0.04),
        new ZoneWeight(ZoneType.RED,               0.05),
        new ZoneWeight(ZoneType.NETHER,            0.01),
        new ZoneWeight(ZoneType.GLASS,             0.01),
        new ZoneWeight(ZoneType.MUSHROOM,          0.01),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.03),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.03),
    };

    // -------------------------------------------------------------------------
    // FOREST — had 5 color-distinct definitions (WHITE, PURPLE, GREEN, YELLOW, TUNG)
    // -------------------------------------------------------------------------
    // Nether: 4%, Glass: 3%
    static final ZoneWeight[] FOREST = {
        new ZoneWeight(ZoneType.TUNG,              0.40),
        new ZoneWeight(ZoneType.WHITE,             0.09),   // BiomeGenTungSForest
        new ZoneWeight(ZoneType.YELLOW,            0.09),   // BiomeGenSYellowForest
        new ZoneWeight(ZoneType.PURPLE,            0.08),   // BiomeGenTungBTForest
        new ZoneWeight(ZoneType.GREEN,             0.08),   // BiomeGenTungATWoods
        new ZoneWeight(ZoneType.BLUE,              0.05),
        new ZoneWeight(ZoneType.ORANGE,            0.04),
        new ZoneWeight(ZoneType.RED,               0.04),
        new ZoneWeight(ZoneType.NETHER,            0.01),
        new ZoneWeight(ZoneType.GLASS,             0.01),
        new ZoneWeight(ZoneType.MUSHROOM,          0.01),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.03),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),
    };

    // -------------------------------------------------------------------------
    // MEGA_JUNGLE — had ALL 6 active colors + 6 dead-code colors
    // -------------------------------------------------------------------------
    // Designed for full color diversity. Every zone type represented.
    // Nether: 8%, Glass: 6%
    static final ZoneWeight[] MEGA_JUNGLE = {
        new ZoneWeight(ZoneType.TUNG,              0.17),
        new ZoneWeight(ZoneType.PURPLE,            0.13),   // BiomeGenTPurpleJungle
        new ZoneWeight(ZoneType.WHITE,             0.10),   // BiomeGenTWhiteJungle
        new ZoneWeight(ZoneType.YELLOW,            0.10),   // BiomeGenTYellowJungle
        new ZoneWeight(ZoneType.GREEN,             0.08),   // BiomeGenSBigJungle
        new ZoneWeight(ZoneType.BLUE,              0.05),   // dead-code BiomeGenBlueJungle
        new ZoneWeight(ZoneType.ORANGE,            0.05),   // dead-code BiomeGenOrangeJungle
        new ZoneWeight(ZoneType.RED,               0.05),   // dead-code BiomeGenRedJungle
        new ZoneWeight(ZoneType.NETHER,            0.05),   // BiomeGenTNetherJungle
        new ZoneWeight(ZoneType.GLASS,             0.04),   // BiomeGenTGlassJungle
        new ZoneWeight(ZoneType.CRYSTAL,           0.03),
        new ZoneWeight(ZoneType.MUSHROOM,          0.03),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.03),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.04),
    };

    // -------------------------------------------------------------------------
    // GEOMETRIC_PILLAR — had ALL 6 active color variants
    // -------------------------------------------------------------------------
    // Nether: 8%, Glass: 6%
    static final ZoneWeight[] GEOMETRIC_PILLAR = {
        new ZoneWeight(ZoneType.TUNG,              0.24),
        new ZoneWeight(ZoneType.NETHER,            0.07),   // BiomeGenNetherPillar
        new ZoneWeight(ZoneType.GLASS,             0.05),   // BiomeGenGlassPillar
        new ZoneWeight(ZoneType.PURPLE,            0.17),   // BiomeGenPurplePillar
        new ZoneWeight(ZoneType.WHITE,             0.17),   // BiomeGenWhitePillar
        new ZoneWeight(ZoneType.YELLOW,            0.16),   // BiomeGenYellowPillar
        new ZoneWeight(ZoneType.BLUE,              0.03),
        new ZoneWeight(ZoneType.GREEN,             0.03),
        new ZoneWeight(ZoneType.ORANGE,            0.03),
        new ZoneWeight(ZoneType.RED,               0.03),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.01),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.01),
    };

    // -------------------------------------------------------------------------
    // GEOMETRIC_TRIANGLE — had ALL 6 active color variants
    // -------------------------------------------------------------------------
    // Nether: 8%, Glass: 6%
    static final ZoneWeight[] GEOMETRIC_TRIANGLE = {
        new ZoneWeight(ZoneType.TUNG,              0.24),
        new ZoneWeight(ZoneType.NETHER,            0.07),   // BiomeGenNetherTriangle
        new ZoneWeight(ZoneType.GLASS,             0.05),   // BiomeGenGlassTriangle
        new ZoneWeight(ZoneType.PURPLE,            0.17),   // BiomeGenPurpleTriangle
        new ZoneWeight(ZoneType.WHITE,             0.17),   // BiomeGenWhiteTriangle
        new ZoneWeight(ZoneType.YELLOW,            0.16),   // BiomeGenYellowTriangle
        new ZoneWeight(ZoneType.BLUE,              0.03),
        new ZoneWeight(ZoneType.GREEN,             0.03),
        new ZoneWeight(ZoneType.ORANGE,            0.03),
        new ZoneWeight(ZoneType.RED,               0.03),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.01),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.01),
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
        new ZoneWeight(ZoneType.TUNG,              0.33),
        new ZoneWeight(ZoneType.WHITE,             0.27),
        new ZoneWeight(ZoneType.CRYSTAL,           0.09),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.07),
        new ZoneWeight(ZoneType.PURPLE,            0.07),
        new ZoneWeight(ZoneType.BLUE,              0.06),
        new ZoneWeight(ZoneType.GREEN,             0.03),
        new ZoneWeight(ZoneType.YELLOW,            0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),
        new ZoneWeight(ZoneType.ORANGE,            0.02),
        new ZoneWeight(ZoneType.RED,               0.01),
    };

    // -------------------------------------------------------------------------
    // SWAMP — mushroom-friendly, GREEN definition exists
    // -------------------------------------------------------------------------
    // Nether: 3%, Glass: 1%
    static final ZoneWeight[] SWAMP = {
        new ZoneWeight(ZoneType.TUNG,              0.44),
        new ZoneWeight(ZoneType.MUSHROOM,          0.14),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.09),
        new ZoneWeight(ZoneType.GREEN,             0.08),   // BiomeGenTungGSwamp
        new ZoneWeight(ZoneType.PURPLE,            0.07),
        new ZoneWeight(ZoneType.YELLOW,            0.05),
        new ZoneWeight(ZoneType.WHITE,             0.04),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.02),
        new ZoneWeight(ZoneType.NETHER,            0.01),
        new ZoneWeight(ZoneType.BLUE,              0.02),
        new ZoneWeight(ZoneType.ORANGE,            0.02),
        new ZoneWeight(ZoneType.RED,               0.01),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.01),
    };

    // -------------------------------------------------------------------------
    // WASTELAND — desolate, yellow/warm dominant
    // -------------------------------------------------------------------------
    // Nether: 8%, Glass: 0% (no glass in wastelands)
    static final ZoneWeight[] WASTELAND = {
        new ZoneWeight(ZoneType.TUNG,              0.40),
        new ZoneWeight(ZoneType.YELLOW,            0.27),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.06),
        new ZoneWeight(ZoneType.ORANGE,            0.06),
        new ZoneWeight(ZoneType.RED,               0.06),
        new ZoneWeight(ZoneType.NETHER,            0.03),
        new ZoneWeight(ZoneType.PURPLE,            0.04),
        new ZoneWeight(ZoneType.WHITE,             0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),
        new ZoneWeight(ZoneType.GREEN,             0.02),
        new ZoneWeight(ZoneType.BLUE,              0.01),
    };

    // -------------------------------------------------------------------------
    // ALL_TREES — most diverse biome, every zone roughly equal
    // -------------------------------------------------------------------------
    // Nether: 7%, Glass: 6%
    static final ZoneWeight[] ALL_TREES = {
        new ZoneWeight(ZoneType.TUNG,              0.13),
        new ZoneWeight(ZoneType.PURPLE,            0.11),
        new ZoneWeight(ZoneType.WHITE,             0.10),
        new ZoneWeight(ZoneType.YELLOW,            0.09),
        new ZoneWeight(ZoneType.BLUE,              0.05),
        new ZoneWeight(ZoneType.GREEN,             0.05),
        new ZoneWeight(ZoneType.ORANGE,            0.05),
        new ZoneWeight(ZoneType.RED,               0.05),
        new ZoneWeight(ZoneType.NETHER,            0.04),
        new ZoneWeight(ZoneType.GLASS,             0.04),
        new ZoneWeight(ZoneType.CRYSTAL,           0.07),
        new ZoneWeight(ZoneType.MUSHROOM,          0.07),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.03),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.04),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.06),
    };

    // -------------------------------------------------------------------------
    // DESERT_MOUNTAIN — chromatic, warm-biased
    // -------------------------------------------------------------------------
    // Nether: 9%, Glass: 5%
    static final ZoneWeight[] DESERT_MOUNTAIN = {
        new ZoneWeight(ZoneType.TUNG,              0.13),
        new ZoneWeight(ZoneType.YELLOW,            0.23),
        new ZoneWeight(ZoneType.ORANGE,            0.10),
        new ZoneWeight(ZoneType.RED,               0.06),
        new ZoneWeight(ZoneType.PURPLE,            0.12),
        new ZoneWeight(ZoneType.WHITE,             0.12),
        new ZoneWeight(ZoneType.BLUE,              0.03),
        new ZoneWeight(ZoneType.GREEN,             0.03),
        new ZoneWeight(ZoneType.NETHER,            0.05),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.04),
        new ZoneWeight(ZoneType.GLASS,             0.03),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.02),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),
    };
}
