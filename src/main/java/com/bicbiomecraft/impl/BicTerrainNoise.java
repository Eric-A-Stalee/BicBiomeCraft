package com.bicbiomecraft.impl;

/**
 * Position-based terrain height noise for BicBiomeCraft.
 *
 * Provides per-column terrain height variation WITHIN a single biome ID.
 * Uses 3-octave fractal noise for natural-looking terrain with smooth
 * transitions between 7 height tiers (matching V7.0's 7 terrain layers).
 *
 * Octave structure:
 *   Primary   (scale 0.003, weight 0.65) — broad terrain zones (~330 blocks)
 *   Secondary (scale 0.008, weight 0.25) — regional variation (~125 blocks)
 *   Tertiary  (scale 0.02,  weight 0.10) — local undulation (~50 blocks)
 *
 * The combined noise is scaled by an archetype-specific terrainIntensity
 * (from BiomeType) before profile lookup. A GRASSLAND at 0.4 rarely exceeds
 * gentle rolling; a MOUNTAIN at 1.3 regularly reaches dramatic peaks.
 *
 * NOTE: On 1.18.2+, this class is NOT used by a terrain coremod (the old
 * depth/scale coremod approach does not work with NoiseRouter-based terrain).
 * It is retained for SubBiomeOverlay F3 display and future DensityFunction use.
 */
public final class BicTerrainNoise {

    private static final long SEED_OFFSET = 0xDEADBEEFCAFEBABEL;
    private static final long OCTAVE2_OFFSET = 0x12345678ABCDEF0L;
    private static final long OCTAVE3_OFFSET = 0xFEDCBA9876543210L;

    private static final double SCALE_PRIMARY   = 0.003;
    private static final double SCALE_SECONDARY = 0.008;
    private static final double SCALE_TERTIARY  = 0.02;

    private static final double WEIGHT_PRIMARY   = 0.65;
    private static final double WEIGHT_SECONDARY = 0.25;
    private static final double WEIGHT_TERTIARY  = 0.10;

    /**
     * 7 terrain tiers matching V7.0's terrain layer system.
     * Noise thresholds map the [-1, 1] noise range to these tiers.
     *
     * Trimodal distribution targets (before intensity scaling):
     *   ~22% flat    (SURFACE+SHALLOW)
     *   ~41% moderate (GENTLE+ROLLING+HILLS)
     *   ~36% dramatic (DRAMATIC+PEAKS)
     *
     * The trimodal shaping (pow(0.7)+pow(0.4) blend ×1.3) pushes values AWAY
     * from zero, creating a PDF with clusters at ±0.35 and tails at ±0.7+.
     * Using abs(noise), the distribution has:
     *   Peak 1 (flat):     near 0.0 (the trimodal dip — low probability)
     *   Peak 2 (moderate): near 0.4 (the main cluster — high probability)
     *   Peak 3 (dramatic): near 0.8 (the fat tail — moderate probability)
     *
     * Thresholds place tier boundaries in the VALLEYS between peaks:
     *   abs [0.00, 0.12)  -> SURFACE   (~12% — peak 1: the zero-dip)
     *   abs [0.12, 0.22)  -> SHALLOW   (~10% — valley rising toward peak 2)
     *   abs [0.22, 0.36)  -> GENTLE    (~14% — ascending slope of peak 2)
     *   abs [0.36, 0.50)  -> ROLLING   (~14% — peak 2 center)
     *   abs [0.50, 0.62)  -> HILLS     (~13% — descending slope of peak 2)
     *   abs [0.62, 0.78)  -> DRAMATIC  (~16% — peak 3 ascending)
     *   abs [0.78, 1.00]  -> PEAKS     (~21% — peak 3 fat tail)
     */
    private static final float[] THRESHOLDS = { 0.12f, 0.22f, 0.36f, 0.50f, 0.62f, 0.78f };

    private static final float[] BASE_HEIGHTS = {
        0.05f,  // SURFACE — truly flat
        0.2f,   // SHALLOW — slight undulation, distinct from SURFACE
        0.4f,   // GENTLE
        0.7f,   // ROLLING
        1.2f,   // HILLS
        2.5f,   // DRAMATIC
        4.0f,   // PEAKS
    };

    private static final float[] HEIGHT_VARIATIONS = {
        0.1f,   // SURFACE
        0.3f,   // SHALLOW
        0.6f,   // GENTLE
        1.0f,   // ROLLING
        1.5f,   // HILLS
        3.0f,   // DRAMATIC
        6.0f,   // PEAKS — V7.0 M-tier was 7.0; this is close but intensity-gated
    };

    private BicTerrainNoise() {}

    /**
     * Get both rootHeight and heightVariation with archetype-specific intensity.
     *
     * @param worldSeed The world seed for determinism
     * @param blockX    World X coordinate (block-level)
     * @param blockZ    World Z coordinate (block-level)
     * @param out       float[2] buffer — [0] = rootHeight, [1] = heightVariation
     * @param intensity Archetype scaling factor (from BiomeType.terrainIntensity)
     */
    // private static int noiseDebugCount = 0;

