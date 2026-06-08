package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.ZoneBlendResult;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilder;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilderConfig;

import java.util.Random;

/**
 * Zone-aware surface builder for 1.16.5.
 *
 * In 1.16.5, Biome is final so we cannot override buildSurface(). Instead,
 * this custom SurfaceBuilder is registered and injected into our biomes via
 * BiomeLoadingEvent. It reads ZoneStorage to determine the zone at each column
 * and places zone-appropriate surface blocks.
 *
 * Equivalent to the ParameterizedBiome.buildSurface() override from 1.15.2.
 *
 * For pure zones: uniform surface -- netherrack, glass, quartz, mycelium, or tung grass.
 * For hybrid zones: fine per-position noise mixes tung grass with the exotic surface
 * at the zone's secondaryMixRate() (~30-40%).
 */
public class ZoneSurfaceBuilder extends SurfaceBuilder<SurfaceBuilderConfig> {

    // Cached zone block references (resolved lazily)
    private static Block cachedTungGrass;
    private static Block cachedTungDirt;
    private static boolean zoneBlocksCached = false;

    // Cached SurfaceBuilderConfig objects for each zone surface type
    private static SurfaceBuilderConfig netherSurfaceConfig;
    private static SurfaceBuilderConfig glassSurfaceConfig;
    private static SurfaceBuilderConfig crystalSurfaceConfig;
    private static SurfaceBuilderConfig mushroomSurfaceConfig;
    private static SurfaceBuilderConfig tungSurfaceConfig;

    public ZoneSurfaceBuilder(Codec<SurfaceBuilderConfig> codec) {
        super(codec);
    }

