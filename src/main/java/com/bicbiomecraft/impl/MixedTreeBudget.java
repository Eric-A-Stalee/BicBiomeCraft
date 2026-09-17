package com.bicbiomecraft.impl;

/**
 * Pure, bounded arithmetic for tree budgets in mixed-archetype chunks.
 *
 * <p>The caller supplies one group per actual surface definition/zone pair,
 * together with that group's number of columns. Each group is apportioned from
 * its own original density. Groups are deliberately not normalized against one
 * another: a small minority therefore cannot consume the majority's density
 * budget, nor does a sparse minority inflate the other groups.</p>
 */
public final class MixedTreeBudget {

    public static final int CHUNK_COLUMNS = 16 * 16;

    private static final long ROUND_SALT = 0x6A09E667F3BCC909L;
    private static final long JITTER_SALT = 0xBB67AE8584CAA73BL;
    private static final long SPREAD_SALT = 0x3C6EF372FE94F82BL;
    private static final long ZERO_DENSITY_SALT = 0xA54FF53A5F1D36F1L;

    private MixedTreeBudget() {
    }

    /** Preserves the original homogeneous budget and Random consumption. */
    public static int uniform(int density, java.util.Random random) {
        if (density > 0) {
            int jitter = Math.max(2, density / 4);
            return Math.max(0, density - jitter + random.nextInt(jitter * 2 + 1));
        }
        return density == 0 && random.nextInt(10) == 0 ? 1 : 0;
    }

    /** Two draws, in the original x-then-z order. */
    public static int uniformColumn(java.util.Random random) {
        return (random.nextInt(16) << 4) | random.nextInt(16);
    }

    /**
     * Returns a deterministic mixed-chunk attempt budget for one group.
     *
     * <p>Positive densities retain the old symmetric density jitter after both
     * the center and jitter range have been apportioned by coverage. A zero
     * density keeps its historical one-in-ten sparse attempt semantics, also
     * scaled by coverage. Budget rolls are independent of feature RNG consumption.
     * Placement and tree-shape rolls still use the shared feature RNG.</p>
     *
     * @param density the unchanged definition trees-per-chunk value
     * @param coverage number of this group's columns, from 0 through 256
     * @param worldSeed world seed
     * @param chunkX chunk x coordinate
     * @param chunkZ chunk z coordinate
     * @param stableGroupKey stable key for this definition/zone group
     */
    public static int apportion(int density, int coverage, long worldSeed,
            int chunkX, int chunkZ, long stableGroupKey) {
        if (coverage <= 0 || density < 0) {
            return 0;
        }
        int boundedCoverage = Math.min(CHUNK_COLUMNS, coverage);
        if (density == 0) {
            // Uniform chunks use the original Random path. In a mixed chunk,
            // scale its 1/10 sparse attempt chance by this group's coverage.
            int denominator = CHUNK_COLUMNS * 10;
            return bounded(hash(worldSeed, chunkX, chunkZ, stableGroupKey,
                    ZERO_DENSITY_SALT), denominator) < boundedCoverage ? 1 : 0;
        }

        int center = stochasticRound((long) density * boundedCoverage,
            CHUNK_COLUMNS, hash(worldSeed, chunkX, chunkZ, stableGroupKey, ROUND_SALT));
        int baselineJitter = Math.max(2, density / 4);
        int jitter = stochasticRound((long) baselineJitter * boundedCoverage,
            CHUNK_COLUMNS, hash(worldSeed, chunkX, chunkZ, stableGroupKey, JITTER_SALT));
        if (jitter == 0) {
            return center;
        }

        int variation = bounded(hash(worldSeed, chunkX, chunkZ, stableGroupKey,
            SPREAD_SALT), jitter * 2 + 1) - jitter;
        return Math.max(0, center + variation);
    }

    private static int stochasticRound(long numerator, int denominator, long random) {
        int whole = (int) (numerator / denominator);
        int remainder = (int) (numerator % denominator);
        return remainder != 0 && bounded(random, denominator) < remainder ? whole + 1 : whole;
    }

    private static int bounded(long value, int bound) {
        return (int) Long.remainderUnsigned(value, bound);
    }

    private static long hash(long worldSeed, int chunkX, int chunkZ, long groupKey, long salt) {
        long value = worldSeed ^ salt ^ groupKey;
        value ^= (long) chunkX * 0x9E3779B97F4A7C15L;
        value ^= (long) chunkZ * 0xC2B2AE3D27D4EB4FL;
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
