package com.bicbiomecraft.data;

/**
 * Sub-biome zone types within a single biome ID.
 *
 * The noise-driven zone system is BicBiomeCraft's core innovation: within one registered
 * biome, everything varies by position — surface blocks, mob spawns, fire generation,
 * trees, and colors — all driven by the same noise function for coherence.
 *
 * Each zone type defines its surface material behavior, tree family, and special features.
 * The zone at any position is determined by mapping the chromatic palette index (0-9) to
 * one of these enum values via {@link ZoneResolver}.
 */
public enum ZoneType {

    /** Natural Tung zone — tung dirt/grass surface, standard Tung mobs, Tung trees. */
    TUNG("bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false),

    /** Nether zone — netherrack/soul_sand surface, nether mobs, fire generation. */
    NETHER("minecraft:netherrack", "minecraft:soul_sand", "nether", true),

    /** Glass zone — glass/bookshelf surface, cold feel, Glass trees. */
    GLASS("minecraft:glass", "minecraft:bookshelf", "glass", false),

    /** Purple zone — normal tung surface, mystical feel, Purple trees. */
    PURPLE("bicbiome:tung_grass", "bicbiome:tung_dirt", "purple", false),

    /** White zone — normal tung surface, ethereal feel, White trees. */
    WHITE("bicbiome:tung_grass", "bicbiome:tung_dirt", "white", false),

    /** Yellow zone — normal tung surface, golden feel, Yellow trees. */
    YELLOW("bicbiome:tung_grass", "bicbiome:tung_dirt", "yellow", false);

    private final String surfaceBlock;
    private final String fillerBlock;
    private final String treeFamily;
    private final boolean generatesFire;

    ZoneType(String surfaceBlock, String fillerBlock, String treeFamily, boolean generatesFire) {
        this.surfaceBlock = surfaceBlock;
        this.fillerBlock = fillerBlock;
        this.treeFamily = treeFamily;
        this.generatesFire = generatesFire;
    }

    /**
     * The top/surface block identifier for this zone.
     * Used during terrain generation to replace the biome's default surface.
     */
    public String surfaceBlock() {
        return surfaceBlock;
    }

    /**
     * The filler block identifier for this zone (placed below the surface).
     */
    public String fillerBlock() {
        return fillerBlock;
    }

    /**
     * The tree color family name for this zone.
     * Maps to TreeDefinitions entries (e.g. "tung" -> TUNG_NORMAL/TUNG_HUGE).
     */
    public String treeFamily() {
        return treeFamily;
    }

    /**
     * Whether this zone generates fire during decoration.
     * Only NETHER zones spawn fire on their netherrack surface.
     */
    public boolean generatesFire() {
        return generatesFire;
    }

    /**
     * Whether this zone spawns nether mobs (ghasts, blazes, zombie pigmen).
     */
    public boolean spawnsNetherMobs() {
        return this == NETHER;
    }

    /**
     * Returns a display-friendly name for this zone type.
     */
    public String displayName() {
        switch (this) {
            case TUNG:   return "Tung";
            case NETHER: return "Nether";
            case GLASS:  return "Glass";
            case PURPLE: return "Purple";
            case WHITE:  return "White";
            case YELLOW: return "Yellow";
            default:     return "Unknown";
        }
    }
}
