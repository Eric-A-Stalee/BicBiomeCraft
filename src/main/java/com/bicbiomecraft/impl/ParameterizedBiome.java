package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.StructureAffinity;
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
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.block.Blocks;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.SharedSeedRandom;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.GenerationSettings;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.feature.BigBrownMushroomFeature;
import net.minecraft.world.gen.feature.BigMushroomFeatureConfig;
import net.minecraft.world.gen.feature.BigRedMushroomFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.IFeatureConfig;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.feature.SphereReplaceConfig;
import net.minecraft.world.gen.feature.structure.MineshaftConfig;
import net.minecraft.world.gen.feature.structure.MineshaftStructure;
import net.minecraft.world.gen.feature.structure.ShipwreckConfig;
import net.minecraft.world.gen.feature.structure.VillageConfig;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilder;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilderConfig;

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

    // NOTE: cachedServerWorld was removed in the 1.14.4 deadlock fix.
    // buildSurface() and decorate() now use ZoneStorage.getCachedBiomeProvider()
    // and ZoneStorage.getCachedWorldSeed() which are set during WorldEvent.Load
    // and are safe to read from worker threads.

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

    // Cached SurfaceBuilderConfig objects for each zone surface type (resolved lazily)
    private static SurfaceBuilderConfig netherSurfaceConfig;
    private static SurfaceBuilderConfig glassSurfaceConfig;
    private static SurfaceBuilderConfig crystalSurfaceConfig;
    private static SurfaceBuilderConfig mushroomSurfaceConfig;
    private static SurfaceBuilderConfig tungSurfaceConfig;
    /** Per-biome native surface config — cached per-instance for biomes with custom surfaces
     *  (wasteland, desert mountain) that should keep identity in tung zones. */
    private SurfaceBuilderConfig nativeSurfaceConfig;
    private boolean nativeSurfaceConfigResolved = false;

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

        // Vegetation rates are now applied in decorate() via generateVegetation(),
        // which reads directly from BiomeDefinition fields. No decorator fields needed.

        // Spawn list population is DEFERRED to populateSpawnLists(), called from
        // ModBiomes.registerAll() during FMLCommonSetupEvent — after ALL registries
        // are frozen and entity types are available. Vanilla defaults are preserved;
        // our entries are added on top.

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
     * Registers vanilla structure features based on BiomeType.structureAffinities().
     * Called from the constructor after super() is complete.
     *
     * Data-driven: iterates the archetype's StructureAffinity set and adds each
     * structure with its appropriate config. This replaces the old hardcoded switch
     * statement and ensures every archetype gets exactly the structures defined in
     * its data layer.
     *
     * Ruined portal affinities are skipped — ruined portals were added in 1.16.
     *
     * In 1.15.2, villages use Jigsaw-based VillageConfig(String startPool, int size)
     * instead of the 1.13.2 VillagePieces.Type enum. Pool paths match vanilla:
     *   "village/plains/town_centers", "village/savanna/town_centers",
     *   "village/desert/town_centers", "village/snowy/town_centers".
     * Size 6 matches vanilla defaults.
     */
    private void registerStructuresForType(BiomeType type) {
        for (StructureAffinity affinity : type.structureAffinities()) {
            switch (affinity) {
                case STRONGHOLD:
                    this.addStructure(Feature.STRONGHOLD.withConfiguration(IFeatureConfig.NO_FEATURE_CONFIG));
                    break;
                case MINESHAFT:
                    this.addStructure(Feature.MINESHAFT.withConfiguration(new MineshaftConfig(0.004D, MineshaftStructure.Type.NORMAL)));
                    break;
                case JUNGLE_TEMPLE:
                    this.addStructure(Feature.JUNGLE_TEMPLE.withConfiguration(IFeatureConfig.NO_FEATURE_CONFIG));
                    break;
                case SWAMP_HUT:
                    this.addStructure(Feature.SWAMP_HUT.withConfiguration(IFeatureConfig.NO_FEATURE_CONFIG));
                    break;
                case DESERT_PYRAMID:
                    this.addStructure(Feature.DESERT_PYRAMID.withConfiguration(IFeatureConfig.NO_FEATURE_CONFIG));
                    break;
                case VILLAGE_PLAINS:
                    this.addStructure(Feature.VILLAGE.withConfiguration(new VillageConfig("village/plains/town_centers", 6)));
                    break;
                case VILLAGE_SAVANNA:
                    this.addStructure(Feature.VILLAGE.withConfiguration(new VillageConfig("village/savanna/town_centers", 6)));
                    break;
                case VILLAGE_DESERT:
                    this.addStructure(Feature.VILLAGE.withConfiguration(new VillageConfig("village/desert/town_centers", 6)));
                    break;
                case VILLAGE_SNOWY:
                    this.addStructure(Feature.VILLAGE.withConfiguration(new VillageConfig("village/snowy/town_centers", 6)));
                    break;
                case PILLAGER_OUTPOST:
                    this.addStructure(Feature.PILLAGER_OUTPOST.withConfiguration(IFeatureConfig.NO_FEATURE_CONFIG));
                    break;
                case WOODLAND_MANSION:
                    this.addStructure(Feature.WOODLAND_MANSION.withConfiguration(IFeatureConfig.NO_FEATURE_CONFIG));
                    break;
                case IGLOO:
                    this.addStructure(Feature.IGLOO.withConfiguration(IFeatureConfig.NO_FEATURE_CONFIG));
                    break;
                case SHIPWRECK_BEACHED:
                    this.addStructure(Feature.SHIPWRECK.withConfiguration(new ShipwreckConfig(true)));
                    break;
                // Ruined portals do not exist in 1.15.2 (added in 1.16)
                case RUINED_PORTAL_STANDARD:
                case RUINED_PORTAL_JUNGLE:
                case RUINED_PORTAL_MOUNTAIN:
                case RUINED_PORTAL_DESERT:
                case RUINED_PORTAL_SWAMP:
                    break;
            }
        }
    }

    // =========================================================================
    // Zone-driven terrain generation (surface replacement)
    // =========================================================================

    /**
     * Override buildSurface to provide per-position surface blocks based on zone type.
     *
     * In 1.14.4, buildSurface() replaces the 1.12.2 genTerrainBlocks() method.
     * Instead of swapping topBlock/fillerBlock fields, we pass a zone-appropriate
     * SurfaceBuilderConfig to the DefaultSurfaceBuilder.
     *
     * For pure zones: uniform surface — netherrack, glass, quartz, mycelium, or tung grass.
     * For hybrid zones: fine per-position noise mixes tung grass with the exotic surface
     * at the zone's secondaryMixRate() (~30-40%).
     *
     * buildSurface() does not receive a World reference directly. We use a cached
     * static World reference (set by decorate()) for ZoneStorage-backed flood-fill
     * zone resolution, falling back to Voronoi only if the world is not yet available
     * (first few chunks before decoration fires).
     */
    @Override
    public void buildSurface(Random random, IChunk chunk, int x, int z, int startHeight,
                             double noise, BlockState defaultBlock, BlockState defaultFluid,
                             int seaLevel, long seed) {
        if (!zoneVariationEnabled) {
            // Non-zone biomes: use default surface builder with definition's surface blocks.
            // For DEATH/NETHER-scheme biomes, buildProperties() already configured the
            // surface builder, but we need to apply any definition-specified blocks.
            Block top = resolveBlock(definition.surfaceBlockA());
            Block filler = resolveBlock(definition.surfaceBlockB());
            if (top != null && filler != null) {
                SurfaceBuilderConfig fixedConfig = new SurfaceBuilderConfig(
                    top.getDefaultState(), filler.getDefaultState(), Blocks.GRAVEL.getDefaultState());
                SurfaceBuilder.DEFAULT.buildSurface(random, chunk, this, x, z, startHeight,
                    noise, defaultBlock, defaultFluid, seaLevel, seed, fixedConfig);
            } else {
                super.buildSurface(random, chunk, x, z, startHeight, noise, defaultBlock,
                    defaultFluid, seaLevel, seed);
            }
            return;
        }

        ensureZoneBlocksCached();

        BiomeType archetype = definition.type();

        // Resolve zone using ZoneStorage (flood-fill) with the cached singleton
        // and BiomeProvider. Both are set during WorldEvent.Load and are safe to
        // read from worker threads (no synchronization, no chunk loading).
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneType effectiveZone;

        ZoneStorage storage = ZoneStorage.getServerInstance();
        net.minecraft.world.biome.provider.BiomeProvider biomeProvider = ZoneStorage.getCachedBiomeProvider();
        long worldSeed = (seed != 0) ? seed : ZoneStorage.getCachedWorldSeed();

        if (storage != null && biomeProvider != null) {
            // Full flood-fill resolution with blend support.
            // Uses seed + BiomeProvider -- NO World reference, NO chunk loading.
            ZoneType chunkZone = storage.getOrAssignZone(worldSeed, biomeProvider, chunkX, chunkZ, archetype);

            ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z, archetype);
            if (blend.isBlending() && blend.secondary() != null && blend.secondary() != chunkZone
                    && neighborHasZone(storage, chunkX, chunkZ, blend.secondary())
                    && chunkZone.isBlendCompatibleWith(blend.secondary())) {
                double roll = ZoneResolver.sampleBlendNoise(worldSeed, x, z);
                effectiveZone = (roll < blend.blendRatio()) ? blend.secondary() : chunkZone;
            } else {
                effectiveZone = chunkZone;
            }
        } else {
            // Fallback: Voronoi-only resolution (before WorldEvent.Load has fired)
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

        // For hybrid zones, fine-scale mix noise chooses primary or secondary surface
        // per column, creating a patchy mix of exotic and tung blocks.
        SurfaceBuilderConfig config = getSurfaceConfigForZone(effectiveZone, seed, x, z);

        if (config == null) {
            System.err.println("[BIC-ERR] NULL config for zone " + effectiveZone + " at " + x + "," + z);
            super.buildSurface(random, chunk, x, z, startHeight, noise, defaultBlock, defaultFluid, seaLevel, seed);
            return;
        }
        SurfaceBuilder.DEFAULT.buildSurface(random, chunk, this, x, z, startHeight,
            noise, defaultBlock, defaultFluid, seaLevel, seed, config);
    }

    /**
     * Returns the SurfaceBuilderConfig appropriate for the given zone at this position.
     * For hybrid zones, uses fine-scale mix noise to choose between exotic and tung surfaces.
     * For biomes with native custom surfaces (wasteland, desert mountain), substitutes the
     * native surface when the zone would use tung_grass.
     */
    private SurfaceBuilderConfig getSurfaceConfigForZone(ZoneType zone, long worldSeed, int x, int z) {
        if (zone.isHybrid()) {
            double mixValue = ZoneResolver.sampleMixNoise(worldSeed, x, z);
            if (mixValue < zone.secondaryMixRate()) {
                // This position gets the exotic surface
                return getConfigForPureZone(zone.pureVariant());
            } else {
                // This position gets tung/native surface
                return getTungOrNativeConfig();
            }
        }
        // Pure zone or cosmetic zone
        SurfaceBuilderConfig pureConfig = getConfigForPureZone(zone);
        // If the pure zone uses tung surface, substitute native blocks if available
        if (pureConfig == tungSurfaceConfig) {
            return getTungOrNativeConfig();
        }
        return pureConfig;
    }

    /**
     * Returns the surface config for a pure (non-hybrid) zone type.
     */
    private static SurfaceBuilderConfig getConfigForPureZone(ZoneType zone) {
        switch (zone) {
            case NETHER:  return netherSurfaceConfig;
            case GLASS:   return glassSurfaceConfig;
            case CRYSTAL: return crystalSurfaceConfig;
            case MUSHROOM: return mushroomSurfaceConfig;
            default:      return tungSurfaceConfig;
        }
    }

    /**
     * Returns the tung surface config, or the biome's native surface config if
     * the definition specifies custom surface blocks (e.g., wasteland_block).
     * This preserves biome identity in tung zones.
     */
    private SurfaceBuilderConfig getTungOrNativeConfig() {
        SurfaceBuilderConfig nativeConfig = ensureNativeSurfaceConfig();
        return nativeConfig != null ? nativeConfig : tungSurfaceConfig;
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
        // Try mod registry first (handles bicbiome: → bicbiomecraft: remapping)
        Block modBlock = ModBlocks.get(id);
        if (modBlock != null) return modBlock;
        // Try Forge registry for vanilla blocks
        net.minecraft.util.ResourceLocation rl = new net.minecraft.util.ResourceLocation(id);
        Block block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(rl);
        // ForgeRegistries returns AIR for unknown IDs — treat as not found
        if (block == null || block == Blocks.AIR) return null;
        return block;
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

        // Build SurfaceBuilderConfig objects for each zone surface type.
        // SurfaceBuilderConfig(top, under, underwater) — underwater uses gravel
        // to match vanilla behavior for riverbeds/ocean floors.
        BlockState gravelState = Blocks.GRAVEL.getDefaultState();
        netherSurfaceConfig = new SurfaceBuilderConfig(
            cachedNetherrack.getDefaultState(), cachedSoulSand.getDefaultState(), gravelState);
        glassSurfaceConfig = new SurfaceBuilderConfig(
            cachedGlass.getDefaultState(), cachedIce.getDefaultState(), gravelState);
        crystalSurfaceConfig = new SurfaceBuilderConfig(
            cachedQuartzBlock.getDefaultState(), cachedQuartzFiller.getDefaultState(), gravelState);
        mushroomSurfaceConfig = new SurfaceBuilderConfig(
            cachedMycelium.getDefaultState(), cachedDirt.getDefaultState(), gravelState);
        tungSurfaceConfig = new SurfaceBuilderConfig(
            cachedTungGrass.getDefaultState(), cachedTungDirt.getDefaultState(), gravelState);

        zoneBlocksCached = true;
    }

    private void ensureNativeSurface() {
        if (nativeSurfaceResolved) return;
        nativeSurfaceResolved = true;
        ensureZoneBlocksCached();
        Block top = resolveBlock(definition.surfaceBlockA());
        Block filler = resolveBlock(definition.surfaceBlockB());
        // Only store if it's a real block (not null, not air) different from tung defaults.
        // ForgeRegistries returns air for unknown IDs instead of null.
        if (top != null && top != Blocks.AIR && top != cachedTungGrass) {
            nativeSurfaceTop = top;
        }
        if (filler != null && filler != Blocks.AIR && filler != cachedTungDirt) {
            nativeSurfaceFiller = filler;
        }
    }

    /**
     * Resolves the native surface config for this biome. If the biome definition
     * specifies custom surface blocks (e.g., wasteland_block, desert_block), builds
     * a SurfaceBuilderConfig using those blocks. Returns null if the biome uses
     * standard tung_grass/tung_dirt (so the generic tungSurfaceConfig can be used).
     */
    private SurfaceBuilderConfig ensureNativeSurfaceConfig() {
        if (nativeSurfaceConfigResolved) return nativeSurfaceConfig;
        nativeSurfaceConfigResolved = true;
        ensureNativeSurface();
        if (nativeSurfaceTop != null || nativeSurfaceFiller != null) {
            BlockState top = nativeSurfaceTop != null
                ? nativeSurfaceTop.getDefaultState() : cachedTungGrass.getDefaultState();
            BlockState under = nativeSurfaceFiller != null
                ? nativeSurfaceFiller.getDefaultState() : cachedTungDirt.getDefaultState();
            nativeSurfaceConfig = new SurfaceBuilderConfig(top, under, Blocks.GRAVEL.getDefaultState());
        }
        return nativeSurfaceConfig;
    }

    // =========================================================================
    // Zone-driven decoration (fire, crystal, mushroom)
    // =========================================================================

    // getSkyColorByTemp removed in 1.15.2 -- sky color is set via Biome.Builder.
    // Zone-based sky color variation is not available in 1.15.2's builder pattern.
    // The archetype's fixed sky color is used (set in buildProperties).

    /**
     * Returns grass color derived from the zone type at this position.
     * Each zone has a distinctive base color so the landscape visually communicates
     * which zone you're in. A subtle per-position brightness jitter (+-12%) prevents
     * the color from looking perfectly flat within a zone.
     */
    @Override
    @OnlyIn(Dist.CLIENT)
    public int getGrassColor(double posX, double posZ) {
        int x = (int) Math.floor(posX);
        int z = (int) Math.floor(posZ);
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
     *
     * 1.15.2: getFoliageColor() takes no args. We override it and get position
     * from the client player. Falls back to zone-based color at player position.
     */
    @Override
    @OnlyIn(Dist.CLIENT)
    public int getFoliageColor() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null) return 0x88DDDD;
        double posX = mc.player.getPosX();
        double posZ = mc.player.getPosZ();
        int x = (int) Math.floor(posX);
        int z = (int) Math.floor(posZ);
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

    /**
     * Extracts the color family from the definition's treeGeneratorId.
     * Returns null if treeGeneratorId is not set, or the family name
     * ("nether", "glass", "purple", "white", "yellow", "tung", etc.).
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
     * "birch" -> TUNG_BIRCH (taller NORMAL), "swamp" -> TUNG_SWAMP (short with vines),
     * "big_oak" -> TUNG_HUGE (large canopy), "oak" -> null (use archetype base).
     */
    private static TreeDefinition getShapeForVanillaType(String vanillaType) {
        if ("acacia".equals(vanillaType)) return TreeDefinitions.TUNG_ACACIA;
        if ("spruce".equals(vanillaType)) return TreeDefinitions.TUNG_SPRUCE;
        if ("birch".equals(vanillaType))  return TreeDefinitions.TUNG_BIRCH;
        if ("swamp".equals(vanillaType))  return TreeDefinitions.TUNG_SWAMP;
        if ("big_oak".equals(vanillaType)) return TreeDefinitions.TUNG_HUGE;
        return null; // "oak" or unknown: use archetype base shape
    }

    /**
     * Rolls a vanilla tree type from the definition's or archetype's treeTypeWeights.
     * Per-definition overrides (when non-null) take precedence over archetype defaults,
     * allowing individual biomes like BTForest to specify 100% birch while sharing
     * the FOREST archetype with other definitions.
     *
     * Returns null if no weights are defined (GEOMETRIC, DEATH).
     */
    private String rollVanillaTreeType(BiomeType archetype, Random random) {
        // Check for per-definition override first
        TreeTypeWeight[] weights = definition.treeTypeWeights();
        // Fall back to archetype default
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
        return getTreeDefinitionForZone(zone, worldSeed, x, z, random);
    }

    /**
     * Variant of getTreeDefinitionForPosition that takes a pre-resolved zone.
     * Used during worldgen decoration to avoid repeated ZoneStorage flood-fill
     * lookups that can deadlock 1.14.4's multi-threaded chunk generation.
     */
    private TreeDefinition getTreeDefinitionForChunkZone(ZoneType zone, long worldSeed, int x, int z, Random random) {
        return getTreeDefinitionForZone(zone, worldSeed, x, z, random);
    }

    /**
     * Core tree definition selection: given a zone, selects the appropriate tree
     * based on biome archetype, zone type, and position for chromatic color.
     *
     * ZONE IS THE AUTHORITY for tree color. Each tree's color family comes from
     * the zone at its XZ position. The biome definition's treeGeneratorId does NOT
     * override zone color -- zones exist precisely to create color variation within
     * a biome. A TUNG_SFOREST biome in a PURPLE zone gets purple trees, not white.
     *
     * Only exotic zones (NETHER, GLASS, CRYSTAL, MUSHROOM) use their own fixed tree
     * family. Cosmetic zones (PURPLE, WHITE, YELLOW, BLUE, GREEN, ORANGE, RED, TUNG)
     * drive tree color through the zone's treeFamily.
     */
    private TreeDefinition getTreeDefinitionForZone(ZoneType zone, long worldSeed, int x, int z, Random random) {
        BiomeType archetype = definition.type();

        // Hybrid zones: 70% archetype-shaped trees, 30% exotic trees
        if (zone.isHybrid()) {
            String exoticFamily = zone.exoticTreeFamily();
            if (exoticFamily != null && random.nextInt(10) < 3) {
                return getTreeDefForFamily(exoticFamily);
            }
            // Fall through to normal type rolling for the 70% case.
            // Hybrid zones have treeFamily="tung", so the zone drives the color.
            return getTreeWithTypeRoll(archetype, zone, random, worldSeed, x, z);
        }

        String family = zone.treeFamily();

        // Pure exotic zones (NETHER, GLASS, CRYSTAL, MUSHROOM):
        // use the zone's tree family directly -- exotic zones always override
        if (zone == ZoneType.NETHER || zone == ZoneType.GLASS
                || zone == ZoneType.CRYSTAL || zone == ZoneType.MUSHROOM) {
            return getTreeDefForFamily(family);
        }

        // All other zones (cosmetic + TUNG): roll tree type from archetype weights,
        // with the zone driving tree color through its treeFamily.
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

        // Determine COLOR blocks based on zone + rolled type.
        // Zone is the authority for tree color -- the biome definition's
        // treeGeneratorId does NOT override zone color.
        TreeDefinition colorSource;
        if (zone.isTintedZone()) {
            // Tinted zone (BLUE, GREEN, ORANGE, RED): look up tinted variant
            // matching zone color + vanilla type
            colorSource = getTintedTreeDef(family, rolledType);
        } else if ("tung".equals(family)) {
            // TUNG zone: respect the biome definition's preferred tree color,
            // then try chromatic, then fall back to tung blocks.
            String defFamily = getDefinitionTreeFamily();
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
     * Handles tree selection for pure TUNG zones: uses tung tree blocks,
     * or chromatic gradient color if the biome has CHROMATIC color scheme.
     *
     * The zone (TUNG) is the authority for tree color, not the biome definition's
     * treeGeneratorId. Chromatic is a special case because it provides per-position
     * color variation WITHIN the TUNG zone, which is complementary to zones.
     */
    private TreeDefinition handleTungZone(long worldSeed, int x, int z) {
        // In TUNG zones, respect the biome definition's preferred tree color.
        // A "White Forest" in a TUNG zone should still have white trees.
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
     * Override decorate to add zone-specific fire, crystal, and mushroom decoration
     * during the VEGETAL_DECORATION stage.
     *
     * In 1.14.4, decorate() is called once per GenerationStage.Decoration stage.
     * We hook into VEGETAL_DECORATION to add our zone features after vanilla
     * vegetation (trees, flowers, etc.) has been placed.
     *
     * Also caches the IWorld reference for use by buildSurface(), which needs
     * ZoneStorage access but doesn't receive a world parameter.
     *
     * Zone decoration:
     * - NETHER: 24 fire attempts, NETHER_HYBRID: 4 fire attempts
     * - CRYSTAL: 48 crystal scatter attempts, CRYSTAL_HYBRID: 12 attempts
     * - MUSHROOM: 3 giant mushrooms + 32 scatter, MUSHROOM_HYBRID: 1 giant + 10 scatter
     */
    @Override
    public void decorate(GenerationStage.Decoration stage,
                         ChunkGenerator<? extends GenerationSettings> chunkGen,
                         IWorld iworld, long seed, SharedSeedRandom random, BlockPos pos) {
        // Let vanilla/Forge features run first
        super.decorate(stage, chunkGen, iworld, seed, random, pos);

        // --- Ore generation during UNDERGROUND_ORES stage ---
        // All 8 custom ores placed here, matching V7.0 mod_tungGeneration.
        // Biome-gated ores (Whlopmore, Crevbura, Penoium) only spawn in
        // nether-themed zones/biomes, matching the original BiomeGenTungDeath/
        // BiomeGenTNetherJungle/BiomeGenNetherPillar/BiomeGenNetherTriangle check.
        if (stage == GenerationStage.Decoration.UNDERGROUND_ORES) {
            int chunkXOre = pos.getX();
            int chunkZOre = pos.getZ();

            // Determine if this chunk is in a nether-themed zone for biome-gating.
            // Non-zone biomes: check if biome IS a death/nether archetype.
            // Zone biomes: check if the chunk's zone is NETHER or NETHER_HYBRID.
            boolean isNetherZone = false;
            if (!zoneVariationEnabled) {
                // Fixed death/nether biomes always qualify for biome-gated ores
                isNetherZone = (definition.colorScheme() == ColorScheme.NETHER
                             || definition.colorScheme() == ColorScheme.DEAD);
            } else {
                long oreSeed = ZoneStorage.getCachedWorldSeed();
                if (oreSeed == 0) oreSeed = seed;
                net.minecraft.world.biome.provider.BiomeProvider oreBP = ZoneStorage.getCachedBiomeProvider();
                ZoneStorage oreStorage = ZoneStorage.getServerInstance();
                if (oreStorage != null && oreBP != null) {
                    ZoneType chunkZone = oreStorage.getOrAssignZone(oreSeed, oreBP,
                        (chunkXOre + 8) >> 4, (chunkZOre + 8) >> 4, definition.type());
                    isNetherZone = (chunkZone == ZoneType.NETHER || chunkZone == ZoneType.NETHER_HYBRID);
                }
            }

            ModWorldGen.generateOres(iworld, chunkGen, random, chunkXOre, chunkZOre, isNetherZone);
            return;
        }

        // Only add zone decoration during VEGETAL_DECORATION stage
        if (stage != GenerationStage.Decoration.VEGETAL_DECORATION) {
            return;
        }

        int chunkX = pos.getX();
        int chunkZ = pos.getZ();

        // Use cached seed + BiomeProvider for zone resolution -- NEVER call
        // iworld.getWorld() which returns the ServerWorld and causes deadlocks
        // when used for getHeight/getBlockState/setBlockState from worker threads.
        // All block access goes through iworld (the WorldGenRegion), which is
        // limited to the current chunk + 1-chunk border and is thread-safe.
        long worldSeed = ZoneStorage.getCachedWorldSeed();
        if (worldSeed == 0) worldSeed = seed;
        net.minecraft.world.biome.provider.BiomeProvider biomeProvider = ZoneStorage.getCachedBiomeProvider();
        ZoneStorage storage = ZoneStorage.getServerInstance();

        BiomeType archetype = definition.type();

        // --- Tree generation with zone-aware variant selection ---
        // Look up zone-specific tree density: the original V7.0 had different
        // treesPerChunk per color variant (e.g., Nether variants were sparser).
        int zoneTrees = definition.treesPerChunk();
        if (zoneVariationEnabled && storage != null && biomeProvider != null) {
            ZoneType chunkZone = storage.getOrAssignZone(worldSeed, biomeProvider,
                (chunkX + 8) >> 4, (chunkZ + 8) >> 4, archetype);
            BiomeDefinition zoneDef = BiomeDefinitions.forZone(archetype, chunkZone);
            if (zoneDef != null && zoneDef != definition) {
                zoneTrees = zoneDef.treesPerChunk();
            }
        }

        // Per-chunk density jitter: +-25% of base count (min +-2) so vegetation
        // varies naturally across the landscape instead of uniform density.
        int treeCount = zoneTrees;
        if (zoneTrees > 0) {
            int jitter = Math.max(2, zoneTrees / 4);
            treeCount = zoneTrees - jitter + random.nextInt(jitter * 2 + 1);
            if (treeCount < 0) treeCount = 0;
        } else if (zoneTrees == 0 && random.nextInt(10) == 0) {
            treeCount = 1;
        }

        if (treeCount > 0) {
            for (int i = 0; i < treeCount; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                // Use iworld (WorldGenRegion), NOT world, for height queries
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);

                // Resolve zone at THIS tree's XZ position so each tree matches
                // its local zone's color. Uses seed + BiomeProvider (thread-safe,
                // no chunk loading). This is the same resolution path as
                // buildSurface() -- each position gets its own zone lookup.
                ZoneType treeZone;
                if (zoneVariationEnabled && storage != null && biomeProvider != null) {
                    treeZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage, biomeProvider);
                } else if (zoneVariationEnabled) {
                    treeZone = ZoneResolver.getZone(worldSeed, x, z, archetype);
                } else {
                    treeZone = ZoneType.TUNG;
                }

                // Select tree based on the per-position zone + archetype shape.
                TreeDefinition treeDef = getTreeDefinitionForChunkZone(
                    treeZone, worldSeed, x, z, random);

                int hugeChance = archetype.hugeTreeChance();
                if (hugeChance > 0 && random.nextInt(hugeChance) == 0) {
                    TreeDefinition hugeDef = getHugeVariant(treeDef);
                    if (hugeDef != null) {
                        treeDef = hugeDef;
                    }
                }

                try {
                    ParameterizedTreeGenerator generator = new ParameterizedTreeGenerator(treeDef);
                    generator.generateTree(iworld, random, new BlockPos(x, y, z));
                } catch (Exception e) {
                    // Catch and log to prevent one tree failure from killing chunk gen
                    System.err.println("[BicBiomeCraft] Tree gen failed at " + x + "," + y + "," + z
                        + " def=" + treeDef.id() + ": " + e.getMessage());
                }
            }
        }

        // --- Vegetation generation from BiomeDefinition rates ---
        // Look up zone-specific definition for vegetation density (just like trees above).
        // The original V7.0 had different vegetation rates per color variant.
        BiomeDefinition vegDef = definition;
        if (zoneVariationEnabled && storage != null && biomeProvider != null) {
            ZoneType chunkZoneForVeg = storage.getOrAssignZone(worldSeed, biomeProvider,
                (chunkX + 8) >> 4, (chunkZ + 8) >> 4, archetype);
            BiomeDefinition zoneDef = BiomeDefinitions.forZone(archetype, chunkZoneForVeg);
            if (zoneDef != null) {
                vegDef = zoneDef;
            }
        }
        generateVegetation(iworld, chunkGen, random, chunkX, chunkZ, vegDef);

        // --- Zone-specific decoration ---
        // All block access uses iworld (WorldGenRegion), NOT World.
        if (zoneVariationEnabled) {
            generateZoneFire(iworld, random, chunkX, chunkZ, worldSeed, archetype, storage, biomeProvider);
            generateCrystalDecoration(iworld, random, chunkX, chunkZ, worldSeed, archetype, storage, biomeProvider);
            generateMushroomDecoration(iworld, chunkGen, random, chunkX, chunkZ, worldSeed, archetype, storage, biomeProvider);
            generateCloudDecoration(iworld, random, chunkX, chunkZ, worldSeed, archetype, storage, biomeProvider);
        } else if ("minecraft:netherrack".equals(definition.surfaceBlockA())) {
            // Non-zone biomes with netherrack surface (Death) always get fire
            for (int attempt = 0; attempt < 24; attempt++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                if (iworld.getBlockState(new BlockPos(x, y - 1, z)).getBlock() == Blocks.NETHERRACK
                        && iworld.getBlockState(new BlockPos(x, y, z)).getBlock() == Blocks.AIR) {
                    iworld.setBlockState(new BlockPos(x, y, z), Blocks.FIRE.getDefaultState(), 2);
                }
            }
            // Non-zone Death biomes also get red + regular clouds
            // V7.0: TungDeath got TRCL (2 attempts) + TCL (1 attempt)
            ensureCloudBlocksCached();
            if (cachedCloudRedBlock != null) {
                for (int i = 0; i < 2; i++) {
                    int originX = chunkX + random.nextInt(16) + 10;
                    int originY = 80 + random.nextInt(100);
                    int originZ = chunkZ + random.nextInt(16) + 10;
                    generateCloudScatter(iworld, random, originX, originY, originZ,
                        cachedCloudRedBlock, 10, 10, 2, 3);
                }
            }
            if (cachedCloudBlock != null) {
                int originX = chunkX + random.nextInt(16) + 10;
                int originY = 80 + random.nextInt(100);
                int originZ = chunkZ + random.nextInt(16) + 10;
                generateCloudScatter(iworld, random, originX, originY, originZ,
                    cachedCloudBlock, 10, 10, 3, 2);
            }
        }

        // Zone-gated custom mob spawning during decoration.
        // Instead of spawn lists (which fire every tick), our mobs spawn once
        // during chunk generation with per-chunk probability rolls.
        // This produces sparse, zone-appropriate encounters.
        if (zoneVariationEnabled && storage != null && biomeProvider != null) {
            ZoneType spawnZone = storage.getOrAssignZone(worldSeed, biomeProvider,
                (chunkX + 8) >> 4, (chunkZ + 8) >> 4, archetype);

            boolean isHostileZone = spawnZone == ZoneType.TUNG
                || spawnZone == ZoneType.NETHER || spawnZone == ZoneType.NETHER_HYBRID;

            if (isHostileZone) {
                if (random.nextDouble() < 1.0 / 40.0) {
                    spawnModEntity(iworld, ModEntities.TUNG_MONSTER, chunkX, chunkZ, random);
                }
                if (random.nextDouble() < 1.0 / 60.0) {
                    spawnModEntity(iworld, ModEntities.TUNG_SOUL_EATER, chunkX, chunkZ, random);
                }
            } else {
                if (random.nextDouble() < 1.0 / 25.0) {
                    spawnModEntity(iworld, ModEntities.WONDERER, chunkX, chunkZ, random);
                }
                if (random.nextDouble() < 1.0 / 37.0) {
                    spawnModEntity(iworld, ModEntities.NINJA, chunkX, chunkZ, random);
                }
            }
        } else if ("minecraft:netherrack".equals(definition.surfaceBlockA())) {
            // Non-zone Death biomes: hostile mobs
            if (random.nextDouble() < 1.0 / 40.0) {
                spawnModEntity(iworld, ModEntities.TUNG_MONSTER, chunkX, chunkZ, random);
            }
            if (random.nextDouble() < 1.0 / 60.0) {
                spawnModEntity(iworld, ModEntities.TUNG_SOUL_EATER, chunkX, chunkZ, random);
            }
        }
    }

    private static void spawnModEntity(IWorld iworld, net.minecraft.entity.EntityType<?> type,
                                        int chunkX, int chunkZ, Random random) {
        int x = chunkX + random.nextInt(16) + 8;
        int z = chunkZ + random.nextInt(16) + 8;
        int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
        // getWorld() returns ServerWorld from WorldGenRegion. Safe here because
        // our entity constructors are simple (super + AI tasks, no chunk loading).
        // Do NOT add chunk-loading calls to entity constructors.
        net.minecraft.entity.Entity entity = type.create(iworld.getWorld());
        if (entity != null) {
            entity.setPosition(x + 0.5, y, z + 0.5);
            iworld.addEntity(entity);
        }
    }

    // =========================================================================
    // Vegetation generation from BiomeDefinition rates
    // =========================================================================

    /**
     * Places all non-tree vegetation (flowers, grass, reeds, water lilies, dead bushes,
     * clay, cacti, big mushrooms, vines) using rates from the given BiomeDefinition.
     *
     * This replaces the vanilla BiomeDecorator approach from 1.7.10's BiomeDecoratorBicBiome.
     * In 1.14.4, vanilla biomes use Feature registration, but our biomes use direct placement
     * matching the original V7.0 behavior — each decoration type iterates N times and attempts
     * placement at a random position within the chunk.
     *
     * Sentinel values:
     *   -999 = skip this decoration entirely (not zero — zero means "use default")
     *   -1   = treesPerChunk trick (handled in tree gen, not here)
     *
     * The fixed +10 reed bonus from V7.0's BiomeDecoratorBicBiome is preserved:
     * every chunk gets 10 extra reed attempts regardless of reedsPerChunk.
     *
     * Uses IWorld (WorldGenRegion) for all block access -- safe from worker threads.
     */
    private void generateVegetation(IWorld iworld,
                                     ChunkGenerator<? extends GenerationSettings> chunkGen,
                                     Random random, int chunkX, int chunkZ,
                                     BiomeDefinition vegDef) {
        ensureZoneBlocksCached();

        // --- Clay ---
        int clay = vegDef.clayPerChunk();
        if (clay > 0) {
            for (int i = 0; i < clay; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.OCEAN_FLOOR_WG, x, z);
                Feature.DISK.place(iworld, chunkGen, random, new BlockPos(x, y, z),
                    new net.minecraft.world.gen.feature.SphereReplaceConfig(
                        Blocks.CLAY.getDefaultState(), 4, 1,
                        com.google.common.collect.Lists.newArrayList(
                            Blocks.DIRT.getDefaultState(),
                            Blocks.CLAY.getDefaultState())));
            }
        }

        // --- Big Mushrooms ---
        int bigMush = vegDef.bigMushroomsPerChunk();
        if (bigMush > 0) {
            // 1.15.2: BigMushroomFeatureConfig takes (BlockStateProvider cap, BlockStateProvider stem, int foliageRadius)
            BigMushroomFeatureConfig brownConfig = new BigMushroomFeatureConfig(
                new net.minecraft.world.gen.blockstateprovider.SimpleBlockStateProvider(
                    Blocks.BROWN_MUSHROOM_BLOCK.getDefaultState()),
                new net.minecraft.world.gen.blockstateprovider.SimpleBlockStateProvider(
                    Blocks.MUSHROOM_STEM.getDefaultState()), 3);
            BigMushroomFeatureConfig redConfig = new BigMushroomFeatureConfig(
                new net.minecraft.world.gen.blockstateprovider.SimpleBlockStateProvider(
                    Blocks.RED_MUSHROOM_BLOCK.getDefaultState()),
                new net.minecraft.world.gen.blockstateprovider.SimpleBlockStateProvider(
                    Blocks.MUSHROOM_STEM.getDefaultState()), 2);
            for (int i = 0; i < bigMush; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                if (random.nextBoolean()) {
                    Feature.HUGE_BROWN_MUSHROOM.place(iworld, chunkGen, random,
                        new BlockPos(x, y, z), brownConfig);
                } else {
                    Feature.HUGE_RED_MUSHROOM.place(iworld, chunkGen, random,
                        new BlockPos(x, y, z), redConfig);
                }
            }
        }

        // --- Flowers ---
        int flowers = vegDef.flowersPerChunk();
        if (flowers != -999 && flowers > 0) {
            for (int i = 0; i < flowers; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                // Yellow flower (dandelion)
                BlockPos flowerPos = new BlockPos(x, y, z);
                BlockState flowerState = Blocks.DANDELION.getDefaultState();
                if (iworld.getBlockState(flowerPos).isAir(iworld, flowerPos)) {
                    BlockPos below = flowerPos.down();
                    BlockState belowState = iworld.getBlockState(below);
                    if (belowState.getBlock() == Blocks.GRASS_BLOCK
                            || belowState.getBlock() == Blocks.DIRT
                            || belowState.getBlock() == cachedTungGrass) {
                        iworld.setBlockState(flowerPos, flowerState, 2);
                    }
                }
                // Red flower (poppy) — 25% chance per flower attempt, matching V7.0
                if (random.nextInt(4) == 0) {
                    x = chunkX + random.nextInt(16) + 8;
                    z = chunkZ + random.nextInt(16) + 8;
                    y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                    flowerPos = new BlockPos(x, y, z);
                    flowerState = Blocks.POPPY.getDefaultState();
                    if (iworld.getBlockState(flowerPos).isAir(iworld, flowerPos)) {
                        BlockPos below = flowerPos.down();
                        BlockState belowState = iworld.getBlockState(below);
                        if (belowState.getBlock() == Blocks.GRASS_BLOCK
                                || belowState.getBlock() == Blocks.DIRT
                                || belowState.getBlock() == cachedTungGrass) {
                            iworld.setBlockState(flowerPos, flowerState, 2);
                        }
                    }
                }
            }
        }

        // --- Grass (tall grass) ---
        int grass = vegDef.grassPerChunk();
        if (grass != -999 && grass > 0) {
            BlockState grassState = Blocks.GRASS.getDefaultState();
            for (int i = 0; i < grass; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                BlockPos grassPos = new BlockPos(x, y, z);
                if (iworld.getBlockState(grassPos).isAir(iworld, grassPos)) {
                    BlockPos below = grassPos.down();
                    BlockState belowState = iworld.getBlockState(below);
                    if (belowState.getBlock() == Blocks.GRASS_BLOCK
                            || belowState.getBlock() == Blocks.DIRT
                            || belowState.getBlock() == cachedTungGrass) {
                        iworld.setBlockState(grassPos, grassState, 2);
                    }
                }
            }
        }

        // --- Dead Bushes ---
        int deadBush = vegDef.deadBushPerChunk();
        if (deadBush > 0) {
            BlockState deadBushState = Blocks.DEAD_BUSH.getDefaultState();
            for (int i = 0; i < deadBush; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                BlockPos bushPos = new BlockPos(x, y, z);
                if (iworld.getBlockState(bushPos).isAir(iworld, bushPos)) {
                    BlockPos below = bushPos.down();
                    BlockState belowState = iworld.getBlockState(below);
                    Block belowBlock = belowState.getBlock();
                    if (belowBlock == Blocks.SAND || belowBlock == Blocks.SANDSTONE
                            || belowBlock == Blocks.DIRT || belowBlock == Blocks.GRASS_BLOCK
                            || belowBlock == cachedTungGrass
                            || belowBlock == Blocks.NETHERRACK) {
                        iworld.setBlockState(bushPos, deadBushState, 2);
                    }
                }
            }
        }

        // --- Water Lilies ---
        int waterLily = vegDef.waterLilyPerChunk();
        if (waterLily > 0) {
            BlockState lilyState = Blocks.LILY_PAD.getDefaultState();
            for (int i = 0; i < waterLily; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                // Find water surface: start at random height and descend to water
                int y = random.nextInt(128);
                while (y > 0 && iworld.getBlockState(new BlockPos(x, y - 1, z)).getBlock() == Blocks.AIR) {
                    y--;
                }
                BlockPos lilyPos = new BlockPos(x, y, z);
                if (iworld.getBlockState(lilyPos).isAir(iworld, lilyPos)) {
                    BlockPos below = lilyPos.down();
                    if (iworld.getBlockState(below).getBlock() == Blocks.WATER) {
                        iworld.setBlockState(lilyPos, lilyState, 2);
                    }
                }
            }
        }

        // --- Mushrooms (small, scattered) ---
        int mushrooms = vegDef.mushroomsPerChunk();
        if (mushrooms > 0) {
            for (int i = 0; i < mushrooms; i++) {
                // Brown mushroom: 25% chance per attempt, matching V7.0
                if (random.nextInt(4) == 0) {
                    int x = chunkX + random.nextInt(16) + 8;
                    int z = chunkZ + random.nextInt(16) + 8;
                    int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                    BlockPos mPos = new BlockPos(x, y, z);
                    if (iworld.getBlockState(mPos).isAir(iworld, mPos)) {
                        iworld.setBlockState(mPos, Blocks.BROWN_MUSHROOM.getDefaultState(), 2);
                    }
                }
                // Red mushroom: 12.5% chance per attempt, matching V7.0
                if (random.nextInt(8) == 0) {
                    int x = chunkX + random.nextInt(16) + 8;
                    int z = chunkZ + random.nextInt(16) + 8;
                    int y = random.nextInt(128);
                    BlockPos mPos = new BlockPos(x, y, z);
                    if (iworld.getBlockState(mPos).isAir(iworld, mPos)) {
                        iworld.setBlockState(mPos, Blocks.RED_MUSHROOM.getDefaultState(), 2);
                    }
                }
            }
        }
        // Bonus scattered mushrooms (always, matching V7.0 decorator)
        if (random.nextInt(4) == 0) {
            int x = chunkX + random.nextInt(16) + 8;
            int y = random.nextInt(128);
            int z = chunkZ + random.nextInt(16) + 8;
            BlockPos mPos = new BlockPos(x, y, z);
            if (iworld.getBlockState(mPos).isAir(iworld, mPos)) {
                iworld.setBlockState(mPos, Blocks.BROWN_MUSHROOM.getDefaultState(), 2);
            }
        }
        if (random.nextInt(8) == 0) {
            int x = chunkX + random.nextInt(16) + 8;
            int y = random.nextInt(128);
            int z = chunkZ + random.nextInt(16) + 8;
            BlockPos mPos = new BlockPos(x, y, z);
            if (iworld.getBlockState(mPos).isAir(iworld, mPos)) {
                iworld.setBlockState(mPos, Blocks.RED_MUSHROOM.getDefaultState(), 2);
            }
        }

        // --- Reeds (sugar cane) ---
        int reeds = vegDef.reedsPerChunk();
        if (reeds != -999 && reeds > 0) {
            BlockState reedState = Blocks.SUGAR_CANE.getDefaultState();
            for (int i = 0; i < reeds; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                BlockPos reedPos = new BlockPos(x, y, z);
                if (iworld.getBlockState(reedPos).isAir(iworld, reedPos)) {
                    BlockPos below = reedPos.down();
                    BlockState belowState = iworld.getBlockState(below);
                    Block belowBlock = belowState.getBlock();
                    // Sugar cane needs soil and adjacent water
                    if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                            || belowBlock == Blocks.SAND || belowBlock == cachedTungGrass) {
                        if (hasAdjacentWater(iworld, below)) {
                            iworld.setBlockState(reedPos, reedState, 2);
                        }
                    }
                }
            }
        }
        // Fixed +10 reed bonus every chunk (V7.0 BiomeDecoratorBicBiome always runs this)
        {
            BlockState reedState = Blocks.SUGAR_CANE.getDefaultState();
            for (int i = 0; i < 10; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                BlockPos reedPos = new BlockPos(x, y, z);
                if (iworld.getBlockState(reedPos).isAir(iworld, reedPos)) {
                    BlockPos below = reedPos.down();
                    BlockState belowState = iworld.getBlockState(below);
                    Block belowBlock = belowState.getBlock();
                    if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                            || belowBlock == Blocks.SAND || belowBlock == cachedTungGrass) {
                        if (hasAdjacentWater(iworld, below)) {
                            iworld.setBlockState(reedPos, reedState, 2);
                        }
                    }
                }
            }
        }

        // Bonus water lily (1 in 32 chance, matching V7.0 decorator)
        if (random.nextInt(32) == 0) {
            int x = chunkX + random.nextInt(16) + 8;
            int y = random.nextInt(128);
            int z = chunkZ + random.nextInt(16) + 8;
            BlockPos lilyPos = new BlockPos(x, y, z);
            if (iworld.getBlockState(lilyPos).isAir(iworld, lilyPos)) {
                BlockPos below = lilyPos.down();
                if (iworld.getBlockState(below).getBlock() == Blocks.WATER) {
                    iworld.setBlockState(lilyPos, Blocks.LILY_PAD.getDefaultState(), 2);
                }
            }
        }

        // --- Cacti ---
        int cacti = vegDef.cactiPerChunk();
        if (cacti > 0) {
            BlockState cactusState = Blocks.CACTUS.getDefaultState();
            for (int i = 0; i < cacti; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
                BlockPos cactusPos = new BlockPos(x, y, z);
                if (iworld.getBlockState(cactusPos).isAir(iworld, cactusPos)) {
                    BlockPos below = cactusPos.down();
                    if (iworld.getBlockState(below).getBlock() == Blocks.SAND) {
                        // Cactus needs no adjacent solid blocks
                        if (iworld.getBlockState(cactusPos.north()).isAir(iworld, cactusPos.north())
                                && iworld.getBlockState(cactusPos.south()).isAir(iworld, cactusPos.south())
                                && iworld.getBlockState(cactusPos.east()).isAir(iworld, cactusPos.east())
                                && iworld.getBlockState(cactusPos.west()).isAir(iworld, cactusPos.west())) {
                            iworld.setBlockState(cactusPos, cactusState, 2);
                        }
                    }
                }
            }
        }

        // --- Mod Plants (yamariki, hamuraika, sajamila, reyuki) ---
        // V7.0 mod_tungGeneration.java: 3+2+3+2 = 10 WorldGenFlowers calls per chunk,
        // each with 64 internal attempts. We match the call counts and scatter pattern.
        // Plants place on grass, dirt, farmland, and mod colored grass.
        if (ModBlocks.plantBlocks != null && ModBlocks.plantBlocks.length == 4) {
            int[] plantCounts = {3, 2, 3, 2}; // yamariki, hamuraika, sajamila, reyuki
            for (int p = 0; p < 4; p++) {
                Block plantBlock = ModBlocks.plantBlocks[p];
                if (plantBlock == null) continue;
                BlockState plantState = plantBlock.getDefaultState();
                for (int i = 0; i < plantCounts[p]; i++) {
                    int baseX = chunkX + random.nextInt(16) + 8;
                    int baseY = random.nextInt(150);
                    int baseZ = chunkZ + random.nextInt(16) + 8;
                    // 64 scatter attempts per call, matching WorldGenFlowers behavior
                    for (int attempt = 0; attempt < 64; attempt++) {
                        int px = baseX + random.nextInt(8) - random.nextInt(8);
                        int py = baseY + random.nextInt(4) - random.nextInt(4);
                        int pz = baseZ + random.nextInt(8) - random.nextInt(8);
                        if (py < 1 || py > 254) continue;
                        BlockPos plantPos = new BlockPos(px, py, pz);
                        if (!iworld.getBlockState(plantPos).isAir(iworld, plantPos)) continue;
                        BlockPos below = plantPos.down();
                        BlockState belowState = iworld.getBlockState(below);
                        Block belowBlock = belowState.getBlock();
                        // Matches V7.0 BlockYamariki.d_(): grass, dirt, farmland, mod grasses
                        if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                                || belowBlock == Blocks.FARMLAND || belowBlock == cachedTungGrass) {
                            iworld.setBlockState(plantPos, plantState, 2);
                        }
                    }
                }
            }
        }

        // --- Moss (shade-seeking) ---
        // V7.0 mod_tungGeneration.java: 6 WorldGenTungMoss calls + 4 WorldGenTungMoss2 calls.
        // Each call runs 64 internal scatter attempts with +-8 XZ and +-4 Y offset.
        // Moss places only on vanilla grass/dirt (not mod colored grass).
        // Light level check happens at random tick (not at placement), matching V7.0.
        if (ModBlocks.mossBlocks != null && ModBlocks.mossBlocks.length == 2) {
            int[] mossCounts = {6, 4}; // moss, moss2
            for (int m = 0; m < 2; m++) {
                Block mossBlock = ModBlocks.mossBlocks[m];
                if (mossBlock == null) continue;
                BlockState mossState = mossBlock.getDefaultState();
                for (int i = 0; i < mossCounts[m]; i++) {
                    int baseX = chunkX + random.nextInt(16) + 10;
                    int baseY = random.nextInt(150);
                    int baseZ = chunkZ + random.nextInt(16) + 10;
                    for (int attempt = 0; attempt < 64; attempt++) {
                        int mx = baseX + random.nextInt(8) - random.nextInt(8);
                        int my = baseY + random.nextInt(4) - random.nextInt(4);
                        int mz = baseZ + random.nextInt(8) - random.nextInt(8);
                        if (my < 1 || my > 254) continue;
                        BlockPos mossPos = new BlockPos(mx, my, mz);
                        if (!iworld.getBlockState(mossPos).isAir(iworld, mossPos)) continue;
                        BlockPos below = mossPos.down();
                        BlockState belowState = iworld.getBlockState(below);
                        Block belowBlock = belowState.getBlock();
                        // Moss only on vanilla grass/dirt, NOT mod colored grass
                        if (belowBlock == Blocks.GRASS_BLOCK || belowBlock == Blocks.DIRT
                                || belowBlock == Blocks.FARMLAND) {
                            iworld.setBlockState(mossPos, mossState, 2);
                        }
                    }
                }
            }
        }

        // --- Vines ---
        if (vegDef.hasVines()) {
            // V7.0 placed 50 vine iterations at y=64 using WorldGenVines
            for (int i = 0; i < 50; i++) {
                int x = chunkX + random.nextInt(16) + 8;
                int z = chunkZ + random.nextInt(16) + 8;
                int y = 64;
                // Place vines on the sides of blocks — find a solid block face to attach to
                for (int attempt = 0; attempt < 20; attempt++) {
                    int vy = y + random.nextInt(64) - 32;
                    if (vy < 1 || vy > 255) continue;
                    BlockPos vinePos = new BlockPos(x, vy, z);
                    if (!iworld.getBlockState(vinePos).isAir(iworld, vinePos)) continue;
                    // Try attaching to each cardinal face
                    if (iworld.getBlockState(vinePos.south()).isOpaqueCube(iworld, vinePos.south())) {
                        iworld.setBlockState(vinePos, Blocks.VINE.getDefaultState()
                            .with(net.minecraft.block.VineBlock.NORTH, true), 2);
                        break;
                    }
                    if (iworld.getBlockState(vinePos.north()).isOpaqueCube(iworld, vinePos.north())) {
                        iworld.setBlockState(vinePos, Blocks.VINE.getDefaultState()
                            .with(net.minecraft.block.VineBlock.SOUTH, true), 2);
                        break;
                    }
                    if (iworld.getBlockState(vinePos.east()).isOpaqueCube(iworld, vinePos.east())) {
                        iworld.setBlockState(vinePos, Blocks.VINE.getDefaultState()
                            .with(net.minecraft.block.VineBlock.WEST, true), 2);
                        break;
                    }
                    if (iworld.getBlockState(vinePos.west()).isOpaqueCube(iworld, vinePos.west())) {
                        iworld.setBlockState(vinePos, Blocks.VINE.getDefaultState()
                            .with(net.minecraft.block.VineBlock.EAST, true), 2);
                        break;
                    }
                }
            }
        }
    }

    /**
     * Checks whether the block at the given position has water in any of its 4
     * cardinal neighbors (same Y level). Used for sugar cane placement validation.
     */
    private static boolean hasAdjacentWater(IWorld iworld, BlockPos pos) {
        return iworld.getBlockState(pos.north()).getBlock() == Blocks.WATER
            || iworld.getBlockState(pos.south()).getBlock() == Blocks.WATER
            || iworld.getBlockState(pos.east()).getBlock() == Blocks.WATER
            || iworld.getBlockState(pos.west()).getBlock() == Blocks.WATER;
    }

    /**
     * Sets the cached server world reference. Called from WorldEvent.Load
     * so buildSurface() has access to ZoneStorage from the very first chunk.
     *
     * In 1.14.4+, this delegates to ZoneStorage.initServerInstance() which
     * caches the ZoneStorage singleton, BiomeProvider, and world seed --
     * all safe to read from worker threads without synchronization.
     */
    public static void setCachedWorld(World world) {
        if (world instanceof net.minecraft.world.server.ServerWorld) {
            ZoneStorage.initServerInstance((net.minecraft.world.server.ServerWorld) world);
        }
    }

    /**
     * Clears the cached server world reference. Should be called when a world
     * is unloaded to prevent stale references across saves.
     */
    public static void clearCachedWorld() {
        ZoneStorage.clearServerInstance();
    }

    /**
     * Generates fire blocks in NETHER and NETHER_HYBRID zone areas within this chunk.
     * Pure NETHER: 24 fire attempts (moderate -- fire spreads on netherrack naturally).
     * NETHER_HYBRID: 4 fire attempts (sparse -- only a fraction of surface is netherrack).
     *
     * Uses IWorld (WorldGenRegion) for all block access -- safe from worker threads.
     * Zone resolution uses seed + BiomeProvider (no World/chunk loading).
     */
    private void generateZoneFire(IWorld iworld, Random random, int chunkX, int chunkZ,
                                   long worldSeed, BiomeType archetype,
                                   ZoneStorage storage, net.minecraft.world.biome.provider.BiomeProvider biomeProvider) {
        if (storage == null) return;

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
            ZoneType sampleZone = resolveZoneThreadSafe(worldSeed, point[0], point[1], archetype, storage, biomeProvider);
            if (sampleZone.generatesFire()) {
                hasFireZone = true;
                int attempts = sampleZone.fireAttempts();
                if (attempts > fireAttempts) {
                    fireAttempts = attempts;
                }
            }
        }

        if (!hasFireZone) {
            ZoneType thisZone = resolveZoneThreadSafe(worldSeed, chunkX + 8, chunkZ + 8, archetype, storage, biomeProvider);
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

        if (!hasFireZone && !hasBlendFire) {
            return;
        }

        if (!hasFireZone && hasBlendFire) {
            fireAttempts = 2;
        }

        for (int attempt = 0; attempt < fireAttempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage, biomeProvider);

            if (!posZone.generatesFire()) {
                if (!posZone.isBlendCompatibleWith(ZoneType.NETHER)) {
                    continue;
                }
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
                ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z, archetype);
                if (!blend.isBlending() || blend.secondary() == null
                        || !blend.secondary().generatesFire()) {
                    continue;
                }
                double roll = ZoneResolver.sampleBlendNoise(worldSeed, x, z);
                if (roll >= blend.blendRatio()) {
                    continue;
                }
            } else if (posZone.isHybrid()) {
                double mixValue = ZoneResolver.sampleMixNoise(worldSeed, x, z);
                if (mixValue >= posZone.secondaryMixRate()) {
                    continue;
                }
            }

            // Use iworld (WorldGenRegion) for all block access -- safe from worker threads
            int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);

            Block blockBelow = iworld.getBlockState(new BlockPos(x, y - 1, z)).getBlock();
            if (blockBelow == Blocks.NETHERRACK) {
                Block blockAt = iworld.getBlockState(new BlockPos(x, y, z)).getBlock();
                if (blockAt == Blocks.AIR) {
                    iworld.setBlockState(new BlockPos(x, y, z), Blocks.FIRE.getDefaultState(), 2);
                }
            }
        }
    }

    /**
     * Generates crystalline decoration in CRYSTAL and CRYSTAL_HYBRID zone areas.
     * Pure CRYSTAL: 48 scatter attempts. CRYSTAL_HYBRID: 12 attempts (25% rate).
     *
     * Uses IWorld (WorldGenRegion) for all block access -- safe from worker threads.
     */
    private void generateCrystalDecoration(IWorld iworld, Random random, int chunkX, int chunkZ,
                                            long worldSeed, BiomeType archetype,
                                            ZoneStorage storage, net.minecraft.world.biome.provider.BiomeProvider biomeProvider) {
        if (storage == null) return;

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
            ZoneType sampleZone = resolveZoneThreadSafe(worldSeed, point[0], point[1], archetype, storage, biomeProvider);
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

            ZoneType posZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage, biomeProvider);
            if (posZone != ZoneType.CRYSTAL && posZone != ZoneType.CRYSTAL_HYBRID) {
                continue;
            }

            int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);

            Block blockAt = iworld.getBlockState(new BlockPos(x, y, z)).getBlock();
            if (blockAt == Blocks.AIR) {
                int roll = random.nextInt(20);
                Block decoration;
                if (roll < 8) {
                    decoration = cachedIce;
                } else if (roll < 15) {
                    decoration = cachedPackedIce;
                } else {
                    decoration = cachedGlowstone;
                }
                iworld.setBlockState(new BlockPos(x, y, z), decoration.getDefaultState(), 2);
            }
        }
    }

    /**
     * Generates mushroom decoration in MUSHROOM and MUSHROOM_HYBRID zone areas.
     * Pure MUSHROOM: 3 giant mushroom attempts + 32 scatter.
     * MUSHROOM_HYBRID: 1 giant mushroom attempt + 10 scatter.
     *
     * Uses IWorld (WorldGenRegion) for all block access -- safe from worker threads.
     */
    private void generateMushroomDecoration(IWorld iworld,
                                             ChunkGenerator<? extends GenerationSettings> chunkGen,
                                             Random random, int chunkX, int chunkZ,
                                             long worldSeed, BiomeType archetype,
                                             ZoneStorage storage, net.minecraft.world.biome.provider.BiomeProvider biomeProvider) {
        if (storage == null) return;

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
            ZoneType sampleZone = resolveZoneThreadSafe(worldSeed, point[0], point[1], archetype, storage, biomeProvider);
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

        // 1.15.2: BigMushroomFeatureConfig takes (BlockStateProvider cap, BlockStateProvider stem, int foliageRadius)
        BigMushroomFeatureConfig brownMushConfig = new BigMushroomFeatureConfig(
            new net.minecraft.world.gen.blockstateprovider.SimpleBlockStateProvider(
                Blocks.BROWN_MUSHROOM_BLOCK.getDefaultState()),
            new net.minecraft.world.gen.blockstateprovider.SimpleBlockStateProvider(
                Blocks.MUSHROOM_STEM.getDefaultState()), 3);
        BigMushroomFeatureConfig redMushConfig = new BigMushroomFeatureConfig(
            new net.minecraft.world.gen.blockstateprovider.SimpleBlockStateProvider(
                Blocks.RED_MUSHROOM_BLOCK.getDefaultState()),
            new net.minecraft.world.gen.blockstateprovider.SimpleBlockStateProvider(
                Blocks.MUSHROOM_STEM.getDefaultState()), 2);
        for (int attempt = 0; attempt < giantAttempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage, biomeProvider);
            if (posZone != ZoneType.MUSHROOM && posZone != ZoneType.MUSHROOM_HYBRID) {
                continue;
            }

            int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
            BlockPos mushroomPos = new BlockPos(x, y, z);
            if (random.nextBoolean()) {
                Feature.HUGE_BROWN_MUSHROOM.place(iworld, chunkGen, random, mushroomPos, brownMushConfig);
            } else {
                Feature.HUGE_RED_MUSHROOM.place(iworld, chunkGen, random, mushroomPos, redMushConfig);
            }
        }

        for (int attempt = 0; attempt < scatterAttempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZoneThreadSafe(worldSeed, x, z, archetype, storage, biomeProvider);
            if (posZone != ZoneType.MUSHROOM && posZone != ZoneType.MUSHROOM_HYBRID) {
                continue;
            }

            int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
            Block blockAt = iworld.getBlockState(new BlockPos(x, y, z)).getBlock();
            if (blockAt == Blocks.AIR) {
                Block mushroom = random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM;
                iworld.setBlockState(new BlockPos(x, y, z), mushroom.getDefaultState(), 2);
            }
        }
    }

    // =========================================================================
    // Cloud generation based on zone type
    // =========================================================================

    /** Cached cloud block references (resolved lazily on first use). */
    private static Block cachedCloudBlock;
    private static Block cachedCloudRedBlock;
    private static Block cachedCloudPendulumBlock;
    private static boolean cloudBlocksCached = false;

    private static void ensureCloudBlocksCached() {
        if (cloudBlocksCached) return;
        if (ModBlocks.cloudBlocks != null && ModBlocks.cloudBlocks.length == 3) {
            cachedCloudBlock = ModBlocks.cloudBlocks[0];
            cachedCloudRedBlock = ModBlocks.cloudBlocks[1];
            cachedCloudPendulumBlock = ModBlocks.cloudBlocks[2];
        }
        cloudBlocksCached = true;
    }

    private static final long CLOUD_SEED_OFFSET = 0x7C10D5EED0L;
    private static final double CLOUD_NOISE_SCALE = 0.003;

    /**
     * Smooth noise for cloud altitude and density variation.
     * Returns a value in [0, 1]. Scale ~0.003 gives ~300-block cloud regions.
     */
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

    /**
     * Generates cloud blocks in zone areas within this chunk.
     *
     * V7.0 cloud generation was centralized in mod_tungGeneration.generateSurface().
     * Four WorldGenerator classes with different scatter patterns:
     *   WorldGenTCL:   CL  blocks, wide/flat  [-9,+9] XZ, [-1,+2] Y
     *   WorldGenPTCL:  PCL blocks, narrow column [-0,+0] XZ, [-5,+5] Y
     *   WorldGenTTPCL: PCL blocks, wide/upward [-9,+9] XZ, [-1,+5] Y
     *   WorldGenTRCL:  RCL blocks, wide/flat/down [-9,+9] XZ, [-2,+1] Y
     *
     * Zone mapping (from investigation doc):
     *   TUNG   -> PCL (wide, 6 attempts) + CL (regular, 1 attempt)
     *   GLASS  -> PCL (column, 2 attempts)
     *   NETHER -> RCL (red, 2 attempts)
     *   DEATH  -> RCL (red, 2 attempts) + CL (regular, 1 attempt)
     *   WHITE  -> CL (regular, 1 attempt)
     *   PURPLE -> CL (regular, 1 attempt)
     *   YELLOW -> CL (regular, 1 attempt)
     *   GREEN  -> CL (regular, 1 attempt)
     *
     * Each attempt picks a random origin within the chunk, then the generator
     * runs 64 scatter iterations placing blocks around that origin.
     *
     * Uses IWorld (WorldGenRegion) for all block access -- safe from worker threads.
     */
    private void generateCloudDecoration(IWorld iworld, Random random, int chunkX, int chunkZ,
                                          long worldSeed, BiomeType archetype,
                                          ZoneStorage storage, net.minecraft.world.biome.provider.BiomeProvider biomeProvider) {
        if (storage == null) return;
        ensureCloudBlocksCached();
        if (cachedCloudBlock == null) return;

        // Resolve the chunk's zone type
        ZoneType chunkZone = resolveZoneThreadSafe(worldSeed, chunkX + 8, chunkZ + 8, archetype, storage, biomeProvider);

        int tclAttempts = chunkZone.tclAttempts();
        int ptclAttempts = chunkZone.ptclAttempts();
        int ttpclAttempts = chunkZone.ttpclAttempts();
        int trclAttempts = chunkZone.trclAttempts();

        if (tclAttempts == 0 && ptclAttempts == 0 && ttpclAttempts == 0 && trclAttempts == 0) {
            return;
        }

        // Smooth noise determines cloud altitude and density per region.
        // Scale 0.003 gives ~300-block cloud regions — visible bands in the sky.
        double cloudNoise = sampleCloudNoise(worldSeed, chunkX + 8, chunkZ + 8);
        int baseY = 90 + (int)(cloudNoise * 60);         // Y range: 90-150 (was flat 80-180)
        int altJitter = 10 + (int)(cloudNoise * 20);      // per-attempt jitter: 10-30 blocks
        double densityScale = 0.6 + cloudNoise * 0.8;     // 0.6-1.4x density

        // TCL: wide/flat CL (Cloud)
        for (int i = 0; i < tclAttempts; i++) {
            if (random.nextDouble() > densityScale) continue;
            int originX = chunkX + random.nextInt(16) + 10;
            int originY = baseY + random.nextInt(altJitter) - random.nextInt(altJitter);
            int originZ = chunkZ + random.nextInt(16) + 10;
            generateCloudScatter(iworld, random, originX, originY, originZ,
                cachedCloudBlock, 10, 10, 3, 2);
        }

        // PTCL: narrow column PCL (Pendulum Cloud)
        for (int i = 0; i < ptclAttempts; i++) {
            if (random.nextDouble() > densityScale) continue;
            int originX = chunkX + random.nextInt(16) + 10;
            int originY = baseY + random.nextInt(altJitter) - random.nextInt(altJitter);
            int originZ = chunkZ + random.nextInt(16) + 10;
            generateCloudScatter(iworld, random, originX, originY, originZ,
                cachedCloudPendulumBlock, 1, 1, 6, 6);
        }

        // TTPCL: wide/upward PCL (Pendulum Cloud)
        for (int i = 0; i < ttpclAttempts; i++) {
            if (random.nextDouble() > densityScale) continue;
            int originX = chunkX + random.nextInt(16) + 10;
            int originY = baseY + 10 + random.nextInt(altJitter);
            int originZ = chunkZ + random.nextInt(16) + 10;
            generateCloudScatter(iworld, random, originX, originY, originZ,
                cachedCloudPendulumBlock, 10, 10, 6, 2);
        }

        // TRCL: wide/flat/down RCL (Red Cloud)
        for (int i = 0; i < trclAttempts; i++) {
            if (random.nextDouble() > densityScale) continue;
            int originX = chunkX + random.nextInt(16) + 10;
            int originY = baseY - 10 + random.nextInt(altJitter);
            int originZ = chunkZ + random.nextInt(16) + 10;
            generateCloudScatter(iworld, random, originX, originY, originZ,
                cachedCloudRedBlock, 10, 10, 2, 3);
        }
    }

    /**
     * Scatter 64 cloud blocks around an origin point.
     *
     * Port of V7.0 WorldGenTCL/WorldGenPTCL/WorldGenTTPCL/WorldGenTRCL.
     * All four generators share the same structure:
     *   for 64 iterations:
     *     x = origin + nextInt(xSpread) - nextInt(xSpread)
     *     z = origin + nextInt(zSpread) - nextInt(zSpread)
     *     y = origin + nextInt(yUp) - nextInt(yDown)
     *     if air and canPlaceBlockAt: place cloud block
     *
     * @param iworld   the world (WorldGenRegion)
     * @param random   the random source
     * @param originX  scatter center X
     * @param originY  scatter center Y
     * @param originZ  scatter center Z
     * @param cloudBlock the block to place
     * @param xSpread  max positive/negative XZ offset (nextInt argument)
     * @param zSpread  max positive/negative XZ offset (nextInt argument)
     * @param yUp      max upward Y offset (nextInt argument)
     * @param yDown    max downward Y offset (nextInt argument)
     */
    private static void generateCloudScatter(IWorld iworld, Random random,
                                              int originX, int originY, int originZ,
                                              Block cloudBlock,
                                              int xSpread, int zSpread, int yUp, int yDown) {
        BlockState cloudState = cloudBlock.getDefaultState();
        int clusterCount = Math.max(1, (xSpread * zSpread) / 100);
        for (int cluster = 0; cluster < clusterCount; cluster++) {
            int cx = originX + random.nextInt(xSpread) - random.nextInt(xSpread);
            int cz = originZ + random.nextInt(zSpread) - random.nextInt(zSpread);
            int cy = originY + random.nextInt(yUp) - random.nextInt(yDown);

            if (cy < 1 || cy > 254) continue;

            int radius = 1 + random.nextInt(3); // 1-3 block radius (3-7 blocks wide)
            int yThickness = 1 + random.nextInt(2); // 1-2 layers tall
            for (int dy = 0; dy < yThickness; dy++) {
                // Radius shrinks slightly on upper layers for a rounded shape
                int layerRadius = (dy == 0) ? radius : Math.max(1, radius - dy);
                for (int dx = -layerRadius; dx <= layerRadius; dx++) {
                    for (int dz = -layerRadius; dz <= layerRadius; dz++) {
                        if (dx * dx + dz * dz > layerRadius * layerRadius) continue;
                        BlockPos pos = new BlockPos(cx + dx, cy + dy, cz + dz);
                        if (pos.getY() > 254) continue;
                        if (iworld.getBlockState(pos).isAir(iworld, pos)) {
                            iworld.setBlockState(pos, cloudState, 2);
                        }
                    }
                }
            }
        }
    }

    // Cloud attempts are now data-driven via ZoneType fields.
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
            if (storage != null) {
                ZoneType stored = storage.getZone(chunkX, chunkZ);
                if (stored != null) {
                    return stored;
                }
                // getOrAssignZone stores the result + may flood-fill (safe: flood-fill
                // skips on worker threads to avoid deadlock)
                return storage.getOrAssignZone(world, chunkX, chunkZ, archetype);
            }
        }
        // Pure noise fallback — no chunk access, always safe
        return ZoneResolver.getZone(worldSeed, blockX, blockZ, archetype);
    }

    /**
     * Thread-safe zone resolution using seed + BiomeProvider instead of World.
     *
     * This is the primary zone resolution path for 1.14.4+ worker threads
     * (buildSurface, decorate). It never touches World, never triggers chunk
     * loading, and never calls getSavedData().
     *
     * @param worldSeed     the world seed for Voronoi fallback
     * @param blockX        block X coordinate
     * @param blockZ        block Z coordinate
     * @param archetype     biome archetype for weight table selection
     * @param storage       pre-fetched ZoneStorage (may be null for pure Voronoi fallback)
     * @param biomeProvider pre-fetched BiomeProvider for flood-fill (may be null)
     * @return the zone type at this position
     */
    private static ZoneType resolveZoneThreadSafe(long worldSeed, int blockX, int blockZ,
                                                   BiomeType archetype, ZoneStorage storage,
                                                   net.minecraft.world.biome.provider.BiomeProvider biomeProvider) {
        if (storage != null) {
            int chunkX = blockX >> 4;
            int chunkZ = blockZ >> 4;
            ZoneType stored = storage.getZone(chunkX, chunkZ);
            if (stored != null) {
                return stored;
            }
            return storage.getOrAssignZone(worldSeed, biomeProvider, chunkX, chunkZ, archetype);
        }
        // Pure noise fallback -- no chunk access, always safe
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
        // ForgeRegistries returns PIG for unknown entity IDs (same as AIR for unknown blocks)
        if (type == null || type == EntityType.PIG) {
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

    /**
     * Populates the biome's spawn lists from BiomeDefinition data.
     * Called from ModBiomes.registerAll() during FMLCommonSetupEvent,
     * AFTER all registries are frozen. This ensures EntityType lookups
     * resolve correctly (not to PIG fallback).
     */
    public void populateSpawnLists() {
        addSpawnEntries(definition.monsterSpawns(), EntityClassification.MONSTER);
        addSpawnEntries(definition.creatureSpawns(), EntityClassification.CREATURE);
        addSpawnEntries(definition.waterCreatureSpawns(), EntityClassification.WATER_CREATURE);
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
