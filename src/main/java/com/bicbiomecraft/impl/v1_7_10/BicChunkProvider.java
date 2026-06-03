package com.bicbiomecraft.impl.v1_7_10;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderGenerate;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.MapGenCaves;
import net.minecraft.world.gen.MapGenRavine;
import net.minecraft.world.gen.NoiseGenerator;
import net.minecraft.world.gen.NoiseGeneratorOctaves;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraft.world.gen.feature.WorldGenDungeons;
import net.minecraft.world.gen.feature.WorldGenLakes;
import net.minecraft.world.gen.structure.MapGenMineshaft;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import net.minecraft.world.gen.structure.MapGenStronghold;
import net.minecraft.world.gen.structure.MapGenVillage;

import static net.minecraftforge.event.terraingen.InitMapGenEvent.EventType.*;
import static net.minecraftforge.event.terraingen.PopulateChunkEvent.Populate.EventType.*;
import net.minecraftforge.common.*;
import cpw.mods.fml.common.eventhandler.Event.*;
import net.minecraftforge.event.terraingen.*;

/**
 * Custom chunk provider for BicBiomeCraft that enables per-position terrain height
 * variation within a single biome ID.
 *
 * This is a modified copy of ChunkProviderGenerate with one critical change:
 * In the noise field initialization (initializeNoiseField), instead of reading
 * rootHeight/heightVariation from BiomeGenBase fields, we consult BicTerrainNoise
 * which returns position-based height values driven by a separate noise layer.
 *
 * For non-BicBiomeCraft biomes (vanilla biomes), it falls back to the standard
 * field-based height so vanilla terrain is preserved in mixed worlds.
 *
 * This approach is how mods like Biomes O' Plenty, Highlands, and RTG achieve
 * custom terrain in 1.7.10 — by providing a custom WorldType with a custom
 * IChunkProvider via WorldType.getChunkGenerator().
 */
public class BicChunkProvider implements IChunkProvider {

    private Random rand;
    private NoiseGeneratorOctaves noiseGen1;
    private NoiseGeneratorOctaves noiseGen2;
    private NoiseGeneratorOctaves noiseGen3;
    private NoiseGeneratorPerlin surfaceNoise;
    public NoiseGeneratorOctaves noiseGen5;
    public NoiseGeneratorOctaves noiseGen6;
    public NoiseGeneratorOctaves mobSpawnerNoise;

    private World worldObj;
    private final boolean mapFeaturesEnabled;
    private WorldType worldType;
    private long worldSeed;

    private final double[] noiseField;
    private final float[] parabolicField;
    private double[] stoneNoise = new double[256];

    private MapGenBase caveGenerator = new MapGenCaves();
    private MapGenStronghold strongholdGenerator = new MapGenStronghold();
    private MapGenVillage villageGenerator = new MapGenVillage();
    private MapGenMineshaft mineshaftGenerator = new MapGenMineshaft();
    private MapGenScatteredFeature scatteredFeatureGenerator = new MapGenScatteredFeature();
    private MapGenBase ravineGenerator = new MapGenRavine();

    private BiomeGenBase[] biomesForGeneration;

    double[] noise3;
    double[] noise1;
    double[] noise2;
    double[] noise6;

