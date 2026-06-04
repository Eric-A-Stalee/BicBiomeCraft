package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.TerrainProfile;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.ZoneBlendResult;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenBigMushroom;
import net.minecraftforge.event.terraingen.TerrainGen;

import java.util.Random;

import static net.minecraftforge.event.terraingen.DecorateBiomeEvent.Decorate.EventType.TREE;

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
public class ParameterizedBiome extends BiomeGenBase {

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

    private static final ChromaticColorProvider CHROMATIC_PROVIDER = new ChromaticColorProvider(0.007);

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

    public ParameterizedBiome(int biomeId, BiomeDefinition definition, TerrainProfile profile) {
        super(biomeId);
        this.definition = definition;
        this.profile = profile;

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
            if (top != null) this.topBlock = top;
            if (filler != null) this.fillerBlock = filler;
        }

        // Set biome name from definition + profile suffix
        String name = definition.displayName();
        if (!profile.displaySuffix().isEmpty()) {
            name = name + " " + profile.displaySuffix();
        }
        this.setBiomeName(name);

        // Terrain from profile
        this.rootHeight = profile.baseHeight();
        this.heightVariation = profile.heightVariation();

        // Climate from definition
        this.temperature = definition.temperature();
        this.rainfall = definition.rainfall();
        this.enableSnow = definition.enableSnow();
        this.enableRain = !definition.disableRain();

        // Decoration from definition
        this.theBiomeDecorator.treesPerChunk      = definition.treesPerChunk();
        this.theBiomeDecorator.flowersPerChunk     = definition.flowersPerChunk();
        this.theBiomeDecorator.grassPerChunk       = definition.grassPerChunk();
        this.theBiomeDecorator.deadBushPerChunk    = definition.deadBushPerChunk();
        this.theBiomeDecorator.mushroomsPerChunk   = definition.mushroomsPerChunk();
        this.theBiomeDecorator.reedsPerChunk       = definition.reedsPerChunk();
        this.theBiomeDecorator.clayPerChunk        = definition.clayPerChunk();
        this.theBiomeDecorator.waterlilyPerChunk   = definition.waterLilyPerChunk();
        this.theBiomeDecorator.cactiPerChunk       = definition.cactiPerChunk();

        // Spawn lists from definition — include both normal AND nether mobs
        // so the vanilla spawner considers them. The SubBiomeSpawnHandler
        // event handler filters by position at spawn time.
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();

