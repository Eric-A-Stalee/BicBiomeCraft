package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.TreeTypeWeight;
import com.bicbiomecraft.data.ZoneBlendResult;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import com.mojang.serialization.Codec;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider;

import java.util.Optional;
import java.util.Random;

/**
 * Zone-aware decoration feature for 1.18.2.
 *
 * Ported from 1.16.5 ZoneDecorationFeature with API changes:
 * - Feature.place() now takes FeaturePlaceContext instead of raw params
 * - ISeedReader -> WorldGenLevel
 * - NoFeatureConfig -> NoneFeatureConfiguration
 * - world.getBiome() returns Holder<Biome>; use .value() to get Biome
 * - Heightmap.Type -> Heightmap.Types
 * - net.minecraft.block.* -> net.minecraft.world.level.block.*
 * - net.minecraft.util.math.BlockPos -> net.minecraft.core.BlockPos
 * - VineBlock in net.minecraft.world.level.block
 *
 * Handles: trees, vegetation, fire, crystal, mushroom, clouds, ores, mob spawning.
 */
public class ZoneDecorationFeature extends Feature<NoneFeatureConfiguration> {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");
    private static int decorationMissCount = 0;
    private static final ChromaticColorProvider CHROMATIC_PROVIDER = new ChromaticColorProvider(0.007);

    // Cloud block caches
    private static Block cachedCloudBlock;
    private static Block cachedCloudRedBlock;
    private static Block cachedCloudPendulumBlock;
    private static boolean cloudBlocksCached = false;

    // Zone block caches
    private static Block cachedTungGrass;
    private static Block cachedTungDirt;
    private static boolean zoneBlocksCached = false;

    private static final long CLOUD_SEED_OFFSET = 0x7C10D5EED0L;
    private static final double CLOUD_NOISE_SCALE = 0.003;

    public ZoneDecorationFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel world = context.level();
        // 1.19.4: FeaturePlaceContext.random() returns RandomSource; bridge to
        // java.util.Random so all downstream V7.0-ported helpers stay unchanged.
        Random random = new Random(context.random().nextLong());
        BlockPos pos = context.origin();

        int chunkX = (pos.getX() >> 4) << 4;
        int chunkZ = (pos.getZ() >> 4) << 4;

