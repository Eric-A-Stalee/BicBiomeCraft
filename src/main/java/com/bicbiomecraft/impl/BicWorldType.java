package com.bicbiomecraft.impl;

import net.minecraft.world.WorldType;

/**
 * Custom WorldType for BicBiomeCraft.
 *
 * Migrated to 1.14.4:
 * - createChunkGenerator(World) removed from WorldType
 * - In 1.14.4, WorldType controls chunk generation via
 *   IForgeWorldType.createChunkGenerator() which returns ChunkGenerator<?>
 * - For now, we register the WorldType but use vanilla chunk generation.
 *   BicBiomeCraft biomes provide their own depth/scale values which the
 *   vanilla OverworldChunkGenerator respects.
 *
 * TODO: Override createChunkGenerator to provide custom BicChunkProvider
 * once it is reimplemented for the 1.14.4 ChunkGenerator API.
 */
public class BicWorldType extends WorldType {

    public static BicWorldType INSTANCE;

    public BicWorldType() {
        super("BicBiomeCraft");
    }

    public static void register() {
        if (INSTANCE == null) {
            INSTANCE = new BicWorldType();
            System.out.println("[BicBiomeCraft] Registered custom WorldType 'BicBiomeCraft' "
                + "(ID " + INSTANCE.getId() + ")");
        }
    }
}
