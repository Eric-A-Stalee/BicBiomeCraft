package com.bicbiomecraft.impl;

/**
 * Custom WorldType for BicBiomeCraft -- REMOVED in 1.16.5.
 *
 * WorldType was removed in the Nether Update. World generation is now
 * configured via DimensionType and world presets. BicBiomeCraft biomes
 * provide their own depth/scale values which the vanilla chunk generator
 * respects, so no custom WorldType is needed.
 */
public class BicWorldType {

    public static void register() {
        // WorldType removed in 1.16.5 -- no-op.
        System.out.println("[BicBiomeCraft] WorldType removed in 1.16.5. "
            + "Using vanilla world generation with BicBiomeCraft biome depth/scale.");
    }
}
