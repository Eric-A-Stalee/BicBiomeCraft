package com.bicbiomecraft.data;

/**
 * Sub-biome zone types within a single biome ID.
 *
 * The noise-driven zone system is BicBiomeCraft's core innovation: within one registered
 * biome, everything varies by position — surface blocks, mob spawns, fire generation,
 * trees, and colors — all driven by large-scale zone noise for coherent regions.
 *
 * Pure zones (NETHER, GLASS, CRYSTAL, MUSHROOM) have uniform exotic surfaces.
 * Hybrid zones (NETHER_HYBRID, GLASS_HYBRID, etc.) mix tung grass with the exotic
 * surface at a configurable rate, creating transition regions with mixed aesthetics.
 *
 * The zone at any position is determined by {@link ZoneResolver} using large-scale
 * smooth noise that produces ~3000-5000-block organic blob regions, ensuring an
 * entire MC biome region falls within a single zone.
 */
public enum ZoneType {

    // --- Pure zones: uniform surface ---

    /** Natural Tung zone — tung dirt/grass surface, standard Tung mobs, Tung trees. */
    TUNG("Tung", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, false),

    /** Nether zone — netherrack/soul_sand surface, nether mobs, fire generation. */
    NETHER("Nether", "minecraft:netherrack", "minecraft:soul_sand", "nether", true, false),

    /** Glass zone — glass/bookshelf surface, cold feel, Glass trees. */
    GLASS("Glass", "minecraft:glass", "minecraft:bookshelf", "glass", false, false),

    /** Purple zone — normal tung surface, mystical feel, Purple trees. */
    PURPLE("Purple", "bicbiome:tung_grass", "bicbiome:tung_dirt", "purple", false, false),

    /** White zone — normal tung surface, ethereal feel, White trees. */
    WHITE("White", "bicbiome:tung_grass", "bicbiome:tung_dirt", "white", false, false),

    /** Yellow zone — normal tung surface, golden feel, Yellow trees. */
    YELLOW("Yellow", "bicbiome:tung_grass", "bicbiome:tung_dirt", "yellow", false, false),

    /** Crystal zone — quartz surface, crystalline feel, Glass trees. No hostile mobs. */
    CRYSTAL("Crystal", "minecraft:quartz_block", "minecraft:quartz_block", "glass", false, false),

    /** Mushroom zone — mycelium/dirt surface, mystical feel, Purple trees. Mooshrooms only, no hostile mobs. */
    MUSHROOM("Mushroom", "minecraft:mycelium", "minecraft:dirt", "purple", false, false),

    // --- Hybrid zones: mixed tung + exotic surface ---

    /** Hybrid Nether — 30-40% netherrack patches on tung grass, mixed mobs, reduced fire. */
    NETHER_HYBRID("Hybrid Nether", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, true),

    /** Hybrid Glass — 30-40% glass patches on tung grass, mixed aesthetics. */
    GLASS_HYBRID("Hybrid Glass", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, true),

    /** Hybrid Crystal — 30-40% quartz patches on tung grass, hostile mobs allowed. */
    CRYSTAL_HYBRID("Hybrid Crystal", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, true),

    /** Hybrid Mushroom — 30-40% mycelium patches on tung grass, hostile mobs allowed. */
    MUSHROOM_HYBRID("Hybrid Mushroom", "bicbiome:tung_grass", "bicbiome:tung_dirt", "tung", false, true);

    private final String displayNameStr;
    private final String surfaceBlock;
    private final String fillerBlock;
    private final String treeFamily;
    private final boolean pureFireGen;
    private final boolean hybrid;

    ZoneType(String displayNameStr, String surfaceBlock, String fillerBlock,
             String treeFamily, boolean pureFireGen, boolean hybrid) {
        this.displayNameStr = displayNameStr;
        this.surfaceBlock = surfaceBlock;
        this.fillerBlock = fillerBlock;
        this.treeFamily = treeFamily;
        this.pureFireGen = pureFireGen;
        this.hybrid = hybrid;
    }

    /**
     * The top/surface block identifier for this zone.
     * For pure zones, this is the uniform surface.
     * For hybrid zones, this is the PRIMARY surface (tung grass).
     */
    public String surfaceBlock() {
        return surfaceBlock;
    }

    /**
     * The filler block identifier for this zone (placed below the surface).
     * For hybrid zones, this is the PRIMARY filler (tung dirt).
     */
    public String fillerBlock() {
        return fillerBlock;
    }

    /**
     * The tree color family name for this zone.
     * Pure exotic zones use the exotic family; hybrids use "tung" (with 30% exotic mixed in).
     */
    public String treeFamily() {
        return treeFamily;
    }

    /**
     * Whether this zone is a hybrid (mixed tung + exotic surface).
     */
    public boolean isHybrid() {
        return hybrid;
    }

    /**
     * The secondary (exotic) surface block for hybrid zones.
     * Returns null for non-hybrid zones.
     */
    public String secondarySurface() {
        switch (this) {
            case NETHER_HYBRID:   return "minecraft:netherrack";
            case GLASS_HYBRID:    return "minecraft:glass";
            case CRYSTAL_HYBRID:  return "minecraft:quartz_block";
            case MUSHROOM_HYBRID: return "minecraft:mycelium";
            default:              return null;
        }
    }

