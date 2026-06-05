package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.TerrainProfile;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.TreeTypeWeight;
import com.bicbiomecraft.data.ZoneBlendResult;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.block.Blocks;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.feature.BigBrownMushroomFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.IFeatureConfig;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.feature.structure.VillageConfig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * One biome class that handles all behavioral archetypes.
 * Parameters come from BiomeDefinition (behavior/content) and TerrainProfile (elevation).
 *
 * SUB-BIOME ZONE SYSTEM (core innovation):
 * Within a single registered biome ID, everything varies by position — surface blocks,
 * mob spawns, fire generation, trees, and colors — all driven by large-scale zone noise
 * for coherent ~3000-5000-block regions. Each region is uniformly one zone type,
 * ensuring an entire MC biome region falls within a single zone.
 *
 * Pure zones (NETHER, GLASS, CRYSTAL, MUSHROOM) have uniform exotic surfaces.
 * Hybrid zones (NETHER_HYBRID, GLASS_HYBRID, etc.) use fine per-position noise to
 * mix tung grass with the exotic surface at a 30-40% rate.
 *
 * Color variation is handled at RENDER TIME:
 * - Grass/foliage color is derived from the zone type, so each zone has a visually
 *   distinctive color (red-orange in Nether, purple in Purple, cyan in Tung, etc.).
 *   A subtle per-position brightness jitter prevents flat appearance within a zone.
 */
public class ParameterizedBiome extends Biome {

    private final BiomeDefinition definition;
    private final TerrainProfile profile;

    /** Whether this biome uses position-based zone variation for surface/spawns/fire. */
    private final boolean zoneVariationEnabled;

    /** Definition's native surface blocks, resolved lazily. Used as the TUNG-zone
     *  surface so biomes with custom ground (wasteland, desert mountain) keep their
     *  identity when in a tung-surface zone. Null = use default tung_grass/tung_dirt. */
    private Block nativeSurfaceTop;
    private Block nativeSurfaceFiller;
    private boolean nativeSurfaceResolved = false;

    /** Reusable buffer for zone block lookups — avoids allocating Block[] per column
     *  during genTerrainBlocks. Index 0 = topBlock, index 1 = fillerBlock.
     *  Safe because chunk gen is single-threaded per biome instance. */
    private final Block[] blockBuffer = new Block[2];

    private static final ChromaticColorProvider CHROMATIC_PROVIDER = new ChromaticColorProvider(0.007);
    private static int grassDebugCounter = 0;

    // =========================================================================
    // Cached zone block references (resolved lazily on first use)
    // =========================================================================

    private static Block cachedNetherrack;
    private static Block cachedSoulSand;
    private static Block cachedGlass;
    private static Block cachedTungGrass;
    private static Block cachedTungDirt;
    private static Block cachedQuartzBlock;
    private static Block cachedQuartzFiller;
    private static Block cachedMycelium;
    private static Block cachedDirt;
    private static Block cachedIce;
    private static Block cachedPackedIce;
    private static Block cachedGlowstone;
    private static boolean zoneBlocksCached = false;

    /**
     * Build a BiomeBuilder for the 1.13.2 Biome constructor.
     * Replaces BiomeProperties which was removed in 1.13.
     */
    private static Biome.Builder buildProperties(BiomeDefinition definition, TerrainProfile profile) {
        Biome.Builder builder = new Biome.Builder()
            .surfaceBuilder(net.minecraft.world.gen.surfacebuilders.SurfaceBuilder.DEFAULT, net.minecraft.world.gen.surfacebuilders.SurfaceBuilder.GRASS_DIRT_GRAVEL_CONFIG)
            .depth(profile.baseHeight())
            .scale(profile.heightVariation())
            .temperature(definition.temperature())
            .downfall(definition.rainfall())
            .waterColor(4159204)
            .waterFogColor(329011)
            .parent(null);

        if (definition.enableSnow() || definition.temperature() < 0.15F) {
            builder.precipitation(Biome.RainType.SNOW);
        } else if (definition.disableRain()) {
            builder.precipitation(Biome.RainType.NONE);
        } else {
            builder.precipitation(Biome.RainType.RAIN);
        }

        // Categorize based on BiomeType for vanilla compatibility
        builder.category(mapToCategory(definition.type()));

        return builder;
    }

    private static Biome.Category mapToCategory(BiomeType type) {
        switch (type) {
            case JUNGLE:
            case MEGA_JUNGLE:
            case RAINFOREST:
                return Biome.Category.JUNGLE;
            case FOREST:
            case ALL_TREES:
                return Biome.Category.FOREST;
            case SWAMP:
                return Biome.Category.SWAMP;
            case DESERT_MOUNTAIN:
                return Biome.Category.DESERT;
            case SAVANNA:
                return Biome.Category.SAVANNA;
            case GLACIER:
            case WINTER:
                return Biome.Category.ICY;
            case ISLAND:
                return Biome.Category.BEACH;
            case DEATH:
                return Biome.Category.NETHER;
            default:
                return Biome.Category.PLAINS;
        }
    }

    public ParameterizedBiome(int biomeId, BiomeDefinition definition, TerrainProfile profile) {
        super(buildProperties(definition, profile));
        this.definition = definition;
        this.profile = profile;

        // In 1.12.2, biomes are registered via IForgeRegistry in ModBiomes.registerBiomes(),
        // not via Biome.registerBiome(). Set the registry name here for the registry event.
        this.setRegistryName("bicbiomecraft", definition.id().replace("bicbiome:", "") + "_" + profile.id());

        // Enable zone variation for biomes that use CHROMATIC color scheme
        // or biomes flagged as supporting sub-biome zones (all by default).
        // Fixed-surface biomes (e.g., TUNG_DEATH with netherrack) don't vary —
        // they already ARE a specific zone.
        this.zoneVariationEnabled = shouldEnableZoneVariation(definition);

        // For zone-disabled biomes (DEAD, NETHER ColorSchemes), apply the
        // definition's fixed surface blocks so super.genTerrainBlocks() uses
        // them instead of vanilla grass/dirt defaults.
        if (!zoneVariationEnabled) {
            Block top = resolveBlock(definition.surfaceBlockA());
            Block filler = resolveBlock(definition.surfaceBlockB());
            // TODO 1.13.2: topBlock/fillerBlock removed from Biome.
            // Surface configuration is now via CompositeSurfaceBuilder in BiomeBuilder.
            // if (top != null) this.topBlock = top.getDefaultState();
            // if (filler != null) this.fillerBlock = filler.getDefaultState();
        }

        // Decoration from definition
        // TODO 1.13.2: this.decorator.treesPerChunk      = definition.treesPerChunk();
        // TODO 1.13.2: this.decorator.flowersPerChunk     = definition.flowersPerChunk();
        // TODO 1.13.2: this.decorator.grassPerChunk       = definition.grassPerChunk();
        // TODO 1.13.2: this.decorator.deadBushPerChunk    = definition.deadBushPerChunk();
        // TODO 1.13.2: this.decorator.mushroomsPerChunk   = definition.mushroomsPerChunk();
        // TODO 1.13.2: this.decorator.reedsPerChunk       = definition.reedsPerChunk();
        // TODO 1.13.2: this.decorator.clayPerChunk        = definition.clayPerChunk();
        // TODO 1.13.2: this.decorator.waterlilyPerChunk   = definition.waterLilyPerChunk();
        // TODO 1.13.2: this.decorator.cactiPerChunk       = definition.cactiPerChunk();

        // Spawn list registration from BiomeDefinition data.
        // In 1.14.4, SpawnListEntry uses EntityType<?> and addSpawn(EntityClassification, SpawnListEntry).
        addSpawnEntries(definition.monsterSpawns(), EntityClassification.MONSTER);
        addSpawnEntries(definition.creatureSpawns(), EntityClassification.CREATURE);
        addSpawnEntries(definition.waterCreatureSpawns(), EntityClassification.WATER_CREATURE);

        // -----------------------------------------------------------------
        // Structure registration (1.14.4 per-biome approach)
        // Replaces the 1.12.2 BicScatteredFeature reflection hack.
        // Structure type is driven by BiomeType from the data layer.
        // In 1.14.4, villages use Jigsaw pools (String path + size)
        // instead of the old VillagePieces.Type enum from 1.13.2.
        // -----------------------------------------------------------------
        registerStructuresForType(definition.type());
    }

