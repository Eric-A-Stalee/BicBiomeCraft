package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.OreFeatureConfig;

import java.util.Random;

/**
 * World generation: ore veins and zone worldgen registration.
 *
 * In 1.16.5, ore generation is handled by our ZoneDecorationFeature which calls
 * generateOres() during chunk decoration. This replaces the 1.12.2 IWorldGenerator
 * approach.
 *
 * Zone worldgen (surface builder, decoration feature, BiomeLoadingEvent) is wired
 * up through ZoneWorldGenHandler.
 */
public class ModWorldGen {

    public static void register() {
        // Register zone worldgen system (surface builder, decoration feature, BiomeLoadingEvent)
        ZoneWorldGenHandler.register();
        System.out.println("[BicBiomeCraft] World gen registration complete.");
    }

    /**
     * Generates custom ore veins within a chunk.
     *
     * Port of V7.0 mod_tungGeneration ore generation:
     * - 8 ore types with varying vein sizes, heights, and frequencies
     * - Biome-gated ores (Whlopmore, Crevbura, Penoium) only in nether zones
     *
     * @param world       the world (ISeedReader for 1.16.5)
     * @param chunkGen    the chunk generator
     * @param random      random source
     * @param chunkX      chunk origin X (block coordinates)
     * @param chunkZ      chunk origin Z (block coordinates)
     * @param isNetherZone true if this chunk is in a nether-themed zone
     */
    public static void generateOres(ISeedReader world, ChunkGenerator chunkGen, Random random,
                                     int chunkX, int chunkZ, boolean isNetherZone) {
        if (ModBlocks.oreBlocks == null) return;

        MaterialDefinition[] mats = MaterialDefinitions.ALL;
        for (int i = 0; i < mats.length && i < ModBlocks.oreBlocks.length; i++) {
            MaterialDefinition mat = mats[i];
            Block oreBlock = ModBlocks.oreBlocks[i];
            if (oreBlock == null) continue;

            MaterialDefinition.OreGeneration oreGen = mat.oreGen();
            if (oreGen == null) continue;
            if (!oreGen.spawnsInOverworld()) continue;

            // Biome-gated ores only spawn in nether zones
            if (oreGen.biomeGated() && !isNetherZone) continue;

            int veinsPerChunk = oreGen.veinsPerChunk();
            int veinSize = oreGen.veinSize();
            int minY = oreGen.minY();
            int maxY = oreGen.maxY();

            for (int v = 0; v < veinsPerChunk; v++) {
                int x = chunkX + random.nextInt(16);
                int y = minY + random.nextInt(maxY - minY);
                int z = chunkZ + random.nextInt(16);
                generateOreVein(world, random, new BlockPos(x, y, z), oreBlock.defaultBlockState(), veinSize);
            }
        }
    }

    /**
     * Places a vein of ore blocks, replacing stone.
     * Simple sphere-scatter approach matching V7.0 WorldGenMinable behavior.
     */
    private static void generateOreVein(ISeedReader world, Random random, BlockPos center,
                                         BlockState oreState, int veinSize) {
        int placed = 0;
        float angle = random.nextFloat() * (float) Math.PI;

        double x1 = center.getX() + Math.sin(angle) * veinSize / 8.0;
        double x2 = center.getX() - Math.sin(angle) * veinSize / 8.0;
        double z1 = center.getZ() + Math.cos(angle) * veinSize / 8.0;
        double z2 = center.getZ() - Math.cos(angle) * veinSize / 8.0;
        double y1 = center.getY() + random.nextInt(3) - 2;
        double y2 = center.getY() + random.nextInt(3) - 2;

        for (int i = 0; i <= veinSize; i++) {
            double progress = (double) i / (double) veinSize;
            double cx = x1 + (x2 - x1) * progress;
            double cy = y1 + (y2 - y1) * progress;
            double cz = z1 + (z2 - z1) * progress;
            double radius = random.nextDouble() * veinSize / 16.0;
            double halfSize = (Math.sin(progress * Math.PI) + 1.0) * radius + 1.0;

            int minX = (int) Math.floor(cx - halfSize);
            int maxX = (int) Math.floor(cx + halfSize);
            int minY = (int) Math.floor(cy - halfSize);
            int maxY = (int) Math.floor(cy + halfSize);
            int minZ = (int) Math.floor(cz - halfSize);
            int maxZ = (int) Math.floor(cz + halfSize);

            for (int bx = minX; bx <= maxX; bx++) {
                double dx = (bx + 0.5 - cx) / halfSize;
                if (dx * dx >= 1.0) continue;
                for (int by = minY; by <= maxY; by++) {
                    double dy = (by + 0.5 - cy) / halfSize;
                    if (dx * dx + dy * dy >= 1.0) continue;
                    for (int bz = minZ; bz <= maxZ; bz++) {
                        double dz = (bz + 0.5 - cz) / halfSize;
                        if (dx * dx + dy * dy + dz * dz >= 1.0) continue;
                        if (by < 0 || by > 255) continue;
                        BlockPos orePos = new BlockPos(bx, by, bz);
                        Block existing = world.getBlockState(orePos).getBlock();
                        if (existing == Blocks.STONE || existing == Blocks.ANDESITE
                                || existing == Blocks.GRANITE || existing == Blocks.DIORITE) {
                            world.setBlock(orePos, oreState, 2);
                            placed++;
                        }
                    }
                }
            }
        }
    }
}
