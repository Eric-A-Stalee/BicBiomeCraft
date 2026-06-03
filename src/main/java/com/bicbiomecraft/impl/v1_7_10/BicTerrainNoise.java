package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.TerrainProfile;

/**
 * Position-based terrain height noise for BicBiomeCraft.
 *
 * This provides per-column terrain height variation WITHIN a single biome ID.
 * The noise determines which TerrainProfile (flat, hills, elevated, etc.) applies
 * at each world XZ position, with smooth blending between profiles.
 *
 * Uses a different noise scale and seed offset from ChromaticColorProvider so that
 * terrain zones and color zones are independent (a hill can be any color).
 *
 * The noise operates at a coarser scale than color noise (scale=0.004 vs 0.01)
 * so terrain regions are larger and more geologically plausible.
 */
public final class BicTerrainNoise {

    /** Noise scale - larger zones than color noise for geological plausibility. */
    private static final double SCALE = 0.004;

    /** Seed offset to decouple terrain noise from color noise. */
    private static final long SEED_OFFSET = 0xDEADBEEFCAFEBABEL;

    /**
     * Terrain profiles ordered from lowest to highest, used for noise-to-height mapping.
     * The noise value [-1, 1] is mapped across these profiles with smooth blending.
     *
     * Distribution:
     *   [-1.0, -0.3)  -> SURFACE (flat, most common by noise distribution)
     *   [-0.3,  0.1)  -> GENTLE (slightly rolling)
     *   [ 0.1,  0.4)  -> ROLLING (moderate hills)
     *   [ 0.4,  0.7)  -> HILLS (significant hills)
     *   [ 0.7,  1.0]  -> ELEVATED (dramatic peaks, rare)
     */
    private static final float[] THRESHOLDS = { -0.3f, 0.1f, 0.4f, 0.7f };

    private static final float[] BASE_HEIGHTS = {
        TerrainProfile.SURFACE.baseHeight(),   // [-1.0, -0.3)
        TerrainProfile.GENTLE.baseHeight(),    // [-0.3,  0.1)
        TerrainProfile.ROLLING.baseHeight(),   // [ 0.1,  0.4)
        TerrainProfile.HILLS.baseHeight(),     // [ 0.4,  0.7)
        TerrainProfile.ELEVATED.baseHeight()   // [ 0.7,  1.0]
    };

    private static final float[] HEIGHT_VARIATIONS = {
        TerrainProfile.SURFACE.heightVariation(),   // [-1.0, -0.3)
        TerrainProfile.GENTLE.heightVariation(),    // [-0.3,  0.1)
        TerrainProfile.ROLLING.heightVariation(),   // [ 0.1,  0.4)
        TerrainProfile.HILLS.heightVariation(),     // [ 0.4,  0.7)
        TerrainProfile.ELEVATED.heightVariation()   // [ 0.7,  1.0]
    };

    private BicTerrainNoise() {}

    /**
     * Get the effective rootHeight for a given world position.
     * Smoothly interpolates between terrain profiles based on noise.
     *
     * @param worldSeed The world seed for determinism
     * @param blockX    World X coordinate (block-level)
     * @param blockZ    World Z coordinate (block-level)
     * @return rootHeight value to use for terrain generation at this position
     */
    public static float getRootHeight(long worldSeed, int blockX, int blockZ) {
        float noise = sampleTerrainNoise(worldSeed, blockX, blockZ);
        return interpolateProfile(noise, BASE_HEIGHTS);
    }

    /**
     * Get the effective heightVariation for a given world position.
     * Smoothly interpolates between terrain profiles based on noise.
     *
     * @param worldSeed The world seed for determinism
     * @param blockX    World X coordinate (block-level)
     * @param blockZ    World Z coordinate (block-level)
     * @return heightVariation value to use for terrain generation at this position
     */
    public static float getHeightVariation(long worldSeed, int blockX, int blockZ) {
        float noise = sampleTerrainNoise(worldSeed, blockX, blockZ);
        return interpolateProfile(noise, HEIGHT_VARIATIONS);
    }