    @Override
    public void apply(Random random, IChunk chunk, Biome biome, int x, int z,
                      int startHeight, double noise, BlockState defaultBlock,
                      BlockState defaultFluid, int seaLevel, long seed,
                      SurfaceBuilderConfig config) {

        ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
        if (pb == null) {
            // Not our biome -- fall back to default grass surface
            SurfaceBuilder.DEFAULT.apply(random, chunk, biome, x, z, startHeight,
                noise, defaultBlock, defaultFluid, seaLevel, seed, config);
            return;
        }

        BiomeDefinition definition = pb.getDefinition();

        if (!pb.isZoneVariationEnabled()) {
            // Non-zone biomes: use definition's surface blocks or default
            Block top = resolveBlock(definition.surfaceBlockA());
            Block filler = resolveBlock(definition.surfaceBlockB());
            if (top != null && filler != null) {
                SurfaceBuilderConfig fixedConfig = new SurfaceBuilderConfig(
                    top.defaultBlockState(), filler.defaultBlockState(),
                    Blocks.GRAVEL.defaultBlockState());
                SurfaceBuilder.DEFAULT.apply(random, chunk, biome, x, z, startHeight,
                    noise, defaultBlock, defaultFluid, seaLevel, seed, fixedConfig);
            } else {
                SurfaceBuilder.DEFAULT.apply(random, chunk, biome, x, z, startHeight,
                    noise, defaultBlock, defaultFluid, seaLevel, seed,
                    SurfaceBuilder.CONFIG_GRASS);
            }
            return;
        }

        ensureZoneBlocksCached();

        BiomeType archetype = definition.type();
        int chunkX = x >> 4;
        int chunkZ = z >> 4;

        ZoneType effectiveZone;
        ZoneStorage storage = ZoneStorage.getServerInstance();
        BiomeProvider biomeProvider = ZoneStorage.getCachedBiomeProvider();
        long worldSeed = (seed != 0) ? seed : ZoneStorage.getCachedWorldSeed();

        if (storage != null && biomeProvider != null) {
            ZoneType chunkZone = storage.getOrAssignZone(worldSeed, biomeProvider,
                chunkX, chunkZ, archetype);

            ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z, archetype);
            if (blend.isBlending() && blend.secondary() != null
                    && blend.secondary() != chunkZone
                    && neighborHasZone(storage, chunkX, chunkZ, blend.secondary())
                    && chunkZone.isBlendCompatibleWith(blend.secondary())) {
                double roll = ZoneResolver.sampleBlendNoise(worldSeed, x, z);
                effectiveZone = (roll < blend.blendRatio()) ? blend.secondary() : chunkZone;
            } else {
                effectiveZone = chunkZone;
            }
        } else {
            ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z, archetype);
            ZoneType primaryZone = blend.primary();
            if (blend.isBlending() && blend.secondary() != null
                    && primaryZone.isBlendCompatibleWith(blend.secondary())) {
                double roll = ZoneResolver.sampleBlendNoise(worldSeed, x, z);
                effectiveZone = (roll < blend.blendRatio()) ? blend.secondary() : primaryZone;
            } else {
                effectiveZone = primaryZone;
            }
        }

        // For hybrid zones, fine-scale mix noise per column
        SurfaceBuilderConfig zoneConfig = getSurfaceConfigForZone(
            effectiveZone, definition, worldSeed, x, z);

        SurfaceBuilder.DEFAULT.apply(random, chunk, biome, x, z, startHeight,
            noise, defaultBlock, defaultFluid, seaLevel, seed, zoneConfig);
    }

    /**
     * Returns the SurfaceBuilderConfig appropriate for the given zone at this position.
     */
    private SurfaceBuilderConfig getSurfaceConfigForZone(ZoneType zone,
            BiomeDefinition definition, long worldSeed, int x, int z) {
        if (zone.isHybrid()) {
            double mixValue = ZoneResolver.sampleMixNoise(worldSeed, x, z);
            if (mixValue < zone.secondaryMixRate()) {
                return getConfigForPureZone(zone.pureVariant());
            } else {
                return getTungOrNativeConfig(definition);
            }
        }
        SurfaceBuilderConfig pureConfig = getConfigForPureZone(zone);
        if (pureConfig == tungSurfaceConfig) {
            return getTungOrNativeConfig(definition);
        }
        return pureConfig;
    }

    private static SurfaceBuilderConfig getConfigForPureZone(ZoneType zone) {
        switch (zone) {
            case NETHER:   return netherSurfaceConfig;
            case GLASS:    return glassSurfaceConfig;
            case CRYSTAL:  return crystalSurfaceConfig;
            case MUSHROOM: return mushroomSurfaceConfig;
            default:       return tungSurfaceConfig;
        }
    }

    /**
     * Returns the tung surface config, or the biome's native surface config if
     * the definition specifies custom surface blocks.
     */
    private SurfaceBuilderConfig getTungOrNativeConfig(BiomeDefinition definition) {
        Block top = resolveBlock(definition.surfaceBlockA());
        Block filler = resolveBlock(definition.surfaceBlockB());
        if (top != null && top != Blocks.AIR && top != cachedTungGrass) {
            BlockState topState = top.defaultBlockState();
            BlockState fillerState = (filler != null && filler != Blocks.AIR)
                ? filler.defaultBlockState() : cachedTungDirt.defaultBlockState();
            return new SurfaceBuilderConfig(topState, fillerState,
                Blocks.GRAVEL.defaultBlockState());
        }
        return tungSurfaceConfig;
    }

    private static Block resolveBlock(String id) {
        if (id == null) return null;
        Block modBlock = ModBlocks.get(id);
        if (modBlock != null) return modBlock;
        net.minecraft.util.ResourceLocation rl = new net.minecraft.util.ResourceLocation(id);
        Block block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(rl);
        if (block == null || block == Blocks.AIR) return null;
        return block;
    }

    static void ensureZoneBlocksCached() {
        if (zoneBlocksCached) return;

        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        Block tungDirt = ModBlocks.get("bicbiome:tung_dirt");
        cachedTungGrass = tungGrass != null ? tungGrass : Blocks.GRASS_BLOCK;
        cachedTungDirt = tungDirt != null ? tungDirt : Blocks.DIRT;

        BlockState gravelState = Blocks.GRAVEL.defaultBlockState();
        netherSurfaceConfig = new SurfaceBuilderConfig(
            Blocks.NETHERRACK.defaultBlockState(), Blocks.SOUL_SAND.defaultBlockState(), gravelState);
        glassSurfaceConfig = new SurfaceBuilderConfig(
            Blocks.GLASS.defaultBlockState(), Blocks.ICE.defaultBlockState(), gravelState);
        crystalSurfaceConfig = new SurfaceBuilderConfig(
            Blocks.QUARTZ_BLOCK.defaultBlockState(), Blocks.QUARTZ_BLOCK.defaultBlockState(), gravelState);
        mushroomSurfaceConfig = new SurfaceBuilderConfig(
            Blocks.MYCELIUM.defaultBlockState(), Blocks.DIRT.defaultBlockState(), gravelState);
        tungSurfaceConfig = new SurfaceBuilderConfig(
            cachedTungGrass.defaultBlockState(), cachedTungDirt.defaultBlockState(), gravelState);

        zoneBlocksCached = true;
    }

    static Block getCachedTungGrass() {
        ensureZoneBlocksCached();
        return cachedTungGrass;
    }

    static Block getCachedTungDirt() {
        ensureZoneBlocksCached();
        return cachedTungDirt;
    }

    private static boolean neighborHasZone(ZoneStorage storage, int chunkX, int chunkZ, ZoneType zone) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : dirs) {
            ZoneType nz = storage.getZone(chunkX + dir[0], chunkZ + dir[1]);
            if (nz == zone) return true;
        }
        return false;
    }
}
