package com.bicbiomecraft.impl;

import net.minecraft.world.biome.Biome;

/**
 * Static hook methods called by the terrain_noise_transformer.js coremod.
 *
 * The coremod patches NoiseChunkGenerator.fillNoiseColumn (or equivalent method)
 * to inject BicTerrainNoise-based terrain height variation for BicBiomeCraft biomes.
 *
 * Two surgical changes:
 *   1. Inject setupForColumn(seed, noiseX, noiseZ) at method HEAD
 *   2. Replace all Biome.getDepth()/getScale() calls with hookGetDepth()/hookGetScale()
 *
 * All vanilla logic is PRESERVED. The hooks only substitute values for biomes that
 * are registered BicBiomeCraft biomes (looked up via ParameterizedBiome.getByBiome()).
 *
 * 1.16.5 NOTES:
 * - Biome is final -- cannot use instanceof ParameterizedBiome. Instead, use
 *   ParameterizedBiome.getByBiome(biome) to look up metadata.
 * - NoiseChunkGenerator replaces OverworldChunkGenerator.
 * - fillNoiseColumn(double[], int, int) is the target method.
 * - Biome.getDepth() / Biome.getScale() still exist on the Biome class.
 * - ChunkGenerator.seed field may have different SRG name.
 *
 * Thread safety: chunk generation runs on worker threads in 1.14.4+.
 * All mutable state is ThreadLocal. BicTerrainNoise is pure-functional.
 */
public final class TerrainNoiseHook {

    private TerrainNoiseHook() {}

    private static final ThreadLocal<Long> COLUMN_SEED = ThreadLocal.withInitial(() -> 0L);
    private static final ThreadLocal<Integer> COLUMN_NOISE_X = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Integer> COLUMN_NOISE_Z = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<float[]> TERRAIN_BUFFER = ThreadLocal.withInitial(() -> new float[2]);

    /**
     * Injected at HEAD of the target method.
     * Stores the column context so hookGetDepth/hookGetScale can compute
     * position-dependent terrain values.
     */
    public static void setupForColumn(long seed, int noiseX, int noiseZ) {
        COLUMN_SEED.set(seed);
        COLUMN_NOISE_X.set(noiseX);
        COLUMN_NOISE_Z.set(noiseZ);
    }

    /**
     * Replaces Biome.getDepth() calls.
     *
     * For BicBiomeCraft biomes, computes position-aware depth using
     * BicTerrainNoise with the archetype's terrainIntensity.
     * For all other biomes, returns the static getDepth() value unchanged.
     */
    // private static int hookCallCount = 0;

    public static float hookGetDepth(Biome biome) {
        ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
        if (pb != null) {
            float[] buf = TERRAIN_BUFFER.get();
            int blockX = COLUMN_NOISE_X.get() * 4;
            int blockZ = COLUMN_NOISE_Z.get() * 4;
            float intensity = pb.getDefinition().type().terrainIntensity();
            BicTerrainNoise.getTerrainValues(COLUMN_SEED.get(), blockX, blockZ, buf, intensity);
            // if (hookCallCount++ % 10000 == 0) {
            //     System.out.println("[BIC-TERRAIN] hookGetDepth called " + hookCallCount + " times, depth=" + buf[0] + " intensity=" + intensity + " seed=" + COLUMN_SEED.get() + " pos=" + blockX + "," + blockZ);
            // }
            return buf[0];
        }
        return biome.getDepth();
    }

    /**
     * Replaces Biome.getScale() calls.
     */
    public static float hookGetScale(Biome biome) {
        ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
        if (pb != null) {
            float[] buf = TERRAIN_BUFFER.get();
            int blockX = COLUMN_NOISE_X.get() * 4;
            int blockZ = COLUMN_NOISE_Z.get() * 4;
            float intensity = pb.getDefinition().type().terrainIntensity();
            BicTerrainNoise.getTerrainValues(COLUMN_SEED.get(), blockX, blockZ, buf, intensity);
            return buf[1];
        }
        return biome.getScale();
    }
}
