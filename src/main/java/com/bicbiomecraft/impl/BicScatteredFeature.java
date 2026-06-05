package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import net.minecraft.world.biome.Biome;

import java.util.List;

/**
 * Structure spawning for BicBiomeCraft biomes.
 *
 * In 1.12.2, this extended MapGenScatteredFeature and used reflection to inject
 * biomes into the BIOMELIST. In 1.13.2, the entire structure system was rewritten:
 * - MapGenScatteredFeature, ComponentScatteredFeaturePieces, StructureStart are gone
 * - Structures are now Feature instances (Feature.JUNGLE_PYRAMID, Feature.SWAMP_HUT, etc.)
 * - Biomes configure their structures via Biome.addStructure() in the constructor
 *
 * This class is now a stub. Structure configuration for BicBiomeCraft biomes should
 * be done in ParameterizedBiome's constructor via addStructure() calls.
 *
 * TODO: Migrate structure spawning to the 1.13.2 Structure/Feature API.
 * The correct approach is:
 *   - In ParameterizedBiome constructor, call this.addStructure(Feature.JUNGLE_PYRAMID, ...)
 *     for jungle/rainforest archetypes
 *   - Call this.addStructure(Feature.SWAMP_HUT, ...) for swamp archetypes
 *   - Call this.addStructure(Feature.VILLAGE, ...) for village-eligible archetypes
 */
public class BicScatteredFeature {

    /**
     * No-op in 1.13.2. Structure biome lists are now managed via per-biome
     * addStructure() calls in the Biome constructor.
     */
    public static void addBiomesToList(List<Biome> biomes) {
        System.out.println("[BicBiomeCraft] BicScatteredFeature.addBiomesToList() is a no-op in 1.13.2. "
            + "Structure spawning uses per-biome addStructure() instead.");
    }
}
