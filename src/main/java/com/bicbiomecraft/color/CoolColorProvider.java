package com.bicbiomecraft.color;

import com.bicbiomecraft.api.IColorProvider;

public class CoolColorProvider implements IColorProvider {

    private static final int[] PALETTE = {
        0x0000FF,  // Blue
        0x00CC66,  // Teal
        0x00FF00,  // Green
        0x66CC00,  // Lime
        0x33FFFF,  // Cyan
        0xAA00FF,  // Purple
        0xCC33FF   // Violet
    };

    private final double scale;

    public CoolColorProvider() {
        this(0.01);
    }

    public CoolColorProvider(double scale) {
        this.scale = scale;
    }

    @Override
    public int getGrassColor(long worldSeed, int x, int z) {
        double noise = sampleNoise(worldSeed, x * scale, z * scale);
        return blendFromPalette(noise);
    }

    @Override
    public int getFoliageColor(long worldSeed, int x, int z) {
        double noise = sampleNoise(worldSeed, (x + 500) * scale, (z + 500) * scale);
        return blendFromPalette(noise);
    }

    @Override
    public boolean isDynamic() {
        return true;
    }

    private int blendFromPalette(double noise) {
        double normalized = (noise + 1.0) * 0.5;
        normalized = Math.max(0.0, Math.min(0.9999, normalized));
        double scaled = normalized * PALETTE.length;
        int index = (int) scaled;
        double frac = scaled - index;
        int c1 = PALETTE[index % PALETTE.length];
        int c2 = PALETTE[(index + 1) % PALETTE.length];
        return blendColors(c1, c2, frac);
    }

    private static int blendColors(int c1, int c2, double t) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static double sampleNoise(long seed, double x, double z) {
        long ix = Double.doubleToLongBits(x);
        long iz = Double.doubleToLongBits(z);
        long hash = seed ^ (ix * 6364136223846793005L) ^ (iz * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        return (double) (hash >> 16) / (double) Long.MAX_VALUE;
    }
}
