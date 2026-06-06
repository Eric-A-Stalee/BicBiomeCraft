package com.bicbiomecraft.impl;

import java.util.List;
import java.util.Random;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.SharedSeedRandom;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.gen.AbstractChunkGenerator;
import net.minecraft.world.gen.IChunkGenSettings;
import net.minecraft.world.gen.NoiseGeneratorOctaves;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraft.world.gen.OverworldGenSettings;
import net.minecraft.world.gen.WorldGenRegion;
import net.minecraftforge.event.terraingen.*;

/**
 * Custom chunk generator for BicBiomeCraft that enables per-position terrain height
 * variation within a single biome ID.
 *
 * Migrated to 1.13.2:
 * - Extends AbstractChunkGenerator<OverworldGenSettings> instead of implementing IChunkGenerator
 * - makeBase(IChunk) replaces generateChunk(int, int) -> Chunk
 * - ChunkPrimer.setBlockState now takes BlockPos
 * - populate -> decorate(WorldGenRegion) handled by AbstractChunkGenerator
 * - getBiomeProvider() replaces getWorldChunkManager()
 * - Biome.getBaseHeight() -> getDepth(), getHeightVariation() -> getScale()
 * - ContextOverworld takes 6 params (no mobSpawnerNoise)
 * - TerrainGen.getModdedNoiseGenerators takes IWorld
 */
public class BicChunkProvider extends AbstractChunkGenerator<OverworldGenSettings> {

    private Random rand;
    private NoiseGeneratorOctaves noiseGen1;
    private NoiseGeneratorOctaves noiseGen2;
    private NoiseGeneratorOctaves noiseGen3;
    private NoiseGeneratorPerlin surfaceNoise;
    public NoiseGeneratorOctaves noiseGen5;
    public NoiseGeneratorOctaves noiseGen6;

    private final boolean mapFeaturesEnabled;
    private WorldType worldType;
    private long worldSeed;

    private final OverworldGenSettings settings;

    private final double[] noiseField;
    private final float[] parabolicField;
    private final float[] terrainBuf = new float[2];
    private double[] stoneNoise = new double[256];

    private Biome[] biomesForGeneration;

    double[] noise3;
    double[] noise1;
    double[] noise2;
    double[] noise6;

    private static net.minecraft.world.biome.provider.BiomeProvider createBiomeProvider(World world) {
        net.minecraft.world.biome.provider.OverworldBiomeProviderSettings bpSettings =
            new net.minecraft.world.biome.provider.OverworldBiomeProviderSettings();
        bpSettings.setWorldInfo(world.getWorldInfo());
        bpSettings.setGeneratorSettings(new OverworldGenSettings());
        return new net.minecraft.world.biome.provider.OverworldBiomeProvider(bpSettings);
    }

    public BicChunkProvider(World world, long seed, boolean features) {
        super(world, createBiomeProvider(world));
        this.mapFeaturesEnabled = features;
        this.worldType = world.getWorldInfo().getTerrainType();
        this.worldSeed = seed;
        this.rand = new Random(seed);

        this.settings = new OverworldGenSettings();

        this.noiseGen1 = new NoiseGeneratorOctaves(this.rand, 16);
        this.noiseGen2 = new NoiseGeneratorOctaves(this.rand, 16);
        this.noiseGen3 = new NoiseGeneratorOctaves(this.rand, 8);
        this.surfaceNoise = new NoiseGeneratorPerlin(this.rand, 4);
        this.noiseGen5 = new NoiseGeneratorOctaves(this.rand, 10);
        this.noiseGen6 = new NoiseGeneratorOctaves(this.rand, 16);

        this.noiseField = new double[825];
        this.parabolicField = new float[25];

        for (int j = -2; j <= 2; ++j) {
            for (int k = -2; k <= 2; ++k) {
                float f = 10.0F / MathHelper.sqrt((float)(j * j + k * k) + 0.2F);
                this.parabolicField[j + 2 + (k + 2) * 5] = f;
            }
        }

        // TerrainGen.getModdedNoiseGenerators takes IWorld in 1.13.2
        // ContextOverworld takes 6 params (no mobSpawnerNoise)
        InitNoiseGensEvent.ContextOverworld ctx = new InitNoiseGensEvent.ContextOverworld(
                noiseGen1, noiseGen2, noiseGen3, surfaceNoise, noiseGen5, noiseGen6);
        ctx = TerrainGen.getModdedNoiseGenerators(world, this.rand, ctx);
        this.noiseGen1 = ctx.getLPerlin1();
        this.noiseGen2 = ctx.getLPerlin2();
        this.noiseGen3 = ctx.getPerlin();
        this.surfaceNoise = ctx.getHeight();
        this.noiseGen5 = ctx.getScale();
        this.noiseGen6 = ctx.getDepth();
    }

