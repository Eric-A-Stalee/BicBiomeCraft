package com.bicbiomecraft.impl;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Wraps vanilla finalDensity and shifts the surface vertically based on
 * BicTerrainNoise. Instead of adding a tiny density offset, this computes
 * a target surface Y from the noise and adjusts density to move the
 * zero-crossing (surface) to that target.
 *
 * baseHeight from BicTerrainNoise maps to blocks of vertical offset:
 *   SURFACE (0.1): +1 block offset -> surface at ~65
 *   ROLLING (0.3): +5 blocks -> ~69
 *   HILLS   (0.6): +10 blocks -> ~74
 *   DRAMATIC(1.5): +25 blocks -> ~89
 *   PEAKS   (4.0): +64 blocks -> ~128
 * (all before intensity scaling)
 */
public final class BicTerrainDensityFunction implements DensityFunction.SimpleFunction {

    private static final float DEFAULT_INTENSITY = 0.6f;
    private static final int BASE_SURFACE_Y = 64;
    private static final double SURFACE_SHARPNESS = 0.15;

    private final DensityFunction wrapped;
    private final long worldSeed;

    private static final ThreadLocal<float[]> TERRAIN_BUFFER =
            ThreadLocal.withInitial(() -> new float[2]);

    public BicTerrainDensityFunction(DensityFunction wrapped, long worldSeed) {
        this.wrapped = wrapped;
        this.worldSeed = worldSeed;
    }

    @Override
    public double compute(DensityFunction.FunctionContext ctx) {
        double vanilla = wrapped.compute(ctx);

        int x = ctx.blockX();
        int y = ctx.blockY();
        int z = ctx.blockZ();

        if (y < 20 || y > 250) return vanilla;

        float[] buf = TERRAIN_BUFFER.get();
        BicTerrainNoise.getTerrainValues(worldSeed, x, z, buf, DEFAULT_INTENSITY);
        float baseHeight = buf[0];

        double targetSurface = BASE_SURFACE_Y + baseHeight * 16.0;
        double distFromTarget = targetSurface - y;
        double terrainPush = Math.tanh(distFromTarget * SURFACE_SHARPNESS);
        double blend = terrainPush * 0.4;

        return vanilla + blend;
    }

    @Override
    public double minValue() {
        return wrapped.minValue() - 0.4;
    }

    @Override
    public double maxValue() {
        return wrapped.maxValue() + 0.4;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return wrapped.codec();
    }

    public DensityFunction getWrapped() {
        return wrapped;
    }
}
