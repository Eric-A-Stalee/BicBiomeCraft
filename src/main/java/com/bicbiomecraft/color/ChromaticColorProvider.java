package com.bicbiomecraft.color;

import com.bicbiomecraft.api.IColorProvider;

/**
 * Derives grass/foliage color from world position using deterministic noise.
 * Produces smooth color transitions across the landscape, fulfilling the vision
 * of the 13 dead-code color variant BiomeGen classes — without needing separate
 * biome registrations per color.
 *
 * The noise function is seeded by worldSeed for determinism (same position
 * always gives same color in the same world).
 */
public class ChromaticColorProvider implements IColorProvider {

    private static final int[] PALETTE = {
        0x0000FF,  // Blue
        0x00FF00,  // Green
        0xFF0000,  // Red
        0xFFFF00,  // Yellow
        0xFF8800,  // Orange
        0xAA00FF,  // Purple
        0x66CC00,  // Lime
        0xFF6600,  // Deep Orange
        0xCC33FF,  // Violet
        0x993300   // Brown-Red
    };

    private final double scale;

    public ChromaticColorProvider() {
        this(0.01);
    }

    public ChromaticColorProvider(double scale) {
        this.scale = scale;
    }

    @Override
    public int getGrassColor(long worldSeed, int x, int z) {
        double noise = sampleNoise(worldSeed, x * scale, z * scale);
        return blendFromPalette(noise);
    }

    @Override
    public int getFoliageColor(long worldSeed, int x, int z) {
        // Foliage uses slightly offset noise for variety
        double noise = sampleNoise(worldSeed, (x + 1000) * scale, (z + 1000) * scale);
        return blendFromPalette(noise);
    }

    @Override
    public boolean isDynamic() {
        return true;
    }

    /**
     * Returns the dominant palette index (0-9) for a given world position.
     * This uses the same noise function as getGrassColor, so the palette index
     * corresponds to the color zone visible in the grass at that location.
     *
     * Used by tree variant selection to match tree colors to the local grass color zone.
     */
    public int getPaletteIndex(long worldSeed, int x, int z) {
        double noise = sampleNoise(worldSeed, x * scale, z * scale);
        double normalized = (noise + 1.0) * 0.5;
        normalized = Math.max(0.0, Math.min(0.9999, normalized));
        return (int) (normalized * PALETTE.length);
    }

    /**
     * Returns the palette length (number of color zones).
     */
    public static int getPaletteSize() {
        return PALETTE.length;
    }

    private int blendFromPalette(double noise) {
        // Normalize noise to [0, 1)
        double normalized = (noise + 1.0) * 0.5;
        normalized = Math.max(0.0, Math.min(0.9999, normalized));

        double scaled = normalized * PALETTE.length;
        int index = (int) scaled;
        double frac = scaled - index;

        int color1 = PALETTE[index % PALETTE.length];
        int color2 = PALETTE[(index + 1) % PALETTE.length];

        return blendColors(color1, color2, frac);
    }

    private static int blendColors(int c1, int c2, double t) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Simple deterministic noise based on world seed and position.
     * Uses a hash-based approach rather than Perlin for simplicity and speed.
     * Returns value in [-1, 1].
     *
     * Note: the original code used (hash >> 16) which compressed the output range
     * to approximately [-0.00002, +0.00002] instead of [-1, 1]. After normalization
     * this mapped nearly every position to palette index 4-5, collapsing color variety.
     * Fixed to use the full hash value for proper [-1, 1] distribution.
     */
    private static double sampleNoise(long seed, double x, double z) {
        long ix = Double.doubleToLongBits(x);
        long iz = Double.doubleToLongBits(z);
        long hash = seed ^ (ix * 6364136223846793005L) ^ (iz * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        // Convert to [-1, 1]
        return (double) hash / (double) Long.MAX_VALUE;
    }
}
