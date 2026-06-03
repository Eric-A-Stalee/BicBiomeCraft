package com.bicbiomecraft.data;

/**
 * Resolves the sub-biome zone type at any world position using Voronoi cell assignment.
 *
 * Deterministic seed points are scattered on a ~2000-block grid with jitter, and each
 * seed point is assigned a zone type via weighted hash roll. For any world position,
 * the zone is determined by finding the nearest seed point — guaranteeing that every
 * position within a Voronoi cell gets the SAME zone type with zero gradient ambiguity.
 *
 * Because Voronoi cells are ~2000 blocks across and biome regions are 200-500 blocks,
 * an entire biome region will almost always fall within a single zone cell, eliminating
 * the zone-splitting artifacts that occurred with smooth noise boundaries.
 *
 * Zone weights are tunable constants at the top of this class. Different BiomeType
 * archetypes can override the default weights (e.g., DEATH biomes are always NETHER,
 * GLACIER biomes exclude NETHER, etc.).
 */
public final class ZoneResolver {

    private ZoneResolver() {}

    // =========================================================================
    // Voronoi cell parameters
    // =========================================================================

    /** Grid spacing in blocks between Voronoi seed points.
     *  ~2000 blocks gives cells large enough to contain entire biome regions. */
    private static final int CELL_SIZE = 2000;

    /** Seed offset — ensures zone cell hashes are uncorrelated with ChromaticColorProvider. */
    private static final long SEED_OFFSET = 98765L;

    /** Seed offset for hybrid surface mix noise (fine scale per-position). */
    public static final long MIX_SEED_OFFSET = 54321L;

    /** Fine noise scale for hybrid surface mixing (~20 block patches). */
    public static final double MIX_NOISE_SCALE = 0.05;

    /** Seed offset for blend fine noise (per-position roll for transition strip). */
    private static final long BLEND_FINE_SEED_OFFSET = 11111L;

