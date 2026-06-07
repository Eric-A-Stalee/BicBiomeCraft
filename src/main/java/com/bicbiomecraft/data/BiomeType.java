package com.bicbiomecraft.data;

/**
 * Behavioral archetypes identified by analyzing the 54 original BiomeGen classes.
 * Each archetype represents a distinct gameplay behavior; cosmetic variation
 * (color, tree type) is handled by ColorScheme and TreePalette parameters.
 *
 * Each enum constant carries its full configuration: climate category, generation
 * weight, zone weight table, hills terrain profile, base tree shape, huge tree
 * chance, tree type weights, and terrain intensity. This eliminates the need for
 * switch statements in implementation code when adding new archetypes.
 *
 * Constructor parameters:
 *   climateCategory   - "warm", "cool", "icy", or "desert"
 *   generationWeight  - base weight for BiomeManager registration
 *   hugeTreeChance    - 1-in-N chance per tree, 0 = disabled
 *   baseTreeId        - TreeDefinition id for archetype-appropriate tree shape
 *   baseProfile       - TerrainProfile for the base (flat) variant
 *   hillsProfile      - TerrainProfile for the hills variant (null = no hills)
 *   zoneWeights       - zone type distribution table (from ZoneWeightTables)
 *   treeTypeWeights   - vanilla tree type distribution (null = single-type only)
 *   terrainIntensity  - scales BicTerrainNoise output (0.3=flat, 1.0=normal, 1.3=dramatic)
 */
public enum BiomeType {
    GRASSLAND      ("cool",   2,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.4f),
    FOREST         ("cool",   3, 15, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.FOREST,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 0.70), new TreeTypeWeight("birch", 0.30) }, 0.6f),
    JUNGLE         ("warm",   4,  0, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.7f),
    MEGA_JUNGLE    ("warm",   4,  5, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.MEGA_JUNGLE,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.7f),
    SWAMP          ("warm",   4,  0, "bicbiome:tung_swamp_tree",    TerrainProfile.SURFACE, TerrainProfile.HILLS_GENTLE,   ZoneWeightTables.SWAMP,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.3f),
    HILLS          ("cool",   2,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.9f),
    MOUNTAIN       ("cool",   2,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 1.3f),
    DESERT_MOUNTAIN("desert", 4,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.DESERT_MOUNTAIN,
                    new TreeTypeWeight[] { new TreeTypeWeight("acacia", 1.0) }, 1.3f),
    GEOMETRIC_PILLAR  ("cool", 2, 0, "bicbiome:tung_pillar_tree",   TerrainProfile.SURFACE, null,                          ZoneWeightTables.GEOMETRIC_PILLAR,
                    null, 0.5f),
    GEOMETRIC_TRIANGLE("cool", 2, 0, "bicbiome:tung_triangle_tree", TerrainProfile.SURFACE, null,                          ZoneWeightTables.GEOMETRIC_TRIANGLE,
                    null, 0.5f),
    DEATH          ("desert", 1,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.DEATH,
                    null, 0.8f),
    ISLAND         ("warm",   3,  0, "bicbiome:tung_tree",          TerrainProfile.ISLAND,  TerrainProfile.HILLS_GENTLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.3f),
    MEADOW         ("cool",   3,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.4f),
    SAVANNA        ("desert", 8,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("acacia", 1.0) }, 0.5f),
    WASTELAND      ("desert",10,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.WASTELAND,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.5f),
    GLACIER        ("icy",    8,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.GLACIER,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.7f),
    RAINFOREST     ("warm",   2, 15, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }, 0.6f),
    ALL_TREES      ("warm",   3,  5, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.ALL_TREES,
                    new TreeTypeWeight[] {
                        new TreeTypeWeight("big_oak", 0.14),
                        new TreeTypeWeight("swamp", 0.14),
                        new TreeTypeWeight("oak", 0.18),
                        new TreeTypeWeight("birch", 0.18),
                        new TreeTypeWeight("spruce", 0.18),
                        new TreeTypeWeight("acacia", 0.18)
                    }, 0.6f),
    WINTER         ("icy",    8,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.WINTER,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }, 0.7f);

    private final String climateCategory;
    private final int generationWeight;
    private final int hugeTreeChance;
    private final String baseTreeId;
    private final TerrainProfile baseProfile;
    private final TerrainProfile hillsProfile;
    private final ZoneWeight[] zoneWeights;
    private final TreeTypeWeight[] treeTypeWeights;
    private final float terrainIntensity;

    BiomeType(String climateCategory, int generationWeight, int hugeTreeChance,
              String baseTreeId, TerrainProfile baseProfile, TerrainProfile hillsProfile,
              ZoneWeight[] zoneWeights, TreeTypeWeight[] treeTypeWeights, float terrainIntensity) {
        this.climateCategory = climateCategory;
        this.generationWeight = generationWeight;
        this.hugeTreeChance = hugeTreeChance;
        this.baseTreeId = baseTreeId;
        this.baseProfile = baseProfile;
        this.hillsProfile = hillsProfile;
        this.zoneWeights = zoneWeights;
        this.treeTypeWeights = treeTypeWeights;
        this.terrainIntensity = terrainIntensity;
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
}