    /**
     * Registers vanilla structure features based on the BiomeType archetype.
     * Called from the constructor after super() is complete.
     *
     * Mapping (matching vanilla biome behavior):
     *   JUNGLE, MEGA_JUNGLE, RAINFOREST -> jungle temples
     *   SWAMP                           -> witch huts
     *   GRASSLAND, MEADOW, HILLS        -> villages (plains style)
     *   SAVANNA                         -> villages (savanna style)
     *   DESERT_MOUNTAIN                 -> desert temples + villages (desert style)
     *
     * In 1.14.4, villages use Jigsaw-based VillageConfig(String startPool, int size)
     * instead of the 1.13.2 VillagePieces.Type enum. Pool paths match vanilla:
     *   "village/plains/town_centers", "village/savanna/town_centers",
     *   "village/desert/town_centers". Size 6 matches vanilla defaults.
     */
    private void registerStructuresForType(BiomeType type) {
        switch (type) {
            case JUNGLE:
            case MEGA_JUNGLE:
            case RAINFOREST:
                this.addStructure(Feature.JUNGLE_TEMPLE, IFeatureConfig.NO_FEATURE_CONFIG);
                break;

            case SWAMP:
                this.addStructure(Feature.SWAMP_HUT, IFeatureConfig.NO_FEATURE_CONFIG);
                break;

            case GRASSLAND:
            case MEADOW:
            case HILLS:
                this.addStructure(Feature.VILLAGE, new VillageConfig("village/plains/town_centers", 6));
                break;

            case SAVANNA:
                this.addStructure(Feature.VILLAGE, new VillageConfig("village/savanna/town_centers", 6));
                break;

            case DESERT_MOUNTAIN:
                this.addStructure(Feature.DESERT_PYRAMID, IFeatureConfig.NO_FEATURE_CONFIG);
                this.addStructure(Feature.VILLAGE, new VillageConfig("village/desert/town_centers", 6));
                break;

            default:
                break;
        }
    }

    // =========================================================================
    // Zone-driven terrain generation
    // =========================================================================

    /**
     * Override genTerrainBlocks to provide per-position surface blocks based on zone type.
     *
     * For pure zones: uniform surface — netherrack, glass, quartz, mycelium, or tung grass.
     * For hybrid zones: fine per-position noise mixes tung grass with the exotic surface
     * at the zone's secondaryMixRate() (~30-40%).
     */
    // TODO: In 1.13.2, genTerrainBlocks() is replaced by buildSurface().
    // The zone-driven surface block replacement needs to be reimplemented
    // using the new buildSurface API that takes IChunk instead of ChunkPrimer
    // and has different parameters. For now, zone surface replacement is disabled.
    // @Override
    public void genTerrainBlocks_DISABLED(World world, Random random, net.minecraft.world.chunk.IChunk chunk,
                                  int x, int z, double noise) {
        if (!zoneVariationEnabled) {
            return;
        }

        ensureZoneBlocksCached();

        // Determine which zone this chunk belongs to via flood-fill storage.
        // Convert block coordinates to chunk coordinates for the storage lookup.
        BiomeType archetype = definition.type();
        long seed = world.getSeed();
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(world);
        ZoneType chunkZone = storage.getOrAssignZone(world, chunkX, chunkZ, archetype);
        if (chunkZone == null) {
            System.err.println("[BicBiomeCraft] WARNING: null zone at chunk " + chunkX + "," + chunkZ);
        }

        // Blend: use Voronoi to detect transition strips, but validate the
        // secondary zone against ZoneStorage so we never bleed in a zone that
        // flood-fill says doesn't exist nearby.
        ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(seed, x, z, archetype);

        // TODO 1.13.2: topBlock/fillerBlock removed. Surface replacement disabled.
        // Save original surface blocks
        // net.minecraft.block.BlockState originalTop = this.topBlock;
        // net.minecraft.block.BlockState originalFiller = this.fillerBlock;

        // Determine surface blocks using the flood-fill stored zone as primary.
        // Only apply blend if the Voronoi-detected secondary zone actually exists
        // in a neighboring chunk's ZoneStorage (otherwise flood-fill unified the
        // region and the Voronoi boundary is a phantom).
        if (blend.isBlending() && blend.secondary() != null && blend.secondary() != chunkZone
                && neighborHasZone(storage, chunkX, chunkZ, blend.secondary())
                && chunkZone.isBlendCompatibleWith(blend.secondary())) {
            double roll = ZoneResolver.sampleBlendNoise(seed, x, z);
            if (roll < blend.blendRatio()) {
                fillBlocksForPosition(blockBuffer, blend.secondary(), seed, x, z);
            } else {
                fillBlocksForPosition(blockBuffer, chunkZone, seed, x, z);
            }
        } else {
            fillBlocksForPosition(blockBuffer, chunkZone, seed, x, z);
        }
        // Substitute the biome's native surface when the zone uses tung_grass.
        // This preserves biome identity — wasteland keeps wland_block, desert
        // mountain keeps desert_block — while exotic zones still override.
        ensureNativeSurface();
        if (blockBuffer[0] == cachedTungGrass && nativeSurfaceTop != null) {
            blockBuffer[0] = nativeSurfaceTop;
        }
        if (blockBuffer[1] == cachedTungDirt && nativeSurfaceFiller != null) {
            blockBuffer[1] = nativeSurfaceFiller;
        }

        // TODO 1.13.2: topBlock/fillerBlock removed. Zone surface replacement needs
        // to be reimplemented via custom ISurfaceBuilder that reads zone data.
        // this.topBlock = blockBuffer[0].getDefaultState();
        // this.fillerBlock = blockBuffer[1].getDefaultState();
        // this.generateBiomeTerrain(world, random, chunk, x, z, noise);
        // this.topBlock = originalTop;
        // this.fillerBlock = originalFiller;
    }

