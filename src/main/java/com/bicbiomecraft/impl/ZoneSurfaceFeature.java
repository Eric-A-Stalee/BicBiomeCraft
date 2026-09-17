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
 * For pure zones: uniform surface -- netherrack, glass, quartz, mycelium, or tung grass.
 * For hybrid zones: fine per-position noise mixes tung grass with the exotic surface.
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
        InvocationZoneCache zones = new InvocationZoneCache(worldSeed, chunkX >> 4, chunkZ >> 4, storage);

        // This is the only full-chunk traversal. Assignment work is bounded by
        // distinct encountered archetypes, not by the 256 columns.
        boolean diagnostics = LOGGER.isDebugEnabled();
        java.util.Map<String, Integer> placedCounts = diagnostics ? new java.util.TreeMap<>() : null;
        int[] archetypeCoverage = diagnostics ? new int[BiomeType.values().length] : null;
        int foreignColumns = 0;
        int borderVanillaColumns = 0;
        ParameterizedBiome firstPb = null;

        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int blockX = chunkX + dx;
                int blockZ = chunkZ + dz;
                int surfaceY = world.getHeight(Heightmap.Types.WORLD_SURFACE, blockX, blockZ);
                ParameterizedBiome colPb = lookupPB(world, new BlockPos(blockX, surfaceY, blockZ));
                if (colPb == null) {
                    foreignColumns++;
                    continue;
                }
                if (firstPb == null) firstPb = colPb;

                BiomeDefinition definition = colPb.getDefinition();
                BiomeType archetype = definition.type();
                if (diagnostics) archetypeCoverage[archetype.ordinal()]++;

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
                    // Authoritative ownership comes from the per-archetype
                    // cache. Position blend remains visual-only and cannot
                    // overwrite or cross-contaminate that assignment.
                    ZoneType effectiveZone = resolveEffectiveZone(
                        worldSeed, blockX, blockZ, archetype, zones);
                    if (isZoneBorderColumn(dx, dz, zones.zoneFor(archetype), archetype, zones)) {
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
                            fillerBlock = getTungOrNativeFiller(definition, tungDirt);
                        }
                        countKey = effectiveZone.name();
                    } else {
                        BlockState[] zoneBlocks = getBlocksForPureZone(effectiveZone, tungGrass, tungDirt);
                        if (zoneBlocks[0] == tungGrass.defaultBlockState()) {
                            topBlock = getZoneGrassTop(effectiveZone, definition, tungGrass);
                            fillerBlock = getTungOrNativeFiller(definition, tungDirt);
                        } else {
                            topBlock = zoneBlocks[0];
                            fillerBlock = zoneBlocks[1];
                        }
                        countKey = effectiveZone.name();
                    }
                }

                if (replaceColumnSurface(world, blockX, blockZ, topBlock, fillerBlock) && diagnostics) {
                    net.minecraft.resources.ResourceLocation placedId =
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(topBlock.getBlock());
                    placedCounts.merge(countKey + "=" + placedId, 1, Integer::sum);
                }
            }
        }

        if (firstPb == null) return false;

        if (diagnostics) {
            LOGGER.debug("[zone_surface] chunk {},{} firstBiome={} coverage={} foreignCols={} borderVanilla={} placed={}",
                chunkX >> 4, chunkZ >> 4, firstPb.getRegistryKey().location(),
                zones.describeCoverage(archetypeCoverage), foreignColumns, borderVanillaColumns, placedCounts);
        }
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
     * Reads only the precomputed four-neighbor snapshot for this invocation.
     * No per-column map lookup and no neighbor assignment occurs in this path.
     */
    private static boolean isZoneBorderColumn(int dx, int dz, ZoneType thisZone,
            BiomeType archetype, InvocationZoneCache zones) {
        return (dx < ZONE_BLEND_WIDTH && zones.isDifferentNeighbor(0, archetype, thisZone))
            || (dx >= 16 - ZONE_BLEND_WIDTH && zones.isDifferentNeighbor(1, archetype, thisZone))
            || (dz < ZONE_BLEND_WIDTH && zones.isDifferentNeighbor(2, archetype, thisZone))
            || (dz >= 16 - ZONE_BLEND_WIDTH && zones.isDifferentNeighbor(3, archetype, thisZone));
    }

    private static ZoneType resolveEffectiveZone(long worldSeed, int blockX, int blockZ,
            BiomeType archetype, InvocationZoneCache zones) {
        ZoneType chunkZone = zones.zoneFor(archetype);
        ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, blockX, blockZ, archetype);
        if (blend.isBlending() && blend.secondary() != null
                && blend.secondary() != chunkZone
                && zones.hasNeighborZone(archetype, blend.secondary())
                && chunkZone.isBlendCompatibleWith(blend.secondary())) {
            double roll = ZoneResolver.sampleBlendNoise(worldSeed, blockX, blockZ);
            return (roll < blend.blendRatio()) ? blend.secondary() : chunkZone;
        }
        return chunkZone;
    }

    /**
     * Bounded, invocation-local ownership and neighbor state. The arrays are
     * indexed by enum ordinal and created once per feature placement, avoiding
     * map scans, allocations, and storage mutation from the per-column path.
     */
    private static final class InvocationZoneCache {
        private static final int WEST = 0;
        private static final int EAST = 1;
        private static final int NORTH = 2;
        private static final int SOUTH = 3;

        private final long worldSeed;
        private final int chunkX;
        private final int chunkZ;
        private final ZoneStorage storage;
        private final ZoneType[] zones = new ZoneType[BiomeType.values().length];
        private final boolean[] resolved = new boolean[BiomeType.values().length];
        private final ZoneStorage.ChunkSnapshot[] neighbors = new ZoneStorage.ChunkSnapshot[4];
        private final boolean[] neighborsRead = new boolean[4];

        InvocationZoneCache(long worldSeed, int chunkX, int chunkZ, ZoneStorage storage) {
            this.worldSeed = worldSeed;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.storage = storage;
        }

        ZoneType zoneFor(BiomeType archetype) {
            int ordinal = archetype.ordinal();
            if (!resolved[ordinal]) {
                zones[ordinal] = storage != null
                    ? storage.getOrAssignZone(worldSeed, chunkX, chunkZ, archetype)
                    : ZoneResolver.getZone(worldSeed, chunkX * 16 + 8, chunkZ * 16 + 8, archetype);
                resolved[ordinal] = true;
            }
            return zones[ordinal];
        }

        boolean isDifferentNeighbor(int direction, BiomeType archetype, ZoneType thisZone) {
            ZoneType neighbor = neighborAt(direction, archetype);
            return neighbor != null && neighbor != thisZone;
        }

        boolean hasNeighborZone(BiomeType archetype, ZoneType wanted) {
            return neighborAt(WEST, archetype) == wanted
                || neighborAt(EAST, archetype) == wanted
                || neighborAt(NORTH, archetype) == wanted
                || neighborAt(SOUTH, archetype) == wanted;
        }

        private ZoneType neighborAt(int direction, BiomeType archetype) {
            if (storage == null) return null;
            if (!neighborsRead[direction]) {
                int neighborX = chunkX;
                int neighborZ = chunkZ;
                if (direction == WEST) neighborX--;
                else if (direction == EAST) neighborX++;
                else if (direction == NORTH) neighborZ--;
                else neighborZ++;
                // Read-only exact-archetype lookup. An unassigned frontier stays
                // null rather than creating a blend ring or new ownership.
                neighbors[direction] = storage.getAssignmentSnapshot(neighborX, neighborZ);
                neighborsRead[direction] = true;
            }
            ZoneStorage.ChunkSnapshot neighbor = neighbors[direction];
            return neighbor != null ? neighbor.neighborZone(archetype) : null;
        }

        String describeCoverage(int[] coverage) {
            StringBuilder result = new StringBuilder();
            for (BiomeType type : BiomeType.values()) {
                int count = coverage[type.ordinal()];
                if (count == 0) continue;
                if (result.length() > 0) result.append(',');
                result.append(type.name()).append('=').append(count);
                if (resolved[type.ordinal()]) {
                    result.append('/').append(zones[type.ordinal()].name());
                }
            }
            return result.toString();
        }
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
     * Returns the per-zone tinted grass block for cosmetic zones.
     * Falls back to tungGrass / native surface if no tinted grass is registered.
     */
    private static BlockState getZoneGrassTop(ZoneType zone, BiomeDefinition definition, Block tungGrass) {
        if (zone == ZoneType.TUNG) return Blocks.GRASS_BLOCK.defaultBlockState();
        if (ModBlocks.tintedGrassMap != null) {
            String zoneName = zone.name().toLowerCase();
            if (zone.isHybrid()) zoneName = ParameterizedBiome.getTungGrassVariant(definition);
            Block tintedGrass = ModBlocks.tintedGrassMap.get(zoneName);
            if (tintedGrass != null) return tintedGrass.defaultBlockState();
        }
        return getTungOrNativeTop(definition, tungGrass);
    }

    private static BlockState getTungOrNativeTop(BiomeDefinition definition, Block tungGrass) {
        Block top = resolveBlock(definition.surfaceBlockA());
        if (top != null && top != Blocks.AIR && top != tungGrass) {
            return top.defaultBlockState();
        }
        return tungGrass.defaultBlockState();
    }

    private static BlockState getTungOrNativeFiller(BiomeDefinition definition, Block tungDirt) {
        Block filler = resolveBlock(definition.surfaceBlockB());
        if (filler != null && filler != Blocks.AIR) {
            return filler.defaultBlockState();
        }
        return tungDirt.defaultBlockState();
    }

    private static Block resolveBlock(String id) {
        if (id == null) return null;
        Block modBlock = ModBlocks.get(id);
        if (modBlock != null) return modBlock;
        net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(id);
        Block block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(rl);
        if (block == null || block == Blocks.AIR) return null;
        return block;
    }
}
