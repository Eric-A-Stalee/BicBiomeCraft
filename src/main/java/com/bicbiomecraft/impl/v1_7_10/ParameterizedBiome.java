package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.TerrainProfile;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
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
 * mob spawns, fire generation, trees, and colors — all driven by the same noise function
 * for coherence. The noise maps positions to a palette index (0-9), and that index
 * determines the "zone type" (Tung, Nether, Glass, Purple, White, Yellow, Crystal, Mushroom).
 *
 * Color variation is handled at RENDER TIME:
 * - Biomes with ColorScheme.CHROMATIC use ChromaticColorProvider for position-based
 *   noise-driven color that varies smoothly across the landscape.
 * - All other biomes also use ChromaticColorProvider, fulfilling the design goal
 *   of having color variation come from the render system rather than from
 *   separate biome registrations per color.
 *
 * This replaces the old system of registering 54+ separate BiomeGen classes
 * (BiomeGenBlueGrass, BiomeGenYellowJungle, etc.) just for color differences.
 */
public class ParameterizedBiome extends BiomeGenBase {

    private final BiomeDefinition definition;
    private final TerrainProfile profile;

    /** Whether this biome uses position-based zone variation for surface/spawns/fire. */
    private final boolean zoneVariationEnabled;

    /** Shared chromatic color provider instance for position-based color variation. */
    private static final ChromaticColorProvider CHROMATIC_COLORS = new ChromaticColorProvider();

    // =========================================================================
    // Cached zone block references (resolved lazily on first use)
    // =========================================================================

    private static Block cachedNetherrack;
    private static Block cachedSoulSand;
    private static Block cachedGlass;
    private static Block cachedBookshelf;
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
        // add them so they can spawn in NETHER zones (filtered by SubBiomeSpawnHandler)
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

        // Add mooshrooms for MUSHROOM zones (filtered by SubBiomeSpawnHandler at spawn time).
        // High weight ensures they dominate creature spawns in mushroom zones.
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
     * In 1.7.10, genTerrainBlocks() is the overridable entry point called during chunk
     * generation for each column. It normally delegates to the final genBiomeTerrain().
     * We temporarily swap topBlock and fillerBlock to the zone-appropriate blocks before
     * calling the parent implementation.
     *
     * @param world  the world (provides seed)
     * @param random random for noise variation in terrain depth
     * @param blocks the block array being populated
     * @param meta   the metadata array being populated
     * @param x      absolute world X coordinate for this column
     * @param z      absolute world Z coordinate for this column
     * @param noise  the stone noise value for this column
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

        // Determine which zone this column falls in
        ZoneType zone = ZoneResolver.getZone(world.getSeed(), x, z);

        // Save original surface blocks
        Block originalTop = this.topBlock;
        Block originalFiller = this.fillerBlock;

        // Swap to zone-specific surface blocks
        Block[] zoneBlocks = getBlocksForZone(zone);
        this.topBlock = zoneBlocks[0];
        this.fillerBlock = zoneBlocks[1];

        // Call the parent implementation which uses topBlock and fillerBlock
        this.genBiomeTerrain(world, random, blocks, meta, x, z, noise);

