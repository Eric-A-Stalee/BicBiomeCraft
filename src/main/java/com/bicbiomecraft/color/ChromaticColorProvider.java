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

    /**
     * Seed for the CHROMATIC biome's visible palette. Clients on a dedicated server
     * never learn the world seed, so the pattern is seed-independent; server-side
     * consumers (tree colors) must use this too, or they disagree with the grass.
     */
    public static final long DISPLAY_SEED = 0L;

    private static final int[] PALETTE = {
        0x4488FF,  // Sky Blue
        0x00FF00,  // Green
        0xFF4444,  // Red
        0xFFFF00,  // Yellow
        0xFF8800,  // Orange
        0xAA00FF,  // Purple
        0x66CC00,  // Lime
        0x00CCCC,  // Teal
        0xCC33FF,  // Violet
        0xCC6633   // Copper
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
     * Smooth deterministic noise based on world seed and position.
     * Uses grid-cell value noise with bilinear interpolation for spatially
     * coherent color transitions across the landscape.
     * Returns value in [-1, 1].
     */
    private static double sampleNoise(long seed, double x, double z) {
        int ix = (x >= 0) ? (int) x : (int) x - 1;
        int iz = (z >= 0) ? (int) z : (int) z - 1;

        double fx = x - ix;
        double fz = z - iz;

        fx = fx * fx * (3.0 - 2.0 * fx);
        fz = fz * fz * (3.0 - 2.0 * fz);

        double v00 = hashToDouble(seed, ix, iz);
        double v10 = hashToDouble(seed, ix + 1, iz);
        double v01 = hashToDouble(seed, ix, iz + 1);
        double v11 = hashToDouble(seed, ix + 1, iz + 1);

        double top = v00 + (v10 - v00) * fx;
        double bottom = v01 + (v11 - v01) * fx;
        return top + (bottom - top) * fz;
    }

    private static double hashToDouble(long seed, int x, int z) {
        long hash = seed ^ ((long) x * 6364136223846793005L) ^ ((long) z * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        return (double) hash / (double) Long.MAX_VALUE;
    }
}
