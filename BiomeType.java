package com.bicbiomecraft.data;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import static com.bicbiomecraft.data.StructureAffinity.*;

/**
 * Behavioral archetypes identified by analyzing the 54 original BiomeGen classes.
 * Each archetype represents a distinct gameplay behavior; cosmetic variation
 * (color, tree type) is handled by ColorScheme and TreePalette parameters.
 *
 * Each enum constant carries its full configuration: climate category, generation
 * weight, zone weight table, hills terrain profile, base tree shape, huge tree
 * chance, tree type weights, terrain intensity, continentalness, and structure affinity.
 *
 * Structure affinity defines which vanilla structures can generate in biomes of
 * this archetype. The implementation layer uses this to produce version-appropriate
 * tag files or runtime registrations. STRONGHOLD and MINESHAFT are present on every
 * archetype (game-critical); other structures are assigned by thematic fit.
 */
public enum BiomeType {
    //                                                                                                                                                          contMin contMax
    GRASSLAND      ("cool",   2,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.4f, -0.11f, 0.5f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_PLAINS, PILLAGER_OUTPOST, RUINED_PORTAL_STANDARD)),
    FOREST         ("cool",   3, 105, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.FOREST,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 0.70), new TreeTypeWeight("birch", 0.30) }, 0.6f, 0.03f, 0.7f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, RUINED_PORTAL_STANDARD)),
    JUNGLE         ("warm",   4,  0, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.7f, 0.03f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, JUNGLE_TEMPLE, RUINED_PORTAL_JUNGLE)),
    MEGA_JUNGLE    ("warm",   4, 35, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.MEGA_JUNGLE,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.7f, 0.1f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, JUNGLE_TEMPLE, RUINED_PORTAL_JUNGLE)),
    SWAMP          ("warm",   4,  0, "bicbiome:tung_swamp_tree",    TerrainProfile.SURFACE, TerrainProfile.HILLS_GENTLE,   ZoneWeightTables.SWAMP,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.3f, -0.11f, 0.3f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, SWAMP_HUT, RUINED_PORTAL_SWAMP)),
    HILLS          ("cool",   2,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.9f, -0.11f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_PLAINS, PILLAGER_OUTPOST, RUINED_PORTAL_MOUNTAIN)),
    MOUNTAIN       ("cool",   2,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 1.3f, 0.1f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, PILLAGER_OUTPOST, RUINED_PORTAL_MOUNTAIN)),
    DESERT_MOUNTAIN("desert", 4,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.DESERT_MOUNTAIN,
                    new TreeTypeWeight[] { new TreeTypeWeight("acacia", 1.0) }, 1.3f, -0.11f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, DESERT_PYRAMID, VILLAGE_DESERT, PILLAGER_OUTPOST, RUINED_PORTAL_MOUNTAIN, RUINED_PORTAL_DESERT)),
    GEOMETRIC_PILLAR  ("cool", 7, 0, "bicbiome:tung_pillar_tree",   TerrainProfile.SURFACE, null,                          ZoneWeightTables.GEOMETRIC_PILLAR,
                    null, 0.5f, 0.4f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT)),
    GEOMETRIC_TRIANGLE("cool", 7, 0, "bicbiome:tung_triangle_tree", TerrainProfile.SURFACE, null,                          ZoneWeightTables.GEOMETRIC_TRIANGLE,
                    null, 0.5f, 0.4f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT)),
    DEATH          ("desert", 4,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.DEATH,
                    null, 0.8f, 0.4f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT)),
    ISLAND         ("warm",   3,  0, "bicbiome:tung_tree",          TerrainProfile.ISLAND,  TerrainProfile.HILLS_GENTLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.3f, -0.25f, 0.05f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, SHIPWRECK_BEACHED, RUINED_PORTAL_STANDARD)),
    MEADOW         ("cool",   3,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.4f, -0.11f, 0.5f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_PLAINS, PILLAGER_OUTPOST, RUINED_PORTAL_STANDARD)),
    SAVANNA        ("desert", 8,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("acacia", 1.0) }, 0.5f, -0.11f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_SAVANNA, PILLAGER_OUTPOST, RUINED_PORTAL_STANDARD)),
    WASTELAND      ("desert",10,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.WASTELAND,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.5f, -0.11f, 0.5f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, RUINED_PORTAL_STANDARD)),
    GLACIER        ("icy",    8,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.GLACIER,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.7f, 0.2f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, IGLOO, RUINED_PORTAL_STANDARD)),
    RAINFOREST     ("warm",   2, 105, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.6f, -0.11f, 0.3f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, JUNGLE_TEMPLE, RUINED_PORTAL_JUNGLE)),
    ALL_TREES      ("warm",   3, 35, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.ALL_TREES,
                    new TreeTypeWeight[] {
                        new TreeTypeWeight("big_oak", 0.14),
                        new TreeTypeWeight("swamp", 0.14),
                        new TreeTypeWeight("oak", 0.18),
                        new TreeTypeWeight("birch", 0.18),
                        new TreeTypeWeight("spruce", 0.18),
                        new TreeTypeWeight("acacia", 0.18)
                    }, 0.6f, -0.11f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, WOODLAND_MANSION, RUINED_PORTAL_STANDARD)),
    WINTER         ("icy",    8,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.WINTER,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.7f, 0.03f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_SNOWY, PILLAGER_OUTPOST, IGLOO, RUINED_PORTAL_STANDARD));

    private final String climateCategory;
    private final int generationWeight;
    private final int hugeTreeChance;
    private final String baseTreeId;
    private final TerrainProfile baseProfile;
    private final TerrainProfile hillsProfile;
    private final ZoneWeight[] zoneWeights;
    private final TreeTypeWeight[] treeTypeWeights;
    private final float terrainIntensity;
    private final float continentalnessMin;
    private final float continentalnessMax;
    private final Set<StructureAffinity> structureAffinities;

    BiomeType(String climateCategory, int generationWeight, int hugeTreeChance,
              String baseTreeId, TerrainProfile baseProfile, TerrainProfile hillsProfile,
              ZoneWeight[] zoneWeights, TreeTypeWeight[] treeTypeWeights, float terrainIntensity,
              float continentalnessMin, float continentalnessMax,
              EnumSet<StructureAffinity> structureAffinities) {
        this.climateCategory = climateCategory;
        this.generationWeight = generationWeight;
        this.hugeTreeChance = hugeTreeChance;
        this.baseTreeId = baseTreeId;
        this.baseProfile = baseProfile;
        this.hillsProfile = hillsProfile;
        this.zoneWeights = zoneWeights;
        this.treeTypeWeights = treeTypeWeights;
        this.terrainIntensity = terrainIntensity;
        this.continentalnessMin = continentalnessMin;
        this.continentalnessMax = continentalnessMax;
        this.structureAffinities = Collections.unmodifiableSet(structureAffinities);
    }

    public String climateCategory() { return climateCategory; }
    public int generationWeight() { return generationWeight; }
    public int hugeTreeChance() { return hugeTreeChance; }
    public String baseTreeId() { return baseTreeId; }
    public TerrainProfile baseProfile() { return baseProfile; }
    public TerrainProfile hillsProfile() { return hillsProfile; }
    public ZoneWeight[] zoneWeights() { return zoneWeights; }
    public TreeTypeWeight[] treeTypeWeights() { return treeTypeWeights; }

    /** Scales BicTerrainNoise output for this archetype. 0.3=mostly flat, 1.0=normal, 1.3=dramatic peaks. */
    public float terrainIntensity() { return terrainIntensity; }

    public float continentalnessMin() { return continentalnessMin; }
    public float continentalnessMax() { return continentalnessMax; }

    /** Which vanilla structures can generate in biomes of this archetype. */
    public Set<StructureAffinity> structureAffinities() { return structureAffinities; }
}
