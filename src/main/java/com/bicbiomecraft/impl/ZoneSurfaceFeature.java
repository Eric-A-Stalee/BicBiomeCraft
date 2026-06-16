package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneBlendResult;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Optional;
import java.util.Random;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Zone-aware surface replacement feature for 1.18.2.
 *
 * In 1.18, SurfaceBuilder was removed and replaced by SurfaceRules.
 * This Feature runs at LOCAL_MODIFICATIONS step (after vanilla surface rules,
 * before vegetation) and replaces the top surface blocks based on zone type.
 *
 * Runs once per chunk during generation only -- no performance impact on
 * subsequent chunk loads.
 *
 * Replaces: ZoneSurfaceBuilder from 1.16.5.
 *
 * For pure zones: uniform surface -- netherrack, glass, quartz, mycelium, or grass.
 * For hybrid zones: fine per-position noise mixes grass with the exotic surface.
 * TUNG zone uses vanilla grass_block; colored zones use ParameterizedGrassBlock.
 *
 * Zone-boundary blending: at zone transitions WITHIN the same biome archetype,
 * columns within ZONE_BLEND_WIDTH blocks of a chunk edge are left as vanilla
 * grass_block when the adjacent chunk has a different zone. The existing
 * BlockColor handler tints vanilla grass with position-aware blended zone
 * colors, producing a smooth gradient at zone borders — the same mechanism
 * used for biome-archetype borders (commit c78797a).
 */
public class ZoneSurfaceFeature extends Feature<NoneFeatureConfiguration> {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");
    private static boolean loggedOnce = false;

    /**
     * Number of blocks from a chunk edge within which vanilla grass_block is
     * placed instead of the zone's ParameterizedGrassBlock, when the adjacent
     * chunk belongs to a different zone of the same archetype. Creates a buffer
     * ring that the BlockColor handler tints with a smooth position-blended
     * gradient. 3 = a 3-block transition strip on each side of the boundary.
     */
    private static final int ZONE_BLEND_WIDTH = 3;

    public ZoneSurfaceFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel world = context.level();
        BlockPos pos = context.origin();

        int chunkX = (pos.getX() >> 4) << 4;
        int chunkZ = (pos.getZ() >> 4) << 4;

        ZoneDecorationFeature.ensureZoneBlocksCached();
        Block tungGrass = ZoneDecorationFeature.getCachedTungGrass();
        Block tungDirt = ZoneDecorationFeature.getCachedTungDirt();

        long worldSeed = ZoneStorage.getCachedWorldSeed();
        if (worldSeed == 0) worldSeed = world.getSeed();
        ZoneStorage storage = ZoneStorage.getServerInstance();

        // DEBUG counters: per-chunk zone=block-id placement breakdown (debug.log),
        // proving WHICH registered blocks the surface feature actually places.
        java.util.Map<String, Integer> placedCounts = new java.util.TreeMap<>();
        int foreignColumns = 0;
        int borderVanillaColumns = 0;
        ParameterizedBiome firstPb = null;

        // Resolve this chunk's zone once for the boundary check.
        // The chunk-level zone is needed to compare against neighbors.
        int thisChunkCX = chunkX >> 4;
        int thisChunkCZ = chunkZ >> 4;

        // PER-COLUMN biome gating. This feature runs for every chunk that
        // contains at least one of our biomes, but border chunks also contain
        // vanilla-biome columns. The old chunk-level lookup resolved ONE biome
        // and replaced all 256 columns, paving our tinted grass up to 15 blocks
        // into the neighboring vanilla biome — exactly the strip where vanilla
        // grass would otherwise render its native blend ring toward our biome
        // color. Each column now uses ITS OWN biome (also fixing chunks that
        // straddle two of our biomes); vanilla columns are left untouched.
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int blockX = chunkX + dx;
                int blockZ = chunkZ + dz;