    /**
     * Fills out[0]=topBlock, out[1]=fillerBlock for the given zone at a position.
     * For pure zones: uniform surface.
     * For hybrid zones: fine-scale mix noise chooses primary or secondary surface.
     */
    private static void fillBlocksForPosition(Block[] out, ZoneType zone, long worldSeed, int x, int z) {
        if (zone.isHybrid()) {
            double mixValue = ZoneResolver.sampleMixNoise(worldSeed, x, z);
            if (mixValue < zone.secondaryMixRate()) {
                fillBlocksForZone(out, zone.pureVariant());
            } else {
                out[0] = cachedTungGrass;
                out[1] = cachedTungDirt;
            }
            return;
        }
        fillBlocksForZone(out, zone);
    }

    /**
     * Fills out[0]=topBlock, out[1]=fillerBlock for the given pure zone type.
     */
    private static void fillBlocksForZone(Block[] out, ZoneType zone) {
        switch (zone) {
            case NETHER:
                out[0] = cachedNetherrack; out[1] = cachedSoulSand; break;
            case GLASS:
                out[0] = cachedGlass; out[1] = cachedIce; break;
            case CRYSTAL:
                out[0] = cachedQuartzBlock; out[1] = cachedQuartzFiller; break;
            case MUSHROOM:
                out[0] = cachedMycelium; out[1] = cachedDirt; break;
            default:
                out[0] = cachedTungGrass; out[1] = cachedTungDirt; break;
        }
    }

    /**
     * Lazily resolves and caches zone block references.
     * Must be called after block registration is complete (during world gen, not init).
     */
    private static Block resolveBlock(String id) {
        if (id == null) return null;
        // Block.getBlockFromName removed in 1.13.2 -- use registry
        net.minecraft.util.ResourceLocation rl = new net.minecraft.util.ResourceLocation(id);
        return net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(rl);
    }

    private static void ensureZoneBlocksCached() {
        if (zoneBlocksCached) return;

        cachedNetherrack = Blocks.NETHERRACK;
        cachedSoulSand = Blocks.SOUL_SAND;
        cachedGlass = Blocks.GLASS;
        cachedQuartzBlock = Blocks.QUARTZ_BLOCK;
        cachedQuartzFiller = Blocks.QUARTZ_BLOCK;
        cachedMycelium = Blocks.MYCELIUM;
        cachedDirt = Blocks.DIRT;
        cachedIce = Blocks.ICE;
        cachedPackedIce = Blocks.PACKED_ICE;
        cachedGlowstone = Blocks.GLOWSTONE;

        // Mod blocks: try ModBlocks registry first, fall back to vanilla dirt/grass
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        Block tungDirt = ModBlocks.get("bicbiome:tung_dirt");
        cachedTungGrass = tungGrass != null ? tungGrass : Blocks.GRASS_BLOCK;
        cachedTungDirt = tungDirt != null ? tungDirt : Blocks.DIRT;

        zoneBlocksCached = true;
    }

    private void ensureNativeSurface() {
        if (nativeSurfaceResolved) return;
        nativeSurfaceResolved = true;
        ensureZoneBlocksCached();
        Block top = resolveBlock(definition.surfaceBlockA());
        Block filler = resolveBlock(definition.surfaceBlockB());
        // Only store if different from the generic tung_grass/tung_dirt defaults
        if (top != null && top != cachedTungGrass) {
            nativeSurfaceTop = top;
        }
        if (filler != null && filler != cachedTungDirt) {
            nativeSurfaceFiller = filler;
        }
    }

    // =========================================================================
    // Zone-driven decoration (fire, crystal, mushroom)
    // =========================================================================

    /**
     * Returns the sky color for this biome, varying by zone when possible.
     *
     * On the client side, resolves the player's current zone and looks up the
     * zone-specific BiomeDefinition's sky color — recovering the original V7.0
     * behavior where each color variant had its own sky color (red for nether,
     * purple for certain forests, cyan for pillars, etc.).
     *
     * Falls back to the archetype definition's fixed sky color on the server
     * side or when zone lookup is unavailable.
     */
    @Override
    public int getSkyColorByTemp(float temp) {
        if (!zoneVariationEnabled) {
            return definition.skyColor();
        }
        if (!FMLEnvironment.dist.isClient()) {
            return definition.skyColor();
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.world == null || mc.player == null) {
            return definition.skyColor();
        }
        int x = net.minecraft.util.math.MathHelper.floor(mc.player.posX);
        int z = net.minecraft.util.math.MathHelper.floor(mc.player.posZ);
        ZoneType zone = resolveZone(mc.world, mc.world.getSeed(), x, z, definition.type());
        BiomeDefinition zoneDef = BiomeDefinitions.forZone(definition.type(), zone);
        if (zoneDef != null) {
            return zoneDef.skyColor();
        }
        return definition.skyColor();
    }

    /**
     * Returns grass color derived from the zone type at this position.
     * Each zone has a distinctive base color so the landscape visually communicates
     * which zone you're in. A subtle per-position brightness jitter (+-12%) prevents
     * the color from looking perfectly flat within a zone.
     */
    @Override
    @OnlyIn(Dist.CLIENT)
    public int getGrassColor(BlockPos pos) {
        int x = pos.getX();
        int z = pos.getZ();
        World world = net.minecraft.client.Minecraft.getInstance().world;
        if (world == null) return 0x99FFFF;

        ZoneType zone = resolveZone(world, world.getSeed(), x, z, definition.type());

        if (definition.colorScheme() == ColorScheme.CHROMATIC && zone == ZoneType.TUNG) {
            return CHROMATIC_PROVIDER.getGrassColor(world.getSeed(), x, z);
        }

        if (definition.type() == BiomeType.ALL_TREES && grassDebugCounter++ % 10000 == 0) {
            org.apache.logging.log4j.LogManager.getLogger("BicBiomeCraft").info(
                "[GrassDbg] zone=" + zone + " colorScheme=" + definition.colorScheme()
                + " pos=" + x + "," + z + " baseColor=0x" + Integer.toHexString(getColorForZone(zone, definition)));
        }

        int baseColor = getColorForZone(zone, definition);
        return applyBrightnessJitter(baseColor, x, z);
    }

    /**
     * Returns foliage color derived from the zone type at this position.
     * Slightly darker than grass color for visual depth.
     */
    @Override
    @OnlyIn(Dist.CLIENT)
    public int getFoliageColor(BlockPos pos) {
        int x = pos.getX();
        int z = pos.getZ();
        World world = net.minecraft.client.Minecraft.getInstance().world;
        if (world == null) return 0x88DDDD;

        ZoneType zone = resolveZone(world, world.getSeed(), x, z, definition.type());

        if (definition.colorScheme() == ColorScheme.CHROMATIC && zone == ZoneType.TUNG) {
            return CHROMATIC_PROVIDER.getFoliageColor(world.getSeed(), x, z);
        }

        int baseColor = getColorForZone(zone, definition);
        baseColor = scaleColor(baseColor, 0.90);
        return applyBrightnessJitter(baseColor, x, z);
    }