        if (definition.monsterSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.monsterSpawns()) {
                Class entityClass = resolveEntityClass(entry.entityId());
                if (entityClass != null) {
                    this.spawnableMonsterList.add(new BiomeGenBase.SpawnListEntry(
                        entityClass, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
                }
            }
        }

        // If zone variation is enabled and the definition doesn't already include nether mobs,
        // add them so they can spawn in NETHER and NETHER_HYBRID zones
        // (filtered by SubBiomeSpawnHandler)
        if (zoneVariationEnabled && !hasNetherMobsInDefinition(definition)) {
            this.spawnableMonsterList.add(new BiomeGenBase.SpawnListEntry(
                EntityPigZombie.class, 5, 4, 4));
            this.spawnableMonsterList.add(new BiomeGenBase.SpawnListEntry(
                EntityGhast.class, 5, 4, 4));
            this.spawnableMonsterList.add(new BiomeGenBase.SpawnListEntry(
                EntityMagmaCube.class, 2, 4, 4));
        }

        if (definition.creatureSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.creatureSpawns()) {
                Class entityClass = resolveEntityClass(entry.entityId());
                if (entityClass != null) {
                    this.spawnableCreatureList.add(new BiomeGenBase.SpawnListEntry(
                        entityClass, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
                }
            }
        }

        // Add mooshrooms for MUSHROOM and MUSHROOM_HYBRID zones
        // (filtered by SubBiomeSpawnHandler at spawn time).
        if (zoneVariationEnabled) {
            this.spawnableCreatureList.add(new BiomeGenBase.SpawnListEntry(
                EntityMooshroom.class, 8, 4, 8));
        }
        if (definition.waterCreatureSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.waterCreatureSpawns()) {
                Class entityClass = resolveEntityClass(entry.entityId());
                if (entityClass != null) {
                    this.spawnableWaterCreatureList.add(new BiomeGenBase.SpawnListEntry(
                        entityClass, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
                }
            }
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
    @Override
    public void genTerrainBlocks(World world, Random random, Block[] blocks, byte[] meta,
                                  int x, int z, double noise) {
        if (!zoneVariationEnabled) {
            // Non-zone biomes use their fixed surface blocks from the definition
            super.genTerrainBlocks(world, random, blocks, meta, x, z, noise);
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
        boolean wasStored = storage.getZone(chunkX, chunkZ) != null;
        ZoneType chunkZone = storage.getOrAssignZone(world, chunkX, chunkZ, archetype);
        if (chunkZone == null) {
            System.err.println("[BicBiomeCraft] WARNING: null zone at chunk " + chunkX + "," + chunkZ);
        }

        // Blend: use Voronoi to detect transition strips, but validate the
        // secondary zone against ZoneStorage so we never bleed in a zone that
        // flood-fill says doesn't exist nearby.
        ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(seed, x, z, archetype);

        // Save original surface blocks
        Block originalTop = this.topBlock;
        Block originalFiller = this.fillerBlock;

        // Determine surface blocks using the flood-fill stored zone as primary.
        // Only apply blend if the Voronoi-detected secondary zone actually exists
        // in a neighboring chunk's ZoneStorage (otherwise flood-fill unified the
        // region and the Voronoi boundary is a phantom).
        Block[] zoneBlocks;
        if (blend.isBlending() && blend.secondary() != null && blend.secondary() != chunkZone
                && neighborHasZone(storage, chunkX, chunkZ, blend.secondary())
                && chunkZone.isBlendCompatibleWith(blend.secondary())) {
            // In transition strip near a real zone boundary: per-position roll decides
            // primary (stored zone) vs secondary (validated neighbor zone)
            double roll = ZoneResolver.sampleBlendNoise(seed, x, z);
            if (roll < blend.blendRatio()) {
                // Use the neighboring zone's surface
                zoneBlocks = getBlocksForPosition(blend.secondary(), seed, x, z);
            } else {
                // Use the stored chunk zone's surface
                zoneBlocks = getBlocksForPosition(chunkZone, seed, x, z);
            }
        } else {
            // Deep inside region or phantom Voronoi boundary — use the stored zone
            zoneBlocks = getBlocksForPosition(chunkZone, seed, x, z);
        }
        // Substitute the biome's native surface when the zone uses tung_grass.
        // This preserves biome identity — wasteland keeps wland_block, desert
        // mountain keeps desert_block — while exotic zones still override.
        ensureNativeSurface();
        if (zoneBlocks[0] == cachedTungGrass && nativeSurfaceTop != null) {
            zoneBlocks[0] = nativeSurfaceTop;
        }
        if (zoneBlocks[1] == cachedTungDirt && nativeSurfaceFiller != null) {
            zoneBlocks[1] = nativeSurfaceFiller;
        }

        this.topBlock = zoneBlocks[0];
        this.fillerBlock = zoneBlocks[1];

        // Call the parent implementation which uses topBlock and fillerBlock
        this.genBiomeTerrain(world, random, blocks, meta, x, z, noise);

        // Restore original blocks (important for biome instance reuse)
        this.topBlock = originalTop;
        this.fillerBlock = originalFiller;
    }

    /**
     * Returns [topBlock, fillerBlock] for the given zone type at a specific position.
     * For pure zones, returns uniform surface.
     * For hybrid zones, uses fine-scale mix noise to choose primary or secondary surface.
     */
    private static Block[] getBlocksForPosition(ZoneType zone, long worldSeed, int x, int z) {
        if (zone.isHybrid()) {
            double mixValue = ZoneResolver.sampleMixNoise(worldSeed, x, z);
            double mixRate = zone.secondaryMixRate();
            if (mixValue < mixRate) {
                // Secondary (exotic) surface — 30-40% of blocks
                return getBlocksForZone(zone.pureVariant());
            } else {
                // Primary (tung) surface — 60-70% of blocks
                return new Block[]{ cachedTungGrass, cachedTungDirt };
            }
        }
        return getBlocksForZone(zone);
    }

    /**
     * Returns [topBlock, fillerBlock] for the given pure zone type.
     */
    private static Block[] getBlocksForZone(ZoneType zone) {
        switch (zone) {
            case NETHER:
                return new Block[]{ cachedNetherrack, cachedSoulSand };
            case GLASS:
                return new Block[]{ cachedGlass, cachedIce };
            case CRYSTAL:
                return new Block[]{ cachedQuartzBlock, cachedQuartzFiller };
            case MUSHROOM:
                return new Block[]{ cachedMycelium, cachedDirt };
            case TUNG:
            case PURPLE:
            case WHITE:
            case YELLOW:
            default:
                return new Block[]{ cachedTungGrass, cachedTungDirt };
        }
    }

    /**
     * Lazily resolves and caches zone block references.
     * Must be called after block registration is complete (during world gen, not init).
     */
    private static Block resolveBlock(String id) {
        if (id == null) return null;
        return Block.getBlockFromName(id);
    }

    private static void ensureZoneBlocksCached() {
        if (zoneBlocksCached) return;

        cachedNetherrack = Blocks.netherrack;
        cachedSoulSand = Blocks.soul_sand;
        cachedGlass = Blocks.glass;
        cachedQuartzBlock = Blocks.quartz_block;
        cachedQuartzFiller = Blocks.quartz_block;
        cachedMycelium = Blocks.mycelium;
        cachedDirt = Blocks.dirt;
        cachedIce = Blocks.ice;
        cachedPackedIce = Blocks.packed_ice;
        cachedGlowstone = Blocks.glowstone;

        // Mod blocks: try ModBlocks registry first, fall back to vanilla dirt/grass
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        Block tungDirt = ModBlocks.get("bicbiome:tung_dirt");
        cachedTungGrass = tungGrass != null ? tungGrass : Blocks.grass;
        cachedTungDirt = tungDirt != null ? tungDirt : Blocks.dirt;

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
        if (cpw.mods.fml.common.FMLCommonHandler.instance().getEffectiveSide() != Side.CLIENT) {
            return definition.skyColor();
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            return definition.skyColor();
        }
        int x = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posX);
        int z = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posZ);
        ZoneType zone = resolveZone(mc.theWorld, mc.theWorld.getSeed(), x, z, definition.type());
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
    @SideOnly(Side.CLIENT)
    public int getBiomeGrassColor(int x, int y, int z) {
        World world = net.minecraft.client.Minecraft.getMinecraft().theWorld;
        if (world == null) return 0x99FFFF;

        ZoneType zone = resolveZone(world, world.getSeed(), x, z, definition.type());

        if (definition.colorScheme() == ColorScheme.CHROMATIC && zone == ZoneType.TUNG) {
            return CHROMATIC_PROVIDER.getGrassColor(world.getSeed(), x, z);
        }

        int baseColor = getColorForZone(zone, definition);
        return applyBrightnessJitter(baseColor, x, z);
    }

    /**
     * Returns foliage color derived from the zone type at this position.
     * Slightly darker than grass color for visual depth.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBiomeFoliageColor(int x, int y, int z) {
        World world = net.minecraft.client.Minecraft.getMinecraft().theWorld;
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
        switch (zone) {
            case TUNG:
                ColorScheme scheme = def.colorScheme();
                if (scheme != null && !scheme.isDynamic() && scheme.baseColor() != -1) {
                    return scheme.baseColor();
                }
                return 0x99FFFF;
            case NETHER:
            case NETHER_HYBRID:   return 0xFF4400;
            case GLASS:
            case GLASS_HYBRID:    return 0xCCFFFF;
            case PURPLE:          return 0xAA00FF;
            case WHITE:           return 0xEEEEFF;
            case YELLOW:          return 0xFFFF00;
            case CRYSTAL:
            case CRYSTAL_HYBRID:  return 0xDDFFFF;
            case MUSHROOM:
            case MUSHROOM_HYBRID: return 0x8844AA;
            default:              return 0x99FFFF;
        }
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

    /**
     * Blend two RGB colors by a factor t (0.0 = all c1, 1.0 = all c2).
     */
    private static int blendColors(int c1, int c2, double t) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (r << 16) | (g << 8) | b;
    }

    // =========================================================================
    // Tree variant selection based on zone type
    // =========================================================================

    /** Tree definitions indexed by tree family name. */
    private static TreeDefinition getTreeDefForFamily(String family) {
        if ("nether".equals(family)) return TreeDefinitions.NETHER_NORMAL;
        if ("glass".equals(family))  return TreeDefinitions.GLASS_NORMAL;
        if ("purple".equals(family)) return TreeDefinitions.PURPLE_NORMAL;
        if ("white".equals(family))  return TreeDefinitions.WHITE_NORMAL;
        if ("yellow".equals(family)) return TreeDefinitions.YELLOW_NORMAL;
        return TreeDefinitions.TUNG_NORMAL; // "tung" or default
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
        if (stripped.startsWith("tung_"))   return "tung";
        return null;
    }

    /**
     * Returns the base tree definition appropriate for this biome's archetype.
     * This controls tree SHAPE and SIZE independent of color — swamps get short
     * vine-draped trees, mountains get stunted alpine trees, jungles get tall trees, etc.
     */
    private TreeDefinition getArchetypeBaseTree() {
        BiomeType archetype = definition.type();
        switch (archetype) {
            case SWAMP:
                return TreeDefinitions.TUNG_SWAMP;
            case MOUNTAIN:
            case DESERT_MOUNTAIN:
            case HILLS:
                return TreeDefinitions.TUNG_ALPINE;
            case JUNGLE:
            case MEGA_JUNGLE:
            case ALL_TREES:
                return TreeDefinitions.TUNG_JUNGLE;
            case SAVANNA:
            case WASTELAND:
            case DEATH:
                return TreeDefinitions.TUNG_SPARSE;
            case MEADOW:
                return TreeDefinitions.TUNG_SPARSE;
            case GEOMETRIC_PILLAR:
                return TreeDefinitions.TUNG_PILLAR;
            case GEOMETRIC_TRIANGLE:
                return TreeDefinitions.TUNG_TRIANGLE;
            case GRASSLAND:
            case FOREST:
            case RAINFOREST:
            case ISLAND:
            case GLACIER:
            case WINTER:
            default:
                return TreeDefinitions.TUNG_NORMAL;
        }
    }

    /**
     * Returns the tree definition appropriate for a given world position,
     * based on the zone type at that position AND the biome's archetype.
     *
     * Zone type controls tree COLOR (nether, glass, purple, etc.).
     * Archetype controls tree SHAPE (swamp=short+vines, mountain=stunted, jungle=tall+vines).
     *
     * - Pure exotic zones with own surface (NETHER, GLASS): 100% exotic tree family
     * - Hybrid zones: 70% archetype-shaped trees, 30% exotic tree family
     * - Pure cosmetic zones (PURPLE, WHITE, YELLOW): archetype-appropriate SHAPE
     *   combined with zone's color (log/leaf blocks)
     * - Pure tung zones: archetype-appropriate shape with tung blocks
     */
    private TreeDefinition getTreeDefinitionForPosition(World world, long worldSeed, int x, int z, Random random) {
        BiomeType archetype = definition.type();
        ZoneType zone = resolveZone(world, worldSeed, x, z, archetype);

        if (zone.isHybrid()) {
            // Hybrid zones: 70% archetype-shaped trees, 30% exotic trees
            String exoticFamily = zone.exoticTreeFamily();
            if (exoticFamily != null && random.nextInt(10) < 3) {
                return getTreeDefForFamily(exoticFamily);
            }
            return getArchetypeBaseTree();
        }

        String family = zone.treeFamily();

        // Pure exotic zones with own surface (NETHER, GLASS, CRYSTAL, MUSHROOM):
        // use the zone's tree family directly — these zones have fundamentally different
        // surface blocks and aesthetics, so the zone's tree shape is appropriate.
        if (zone == ZoneType.NETHER || zone == ZoneType.GLASS
                || zone == ZoneType.CRYSTAL || zone == ZoneType.MUSHROOM) {
            return getTreeDefForFamily(family);
        }

        // Pure cosmetic zones (PURPLE, WHITE, YELLOW): use the archetype's SHAPE
        // (jungle=tall+vines, swamp=short+vines, alpine=stunted, etc.) but with
        // the zone's colored log/leaf blocks. This preserves the biome's characteristic
        // tree silhouette while changing the color to match the zone.
        if (!"tung".equals(family)) {
            TreeDefinition baseShape = getArchetypeBaseTree();
            TreeDefinition colorSource = getTreeDefForFamily(family);
            return combineShapeAndColor(baseShape, colorSource);
        }

        // Pure tung zone: use the definition's tree color preference if set,
        // combined with the archetype's shape. Biomes like Forest (WHITE) and
        // Wasteland (YELLOW) have their own tree color in the original V7.0 source
        // — the treeGeneratorId captures this.
        String defFamily = getDefinitionTreeFamily();
        if (defFamily != null && !"tung".equals(defFamily)) {
            TreeDefinition baseShape = getArchetypeBaseTree();
            TreeDefinition colorSource = getTreeDefForFamily(defFamily);
            return combineShapeAndColor(baseShape, colorSource);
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
            shape.branchChance()       // branch chance from SHAPE source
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
    @Override
    public void decorate(World world, Random random, int chunkX, int chunkZ) {
        long worldSeed = world.getSeed();
        BiomeType archetype = definition.type();

        // --- Zone-specific decoration rates ---
        // Look up the zone at the chunk center to find zone-specific vegetation density.
        // The original V7.0 had different rates per color variant (e.g., Nether Jungle was
        // sparse, Tung Jungle was lush). Save the archetype's rates, override with the
        // zone-specific values, let vanilla/Forge decorate, then restore.
        int savedTrees     = this.theBiomeDecorator.treesPerChunk;
        int savedGrass     = this.theBiomeDecorator.grassPerChunk;
        int savedFlowers   = this.theBiomeDecorator.flowersPerChunk;
        int savedDeadBush  = this.theBiomeDecorator.deadBushPerChunk;
        int savedMushrooms = this.theBiomeDecorator.mushroomsPerChunk;
        int savedReeds     = this.theBiomeDecorator.reedsPerChunk;
        int savedClay      = this.theBiomeDecorator.clayPerChunk;
        int savedWaterLily = this.theBiomeDecorator.waterlilyPerChunk;
        int savedCacti     = this.theBiomeDecorator.cactiPerChunk;

        if (zoneVariationEnabled) {
            ZoneType chunkZone = resolveZone(world, worldSeed, chunkX + 8, chunkZ + 8, archetype);
            BiomeDefinition zoneDef = BiomeDefinitions.forZone(archetype, chunkZone);
            if (zoneDef != null && zoneDef != definition) {
                this.theBiomeDecorator.grassPerChunk     = zoneDef.grassPerChunk();
                this.theBiomeDecorator.flowersPerChunk   = zoneDef.flowersPerChunk();
                this.theBiomeDecorator.deadBushPerChunk  = zoneDef.deadBushPerChunk();
                this.theBiomeDecorator.mushroomsPerChunk = zoneDef.mushroomsPerChunk();
                this.theBiomeDecorator.reedsPerChunk     = zoneDef.reedsPerChunk();
                this.theBiomeDecorator.clayPerChunk      = zoneDef.clayPerChunk();
                this.theBiomeDecorator.waterlilyPerChunk = zoneDef.waterLilyPerChunk();
                this.theBiomeDecorator.cactiPerChunk     = zoneDef.cactiPerChunk();
            }
        }

        // Suppress vanilla tree generation — we handle it ourselves below
        this.theBiomeDecorator.treesPerChunk = 0;
        super.decorate(world, random, chunkX, chunkZ);

        // Restore all decorator fields
        this.theBiomeDecorator.treesPerChunk     = savedTrees;
        this.theBiomeDecorator.grassPerChunk     = savedGrass;
        this.theBiomeDecorator.flowersPerChunk   = savedFlowers;
        this.theBiomeDecorator.deadBushPerChunk  = savedDeadBush;
        this.theBiomeDecorator.mushroomsPerChunk = savedMushrooms;
        this.theBiomeDecorator.reedsPerChunk     = savedReeds;
        this.theBiomeDecorator.clayPerChunk      = savedClay;
        this.theBiomeDecorator.waterlilyPerChunk = savedWaterLily;
        this.theBiomeDecorator.cactiPerChunk     = savedCacti;

        // --- Tree generation with zone-aware variant selection ---
        if (savedTrees > 0) {
            boolean doGen = TerrainGen.decorate(world, random, chunkX, chunkZ, TREE);
            if (doGen) {
                for (int i = 0; i < savedTrees; i++) {
                    int x = chunkX + random.nextInt(16) + 8;
                    int z = chunkZ + random.nextInt(16) + 8;
                    int y = world.getHeightValue(x, z);

                    // Select tree based on the zone at this position + archetype shape
                    TreeDefinition treeDef = getTreeDefinitionForPosition(world, worldSeed, x, z, random);

                    // Archetype-based huge tree chance:
                    // Jungle/mega_jungle: 1 in 5 trees is huge
                    // Forest/rainforest: 1 in 15 trees is huge
                    // Other archetypes: no huge trees
                    int hugeChance = getHugeTreeChance(archetype);
                    if (hugeChance > 0 && random.nextInt(hugeChance) == 0) {
                        TreeDefinition hugeDef = getHugeVariant(treeDef);
                        if (hugeDef != null) {
                            treeDef = hugeDef;
                        }
                    }

                    WorldGenAbstractTree generator = new ParameterizedTreeGenerator(treeDef);
                    generator.generate(world, random, x, y, z);
                }
            }
        }

        // --- Zone-specific decoration ---
        if (zoneVariationEnabled) {
            generateZoneFire(world, random, chunkX, chunkZ, worldSeed, archetype);
            generateCrystalDecoration(world, random, chunkX, chunkZ, worldSeed, archetype);
            generateMushroomDecoration(world, random, chunkX, chunkZ, worldSeed, archetype);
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

            int y = world.getHeightValue(x, z);

            // Verify the block below is netherrack
            Block blockBelow = world.getBlock(x, y - 1, z);
            if (blockBelow == Blocks.netherrack) {
                Block blockAt = world.getBlock(x, y, z);
                if (blockAt == Blocks.air) {
                    world.setBlock(x, y, z, Blocks.fire, 0, 2);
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

            int y = world.getHeightValue(x, z);

            Block blockAt = world.getBlock(x, y, z);
            if (blockAt == Blocks.air) {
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
                world.setBlock(x, y, z, decoration, 0, 2);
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
        WorldGenBigMushroom bigMushroomGen = new WorldGenBigMushroom();
        for (int attempt = 0; attempt < giantAttempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZone(world, worldSeed, x, z, archetype);
            if (posZone != ZoneType.MUSHROOM && posZone != ZoneType.MUSHROOM_HYBRID) {
                continue;
            }

            int y = world.getHeightValue(x, z);
            bigMushroomGen.generate(world, random, x, y, z);
        }

        // Scatter small mushroom blocks on the surface
        for (int attempt = 0; attempt < scatterAttempts; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            ZoneType posZone = resolveZone(world, worldSeed, x, z, archetype);
            if (posZone != ZoneType.MUSHROOM && posZone != ZoneType.MUSHROOM_HYBRID) {
                continue;
            }

            int y = world.getHeightValue(x, z);
            Block blockAt = world.getBlock(x, y, z);
            if (blockAt == Blocks.air) {
                // 50/50 red or brown mushroom
                Block mushroom = random.nextBoolean() ? Blocks.red_mushroom : Blocks.brown_mushroom;
                world.setBlock(x, y, z, mushroom, 0, 2);
            }
        }
    }

    /**
     * Returns the 1-in-N chance for a huge tree variant based on archetype.
     * Returns 0 to disable huge trees entirely for that archetype.
     */
    private static int getHugeTreeChance(BiomeType archetype) {
        switch (archetype) {
            case JUNGLE:
            case MEGA_JUNGLE:
            case ALL_TREES:
                return 5;   // 1 in 5 trees is huge
            case FOREST:
            case RAINFOREST:
                return 15;  // 1 in 15 trees is huge
            case SWAMP:
            case MOUNTAIN:
            case DESERT_MOUNTAIN:
            case HILLS:
            case GRASSLAND:
            case MEADOW:
            case SAVANNA:
            case WASTELAND:
            case DEATH:
            case ISLAND:
            case GLACIER:
            case WINTER:
            default:
                return 0;   // no huge trees
        }
    }

    /**
     * Given a NORMAL-shape tree definition, returns the HUGE variant of the same color.
     * Returns null if no huge variant exists or if the tree shape should not be scaled up
     * (swamp, alpine, sparse trees stay small regardless of archetype).
     *
     * Uses the log block ID to determine color, so this works correctly for both
     * direct tree definitions AND combined shape+color definitions created by
     * combineShapeAndColor().
     */
    private static TreeDefinition getHugeVariant(TreeDefinition normalDef) {
        // Archetype-specific shapes that should never be huge (regardless of color)
        if (normalDef == TreeDefinitions.TUNG_SWAMP)    return null;
        if (normalDef == TreeDefinitions.TUNG_ALPINE)   return null;
        if (normalDef == TreeDefinitions.TUNG_SPARSE)   return null;

        // Look up the huge variant by log block ID (determines the color family).
        // This handles both direct constants (YELLOW_NORMAL) and combined definitions
        // (combineShapeAndColor(TUNG_JUNGLE, YELLOW_NORMAL)) which share the same logBlockId.
        String logId = normalDef.logBlockId();
        return getHugeVariantByLogId(logId);
    }

    /**
     * Returns the HUGE tree variant for a given log block ID, or null if none exists.
     */
    private static TreeDefinition getHugeVariantByLogId(String logBlockId) {
        if ("bicbiome:tung_log".equals(logBlockId))   return TreeDefinitions.TUNG_HUGE;
        if ("bicbiome:nether_log".equals(logBlockId)) return TreeDefinitions.NETHER_HUGE;
        if ("bicbiome:glass_log".equals(logBlockId))  return TreeDefinitions.GLASS_HUGE;
        if ("bicbiome:purple_log".equals(logBlockId)) return TreeDefinitions.PURPLE_HUGE;
        if ("bicbiome:white_log".equals(logBlockId))  return TreeDefinitions.WHITE_HUGE;
        if ("bicbiome:yellow_log".equals(logBlockId)) return TreeDefinitions.YELLOW_HUGE;
        return null;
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

        // Already-specialized biomes: don't vary them further
        if (scheme == ColorScheme.NETHER || scheme == ColorScheme.DEAD) {
            return false;
        }

        // CHROMATIC biomes are the prime candidates
        if (scheme == ColorScheme.CHROMATIC) {
            return true;
        }

        // Standard Tung-family biomes: enable zones for the rich sub-biome experience
        if (scheme == ColorScheme.TUNG) {
            return true;
        }

        // Other single-color biomes: enable to get surface variation
        return true;
    }

    /**
     * Checks if the definition's monster spawn list already includes nether mob types.
     */
    private static boolean hasNetherMobsInDefinition(BiomeDefinition def) {
        if (def.monsterSpawns() == null) return false;
        for (BiomeDefinition.SpawnEntry entry : def.monsterSpawns()) {
            String id = entry.entityId();
            if ("minecraft:zombie_pigman".equals(id) || "minecraft:ghast".equals(id)
                || "minecraft:blaze".equals(id) || "minecraft:magma_cube".equals(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Resolves an entity class from its string identifier.
     * Handles both vanilla (minecraft:*) and mod (bicbiome:*) entities.
     */
    @SuppressWarnings("unchecked")
    private static Class resolveEntityClass(String entityId) {
        if (entityId == null) return null;

        // Vanilla entities
        if ("minecraft:zombie_pigman".equals(entityId)) return EntityPigZombie.class;
        if ("minecraft:ghast".equals(entityId))         return EntityGhast.class;
        if ("minecraft:blaze".equals(entityId))         return EntityBlaze.class;
        if ("minecraft:magma_cube".equals(entityId))    return EntityMagmaCube.class;
        // Mod entities
        if ("bicbiome:tung_monster".equals(entityId))     return EntityTungMonster.class;
        if ("bicbiome:tung_soul_eater".equals(entityId))  return EntityTungSoulEater.class;
        if ("bicbiome:wonderer".equals(entityId))          return EntityWonderer.class;
        if ("bicbiome:ninja".equals(entityId))             return EntityNinja.class;
        if ("bicbiome:tung_boss".equals(entityId))         return EntityTungBoss.class;
        return null;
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