    public BicChunkProvider(World world, long seed, boolean features) {
        this.worldObj = world;
        this.mapFeaturesEnabled = features;
        this.worldType = world.getWorldInfo().getTerrainType();
        this.worldSeed = seed;
        this.rand = new Random(seed);

        this.noiseGen1 = new NoiseGeneratorOctaves(this.rand, 16);
        this.noiseGen2 = new NoiseGeneratorOctaves(this.rand, 16);
        this.noiseGen3 = new NoiseGeneratorOctaves(this.rand, 8);
        this.surfaceNoise = new NoiseGeneratorPerlin(this.rand, 4);
        this.noiseGen5 = new NoiseGeneratorOctaves(this.rand, 10);
        this.noiseGen6 = new NoiseGeneratorOctaves(this.rand, 16);
        this.mobSpawnerNoise = new NoiseGeneratorOctaves(this.rand, 8);

        this.noiseField = new double[825];
        this.parabolicField = new float[25];

        for (int j = -2; j <= 2; ++j) {
            for (int k = -2; k <= 2; ++k) {
                float f = 10.0F / MathHelper.sqrt_float((float)(j * j + k * k) + 0.2F);
                this.parabolicField[j + 2 + (k + 2) * 5] = f;
            }
        }

        NoiseGenerator[] noiseGens = {noiseGen1, noiseGen2, noiseGen3, surfaceNoise, noiseGen5, noiseGen6, mobSpawnerNoise};
        noiseGens = TerrainGen.getModdedNoiseGenerators(world, this.rand, noiseGens);
        this.noiseGen1 = (NoiseGeneratorOctaves)noiseGens[0];
        this.noiseGen2 = (NoiseGeneratorOctaves)noiseGens[1];
        this.noiseGen3 = (NoiseGeneratorOctaves)noiseGens[2];
        this.surfaceNoise = (NoiseGeneratorPerlin)noiseGens[3];
        this.noiseGen5 = (NoiseGeneratorOctaves)noiseGens[4];
        this.noiseGen6 = (NoiseGeneratorOctaves)noiseGens[5];
        this.mobSpawnerNoise = (NoiseGeneratorOctaves)noiseGens[6];

        this.caveGenerator = TerrainGen.getModdedMapGen(this.caveGenerator, CAVE);
        this.strongholdGenerator = (MapGenStronghold) TerrainGen.getModdedMapGen(this.strongholdGenerator, STRONGHOLD);
        this.villageGenerator = (MapGenVillage) TerrainGen.getModdedMapGen(this.villageGenerator, VILLAGE);
        this.mineshaftGenerator = (MapGenMineshaft) TerrainGen.getModdedMapGen(this.mineshaftGenerator, MINESHAFT);
        this.scatteredFeatureGenerator = (MapGenScatteredFeature) TerrainGen.getModdedMapGen(this.scatteredFeatureGenerator, SCATTERED_FEATURE);
        this.ravineGenerator = TerrainGen.getModdedMapGen(this.ravineGenerator, RAVINE);
    }

    // =========================================================================
    // Terrain shape generation (the critical override)
    // =========================================================================

    /**
     * Generates the shape of the terrain for a chunk.
     * Identical to ChunkProviderGenerate.func_147424_a except it calls our
     * custom initializeNoiseField.
     */
    public void generateTerrainShape(int chunkX4, int chunkZ4, Block[] blocks) {
        byte seaLevel = 63;
        this.biomesForGeneration = this.worldObj.getWorldChunkManager()
            .getBiomesForGeneration(this.biomesForGeneration, chunkX4 * 4 - 2, chunkZ4 * 4 - 2, 10, 10);
        this.initializeNoiseField(chunkX4 * 4, 0, chunkZ4 * 4);

        for (int k = 0; k < 4; ++k) {
            int l = k * 5;
            int i1 = (k + 1) * 5;

            for (int j1 = 0; j1 < 4; ++j1) {
                int k1 = (l + j1) * 33;
                int l1 = (l + j1 + 1) * 33;
                int i2 = (i1 + j1) * 33;
                int j2 = (i1 + j1 + 1) * 33;

                for (int k2 = 0; k2 < 32; ++k2) {
                    double d0 = 0.125D;
                    double d1 = this.noiseField[k1 + k2];
                    double d2 = this.noiseField[l1 + k2];
                    double d3 = this.noiseField[i2 + k2];
                    double d4 = this.noiseField[j2 + k2];
                    double d5 = (this.noiseField[k1 + k2 + 1] - d1) * d0;
                    double d6 = (this.noiseField[l1 + k2 + 1] - d2) * d0;
                    double d7 = (this.noiseField[i2 + k2 + 1] - d3) * d0;
                    double d8 = (this.noiseField[j2 + k2 + 1] - d4) * d0;

                    for (int l2 = 0; l2 < 8; ++l2) {
                        double d9 = 0.25D;
                        double d10 = d1;
                        double d11 = d2;
                        double d12 = (d3 - d1) * d9;
                        double d13 = (d4 - d2) * d9;

                        for (int i3 = 0; i3 < 4; ++i3) {
                            int j3 = i3 + k * 4 << 12 | 0 + j1 * 4 << 8 | k2 * 8 + l2;
                            short short1 = 256;
                            j3 -= short1;
                            double d14 = 0.25D;
                            double d16 = (d11 - d10) * d14;
                            double d15 = d10 - d16;

                            for (int k3 = 0; k3 < 4; ++k3) {
                                if ((d15 += d16) > 0.0D) {
                                    blocks[j3 += short1] = Blocks.stone;
                                } else if (k2 * 8 + l2 < seaLevel) {
                                    blocks[j3 += short1] = Blocks.water;
                                } else {
                                    blocks[j3 += short1] = null;
                                }
                            }

                            d10 += d12;
                            d11 += d13;
                        }

                        d1 += d5;
                        d2 += d6;
                        d3 += d7;
                        d4 += d8;
                    }
                }
            }
        }
    }