    /**
     * Returns the characteristic color for a zone type, respecting the biome
     * definition's ColorScheme when in a TUNG zone.
     *
     * When the zone is TUNG (the neutral/default zone), the biome's own
     * ColorScheme determines grass color — preserving the original per-biome
     * color identity (e.g., TUNG_GHILLS=orange, TUNG_SFOREST=white).
     *
     * When the zone is exotic (NETHER, GLASS, PURPLE, etc.), the zone's
     * characteristic color takes over — signaling to the player they've entered
     * a different sub-biome region.
     */
    private static int getColorForZone(ZoneType zone, BiomeDefinition def) {
        if (zone == ZoneType.TUNG) {
            if (def.grassColor() != -1) {
                return def.grassColor();
            }
            ColorScheme scheme = def.colorScheme();
            if (scheme != null && !scheme.isDynamic() && scheme.baseColor() != -1) {
                return scheme.baseColor();
            }
        }
        return zone.grassColor();
    }

    /**
     * Applies a subtle per-position brightness jitter (+-12%) so zone color
     * doesn't look perfectly flat. Uses a fast hash, not smooth noise, so
     * every block gets a slightly different shade.
     */
    private static int applyBrightnessJitter(int color, int x, int z) {
        // Fast per-position hash for jitter
        long hash = ((long) x * 6364136223846793005L) ^ ((long) z * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        // Map to [0.88, 1.12]
        double jitter = 0.88 + 0.24 * ((double) (hash >>> 1) / (double) Long.MAX_VALUE);
        return scaleColor(color, jitter);
    }

    /**
     * Scales an RGB color's brightness by a factor, clamping to [0, 255] per channel.
     */
    private static int scaleColor(int color, double factor) {
        int r = Math.min(255, Math.max(0, (int) (((color >> 16) & 0xFF) * factor)));
        int g = Math.min(255, Math.max(0, (int) (((color >> 8) & 0xFF) * factor)));
        int b = Math.min(255, Math.max(0, (int) ((color & 0xFF) * factor)));
        return (r << 16) | (g << 8) | b;
    }

    // =========================================================================
    // Tree variant selection based on zone type
    // =========================================================================

    /** Tree definitions indexed by tree family name (oak type for each color). */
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
        return TreeDefinitions.TUNG_NORMAL; // "tung" or default
    }

    /**
     * Maps the ChromaticColorProvider's palette index at a position to a tree family.
     * Palette: 0=SkyBlue, 1=Green, 2=Red, 3=Yellow, 4=Orange, 5=Purple,
     *          6=Lime, 7=Teal, 8=Violet, 9=Copper
     */
    private static final String[] CHROMATIC_TREE_FAMILIES = {
        "blue",    // 0: Sky Blue
        "green",   // 1: Green
        "red",     // 2: Red
        "yellow",  // 3: Yellow
        "orange",  // 4: Orange
        "purple",  // 5: Purple
        "green",   // 6: Lime -> green
        "tung",    // 7: Teal -> tung (no teal tree)
        "purple",  // 8: Violet -> purple
        "orange",  // 9: Copper -> orange
    };

    private static String getChromaticTreeFamily(long worldSeed, int x, int z) {
        int index = CHROMATIC_PROVIDER.getPaletteIndex(worldSeed, x, z);
        if (index >= 0 && index < CHROMATIC_TREE_FAMILIES.length) {
            return CHROMATIC_TREE_FAMILIES[index];
        }
        return "tung";
    }

