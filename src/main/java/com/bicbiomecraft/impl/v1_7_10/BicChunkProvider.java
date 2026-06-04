package com.bicbiomecraft.impl.v1_7_10;

import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.MapGenCaves;
import net.minecraft.world.gen.MapGenRavine;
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
 * Custom chunk generator for BicBiomeCraft that enables per-position terrain height
 * variation within a single biome ID.
 *
 * Migrated to 1.9.4:
 * - IChunkProvider split: generation now uses IChunkGenerator
 * - populate() takes (int, int) instead of (IChunkProvider, int, int)
 * - generateStructures() replaces func_177460_a()
 * - Biome.getIdForBiome() replaces biomeID field
 * - getBiomeProvider() replaces getWorldChunkManager()
 * - canBlockFreezeWater -> canBlockFreeze, canSnowAt -> canSnowAtBody
 */
public class BicChunkProvider implements IChunkGenerator {

    private Random rand;
    private NoiseGeneratorOctaves noiseGen1;
    private NoiseGeneratorOctaves noiseGen2;
    private NoiseGeneratorOctaves noiseGen3;
    private NoiseGeneratorPerlin surfaceNoise;
    public NoiseGeneratorOctaves noiseGen5;
    public NoiseGeneratorOctaves noiseGen6;
    public NoiseGeneratorOctaves mobSpawnerNoise;

    private World world;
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

    private Biome[] biomesForGeneration;

    double[] noise3;
    double[] noise1;
    double[] noise2;
    double[] noise6;