    /** Probe distance in blocks for detecting nearby zone boundaries. */
    private static final int BLEND_PROBE_DISTANCE = 32;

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
     * Returns the zone type at the given world position using Voronoi cell assignment.
     *
     * Finds the nearest seed point in a ~2000-block grid (with jitter), then uses
     * that seed point's hash to do a weighted roll for zone type. Every position
     * within the same Voronoi cell returns the same zone — no gradient boundaries.
     *
     * @param worldSeed the world seed for deterministic cell hashing
     * @param x         block x coordinate
     * @param z         block z coordinate
     * @param archetype the biome archetype (may be null for default weights)
     * @return the ZoneType governing surface, trees, mobs, and fire at this position
     */
    public static ZoneType getZone(long worldSeed, int x, int z, BiomeType archetype) {
        // Find which Voronoi cell this position belongs to
        int cellX = Math.floorDiv(x, CELL_SIZE);
        int cellZ = Math.floorDiv(z, CELL_SIZE);

        double nearestDist = Double.MAX_VALUE;
        long nearestHash = 0;

        // Check the 3x3 grid of cells around this position
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = cellX + dx;
                int cz = cellZ + dz;

                // Deterministic hash for this cell
                long cellHash = hashCell(worldSeed + SEED_OFFSET, cx, cz);

                // Seed point position: cell center + jitter (±~500 blocks)
                double jitterX = ((cellHash & 0xFF) - 128) * (CELL_SIZE / 512.0);
                double jitterZ = (((cellHash >> 8) & 0xFF) - 128) * (CELL_SIZE / 512.0);
                double seedX = cx * CELL_SIZE + CELL_SIZE / 2.0 + jitterX;
                double seedZ = cz * CELL_SIZE + CELL_SIZE / 2.0 + jitterZ;

                double distSq = (x - seedX) * (x - seedX) + (z - seedZ) * (z - seedZ);
                if (distSq < nearestDist) {
                    nearestDist = distSq;
                    nearestHash = cellHash;
                }
            }
        }

        // The nearest seed point's hash determines the zone type
        return rollZoneType(nearestHash, archetype);
    }

    /**
     * Returns the zone type with boundary blend information at the given position.
     *
     * Probes 4 cardinal neighbors at {@link #BLEND_PROBE_DISTANCE} block offsets.
     * If all neighbors match the center zone, returns a pure (non-blending) result.
     * Otherwise, identifies the dominant differing neighbor and estimates a blend
     * ratio based on how close this position is to the actual boundary.
     *
     * The blend ratio can be used to probabilistically swap surface blocks to the
     * neighboring zone, creating a subtle transition strip ~30-50 blocks wide.
     * Ratios are capped at ~15% max to prevent chaotic block mixing.
     *
     * @param worldSeed the world seed for deterministic noise
     * @param x         block x coordinate
     * @param z         block z coordinate
     * @param archetype the biome archetype (may be null for default weights)
     * @return a {@link ZoneBlendResult} with primary zone, optional secondary, and ratio
     */
    public static ZoneBlendResult getZoneWithBlend(long worldSeed, int x, int z, BiomeType archetype) {
        ZoneType center = getZone(worldSeed, x, z, archetype);

        // Sample neighbors at cardinal offsets to detect boundaries
        int d = BLEND_PROBE_DISTANCE;
        ZoneType north = getZone(worldSeed, x, z - d, archetype);
        ZoneType south = getZone(worldSeed, x, z + d, archetype);
        ZoneType east  = getZone(worldSeed, x + d, z, archetype);
        ZoneType west  = getZone(worldSeed, x - d, z, archetype);

        // Deep inside a region — no blending needed
        if (north == center && south == center && east == center && west == center) {
            return new ZoneBlendResult(center, null, 0.0);
        }

        // Find the most common neighbor that differs from center
        ZoneType neighbor = findDominantNeighbor(center, north, south, east, west);
        if (neighbor == null) {
            return new ZoneBlendResult(center, null, 0.0);
        }

        // Estimate blend ratio: binary search inward from probe distance to find
        // how close the boundary is, then convert distance to a 0..0.5 ratio
        double blendRatio = estimateBlendRatio(worldSeed, x, z, archetype, center);

        return new ZoneBlendResult(center, neighbor, blendRatio);
    }

    /**
     * Samples per-position fine noise for the blend transition strip.
     * Returns a value in [0, 1) that can be compared against the blend ratio
     * to decide whether this specific column uses the neighboring zone's surface.
     *
     * @param worldSeed the world seed
     * @param x         block x coordinate
     * @param z         block z coordinate
     * @return deterministic per-position value in [0, 1)
     */
    public static double sampleBlendNoise(long worldSeed, int x, int z) {
        // Use a simple hash — we want per-column randomness, not smooth patches
        long hash = (worldSeed + BLEND_FINE_SEED_OFFSET)
                ^ ((long) x * 6364136223846793005L)
                ^ ((long) z * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        double v = (double) (hash >>> 1) / (double) Long.MAX_VALUE;
        return Math.max(0.0, Math.min(0.9999, v));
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
    // Internals — Voronoi cell hashing and zone roll
    // =========================================================================

    /**
     * Deterministic hash for a Voronoi grid cell, producing a well-distributed
     * 64-bit value from world seed and cell coordinates. Used both for jitter
     * calculation (low bits) and zone type roll (full value).
     */
    private static long hashCell(long seed, int cx, int cz) {
        long hash = seed ^ ((long) cx * 6364136223846793005L) ^ ((long) cz * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        return hash;
    }

    /**
     * Uses the cell hash to do a weighted random selection of zone type,
     * respecting the archetype-specific weight table.
     *
     * Extracts a [0, 1) roll from the hash (using bits 16-47 for good distribution)
     * and walks the cumulative weight table to find the matching zone.
     */
    private static ZoneType rollZoneType(long hash, BiomeType archetype) {
        ZoneWeight[] weights = getWeightsForArchetype(archetype);

        // Extract a uniform [0, 1) value from the hash
        // Use bits 16..47 (32 bits) for good distribution after LCG mixing
        double roll = ((double) ((hash >>> 16) & 0xFFFFFFFFL)) / 4294967296.0;

        double cumulative = 0.0;
        for (int i = 0; i < weights.length; i++) {
            cumulative += weights[i].weight;
            if (roll < cumulative) {
                return weights[i].zone;
            }
        }
        return weights[weights.length - 1].zone; // fallback: last entry
    }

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
     * Finds the most common neighbor zone that differs from the center zone.
     * Returns null if no neighbor differs.
     */
    private static ZoneType findDominantNeighbor(ZoneType center,
            ZoneType north, ZoneType south, ZoneType east, ZoneType west) {
        // Count occurrences of each differing neighbor
        ZoneType[] neighbors = { north, south, east, west };
        ZoneType best = null;
        int bestCount = 0;

        for (int i = 0; i < neighbors.length; i++) {
            if (neighbors[i] == center) continue;
            int count = 0;
            for (int j = 0; j < neighbors.length; j++) {
                if (neighbors[j] == neighbors[i]) {
                    count++;
                }
            }
            if (count > bestCount) {
                bestCount = count;
                best = neighbors[i];
            }
        }
        return best;
    }

    /**
     * Estimates how close a position is to its zone boundary by probing inward
     * at decreasing distances. Returns a blend ratio in [0, ~0.15]:
     * - Near the boundary edge (close to probeDistance): very low ratio (~0.03)
     * - Right at the boundary: moderate ratio (~0.10-0.15)
     *
     * The blend is intentionally SUBTLE — a few scattered blocks from the neighbor,
     * not a heavy mix. At 35%+ blend the terrain becomes chaotic soup; at 10-15%
     * max it reads as a gentle transition with occasional foreign blocks.
     *
     * Uses binary-search-style probes at 1/4 and 1/2 of probe distance in each
     * cardinal direction. The ratio is based on how many of the closer probes
     * still show a different zone.
     */
    private static double estimateBlendRatio(long worldSeed, int x, int z,
            BiomeType archetype, ZoneType center) {
        int d = BLEND_PROBE_DISTANCE;

        // Check at half-distance in all 4 directions
        int halfD = d / 2;
        int diffCountHalf = 0;
        if (getZone(worldSeed, x, z - halfD, archetype) != center) diffCountHalf++;
        if (getZone(worldSeed, x, z + halfD, archetype) != center) diffCountHalf++;
        if (getZone(worldSeed, x + halfD, z, archetype) != center) diffCountHalf++;
        if (getZone(worldSeed, x - halfD, z, archetype) != center) diffCountHalf++;

        // Check at quarter-distance
        int quartD = d / 4;
        int diffCountQuart = 0;
        if (getZone(worldSeed, x, z - quartD, archetype) != center) diffCountQuart++;
        if (getZone(worldSeed, x, z + quartD, archetype) != center) diffCountQuart++;
        if (getZone(worldSeed, x + quartD, z, archetype) != center) diffCountQuart++;
        if (getZone(worldSeed, x - quartD, z, archetype) != center) diffCountQuart++;

        // Boundary is very close: quarter-distance probes hit different zone
        if (diffCountQuart > 0) {
            // 0.10 - 0.15 range: right at the boundary, cap at 15% max
            return 0.08 + 0.0175 * diffCountQuart;
        }

        // Boundary is at mid range: half-distance probes hit different zone
        if (diffCountHalf > 0) {
            // 0.04 - 0.08 range: in the transition strip
            return 0.02 + 0.015 * diffCountHalf;
        }

        // Boundary is far (only the full-distance probes hit it): thin outer fringe
        return 0.03;
    }

    /**
     * Hash integer grid coordinates to a double in [-1, 1].
     * Uses LCG constants matching the style of ChromaticColorProvider.
     *
     * Note: the original code used (hash >> 16) which compressed the range to
     * approximately [-0.00002, +0.00002] instead of [-1, 1]. After normalization
     * this mapped nearly every position to ~0.5, causing all zones to resolve
     * to PURPLE (cumulative weight 0.45-0.53). Fixed to use the full hash value.
     */
    private static double hashToDouble(long seed, int x, int z) {
        long hash = seed ^ ((long) x * 6364136223846793005L) ^ ((long) z * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        return (double) hash / (double) Long.MAX_VALUE;
    }
}
