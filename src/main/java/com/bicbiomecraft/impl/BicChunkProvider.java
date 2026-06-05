package com.bicbiomecraft.impl;

/**
 * Custom chunk generator for BicBiomeCraft -- STUBBED for 1.14.4.
 *
 * In 1.14.4, the chunk generation API was significantly rewritten:
 * - AbstractChunkGenerator removed
 * - ChunkGenerator<C extends GenerationSettings> is the new base class
 * - NoiseGeneratorOctaves/NoiseGeneratorPerlin renamed to OctavesNoiseGenerator/PerlinNoiseGenerator
 * - makeBase(IChunk) -> makeBase(IWorld, IChunk)
 * - TerrainGen.getModdedNoiseGenerators removed
 * - ContextOverworld/InitNoiseGensEvent removed
 *
 * The BicBiomeCraft terrain noise system (BicTerrainNoise) still works for
 * per-position height variation, but the chunk generator integration needs
 * rewriting for the new API.
 *
 * TODO: Reimplement as ChunkGenerator<OverworldGenSettings> for 1.14.4.
 * For now, the mod uses vanilla's OverworldChunkGenerator with BicTerrainNoise
 * providing per-biome height variation via ParameterizedBiome's depth/scale.
 */
public class BicChunkProvider {

    // Stubbed for 1.14.4 -- chunk generation uses vanilla OverworldChunkGenerator.
    // BicTerrainNoise still provides per-position height variation via biome depth/scale.

    public BicChunkProvider() {
        System.out.println("[BicBiomeCraft] BicChunkProvider is stubbed in 1.14.4. "
            + "Using vanilla chunk generation with BicBiomeCraft biome depth/scale.");
    }
}
