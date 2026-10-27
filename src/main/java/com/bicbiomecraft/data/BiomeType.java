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
 * Climate parameters (temperature, humidity, continentalness) control where the
 * biome generates in the MultiNoiseBiomeSource parameter space. These are
 * data-driven fields read by BiomeInjectionHook at worldgen time.
 */
public enum BiomeType {
    //                                                                                                                                                          tMin    tMax    hMin    hMax    cMin    cMax
    GRASSLAND      ("cool",   2,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.4f,
                    -0.25f, 0.60f, -1.0f, -0.1f, -0.11f, 0.5f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_PLAINS, PILLAGER_OUTPOST, RUINED_PORTAL_STANDARD)),
    FOREST         ("cool",   3, 105, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.FOREST,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 0.70), new TreeTypeWeight("birch", 0.30) }, 0.6f,
                    -0.22f, 0.55f, -0.1f, 0.25f, 0.03f, 0.7f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, RUINED_PORTAL_STANDARD)),
    JUNGLE         ("warm",   4,  0, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.7f,
                    0.15f, 1.0f, 0.0f, 1.0f, 0.03f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, JUNGLE_TEMPLE, RUINED_PORTAL_JUNGLE)),
    MEGA_JUNGLE    ("warm",   4, 35, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.MEGA_JUNGLE,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.7f,
                    0.15f, 1.0f, 0.3f, 1.0f, 0.1f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, JUNGLE_TEMPLE, RUINED_PORTAL_JUNGLE)),
    SWAMP          ("warm",   4,  0, "bicbiome:tung_swamp_tree",    TerrainProfile.SURFACE, TerrainProfile.HILLS_GENTLE,   ZoneWeightTables.SWAMP,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.3f,
                    -0.15f, 0.55f, 0.1f, 1.0f, -0.11f, 0.3f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, SWAMP_HUT, RUINED_PORTAL_SWAMP)),
    HILLS          ("cool",   2,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.9f,
                    -0.45f, 0.2f, -0.35f, 0.1f, -0.11f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_PLAINS, PILLAGER_OUTPOST, RUINED_PORTAL_MOUNTAIN)),
    MOUNTAIN       ("cool",   2,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 1.3f,
                    -0.45f, 0.2f, -0.35f, 0.1f, 0.1f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, PILLAGER_OUTPOST, RUINED_PORTAL_MOUNTAIN)),
    DESERT_MOUNTAIN("desert", 4,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.DESERT_MOUNTAIN,
                    new TreeTypeWeight[] { new TreeTypeWeight("acacia", 1.0) }, 1.3f,
                    0.55f, 1.0f, -1.0f, -0.15f, -0.11f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, DESERT_PYRAMID, VILLAGE_DESERT, PILLAGER_OUTPOST, RUINED_PORTAL_MOUNTAIN, RUINED_PORTAL_DESERT)),
    GEOMETRIC_PILLAR  ("cool", 7, 0, "bicbiome:tung_pillar_tree",   TerrainProfile.SURFACE, null,                          ZoneWeightTables.GEOMETRIC_PILLAR,
                    null, 0.5f,
                    -0.15f, 0.2f, -0.1f, 0.1f, 0.4f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT)),
    GEOMETRIC_TRIANGLE("cool", 7, 0, "bicbiome:tung_triangle_tree", TerrainProfile.SURFACE, null,                          ZoneWeightTables.GEOMETRIC_TRIANGLE,
                    null, 0.5f,
                    -0.15f, 0.2f, -0.1f, 0.1f, 0.4f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT)),
    DEATH          ("desert", 4,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.DEATH,
                    null, 0.8f,
                    0.55f, 1.0f, -1.0f, -0.35f, 0.4f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT)),
    ISLAND         ("warm",   3,  0, "bicbiome:tung_tree",          TerrainProfile.ISLAND,  TerrainProfile.HILLS_GENTLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.3f,
                    0.2f, 1.0f, -0.1f, 0.3f, -0.25f, 0.05f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, SHIPWRECK_BEACHED, RUINED_PORTAL_STANDARD)),
    MEADOW         ("cool",   3,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.4f,
                    -0.25f, 0.60f, -0.15f, 0.35f, -0.11f, 0.5f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_PLAINS, PILLAGER_OUTPOST, RUINED_PORTAL_STANDARD)),
    SAVANNA        ("desert", 8,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("acacia", 1.0) }, 0.5f,
                    0.2f, 1.0f, -1.0f, -0.1f, -0.11f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, VILLAGE_SAVANNA, PILLAGER_OUTPOST, RUINED_PORTAL_STANDARD)),
    WASTELAND      ("desert",10,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.WASTELAND,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.5f,
                    0.55f, 1.0f, -1.0f, -0.1f, -0.11f, 0.5f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, RUINED_PORTAL_STANDARD)),
    GLACIER        ("icy",    8,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.GLACIER,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.7f,
                    -1.0f, -0.3f, -1.0f, 0.1f, 0.3f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, IGLOO, RUINED_PORTAL_STANDARD)),
    RAINFOREST     ("warm",   2, 105, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.6f,
                    0.15f, 0.60f, 0.3f, 1.0f, -0.11f, 0.3f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, JUNGLE_TEMPLE, RUINED_PORTAL_JUNGLE)),
    ALL_TREES      ("warm",   3, 35, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.ALL_TREES,
                    new TreeTypeWeight[] {
                        new TreeTypeWeight("big_oak", 0.14),
                        new TreeTypeWeight("swamp", 0.14),
                        new TreeTypeWeight("oak", 0.18),
                        new TreeTypeWeight("birch", 0.18),
                        new TreeTypeWeight("spruce", 0.18),
                        new TreeTypeWeight("acacia", 0.18)
                    }, 0.6f,
                    -0.15f, 0.55f, 0.1f, 1.0f, -0.11f, 1.0f,
                    EnumSet.of(STRONGHOLD, MINESHAFT, WOODLAND_MANSION, RUINED_PORTAL_STANDARD)),
    WINTER         ("icy",    8,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.WINTER,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.7f,
                    -0.55f, -0.28f, -0.35f, 0.3f, 0.03f, 1.0f,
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
    private final float temperatureMin;
    private final float temperatureMax;
    private final float humidityMin;
    private final float humidityMax;
    private final float continentalnessMin;
    private final float continentalnessMax;
    private final Set<StructureAffinity> structureAffinities;

    BiomeType(String climateCategory, int generationWeight, int hugeTreeChance,
              String baseTreeId, TerrainProfile baseProfile, TerrainProfile hillsProfile,
              ZoneWeight[] zoneWeights, TreeTypeWeight[] treeTypeWeights, float terrainIntensity,
              float temperatureMin, float temperatureMax,
              float humidityMin, float humidityMax,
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
        this.temperatureMin = temperatureMin;
        this.temperatureMax = temperatureMax;
        this.humidityMin = humidityMin;
        this.humidityMax = humidityMax;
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
    public float terrainIntensity() { return terrainIntensity; }
    public float temperatureMin() { return temperatureMin; }
    public float temperatureMax() { return temperatureMax; }
    public float humidityMin() { return humidityMin; }
    public float humidityMax() { return humidityMax; }
    public float continentalnessMin() { return continentalnessMin; }
    public float continentalnessMax() { return continentalnessMax; }
    public Set<StructureAffinity> structureAffinities() { return structureAffinities; }

    /**
     * The one zone character of an archetype that opts out of per-position zone
     * variation (surface swaps, zone spawns, fire, zone decoration), or null when
     * zones vary. Its weight table must contain only this zone.
     */
    public ZoneType fixedZone() {
        return this == DEATH ? ZoneType.NETHER : null;
    }

    /** Ecology defaults, not climate-placement ranges or permission for every structure. */
    public BiomeClassification classification() {
        switch (this) {
            case GRASSLAND:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.PLAINS);
            case FOREST:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.FOREST);
            case JUNGLE:
            case MEGA_JUNGLE:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.JUNGLE,
                    BiomeTrait.WET, BiomeTrait.DENSE_VEGETATION);
            case SWAMP:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.SWAMP, BiomeTrait.WET);
            case HILLS:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.HILL, BiomeTrait.WET);
            case MOUNTAIN:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.MOUNTAIN,
                    BiomeTrait.FOREST, BiomeTrait.WET);
            case DESERT_MOUNTAIN:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.DESERT,
                    BiomeTrait.MOUNTAIN, BiomeTrait.DRY, BiomeTrait.SPARSE_VEGETATION);
            case GEOMETRIC_PILLAR:
            case GEOMETRIC_TRIANGLE:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.EXOTIC);
            case DEATH:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.DEAD,
                    BiomeTrait.WASTELAND, BiomeTrait.DRY, BiomeTrait.SPARSE_VEGETATION);
            case ISLAND:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.FOREST, BiomeTrait.WET);
            case MEADOW:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.PLAINS, BiomeTrait.WET);
            case SAVANNA:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.SAVANNA,
                    BiomeTrait.DRY, BiomeTrait.SPARSE_VEGETATION);
            case WASTELAND:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.WASTELAND,
                    BiomeTrait.DEAD, BiomeTrait.DRY, BiomeTrait.SPARSE_VEGETATION);
            case GLACIER:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.ICY, BiomeTrait.SNOWY);
            case RAINFOREST:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.JUNGLE, BiomeTrait.WET);
            case ALL_TREES:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.FOREST,
                    BiomeTrait.WET, BiomeTrait.DENSE_VEGETATION);
            case WINTER:
                return BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.FOREST,
                    BiomeTrait.SNOWY, BiomeTrait.WET);
            default:
                throw new IllegalStateException("Unclassified biome archetype: " + this);
        }
    }
}
