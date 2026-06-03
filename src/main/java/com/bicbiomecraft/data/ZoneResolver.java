package com.bicbiomecraft.data;

/**
 * Resolves the sub-biome zone type at any world position using large-scale smooth noise.
 *
 * Instead of mapping per-position fine-grained palette indices to zones (which created
 * chaotic patchwork), this uses a dedicated noise function at scale 0.002 — producing
 * coherent organic blob regions roughly 500 blocks across. Each region is uniformly
 * one zone type, creating distinct sub-biome areas.
 *
 * The noise seed is offset from {@link com.bicbiomecraft.color.ChromaticColorProvider}
 * so zone boundaries do NOT correlate with grass color boundaries. Grass color remains
 * a smooth cosmetic gradient independent of zone regions.
 *
 * Zone weights are tunable constants at the top of this class. Different BiomeType
 * archetypes can override the default weights (e.g., DEATH biomes are always NETHER,
 * GLACIER biomes exclude NETHER, etc.).
 */
public final class ZoneResolver {

    private ZoneResolver() {}

    // =========================================================================
    // Noise parameters
    // =========================================================================

    /** Noise scale — 0.002 gives ~500 block organic blob regions. */
    private static final double ZONE_NOISE_SCALE = 0.002;

    /** Seed offset — ensures zone noise is uncorrelated with ChromaticColorProvider. */
    private static final long SEED_OFFSET = 98765L;

    /** Seed offset for hybrid surface mix noise (fine scale per-position). */
    public static final long MIX_SEED_OFFSET = 54321L;

    /** Fine noise scale for hybrid surface mixing (~20 block patches). */
    public static final double MIX_NOISE_SCALE = 0.05;

    // =========================================================================
    // Zone weight definitions — easy to tune
    // =========================================================================

    /** A weighted zone entry for probability-based zone selection. */
    private static final class ZoneWeight {
        final ZoneType zone;
        final double weight;

        ZoneWeight(ZoneType zone, double weight) {
            this.zone = zone;
            this.weight = weight;
        }
    }

