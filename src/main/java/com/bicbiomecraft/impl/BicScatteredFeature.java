package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import net.minecraft.world.biome.Biome;

import java.util.List;

/**
 * Structure spawning for BicBiomeCraft biomes.
 *
 * HISTORY:
 * - 1.12.2: Extended MapGenScatteredFeature, used reflection to inject biomes
 *   into the private static BIOMELIST field.
 * - 1.13.2: Structures are now per-biome via Biome.addStructure() in the constructor.
 *   ParameterizedBiome.registerStructuresForType() handles this based on BiomeType.
 *
 * This class is retained as a no-op stub for migration traceability. It will be
 * removed once all version workspaces are past 1.13.
 */
public class BicScatteredFeature {

    /**
     * No-op in 1.13.2. Structure registration is now handled per-biome in
     * ParameterizedBiome.registerStructuresForType() via Biome.addStructure().
     *
     * @deprecated Use ParameterizedBiome's constructor-based structure registration.
     */
    @Deprecated
    public static void addBiomesToList(List<Biome> biomes) {
        // Intentionally empty -- structures are registered per-biome in the constructor.
    }
}
