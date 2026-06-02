package com.bicbiomecraft.api;

import com.bicbiomecraft.data.BiomeDefinition;

/**
 * Defines how a biome type behaves during world generation — terrain shape,
 * decoration placement, mob spawning patterns.
 *
 * Implementations exist per BiomeType archetype (GrasslandBehavior, JungleBehavior, etc.)
 * and may be version-specific where generation APIs differ.
 *
 * @param <W> the version-specific world type
 */
public interface IBiomeBehavior<W> {
    void decorateChunk(W world, java.util.Random rand, int chunkX, int chunkZ, BiomeDefinition definition);
    float getBaseHeight(BiomeDefinition definition);
    float getHeightVariation(BiomeDefinition definition);
}