        // Restore original blocks (important for biome instance reuse)
        this.topBlock = originalTop;
        this.fillerBlock = originalFiller;
    }

    /**
     * Returns [topBlock, fillerBlock] for the given zone type.
     */
    private static Block[] getBlocksForZone(ZoneType zone) {
        switch (zone) {
            case NETHER:
                return new Block[]{ cachedNetherrack, cachedSoulSand };
            case GLASS:
                return new Block[]{ cachedGlass, cachedBookshelf };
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
    private static void ensureZoneBlocksCached() {
        if (zoneBlocksCached) return;

        cachedNetherrack = Blocks.netherrack;
        cachedSoulSand = Blocks.soul_sand;
        cachedGlass = Blocks.glass;
        cachedBookshelf = Blocks.bookshelf;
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

    // =========================================================================
    // Zone-driven decoration (fire generation)
    // =========================================================================

    /**
     * Returns the sky color for this biome.
     * Overrides the default temperature-based calculation with a fixed definition color.
     */
    @Override
    public int getSkyColorByTemp(float temp) {
        return definition.skyColor();
    }

    /**
     * Returns grass color based on world position using the chromatic color provider.
     * This replaces the need for separate biome registrations per color variant
     * (BlueGrass, GreenGrass, YellowGrass, etc.).
     *
     * For biomes with a fixed ColorScheme (non-CHROMATIC), we blend between
     * the scheme's base color and the chromatic noise for subtle variation.
     * For CHROMATIC biomes, full rainbow noise variation is used.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBiomeGrassColor(int x, int y, int z) {
        ColorScheme scheme = definition.colorScheme();
        if (scheme == null || scheme == ColorScheme.CHROMATIC) {
            // Full chromatic — position-based color from noise
            return CHROMATIC_COLORS.getGrassColor(0L, x, z);
        }
        // Blend: 70% scheme base color + 30% chromatic noise for subtle variation
        int baseColor = scheme.baseColor();
        int noiseColor = CHROMATIC_COLORS.getGrassColor(0L, x, z);
        return blendColors(baseColor, noiseColor, 0.3);
    }

    /**
     * Returns foliage color based on world position using the chromatic color provider.
     * Same approach as grass color but with offset noise for variety.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBiomeFoliageColor(int x, int y, int z) {
        ColorScheme scheme = definition.colorScheme();
        if (scheme == null || scheme == ColorScheme.CHROMATIC) {
            return CHROMATIC_COLORS.getFoliageColor(0L, x, z);
        }
        int baseColor = scheme.baseColor();
        int noiseColor = CHROMATIC_COLORS.getFoliageColor(0L, x, z);
        return blendColors(baseColor, noiseColor, 0.3);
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
    // Tree variant selection based on position noise
    // =========================================================================

    /**
     * Normal-shape tree definitions indexed by color family.
     * The mapping from palette index to tree color creates visual coherence:
     * areas with blue-ish grass get White/Glass trees, warm zones get Nether trees, etc.
     */
    private static final TreeDefinition[] TREE_COLOR_VARIANTS = {
        TreeDefinitions.GLASS_NORMAL,    // 0: Blue (0x0000FF)     -> Glass tree (cold/icy feel)
        TreeDefinitions.TUNG_NORMAL,     // 1: Green (0x00FF00)    -> Tung tree (natural green)
        TreeDefinitions.NETHER_NORMAL,   // 2: Red (0xFF0000)      -> Nether tree (hot/hellish)
        TreeDefinitions.YELLOW_NORMAL,   // 3: Yellow (0xFFFF00)   -> Yellow tree
        TreeDefinitions.NETHER_NORMAL,   // 4: Orange (0xFF8800)   -> Nether tree (warm)
        TreeDefinitions.PURPLE_NORMAL,   // 5: Purple (0xAA00FF)   -> Purple tree
        TreeDefinitions.TUNG_NORMAL,     // 6: Lime (0x66CC00)     -> Tung tree (green family)
        TreeDefinitions.NETHER_NORMAL,   // 7: DeepOrange (0xFF6600) -> Nether tree
        TreeDefinitions.PURPLE_NORMAL,   // 8: Violet (0xCC33FF)   -> Purple tree
        TreeDefinitions.NETHER_NORMAL    // 9: BrownRed (0x993300) -> Nether tree
    };

    /**
     * Returns the tree definition appropriate for a given world position,
     * based on the same chromatic noise function used for grass color.
     * This ensures trees visually match their surrounding grass color zone.
     */
    private static TreeDefinition getTreeDefinitionForPosition(long worldSeed, int x, int z) {
        int paletteIndex = CHROMATIC_COLORS.getPaletteIndex(worldSeed, x, z);
        return TREE_COLOR_VARIANTS[paletteIndex % TREE_COLOR_VARIANTS.length];
    }

    /**
     * Override decorate to handle tree placement with position-aware color selection,
     * plus zone-specific fire generation.
     *
     * In vanilla 1.7.10, BiomeDecorator handles tree placement by calling
     * func_150567_a(Random) which only receives a Random — no position context.
     * We bypass that by handling tree generation directly in decorate(), where
     * we have access to chunk coordinates and can sample noise at each tree's
     * actual XZ position to select the matching color variant.
     *
     * After tree placement, NETHER zone positions within the chunk get fire scattered
     * on their netherrack surface (matching the original BiomeGenTungDeath behavior).
     */
    @Override
    public void decorate(World world, Random random, int chunkX, int chunkZ) {
        int savedTreesPerChunk = this.theBiomeDecorator.treesPerChunk;

        // Suppress vanilla tree generation — we handle it ourselves below
        this.theBiomeDecorator.treesPerChunk = 0;
        super.decorate(world, random, chunkX, chunkZ);
        this.theBiomeDecorator.treesPerChunk = savedTreesPerChunk;

        long worldSeed = world.getSeed();

        // --- Tree generation with position-aware color variant selection ---
        if (savedTreesPerChunk > 0) {
            boolean doGen = TerrainGen.decorate(world, random, chunkX, chunkZ, TREE);
            if (doGen) {
                for (int i = 0; i < savedTreesPerChunk; i++) {
                    int x = chunkX + random.nextInt(16) + 8;
                    int z = chunkZ + random.nextInt(16) + 8;
                    int y = world.getHeightValue(x, z);

                    // Sample the chromatic noise at this tree's position to determine color
                    TreeDefinition treeDef = getTreeDefinitionForPosition(worldSeed, x, z);

                    // Small chance of a big tree variant (matching vanilla's worldGeneratorBigTree logic)
                    if (random.nextInt(10) == 0) {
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

        // --- Fire generation in NETHER zones ---
        if (zoneVariationEnabled) {
            generateZoneFire(world, random, chunkX, chunkZ, worldSeed);
        }

        // --- Crystal zone decoration: scatter ice, packed ice, and glowstone ---
        if (zoneVariationEnabled) {
            generateCrystalDecoration(world, random, chunkX, chunkZ, worldSeed);
        }

        // --- Mushroom zone decoration: giant mushrooms and scattered mushroom blocks ---
        if (zoneVariationEnabled) {
            generateMushroomDecoration(world, random, chunkX, chunkZ, worldSeed);
        }
    }

    /**
     * Generates fire blocks in NETHER zone areas within this chunk.
     * Mirrors the original BiomeGenTungDeath fire generation:
     * 64 attempts to place fire on netherrack surfaces.
     *
     * Only places fire where the surface block IS netherrack (placed by genTerrainBlocks),
     * ensuring fire only appears in visual NETHER zones.
     */
    private void generateZoneFire(World world, Random random, int chunkX, int chunkZ, long worldSeed) {
        // Check if any part of this chunk could be a NETHER zone
        // Quick check: sample the center and corners
        boolean hasNetherZone = false;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8},
            {chunkX, chunkZ},
            {chunkX + 15, chunkZ},
            {chunkX, chunkZ + 15},
            {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            if (ZoneResolver.getZone(worldSeed, point[0], point[1]) == ZoneType.NETHER) {
                hasNetherZone = true;
                break;
            }
        }

        if (!hasNetherZone) {
            return;
        }

        // 64 attempts to place fire, matching BiomeGenTungDeath behavior
        for (int attempt = 0; attempt < 64; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            // Only place fire in actual NETHER zone positions
            if (ZoneResolver.getZone(worldSeed, x, z) != ZoneType.NETHER) {
                continue;
            }

            int y = world.getHeightValue(x, z);

            // Verify the block below is netherrack (our genTerrainBlocks placed it)
            Block blockBelow = world.getBlock(x, y - 1, z);
            if (blockBelow == Blocks.netherrack) {
                // Place fire on top of netherrack if the spot is air
                Block blockAt = world.getBlock(x, y, z);
                if (blockAt == Blocks.air) {
                    world.setBlock(x, y, z, Blocks.fire, 0, 2);
                }
            }
        }
    }

    /**
     * Generates crystalline decoration in CRYSTAL zone areas within this chunk.
     * Scatters ice, packed_ice, and glowstone on the surface for a sparkling crystalline feel.
     * 48 attempts to place decorative blocks.
     */
    private void generateCrystalDecoration(World world, Random random, int chunkX, int chunkZ, long worldSeed) {
        // Quick check: sample center and corners for CRYSTAL zone presence
        boolean hasCrystalZone = false;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8},
            {chunkX, chunkZ},
            {chunkX + 15, chunkZ},
            {chunkX, chunkZ + 15},
            {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            if (ZoneResolver.getZone(worldSeed, point[0], point[1]) == ZoneType.CRYSTAL) {
                hasCrystalZone = true;
                break;
            }
        }

        if (!hasCrystalZone) {
            return;
        }

        ensureZoneBlocksCached();

        // 48 attempts to scatter crystal decoration
        for (int attempt = 0; attempt < 48; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            // Only place in actual CRYSTAL zone positions
            if (ZoneResolver.getZone(worldSeed, x, z) != ZoneType.CRYSTAL) {
                continue;
            }

            int y = world.getHeightValue(x, z);

            // Place on top of the surface if the spot is air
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
     * Generates mushroom decoration in MUSHROOM zone areas within this chunk.
     * Places giant mushrooms (WorldGenBigMushroom) and scatters red/brown mushroom blocks.
     */
    private void generateMushroomDecoration(World world, Random random, int chunkX, int chunkZ, long worldSeed) {
        // Quick check: sample center and corners for MUSHROOM zone presence
        boolean hasMushroomZone = false;
        int[][] samplePoints = {
            {chunkX + 8, chunkZ + 8},
            {chunkX, chunkZ},
            {chunkX + 15, chunkZ},
            {chunkX, chunkZ + 15},
            {chunkX + 15, chunkZ + 15}
        };

        for (int[] point : samplePoints) {
            if (ZoneResolver.getZone(worldSeed, point[0], point[1]) == ZoneType.MUSHROOM) {
                hasMushroomZone = true;
                break;
            }
        }

        if (!hasMushroomZone) {
            return;
        }

        // Giant mushroom generation: 3 attempts per chunk (like vanilla mushroom island)
        WorldGenBigMushroom bigMushroomGen = new WorldGenBigMushroom();
        for (int attempt = 0; attempt < 3; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            if (ZoneResolver.getZone(worldSeed, x, z) != ZoneType.MUSHROOM) {
                continue;
            }

            int y = world.getHeightValue(x, z);
            bigMushroomGen.generate(world, random, x, y, z);
        }

        // Scatter small mushroom blocks on the surface: 32 attempts
        for (int attempt = 0; attempt < 32; attempt++) {
            int x = chunkX + random.nextInt(16) + 8;
            int z = chunkZ + random.nextInt(16) + 8;

            if (ZoneResolver.getZone(worldSeed, x, z) != ZoneType.MUSHROOM) {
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
     * Given a NORMAL-shape tree definition, returns the HUGE variant of the same color.
     * Returns null if no huge variant exists.
     */
    private static TreeDefinition getHugeVariant(TreeDefinition normalDef) {
        if (normalDef == TreeDefinitions.TUNG_NORMAL)   return TreeDefinitions.TUNG_HUGE;
        if (normalDef == TreeDefinitions.NETHER_NORMAL) return TreeDefinitions.NETHER_HUGE;
        if (normalDef == TreeDefinitions.GLASS_NORMAL)  return TreeDefinitions.GLASS_HUGE;
        if (normalDef == TreeDefinitions.PURPLE_NORMAL) return TreeDefinitions.PURPLE_HUGE;
        if (normalDef == TreeDefinitions.WHITE_NORMAL)  return TreeDefinitions.WHITE_HUGE;
        if (normalDef == TreeDefinitions.YELLOW_NORMAL) return TreeDefinitions.YELLOW_HUGE;
        return null;
    }

    // =========================================================================
    // Zone variation control
    // =========================================================================

    /**
     * Determines whether a biome definition should use position-based zone variation.
     *
     * Zone variation is enabled for biomes that:
     * - Use CHROMATIC color scheme (all colors vary by position already)
     * - Use TUNG color scheme (the "standard" biome that benefits most from zones)
     *
     * Zone variation is DISABLED for biomes that:
     * - Already have a fixed non-standard surface (e.g., TUNG_DEATH with netherrack)
     * - Have GLASS/NETHER color scheme (they're already "in" a specific zone)
     * - Are geometric types (pillar/triangle) which have their own fixed aesthetic
     */
    private static boolean shouldEnableZoneVariation(BiomeDefinition def) {
        ColorScheme scheme = def.colorScheme();

        // Already-specialized biomes: don't vary them further
        if (scheme == ColorScheme.NETHER || scheme == ColorScheme.DEAD
            || scheme == ColorScheme.GLASS) {
            return false;
        }

        // Geometric biomes have fixed aesthetics
        if (def.type() == com.bicbiomecraft.data.BiomeType.GEOMETRIC_PILLAR
            || def.type() == com.bicbiomecraft.data.BiomeType.GEOMETRIC_TRIANGLE) {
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
        // Mod entities — resolved via ModEntities in a later pass
        if ("bicbiome:tung_monster".equals(entityId))     return EntityTungMonster.class;
        if ("bicbiome:tung_soul_eater".equals(entityId))  return EntityTungSoulEater.class;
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
