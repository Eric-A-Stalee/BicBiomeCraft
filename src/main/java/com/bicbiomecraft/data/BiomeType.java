package com.bicbiomecraft.data;

/**
 * Behavioral archetypes identified by analyzing the 54 original BiomeGen classes.
 * Each archetype represents a distinct gameplay behavior; cosmetic variation
 * (color, tree type) is handled by ColorScheme and TreePalette parameters.
 *
 * Each enum constant carries its full configuration: climate category, generation
 * weight, zone weight table, hills terrain profile, base tree shape, huge tree
 * chance, and tree type weights. This eliminates the need for switch statements
 * in implementation code when adding new archetypes.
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
 */
public enum BiomeType {
    GRASSLAND      ("cool",   2,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }),
    FOREST         ("cool",   3, 15, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.FOREST,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 0.70), new TreeTypeWeight("birch", 0.30) }),
    JUNGLE         ("warm",   4,  0, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }),
    MEGA_JUNGLE    ("warm",   4,  5, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.MEGA_JUNGLE,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }),
    SWAMP          ("warm",   4,  0, "bicbiome:tung_swamp_tree",    TerrainProfile.SURFACE, TerrainProfile.HILLS_GENTLE,   ZoneWeightTables.SWAMP,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }),
    HILLS          ("cool",   2,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }),
    MOUNTAIN       ("cool",   2,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }),
    DESERT_MOUNTAIN("desert", 4,  0, "bicbiome:tung_alpine_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.DESERT_MOUNTAIN,
                    new TreeTypeWeight[] { new TreeTypeWeight("acacia", 1.0) }),
    GEOMETRIC_PILLAR  ("cool", 2, 0, "bicbiome:tung_pillar_tree",   TerrainProfile.SURFACE, null,                          ZoneWeightTables.GEOMETRIC_PILLAR,
                    null),
    GEOMETRIC_TRIANGLE("cool", 2, 0, "bicbiome:tung_triangle_tree", TerrainProfile.SURFACE, null,                          ZoneWeightTables.GEOMETRIC_TRIANGLE,
                    null),
    DEATH          ("desert", 1,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_DRAMATIC, ZoneWeightTables.DEATH,
                    null),
    ISLAND         ("warm",   3,  0, "bicbiome:tung_tree",          TerrainProfile.ISLAND,  TerrainProfile.HILLS_GENTLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }),
    MEADOW         ("cool",   3,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }),
    SAVANNA        ("desert", 8,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("acacia", 1.0) }),
    WASTELAND      ("desert",10,  0, "bicbiome:tung_sparse_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.WASTELAND,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }),
    GLACIER        ("icy",    8,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.GLACIER,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) }),
    RAINFOREST     ("warm",   2, 15, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.TUNG_DOMINANT,
                    new TreeTypeWeight[] { new TreeTypeWeight("oak", 1.0) }),
    ALL_TREES      ("warm",   3,  5, "bicbiome:tung_jungle_tree",   TerrainProfile.SURFACE, TerrainProfile.HILLS_JUNGLE,   ZoneWeightTables.ALL_TREES,
                    new TreeTypeWeight[] {
                        new TreeTypeWeight("big_oak", 0.14),
                        new TreeTypeWeight("swamp", 0.14),
                        new TreeTypeWeight("oak", 0.18),
                        new TreeTypeWeight("birch", 0.18),
                        new TreeTypeWeight("spruce", 0.18),
                        new TreeTypeWeight("acacia", 0.18)
                    }),
    WINTER         ("icy",    8,  0, "bicbiome:tung_tree",          TerrainProfile.SURFACE, TerrainProfile.HILLS_MODERATE, ZoneWeightTables.WINTER,
                    new TreeTypeWeight[] { new TreeTypeWeight("spruce", 0.67), new TreeTypeWeight("oak", 0.33) });

    private final String climateCategory;
    private final int generationWeight;
    private final int hugeTreeChance;
    private final String baseTreeId;
    private final TerrainProfile baseProfile;
    private final TerrainProfile hillsProfile;
    private final ZoneWeight[] zoneWeights;
    private final TreeTypeWeight[] treeTypeWeights;

    BiomeType(String climateCategory, int generationWeight, int hugeTreeChance,
              String baseTreeId, TerrainProfile baseProfile, TerrainProfile hillsProfile,
              ZoneWeight[] zoneWeights, TreeTypeWeight[] treeTypeWeights) {
        this.climateCategory = climateCategory;
        this.generationWeight = generationWeight;
        this.hugeTreeChance = hugeTreeChance;
        this.baseTreeId = baseTreeId;
        this.baseProfile = baseProfile;
        this.hillsProfile = hillsProfile;
        this.zoneWeights = zoneWeights;
        this.treeTypeWeights = treeTypeWeights;
    }

    /** Climate category: "warm", "cool", "icy", or "desert". */
    public String climateCategory() { return climateCategory; }

    /** Base generation weight for BiomeManager registration. */
    public int generationWeight() { return generationWeight; }

    /** 1-in-N chance for huge tree variant per tree placed. 0 = no huge trees. */
    public int hugeTreeChance() { return hugeTreeChance; }

    /** TreeDefinition id for the archetype's base tree shape. */
    public String baseTreeId() { return baseTreeId; }

    /** TerrainProfile for the base (flat) variant. Usually SURFACE; ISLAND uses a lower baseHeight. */
    public TerrainProfile baseProfile() { return baseProfile; }

    /** TerrainProfile for the hills variant, or null if no hills variant. */
    public TerrainProfile hillsProfile() { return hillsProfile; }

    /** Zone type distribution weights for this archetype. */
    public ZoneWeight[] zoneWeights() { return zoneWeights; }

    /**
     * Weighted list of vanilla tree type families for this archetype.
     * Controls tree SHAPE variety per-tree. Zone determines tree COLOR independently.
     * Null = single-type only (GEOMETRIC, DEATH).
     */
    public TreeTypeWeight[] treeTypeWeights() { return treeTypeWeights; }
}
