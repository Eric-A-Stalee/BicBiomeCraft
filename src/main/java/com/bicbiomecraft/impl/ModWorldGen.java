package com.bicbiomecraft.impl;

/**
 * World generation (ore veins) -- STUBBED for 1.13.2.
 *
 * In 1.13.2, IWorldGenerator/GameRegistry.registerWorldGenerator is removed.
 * Ore generation now uses per-biome Feature/Placement configuration:
 *   biome.addFeature(GenerationStage.Decoration.UNDERGROUND_ORES,
 *       Biome.createDecoratedFeature(Feature.MINABLE,
 *           new MinableConfig(MinableConfig.IS_ROCK, oreBlock.getDefaultState(), veinSize),
 *           Placement.COUNT_RANGE,
 *           new CountRangeConfig(veinsPerChunk, minY, 0, maxY)));
 *
 * This should be called during biome construction in ParameterizedBiome.
 *
 * TODO: Move ore generation into ParameterizedBiome constructor using
 * Biome.addFeature() with MinableFeature and appropriate placement.
 */
public class ModWorldGen {

    public static void register() {
        // IWorldGenerator/GameRegistry.registerWorldGenerator removed in 1.13.2.
        // Ore features should be added per-biome in ParameterizedBiome.
        System.out.println("[BicBiomeCraft] World gen registration skipped (1.13.2 uses per-biome features).");
    }
}
