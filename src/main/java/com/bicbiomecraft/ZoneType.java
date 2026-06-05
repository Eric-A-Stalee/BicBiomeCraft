package com.bicbiomecraft.data;

/**
 * Sub-biome zone types within a single biome ID.
 *
 * The noise-driven zone system is BicBiomeCraft's core innovation: within one registered
 * biome, everything varies by position — surface blocks, mob spawns, fire generation,
 * trees, and colors — all driven by large-scale zone noise for coherent regions.
 *
 * Three categories of zone:
 *
 * Cosmetic zones (TUNG through RED) share tung grass surface but have distinct
 * grass/foliage colors and may use different tree color families. The original V7.0
 * had 6 active colors (tung/nether/glass/purple/white/yellow) and 4 dead-code colors
 * (blue/green/orange/red). All 10 are represented here.
 *
 * Exotic surface zones (NETHER, GLASS, CRYSTAL, MUSHROOM) replace the ground with
 * non-standard blocks (netherrack, glass, quartz, mycelium).
 *
 * Hybrid zones mix tung grass with an exotic surface at a configurable rate,
 * creating transition regions with mixed aesthetics.
 *
 * The zone at any position is determined by {@link ZoneResolver} using large-scale
 * smooth noise that produces ~2000-block organic blob regions.
 */
public enum ZoneType {

    // --- Cosmetic zones: tung grass surface, color via grass/foliage rendering ---

    TUNG("Tung", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, false, ColorScheme.TUNG, 0x99FFFF),

    PURPLE("Purple", "bicbiome:tung_grass", "bicbiome:tung_dirt", "purple", false, false, ColorScheme.PURPLE, 0xAA00FF),

    WHITE("White", "bicbiome:tung_grass", "bicbiome:tung_dirt", "white", false, false, ColorScheme.WHITE, 0xEEEEFF),

    YELLOW("Yellow", "bicbiome:tung_grass", "bicbiome:tung_dirt", "yellow", false, false, ColorScheme.YELLOW, 0xFFFF00),

    BLUE("Blue", "bicbiome:tung_grass", "bicbiome:tung_dirt", "blue", false, false, ColorScheme.BLUE, 0x0000FF),

    GREEN("Green", "bicbiome:tung_grass", "bicbiome:tung_dirt", "green", false, false, ColorScheme.GREEN, 0x66CC00),

    ORANGE("Orange", "bicbiome:tung_grass", "bicbiome:tung_dirt", "orange", false, false, ColorScheme.ORANGE, 0xFF6600),

    RED("Red", "bicbiome:tung_grass", "bicbiome:tung_dirt", "red", false, false, ColorScheme.RED, 0x993300),

    // --- Exotic surface zones: non-tung ground blocks ---

    NETHER("Nether", "minecraft:netherrack", "minecraft:soul_sand", "nether", true, false, ColorScheme.NETHER, 0xFF4400),

    GLASS("Glass", "minecraft:glass", "minecraft:ice", "glass", false, false, ColorScheme.GLASS, 0xCCFFFF),

    CRYSTAL("Crystal", "minecraft:quartz_block", "minecraft:quartz_block", "glass", false, false, null, 0xDDFFFF),

    MUSHROOM("Mushroom", "minecraft:mycelium", "minecraft:dirt", "purple", false, false, null, 0x8844AA),

    // --- Hybrid zones: mixed tung + exotic surface ---

    NETHER_HYBRID("Hybrid Nether", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, true, ColorScheme.NETHER, 0xFF4400),

    GLASS_HYBRID("Hybrid Glass", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, true, ColorScheme.GLASS, 0xCCFFFF),

    CRYSTAL_HYBRID("Hybrid Crystal", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, true, null, 0xDDFFFF),

    MUSHROOM_HYBRID("Hybrid Mushroom", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, true, null, 0x8844AA);

    private final String displayNameStr;
    private final String surfaceBlock;
    private final String fillerBlock;
    private final String treeFamily;
    private final boolean pureFireGen;
    private final boolean hybrid;
    private final ColorScheme colorScheme;
    private final int grassColor;

    ZoneType(String displayNameStr, String surfaceBlock, String fillerBlock,
             String treeFamily, boolean pureFireGen, boolean hybrid,
             ColorScheme colorScheme, int grassColor) {
        this.displayNameStr = displayNameStr;
        this.surfaceBlock = surfaceBlock;
        this.fillerBlock = fillerBlock;
        this.treeFamily = treeFamily;
        this.pureFireGen = pureFireGen;
        this.hybrid = hybrid;
        this.colorScheme = colorScheme;
        this.grassColor = grassColor;
    }

    public String surfaceBlock() { return surfaceBlock; }

    public String fillerBlock() { return fillerBlock; }