    public BicChunkProvider(World world, long seed, boolean features) {
        this.world = world;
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
                float f = 10.0F / MathHelper.sqrt((float)(j * j + k * k) + 0.2F);
                this.parabolicField[j + 2 + (k + 2) * 5] = f;
            }
        }

        InitNoiseGensEvent.ContextOverworld ctx = new InitNoiseGensEvent.ContextOverworld(
                noiseGen1, noiseGen2, noiseGen3, surfaceNoise, noiseGen5, noiseGen6, mobSpawnerNoise);
        ctx = TerrainGen.getModdedNoiseGenerators(world, this.rand, ctx);
        this.noiseGen1 = ctx.getLPerlin1();
        this.noiseGen2 = ctx.getLPerlin2();
        this.noiseGen3 = ctx.getPerlin();
        this.surfaceNoise = ctx.getHeight();
        this.noiseGen5 = ctx.getScale();
        this.noiseGen6 = ctx.getDepth();
        this.mobSpawnerNoise = ctx.getForest();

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

    public void generateTerrainShape(int chunkX4, int chunkZ4, ChunkPrimer primer) {
        byte seaLevel = 63;
        this.biomesForGeneration = this.world.getBiomeProvider()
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
                                        Blocks.STONE.getDefaultState());
                                } else if (k2 * 8 + l2 < seaLevel) {
                                    primer.setBlockState(i3 + k * 4, k2 * 8 + l2, k3 + j1 * 4,
                                        Blocks.WATER.getDefaultState());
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
                Biome centerBiome = this.biomesForGeneration[gridX + 2 + (gridZ + 2) * 10];

                float centerRootHeight;
                if (centerBiome instanceof ParameterizedBiome) {
                    int centerBlockX = (noiseX + gridX) * 4;
                    int centerBlockZ = (noiseZ + gridZ) * 4;
                    centerRootHeight = BicTerrainNoise.getRootHeight(worldSeed, centerBlockX, centerBlockZ);
                } else {
                    centerRootHeight = centerBiome.getBaseHeight();
                }

                for (int dx = -sampleRadius; dx <= sampleRadius; ++dx) {
                    for (int dz = -sampleRadius; dz <= sampleRadius; ++dz) {
                        Biome sampleBiome = this.biomesForGeneration[gridX + dx + 2 + (gridZ + dz + 2) * 10];

                        float sampleRootHeight;
                        float sampleHeightVariation;

                        if (sampleBiome instanceof ParameterizedBiome) {
                            int sampleBlockX = (noiseX + gridX + dx) * 4;
                            int sampleBlockZ = (noiseZ + gridZ + dz) * 4;

                            BicTerrainNoise.getTerrainValues(worldSeed, sampleBlockX, sampleBlockZ, terrainBuf);
                            sampleRootHeight = terrainBuf[0];
                            sampleHeightVariation = terrainBuf[1];
                        } else {
                            sampleRootHeight = sampleBiome.getBaseHeight();
                            sampleHeightVariation = sampleBiome.getHeightVariation();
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
                    double density = MathHelper.clampedLerp(lowerNoise, upperNoise, interpNoise) - heightFactor;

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

    public void replaceBlocksForBiome(int chunkX, int chunkZ, ChunkPrimer primer, Biome[] biomes) {
        double d0 = 0.03125D;
        this.stoneNoise = this.surfaceNoise.getRegion(this.stoneNoise,
            (double)(chunkX * 16), (double)(chunkZ * 16), 16, 16, d0 * 2.0D, d0 * 2.0D, 1.0D);

        for (int k = 0; k < 16; ++k) {
            for (int l = 0; l < 16; ++l) {
                Biome biome = biomes[l + k * 16];
                biome.genTerrainBlocks(this.world, this.rand, primer,
                    chunkX * 16 + k, chunkZ * 16 + l, this.stoneNoise[l + k * 16]);
            }
        }
    }

    // =========================================================================
    // IChunkGenerator implementation
    // =========================================================================

    @Override
    public Chunk generateChunk(int chunkX, int chunkZ) {
        this.rand.setSeed((long)chunkX * 341873128712L + (long)chunkZ * 132897987541L);
        ChunkPrimer primer = new ChunkPrimer();

        this.generateTerrainShape(chunkX, chunkZ, primer);
        this.biomesForGeneration = this.world.getBiomeProvider()
            .getBiomes(this.biomesForGeneration, chunkX * 16, chunkZ * 16, 16, 16);
        this.replaceBlocksForBiome(chunkX, chunkZ, primer, this.biomesForGeneration);

        this.caveGenerator.generate(this.world, chunkX, chunkZ, primer);
        this.ravineGenerator.generate(this.world, chunkX, chunkZ, primer);

        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.generate(this.world, chunkX, chunkZ, primer);
            this.villageGenerator.generate(this.world, chunkX, chunkZ, primer);
            this.strongholdGenerator.generate(this.world, chunkX, chunkZ, primer);
            this.scatteredFeatureGenerator.generate(this.world, chunkX, chunkZ, primer);
        }

        Chunk chunk = new Chunk(this.world, primer, chunkX, chunkZ);
        byte[] biomeArray = chunk.getBiomeArray();

        for (int k = 0; k < biomeArray.length; ++k) {
            biomeArray[k] = (byte)Biome.getIdForBiome(this.biomesForGeneration[k]);
        }

        chunk.generateSkylightMap();
        return chunk;
    }

    @Override
    public void populate(int chunkX, int chunkZ) {
        BlockFalling.fallInstantly = true;
        int k = chunkX * 16;
        int l = chunkZ * 16;
        BlockPos chunkCorner = new BlockPos(k, 0, l);
        Biome biome = this.world.getBiome(chunkCorner.add(16, 0, 16));
        this.rand.setSeed(this.world.getSeed());
        long i1 = this.rand.nextLong() / 2L * 2L + 1L;
        long j1 = this.rand.nextLong() / 2L * 2L + 1L;
        this.rand.setSeed((long)chunkX * i1 + (long)chunkZ * j1 ^ this.world.getSeed());
        boolean hasVillage = false;

        MinecraftForge.EVENT_BUS.post(new PopulateChunkEvent.Pre(this, world, rand, chunkX, chunkZ, hasVillage));

        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.generateStructure(this.world, this.rand, new ChunkPos(chunkX, chunkZ));
            hasVillage = this.villageGenerator.generateStructure(this.world, this.rand, new ChunkPos(chunkX, chunkZ));
            this.strongholdGenerator.generateStructure(this.world, this.rand, new ChunkPos(chunkX, chunkZ));
            this.scatteredFeatureGenerator.generateStructure(this.world, this.rand, new ChunkPos(chunkX, chunkZ));
        }

        if (biome != Biome.getBiome(2) && biome != Biome.getBiome(17) && !hasVillage
            && this.rand.nextInt(4) == 0
            && TerrainGen.populate(this, world, rand, chunkX, chunkZ, hasVillage, LAKE)) {
            int lx = k + this.rand.nextInt(16) + 8;
            int ly = this.rand.nextInt(256);
            int lz = l + this.rand.nextInt(16) + 8;
            (new WorldGenLakes(Blocks.WATER)).generate(this.world, this.rand, new BlockPos(lx, ly, lz));
        }

        if (TerrainGen.populate(this, world, rand, chunkX, chunkZ, hasVillage, LAVA)
            && !hasVillage && this.rand.nextInt(8) == 0) {
            int lx = k + this.rand.nextInt(16) + 8;
            int ly = this.rand.nextInt(this.rand.nextInt(248) + 8);
            int lz = l + this.rand.nextInt(16) + 8;
            if (ly < 63 || this.rand.nextInt(10) == 0) {
                (new WorldGenLakes(Blocks.LAVA)).generate(this.world, this.rand, new BlockPos(lx, ly, lz));
            }
        }

        boolean doGen = TerrainGen.populate(this, world, rand, chunkX, chunkZ, hasVillage, DUNGEON);
        for (int d = 0; doGen && d < 8; ++d) {
            int dx = k + this.rand.nextInt(16) + 8;
            int dy = this.rand.nextInt(256);
            int dz = l + this.rand.nextInt(16) + 8;
            (new WorldGenDungeons()).generate(this.world, this.rand, new BlockPos(dx, dy, dz));
        }

        biome.decorate(this.world, this.rand, chunkCorner);
        if (TerrainGen.populate(this, world, rand, chunkX, chunkZ, hasVillage, ANIMALS)) {
            WorldEntitySpawner.performWorldGenSpawning(this.world, biome, k + 8, l + 8, 16, 16, this.rand);
        }
        k += 8;
        l += 8;

        doGen = TerrainGen.populate(this, world, rand, chunkX, chunkZ, hasVillage, ICE);
        for (int ix = 0; doGen && ix < 16; ++ix) {
            for (int iz = 0; iz < 16; ++iz) {
                BlockPos precipPos = this.world.getPrecipitationHeight(new BlockPos(k + ix, 0, l + iz));
                BlockPos icePos = precipPos.down();
                if (this.world.canBlockFreeze(icePos, false)) {
                    this.world.setBlockState(icePos, Blocks.ICE.getDefaultState(), 2);
                }
                if (this.world.canSnowAt(precipPos, true)) {
                    this.world.setBlockState(precipPos, Blocks.SNOW_LAYER.getDefaultState(), 2);
                }
            }
        }

        MinecraftForge.EVENT_BUS.post(new PopulateChunkEvent.Post(this, world, rand, chunkX, chunkZ, hasVillage));
        BlockFalling.fallInstantly = false;
    }

    @Override
    public boolean generateStructures(Chunk chunkIn, int x, int z) {
        return false;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos) {
        Biome biome = this.world.getBiome(pos);
        return creatureType == EnumCreatureType.MONSTER
            && this.scatteredFeatureGenerator.isInsideStructure(pos)
                ? this.scatteredFeatureGenerator.getMonsters()
                : biome.getSpawnableList(creatureType);
    }

    @Override
    @Nullable
    public BlockPos getNearestStructurePos(World world, String structureName, BlockPos pos, boolean findUnexplored) {
        return "Stronghold".equals(structureName) && this.strongholdGenerator != null
            ? this.strongholdGenerator.getNearestStructurePos(world, pos, findUnexplored)
            : null;
    }

    @Override
    public boolean isInsideStructure(World world, String structureName, BlockPos pos) {
        if ("Stronghold".equals(structureName) && this.strongholdGenerator != null) {
            return this.strongholdGenerator.isInsideStructure(pos);
        }
        if ("Mansion".equals(structureName)) {
            return false;
        }
        if ("Monument".equals(structureName)) {
            return false;
        }
        if ("Village".equals(structureName) && this.villageGenerator != null) {
            return this.villageGenerator.isInsideStructure(pos);
        }
        if ("Mineshaft".equals(structureName) && this.mineshaftGenerator != null) {
            return this.mineshaftGenerator.isInsideStructure(pos);
        }
        if ("Temple".equals(structureName) && this.scatteredFeatureGenerator != null) {
            return this.scatteredFeatureGenerator.isInsideStructure(pos);
        }
        return false;
    }

    @Override
    public void recreateStructures(Chunk chunkIn, int x, int z) {
        if (this.mapFeaturesEnabled) {
            this.mineshaftGenerator.generate(this.world, x, z, (ChunkPrimer)null);
            this.villageGenerator.generate(this.world, x, z, (ChunkPrimer)null);
            this.strongholdGenerator.generate(this.world, x, z, (ChunkPrimer)null);
            this.scatteredFeatureGenerator.generate(this.world, x, z, (ChunkPrimer)null);
        }
    }
}