                ParameterizedBiome colPb = lookupPB(world, new BlockPos(blockX,
                    world.getHeight(Heightmap.Types.WORLD_SURFACE, blockX, blockZ), blockZ));
                if (colPb == null) {
                    foreignColumns++;
                    continue;
                }
                if (firstPb == null) firstPb = colPb;
                BiomeDefinition definition = colPb.getDefinition();

                BlockState topBlock;
                BlockState fillerBlock;
                String countKey;

                if (!colPb.isZoneVariationEnabled()) {
                    Block top = resolveBlock(definition.surfaceBlockA());
                    Block filler = resolveBlock(definition.surfaceBlockB());
                    if (top == null || filler == null) continue;
                    topBlock = top.defaultBlockState();
                    fillerBlock = filler.defaultBlockState();
                    countKey = "UNIFORM";
                } else {
                    ZoneType effectiveZone = resolveEffectiveZone(
                        worldSeed, blockX, blockZ, definition.type(), storage);

                    // Zone-boundary blending: if this column is near a chunk
                    // edge and the adjacent chunk has a DIFFERENT zone but the
                    // SAME archetype, leave vanilla grass_block. The BlockColor
                    // handler already tints vanilla grass with position-blended
                    // zone colors, producing a smooth gradient — same mechanism
                    // as biome-archetype borders (c78797a).
                    if (isZoneBorderColumn(dx, dz, effectiveZone, definition.type(), storage, thisChunkCX, thisChunkCZ)) {
                        topBlock = Blocks.GRASS_BLOCK.defaultBlockState();
                        fillerBlock = Blocks.DIRT.defaultBlockState();
                        countKey = "border_vanilla";
                        borderVanillaColumns++;
                    } else if (effectiveZone.isHybrid()) {
                        double mixValue = ZoneResolver.sampleMixNoise(worldSeed, blockX, blockZ);
                        if (mixValue < effectiveZone.secondaryMixRate()) {
                            BlockState[] exotic = getBlocksForPureZone(effectiveZone.pureVariant(), tungGrass, tungDirt);
                            topBlock = exotic[0];
                            fillerBlock = exotic[1];
                        } else {
                            topBlock = getZoneGrassTop(effectiveZone, definition, tungGrass);
                            fillerBlock = getTungOrNativeFiller(effectiveZone, definition, tungDirt);
                        }
                        countKey = effectiveZone.name();
                    } else {
                        BlockState[] zoneBlocks = getBlocksForPureZone(effectiveZone, tungGrass, tungDirt);
                        if (zoneBlocks[0] == tungGrass.defaultBlockState()) {
                            topBlock = getZoneGrassTop(effectiveZone, definition, tungGrass);
                            fillerBlock = getTungOrNativeFiller(effectiveZone, definition, tungDirt);
                        } else {
                            topBlock = zoneBlocks[0];
                            fillerBlock = zoneBlocks[1];
                        }
                        countKey = effectiveZone.name();
                    }
                }