    public String treeFamily() { return treeFamily; }

    public boolean isHybrid() { return hybrid; }

    public String secondarySurface() {
        switch (this) {
            case NETHER_HYBRID:   return "minecraft:netherrack";
            case GLASS_HYBRID:    return "minecraft:glass";
            case CRYSTAL_HYBRID:  return "minecraft:quartz_block";
            case MUSHROOM_HYBRID: return "minecraft:mycelium";
            default:              return null;
        }
    }

    public String secondaryFiller() {
        switch (this) {
            case NETHER_HYBRID:   return "minecraft:soul_sand";
            case GLASS_HYBRID:    return "minecraft:ice";
            case CRYSTAL_HYBRID:  return "minecraft:quartz_block";
            case MUSHROOM_HYBRID: return "minecraft:dirt";
            default:              return null;
        }
    }

    public double secondaryMixRate() {
        switch (this) {
            case NETHER_HYBRID:   return 0.35;
            case GLASS_HYBRID:    return 0.30;
            case CRYSTAL_HYBRID:  return 0.35;
            case MUSHROOM_HYBRID: return 0.40;
            default:              return 0.0;
        }
    }

    public String exoticTreeFamily() {
        switch (this) {
            case NETHER_HYBRID:   return "nether";
            case GLASS_HYBRID:    return "glass";
            case CRYSTAL_HYBRID:  return "glass";
            case MUSHROOM_HYBRID: return "purple";
            default:              return null;
        }
    }

    public boolean generatesFire() {
        return pureFireGen || this == NETHER_HYBRID;
    }

    public int fireAttempts() {
        if (pureFireGen) return 24;
        if (this == NETHER_HYBRID) return 4;
        return 0;
    }

    public boolean spawnsNetherMobs() {
        return this == NETHER || this == NETHER_HYBRID;
    }

    public boolean suppressesHostileMobs() {
        return this == CRYSTAL || this == MUSHROOM;
    }

    public boolean spawnsMooshrooms() {
        return this == MUSHROOM || this == MUSHROOM_HYBRID;
    }

    public ZoneType pureVariant() {
        switch (this) {
            case NETHER_HYBRID:   return NETHER;
            case GLASS_HYBRID:    return GLASS;
            case CRYSTAL_HYBRID:  return CRYSTAL;
            case MUSHROOM_HYBRID: return MUSHROOM;
            default:              return this;
        }
    }

    /**
     * Determines whether this zone type is compatible with another for blend transitions.
     * TUNG is the universal base and blends with anything. Otherwise, only zones in
     * the same thematic family may blend at boundaries.
     */
    public boolean isBlendCompatibleWith(ZoneType other) {
        if (this == other) return true;
        if (this == TUNG || other == TUNG) return true;
        return blendFamily() == other.blendFamily();
    }

    /**
     * 0 = Neutral/Natural (TUNG, PURPLE, GREEN, MUSHROOM, MUSHROOM_HYBRID)
     * 1 = Cold/Crystal (GLASS, GLASS_HYBRID, CRYSTAL, CRYSTAL_HYBRID, WHITE, BLUE)
     * 2 = Warm/Fire (NETHER, NETHER_HYBRID, YELLOW, ORANGE, RED)
     */
    private int blendFamily() {
        switch (this) {
            case GLASS:
            case GLASS_HYBRID:
            case CRYSTAL:
            case CRYSTAL_HYBRID:
            case WHITE:
            case BLUE:
                return 1;
            case NETHER:
            case NETHER_HYBRID:
            case YELLOW:
            case ORANGE:
            case RED:
                return 2;
            default:
                return 0;
        }
    }

    public String displayName() { return displayNameStr; }

    public ColorScheme colorScheme() { return colorScheme; }

    /** Grass rendering color for this zone. Distinct from ColorScheme.baseColor(). */
    public int grassColor() { return grassColor; }

    /** Returns the characteristic color for a tree family name, for sapling tinting. */
    public static int colorForFamily(String treeId) {
        for (ZoneType z : values()) {
            if (treeId.contains(z.treeFamily())) return z.grassColor();
        }
        return 0xFFFFFF;
    }

    /**
     * Whether this is a tinted zone — one that uses vanilla textures with a color
     * tint applied at runtime, rather than custom textures. These zones need the
     * TintedBlockModelLoader to generate models with tintindex:0 and vanilla
     * texture references.
     *
     * BLUE, GREEN, ORANGE, RED are tinted zones. All others use custom textures
     * (TUNG, PURPLE, WHITE, YELLOW) or exotic surfaces (NETHER, GLASS, etc.).
     */
    public boolean isTintedZone() {
        return this == BLUE || this == GREEN || this == ORANGE || this == RED;
    }
}
