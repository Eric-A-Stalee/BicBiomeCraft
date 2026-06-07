package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorld;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.GenerationSettings;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.OreFeatureConfig;

import java.util.Random;

/**
 * Custom ore generation for all 8 mod materials.
 *
 * V7.0 reference: mod_tungGeneration.generateSurface() placed ores via
 * WorldGenMinable with per-material vein size, count per chunk, and Y range.
 * Parameters are now data-driven from MaterialDefinition.OreGeneration.
 *
 * In 1.14.4, we use Feature.ORE.place() with OreFeatureConfig, called from
 * ParameterizedBiome.decorate() during the UNDERGROUND_ORES stage. This
 * matches the original approach where BiomeDecoratorBicBiome ran ore gen
 * for every mod biome, with biome-gated ores (Whlopmore, Crevbura, Penoium)
 * restricted to Death/Nether zones.
 *
 * The genStandardOre1 pattern from V7.0 is:
 *   for (veinsPerChunk times):
 *     pick random X in [chunkX, chunkX+16)
 *     pick random Y in [minY, maxY)
 *     pick random Z in [chunkZ, chunkZ+16)
 *     run WorldGenMinable at (X, Y, Z) with veinSize
 *
 * Feature.ORE.place() handles the internal vein shape, so we just need to
 * call it veinsPerChunk times with the right Y range.
 */
public class ModWorldGen {

    /** Cached ore block states, indexed by MaterialDefinitions.ALL position. */
    private static BlockState[] cachedOreStates;
    private static boolean cacheInitialized = false;

    /**
     * Called from ParameterizedBiome.decorate() during UNDERGROUND_ORES stage.
     * Generates all 8 custom ores in the given chunk, respecting biome-gating.
     *
     * @param iworld     the world (WorldGenRegion) -- safe for worker threads
     * @param chunkGen   the chunk generator
     * @param random     the chunk's random source
     * @param chunkX     the chunk's block X origin (pos.getX())
     * @param chunkZ     the chunk's block Z origin (pos.getZ())
     * @param isNetherZone true if the current biome/zone is nether-themed
     *                     (Death biome or NETHER/NETHER_HYBRID zone),
     *                     required for biome-gated ores
     */
    public static void generateOres(IWorld iworld,
                                     ChunkGenerator<? extends GenerationSettings> chunkGen,
                                     Random random, int chunkX, int chunkZ,
                                     boolean isNetherZone) {
        ensureCache();
        if (cachedOreStates == null) return;

        MaterialDefinition[] mats = MaterialDefinitions.ALL;
        for (int i = 0; i < mats.length; i++) {
            MaterialDefinition mat = mats[i];
            MaterialDefinition.OreGeneration oreGen = mat.oreGen();
            if (oreGen == null || !oreGen.spawnsInOverworld()) continue;

            BlockState oreState = cachedOreStates[i];
            if (oreState == null) continue;

            // Biome-gated ores only spawn in nether-themed zones
            // V7.0: Whlopmore, Crevbura, Penoium checked biome instanceof BiomeGenTungDeath
            //        || BiomeGenTNetherJungle || BiomeGenNetherPillar || BiomeGenNetherTriangle
            if (oreGen.biomeGated() && !isNetherZone) continue;

            int veinsPerChunk = oreGen.veinsPerChunk();
            int veinSize = oreGen.veinSize();
            int minY = oreGen.minY();
            int maxY = oreGen.maxY();

            OreFeatureConfig config = new OreFeatureConfig(
                OreFeatureConfig.FillerBlockType.NATURAL_STONE,
                oreState,
                veinSize);

            for (int v = 0; v < veinsPerChunk; v++) {
                int x = chunkX + random.nextInt(16);
                int y = random.nextInt(maxY - minY) + minY;
                int z = chunkZ + random.nextInt(16);
                Feature.ORE.place(iworld, chunkGen, random, new BlockPos(x, y, z), config);
            }
        }
    }

    /**
     * Lazily resolves ore Block references from ModBlocks.oreBlocks and caches
     * their default BlockStates. Must be called after block registration.
     */
    private static void ensureCache() {
        if (cacheInitialized) return;
        cacheInitialized = true;

        Block[] oreBlocks = ModBlocks.oreBlocks;
        if (oreBlocks == null || oreBlocks.length == 0) {
            System.err.println("[BicBiomeCraft] WARNING: No ore blocks registered, ore gen disabled");
            return;
        }

        cachedOreStates = new BlockState[oreBlocks.length];
        for (int i = 0; i < oreBlocks.length; i++) {
            if (oreBlocks[i] != null) {
                cachedOreStates[i] = oreBlocks[i].getDefaultState();
            }
        }

        System.out.println("[BicBiomeCraft] Ore generation cache initialized for " + oreBlocks.length + " ores");
    }

    /**
     * Registration stub -- ore gen is now handled per-biome via decorate().
     */
    public static void register() {
        System.out.println("[BicBiomeCraft] Ore generation will run per-biome during chunk decoration.");
    }
}
