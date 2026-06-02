package com.bicbiomecraft.api;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.TerrainProfile;

/**
 * Creates and registers biomes from definitions.
 * Each MC version provides its own implementation with version-specific biome types.
 *
 * @param <T> the version-specific biome type (e.g., BiomeGenBase in 1.7.10, Biome in 1.18+)
 */
public interface IBiomeFactory<T> {
    T createBiome(BiomeDefinition definition, TerrainProfile profile);
    void registerBiome(T biome, BiomeDefinition definition, TerrainProfile profile);
    void registerAll();
}
