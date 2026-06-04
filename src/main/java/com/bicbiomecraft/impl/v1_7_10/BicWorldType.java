package com.bicbiomecraft.impl.v1_7_10;

import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkGenerator;

/**
 * Custom WorldType for BicBiomeCraft.
 *
 * When a player selects "BicBiomeCraft" as the world type during world creation,
 * this provides our custom BicChunkProvider which enables per-position terrain
 * height variation within a single biome ID.
 *
 * This is the standard Forge 1.7.10 mechanism for custom terrain generation,
 * used by mods like Biomes O' Plenty, Highlands, and Realistic Terrain Gen.
 *
 * The WorldType appears in the world creation GUI's world type cycle button.
 * Players who select it get:
 *   - Position-based terrain height (flat/gentle/rolling/hills/elevated zones)
 *     driven by BicTerrainNoise, independent of the biome ID
 *   - All other BicBiomeCraft features (chromatic colors, position-based trees, etc.)
 *
 * Players who select "Default" or other world types still get BicBiomeCraft biomes
 * (since those are registered globally via BiomeManager), but terrain height will
 * use the static rootHeight/heightVariation values from the biome instance — which
 * means only the registered terrain profiles (SURFACE + HILLS per archetype) apply,
 * without the smooth per-position noise blending.
 */
public class BicWorldType extends WorldType {

    /** The singleton instance, registered during mod initialization. */
    public static BicWorldType INSTANCE;

    public BicWorldType() {
        super("BicBiomeCraft");
    }

    /**
     * Provides our custom chunk generator that reads terrain height from
     * position-based noise rather than static biome fields.
     */
    @Override
    public IChunkGenerator getChunkGenerator(World world, String generatorOptions) {
        return new BicChunkProvider(world, world.getSeed(), world.getWorldInfo().isMapFeaturesEnabled());
    }

    /**
     * Register the world type. Call during mod preInit/init.
     * Safe to call multiple times — only registers once.
     */
    public static void register() {
        if (INSTANCE == null) {
            INSTANCE = new BicWorldType();
            System.out.println("[BicBiomeCraft] Registered custom WorldType 'BicBiomeCraft' "
                + "(ID " + INSTANCE.getWorldTypeID() + ")");
        }
    }
}