    public static void getTerrainValues(long worldSeed, int blockX, int blockZ, float[] out, float intensity) {
        float noise = sampleTerrainNoise(worldSeed, blockX, blockZ);
        float absNoise = Math.abs(noise);
        out[0] = interpolateProfile(absNoise, BASE_HEIGHTS) * intensity;
        out[1] = interpolateProfile(absNoise, HEIGHT_VARIATIONS) * intensity;
    }

    /**
     * Get both rootHeight and heightVariation with default intensity (1.0).
     * Used by SubBiomeOverlay and other callers that don't have archetype context.
     */
    public static void getTerrainValues(long worldSeed, int blockX, int blockZ, float[] out) {
        getTerrainValues(worldSeed, blockX, blockZ, out, 1.0f);
    }

    public static float getRootHeight(long worldSeed, int blockX, int blockZ) {
        float noise = sampleTerrainNoise(worldSeed, blockX, blockZ);
        return interpolateProfile(Math.abs(noise), BASE_HEIGHTS);
    }

    public static float getHeightVariation(long worldSeed, int blockX, int blockZ) {
        float noise = sampleTerrainNoise(worldSeed, blockX, blockZ);
        return interpolateProfile(Math.abs(noise), HEIGHT_VARIATIONS);
    }

    /**
     * 3-octave fractal noise for natural terrain.
     * Returns a value in [-1, 1].
     */
    private static float sampleTerrainNoise(long worldSeed, int blockX, int blockZ) {
        long seed = worldSeed ^ SEED_OFFSET;

        double primary = sampleOctave(seed,
                blockX * SCALE_PRIMARY, blockZ * SCALE_PRIMARY);
        double secondary = sampleOctave(seed ^ OCTAVE2_OFFSET,
                blockX * SCALE_SECONDARY, blockZ * SCALE_SECONDARY);
        double tertiary = sampleOctave(seed ^ OCTAVE3_OFFSET,
                blockX * SCALE_TERTIARY, blockZ * SCALE_TERTIARY);

        double combined = primary * WEIGHT_PRIMARY
                        + secondary * WEIGHT_SECONDARY
                        + tertiary * WEIGHT_TERTIARY;

        // Trimodal shaping: three terrain clusters (flat / moderate / dramatic)
        // with fatter tails reaching extreme peaks.
        // Blend of pow(0.7) (keeps moderate middle) and pow(0.4) (pushes to extremes).
        double abs = Math.abs(combined);
        double sign = combined >= 0 ? 1.0 : -1.0;
        double moderate = Math.pow(abs, 0.7);
        double extreme  = Math.pow(abs, 0.4);
        combined = sign * (0.55 * moderate + 0.45 * extreme) * 1.3;

        if (combined > 1.0) combined = 1.0;
        if (combined < -1.0) combined = -1.0;
        return (float) combined;
    }

    private static double sampleOctave(long seed, double x, double z) {
        int ix = floor(x);
        int iz = floor(z);
        double fx = x - ix;
        double fz = z - iz;

        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);

        double v00 = hashToDouble(seed, ix,     iz);
        double v10 = hashToDouble(seed, ix + 1, iz);
        double v01 = hashToDouble(seed, ix,     iz + 1);
        double v11 = hashToDouble(seed, ix + 1, iz + 1);

        double v0 = v00 + (v10 - v00) * fx;
        double v1 = v01 + (v11 - v01) * fx;
        return v0 + (v1 - v0) * fz;
    }

    /**
     * Interpolate between profile values based on noise.
     * Uses wide blend zones (80% of gap) for gradual transitions.
     */
    private static float interpolateProfile(float noise, float[] values) {
        for (int i = 0; i < THRESHOLDS.length; i++) {
            if (noise < THRESHOLDS[i]) {
                if (i == 0) return values[0];

                float gap = THRESHOLDS[i] - THRESHOLDS[i - 1];
                float blendWidth = gap * 0.8f;
                float midpoint = (THRESHOLDS[i] + THRESHOLDS[i - 1]) * 0.5f;
                float blendStart = midpoint - blendWidth * 0.5f;
                float blendEnd = midpoint + blendWidth * 0.5f;

                if (noise <= blendStart) return values[i - 1];
                if (noise >= blendEnd) return values[i];

                float t = (noise - blendStart) / (blendEnd - blendStart);
                t = t * t * (3 - 2 * t);
                return values[i - 1] + (values[i] - values[i - 1]) * t;
            }
        }

        float lastThreshold = THRESHOLDS[THRESHOLDS.length - 1];
        int lastIdx = values.length - 1;
        float blendWidth = 0.2f;
        float blendStart = lastThreshold - blendWidth * 0.5f;
        float blendEnd = lastThreshold + blendWidth * 0.5f;

        if (noise <= blendStart) return values[lastIdx - 1];
        if (noise >= blendEnd) return values[lastIdx];

        float t = (noise - blendStart) / (blendEnd - blendStart);
        t = t * t * (3 - 2 * t);
        return values[lastIdx - 1] + (values[lastIdx] - values[lastIdx - 1]) * t;
    }

    private static int floor(double x) {
        int xi = (int) x;
        return x < xi ? xi - 1 : xi;
    }

    private static double hashToDouble(long seed, int x, int z) {
        long hash = seed;
        hash ^= (long) x * 6364136223846793005L;
        hash ^= (long) z * 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        return (double) hash / (double) Long.MAX_VALUE;
    }
}