                if (replaceColumnSurface(world, blockX, blockZ, topBlock, fillerBlock)) {
                    net.minecraft.resources.ResourceLocation placedId =
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(topBlock.getBlock());
                    placedCounts.merge(countKey + "=" + placedId, 1, Integer::sum);
                }
            }
        }

        if (firstPb == null) return false;

        LOGGER.debug("[zone_surface] chunk {},{} biome={} foreignCols={} borderVanilla={} placed={}",
            chunkX >> 4, chunkZ >> 4, firstPb.getRegistryKey().location(), foreignColumns, borderVanillaColumns, placedCounts);

        return true;
    }

    /**
     * Replaces the surface blocks for a single column.
     * Finds the topmost solid block and replaces top + 3 blocks of filler.
     *
     * @return true if the top block was replaced (used by the DEBUG placement counters)
     */
    private boolean replaceColumnSurface(WorldGenLevel world, int x, int z,
            BlockState topBlock, BlockState fillerBlock) {
        int surfaceY = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        if (surfaceY < -64) return false;

        BlockPos topPos = new BlockPos(x, surfaceY, z);
        BlockState existing = world.getBlockState(topPos);

        // Only replace grass/dirt/stone-like surface blocks, not water/leaves/etc
        if (!isSurfaceReplaceable(existing)) return false;

        world.setBlock(topPos, topBlock, 2);

        // Replace filler below (3 blocks)
        for (int depth = 1; depth <= 3; depth++) {
            BlockPos fillerPos = new BlockPos(x, surfaceY - depth, z);
            if (fillerPos.getY() < -64) break;
            BlockState fillerExisting = world.getBlockState(fillerPos);
            if (isFillerReplaceable(fillerExisting)) {
                world.setBlock(fillerPos, fillerBlock, 2);
            }
        }
        return true;
    }

    /**
     * Replaces surface blocks uniformly across the chunk.
     */
    private void replaceSurfaceUniform(WorldGenLevel world, BlockPos origin,
            BlockState topBlock, BlockState fillerBlock) {
        int chunkX = origin.getX();
        int chunkZ = origin.getZ();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                replaceColumnSurface(world, chunkX + dx, chunkZ + dz, topBlock, fillerBlock);
            }
        }
    }

    static ParameterizedBiome findParameterizedBiome(WorldGenLevel world, BlockPos origin) {
        int ox = origin.getX();
        int oz = origin.getZ();
        int[][] probes = {{0, 0}, {8, 8}, {15, 0}, {0, 15}, {15, 15}};
        for (int[] p : probes) {
            int px = ox + p[0];
            int pz = oz + p[1];
            ParameterizedBiome pb = lookupPB(world, new BlockPos(px, world.getHeight(Heightmap.Types.WORLD_SURFACE, px, pz), pz));
            if (pb != null) return pb;
        }
        return null;
    }

    static ParameterizedBiome lookupPB(WorldGenLevel world, BlockPos pos) {
        // 1.19.4: biomes are JSON-loaded per world; only key-based lookup can match.
        Holder<Biome> holder = world.getBiome(pos);
        Optional<ResourceKey<Biome>> keyOpt = holder.unwrapKey();
        if (keyOpt.isPresent()) {
            return ParameterizedBiome.getByKey(keyOpt.get());
        }
        return null;
    }

    private static boolean isSurfaceReplaceable(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.GRASS_BLOCK || block == Blocks.DIRT
            || block == Blocks.STONE || block == Blocks.GRANITE
            || block == Blocks.DIORITE || block == Blocks.ANDESITE
            || block == Blocks.SAND || block == Blocks.SANDSTONE
            || block == Blocks.GRAVEL || block == Blocks.MYCELIUM
            || block == Blocks.NETHERRACK || block == Blocks.SOUL_SAND
            || block == Blocks.GLASS || block == Blocks.ICE
            || block == Blocks.QUARTZ_BLOCK || block == Blocks.PODZOL
            || isModSurfaceBlock(block);
    }

    private static boolean isFillerReplaceable(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.DIRT || block == Blocks.STONE
            || block == Blocks.GRANITE || block == Blocks.DIORITE
            || block == Blocks.ANDESITE || block == Blocks.SANDSTONE
            || block == Blocks.GRAVEL || block == Blocks.SOUL_SAND
            || block == Blocks.ICE || block == Blocks.QUARTZ_BLOCK
            || isModSurfaceBlock(block);
    }

    private static boolean isModSurfaceBlock(Block block) {
        Block tungGrass = ZoneDecorationFeature.getCachedTungGrass();
        Block tungDirt = ZoneDecorationFeature.getCachedTungDirt();
        return block == tungGrass || block == tungDirt || block instanceof ParameterizedGrassBlock;
    }

    /**
     * Returns true if a column at local offset (dx, dz) within a chunk should
     * receive vanilla grass_block instead of the zone's ParameterizedGrassBlock,
     * because it is within ZONE_BLEND_WIDTH blocks of a chunk boundary where the
     * adjacent chunk has a different zone of the SAME archetype.
     *
     * Only fires when ZoneStorage is available and the neighbor chunk has been
     * assigned (getZone returns non-null). Unassigned neighbors (generation
     * frontier) are treated as same-zone to avoid blend rings at the world edge.
     *
     * This is intentionally separate from the biome-archetype border gating in
     * c78797a: that gates on biome identity (lookupPB returns null for vanilla
     * columns); this gates on zone identity within an archetype.
     */
    private static boolean isZoneBorderColumn(int dx, int dz, ZoneType thisZone,
            BiomeType archetype, ZoneStorage storage, int chunkCX, int chunkCZ) {
        if (storage == null) return false;

        // Check west neighbor (dx < ZONE_BLEND_WIDTH means near the west edge)
        if (dx < ZONE_BLEND_WIDTH) {
            if (isDifferentZoneSameArchetype(storage, chunkCX - 1, chunkCZ, thisZone, archetype)) {
                return true;
            }
        }
        // Check east neighbor (dx >= 16 - ZONE_BLEND_WIDTH means near the east edge)
        if (dx >= 16 - ZONE_BLEND_WIDTH) {
            if (isDifferentZoneSameArchetype(storage, chunkCX + 1, chunkCZ, thisZone, archetype)) {
                return true;
            }
        }
        // Check north neighbor (dz < ZONE_BLEND_WIDTH means near the north edge)
        if (dz < ZONE_BLEND_WIDTH) {
            if (isDifferentZoneSameArchetype(storage, chunkCX, chunkCZ - 1, thisZone, archetype)) {
                return true;
            }
        }
        // Check south neighbor (dz >= 16 - ZONE_BLEND_WIDTH means near the south edge)
        if (dz >= 16 - ZONE_BLEND_WIDTH) {
            if (isDifferentZoneSameArchetype(storage, chunkCX, chunkCZ + 1, thisZone, archetype)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns true if the neighbor chunk at (ncx, ncz) has been assigned a zone
     * that is DIFFERENT from thisZone AND shares the same archetype. Returns
     * false if the neighbor is unassigned (null zone — generation frontier),
     * has the same zone, or has a different archetype (cross-archetype borders
     * are already handled by biome-level gating in c78797a).
     */
    private static boolean isDifferentZoneSameArchetype(ZoneStorage storage,
            int ncx, int ncz, ZoneType thisZone, BiomeType archetype) {
        ZoneType neighborZone = storage.getZone(ncx, ncz);
        if (neighborZone == null) return false;         // unassigned = treat as same
        if (neighborZone == thisZone) return false;     // same zone = no border
        // Check archetype: only blend within same archetype
        BiomeType neighborArchetype = storage.getArchetype(ncx, ncz);
        // null archetype (legacy/client) = wildcard, treat as same archetype
        if (neighborArchetype == null) return true;
        return neighborArchetype == archetype;
    }

    private static ZoneType resolveEffectiveZone(long worldSeed, int blockX, int blockZ,
            BiomeType archetype, ZoneStorage storage) {
        if (storage != null) {
            int chunkX = blockX >> 4;
            int chunkZ = blockZ >> 4;
            ZoneType chunkZone = storage.getOrAssignZone(worldSeed, chunkX, chunkZ, archetype);

            ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, blockX, blockZ, archetype);
            if (blend.isBlending() && blend.secondary() != null
                    && blend.secondary() != chunkZone
                    && neighborHasZone(storage, chunkX, chunkZ, blend.secondary())
                    && chunkZone.isBlendCompatibleWith(blend.secondary())) {
                double roll = ZoneResolver.sampleBlendNoise(worldSeed, blockX, blockZ);
                return (roll < blend.blendRatio()) ? blend.secondary() : chunkZone;
            }
            return chunkZone;
        }

        ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, blockX, blockZ, archetype);
        ZoneType primaryZone = blend.primary();
        if (blend.isBlending() && blend.secondary() != null
                && primaryZone.isBlendCompatibleWith(blend.secondary())) {
            double roll = ZoneResolver.sampleBlendNoise(worldSeed, blockX, blockZ);
            return (roll < blend.blendRatio()) ? blend.secondary() : primaryZone;
        }
        return primaryZone;
    }

    private static boolean neighborHasZone(ZoneStorage storage, int chunkX, int chunkZ, ZoneType zone) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : dirs) {
            ZoneType nz = storage.getZone(chunkX + dir[0], chunkZ + dir[1]);
            if (nz == zone) return true;
        }
        return false;
    }

    private static BlockState[] getBlocksForPureZone(ZoneType zone, Block tungGrass, Block tungDirt) {
        switch (zone) {
            case NETHER:
                return new BlockState[]{Blocks.NETHERRACK.defaultBlockState(), Blocks.SOUL_SAND.defaultBlockState()};
            case GLASS:
                return new BlockState[]{Blocks.GLASS.defaultBlockState(), Blocks.ICE.defaultBlockState()};
            case CRYSTAL:
                return new BlockState[]{Blocks.QUARTZ_BLOCK.defaultBlockState(), Blocks.QUARTZ_BLOCK.defaultBlockState()};
            case MUSHROOM:
                return new BlockState[]{Blocks.MYCELIUM.defaultBlockState(), Blocks.DIRT.defaultBlockState()};
            default:
                return new BlockState[]{tungGrass.defaultBlockState(), tungDirt.defaultBlockState()};
        }
    }

    /**
     * Returns the surface grass block for the given zone.
     *
     * TUNG zone uses vanilla grass_block (the BlockColor handler in ClientProxy
     * already tints vanilla grass per-zone, so no custom block is needed).
     *
     * All other grass zones (BLUE, GREEN, ORANGE, PURPLE, RED, YELLOW, WHITE)
     * use their per-zone ParameterizedGrassBlock from tintedGrassMap, which
     * bakes in their zone color directly.
     */
    private static BlockState getZoneGrassTop(ZoneType zone, BiomeDefinition definition, Block tungGrass) {
        // Exotic / native-surface biomes still use their own surface block.
        Block nativeTop = resolveBlock(definition.surfaceBlockA());
        if (nativeTop != null && nativeTop != Blocks.AIR && nativeTop != tungGrass
                && !(nativeTop instanceof ParameterizedGrassBlock)) {
            return nativeTop.defaultBlockState();
        }
        // TUNG zone: use vanilla grass_block (BlockColor handler tints it).
        if (zone == ZoneType.TUNG) {
            return Blocks.GRASS_BLOCK.defaultBlockState();
        }
        // Other grass zones: use the per-zone ParameterizedGrassBlock.
        if (ModBlocks.tintedGrassMap != null) {
            Block zoneGrass = ModBlocks.tintedGrassMap.get(zone.name().toLowerCase(java.util.Locale.ROOT));
            if (zoneGrass != null) {
                return zoneGrass.defaultBlockState();
            }
        }
        // Fallback: vanilla grass_block.
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }

    private static BlockState getTungOrNativeTop(BiomeDefinition definition, Block tungGrass) {
        Block top = resolveBlock(definition.surfaceBlockA());
        if (top != null && top != Blocks.AIR && top != tungGrass) {
            return top.defaultBlockState();
        }
        return tungGrass.defaultBlockState();
    }

    private static BlockState getTungOrNativeFiller(ZoneType zone, BiomeDefinition definition, Block tungDirt) {
        Block filler = resolveBlock(definition.surfaceBlockB());
        if (filler != null && filler != Blocks.AIR && filler != tungDirt) {
            return filler.defaultBlockState();
        }
        return Blocks.DIRT.defaultBlockState();
    }

    private static Block resolveBlock(String id) {
        if (id == null) return null;
        Block modBlock = ModBlocks.get(id);
        if (modBlock != null) return modBlock;
        net.minecraft.resources.ResourceLocation rl = new net.minecraft.resources.ResourceLocation(id);
        Block block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(rl);
        if (block == null || block == Blocks.AIR) return null;
        return block;
    }
}