    /**
     * THE KEY MODIFICATION: Initialize the 3D noise field for terrain generation.
     *
     * This is based on ChunkProviderGenerate.func_147423_a but with the critical
     * difference that for ParameterizedBiome instances, rootHeight and heightVariation
     * are read from BicTerrainNoise (position-based) instead of from the biome's
     * static fields.
     *
     * The noise field grid is 5x5 horizontally (each cell = 4 blocks) and 33 vertically
     * (each cell = 8 blocks), covering 16x256x16 blocks per chunk.
     *
     * @param noiseX Noise X origin (chunkX * 4)
     * @param noiseY Noise Y origin (always 0)
     * @param noiseZ Noise Z origin (chunkZ * 4)
     */
    private void initializeNoiseField(int noiseX, int noiseY, int noiseZ) {
        this.noise6 = this.noiseGen6.generateNoiseOctaves(this.noise6, noiseX, noiseZ, 5, 5, 200.0D, 200.0D, 0.5D);
        this.noise3 = this.noiseGen3.generateNoiseOctaves(this.noise3, noiseX, noiseY, noiseZ, 5, 33, 5, 8.555150000000001D, 4.277575000000001D, 8.555150000000001D);
        this.noise1 = this.noiseGen1.generateNoiseOctaves(this.noise1, noiseX, noiseY, noiseZ, 5, 33, 5, 684.412D, 684.412D, 684.412D);
        this.noise2 = this.noiseGen2.generateNoiseOctaves(this.noise2, noiseX, noiseY, noiseZ, 5, 33, 5, 684.412D, 684.412D, 684.412D);

        int noiseIndex = 0;
        int heightNoiseIndex = 0;

        for (int gridX = 0; gridX < 5; ++gridX) {
            for (int gridZ = 0; gridZ < 5; ++gridZ) {
                float totalVariation = 0.0F;
                float totalHeight = 0.0F;
                float totalWeight = 0.0F;
                byte sampleRadius = 2;
                BiomeGenBase centerBiome = this.biomesForGeneration[gridX + 2 + (gridZ + 2) * 10];

                // Get the center position's noise-derived height for the weight comparison
                float centerRootHeight;
                if (centerBiome instanceof ParameterizedBiome) {
                    int centerBlockX = (noiseX + gridX) * 4;
                    int centerBlockZ = (noiseZ + gridZ) * 4;
                    centerRootHeight = BicTerrainNoise.getRootHeight(worldSeed, centerBlockX, centerBlockZ);
                } else {
                    centerRootHeight = centerBiome.rootHeight;
                }

                for (int dx = -sampleRadius; dx <= sampleRadius; ++dx) {
                    for (int dz = -sampleRadius; dz <= sampleRadius; ++dz) {
                        BiomeGenBase sampleBiome = this.biomesForGeneration[gridX + dx + 2 + (gridZ + dz + 2) * 10];

                        // === THE CRITICAL CHANGE ===
                        // For BicBiomeCraft biomes, use position-based height from noise.
                        // For vanilla biomes, fall back to standard field access.
                        float sampleRootHeight;
                        float sampleHeightVariation;

                        if (sampleBiome instanceof ParameterizedBiome) {
                            // Convert noise grid coordinates back to approximate block coordinates
                            // noiseX/noiseZ are in noise-grid units (1 unit = 4 blocks before the
                            // biome sampling expansion). The biome grid was fetched at
                            // (chunkX*4 - 2, chunkZ*4 - 2) with size 10x10, so sample position:
                            int sampleBlockX = (noiseX + gridX + dx) * 4;
                            int sampleBlockZ = (noiseZ + gridZ + dz) * 4;

                            sampleRootHeight = BicTerrainNoise.getRootHeight(worldSeed, sampleBlockX, sampleBlockZ);
                            sampleHeightVariation = BicTerrainNoise.getHeightVariation(worldSeed, sampleBlockX, sampleBlockZ);
                        } else {
                            sampleRootHeight = sampleBiome.rootHeight;
                            sampleHeightVariation = sampleBiome.heightVariation;
                        }

                        // Amplified world type support
                        if (this.worldType == WorldType.AMPLIFIED && sampleRootHeight > 0.0F) {
                            sampleRootHeight = 1.0F + sampleRootHeight * 2.0F;
                            sampleHeightVariation = 1.0F + sampleHeightVariation * 4.0F;
                        }

                        float weight = this.parabolicField[dx + 2 + (dz + 2) * 5] / (sampleRootHeight + 2.0F);

                        if (sampleRootHeight > centerRootHeight) {
                            weight /= 2.0F;
                        }

                        totalVariation += sampleHeightVariation * weight;
                        totalHeight += sampleRootHeight * weight;
                        totalWeight += weight;
                    }
                }

                totalVariation /= totalWeight;
                totalHeight /= totalWeight;
                totalVariation = totalVariation * 0.9F + 0.1F;
                totalHeight = (totalHeight * 4.0F - 1.0F) / 8.0F;

                double depthNoise = this.noise6[heightNoiseIndex] / 8000.0D;

                if (depthNoise < 0.0D) {
                    depthNoise = -depthNoise * 0.3D;
                }

                depthNoise = depthNoise * 3.0D - 2.0D;

                if (depthNoise < 0.0D) {
                    depthNoise /= 2.0D;
                    if (depthNoise < -1.0D) {
                        depthNoise = -1.0D;
                    }
                    depthNoise /= 1.4D;
                    depthNoise /= 2.0D;
                } else {
                    if (depthNoise > 1.0D) {
                        depthNoise = 1.0D;
                    }
                    depthNoise /= 8.0D;
                }

                ++heightNoiseIndex;
                double baseOffset = (double) totalHeight;
                double variationScale = (double) totalVariation;
                baseOffset += depthNoise * 0.2D;
                baseOffset = baseOffset * 8.5D / 8.0D;
                double columnCenter = 8.5D + baseOffset * 4.0D;

                for (int y = 0; y < 33; ++y) {
                    double heightFactor = ((double)y - columnCenter) * 12.0D * 128.0D / 256.0D / variationScale;

                    if (heightFactor < 0.0D) {
                        heightFactor *= 4.0D;
                    }

                    double lowerNoise = this.noise1[noiseIndex] / 512.0D;
                    double upperNoise = this.noise2[noiseIndex] / 512.0D;
                    double interpNoise = (this.noise3[noiseIndex] / 10.0D + 1.0D) / 2.0D;
                    double density = MathHelper.denormalizeClamp(lowerNoise, upperNoise, interpNoise) - heightFactor;

                    if (y > 29) {
                        double fade = (double)((float)(y - 29) / 3.0F);
                        density = density * (1.0D - fade) + -10.0D * fade;
                    }

                    this.noiseField[noiseIndex] = density;
                    ++noiseIndex;
                }
            }
        }
    }