    /**
     * Extracts the color family from the definition's treeGeneratorId.
     * Returns null if treeGeneratorId is not set, or the family name
     * ("nether", "glass", "purple", "white", "yellow", "tung").
     */
    private String getDefinitionTreeFamily() {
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

    /**
     * Returns the base tree definition appropriate for this biome's archetype.
     * This controls tree SHAPE and SIZE independent of color.
     */
    private TreeDefinition getArchetypeBaseTree() {
        String treeId = definition.type().baseTreeId();
        return resolveTreeDefinition(treeId);
    }

    private static TreeDefinition resolveTreeDefinition(String id) {
        if (id != null) {
            TreeDefinition def = TreeDefinitions.byId(id);
            if (def != null) return def;
        }
        return TreeDefinitions.TUNG_NORMAL;
    }

    /**
     * Returns the shape template definition for a vanilla tree type.
     * "acacia" -> TUNG_ACACIA (ACACIA shape), "spruce" -> TUNG_SPRUCE (SPRUCE shape),
     * "birch" -> TUNG_BIRCH (taller NORMAL), "oak" -> null (use archetype base).
     */
    private static TreeDefinition getShapeForVanillaType(String vanillaType) {
        if ("acacia".equals(vanillaType)) return TreeDefinitions.TUNG_ACACIA;
        if ("spruce".equals(vanillaType)) return TreeDefinitions.TUNG_SPRUCE;
        if ("birch".equals(vanillaType))  return TreeDefinitions.TUNG_BIRCH;
        return null; // "oak" or unknown: use archetype base shape
    }

    /**
     * Rolls a vanilla tree type from the archetype's treeTypeWeights.
     * Returns null if no weights are defined (GEOMETRIC, DEATH).
     */
    private static String rollVanillaTreeType(BiomeType archetype, Random random) {
        TreeTypeWeight[] weights = archetype.treeTypeWeights();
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

    /**
     * Returns the tree definition appropriate for a given world position,
     * based on the zone type at that position AND the biome's archetype.
     *
     * Two independent axes:
     * - Tree TYPE (shape/texture): rolled per-tree from archetype's treeTypeWeights
     * - Tree COLOR: determined by zone (tung, purple, blue, nether, etc.)
     *
     * For tinted zones (BLUE, GREEN, ORANGE, RED): look up a tinted variant
     * matching the zone color + rolled vanilla type (e.g., "blue_acacia_tree").
     *
     * For custom-textured zones (TUNG, PURPLE, WHITE, YELLOW): use the zone's
     * custom blocks in the rolled type's shape.
     *
     * For exotic zones (NETHER, GLASS, CRYSTAL, MUSHROOM): use exotic family directly.
     * For hybrid zones: 70% archetype-shaped, 30% exotic.
     */
    private TreeDefinition getTreeDefinitionForPosition(World world, long worldSeed, int x, int z, Random random) {
        BiomeType archetype = definition.type();
        ZoneType zone = resolveZone(world, worldSeed, x, z, archetype);

        // Hybrid zones: 70% archetype-shaped trees, 30% exotic trees
        if (zone.isHybrid()) {
            String exoticFamily = zone.exoticTreeFamily();
            if (exoticFamily != null && random.nextInt(10) < 3) {
                return getTreeDefForFamily(exoticFamily);
            }
            // Fall through to normal type rolling for the 70% case
            return getTreeWithTypeRoll(archetype, zone, random, worldSeed, x, z);
        }

        String family = zone.treeFamily();

        // Pure exotic zones (NETHER, GLASS, CRYSTAL, MUSHROOM):
        // use the zone's tree family directly
        if (zone == ZoneType.NETHER || zone == ZoneType.GLASS
                || zone == ZoneType.CRYSTAL || zone == ZoneType.MUSHROOM) {
            return getTreeDefForFamily(family);
        }

        // All other zones: roll tree type from archetype weights
        return getTreeWithTypeRoll(archetype, zone, random, worldSeed, x, z);
    }

    /**
     * Handles the type-roll path: picks a vanilla tree type from weights,
     * then resolves the appropriate blocks and shape for the zone.
     */
    private TreeDefinition getTreeWithTypeRoll(BiomeType archetype, ZoneType zone,
                                                Random random, long worldSeed, int x, int z) {
        String family = zone.treeFamily();
        String rolledType = rollVanillaTreeType(archetype, random);

        // No weights (GEOMETRIC, DEATH): existing single-type behavior
        if (rolledType == null) {
            if (!"tung".equals(family)) {
                return combineShapeAndColor(getArchetypeBaseTree(), getTreeDefForFamily(family));
            }
            return handleTungZone(worldSeed, x, z);
        }

        // Determine SHAPE base for the rolled type
        TreeDefinition shapeBase = getShapeForVanillaType(rolledType);
        if (shapeBase == null) {
            // "oak" type: use archetype's base shape
            shapeBase = getArchetypeBaseTree();
        }

        // Determine COLOR blocks based on zone + rolled type
        TreeDefinition colorSource;
        if (zone.isTintedZone()) {
            // Tinted zone (BLUE, GREEN, ORANGE, RED): look up tinted variant
            // matching zone color + vanilla type
            colorSource = getTintedTreeDef(family, rolledType);
        } else if ("tung".equals(family)) {
            // TUNG zone: use definition's tree color preference or chromatic
            String defFamily = getDefinitionTreeFamily();
            if (defFamily != null && !"tung".equals(defFamily)) {
                colorSource = getOakTypeForFamily(defFamily, rolledType);
            } else if (definition.colorScheme() == ColorScheme.CHROMATIC) {
                String chromaticFamily = getChromaticTreeFamily(worldSeed, x, z);
                if (chromaticFamily != null && !"tung".equals(chromaticFamily)) {
                    colorSource = getOakTypeForFamily(chromaticFamily, rolledType);
                } else {
                    colorSource = shapeBase; // tung blocks
                }
            } else {
                colorSource = shapeBase; // tung blocks
            }
        } else {
            // Custom-textured zone (PURPLE, WHITE, YELLOW):
            // use the zone's custom blocks regardless of rolled type
            colorSource = getOakTypeForFamily(family, rolledType);
        }

        return combineShapeAndColor(shapeBase, colorSource);
    }

    /**
     * For a given color family and rolled vanilla type, returns the appropriate
     * tree definition with the correct blocks.
     *
     * If the rolled type is non-oak (birch/spruce/acacia) and a tinted variant exists,
     * returns that. Otherwise returns the oak-type definition for that family.
     */
    private static TreeDefinition getOakTypeForFamily(String family, String rolledType) {
        if (!"oak".equals(rolledType)) {
            // Try to find a tinted variant for this family + type
            String id = "bicbiome:" + family + "_" + rolledType + "_tree";
            TreeDefinition def = TreeDefinitions.byId(id);
            if (def != null) return def;
        }
        // Fall back to the oak-type blocks for this family
        return getTreeDefForFamily(family);
    }

    /**
     * Looks up a tinted tree definition matching the zone's color family and
     * vanilla tree type. E.g., getTintedTreeDef("blue", "acacia") returns
     * the blue_acacia_tree definition.
     *
     * For "oak" type, returns the zone's existing oak blocks directly.
     */
    private static TreeDefinition getTintedTreeDef(String tintFamily, String vanillaType) {
        if ("oak".equals(vanillaType)) {
            return getTreeDefForFamily(tintFamily);
        }
        String id = "bicbiome:" + tintFamily + "_" + vanillaType + "_tree";
        TreeDefinition def = TreeDefinitions.byId(id);
        return def != null ? def : getTreeDefForFamily(tintFamily);
    }

    /**
     * Handles tree selection for pure TUNG zones: uses the definition's tree color
     * preference if set, or chromatic gradient color.
     */
    private TreeDefinition handleTungZone(long worldSeed, int x, int z) {
        String defFamily = getDefinitionTreeFamily();
        if (defFamily != null && !"tung".equals(defFamily)) {
            return combineShapeAndColor(getArchetypeBaseTree(), getTreeDefForFamily(defFamily));
        }
        if (definition.colorScheme() == ColorScheme.CHROMATIC) {
            String chromaticFamily = getChromaticTreeFamily(worldSeed, x, z);
            if (chromaticFamily != null && !"tung".equals(chromaticFamily)) {
                return combineShapeAndColor(getArchetypeBaseTree(), getTreeDefForFamily(chromaticFamily));
            }
        }
        return getArchetypeBaseTree();
    }

    /**
     * Creates a tree definition that combines one definition's shape parameters
     * (height, vines, branches, leaf radius) with another's color (log/leaf blocks).
     *
     * If the shape and color sources use the same blocks, returns the shape source as-is.
     */
    private static TreeDefinition combineShapeAndColor(TreeDefinition shape, TreeDefinition color) {
        // If they already use the same blocks, no need to combine
        if (shape.logBlockId().equals(color.logBlockId())
                && shape.leafBlockId().equals(color.leafBlockId())) {
            return shape;
        }
        return new TreeDefinition(
            color.id(),                // id from color (for display/debug)
            color.displayName(),       // display name from color
            color.consolidatedFrom(),  // provenance from color
            color.logBlockId(),        // log block from COLOR source
            color.leafBlockId(),       // leaf block from COLOR source
            color.saplingId(),         // sapling from color
            color.hugeSaplingId(),     // huge sapling from color
            shape.minHeight(),         // height from SHAPE source
            shape.maxHeight(),         // height from SHAPE source
            shape.leafRadius(),        // leaf radius from SHAPE source
            shape.shape(),             // tree shape from SHAPE source
            shape.hasVines(),          // vines from SHAPE source
            shape.branchChance(),      // branch chance from SHAPE source
            color.tintColor()          // tint from COLOR source
        );
    }

    /**
     * Override decorate to handle tree placement with zone-aware selection,
     * plus zone-specific fire, crystal, and mushroom decoration.
     *
     * After tree placement, zones get their special decoration:
     * - NETHER: 24 fire attempts, NETHER_HYBRID: 4 fire attempts
     * - CRYSTAL: 48 crystal scatter attempts, CRYSTAL_HYBRID: 12 attempts
     * - MUSHROOM: 3 giant mushrooms + 32 scatter, MUSHROOM_HYBRID: 1 giant + 10 scatter
     */
    // TODO 1.13.2: Biome.decorate() now takes (GenerationStage.Decoration, IChunkGenerator, IWorld, long, SharedSeedRandom, BlockPos).
    // This zone-aware decoration needs to be reimplemented using the new Feature/Placement system.
    // For now, stub this as a non-override method called from elsewhere if needed.
    public void decorateZoneAware(World world, Random random, BlockPos pos) {
        int chunkX = pos.getX();
        int chunkZ = pos.getZ();
        long worldSeed = world.getSeed();
        BiomeType archetype = definition.type();

        // --- Zone-specific decoration rates ---
        // Look up the zone at the chunk center to find zone-specific vegetation density.
        // The original V7.0 had different rates per color variant (e.g., Nether Jungle was
        // sparse, Tung Jungle was lush). Save the archetype's rates, override with the
        // zone-specific values, let vanilla/Forge decorate, then restore.
        // TODO 1.13.2: decorator fields removed -- use per-biome Features instead
        int savedTrees     = definition.treesPerChunk();
        int savedGrass     = definition.grassPerChunk();
        int savedFlowers   = definition.flowersPerChunk();
        int savedDeadBush  = definition.deadBushPerChunk();
        int savedMushrooms = definition.mushroomsPerChunk();
        int savedReeds     = definition.reedsPerChunk();
        int savedClay      = definition.clayPerChunk();
        int savedWaterLily = definition.waterLilyPerChunk();
        int savedCacti     = definition.cactiPerChunk();

        int zoneTrees = savedTrees;
        if (zoneVariationEnabled) {
            ZoneType chunkZone = resolveZone(world, worldSeed, chunkX + 8, chunkZ + 8, archetype);
            BiomeDefinition zoneDef = BiomeDefinitions.forZone(archetype, chunkZone);
            if (zoneDef != null && zoneDef != definition) {
                zoneTrees = zoneDef.treesPerChunk();
                // TODO 1.13.2: this.decorator.grassPerChunk     = zoneDef.grassPerChunk();
                // TODO 1.13.2: this.decorator.flowersPerChunk   = zoneDef.flowersPerChunk();
                // TODO 1.13.2: this.decorator.deadBushPerChunk  = zoneDef.deadBushPerChunk();
                // TODO 1.13.2: this.decorator.mushroomsPerChunk = zoneDef.mushroomsPerChunk();
                // TODO 1.13.2: this.decorator.reedsPerChunk     = zoneDef.reedsPerChunk();
                // TODO 1.13.2: this.decorator.clayPerChunk      = zoneDef.clayPerChunk();
                // TODO 1.13.2: this.decorator.waterlilyPerChunk = zoneDef.waterLilyPerChunk();
                // TODO 1.13.2: this.decorator.cactiPerChunk     = zoneDef.cactiPerChunk();
            }
        }

        // Suppress vanilla tree generation — we handle it ourselves below
        // TODO 1.13.2: this.decorator.treesPerChunk = -1;
        // super.decorate not available in 1.13.2 -- decoration is now Feature-based

        // Restore all decorator fields
        // TODO 1.13.2: this.decorator.treesPerChunk     = savedTrees;
        // TODO 1.13.2: this.decorator.grassPerChunk     = savedGrass;
        // TODO 1.13.2: this.decorator.flowersPerChunk   = savedFlowers;
        // TODO 1.13.2: this.decorator.deadBushPerChunk  = savedDeadBush;
        // TODO 1.13.2: this.decorator.mushroomsPerChunk = savedMushrooms;
        // TODO 1.13.2: this.decorator.reedsPerChunk     = savedReeds;
        // TODO 1.13.2: this.decorator.clayPerChunk      = savedClay;
        // TODO 1.13.2: this.decorator.waterlilyPerChunk = savedWaterLily;
        // TODO 1.13.2: this.decorator.cactiPerChunk     = savedCacti;

        // --- Tree generation with zone-aware variant selection ---
        // Per-chunk density jitter: ±25% of base count (min ±2) so vegetation
        // varies naturally across the landscape instead of uniform density.
        int treeCount = zoneTrees;
        if (zoneTrees > 0) {
            int jitter = Math.max(2, zoneTrees / 4);
            treeCount = zoneTrees - jitter + random.nextInt(jitter * 2 + 1);
            if (treeCount < 0) treeCount = 0;
        }
        if (treeCount > 0) {
            // TerrainGen.decorate() removed in 1.13.2 -- tree generation always proceeds
            {
                for (int i = 0; i < treeCount; i++) {
                    int x = chunkX + random.nextInt(16) + 8;
                    int z = chunkZ + random.nextInt(16) + 8;
                    int y = world.getHeight(net.minecraft.world.gen.Heightmap.Type.WORLD_SURFACE, x, z);

                    // Select tree based on the zone at this position + archetype shape
                    TreeDefinition treeDef = getTreeDefinitionForPosition(world, worldSeed, x, z, random);

                    int hugeChance = archetype.hugeTreeChance();
                    if (hugeChance > 0 && random.nextInt(hugeChance) == 0) {
                        TreeDefinition hugeDef = getHugeVariant(treeDef);
                        if (hugeDef != null) {
                            treeDef = hugeDef;
                        }
                    }

                    if (archetype == BiomeType.ALL_TREES && i < 2) {
                        ZoneType dbgZone = resolveZone(world, worldSeed, x, z, archetype);
                        String dbgChromatic = (definition.colorScheme() == ColorScheme.CHROMATIC && dbgZone == ZoneType.TUNG)
                            ? getChromaticTreeFamily(worldSeed, x, z) : "-";
                        System.out.println("[BicTree] zone=" + dbgZone
                            + " chromatic=" + dbgChromatic
                            + " leaf=" + treeDef.leafBlockId()
                            + " shape=" + treeDef.shape());
                    }

                    ParameterizedTreeGenerator generator = new ParameterizedTreeGenerator(treeDef);
                    generator.generateTree(world, random, new BlockPos(x, y, z));
                }
            }
        }

        // --- Zone-specific decoration ---
        if (zoneVariationEnabled) {
            generateZoneFire(world, random, chunkX, chunkZ, worldSeed, archetype);
            generateCrystalDecoration(world, random, chunkX, chunkZ, worldSeed, archetype);
            generateMushroomDecoration(world, random, chunkX, chunkZ, worldSeed, archetype);
        } else if ("minecraft:netherrack".equals(definition.surfaceBlockA())) {
            // Non-zone biomes with netherrack surface (Death) always get fire
            for (int attempt = 0; attempt < 24; attempt++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = world.getHeight(net.minecraft.world.gen.Heightmap.Type.WORLD_SURFACE, x, z);
                if (world.getBlockState(new BlockPos(x, y - 1, z)).getBlock() == Blocks.NETHERRACK
                        && world.getBlockState(new BlockPos(x, y, z)).getBlock() == Blocks.AIR) {
                    world.setBlockState(new BlockPos(x, y, z), Blocks.FIRE.getDefaultState(), 2);
                }
            }
        }
    }

    /**
     * Generates fire blocks in NETHER and NETHER_HYBRID zone areas within this chunk.
     * Pure NETHER: 24 fire attempts (moderate — fire spreads on netherrack naturally).
     * NETHER_HYBRID: 4 fire attempts (sparse — only a fraction of surface is netherrack).
     *
     * Also handles blend zones: if the primary zone is non-NETHER but the blend shows
     * NETHER nearby, 2 fire attempts are made on netherrack that bled in from the
     * zone boundary. Fire is ONLY placed where the zone is genuinely NETHER or
     * NETHER_HYBRID, or where a blend roll actually placed netherrack.
     */
    private void generateZoneFire(World world, Random random, int chunkX, int chunkZ,
                                   long worldSeed, BiomeType archetype) {
        // Check if any part of this chunk is a fire zone via ZoneStorage.
        // Also check if a neighboring chunk has a fire zone (for blend-edge fire).
        ZoneStorage storage = ZoneStorage.get(world);

        boolean hasFireZone = false;
        boolean hasBlendFire = false;
        int fireAttempts = 0;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8},
            {chunkX, chunkZ},
            {chunkX + 15, chunkZ},
            {chunkX, chunkZ + 15},
            {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            ZoneType sampleZone = resolveZone(world, worldSeed, point[0], point[1], archetype);
            if (sampleZone.generatesFire()) {
                hasFireZone = true;
                // Use the highest fire attempt count found
                int attempts = sampleZone.fireAttempts();
                if (attempts > fireAttempts) {
                    fireAttempts = attempts;
                }
            }
        }

        // If this chunk is not a fire zone, check if a neighboring stored chunk
        // has a fire zone (for blend-edge fire on netherrack that bled in).
        // Only allow blend fire if this zone is compatible with NETHER — prevents
        // fire bleeding into cold/crystal family zones (GLASS, CRYSTAL, WHITE).
        if (!hasFireZone) {
            ZoneType thisZone = resolveZone(world, worldSeed, chunkX + 8, chunkZ + 8, archetype);
            if (!thisZone.generatesFire() && thisZone.isBlendCompatibleWith(ZoneType.NETHER)) {
                // Check cardinal neighbor chunks in ZoneStorage for fire zones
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

        if (!hasFireZone && !hasBlendFire) {
            return;
        }

        // Determine fire attempts: use zone-based count, or minimal count for blend-only
        if (!hasFireZone && hasBlendFire) {
            fireAttempts = 2; // very sparse scatter for blend zones — fire on netherrack
                              // spreads naturally, so even 2 placements can grow
        }

        for (int attempt = 0; attempt < fireAttempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZone(world, worldSeed, x, z, archetype);

            if (!posZone.generatesFire()) {
                // Not a fire zone — only consider blend fire if this zone is
                // compatible with NETHER (same warm family or TUNG neutral)
                if (!posZone.isBlendCompatibleWith(ZoneType.NETHER)) {
                    continue;
                }
                // Check if a neighboring chunk in ZoneStorage has
                // a fire zone and Voronoi blend puts netherrack here
                int pChunkX = x >> 4;
                int pChunkZ = z >> 4;
                boolean neighborHasFire = false;
                for (int[] dir : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
                    ZoneType nz = storage.getZone(pChunkX + dir[0], pChunkZ + dir[1]);
                    if (nz != null && nz.generatesFire()) {
                        neighborHasFire = true;
                        break;
                    }
                }
                if (!neighborHasFire) {
                    continue;
                }
                // Neighbor has fire zone — only place fire if Voronoi blend actually
                // put netherrack at this position (transition strip)
                ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z, archetype);
                if (!blend.isBlending() || blend.secondary() == null
                        || !blend.secondary().generatesFire()) {
                    continue;
                }
                double roll = ZoneResolver.sampleBlendNoise(worldSeed, x, z);
                if (roll >= blend.blendRatio()) {
                    continue; // This column kept primary surface, no netherrack
                }
            } else if (posZone.isHybrid()) {
                // Hybrid zone: only place fire on netherrack patches (secondary surface)
                double mixValue = ZoneResolver.sampleMixNoise(worldSeed, x, z);
                if (mixValue >= posZone.secondaryMixRate()) {
                    continue; // This position has tung grass, not netherrack
                }
            }

            int y = world.getHeight(net.minecraft.world.gen.Heightmap.Type.WORLD_SURFACE, x, z);

            // Verify the block below is netherrack
            Block blockBelow = world.getBlockState(new BlockPos(x, y - 1, z)).getBlock();
            if (blockBelow == Blocks.NETHERRACK) {
                Block blockAt = world.getBlockState(new BlockPos(x, y, z)).getBlock();
                if (blockAt == Blocks.AIR) {
                    world.setBlockState(new BlockPos(x, y, z), Blocks.FIRE.getDefaultState(), 2);
                }
            }
        }
    }

    /**
     * Generates crystalline decoration in CRYSTAL and CRYSTAL_HYBRID zone areas.
     * Pure CRYSTAL: 48 scatter attempts. CRYSTAL_HYBRID: 12 attempts (25% rate).
     */
    private void generateCrystalDecoration(World world, Random random, int chunkX, int chunkZ,
                                            long worldSeed, BiomeType archetype) {
        boolean hasCrystalZone = false;
        boolean isPure = false;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8},
            {chunkX, chunkZ},
            {chunkX + 15, chunkZ},
            {chunkX, chunkZ + 15},
            {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            ZoneType sampleZone = resolveZone(world, worldSeed, point[0], point[1], archetype);
            if (sampleZone == ZoneType.CRYSTAL || sampleZone == ZoneType.CRYSTAL_HYBRID) {
                hasCrystalZone = true;
                if (sampleZone == ZoneType.CRYSTAL) {
                    isPure = true;
                }
            }
        }

        if (!hasCrystalZone) {
            return;
        }

        ensureZoneBlocksCached();

        int attempts = isPure ? 48 : 12;

        for (int attempt = 0; attempt < attempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZone(world, worldSeed, x, z, archetype);
            if (posZone != ZoneType.CRYSTAL && posZone != ZoneType.CRYSTAL_HYBRID) {
                continue;
            }

            int y = world.getHeight(net.minecraft.world.gen.Heightmap.Type.WORLD_SURFACE, x, z);

            Block blockAt = world.getBlockState(new BlockPos(x, y, z)).getBlock();
            if (blockAt == Blocks.AIR) {
                // Weighted random: 40% ice, 35% packed_ice, 25% glowstone
                int roll = random.nextInt(20);
                Block decoration;
                if (roll < 8) {
                    decoration = cachedIce;
                } else if (roll < 15) {
                    decoration = cachedPackedIce;
                } else {
                    decoration = cachedGlowstone;
                }
                world.setBlockState(new BlockPos(x, y, z), decoration.getDefaultState(), 2);
            }
        }
    }

    /**
     * Generates mushroom decoration in MUSHROOM and MUSHROOM_HYBRID zone areas.
     * Pure MUSHROOM: 3 giant mushroom attempts + 32 scatter.
     * MUSHROOM_HYBRID: 1 giant mushroom attempt + 10 scatter.
     */
    private void generateMushroomDecoration(World world, Random random, int chunkX, int chunkZ,
                                             long worldSeed, BiomeType archetype) {
        boolean hasMushroomZone = false;
        boolean isPure = false;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8},
            {chunkX, chunkZ},
            {chunkX + 15, chunkZ},
            {chunkX, chunkZ + 15},
            {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            ZoneType sampleZone = resolveZone(world, worldSeed, point[0], point[1], archetype);
            if (sampleZone == ZoneType.MUSHROOM || sampleZone == ZoneType.MUSHROOM_HYBRID) {
                hasMushroomZone = true;
                if (sampleZone == ZoneType.MUSHROOM) {
                    isPure = true;
                }
            }
        }

        if (!hasMushroomZone) {
            return;
        }

        int giantAttempts = isPure ? 3 : 1;
        int scatterAttempts = isPure ? 32 : 10;

        // Giant mushroom generation
        // BigBrownMushroomFeature constructor changed in 1.14.4
        // BigBrownMushroomFeature bigMushroomGen = new BigBrownMushroomFeature();
        for (int attempt = 0; attempt < giantAttempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZone(world, worldSeed, x, z, archetype);
            if (posZone != ZoneType.MUSHROOM && posZone != ZoneType.MUSHROOM_HYBRID) {
                continue;
            }

            int y = world.getHeight(net.minecraft.world.gen.Heightmap.Type.WORLD_SURFACE, x, z);
            // bigMushroomGen.place(world, null, random, new BlockPos(x, y, z), NoFeatureConfig.NO_FEATURE_CONFIG);
        }

        // Scatter small mushroom blocks on the surface
        for (int attempt = 0; attempt < scatterAttempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZone(world, worldSeed, x, z, archetype);
            if (posZone != ZoneType.MUSHROOM && posZone != ZoneType.MUSHROOM_HYBRID) {
                continue;
            }

            int y = world.getHeight(net.minecraft.world.gen.Heightmap.Type.WORLD_SURFACE, x, z);
            Block blockAt = world.getBlockState(new BlockPos(x, y, z)).getBlock();
            if (blockAt == Blocks.AIR) {
                // 50/50 red or brown mushroom
                Block mushroom = random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM;
                world.setBlockState(new BlockPos(x, y, z), mushroom.getDefaultState(), 2);
            }
        }
    }

