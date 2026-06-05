package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.MinableFeature;
import net.minecraft.world.gen.feature.MinableConfig;

import java.util.Random;

/**
 * Handles ore generation for all 8 materials.
 * Consolidated from: mod_tungGeneration.java and BiomeDecoratorBicBiome.java (V7.0)
 *
 * Original (BiomeOreGeneration.java, PoisenFox-1.7.10) generated all ores at the
 * same random XYZ position per iteration and used a switch with no break statements,
 * causing Nether case to fall through into the Overworld case.  Both bugs are fixed here.
 *
 * Original generated 100 iterations/chunk placing every ore simultaneously (effectively
 * ~100 veins each, very overpowered).  MaterialDefinitions.ALL preserves the per-material
 * values (30 veins/chunk) which may be rebalanced later.
 *
 * Register via {@link #register()} during postInit.
 */
public class ModWorldGen implements IWorldGenerator {

    public static void register() {
        GameRegistry.registerWorldGenerator(new ModWorldGen(), 0);
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world,
                         IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
        switch (world.provider.getDimension()) {
            case 0:
                generateOverworld(random, chunkX * 16, chunkZ * 16, world);
                break;
            case -1:
                generateNether(random, chunkX * 16, chunkZ * 16, world);
                break;
            default:
                break;
        }
    }

    // -------------------------------------------------------------------------
    // Overworld ore generation
    // -------------------------------------------------------------------------

    private void generateOverworld(Random rand, int worldX, int worldZ, World world) {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            MaterialDefinition.OreGeneration oreGen = mat.oreGen();
            if (oreGen == null || !oreGen.spawnsInOverworld()) continue;

            if (oreGen.biomeGated()) {
                net.minecraft.world.biome.Biome biome = world.getBiome(new net.minecraft.util.math.BlockPos(worldX + 8, 0, worldZ + 8));
                if (!(biome instanceof ParameterizedBiome)) continue;
                BiomeType type = ((ParameterizedBiome) biome).getDefinition().type();
                if (type != BiomeType.DEATH) continue;
            }

            Block oreBlock = ModBlocks.get(mat.id() + "_ore");
            if (oreBlock == null) {
                System.err.println("[BicBiomeCraft] WARNING: Skipping overworld ore gen for " + mat.id() + " — ore block not found");
                continue;
            }

            int veinsPerChunk = oreGen.veinsPerChunk();
            int veinSize      = oreGen.veinSize();
            int minY          = oreGen.minY();
            int maxY          = oreGen.maxY();
            int yRange        = Math.max(1, maxY - minY);

            for (int i = 0; i < veinsPerChunk; i++) {
                int x = worldX + rand.nextInt(16);
                int y = minY   + rand.nextInt(yRange);
                int z = worldZ + rand.nextInt(16);
                new MinableFeature().func_212245_a(world, null, rand, new net.minecraft.util.math.BlockPos(x, y, z), new MinableConfig(MinableConfig.IS_ROCK, oreBlock.getDefaultState(), veinSize));
            }
        }
    }

    // -------------------------------------------------------------------------
    // Nether ore generation
    // -------------------------------------------------------------------------

    private void generateNether(Random rand, int worldX, int worldZ, World world) {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            MaterialDefinition.OreGeneration oreGen = mat.oreGen();
            if (oreGen == null || !oreGen.spawnsInNether()) continue;

            Block oreBlock = ModBlocks.get(mat.id() + "_ore");
            if (oreBlock == null) {
                System.err.println("[BicBiomeCraft] WARNING: Skipping nether ore gen for " + mat.id() + " — ore block not found");
                continue;
            }

            int veinsPerChunk = oreGen.veinsPerChunk();
            int veinSize      = oreGen.veinSize();
            int minY          = oreGen.minY();
            int maxY          = oreGen.maxY();
            int yRange        = Math.max(1, maxY - minY);

            for (int i = 0; i < veinsPerChunk; i++) {
                int x = worldX + rand.nextInt(16);
                int y = minY   + rand.nextInt(yRange);
                int z = worldZ + rand.nextInt(16);
                new MinableFeature().func_212245_a(world, null, rand, new net.minecraft.util.math.BlockPos(x, y, z), new MinableConfig(MinableConfig.IS_ROCK, oreBlock.getDefaultState(), veinSize));
            }
        }
    }
}