    // =========================================================================
    // Surface block replacement (delegates to biome like vanilla)
    // =========================================================================

    public void replaceBlocksForBiome(int chunkX, int chunkZ, Block[] blocks, byte[] meta, BiomeGenBase[] biomes) {
        ChunkProviderEvent.ReplaceBiomeBlocks event = new ChunkProviderEvent.ReplaceBiomeBlocks(
            this, chunkX, chunkZ, blocks, meta, biomes, this.worldObj);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.getResult() == Result.DENY) return;

        double d0 = 0.03125D;
        this.stoneNoise = this.surfaceNoise.func_151599_a(this.stoneNoise,
            (double)(chunkX * 16), (double)(chunkZ * 16), 16, 16, d0 * 2.0D, d0 * 2.0D, 1.0D);

        for (int k = 0; k < 16; ++k) {
            for (int l = 0; l < 16; ++l) {
                BiomeGenBase biome = biomes[l + k * 16];
                biome.genTerrainBlocks(this.worldObj, this.rand, blocks, meta,
                    chunkX * 16 + k, chunkZ * 16 + l, this.stoneNoise[l + k * 16]);
            }
        }
    }

    // =========================================================================
    // IChunkProvider implementation
    // =========================================================================

    @Override
    public Chunk loadChunk(int x, int z) {
        return this.provideChunk(x, z);
    }

    @Override
    public Chunk provideChunk(int chunkX, int chunkZ) {
        this.rand.setSeed((long)chunkX * 341873128712L + (long)chunkZ * 132897987541L);
        Block[] blocks = new Block[65536];
        byte[] meta = new byte[65536];

        this.generateTerrainShape(chunkX, chunkZ, blocks);
        this.biomesForGeneration = this.worldObj.getWorldChunkManager()
            .loadBlockGeneratorData(this.biomesForGeneration, chunkX * 16, chunkZ * 16, 16, 16);
        this.replaceBlocksForBiome(chunkX, chunkZ, blocks, meta, this.biomesForGeneration);

        this.caveGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, blocks);
        this.ravineGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, blocks);

        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, blocks);
            this.villageGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, blocks);
            this.strongholdGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, blocks);
            this.scatteredFeatureGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, blocks);
        }

        Chunk chunk = new Chunk(this.worldObj, blocks, meta, chunkX, chunkZ);
        byte[] biomeArray = chunk.getBiomeArray();

        for (int k = 0; k < biomeArray.length; ++k) {
            biomeArray[k] = (byte)this.biomesForGeneration[k].biomeID;
        }

        chunk.generateSkylightMap();
        return chunk;
    }

    @Override
    public void populate(IChunkProvider chunkProvider, int chunkX, int chunkZ) {
        BlockFalling.fallInstantly = true;
        int k = chunkX * 16;
        int l = chunkZ * 16;
        BiomeGenBase biome = this.worldObj.getBiomeGenForCoords(k + 16, l + 16);
        this.rand.setSeed(this.worldObj.getSeed());
        long i1 = this.rand.nextLong() / 2L * 2L + 1L;
        long j1 = this.rand.nextLong() / 2L * 2L + 1L;
        this.rand.setSeed((long)chunkX * i1 + (long)chunkZ * j1 ^ this.worldObj.getSeed());
        boolean hasVillage = false;

        MinecraftForge.EVENT_BUS.post(new PopulateChunkEvent.Pre(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage));

        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.generateStructuresInChunk(this.worldObj, this.rand, chunkX, chunkZ);
            hasVillage = this.villageGenerator.generateStructuresInChunk(this.worldObj, this.rand, chunkX, chunkZ);
            this.strongholdGenerator.generateStructuresInChunk(this.worldObj, this.rand, chunkX, chunkZ);
            this.scatteredFeatureGenerator.generateStructuresInChunk(this.worldObj, this.rand, chunkX, chunkZ);
        }

        int k1;
        int l1;
        int i2;

        if (biome != BiomeGenBase.desert && biome != BiomeGenBase.desertHills && !hasVillage
            && this.rand.nextInt(4) == 0
            && TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, LAKE)) {
            k1 = k + this.rand.nextInt(16) + 8;
            l1 = this.rand.nextInt(256);
            i2 = l + this.rand.nextInt(16) + 8;
            (new WorldGenLakes(Blocks.water)).generate(this.worldObj, this.rand, k1, l1, i2);
        }

        if (TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, LAVA)
            && !hasVillage && this.rand.nextInt(8) == 0) {
            k1 = k + this.rand.nextInt(16) + 8;
            l1 = this.rand.nextInt(this.rand.nextInt(248) + 8);
            i2 = l + this.rand.nextInt(16) + 8;
            if (l1 < 63 || this.rand.nextInt(10) == 0) {
                (new WorldGenLakes(Blocks.lava)).generate(this.worldObj, this.rand, k1, l1, i2);
            }
        }

        boolean doGen = TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, DUNGEON);
        for (k1 = 0; doGen && k1 < 8; ++k1) {
            l1 = k + this.rand.nextInt(16) + 8;
            i2 = this.rand.nextInt(256);
            int j2 = l + this.rand.nextInt(16) + 8;
            (new WorldGenDungeons()).generate(this.worldObj, this.rand, l1, i2, j2);
        }

        biome.decorate(this.worldObj, this.rand, k, l);
        if (TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, ANIMALS)) {
            SpawnerAnimals.performWorldGenSpawning(this.worldObj, biome, k + 8, l + 8, 16, 16, this.rand);
        }
        k += 8;
        l += 8;

        doGen = TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, ICE);
        for (k1 = 0; doGen && k1 < 16; ++k1) {
            for (l1 = 0; l1 < 16; ++l1) {
                i2 = this.worldObj.getPrecipitationHeight(k + k1, l + l1);
                if (this.worldObj.isBlockFreezable(k1 + k, i2 - 1, l1 + l)) {
                    this.worldObj.setBlock(k1 + k, i2 - 1, l1 + l, Blocks.ice, 0, 2);
                }
                if (this.worldObj.func_147478_e(k1 + k, i2, l1 + l, true)) {
                    this.worldObj.setBlock(k1 + k, i2, l1 + l, Blocks.snow_layer, 0, 2);
                }
            }
        }

        MinecraftForge.EVENT_BUS.post(new PopulateChunkEvent.Post(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage));
        BlockFalling.fallInstantly = false;
    }

    @Override
    public boolean chunkExists(int x, int z) {
        return true;
    }

    @Override
    public boolean saveChunks(boolean flag, IProgressUpdate progress) {
        return true;
    }

    @Override
    public void saveExtraData() {}

    @Override
    public boolean unloadQueuedChunks() {
        return false;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public String makeString() {
        return "BicBiomeCraftLevelSource";
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List getPossibleCreatures(EnumCreatureType creatureType, int x, int y, int z) {
        BiomeGenBase biome = this.worldObj.getBiomeGenForCoords(x, z);
        return creatureType == EnumCreatureType.monster
            && this.scatteredFeatureGenerator.func_143030_a(x, y, z)
                ? this.scatteredFeatureGenerator.getScatteredFeatureSpawnList()
                : biome.getSpawnableList(creatureType);
    }

    @Override
    public ChunkPosition func_147416_a(World world, String structureName, int x, int y, int z) {
        return "Stronghold".equals(structureName) && this.strongholdGenerator != null
            ? this.strongholdGenerator.func_151545_a(world, x, y, z)
            : null;
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void recreateStructures(int chunkX, int chunkZ) {
        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, (Block[])null);
            this.villageGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, (Block[])null);
            this.strongholdGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, (Block[])null);
            this.scatteredFeatureGenerator.func_151539_a(this, this.worldObj, chunkX, chunkZ, (Block[])null);
        }
    }
}