    /**
     * The secondary filler block for hybrid zones.
     * Returns null for non-hybrid zones.
     */
    public String secondaryFiller() {
        switch (this) {
            case NETHER_HYBRID:   return "minecraft:soul_sand";
            case GLASS_HYBRID:    return "minecraft:bookshelf";
            case CRYSTAL_HYBRID:  return "minecraft:quartz_block";
            case MUSHROOM_HYBRID: return "minecraft:dirt";
            default:              return null;
        }
    }

    /**
     * The fraction of blocks that use the exotic (secondary) surface in hybrid zones.
     * ~0.35 means 35% of positions get the exotic block, 65% get tung grass.
     * Returns 0 for non-hybrid zones.
     */
    public double secondaryMixRate() {
        switch (this) {
            case NETHER_HYBRID:   return 0.35;
            case GLASS_HYBRID:    return 0.30;
            case CRYSTAL_HYBRID:  return 0.35;
            case MUSHROOM_HYBRID: return 0.40;
            default:              return 0.0;
        }
    }

    /**
     * The exotic tree family for hybrid zones (used for 30% of tree placements).
     * Returns null for non-hybrid zones.
     */
    public String exoticTreeFamily() {
        switch (this) {
            case NETHER_HYBRID:   return "nether";
            case GLASS_HYBRID:    return "glass";
            case CRYSTAL_HYBRID:  return "glass";
            case MUSHROOM_HYBRID: return "purple";
            default:              return null;
        }
    }

    /**
     * Whether this zone generates fire during decoration.
     * Pure NETHER zones get full fire generation.
     * NETHER_HYBRID zones get reduced fire generation.
     * All other zones generate no fire.
     */
    public boolean generatesFire() {
        return pureFireGen || this == NETHER_HYBRID;
    }

    /**
     * Number of fire placement attempts during decoration.
     * Pure NETHER: 24 (moderate — fire on netherrack spreads naturally, so fewer
     * initial placements still create atmosphere without turning the zone into
     * an inferno). NETHER_HYBRID: 4 (sparse — only 35% of surface is netherrack,
     * so fire should be occasional, not dominant). Others: 0.
     */
    public int fireAttempts() {
        if (pureFireGen) return 24;
        if (this == NETHER_HYBRID) return 4;
        return 0;
    }

    /**
     * Whether this zone spawns nether mobs (ghasts, blazes, zombie pigmen).
     * Both pure NETHER and NETHER_HYBRID allow nether mobs.
     */
    public boolean spawnsNetherMobs() {
        return this == NETHER || this == NETHER_HYBRID;
    }

    /**
     * Whether this zone suppresses all hostile mob spawns.
     * Only PURE CRYSTAL and MUSHROOM zones are peaceful — no hostile mobs spawn at all.
     * Hybrid variants allow hostile mobs (mixed mob population).
     */
    public boolean suppressesHostileMobs() {
        return this == CRYSTAL || this == MUSHROOM;
    }

    /**
     * Whether this zone spawns mooshrooms (like vanilla mushroom island).
     * Both pure MUSHROOM and MUSHROOM_HYBRID spawn mooshrooms.
     */
    public boolean spawnsMooshrooms() {
        return this == MUSHROOM || this == MUSHROOM_HYBRID;
    }

    /**
     * Returns the pure variant that this hybrid is based on.
     * Returns itself if not a hybrid.
     */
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
     *
     * Zones are grouped into thematic families. Only zones in the same family (or TUNG,
     * which is the universal neutral base) may blend at boundaries. This prevents
     * incompatible aesthetics from bleeding into each other — e.g., netherrack + fire
     * appearing inside a Glass zone.
     *
     * Families:
     * - Cold/Crystal: GLASS, GLASS_HYBRID, CRYSTAL, CRYSTAL_HYBRID, WHITE
     * - Warm/Fire:    NETHER, NETHER_HYBRID, YELLOW
     * - Neutral/Natural: TUNG, PURPLE, MUSHROOM, MUSHROOM_HYBRID
     *
     * TUNG is the universal base and can blend with anything.
     */
    public boolean isBlendCompatibleWith(ZoneType other) {
        if (this == other) return true;
        // TUNG is the universal neutral — blends with everything
        if (this == TUNG || other == TUNG) return true;
        // Same family can blend
        return blendFamily() == other.blendFamily();
    }

    /**
     * Returns the blend family identifier for this zone type.
     * Zones with the same family value can blend at boundaries.
     *
     * 0 = Neutral/Natural (TUNG, PURPLE, MUSHROOM, MUSHROOM_HYBRID)
     * 1 = Cold/Crystal (GLASS, GLASS_HYBRID, CRYSTAL, CRYSTAL_HYBRID, WHITE)
     * 2 = Warm/Fire (NETHER, NETHER_HYBRID, YELLOW)
     */
    private int blendFamily() {
        switch (this) {
            // Cold/Crystal family
            case GLASS:
            case GLASS_HYBRID:
            case CRYSTAL:
            case CRYSTAL_HYBRID:
            case WHITE:
                return 1;
            // Warm/Fire family
            case NETHER:
            case NETHER_HYBRID:
            case YELLOW:
                return 2;
            // Neutral/Natural family (TUNG, PURPLE, MUSHROOM, MUSHROOM_HYBRID)
            default:
                return 0;
        }
    }

    /**
     * Returns a display-friendly name for this zone type.
     */
    public String displayName() {
        return displayNameStr;
    }
}