    // Huge tree chance is now a field on BiomeType — accessed via archetype.hugeTreeChance()

    /**
     * Given a tree definition, returns a HUGE variant with the same color.
     * Returns null if the tree shouldn't scale up — only NORMAL-shape trees
     * with minHeight >= 5 get huge variants (swamp, alpine, sparse stay small).
     *
     * Uses TUNG_HUGE as the shape template and combineShapeAndColor to swap in
     * the current tree's log/leaf blocks. No per-color HUGE constants needed.
     */
    private static TreeDefinition getHugeVariant(TreeDefinition normalDef) {
        if (normalDef.shape() != TreeShape.NORMAL) return null;
        if (normalDef.minHeight() < 5) return null;
        return combineShapeAndColor(TreeDefinitions.TUNG_HUGE, normalDef);
    }

    // =========================================================================
    // Zone resolution: storage-backed with Voronoi fallback
    // =========================================================================

    /**
     * Resolves the zone type at a block position, using ZoneStorage (flood-fill)
     * when the world is available, falling back to Voronoi when it is not.
     *
     * This is the single point of zone resolution for all server-side and client-side
     * callers within ParameterizedBiome. It converts block coordinates to chunk
     * coordinates for the storage lookup, ensuring every block in a chunk gets the
     * same zone (which is the whole point of flood-fill zone coherence).
     *
     * @param world     the world (may trigger flood-fill on first access for a chunk)
     * @param worldSeed the world seed (used for Voronoi fallback)
     * @param blockX    block X coordinate
     * @param blockZ    block Z coordinate
     * @param archetype the biome archetype for weight table selection
     * @return the zone type at this position
     */
    private static ZoneType resolveZone(World world, long worldSeed, int blockX, int blockZ, BiomeType archetype) {
        if (world != null) {
            int chunkX = blockX >> 4;
            int chunkZ = blockZ >> 4;
            ZoneStorage storage = ZoneStorage.get(world);
            ZoneType stored = storage.getZone(chunkX, chunkZ);
            if (stored != null) {
                return stored;
            }
            return storage.getOrAssignZone(world, chunkX, chunkZ, archetype);
        }
        return ZoneResolver.getZone(worldSeed, blockX, blockZ, archetype);
    }