    /** Default zone weights for standard biome archetypes. */
    private static final ZoneWeight[] DEFAULT_WEIGHTS = {
        new ZoneWeight(ZoneType.TUNG,            0.45),
        new ZoneWeight(ZoneType.PURPLE,           0.08),
        new ZoneWeight(ZoneType.WHITE,             0.07),
        new ZoneWeight(ZoneType.YELLOW,            0.07),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.08),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.06),
        new ZoneWeight(ZoneType.NETHER,             0.04),
        new ZoneWeight(ZoneType.GLASS,              0.03),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.03),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.03),
        new ZoneWeight(ZoneType.CRYSTAL,           0.03),
        new ZoneWeight(ZoneType.MUSHROOM,           0.03),
    };

    /** DEATH archetype — always NETHER (it IS a nether biome). */
    private static final ZoneWeight[] DEATH_WEIGHTS = {
        new ZoneWeight(ZoneType.NETHER, 1.0),
    };

    /** GLACIER/WINTER archetypes — favor GLASS/WHITE/CRYSTAL, no NETHER. */
    private static final ZoneWeight[] GLACIER_WEIGHTS = {
        new ZoneWeight(ZoneType.TUNG,            0.30),
        new ZoneWeight(ZoneType.WHITE,             0.20),
        new ZoneWeight(ZoneType.GLASS,             0.15),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.10),
        new ZoneWeight(ZoneType.CRYSTAL,           0.10),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.08),
        new ZoneWeight(ZoneType.PURPLE,            0.04),
        new ZoneWeight(ZoneType.YELLOW,             0.03),
    };

    /** SWAMP archetype — allow MUSHROOM more commonly, no CRYSTAL/GLASS. */
    private static final ZoneWeight[] SWAMP_WEIGHTS = {
        new ZoneWeight(ZoneType.TUNG,              0.40),
        new ZoneWeight(ZoneType.PURPLE,             0.10),
        new ZoneWeight(ZoneType.MUSHROOM,           0.12),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.10),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.08),
        new ZoneWeight(ZoneType.NETHER,             0.05),
        new ZoneWeight(ZoneType.YELLOW,             0.08),
        new ZoneWeight(ZoneType.WHITE,              0.07),
    };

    // =========================================================================
    // Public API
    // =========================================================================

    /**
     * Returns the zone type at the given world position using default weights.
     * This is the simple signature for callers that don't know the biome archetype.
     *
     * @param worldSeed the world seed for deterministic noise
     * @param x         block x coordinate
     * @param z         block z coordinate
     * @return the ZoneType governing surface, trees, mobs, and fire at this position
     */
    public static ZoneType getZone(long worldSeed, int x, int z) {
        return getZone(worldSeed, x, z, null);
    }

    /**
     * Returns the zone type at the given world position, with archetype-aware weighting.
     *
     * @param worldSeed the world seed for deterministic noise
     * @param x         block x coordinate
     * @param z         block z coordinate
     * @param archetype the biome archetype (may be null for default weights)
     * @return the ZoneType governing surface, trees, mobs, and fire at this position
     */
    public static ZoneType getZone(long worldSeed, int x, int z, BiomeType archetype) {
        // Large-scale noise for coherent ~500 block blob regions
        double noise = sampleZoneNoise(worldSeed + SEED_OFFSET, x * ZONE_NOISE_SCALE, z * ZONE_NOISE_SCALE);

        // Normalize to [0, 1)
        double normalized = (noise + 1.0) * 0.5;
        normalized = Math.max(0.0, Math.min(0.9999, normalized));

        // Get valid zones + weights for this archetype
        ZoneWeight[] weights = getWeightsForArchetype(archetype);

        // Map normalized noise to weighted zone
        double cumulative = 0.0;
        for (int i = 0; i < weights.length; i++) {
            cumulative += weights[i].weight;
            if (normalized < cumulative) {
                return weights[i].zone;
            }
        }
        return ZoneType.TUNG; // fallback
    }

    /**
     * Samples the fine-scale mix noise used by hybrid zones to determine whether
     * a specific position gets the primary (tung) or secondary (exotic) surface.
     *
     * @param worldSeed the world seed
     * @param x         block x coordinate
     * @param z         block z coordinate
     * @return noise value in [-1, 1]; compare against zone's secondaryMixRate()
     */
    public static double sampleMixNoise(long worldSeed, int x, int z) {
        double noise = sampleZoneNoise(worldSeed + MIX_SEED_OFFSET,
                x * MIX_NOISE_SCALE, z * MIX_NOISE_SCALE);
        // Normalize to [0, 1)
        return (noise + 1.0) * 0.5;
    }

    // =========================================================================
    // Internals
    // =========================================================================

    /**
     * Returns the weight table for the given biome archetype.
     */
    private static ZoneWeight[] getWeightsForArchetype(BiomeType archetype) {
        if (archetype == null) {
            return DEFAULT_WEIGHTS;
        }
        switch (archetype) {
            case DEATH:
                return DEATH_WEIGHTS;
            case GLACIER:
            case WINTER:
                return GLACIER_WEIGHTS;
            case SWAMP:
                return SWAMP_WEIGHTS;
            default:
                return DEFAULT_WEIGHTS;
        }
    }

    /**
     * Deterministic noise function using LCG hash.
     * Same approach as ChromaticColorProvider but at different scale and seed offset.
     * Returns value in [-1, 1].
     *
     * Uses grid-cell value noise with bilinear interpolation for smooth blobs.
     */
    private static double sampleZoneNoise(long seed, double x, double z) {
        // Grid cell coordinates
        int ix = (x >= 0) ? (int) x : (int) x - 1;
        int iz = (z >= 0) ? (int) z : (int) z - 1;

        // Fractional position within cell
        double fx = x - ix;
        double fz = z - iz;

        // Smooth interpolation (Hermite / smoothstep)
        double sx = fx * fx * (3.0 - 2.0 * fx);
        double sz = fz * fz * (3.0 - 2.0 * fz);

        // Hash the four corners of the grid cell
        double v00 = hashToDouble(seed, ix, iz);
        double v10 = hashToDouble(seed, ix + 1, iz);
        double v01 = hashToDouble(seed, ix, iz + 1);
        double v11 = hashToDouble(seed, ix + 1, iz + 1);

        // Bilinear interpolation
        double top = v00 + (v10 - v00) * sx;
        double bottom = v01 + (v11 - v01) * sx;
        return top + (bottom - top) * sz;
    }

    /**
     * Hash integer grid coordinates to a double in [-1, 1].
     * Uses LCG constants matching the style of ChromaticColorProvider.
     */
    private static double hashToDouble(long seed, int x, int z) {
        long hash = seed ^ ((long) x * 6364136223846793005L) ^ ((long) z * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        return (double) (hash >> 16) / (double) Long.MAX_VALUE;
    }
}