    // =========================================================================
    // AbstractChunkGenerator required methods
    // =========================================================================

    @Override
    public OverworldGenSettings getSettings() {
        return settings;
    }

    @Override
    public double[] generateNoiseRegion(int x, int z) {
        return this.surfaceNoise.generateRegion((double) x, (double) z, 16, 16,
            0.0625D, 0.0625D, 1.0D);
    }

    @Override
    public int getGroundHeight() {
        return 63;
    }

    // =========================================================================
    // Terrain shape generation (the critical override)
    // =========================================================================

    @Override
    public void makeBase(IChunk chunkIn) {
        ChunkPos chunkPos = chunkIn.getPos();
        int chunkX = chunkPos.x;
        int chunkZ = chunkPos.z;

        this.rand.setSeed((long)chunkX * 341873128712L + (long)chunkZ * 132897987541L);

        // Get biomes for this chunk area
        this.biomesForGeneration = this.biomeProvider
            .getBiomes(chunkX * 4 - 2, chunkZ * 4 - 2, 10, 10);
        this.generateTerrainShape(chunkX, chunkZ, chunkIn);

        // Surface biomes for replacement
        Biome[] surfaceBiomes = this.biomeProvider.getBiomes(chunkX * 16, chunkZ * 16, 16, 16);
        chunkIn.setBiomes(surfaceBiomes);

        // Build surface (replaces replaceBlocksForBiome)
        this.buildSurface(chunkIn, surfaceBiomes, new SharedSeedRandom(), this.world.getSeaLevel());
    }

    public void generateTerrainShape(int chunkX4, int chunkZ4, IChunk chunk) {
        byte seaLevel = 63;
        this.initializeNoiseField(chunkX4 * 4, 0, chunkZ4 * 4);

        IBlockState stoneState = Blocks.STONE.getDefaultState();
        IBlockState waterState = Blocks.WATER.getDefaultState();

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
                                    // In 1.13.2, IChunk.setBlockState takes BlockPos
                                    chunk.setBlockState(
                                        new BlockPos(i3 + k * 4, k2 * 8 + l2, k3 + j1 * 4),
                                        stoneState, false);
                                } else if (k2 * 8 + l2 < seaLevel) {
                                    chunk.setBlockState(
                                        new BlockPos(i3 + k * 4, k2 * 8 + l2, k3 + j1 * 4),
                                        waterState, false);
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
        this.noise6 = this.noiseGen6.func_202646_a(noiseX, noiseZ, 5, 5, 200.0D, 200.0D, 0.5D);
        this.noise3 = this.noiseGen3.func_202647_a( noiseX, noiseY, noiseZ, 5, 33, 5, 8.555150000000001D, 4.277575000000001D, 8.555150000000001D);
        this.noise1 = this.noiseGen1.func_202647_a( noiseX, noiseY, noiseZ, 5, 33, 5, 684.412D, 684.412D, 684.412D);
        this.noise2 = this.noiseGen2.func_202647_a( noiseX, noiseY, noiseZ, 5, 33, 5, 684.412D, 684.412D, 684.412D);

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
                    centerRootHeight = centerBiome.getDepth();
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
                            sampleRootHeight = sampleBiome.getDepth();
                            sampleHeightVariation = sampleBiome.getScale();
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
    // Spawning
    // =========================================================================

    @Override
    public void spawnMobs(WorldGenRegion region) {
        // Vanilla WorldEntitySpawner.performWorldGenSpawning accesses neighbor chunks,
        // which can be outside the WorldGenRegion bounds causing
        // "region for chunk out of bound" RuntimeException.
        // Guard with try-catch so the crash doesn't prevent world loading.
        int chunkX = region.getMainChunkX();
        int chunkZ = region.getMainChunkZ();
        try {
            Biome biome = region.getBiome(new BlockPos(chunkX * 16 + 8, 0, chunkZ * 16 + 8));
            SharedSeedRandom seedRand = new SharedSeedRandom();
            seedRand.setDecorationSeed(region.getSeed(), chunkX * 16, chunkZ * 16);
            net.minecraft.world.WorldEntitySpawner.performWorldGenSpawning(region, biome,
                chunkX * 16 + 8, chunkZ * 16 + 8, seedRand);
        } catch (RuntimeException e) {
            // WorldGenRegion.getChunk throws if chunk is outside the gen region;
            // silently skip spawning for this chunk -- mobs will still spawn later
            // via the normal tick-based spawner.
        }
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos) {
        return this.biomeProvider.getBiome(pos, null).getSpawns(creatureType);
    }

    @Override
    public int spawnMobs(World world, boolean spawnHostile, boolean spawnPeaceful) {
        return 0;
    }
}
