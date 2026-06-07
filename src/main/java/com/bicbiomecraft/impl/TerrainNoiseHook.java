package com.bicbiomecraft.impl;

import net.minecraft.world.biome.Biome;

/**
 * Static hook methods called by the terrain_noise_transformer.js coremod.
 *
 * The coremod makes two surgical changes to OverworldChunkGenerator.getBiomeNoiseColumn:
 * 1. Injects setupForColumn(seed, noiseX, noiseZ) at method HEAD
 * 2. Replaces Biome.getDepth()/getScale() calls with hookGetDepth()/hookGetScale()
 *
 * All vanilla logic (amplified boost, parabolic weights, depth noise offset via
 * getNoiseDepthAt) is PRESERVED. The hooks only substitute values for biomes that
 * are instanceof ParameterizedBiome.
 *
 * MIGRATION NOTES (update when porting to future MC versions):
 * ---------------------------------------------------------------
 * - 1.14.4: func_222549_a(int, int) in OverworldChunkGenerator
 *           Biome.getDepth() = func_185355_j (SRG), Biome.getScale() = func_185360_m (SRG)
 * - 1.15.2: func_222549_a(int, int) in NoiseChunkGenerator (parent), overridden in OverworldChunkGenerator
 *           Same SRG names for getDepth/getScale. Same seed field (field_222541_b).
 *           Uses Forge JS coremod (terrain_noise_transformer.js) for bytecode injection
 * - 1.16+:  Forge bundles Mixin. Convert to @Mixin on NoiseChunkGenerator/OverworldChunkGenerator
 *           with @Redirect on getDepth()/getScale(). The ThreadLocal+setup pattern still works.
 * - 1.18+:  NoiseChunk/NoiseRouter replaces this system entirely. Density functions take over.
 *           This hook becomes irrelevant; BicTerrainNoise must integrate with DensityFunction.
 *
 * Thread safety: chunk generation runs on worker threads in 1.14.4+.
 * All mutable state is ThreadLocal. BicTerrainNoise is pure-functional.
 */
public final class TerrainNoiseHook {

    private TerrainNoiseHook() {}

    // =========================================================================
    // ThreadLocal state set by setupForColumn, read by hookGetDepth/hookGetScale
    // =========================================================================

    /** World seed for BicTerrainNoise computation. */
    private static final ThreadLocal<Long> COLUMN_SEED = ThreadLocal.withInitial(() -> 0L);
    /** Current noise column X index (block X = noiseX * 4). */
    private static final ThreadLocal<Integer> COLUMN_NOISE_X = ThreadLocal.withInitial(() -> 0);
    /** Current noise column Z index (block Z = noiseZ * 4). */
    private static final ThreadLocal<Integer> COLUMN_NOISE_Z = ThreadLocal.withInitial(() -> 0);
    /** Reusable buffer for BicTerrainNoise output -- avoids allocation on hot path. */
    private static final ThreadLocal<float[]> TERRAIN_BUFFER = ThreadLocal.withInitial(() -> new float[2]);

    // =========================================================================
    // Coremod-injected calls
    // =========================================================================

    /**
     * Injected at HEAD of OverworldChunkGenerator.getBiomeNoiseColumn(int, int).
     * Stores the column context so hookGetDepth/hookGetScale can compute
     * position-dependent terrain values.
     *
     * The seed is obtained from ChunkGenerator.seed (protected long field in the
     * base class). The coremod pushes it onto the stack from the generator instance.
     *
     * @param seed   world seed from the chunk generator
     * @param noiseX noise column X index (block X = noiseX * 4)
     * @param noiseZ noise column Z index (block Z = noiseZ * 4)
     */
    public static void setupForColumn(long seed, int noiseX, int noiseZ) {
        COLUMN_SEED.set(seed);
        COLUMN_NOISE_X.set(noiseX);
        COLUMN_NOISE_Z.set(noiseZ);
    }

    /**
     * Replaces Biome.getDepth() calls in getBiomeNoiseColumn.
     *
     * For ParameterizedBiome instances, computes position-aware depth using
     * BicTerrainNoise with the archetype's terrainIntensity. For all other
     * biomes, returns the static getDepth() value unchanged.
     *
     * @param biome the biome being sampled (may or may not be ParameterizedBiome)
     * @return depth value: BicTerrainNoise rootHeight for our biomes, static getDepth() for others
     */
    // private static int hookCallCount = 0;

    public static float hookGetDepth(Biome biome) {
        if (biome instanceof ParameterizedBiome) {
            float[] buf = TERRAIN_BUFFER.get();
            int blockX = COLUMN_NOISE_X.get() * 4;
            int blockZ = COLUMN_NOISE_Z.get() * 4;
            float intensity = ((ParameterizedBiome) biome).getDefinition().type().terrainIntensity();
            BicTerrainNoise.getTerrainValues(COLUMN_SEED.get(), blockX, blockZ, buf, intensity);
            // if (hookCallCount++ % 10000 == 0) {
            //     System.out.println("[BIC-TERRAIN] hookGetDepth called " + hookCallCount + " times, depth=" + buf[0] + " intensity=" + intensity + " seed=" + COLUMN_SEED.get() + " pos=" + blockX + "," + blockZ);
            // }
            return buf[0];
        }
        return biome.getDepth();
    }

    /**
     * Replaces Biome.getScale() calls in getBiomeNoiseColumn.
     *
     * @param biome the biome being sampled
     * @return scale value: BicTerrainNoise heightVariation for our biomes, static getScale() for others
     */
    public static float hookGetScale(Biome biome) {
        if (biome instanceof ParameterizedBiome) {
            float[] buf = TERRAIN_BUFFER.get();
            int blockX = COLUMN_NOISE_X.get() * 4;
            int blockZ = COLUMN_NOISE_Z.get() * 4;
            float intensity = ((ParameterizedBiome) biome).getDefinition().type().terrainIntensity();
            BicTerrainNoise.getTerrainValues(COLUMN_SEED.get(), blockX, blockZ, buf, intensity);
            return buf[1];
        }
        return biome.getScale();
    }
}
