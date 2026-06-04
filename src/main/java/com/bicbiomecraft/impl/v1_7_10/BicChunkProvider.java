package com.bicbiomecraft.impl.v1_7_10;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.MathHelper;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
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
import net.minecraftforge.fml.common.eventhandler.Event.*;
import net.minecraftforge.event.terraingen.*;

/**
 * Custom chunk provider for BicBiomeCraft that enables per-position terrain height
 * variation within a single biome ID.
 *
 * Migrated from 1.7.10 to 1.8.9:
 * - Block[] replaced with ChunkPrimer for terrain generation
 * - BlockPos used for world interactions in populate()
 * - IChunkProvider contract changes (provideChunk signature, etc.)
 * - SRG names resolved to MCP names
 * - ChunkPosition replaced with BlockPos
 * - getBiomeGenForCoords now takes BlockPos
 * - getWorldChunkManager() replaced with getWorldChunkManager() (same in 1.8.9, renamed to getBiomeProvider in 1.9+)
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
    private final float[] terrainBuf = new float[2];
    private double[] stoneNoise = new double[256];

    private MapGenBase caveGenerator = new MapGenCaves();
    private MapGenStronghold strongholdGenerator = new MapGenStronghold();
    private MapGenVillage villageGenerator = new MapGenVillage();
    private MapGenMineshaft mineshaftGenerator = new MapGenMineshaft();
    private MapGenScatteredFeature scatteredFeatureGenerator = new BicScatteredFeature();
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
     * Generates the shape of the terrain for a chunk using ChunkPrimer (1.8.9 API).
     */
    public void generateTerrainShape(int chunkX4, int chunkZ4, ChunkPrimer primer) {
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
                            double d14 = 0.25D;
                            double d16 = (d11 - d10) * d14;
                            double d15 = d10 - d16;

                            for (int k3 = 0; k3 < 4; ++k3) {
                                if ((d15 += d16) > 0.0D) {
                                    primer.setBlockState(i3 + k * 4, k2 * 8 + l2, k3 + j1 * 4,
                                        Blocks.stone.getDefaultState());
                                } else if (k2 * 8 + l2 < seaLevel) {
                                    primer.setBlockState(i3 + k * 4, k2 * 8 + l2, k3 + j1 * 4,
                                        Blocks.water.getDefaultState());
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
     * For ParameterizedBiome instances, rootHeight and heightVariation
     * are read from BicTerrainNoise (position-based) instead of from the biome's
     * static fields.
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

                float centerRootHeight;
                if (centerBiome instanceof ParameterizedBiome) {
                    int centerBlockX = (noiseX + gridX) * 4;
                    int centerBlockZ = (noiseZ + gridZ) * 4;
                    centerRootHeight = BicTerrainNoise.getRootHeight(worldSeed, centerBlockX, centerBlockZ);
                } else {
                    centerRootHeight = centerBiome.minHeight;
                }

                for (int dx = -sampleRadius; dx <= sampleRadius; ++dx) {
                    for (int dz = -sampleRadius; dz <= sampleRadius; ++dz) {
                        BiomeGenBase sampleBiome = this.biomesForGeneration[gridX + dx + 2 + (gridZ + dz + 2) * 10];

                        float sampleRootHeight;
                        float sampleHeightVariation;

                        if (sampleBiome instanceof ParameterizedBiome) {
                            int sampleBlockX = (noiseX + gridX + dx) * 4;
                            int sampleBlockZ = (noiseZ + gridZ + dz) * 4;

                            BicTerrainNoise.getTerrainValues(worldSeed, sampleBlockX, sampleBlockZ, terrainBuf);
                            sampleRootHeight = terrainBuf[0];
                            sampleHeightVariation = terrainBuf[1];
                        } else {
                            sampleRootHeight = sampleBiome.minHeight;
                            sampleHeightVariation = sampleBiome.maxHeight;
                        }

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

    public void replaceBlocksForBiome(int chunkX, int chunkZ, ChunkPrimer primer, BiomeGenBase[] biomes) {
        double d0 = 0.03125D;
        this.stoneNoise = this.surfaceNoise.func_151599_a(this.stoneNoise,
            (double)(chunkX * 16), (double)(chunkZ * 16), 16, 16, d0 * 2.0D, d0 * 2.0D, 1.0D);

        for (int k = 0; k < 16; ++k) {
            for (int l = 0; l < 16; ++l) {
                BiomeGenBase biome = biomes[l + k * 16];
                biome.genTerrainBlocks(this.worldObj, this.rand, primer,
                    chunkX * 16 + k, chunkZ * 16 + l, this.stoneNoise[l + k * 16]);
            }
        }
    }

    // =========================================================================
    // IChunkProvider implementation
    // =========================================================================

    @Override
    public Chunk provideChunk(int chunkX, int chunkZ) {
        this.rand.setSeed((long)chunkX * 341873128712L + (long)chunkZ * 132897987541L);
        ChunkPrimer primer = new ChunkPrimer();

        this.generateTerrainShape(chunkX, chunkZ, primer);
        this.biomesForGeneration = this.worldObj.getWorldChunkManager()
            .loadBlockGeneratorData(this.biomesForGeneration, chunkX * 16, chunkZ * 16, 16, 16);
        this.replaceBlocksForBiome(chunkX, chunkZ, primer, this.biomesForGeneration);

        this.caveGenerator.generate(this, this.worldObj, chunkX, chunkZ, primer);
        this.ravineGenerator.generate(this, this.worldObj, chunkX, chunkZ, primer);

        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.generate(this, this.worldObj, chunkX, chunkZ, primer);
            this.villageGenerator.generate(this, this.worldObj, chunkX, chunkZ, primer);
            this.strongholdGenerator.generate(this, this.worldObj, chunkX, chunkZ, primer);
            this.scatteredFeatureGenerator.generate(this, this.worldObj, chunkX, chunkZ, primer);
        }

        Chunk chunk = new Chunk(this.worldObj, primer, chunkX, chunkZ);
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
        BlockPos chunkCorner = new BlockPos(k, 0, l);
        BiomeGenBase biome = this.worldObj.getBiomeGenForCoords(chunkCorner.add(16, 0, 16));
        this.rand.setSeed(this.worldObj.getSeed());
        long i1 = this.rand.nextLong() / 2L * 2L + 1L;
        long j1 = this.rand.nextLong() / 2L * 2L + 1L;
        this.rand.setSeed((long)chunkX * i1 + (long)chunkZ * j1 ^ this.worldObj.getSeed());
        boolean hasVillage = false;

        MinecraftForge.EVENT_BUS.post(new PopulateChunkEvent.Pre(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage));

        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.generateStructure(this.worldObj, this.rand, new net.minecraft.world.ChunkCoordIntPair(chunkX, chunkZ));
            hasVillage = this.villageGenerator.generateStructure(this.worldObj, this.rand, new net.minecraft.world.ChunkCoordIntPair(chunkX, chunkZ));
            this.strongholdGenerator.generateStructure(this.worldObj, this.rand, new net.minecraft.world.ChunkCoordIntPair(chunkX, chunkZ));
            this.scatteredFeatureGenerator.generateStructure(this.worldObj, this.rand, new net.minecraft.world.ChunkCoordIntPair(chunkX, chunkZ));
        }

        if (biome != BiomeGenBase.desert && biome != BiomeGenBase.desertHills && !hasVillage
            && this.rand.nextInt(4) == 0
            && TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, LAKE)) {
            int lx = k + this.rand.nextInt(16) + 8;
            int ly = this.rand.nextInt(256);
            int lz = l + this.rand.nextInt(16) + 8;
            (new WorldGenLakes(Blocks.water)).generate(this.worldObj, this.rand, new BlockPos(lx, ly, lz));
        }

        if (TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, LAVA)
            && !hasVillage && this.rand.nextInt(8) == 0) {
            int lx = k + this.rand.nextInt(16) + 8;
            int ly = this.rand.nextInt(this.rand.nextInt(248) + 8);
            int lz = l + this.rand.nextInt(16) + 8;
            if (ly < 63 || this.rand.nextInt(10) == 0) {
                (new WorldGenLakes(Blocks.lava)).generate(this.worldObj, this.rand, new BlockPos(lx, ly, lz));
            }
        }

        boolean doGen = TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, DUNGEON);
        for (int d = 0; doGen && d < 8; ++d) {
            int dx = k + this.rand.nextInt(16) + 8;
            int dy = this.rand.nextInt(256);
            int dz = l + this.rand.nextInt(16) + 8;
            (new WorldGenDungeons()).generate(this.worldObj, this.rand, new BlockPos(dx, dy, dz));
        }

        biome.decorate(this.worldObj, this.rand, chunkCorner);
        if (TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, ANIMALS)) {
            SpawnerAnimals.performWorldGenSpawning(this.worldObj, biome, k + 8, l + 8, 16, 16, this.rand);
        }
        k += 8;
        l += 8;

        doGen = TerrainGen.populate(chunkProvider, worldObj, rand, chunkX, chunkZ, hasVillage, ICE);
        for (int ix = 0; doGen && ix < 16; ++ix) {
            for (int iz = 0; iz < 16; ++iz) {
                BlockPos precipPos = this.worldObj.getPrecipitationHeight(new BlockPos(k + ix, 0, l + iz));
                BlockPos icePos = precipPos.down();
                if (this.worldObj.canBlockFreezeWater(icePos)) {
                    this.worldObj.setBlockState(icePos, Blocks.ice.getDefaultState(), 2);
                }
                if (this.worldObj.canSnowAt(precipPos, true)) {
                    this.worldObj.setBlockState(precipPos, Blocks.snow_layer.getDefaultState(), 2);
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
    public boolean func_177460_a(IChunkProvider provider, Chunk chunk, int x, int z) {
        return false;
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
    public List getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos) {
        BiomeGenBase biome = this.worldObj.getBiomeGenForCoords(pos);
        return creatureType == EnumCreatureType.MONSTER
            && this.scatteredFeatureGenerator.func_175798_a(pos)
                ? this.scatteredFeatureGenerator.getScatteredFeatureSpawnList()
                : biome.getSpawnableList(creatureType);
    }

    @Override
    public BlockPos getStrongholdGen(World world, String structureName, BlockPos pos) {
        return "Stronghold".equals(structureName) && this.strongholdGenerator != null
            ? this.strongholdGenerator.getClosestStrongholdPos(world, pos)
            : null;
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void recreateStructures(Chunk chunk, int chunkX, int chunkZ) {
        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.generate(this, this.worldObj, chunkX, chunkZ, (ChunkPrimer)null);
            this.villageGenerator.generate(this, this.worldObj, chunkX, chunkZ, (ChunkPrimer)null);
            this.strongholdGenerator.generate(this, this.worldObj, chunkX, chunkZ, (ChunkPrimer)null);
            this.scatteredFeatureGenerator.generate(this, this.worldObj, chunkX, chunkZ, (ChunkPrimer)null);
        }
    }

    @Override
    public Chunk provideChunk(BlockPos pos) {
        return this.provideChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
}