        // Try origin first (where the feature was triggered — should be near our biome),
        // then chunk center, then grid search. Our biome may only occupy part of the chunk.
        // Probe at surface height, not y=64 — 1.18.2 biomes are 3D and y=64 may resolve
        // to a different biome than the actual surface on high/low terrain.
        ParameterizedBiome pb = ZoneSurfaceFeature.lookupPB(world,
            new BlockPos(pos.getX(), world.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()), pos.getZ()));
        if (pb == null) pb = ZoneSurfaceFeature.lookupPB(world,
            new BlockPos(chunkX + 8, world.getHeight(Heightmap.Types.WORLD_SURFACE, chunkX + 8, chunkZ + 8), chunkZ + 8));
        if (pb == null) {
            // Grid search: 4x4 probe across the chunk
            for (int gx = 2; gx < 16 && pb == null; gx += 4) {
                for (int gz = 2; gz < 16 && pb == null; gz += 4) {
                    pb = ZoneSurfaceFeature.lookupPB(world,
                        new BlockPos(chunkX + gx, world.getHeight(Heightmap.Types.WORLD_SURFACE, chunkX + gx, chunkZ + gz), chunkZ + gz));
                }
            }
        }
        if (pb == null) return false;

        BiomeDefinition definition = pb.getDefinition();
        BiomeType archetype = definition.type();
        boolean zoneVariationEnabled = pb.isZoneVariationEnabled();

        ensureZoneBlocksCached();

        long worldSeed = ZoneStorage.getCachedWorldSeed();
        if (worldSeed == 0) worldSeed = world.getSeed();
        ZoneStorage storage = ZoneStorage.getServerInstance();

        // DEBUG: per-chunk zone assignment log for census (zone_decor)
        ZoneType decorZone = null;
        if (zoneVariationEnabled && storage != null) {
            decorZone = storage.getOrAssignZone(worldSeed,
                (chunkX + 8) >> 4, (chunkZ + 8) >> 4, archetype);
            LOGGER.debug("[zone_decor] chunk {},{} biome={} archetype={} zone={}",
                chunkX >> 4, chunkZ >> 4, definition.id(), archetype.name(),
                decorZone.name());
        } else {
            LOGGER.debug("[zone_decor] chunk {},{} biome={} archetype={} zone=NONE (variation disabled)",
                chunkX >> 4, chunkZ >> 4, definition.id(), archetype.name());
        }

        // --- Ore generation ---
        boolean isNetherZone = false;
        if (!zoneVariationEnabled) {
            isNetherZone = (definition.colorScheme() == ColorScheme.NETHER
                         || definition.colorScheme() == ColorScheme.DEAD);
        } else if (storage != null) {
            ZoneType chunkZone = storage.getOrAssignZone(worldSeed,
                (chunkX + 8) >> 4, (chunkZ + 8) >> 4, archetype);
            isNetherZone = (chunkZone == ZoneType.NETHER || chunkZone == ZoneType.NETHER_HYBRID);
        }
        ModWorldGen.generateOres(world, random, chunkX, chunkZ, isNetherZone);

        // --- Tree generation with per-position biome check ---
        int zoneTrees = definition.treesPerChunk();
        if (zoneVariationEnabled && storage != null) {
            ZoneType chunkZone = storage.getOrAssignZone(worldSeed,
                (chunkX + 8) >> 4, (chunkZ + 8) >> 4, archetype);
            BiomeDefinition zoneDef = BiomeDefinitions.forZone(archetype, chunkZone);
            if (zoneDef != null && zoneDef != definition) {
                zoneTrees = zoneDef.treesPerChunk();
            }
        }

        int treeCount = zoneTrees;
        if (zoneTrees > 0) {
            int jitter = Math.max(2, zoneTrees / 4);
            treeCount = zoneTrees - jitter + random.nextInt(jitter * 2 + 1);
            if (treeCount < 0) treeCount = 0;
        } else if (zoneTrees == 0 && random.nextInt(10) == 0) {
            treeCount = 1;
        }

        int treeAttempts = 0, treePbMiss = 0, treePlaced = 0, treeFailed = 0;
        if (treeCount > 0) {
            for (int i = 0; i < treeCount; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);

                // Per-position biome check: only place tree if our biome is here
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                treeAttempts++;
                ParameterizedBiome posPb = ZoneSurfaceFeature.lookupPB(world, new BlockPos(x, y, z));
                if (posPb == null) { treePbMiss++; continue; }

                // Use this position's PB for definition/archetype (handles chunk borders)
                BiomeDefinition posDef = posPb.getDefinition();
                BiomeType posArchetype = posDef.type();

                ZoneType treeZone;
                if (posPb.isZoneVariationEnabled() && storage != null) {
                    treeZone = resolveZoneThreadSafe(worldSeed, x, z, posArchetype, storage);
                } else if (posPb.isZoneVariationEnabled()) {
                    treeZone = ZoneResolver.getZone(worldSeed, x, z, posArchetype);
                } else {
                    treeZone = ZoneType.TUNG;
                }

                TreeDefinition treeDef = getTreeDefinitionForZone(
                    treeZone, worldSeed, x, z, random, posDef);

                int hugeChance = posArchetype.hugeTreeChance();
                if (hugeChance > 0 && random.nextInt(hugeChance) == 0) {
                    TreeDefinition hugeDef = getHugeVariant(treeDef);
                    if (hugeDef != null) {
                        treeDef = hugeDef;
                    }
                }

                try {
                    ParameterizedTreeGenerator generator = new ParameterizedTreeGenerator(treeDef);
                    if (generator.generateTree(world, random, new BlockPos(x, y, z))) {
                        treePlaced++;
                    } else {
                        treeFailed++;
                    }
                } catch (Exception e) {
                    treeFailed++;
                    LOGGER.warn("Tree gen failed at {},{},{} def={}: {}",
                        x, y, z, treeDef.id(), e.getMessage());
                }
            }
        }
        // DEBUG evidence for the zero-trees bug: attempts vs placements per chunk.
        LOGGER.debug("[trees] chunk {},{} biome={} target={} attempts={} pbMiss={} placed={} failed={}",
            chunkX >> 4, chunkZ >> 4, definition.id(), treeCount,
            treeAttempts, treePbMiss, treePlaced, treeFailed);

        // --- Vegetation generation ---
        BiomeDefinition vegDef = definition;
        if (zoneVariationEnabled && storage != null) {
            ZoneType chunkZoneForVeg = storage.getOrAssignZone(worldSeed,
                (chunkX + 8) >> 4, (chunkZ + 8) >> 4, archetype);
            BiomeDefinition zoneDef = BiomeDefinitions.forZone(archetype, chunkZoneForVeg);
            if (zoneDef != null) {
                vegDef = zoneDef;
            }
        }
        generateVegetation(world, random, chunkX, chunkZ, vegDef, cachedTungGrass);

        // --- Zone-specific decoration ---
        if (zoneVariationEnabled) {
            generateZoneFire(world, random, chunkX, chunkZ, worldSeed, archetype, storage);
            generateCrystalDecoration(world, random, chunkX, chunkZ, worldSeed, archetype, storage);
            generateMushroomDecoration(world, random, chunkX, chunkZ, worldSeed, archetype, storage, context);
            generateCloudDecoration(world, random, chunkX, chunkZ, worldSeed, archetype, storage);
        } else if ("minecraft:netherrack".equals(definition.surfaceBlockA())) {
            // Non-zone Death biomes: fire + clouds
            for (int attempt = 0; attempt < 24; attempt++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if (world.getBlockState(new BlockPos(x, y - 1, z)).getBlock() == Blocks.NETHERRACK
                        && world.getBlockState(new BlockPos(x, y, z)).isAir()) {
                    world.setBlock(new BlockPos(x, y, z), Blocks.FIRE.defaultBlockState(), 2);
                }
            }
            ensureCloudBlocksCached();
            if (cachedCloudRedBlock != null) {
                for (int i = 0; i < 2; i++) {
                    int originX = chunkX + random.nextInt(16);
                    int originY = 80 + random.nextInt(100);
                    int originZ = chunkZ + random.nextInt(16);
                    generateCloudScatter(world, random, originX, originY, originZ,
                        cachedCloudRedBlock, 10, 10, 2, 3);
                }
            }
            if (cachedCloudBlock != null) {
                int originX = chunkX + random.nextInt(16);
                int originY = 80 + random.nextInt(100);
                int originZ = chunkZ + random.nextInt(16);
                generateCloudScatter(world, random, originX, originY, originZ,
                    cachedCloudBlock, 10, 10, 3, 2);
            }
        }

        // --- Zone-gated custom mob spawning ---
        if (zoneVariationEnabled && storage != null) {
            ZoneType spawnZone = storage.getOrAssignZone(worldSeed,
                (chunkX + 8) >> 4, (chunkZ + 8) >> 4, archetype);

            boolean isHostileZone = spawnZone == ZoneType.TUNG
                || spawnZone == ZoneType.NETHER || spawnZone == ZoneType.NETHER_HYBRID;

            if (isHostileZone) {
                if (random.nextDouble() < 1.0 / 40.0) {
                    spawnModEntity(world, ModEntities.TUNG_MONSTER, chunkX, chunkZ, random);
                }
                if (random.nextDouble() < 1.0 / 60.0) {
                    spawnModEntity(world, ModEntities.TUNG_SOUL_EATER, chunkX, chunkZ, random);
                }
            } else {
                if (random.nextDouble() < 1.0 / 25.0) {
                    spawnModEntity(world, ModEntities.WONDERER, chunkX, chunkZ, random);
                }
                if (random.nextDouble() < 1.0 / 37.0) {
                    spawnModEntity(world, ModEntities.NINJA, chunkX, chunkZ, random);
                }
            }
        } else if ("minecraft:netherrack".equals(definition.surfaceBlockA())) {
            if (random.nextDouble() < 1.0 / 40.0) {
                spawnModEntity(world, ModEntities.TUNG_MONSTER, chunkX, chunkZ, random);
            }
            if (random.nextDouble() < 1.0 / 60.0) {
                spawnModEntity(world, ModEntities.TUNG_SOUL_EATER, chunkX, chunkZ, random);
            }
        }

        return true;
    }

    // =========================================================================
    // Tree variant selection (ported from 1.16.5)
    // =========================================================================

    private static TreeDefinition getTreeDefinitionForZone(ZoneType zone, long worldSeed,
            int x, int z, Random random, BiomeDefinition definition) {
        BiomeType archetype = definition.type();

        if (zone.isHybrid()) {
            String exoticFamily = zone.exoticTreeFamily();
            if (exoticFamily != null && random.nextInt(10) < 3) {
                return getTreeDefForFamily(exoticFamily);
            }
            return getTreeWithTypeRoll(archetype, zone, random, worldSeed, x, z, definition);
        }

        String family = zone.treeFamily();

        if (zone == ZoneType.NETHER || zone == ZoneType.GLASS
                || zone == ZoneType.CRYSTAL || zone == ZoneType.MUSHROOM) {
            return getTreeDefForFamily(family);
        }

        return getTreeWithTypeRoll(archetype, zone, random, worldSeed, x, z, definition);
    }

    private static TreeDefinition getTreeWithTypeRoll(BiomeType archetype, ZoneType zone,
            Random random, long worldSeed, int x, int z, BiomeDefinition definition) {
        String family = zone.treeFamily();
        String rolledType = rollVanillaTreeType(archetype, random, definition);

        if (rolledType == null) {
            if (!"tung".equals(family)) {
                return combineShapeAndColor(getArchetypeBaseTree(definition), getTreeDefForFamily(family));
            }
            return handleTungZone(worldSeed, x, z, definition);
        }

        TreeDefinition shapeBase = getShapeForVanillaType(rolledType);
        if (shapeBase == null) {
            shapeBase = getArchetypeBaseTree(definition);
        }

        TreeDefinition colorSource;
        if (zone.isTintedZone()) {
            colorSource = getTintedTreeDef(family, rolledType);
        } else if ("tung".equals(family)) {
            String defFamily = getDefinitionTreeFamily(definition);
            if (defFamily != null && !"tung".equals(defFamily)) {
                colorSource = getOakTypeForFamily(defFamily, rolledType);
            } else if (definition.colorScheme() == ColorScheme.CHROMATIC) {
                String chromaticFamily = getChromaticTreeFamily(worldSeed, x, z);
                if (chromaticFamily != null && !"tung".equals(chromaticFamily)) {
                    colorSource = getOakTypeForFamily(chromaticFamily, rolledType);
                } else {
                    colorSource = shapeBase;
                }
            } else {
                colorSource = shapeBase;
            }
        } else {
            colorSource = getOakTypeForFamily(family, rolledType);
        }

        return combineShapeAndColor(shapeBase, colorSource);
    }

    private static TreeDefinition handleTungZone(long worldSeed, int x, int z, BiomeDefinition definition) {
        String defFamily = getDefinitionTreeFamily(definition);
        if (defFamily != null && !"tung".equals(defFamily)) {
            return combineShapeAndColor(getArchetypeBaseTree(definition), getTreeDefForFamily(defFamily));
        }
        if (definition.colorScheme() == ColorScheme.CHROMATIC) {
            String chromaticFamily = getChromaticTreeFamily(worldSeed, x, z);
            if (chromaticFamily != null && !"tung".equals(chromaticFamily)) {
                return combineShapeAndColor(getArchetypeBaseTree(definition), getTreeDefForFamily(chromaticFamily));
            }
        }
        return getArchetypeBaseTree(definition);
    }

    private static String getDefinitionTreeFamily(BiomeDefinition definition) {
        String treeGenId = definition.treeGeneratorId();
        if (treeGenId == null) return null;
        String stripped = treeGenId.replace("bicbiome:", "");
        if (stripped.startsWith("nether_")) return "nether";
        if (stripped.startsWith("glass_"))  return "glass";
        if (stripped.startsWith("purple_")) return "purple";
        if (stripped.startsWith("white_"))  return "white";
        if (stripped.startsWith("yellow_")) return "yellow";
        if (stripped.startsWith("blue_"))   return "blue";
        if (stripped.startsWith("green_"))  return "green";
        if (stripped.startsWith("orange_")) return "orange";
        if (stripped.startsWith("red_"))    return "red";
        if (stripped.startsWith("tung_"))   return "tung";
        return null;
    }

    private static TreeDefinition getArchetypeBaseTree(BiomeDefinition definition) {
        String treeId = definition.type().baseTreeId();
        if (treeId != null) {
            TreeDefinition def = TreeDefinitions.byId(treeId);
            if (def != null) return def;
        }
        return TreeDefinitions.TUNG_NORMAL;
    }

    private static String rollVanillaTreeType(BiomeType archetype, Random random,
            BiomeDefinition definition) {
        TreeTypeWeight[] weights = definition.treeTypeWeights();
        if (weights == null) {
            weights = archetype.treeTypeWeights();
        }
        if (weights == null || weights.length == 0) return null;
        if (weights.length == 1) return weights[0].type();

        double roll = random.nextDouble();
        double cumulative = 0.0;
        for (TreeTypeWeight w : weights) {
            cumulative += w.weight();
            if (roll < cumulative) return w.type();
        }
        return weights[weights.length - 1].type();
    }

    private static TreeDefinition getTreeDefForFamily(String family) {
        if ("nether".equals(family)) return TreeDefinitions.NETHER_NORMAL;
        if ("glass".equals(family))  return TreeDefinitions.GLASS_NORMAL;
        if ("purple".equals(family)) return TreeDefinitions.PURPLE_NORMAL;
        if ("white".equals(family))  return TreeDefinitions.WHITE_NORMAL;
        if ("yellow".equals(family)) return TreeDefinitions.YELLOW_NORMAL;
        if ("blue".equals(family))   return TreeDefinitions.BLUE_OAK;
        if ("green".equals(family))  return TreeDefinitions.GREEN_OAK;
        if ("orange".equals(family)) return TreeDefinitions.ORANGE_OAK;
        if ("red".equals(family))    return TreeDefinitions.RED_OAK;
        return TreeDefinitions.TUNG_NORMAL;
    }

    private static final String[] CHROMATIC_TREE_FAMILIES = {
        "blue", "green", "red", "yellow", "orange", "purple",
        "green", "tung", "purple", "orange",
    };

    private static String getChromaticTreeFamily(long worldSeed, int x, int z) {
        int index = CHROMATIC_PROVIDER.getPaletteIndex(worldSeed, x, z);
        if (index >= 0 && index < CHROMATIC_TREE_FAMILIES.length) {
            return CHROMATIC_TREE_FAMILIES[index];
        }
        return "tung";
    }

    private static TreeDefinition getShapeForVanillaType(String vanillaType) {
        if ("acacia".equals(vanillaType)) return TreeDefinitions.TUNG_ACACIA;
        if ("spruce".equals(vanillaType)) return TreeDefinitions.TUNG_SPRUCE;
        if ("birch".equals(vanillaType))  return TreeDefinitions.TUNG_BIRCH;
        if ("swamp".equals(vanillaType))  return TreeDefinitions.TUNG_SWAMP;
        if ("big_oak".equals(vanillaType)) return TreeDefinitions.TUNG_HUGE;
        return null;
    }

    private static TreeDefinition getOakTypeForFamily(String family, String rolledType) {
        if (!"oak".equals(rolledType)) {
            String id = "bicbiome:" + family + "_" + rolledType + "_tree";
            TreeDefinition def = TreeDefinitions.byId(id);
            if (def != null) return def;
        }
        return getTreeDefForFamily(family);
    }

    private static TreeDefinition getTintedTreeDef(String tintFamily, String vanillaType) {
        if ("oak".equals(vanillaType)) {
            return getTreeDefForFamily(tintFamily);
        }
        String id = "bicbiome:" + tintFamily + "_" + vanillaType + "_tree";
        TreeDefinition def = TreeDefinitions.byId(id);
        return def != null ? def : getTreeDefForFamily(tintFamily);
    }

    private static TreeDefinition combineShapeAndColor(TreeDefinition shape, TreeDefinition color) {
        if (shape.logBlockId().equals(color.logBlockId())
                && shape.leafBlockId().equals(color.leafBlockId())) {
            return shape;
        }
        return new TreeDefinition(
            color.id(), color.displayName(), color.consolidatedFrom(),
            color.logBlockId(), color.leafBlockId(),
            color.saplingId(), color.hugeSaplingId(),
            shape.minHeight(), shape.maxHeight(), shape.leafRadius(),
            shape.shape(), shape.hasVines(), shape.branchChance(),
            color.tintColor()
        );
    }

    private static TreeDefinition getHugeVariant(TreeDefinition normalDef) {
        if (normalDef.shape() != TreeShape.NORMAL) return null;
        if (normalDef.minHeight() < 5) return null;
        return combineShapeAndColor(TreeDefinitions.TUNG_HUGE, normalDef);
    }

    // =========================================================================
    // Zone resolution (1.18.2 -- no BiomeProvider needed)
    // =========================================================================

    private static ZoneType resolveZoneThreadSafe(long worldSeed, int blockX, int blockZ,
            BiomeType archetype, ZoneStorage storage) {
        if (storage != null) {
            int chunkX = blockX >> 4;
            int chunkZ = blockZ >> 4;
            ZoneType stored = storage.getZone(chunkX, chunkZ);
            if (stored != null) return stored;
            return storage.getOrAssignZone(worldSeed, chunkX, chunkZ, archetype);
        }
        return ZoneResolver.getZone(worldSeed, blockX, blockZ, archetype);
    }

    // =========================================================================
    // Zone block caching
    // =========================================================================

    static void ensureZoneBlocksCached() {
        if (zoneBlocksCached) return;
        // "bicbiome:tung_grass" resolves to the TUNG ParameterizedGrassBlock via the
        // ModBlocks registry alias. "bicbiome:tung_dirt" has NO registered block on
        // any version (1.18.2 included) — vanilla DIRT is the intended filler.
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        Block tungDirt = ModBlocks.get("bicbiome:tung_dirt");
        cachedTungGrass = tungGrass != null ? tungGrass : Blocks.GRASS_BLOCK;
        cachedTungDirt = tungDirt != null ? tungDirt : Blocks.DIRT;
        zoneBlocksCached = true;
    }

    /**
     * Soil check for vegetation on zone surfaces. ZoneSurfaceFeature replaces every
     * grassy zone column with a per-zone tinted ParameterizedGrassBlock (blue, green,
     * ... — not just the tung variant), so comparing against the single cached tung
     * grass block meant vegetation never spawned on zone-tinted surfaces. Same bug
     * class as the tree-soil fix in ParameterizedTreeGenerator.isSoilBlock.
     */
    static boolean isZoneGrass(Block block, Block tungGrass) {
        return block == tungGrass || block instanceof ParameterizedGrassBlock;
    }

    static Block getCachedTungGrass() {
        ensureZoneBlocksCached();
        return cachedTungGrass;
    }

    static Block getCachedTungDirt() {
        ensureZoneBlocksCached();
        return cachedTungDirt;
    }

    // =========================================================================
    // Vegetation generation (ported from 1.16.5)
    // =========================================================================

    private void generateVegetation(WorldGenLevel world, Random random,
            int chunkX, int chunkZ, BiomeDefinition vegDef, Block tungGrass) {

        // --- Flowers ---
        int flowers = vegDef.flowersPerChunk();
        if (flowers != -999 && flowers > 0) {
            for (int i = 0; i < flowers; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos flowerPos = new BlockPos(x, y, z);
                if (world.getBlockState(flowerPos).isAir()) {
                    BlockPos below = flowerPos.below();
                    Block belowBlock = world.getBlockState(below).getBlock();
                    if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                            || isZoneGrass(belowBlock, tungGrass)) {
                        world.setBlock(flowerPos, Blocks.DANDELION.defaultBlockState(), 2);
                    }
                }
                if (random.nextInt(4) == 0) {
                    x = chunkX + random.nextInt(16);
                    z = chunkZ + random.nextInt(16);
                    y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    flowerPos = new BlockPos(x, y, z);
                    if (world.getBlockState(flowerPos).isAir()) {
                        BlockPos below = flowerPos.below();
                        Block belowBlock = world.getBlockState(below).getBlock();
                        if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                                || isZoneGrass(belowBlock, tungGrass)) {
                            world.setBlock(flowerPos, Blocks.POPPY.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // --- Grass (tall grass) ---
        int grass = vegDef.grassPerChunk();
        if (grass != -999 && grass > 0) {
            BlockState grassState = Blocks.GRASS.defaultBlockState();
            for (int i = 0; i < grass; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos grassPos = new BlockPos(x, y, z);
                if (world.getBlockState(grassPos).isAir()) {
                    BlockPos below = grassPos.below();
                    Block belowBlock = world.getBlockState(below).getBlock();
                    if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                            || isZoneGrass(belowBlock, tungGrass)) {
                        world.setBlock(grassPos, grassState, 2);
                    }
                }
            }
        }

        // --- Dead Bushes ---
        int deadBush = vegDef.deadBushPerChunk();
        if (deadBush > 0) {
            BlockState deadBushState = Blocks.DEAD_BUSH.defaultBlockState();
            for (int i = 0; i < deadBush; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos bushPos = new BlockPos(x, y, z);
                if (world.getBlockState(bushPos).isAir()) {
                    Block belowBlock = world.getBlockState(bushPos.below()).getBlock();
                    if (belowBlock == Blocks.SAND || belowBlock == Blocks.SANDSTONE
                            || belowBlock == Blocks.DIRT || belowBlock == Blocks.GRASS_BLOCK
                            || isZoneGrass(belowBlock, tungGrass)
                            || belowBlock == Blocks.NETHERRACK) {
                        world.setBlock(bushPos, deadBushState, 2);
                    }
                }
            }
        }

        // --- Reeds (sugar cane) ---
        int reeds = vegDef.reedsPerChunk();
        if (reeds != -999 && reeds > 0) {
            BlockState reedState = Blocks.SUGAR_CANE.defaultBlockState();
            for (int i = 0; i < reeds; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos reedPos = new BlockPos(x, y, z);
                if (world.getBlockState(reedPos).isAir()) {
                    Block belowBlock = world.getBlockState(reedPos.below()).getBlock();
                    if ((belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                            || belowBlock == Blocks.SAND || isZoneGrass(belowBlock, tungGrass))
                            && hasAdjacentWater(world, reedPos.below())) {
                        world.setBlock(reedPos, reedState, 2);
                    }
                }
            }
        }
        // Fixed +10 reed bonus (V7.0)
        {
            BlockState reedState = Blocks.SUGAR_CANE.defaultBlockState();
            for (int i = 0; i < 10; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos reedPos = new BlockPos(x, y, z);
                if (world.getBlockState(reedPos).isAir()) {
                    Block belowBlock = world.getBlockState(reedPos.below()).getBlock();
                    if ((belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                            || belowBlock == Blocks.SAND || isZoneGrass(belowBlock, tungGrass))
                            && hasAdjacentWater(world, reedPos.below())) {
                        world.setBlock(reedPos, reedState, 2);
                    }
                }
            }
        }

        // --- Water Lilies ---
        int waterLily = vegDef.waterLilyPerChunk();
        if (waterLily > 0) {
            for (int i = 0; i < waterLily; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = random.nextInt(128);
                while (y > 0 && world.getBlockState(new BlockPos(x, y - 1, z)).isAir()) y--;
                BlockPos lilyPos = new BlockPos(x, y, z);
                if (world.getBlockState(lilyPos).isAir()
                        && world.getBlockState(lilyPos.below()).getBlock() == Blocks.WATER) {
                    world.setBlock(lilyPos, Blocks.LILY_PAD.defaultBlockState(), 2);
                }
            }
        }

        // --- Small Mushrooms ---
        int mushrooms = vegDef.mushroomsPerChunk();
        if (mushrooms > 0) {
            for (int i = 0; i < mushrooms; i++) {
                if (random.nextInt(4) == 0) {
                    int x = chunkX + random.nextInt(16);
                    int z = chunkZ + random.nextInt(16);
                    int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    BlockPos mPos = new BlockPos(x, y, z);
                    if (world.getBlockState(mPos).isAir()) {
                        world.setBlock(mPos, Blocks.BROWN_MUSHROOM.defaultBlockState(), 2);
                    }
                }
                if (random.nextInt(8) == 0) {
                    int x = chunkX + random.nextInt(16);
                    int z = chunkZ + random.nextInt(16);
                    int y = random.nextInt(128);
                    BlockPos mPos = new BlockPos(x, y, z);
                    if (world.getBlockState(mPos).isAir()
                            && world.getBlockState(mPos.below()).isSolid()) {
                        world.setBlock(mPos, Blocks.RED_MUSHROOM.defaultBlockState(), 2);
                    }
                }
            }
        }
        // Bonus scattered mushrooms
        if (random.nextInt(4) == 0) {
            int x = chunkX + random.nextInt(16);
            int y = random.nextInt(128);
            int z = chunkZ + random.nextInt(16);
            BlockPos mPos = new BlockPos(x, y, z);
            if (world.getBlockState(mPos).isAir()
                    && world.getBlockState(mPos.below()).isSolid()) {
                world.setBlock(mPos, Blocks.BROWN_MUSHROOM.defaultBlockState(), 2);
            }
        }
        if (random.nextInt(8) == 0) {
            int x = chunkX + random.nextInt(16);
            int y = random.nextInt(128);
            int z = chunkZ + random.nextInt(16);
            BlockPos mPos = new BlockPos(x, y, z);
            if (world.getBlockState(mPos).isAir()
                    && world.getBlockState(mPos.below()).isSolid()) {
                world.setBlock(mPos, Blocks.RED_MUSHROOM.defaultBlockState(), 2);
            }
        }

        // --- Cacti ---
        int cacti = vegDef.cactiPerChunk();
        if (cacti > 0) {
            BlockState cactusState = Blocks.CACTUS.defaultBlockState();
            for (int i = 0; i < cacti; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos cactusPos = new BlockPos(x, y, z);
                if (world.getBlockState(cactusPos).isAir()
                        && world.getBlockState(cactusPos.below()).getBlock() == Blocks.SAND
                        && world.getBlockState(cactusPos.north()).isAir()
                        && world.getBlockState(cactusPos.south()).isAir()
                        && world.getBlockState(cactusPos.east()).isAir()
                        && world.getBlockState(cactusPos.west()).isAir()) {
                    world.setBlock(cactusPos, cactusState, 2);
                }
            }
        }

        // --- Mod Plants (yamariki, hamuraika, sajamila, reyuki) ---
        if (ModBlocks.plantBlocks != null && ModBlocks.plantBlocks.length == 4) {
            int[] plantCounts = {3, 2, 3, 2};
            for (int p = 0; p < 4; p++) {
                Block plantBlock = ModBlocks.plantBlocks[p];
                if (plantBlock == null) continue;
                BlockState plantState = plantBlock.defaultBlockState();
                for (int i = 0; i < plantCounts[p]; i++) {
                    int baseX = chunkX + random.nextInt(16);
                    int baseY = random.nextInt(150);
                    int baseZ = chunkZ + random.nextInt(16);
                    for (int attempt = 0; attempt < 64; attempt++) {
                        int px = baseX + random.nextInt(8) - random.nextInt(8);
                        int py = baseY + random.nextInt(4) - random.nextInt(4);
                        int pz = baseZ + random.nextInt(8) - random.nextInt(8);
                        if (py < -64 || py > 318) continue;
                        BlockPos plantPos = new BlockPos(px, py, pz);
                        if (!world.getBlockState(plantPos).isAir()) continue;
                        Block belowBlock = world.getBlockState(plantPos.below()).getBlock();
                        if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                                || belowBlock == Blocks.FARMLAND || isZoneGrass(belowBlock, tungGrass)) {
                            world.setBlock(plantPos, plantState, 2);
                        }
                    }
                }
            }
        }

        // --- Moss ---
        if (ModBlocks.mossBlocks != null && ModBlocks.mossBlocks.length == 2) {
            int[] mossCounts = {6, 4};
            for (int m = 0; m < 2; m++) {
                Block mossBlock = ModBlocks.mossBlocks[m];
                if (mossBlock == null) continue;
                BlockState mossState = mossBlock.defaultBlockState();
                for (int i = 0; i < mossCounts[m]; i++) {
                    int baseX = chunkX + random.nextInt(16);
                    int baseY = random.nextInt(150);
                    int baseZ = chunkZ + random.nextInt(16);
                    for (int attempt = 0; attempt < 64; attempt++) {
                        int mx = baseX + random.nextInt(8) - random.nextInt(8);
                        int my = baseY + random.nextInt(4) - random.nextInt(4);
                        int mz = baseZ + random.nextInt(8) - random.nextInt(8);
                        if (my < -64 || my > 318) continue;
                        BlockPos mossPos = new BlockPos(mx, my, mz);
                        if (!world.getBlockState(mossPos).isAir()) continue;
                        Block belowBlock = world.getBlockState(mossPos.below()).getBlock();
                        if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                                || belowBlock == Blocks.FARMLAND) {
                            world.setBlock(mossPos, mossState, 2);
                        }
                    }
                }
            }
        }

        // --- Vines ---
        if (vegDef.hasVines()) {
            for (int i = 0; i < 50; i++) {
                int x = chunkX + random.nextInt(16);
                int z = chunkZ + random.nextInt(16);
                int y = 64;
                for (int attempt = 0; attempt < 20; attempt++) {
                    int vy = y + random.nextInt(64) - 32;
                    if (vy < -64 || vy > 318) continue;
                    BlockPos vinePos = new BlockPos(x, vy, z);
                    if (!world.getBlockState(vinePos).isAir()) continue;
                    if (world.getBlockState(vinePos.south()).canOcclude()) {
                        world.setBlock(vinePos, Blocks.VINE.defaultBlockState()
                            .setValue(VineBlock.NORTH, true), 2);
                        break;
                    }
                    if (world.getBlockState(vinePos.north()).canOcclude()) {
                        world.setBlock(vinePos, Blocks.VINE.defaultBlockState()
                            .setValue(VineBlock.SOUTH, true), 2);
                        break;
                    }
                    if (world.getBlockState(vinePos.east()).canOcclude()) {
                        world.setBlock(vinePos, Blocks.VINE.defaultBlockState()
                            .setValue(VineBlock.WEST, true), 2);
                        break;
                    }
                    if (world.getBlockState(vinePos.west()).canOcclude()) {
                        world.setBlock(vinePos, Blocks.VINE.defaultBlockState()
                            .setValue(VineBlock.EAST, true), 2);
                        break;
                    }
                }
            }
        }

        // Bonus water lily
        if (random.nextInt(32) == 0) {
            int x = chunkX + random.nextInt(16);
            int y = random.nextInt(128);
            int z = chunkZ + random.nextInt(16);
            BlockPos lilyPos = new BlockPos(x, y, z);
            if (world.getBlockState(lilyPos).isAir()
                    && world.getBlockState(lilyPos.below()).getBlock() == Blocks.WATER) {
                world.setBlock(lilyPos, Blocks.LILY_PAD.defaultBlockState(), 2);
            }
        }
    }

    private static boolean hasAdjacentWater(WorldGenLevel world, BlockPos pos) {
        return world.getBlockState(pos.north()).getBlock() == Blocks.WATER
            || world.getBlockState(pos.south()).getBlock() == Blocks.WATER
            || world.getBlockState(pos.east()).getBlock() == Blocks.WATER
            || world.getBlockState(pos.west()).getBlock() == Blocks.WATER;
    }

    // =========================================================================
    // Fire generation
    // =========================================================================

    private void generateZoneFire(WorldGenLevel world, Random random, int chunkX, int chunkZ,
            long worldSeed, BiomeType archetype, ZoneStorage storage) {
        if (storage == null) return;

        boolean hasFireZone = false;
        boolean hasBlendFire = false;
        int fireAttempts = 0;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8}, {chunkX, chunkZ},
            {chunkX + 15, chunkZ}, {chunkX, chunkZ + 15}, {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            ZoneType sampleZone = resolveZoneThreadSafe(worldSeed, point[0], point[1], archetype, storage);
            if (sampleZone.generatesFire()) {
                hasFireZone = true;
                int attempts = sampleZone.fireAttempts();
                if (attempts > fireAttempts) fireAttempts = attempts;
            }
        }

        if (!hasFireZone) {
            ZoneType thisZone = resolveZoneThreadSafe(worldSeed, chunkX + 8, chunkZ + 8, archetype, storage);
            if (!thisZone.generatesFire() && thisZone.isBlendCompatibleWith(ZoneType.NETHER)) {
                int cX = (chunkX + 8) >> 4;
                int cZ = (chunkZ + 8) >> 4;
                for (int[] dir : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
                    ZoneType neighborZone = storage.getZone(cX + dir[0], cZ + dir[1]);
                    if (neighborZone != null && neighborZone.generatesFire()) {
                        hasBlendFire = true;
                        break;
                    }
                }
            }
        }

        if (!hasFireZone && !hasBlendFire) return;
        if (!hasFireZone && hasBlendFire) fireAttempts = 2;

        for (int attempt = 0; attempt < fireAttempts; attempt++) {
            int x = chunkX + random.nextInt(16);
            int z = chunkZ + random.nextInt(16);

            ZoneType posZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage);

            if (!posZone.generatesFire()) {
                if (!posZone.isBlendCompatibleWith(ZoneType.NETHER)) continue;
                int pChunkX = x >> 4;
                int pChunkZ = z >> 4;
                boolean neighborHasFire = false;
                for (int[] dir : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
                    ZoneType nz = storage.getZone(pChunkX + dir[0], pChunkZ + dir[1]);
                    if (nz != null && nz.generatesFire()) { neighborHasFire = true; break; }
                }
                if (!neighborHasFire) continue;
                ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z, archetype);
                if (!blend.isBlending() || blend.secondary() == null
                        || !blend.secondary().generatesFire()) continue;
                double roll = ZoneResolver.sampleBlendNoise(worldSeed, x, z);
                if (roll >= blend.blendRatio()) continue;
            } else if (posZone.isHybrid()) {
                double mixValue = ZoneResolver.sampleMixNoise(worldSeed, x, z);
                if (mixValue >= posZone.secondaryMixRate()) continue;
            }

            int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (world.getBlockState(new BlockPos(x, y - 1, z)).getBlock() == Blocks.NETHERRACK
                    && world.getBlockState(new BlockPos(x, y, z)).isAir()) {
                world.setBlock(new BlockPos(x, y, z), Blocks.FIRE.defaultBlockState(), 2);
            }
        }
    }

    // =========================================================================
    // Crystal decoration
    // =========================================================================

    private void generateCrystalDecoration(WorldGenLevel world, Random random, int chunkX, int chunkZ,
            long worldSeed, BiomeType archetype, ZoneStorage storage) {
        if (storage == null) return;

        boolean hasCrystalZone = false;
        boolean isPure = false;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8}, {chunkX, chunkZ},
            {chunkX + 15, chunkZ}, {chunkX, chunkZ + 15}, {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            ZoneType sampleZone = resolveZoneThreadSafe(worldSeed, point[0], point[1], archetype, storage);
            if (sampleZone == ZoneType.CRYSTAL || sampleZone == ZoneType.CRYSTAL_HYBRID) {
                hasCrystalZone = true;
                if (sampleZone == ZoneType.CRYSTAL) isPure = true;
            }
        }

        if (!hasCrystalZone) return;

        int attempts = isPure ? 48 : 12;
        for (int attempt = 0; attempt < attempts; attempt++) {
            int x = chunkX + random.nextInt(16);
            int z = chunkZ + random.nextInt(16);

            ZoneType posZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage);
            if (posZone != ZoneType.CRYSTAL && posZone != ZoneType.CRYSTAL_HYBRID) continue;

            int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (world.getBlockState(new BlockPos(x, y, z)).isAir()) {
                int roll = random.nextInt(20);
                Block decoration;
                if (roll < 10) decoration = Blocks.ICE;
                else if (roll < 19) decoration = Blocks.PACKED_ICE;
                else decoration = Blocks.GLOWSTONE;
                world.setBlock(new BlockPos(x, y, z), decoration.defaultBlockState(), 2);
            }
        }
    }

    // =========================================================================
    // Mushroom decoration
    // =========================================================================

    private void generateMushroomDecoration(WorldGenLevel world, Random random, int chunkX, int chunkZ,
            long worldSeed, BiomeType archetype, ZoneStorage storage,
            FeaturePlaceContext<NoneFeatureConfiguration> outerContext) {
        if (storage == null) return;

        boolean hasMushroomZone = false;
        boolean isPure = false;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8}, {chunkX, chunkZ},
            {chunkX + 15, chunkZ}, {chunkX, chunkZ + 15}, {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            ZoneType sampleZone = resolveZoneThreadSafe(worldSeed, point[0], point[1], archetype, storage);
            if (sampleZone == ZoneType.MUSHROOM || sampleZone == ZoneType.MUSHROOM_HYBRID) {
                hasMushroomZone = true;
                if (sampleZone == ZoneType.MUSHROOM) isPure = true;
            }
        }

        if (!hasMushroomZone) return;

        int giantAttempts = isPure ? 3 : 1;
        int scatterAttempts = isPure ? 32 : 10;

        for (int attempt = 0; attempt < giantAttempts; attempt++) {
            int x = chunkX + random.nextInt(16);
            int z = chunkZ + random.nextInt(16);

            ZoneType posZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage);
            if (posZone != ZoneType.MUSHROOM && posZone != ZoneType.MUSHROOM_HYBRID) continue;

            int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            BlockPos mushroomPos = new BlockPos(x, y, z);
            // 1.19.4: FeaturePlaceContext takes RandomSource — derive one from our Random
            net.minecraft.util.RandomSource rs = net.minecraft.util.RandomSource.create(random.nextLong());
            if (random.nextBoolean()) {
                HugeMushroomFeatureConfiguration brownConfig = new HugeMushroomFeatureConfiguration(
                    SimpleStateProvider.simple(Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState()),
                    SimpleStateProvider.simple(Blocks.MUSHROOM_STEM.defaultBlockState()), 3);
                Feature.HUGE_BROWN_MUSHROOM.place(new FeaturePlaceContext<>(
                    Optional.empty(), world, outerContext.chunkGenerator(), rs, mushroomPos, brownConfig));
            } else {
                HugeMushroomFeatureConfiguration redConfig = new HugeMushroomFeatureConfiguration(
                    SimpleStateProvider.simple(Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()),
                    SimpleStateProvider.simple(Blocks.MUSHROOM_STEM.defaultBlockState()), 2);
                Feature.HUGE_RED_MUSHROOM.place(new FeaturePlaceContext<>(
                    Optional.empty(), world, outerContext.chunkGenerator(), rs, mushroomPos, redConfig));
            }
        }

        for (int attempt = 0; attempt < scatterAttempts; attempt++) {
            int x = chunkX + random.nextInt(16);
            int z = chunkZ + random.nextInt(16);

            ZoneType posZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage);
            if (posZone != ZoneType.MUSHROOM && posZone != ZoneType.MUSHROOM_HYBRID) continue;

            int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (world.getBlockState(new BlockPos(x, y, z)).isAir()) {
                Block mushroom = random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM;
                world.setBlock(new BlockPos(x, y, z), mushroom.defaultBlockState(), 2);
            }
        }
    }

    // =========================================================================
    // Cloud generation
    // =========================================================================

    private static void ensureCloudBlocksCached() {
        if (cloudBlocksCached) return;
        if (ModBlocks.cloudBlocks != null && ModBlocks.cloudBlocks.length == 3) {
            cachedCloudBlock = ModBlocks.cloudBlocks[0];
            cachedCloudRedBlock = ModBlocks.cloudBlocks[1];
            cachedCloudPendulumBlock = ModBlocks.cloudBlocks[2];
        }
        cloudBlocksCached = true;
    }

    private void generateCloudDecoration(WorldGenLevel world, Random random, int chunkX, int chunkZ,
            long worldSeed, BiomeType archetype, ZoneStorage storage) {
        if (storage == null) return;
        ensureCloudBlocksCached();
        if (cachedCloudBlock == null) return;

        ZoneType chunkZone = resolveZoneThreadSafe(worldSeed, chunkX + 8, chunkZ + 8, archetype, storage);

        int tclAttempts = chunkZone.tclAttempts();
        int ptclAttempts = chunkZone.ptclAttempts();
        int ttpclAttempts = chunkZone.ttpclAttempts();
        int trclAttempts = chunkZone.trclAttempts();

        if (tclAttempts == 0 && ptclAttempts == 0 && ttpclAttempts == 0 && trclAttempts == 0) return;

        double cloudNoise = sampleCloudNoise(worldSeed, chunkX + 8, chunkZ + 8);
        if (cloudNoise < 0.25) return;
        int baseY = 192 + (int)(cloudNoise * 60);
        int altJitter = 12 + (int)(cloudNoise * 20);
        double densityScale = 0.04 + cloudNoise * 0.12;

        for (int i = 0; i < tclAttempts; i++) {
            if (random.nextDouble() > densityScale) continue;
            int originX = chunkX + random.nextInt(16);
            int originY = baseY + random.nextInt(altJitter) - random.nextInt(altJitter);
            int originZ = chunkZ + random.nextInt(16);
            generateCloudScatter(world, random, originX, originY, originZ,
                cachedCloudBlock, 10, 10, 3, 2);
        }

        for (int i = 0; i < ptclAttempts; i++) {
            if (random.nextDouble() > densityScale) continue;
            int originX = chunkX + random.nextInt(16);
            int originY = baseY + random.nextInt(altJitter) - random.nextInt(altJitter);
            int originZ = chunkZ + random.nextInt(16);
            generateCloudScatter(world, random, originX, originY, originZ,
                cachedCloudPendulumBlock, 1, 1, 6, 6);
        }

        for (int i = 0; i < ttpclAttempts; i++) {
            if (random.nextDouble() > densityScale) continue;
            int originX = chunkX + random.nextInt(16);
            int originY = baseY + 10 + random.nextInt(altJitter);
            int originZ = chunkZ + random.nextInt(16);
            generateCloudScatter(world, random, originX, originY, originZ,
                cachedCloudPendulumBlock, 10, 10, 6, 2);
        }

        for (int i = 0; i < trclAttempts; i++) {
            if (random.nextDouble() > densityScale) continue;
            int originX = chunkX + random.nextInt(16);
            int originY = baseY - 10 + random.nextInt(altJitter);
            int originZ = chunkZ + random.nextInt(16);
            generateCloudScatter(world, random, originX, originY, originZ,
                cachedCloudRedBlock, 10, 10, 2, 3);
        }
    }

    private static void generateCloudScatter(WorldGenLevel world, Random random,
            int originX, int originY, int originZ, Block cloudBlock,
            int xSpread, int zSpread, int yUp, int yDown) {
        BlockState cloudState = cloudBlock.defaultBlockState();
        int clusterCount = Math.max(1, (xSpread * zSpread) / 100);
        for (int cluster = 0; cluster < clusterCount; cluster++) {
            int cx = originX + random.nextInt(xSpread) - random.nextInt(xSpread);
            int cz = originZ + random.nextInt(zSpread) - random.nextInt(zSpread);
            int cy = originY + random.nextInt(yUp) - random.nextInt(yDown);

            if (cy < -64 || cy > 318) continue;

            int radius = 1 + random.nextInt(2);
            int yThickness = 1 + random.nextInt(2);
            for (int dy = 0; dy < yThickness; dy++) {
                int layerRadius = (dy == 0) ? radius : Math.max(1, radius - dy);
                for (int dx = -layerRadius; dx <= layerRadius; dx++) {
                    for (int dz = -layerRadius; dz <= layerRadius; dz++) {
                        if (dx * dx + dz * dz > layerRadius * layerRadius) continue;
                        if (random.nextInt(5) == 0) continue;
                        BlockPos bpos = new BlockPos(cx + dx, cy + dy, cz + dz);
                        if (bpos.getY() > 510) continue;
                        if (world.getBlockState(bpos).isAir()) {
                            world.setBlock(bpos, cloudState, 2);
                        }
                    }
                }
            }
        }
    }

    private static double sampleCloudNoise(long worldSeed, int x, int z) {
        long seed = worldSeed ^ CLOUD_SEED_OFFSET;
        double sx = x * CLOUD_NOISE_SCALE;
        double sz = z * CLOUD_NOISE_SCALE;
        int ix = (sx >= 0) ? (int) sx : (int) sx - 1;
        int iz = (sz >= 0) ? (int) sz : (int) sz - 1;
        double fx = sx - ix;
        double fz = sz - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double v00 = cloudHash(seed, ix, iz);
        double v10 = cloudHash(seed, ix + 1, iz);
        double v01 = cloudHash(seed, ix, iz + 1);
        double v11 = cloudHash(seed, ix + 1, iz + 1);
        double top = v00 + (v10 - v00) * fx;
        double bot = v01 + (v11 - v01) * fx;
        return top + (bot - top) * fz;
    }

    private static double cloudHash(long seed, int x, int z) {
        long h = seed ^ ((long) x * 6364136223846793005L) ^ ((long) z * 1442695040888963407L);
        h = h * 6364136223846793005L + 1442695040888963407L;
        h = h * 6364136223846793005L + 1442695040888963407L;
        return ((double) ((h >>> 1) & 0x7FFFFFFFL)) / (double) 0x7FFFFFFFL;
    }

    // =========================================================================
    // Entity spawning
    // =========================================================================

    private static void spawnModEntity(WorldGenLevel world, EntityType<?> type,
            int chunkX, int chunkZ, Random random) {
        int x = chunkX + random.nextInt(16);
        int z = chunkZ + random.nextInt(16);
        int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        Entity entity = type.create(world.getLevel());
        if (entity != null) {
            entity.setPos(x + 0.5, y, z + 0.5);
            world.addFreshEntity(entity);
        }
    }
}