    /**
     * Checks whether any of the 4 cardinal neighbor chunks in ZoneStorage has the
     * given zone type. Used to validate Voronoi blend secondaries: a blend is only
     * applied if the secondary zone actually exists in a stored neighbor, preventing
     * phantom boundaries where flood-fill unified the region.
     */
    private static boolean neighborHasZone(ZoneStorage storage, int chunkX, int chunkZ, ZoneType zone) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : dirs) {
            ZoneType nz = storage.getZone(chunkX + dir[0], chunkZ + dir[1]);
            if (nz == zone) {
                return true;
            }
        }
        return false;
    }

    // =========================================================================
    // Zone variation control
    // =========================================================================

    /**
     * Determines whether a biome definition should use position-based zone variation.
     *
     * Zone variation is enabled for all biomes except those that already have a
     * fixed non-standard surface identity and should not vary further:
     * - NETHER color scheme (e.g., TUNG_DEATH — the entire biome IS a nether zone)
     * - DEAD color scheme (fully specialized biomes with their own fixed aesthetic)
     *
     * All other color schemes — including GLASS (GLACIER), TUNG, CHROMATIC, and
     * single-color variants — get zone variation. GLACIER in particular uses
     * GLACIER_WEIGHTS in ZoneResolver, which heavily favors GLASS and GLASS_HYBRID
     * zones so its glass/bookshelf identity is preserved while still allowing zone
     * variation across the biome.
     */
    private static boolean shouldEnableZoneVariation(BiomeDefinition def) {
        ColorScheme scheme = def.colorScheme();
        return scheme != ColorScheme.NETHER && scheme != ColorScheme.DEAD;
    }


    // =========================================================================
    // Spawn registration from BiomeDefinition data
    // =========================================================================

    /**
     * Resolves entity IDs from BiomeDefinition spawn entries to EntityType instances
     * and adds them to this biome's spawn list via addSpawn().
     *
     * Handles ID remapping:
     *   - "bicbiome:" prefix -> "bicbiomecraft:" (mod namespace)
     *   - Vanilla entity IDs resolve via ForgeRegistries
     */
    private void addSpawnEntries(List<BiomeDefinition.SpawnEntry> entries, EntityClassification category) {
        if (entries == null || entries.isEmpty()) return;
        for (BiomeDefinition.SpawnEntry entry : entries) {
            EntityType<?> entityType = resolveEntityType(entry.entityId());
            if (entityType != null) {
                this.addSpawn(category, new Biome.SpawnListEntry(
                    entityType, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
            }
        }
    }

    /**
     * Resolves a string entity ID to an EntityType instance.
     * Handles "bicbiome:" -> "bicbiomecraft:" namespace remapping.
     * Returns null (with warning) if the entity type cannot be found.
     */
    private static EntityType<?> resolveEntityType(String entityId) {
        if (entityId == null) return null;
        // Normalize "bicbiome:" to "bicbiomecraft:" (data layer uses short prefix)
        if (entityId.startsWith("bicbiome:")) {
            entityId = BicBiomeCraft.MODID + ":" + entityId.substring("bicbiome:".length());
        }
        net.minecraft.util.ResourceLocation rl = new net.minecraft.util.ResourceLocation(entityId);
        EntityType<?> type = net.minecraftforge.registries.ForgeRegistries.ENTITIES.getValue(rl);
        if (type == null) {
            System.err.println("[BicBiomeCraft] WARNING: Entity not found for spawn: " + entityId);
            return null;
        }
        return type;
    }

    // =========================================================================
    // Accessors
    // =========================================================================

    public BiomeDefinition getDefinition() {
        return definition;
    }

    public TerrainProfile getProfile() {
        return profile;
    }

    /**
     * Returns whether this biome uses position-based zone variation.
     */
    public boolean isZoneVariationEnabled() {
        return zoneVariationEnabled;
    }
}
