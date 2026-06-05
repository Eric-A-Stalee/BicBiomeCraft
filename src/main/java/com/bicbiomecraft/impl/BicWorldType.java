package com.bicbiomecraft.impl;

import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.gen.IChunkGenerator;

/**
 * Custom WorldType for BicBiomeCraft.
 *
 * Migrated to 1.13.2:
 * - getChunkGenerator -> createChunkGenerator (via IForgeWorldType)
 * - IChunkGenerator is now generic: IChunkGenerator<?>
 *
 * When a player selects "BicBiomeCraft" as the world type during world creation,
 * this provides our custom BicChunkProvider which enables per-position terrain
 * height variation within a single biome ID.
 */
public class BicWorldType extends WorldType {

    public static BicWorldType INSTANCE;

    public BicWorldType() {
        super("BicBiomeCraft");
    }

    /**
     * Provides our custom chunk generator.
     * In 1.13.2, this is createChunkGenerator from IForgeWorldType.
     */
    @Override
    public IChunkGenerator<?> createChunkGenerator(World world) {
        return new BicChunkProvider(world, world.getSeed(), world.getWorldInfo().isMapFeaturesEnabled());
    }

    public static void register() {
        if (INSTANCE == null) {
            INSTANCE = new BicWorldType();
            System.out.println("[BicBiomeCraft] Registered custom WorldType 'BicBiomeCraft' "
                + "(ID " + INSTANCE.getId() + ")");
        }
    }
}