    /**
     * Sample the terrain noise at a given position.
     * Returns a value in [-1, 1].
     *
     * Uses smooth noise (interpolated hash) to produce geologically plausible
     * terrain zones rather than random per-block variation.
     */
    private static float sampleTerrainNoise(long worldSeed, int blockX, int blockZ) {
        double x = blockX * SCALE;
        double z = blockZ * SCALE;
        long seed = worldSeed ^ SEED_OFFSET;

        // Smooth noise via bilinear interpolation of grid-point hashes
        int ix = floor(x);
        int iz = floor(z);
        double fx = x - ix;
        double fz = z - iz;

        // Smoothstep for better visual quality
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);

        double v00 = hashToDouble(seed, ix,     iz);
        double v10 = hashToDouble(seed, ix + 1, iz);
        double v01 = hashToDouble(seed, ix,     iz + 1);
        double v11 = hashToDouble(seed, ix + 1, iz + 1);

        double v0 = v00 + (v10 - v00) * fx;
        double v1 = v01 + (v11 - v01) * fx;
        double result = v0 + (v1 - v0) * fz;

        return (float) result;
    }

    /**
     * Interpolate between profile values based on noise.
     * Smoothly blends between adjacent terrain profile values in the transition zones.
     */
    private static float interpolateProfile(float noise, float[] values) {
        // Find which segment the noise falls into
        for (int i = 0; i < THRESHOLDS.length; i++) {
            if (noise < THRESHOLDS[i]) {
                if (i == 0) {
                    // Below first threshold - fully in first zone
                    return values[0];
                }
                // In transition between zones i-1 and i
                float prevThreshold = (i == 1) ? -1.0f : THRESHOLDS[i - 2];
                float zoneCenter = (prevThreshold + THRESHOLDS[i - 1]) * 0.5f;
                float nextCenter = (THRESHOLDS[i - 1] + THRESHOLDS[i]) * 0.5f;

                if (noise < THRESHOLDS[i - 1]) {
                    return values[i - 1];
                }

                // Blend in the transition zone around the threshold
                float blendWidth = (THRESHOLDS[i] - THRESHOLDS[i - 1]) * 0.5f;
                float blendStart = THRESHOLDS[i - 1] - blendWidth * 0.5f;
                float blendEnd = THRESHOLDS[i - 1] + blendWidth * 0.5f;

                if (noise <= blendStart) {
                    return values[i - 1];
                } else if (noise >= blendEnd) {
                    return values[i];
                } else {
                    float t = (noise - blendStart) / (blendEnd - blendStart);
                    t = t * t * (3 - 2 * t); // smoothstep
                    return values[i - 1] + (values[i] - values[i - 1]) * t;
                }
            }
        }

        // Above last threshold - in highest zone, with blending near the boundary
        float lastThreshold = THRESHOLDS[THRESHOLDS.length - 1];
        int lastIdx = values.length - 1;
        float blendWidth = 0.15f;
        float blendStart = lastThreshold - blendWidth * 0.5f;
        float blendEnd = lastThreshold + blendWidth * 0.5f;

        if (noise <= blendStart) {
            return values[lastIdx - 1];
        } else if (noise >= blendEnd) {
            return values[lastIdx];
        } else {
            float t = (noise - blendStart) / (blendEnd - blendStart);
            t = t * t * (3 - 2 * t);
            return values[lastIdx - 1] + (values[lastIdx] - values[lastIdx - 1]) * t;
        }
    }

    /** Integer floor that works correctly for negative values. */
    private static int floor(double x) {
        int xi = (int) x;
        return x < xi ? xi - 1 : xi;
    }

    /** Hash grid coordinates to a double in [-1, 1]. */
    private static double hashToDouble(long seed, int x, int z) {
        long hash = seed;
        hash ^= (long) x * 6364136223846793005L;
        hash ^= (long) z * 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        // Convert to [-1, 1]
        return (double) (hash >> 16) / (double) Long.MAX_VALUE;
    }
}
