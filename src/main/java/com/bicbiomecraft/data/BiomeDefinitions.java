package com.bicbiomecraft.data;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * All 54 biome behaviors consolidated from the original V7.0 mod's individual BiomeGen classes
 * (41 active + 13 dead-code color variants completed in this rebuild).
 *
 * Original pattern: Each biome variant was a separate BiomeGen class — BiomeGenTung, BiomeGenTungDeath,
 * BiomeGenTungSForest, BiomeGenTungPillar, etc. Each class was registered at multiple height tiers
 * (surface, hills, shallow, elevated, deep, rolling, gentle) via the M/MM/MS/D/MD/MSD prefix system,
 * producing hundreds of unique biome registrations from ~41 behavioral templates.
 *
 * Consolidated here into parameterized BiomeDefinition records organized by behavioral archetype.
 * Cosmetic variation (color palette, tree type) is parameterized; terrain tiers are referenced by ID.
 *
 * Values extracted from: BiomeGen*.java (V7.0 decompile, xz.java base class)
 */
public final class BiomeDefinitions {

    private BiomeDefinitions() {}

    /** Count includes 13 dead-code color variants completed in this rebuild */
    public static final int ORIGINAL_CLASS_COUNT = 54;

    // =====================================================================================
    // Shared terrain profile ID sets
    // =====================================================================================

    private static final String[] ALL_7_PROFILES = {
        "surface", "hills", "shallow", "elevated", "deep", "rolling", "gentle"
    };

    private static final String[] FIRST_5_PROFILES = {
        "surface", "hills", "shallow", "elevated", "deep"
    };

    private static final String[] FIRST_2_PROFILES = {
        "surface", "hills"
    };

    // =====================================================================================
    // Shared spawn lists
    // =====================================================================================

    /** Standard Tung biome monster spawns — empty. Custom mobs are spawned during
     *  decoration via zone-gated per-chunk probability rolls, not via spawn lists. */
    private static final List<BiomeDefinition.SpawnEntry> TUNG_MONSTERS = Collections.<BiomeDefinition.SpawnEntry>emptyList();

    /** Nether/Death biome monster spawns — V7.0 BiomeGenTungDeath: pp=30, pt=30, pr=5, pj=30, TM=1, SE=1 */
    /** Nether/Death biome monster spawns — vanilla nether mobs only.
     *  TungMonster + SoulEater are spawned via zone-gated decoration, not spawn lists. */
    private static final List<BiomeDefinition.SpawnEntry> DEATH_MONSTERS = Collections.unmodifiableList(Arrays.asList(
        new BiomeDefinition.SpawnEntry("minecraft:zombie_pigman", 30, 4, 4),
        new BiomeDefinition.SpawnEntry("minecraft:ghast", 30, 4, 4),
        new BiomeDefinition.SpawnEntry("minecraft:magma_cube", 5, 4, 4),
        new BiomeDefinition.SpawnEntry("minecraft:blaze", 30, 4, 4)
    ));

    /** Standard creature spawns — empty. V7.0 BiomeGenTung clears K entirely.
     *  Wonderer(1,4,4) and Ninja(1,4,4) are GLOBAL monster spawns registered
     *  via ModLoader.addSpawn() in mod_tung.java line 458-459, not per-biome. */
    private static final List<BiomeDefinition.SpawnEntry> TUNG_CREATURES = Collections.<BiomeDefinition.SpawnEntry>emptyList();

    /** Forest creature spawns — V7.0 BTForest/SForest: wolf(5,4,4) */
    private static final List<BiomeDefinition.SpawnEntry> FOREST_CREATURES = Collections.unmodifiableList(Arrays.asList(
        new BiomeDefinition.SpawnEntry("minecraft:wolf", 5, 4, 4)
    ));

    /** Mountain creature spawns — V7.0 TMountain: wolf(8,4,4) */
    private static final List<BiomeDefinition.SpawnEntry> MOUNTAIN_CREATURES = Collections.unmodifiableList(Arrays.asList(
        new BiomeDefinition.SpawnEntry("minecraft:wolf", 8, 4, 4)
    ));

    /** Jungle creature spawns — chicken + ocelot (ocelot was in MONSTER list, moved here) */
    private static final List<BiomeDefinition.SpawnEntry> JUNGLE_CREATURES = Collections.unmodifiableList(Arrays.asList(
        new BiomeDefinition.SpawnEntry("minecraft:chicken", 10, 4, 4),
        new BiomeDefinition.SpawnEntry("minecraft:ocelot", 2, 1, 1)
    ));

    /** Empty spawn lists — used when biome clears a category */
    private static final List<BiomeDefinition.SpawnEntry> NO_SPAWNS = Collections.<BiomeDefinition.SpawnEntry>emptyList();


    // =====================================================================================
    //  GRASSLAND / OPEN LAND ARCHETYPES
    // =====================================================================================

    // --- TUNG_BASE ---
    // Consolidated from: BiomeGenTung (IDs 30-35 × 7 tiers = ~42 registrations)
    // The base Tung biome — the mod's signature terrain. Six climate variants (Desert/Forest/Hot/Cold/
    // DaFuck/base) differ only in temperature and rainfall; in our architecture these become climate
    // parameters applied to the same definition at registration time.
    // skyColor=0x99FFFF, surfaceA=tung_grass, surfaceB=tung_dirt, clears creature/waterCreature spawns
    public static final BiomeDefinition TUNG_BASE = new BiomeDefinition(
        "bicbiome:tung_base",
        "Tung Grasslands",
        new String[]{"BiomeGenTung", "BiomeGenTungDesert", "BiomeGenTungForest",
                      "BiomeGenTungHot", "BiomeGenTungCold", "BiomeGenTungDaFuck"},
        BiomeType.GRASSLAND,
        0x99FFFF,           // skyColor
        0.9f,               // temperature (V7.0 base=0.0 was coldest of 6 variants: Desert=2.0, Hot=2.0, Cold=0.1, DaFuck=2.0, Forest=0.7; 0.9 is representative for consolidated grassland)
        0.5f,               // rainfall (base variant from xz.java; Desert=0.0, Hot=0.0, Cold=0.5, DaFuck=1.0, Forest=0.8)
        false,              // enableSnow
        false,              // disableRain
        1,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        5,                  // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",  // surfaceBlockA
        "bicbiome:tung_dirt",   // surfaceBlockB
        null,                   // treeGeneratorId (default/vanilla)
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,         // creatureSpawns
        NO_SPAWNS,              // waterCreatureSpawns (cleared)
        ColorScheme.TUNG,
        0x99FFFF
    );

    // --- TUNG_MEADOW ---
    // Consolidated from: BiomeGenTungeadow (IDs 36 × 7 tiers)
    // Lush meadow with high flowers and grass, no trees. Deep green sky.
    public static final BiomeDefinition TUNG_MEADOW = new BiomeDefinition(
        "bicbiome:tung_meadow",
        "Tung Meadow",
        new String[]{"BiomeGenTungeadow"},
        BiomeType.MEADOW,
        0x006600,           // skyColor
        0.6f,               // temperature
        0.85f,              // rainfall
        false,              // enableSnow
        false,              // disableRain
        -1,                 // treesPerChunk (none)
        9,                  // flowersPerChunk
        12,                 // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.TUNG,
        0x006600
    );

    // --- TUNG_SLAND ---
    // Consolidated from: BiomeGenTungSland (IDs 47 × 7 tiers)
    // Barren red-sky wasteland — virtually no vegetation.
    // ColorScheme: NETHER (not TUNG) — chosen when zone slots were keyed by color, to
    // avoid colliding with TUNG_BASE. Slots are now explicit (ZONE_VARIANTS); this one
    // stays (GRASSLAND, NETHER): nether-corrupted grasslands should be barren, and
    // this definition's red sky + no vegetation delivers that.
    public static final BiomeDefinition TUNG_SLAND = new BiomeDefinition(
        "bicbiome:tung_sland",
        "Tung Sland",
        new String[]{"BiomeGenTungSland"},
        BiomeType.GRASSLAND,
        0xFF0000,           // skyColor
        0.4f,               // temperature
        0.6f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        -999,               // treesPerChunk (none)
        3,                  // flowersPerChunk
        -999,               // grassPerChunk (none)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.NETHER,
        -1,
        null,
        BiomeClassification.of(BiomeTrait.OVERWORLD, BiomeTrait.WASTELAND, BiomeTrait.DEAD,
            BiomeTrait.SPARSE_VEGETATION)
    );

    // --- TUNG_SAVANNA ---
    // Consolidated from: BiomeGenTungSeharra (IDs 48 × 7 tiers)
    // Dry savanna — high grass, almost no flowers, rain disabled. Dark red sky.
    public static final BiomeDefinition TUNG_SAVANNA = new BiomeDefinition(
        "bicbiome:tung_savanna",
        "Tung Savanna",
        new String[]{"BiomeGenTungSeharra"},
        BiomeType.SAVANNA,
        0x990000,           // skyColor
        2.0f,               // temperature
        0.0f,               // rainfall
        false,              // enableSnow
        true,               // disableRain
        2,                  // treesPerChunk (was -999; bumped for tinted vanilla tree system)
        1,                  // flowersPerChunk
        17,                 // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.TUNG,
        0x990000
    );

    // --- TUNG_GHILLS ---
    // Consolidated from: BiomeGenTungGHills (IDs 49 × 7 tiers)
    // Gentle hills with orange sky — minimal vegetation override.
    public static final BiomeDefinition TUNG_GHILLS = new BiomeDefinition(
        "bicbiome:tung_ghills",
        "Tung Hills",
        new String[]{"BiomeGenTungGHills"},
        BiomeType.HILLS,
        0xFF6600,           // skyColor
        0.9f,               // temperature
        1.4f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        3,                  // treesPerChunk (V7.0 "default" — scattered trees on hillsides)
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.ORANGE,
        -1
    );


    // =====================================================================================
    //  FOREST ARCHETYPES
    // =====================================================================================

    // --- TUNG_SFOREST ---
    // Consolidated from: BiomeGenTungSForest (IDs 51 × 7 tiers)
    // White-tree forest with blue sky. Always generates white trees.
    public static final BiomeDefinition TUNG_SFOREST = new BiomeDefinition(
        "bicbiome:tung_sforest",
        "Tung Forest",
        new String[]{"BiomeGenTungSForest"},
        BiomeType.FOREST,
        0x0033FF,           // skyColor
        0.5f,               // temperature (V7.0 default: BiomeGenBase 0.5)
        0.5f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        1,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:white_tree",  // treeGeneratorId — always white trees
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        FOREST_CREATURES,
        NO_SPAWNS,
        ColorScheme.WHITE,
        0x0033FF
    );

    // --- TUNG_BTFOREST ---
    // Consolidated from: BiomeGenTungBTForest (IDs 44 × 7 tiers)
    // Dense purple-sky forest. V7.0 always generated birch trees:
    //   nextInt(1)==0 -> Q (birch) always, nextInt(9001)==0 -> P (big oak rare), fallback O (oak)
    // Since nextInt(1) always returns 0, this biome is effectively 100% birch.
    public static final BiomeDefinition TUNG_BTFOREST = new BiomeDefinition(
        "bicbiome:tung_btforest",
        "Tung BT Forest",
        new String[]{"BiomeGenTungBTForest"},
        BiomeType.FOREST,
        0x9900FF,           // skyColor
        1.0f,               // temperature
        0.9f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        7,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId (default)
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        FOREST_CREATURES,
        NO_SPAWNS,
        ColorScheme.PURPLE,
        0x9900FF,
        new TreeTypeWeight[] { new TreeTypeWeight("birch", 1.0) }
    );

    // --- TUNG_ATWOODS ---
    // Consolidated from: BiomeGenTungATWoods (IDs 40 × 7 tiers)
    // Warm, dry woodland with green sky.
    public static final BiomeDefinition TUNG_ATWOODS = new BiomeDefinition(
        "bicbiome:tung_atwoods",
        "Tung AT Woods",
        new String[]{"BiomeGenTungATWoods"},
        BiomeType.FOREST,
        0x00CC00,           // skyColor
        2.0f,               // temperature
        0.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        9,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        6,                  // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.GREEN,
        0x00CC00
    );

    // --- TUNG_FHILLS ---
    // Consolidated from: BiomeGenTungFHills (IDs 39 × 7 tiers)
    // Forested hills with magenta sky.
    // ColorScheme: TUNG (not PURPLE) — chosen when zone slots were keyed by color, to
    // avoid colliding with TUNG_BTFOREST. Slots are now explicit (ZONE_VARIANTS);
    // FOREST:TUNG was unoccupied (the representative TUNG_SFOREST uses WHITE), so
    // this is the TUNG zone variant for forests — moderate trees (7), grassier ground (5).
    public static final BiomeDefinition TUNG_FHILLS = new BiomeDefinition(
        "bicbiome:tung_fhills",
        "Tung Forested Hills",
        new String[]{"BiomeGenTungFHills"},
        BiomeType.FOREST,
        0x993399,           // skyColor
        0.8f,               // temperature
        1.2f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        7,                  // treesPerChunk
        1,                  // flowersPerChunk
        5,                  // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.TUNG,
        0x993399
    );

    // --- TUNG_GLACIER ---
    // Consolidated from: BiomeGenTungGlass (IDs 41 × 7 tiers)
    // Surreal glass/bookshelf landscape with glass trees. Blue sky.
    public static final BiomeDefinition TUNG_GLACIER = new BiomeDefinition(
        "bicbiome:tung_glacier",
        "Tung Glacier",
        new String[]{"BiomeGenTungGlass"},
        BiomeType.GLACIER,
        0x0033FF,           // skyColor
        0.0f,               // temperature
        0.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        20,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "minecraft:glass",      // surfaceBlockA
        "minecraft:ice",  // surfaceBlockB
        "bicbiome:glass_tree",  // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.GLASS,
        -1
    );

    // --- SYELLOW_FOREST ---
    // Consolidated from: BiomeGenSYellowForest (IDs 144 × 2 tiers)
    // Yellow-themed forest, 2-tier variant.
    public static final BiomeDefinition SYELLOW_FOREST = new BiomeDefinition(
        "bicbiome:syellow_forest",
        "Yellow Forest",
        new String[]{"BiomeGenSYellowForest"},
        BiomeType.FOREST,
        0x00FFFF,           // skyColor (0xFFFF = 0x00FFFF)
        0.9f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk (original BiomeGenSYellowForest)
        4,                  // grassPerChunk (original BiomeGenSYellowForest)
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk (original BiomeGenSYellowForest)
        3,                  // reedsPerChunk (original BiomeGenSYellowForest)
        4,                  // clayPerChunk (original BiomeGenSYellowForest)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId (default)
        FIRST_2_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.YELLOW,
        -1
    );

    // --- SWINTER ---
    // Consolidated from: BiomeGenSWinter (IDs 145 × 2 tiers)
    // Winter forest with white trees. Purple sky.
    // V7.0 had temperature=0.8, enableSnow=false — a bug in the original (a biome
    // named "Snowlands" in the ICY category tagged COLD+SNOWY should have snow).
    // Fixed: temperature=0.0, enableSnow=true, matching SSNOW_BIG_JUNGLE precedent.
    public static final BiomeDefinition SWINTER = new BiomeDefinition(
        "bicbiome:swinter",
        "Tung Snowlands",
        new String[]{"BiomeGenSWinter"},
        BiomeType.WINTER,
        0x9900FF,           // skyColor
        0.0f,               // temperature (V7.0: 0.8 — bug fix: snow needs < 0.15)
        0.9f,               // rainfall
        true,               // enableSnow (V7.0: false — bug fix: "Snowlands" should snow)
        false,              // disableRain
        7,                  // treesPerChunk
        1,                  // flowersPerChunk (original BiomeGenSWinter)
        2,                  // grassPerChunk (original BiomeGenSWinter)
        0,                  // deadBushPerChunk
        1,                  // mushroomsPerChunk (original BiomeGenSWinter)
        1,                  // reedsPerChunk (original BiomeGenSWinter)
        2,                  // clayPerChunk (original BiomeGenSWinter)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:white_tree",  // treeGeneratorId
        FIRST_2_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.WHITE,
        -1
    );


    // =====================================================================================
    //  HILLS / MOUNTAIN ARCHETYPES
    // =====================================================================================

    // --- TUNG_TMOUNTAIN ---
    // Consolidated from: BiomeGenTungTMountain (IDs 42 × 7 tiers)
    // Tung mountain with magenta sky — original had 10 trees/chunk.
    // V7.0 generated 100% spruce: nextInt(3)==0 -> aba (small spruce), else abg (tall spruce).
    // Override from MOUNTAIN archetype's [spruce 0.67, oak 0.33] to pure spruce.
    public static final BiomeDefinition TUNG_TMOUNTAIN = new BiomeDefinition(
        "bicbiome:tung_tmountain",
        "Tung Mountain",
        new String[]{"BiomeGenTungTMountain"},
        BiomeType.MOUNTAIN,
        0xFF00FF,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk (original BiomeGenTungTMountain — NOT reduced)
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        1,                  // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        MOUNTAIN_CREATURES,
        NO_SPAWNS,
        ColorScheme.TUNG,
        0xFF00FF,
        new TreeTypeWeight[] { new TreeTypeWeight("spruce", 1.0) }
    );

    // --- TUNG_DMOUNTAIN ---
    // Consolidated from: BiomeGenTungDMountain (IDs 43 × 7 tiers)
    // Desert mountain — cacti, reeds, dead bushes, sand surface. Rain disabled. Cyan sky.
    // V7.0 had purple trees (copy-paste bug — both random branches identical) and purple
    // ColorScheme, but a desert biome's identity is hot/dry/golden, not purple.
    // ColorScheme corrected to YELLOW to match the desert theme.
    public static final BiomeDefinition TUNG_DMOUNTAIN = new BiomeDefinition(
        "bicbiome:tung_dmountain",
        "Tung Desert Mountain",
        new String[]{"BiomeGenTungDMountain"},
        BiomeType.DESERT_MOUNTAIN,
        0x00FFFF,           // skyColor
        1.6f,               // temperature
        0.0f,               // rainfall (corrected — desert should be dry, rain is disabled anyway)
        false,              // enableSnow
        true,               // disableRain
        1,                  // treesPerChunk (V7.0 had 20 — reduced; deserts are sparse)
        0,                  // flowersPerChunk
        1,                  // grassPerChunk
        5,                  // deadBushPerChunk (bumped — deserts have lots of dead bushes)
        0,                  // mushroomsPerChunk
        50,                 // reedsPerChunk
        1,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        10,                 // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "minecraft:sand",           // surfaceBlockA (V7.0: alf.H = sand, ID 12)
        "minecraft:sand",           // surfaceBlockB
        "bicbiome:yellow_tree",     // treeGeneratorId (yellow trees match desert/sandstone)
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.YELLOW,
        0x00FFFF
    );


    // =====================================================================================
    //  SWAMP ARCHETYPE
    // =====================================================================================

    // --- TUNG_GSWAMP ---
    // Consolidated from: BiomeGenTungGSwamp (IDs 45 × 7 tiers)
    // Swampy terrain with mushrooms, reeds, water lilies, clay. Green sky.
    public static final BiomeDefinition TUNG_GSWAMP = new BiomeDefinition(
        "bicbiome:tung_gswamp",
        "Tung Swamp",
        new String[]{"BiomeGenTungGSwamp"},
        BiomeType.SWAMP,
        0x00FF00,           // skyColor
        0.8f,               // temperature
        0.9f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        2,                  // treesPerChunk
        -999,               // flowersPerChunk (none)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // deadBushPerChunk
        8,                  // mushroomsPerChunk
        10,                 // reedsPerChunk
        1,                  // clayPerChunk
        4,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.GREEN,
        -1
    );


    // =====================================================================================
    //  JUNGLE ARCHETYPES
    // =====================================================================================

    // --- TUNG_JUNGLE ---
    // Consolidated from: BiomeGenTungJungle (IDs 46 × 7 tiers)
    // Dense vanilla-style jungle with heavy vegetation. Cyan-blue sky.
    // V7.0 tree mix: 50% swamp tree (this.R), 50% big oak (this.P), fallback small oak (this.O).
    // Since nextInt(1)==0 always returns 0, the fallback oak never triggers — effectively
    // a 50/50 split between swamp trees and big oaks.
    public static final BiomeDefinition TUNG_JUNGLE = new BiomeDefinition(
        "bicbiome:tung_jungle",
        "Tung Jungle",
        new String[]{"BiomeGenTungJungle"},
        BiomeType.JUNGLE,
        0x24B01C,           // skyColor (original: decimal 2404380)
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        6,                  // flowersPerChunk
        20,                 // grassPerChunk
        0,                  // deadBushPerChunk
        4,                  // mushroomsPerChunk
        70,                 // reedsPerChunk
        4,                  // clayPerChunk
        15,                 // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        JUNGLE_CREATURES,
        NO_SPAWNS,
        ColorScheme.TUNG,
        0x24ADDC,
        new TreeTypeWeight[] { new TreeTypeWeight("swamp", 0.50), new TreeTypeWeight("big_oak", 0.50) }
    );

    // --- TUNG_MEGA_JUNGLE ---
    // Consolidated from: BiomeGenTTungJungle (IDs 153 × 5 tiers)
    // Mega jungle with huge tung trees. Tung sky color.
    public static final BiomeDefinition TUNG_MEGA_JUNGLE = new BiomeDefinition(
        "bicbiome:tung_mega_jungle",
        "Tung Big Jungle",
        new String[]{"BiomeGenTTungJungle"},
        BiomeType.MEGA_JUNGLE,
        0x99FFFF,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        6,                  // flowersPerChunk (original BiomeGenTTungJungle)
        20,                 // grassPerChunk (original BiomeGenTTungJungle)
        0,                  // deadBushPerChunk
        4,                  // mushroomsPerChunk (original BiomeGenTTungJungle)
        70,                 // reedsPerChunk (original BiomeGenTTungJungle)
        4,                  // clayPerChunk (original BiomeGenTTungJungle)
        15,                 // waterLilyPerChunk (original BiomeGenTTungJungle)
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:tung_huge_tree",  // treeGeneratorId
        FIRST_5_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.TUNG,
        0x99FFFF
    );

    // --- NETHER_MEGA_JUNGLE ---
    // Consolidated from: BiomeGenTNetherJungle (IDs 154 × 2 tiers)
    // Nether-themed mega jungle — netherrack/soul sand surface, death spawns. Red sky.
    public static final BiomeDefinition NETHER_MEGA_JUNGLE = new BiomeDefinition(
        "bicbiome:nether_mega_jungle",
        "Nether Mega Jungle",
        new String[]{"BiomeGenTNetherJungle"},
        BiomeType.MEGA_JUNGLE,
        0xFF0000,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "minecraft:netherrack",     // surfaceBlockA
        "minecraft:soul_sand",      // surfaceBlockB
        "bicbiome:nether_huge_tree", // treeGeneratorId
        FIRST_2_PROFILES,
        DEATH_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.NETHER,
        -1
    );

    // --- GLASS_MEGA_JUNGLE ---
    // Consolidated from: BiomeGenTGlassJungle (IDs 155 × 2 tiers)
    // Glass-themed mega jungle — glass/bookshelf surface. Tung sky color.
    public static final BiomeDefinition GLASS_MEGA_JUNGLE = new BiomeDefinition(
        "bicbiome:glass_mega_jungle",
        "Glass Mega Jungle",
        new String[]{"BiomeGenTGlassJungle"},
        BiomeType.MEGA_JUNGLE,
        0x99FFFF,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "minecraft:glass",          // surfaceBlockA
        "minecraft:ice",      // surfaceBlockB
        "bicbiome:glass_huge_tree", // treeGeneratorId
        FIRST_2_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.GLASS,
        -1
    );

    // --- PURPLE_MEGA_JUNGLE ---
    // Consolidated from: BiomeGenTPurpleJungle (IDs 156 × 2 tiers)
    // Purple-themed mega jungle. Cyan-blue sky.
    public static final BiomeDefinition PURPLE_MEGA_JUNGLE = new BiomeDefinition(
        "bicbiome:purple_mega_jungle",
        "Purple Mega Jungle",
        new String[]{"BiomeGenTPurpleJungle"},
        BiomeType.MEGA_JUNGLE,
        0x24B01C,           // skyColor (original: decimal 2404380)
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        10,                 // flowersPerChunk (original BiomeGenTPurpleJungle)
        10,                 // grassPerChunk (original BiomeGenTPurpleJungle)
        0,                  // deadBushPerChunk
        10,                 // mushroomsPerChunk (original BiomeGenTPurpleJungle)
        10,                 // reedsPerChunk (original BiomeGenTPurpleJungle)
        10,                 // clayPerChunk (original BiomeGenTPurpleJungle)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:purple_huge_tree", // treeGeneratorId
        FIRST_2_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.PURPLE,
        -1
    );

    // --- WHITE_MEGA_JUNGLE ---
    // Consolidated from: BiomeGenTWhiteJungle (IDs 157 × 2 tiers)
    // White-themed mega jungle. Light cyan sky.
    public static final BiomeDefinition WHITE_MEGA_JUNGLE = new BiomeDefinition(
        "bicbiome:white_mega_jungle",
        "White Mega Jungle",
        new String[]{"BiomeGenTWhiteJungle"},
        BiomeType.MEGA_JUNGLE,
        0x66FFFF,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        10,                 // flowersPerChunk (original BiomeGenTWhiteJungle)
        10,                 // grassPerChunk (original BiomeGenTWhiteJungle)
        0,                  // deadBushPerChunk
        10,                 // mushroomsPerChunk (original BiomeGenTWhiteJungle)
        10,                 // reedsPerChunk (original BiomeGenTWhiteJungle)
        10,                 // clayPerChunk (original BiomeGenTWhiteJungle)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:white_huge_tree",  // treeGeneratorId
        FIRST_2_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.WHITE,
        -1
    );

    // --- YELLOW_MEGA_JUNGLE ---
    // Consolidated from: BiomeGenTYellowJungle (IDs 158 × 2 tiers)
    // Yellow-themed mega jungle. Cyan-blue sky.
    public static final BiomeDefinition YELLOW_MEGA_JUNGLE = new BiomeDefinition(
        "bicbiome:yellow_mega_jungle",
        "Yellow Mega Jungle",
        new String[]{"BiomeGenTYellowJungle"},
        BiomeType.MEGA_JUNGLE,
        0x24B01C,           // skyColor (original: decimal 2404380)
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        10,                 // flowersPerChunk (original BiomeGenTYellowJungle)
        10,                 // grassPerChunk (original BiomeGenTYellowJungle)
        0,                  // deadBushPerChunk
        10,                 // mushroomsPerChunk (original BiomeGenTYellowJungle)
        10,                 // reedsPerChunk (original BiomeGenTYellowJungle)
        10,                 // clayPerChunk (original BiomeGenTYellowJungle)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:yellow_huge_tree", // treeGeneratorId
        FIRST_2_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.YELLOW,
        -1
    );

    // --- SBIG_JUNGLE ---
    // Consolidated from: BiomeGenSBigJungle (IDs 146 × 2 tiers)
    // Vanilla-style big jungle with standard huge trees. Cyan-blue sky.
    // V7.0: nextInt(1)==0 -> huge jungle, fallback -> huge jungle = 100% huge trees.
    // ColorScheme: GREEN (not TUNG) — chosen when zone slots were keyed by color, to
    // avoid colliding with TUNG_MEGA_JUNGLE. Slots are now explicit (ZONE_VARIANTS);
    // this one is (MEGA_JUNGLE, GREEN), shared with dead-code GREEN_JUNGLE. GREEN fits
    // the vanilla-style jungle feel, and its skyColor (0x24B01C) is already green.
    public static final BiomeDefinition SBIG_JUNGLE = new BiomeDefinition(
        "bicbiome:sbig_jungle",
        "Big Jungle",
        new String[]{"BiomeGenSBigJungle"},
        BiomeType.MEGA_JUNGLE,
        0x24B01C,           // skyColor (original: decimal 2404380)
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        10,                 // flowersPerChunk (original BiomeGenSBigJungle)
        10,                 // grassPerChunk (original BiomeGenSBigJungle)
        0,                  // deadBushPerChunk
        10,                 // mushroomsPerChunk (original BiomeGenSBigJungle)
        10,                 // reedsPerChunk (original BiomeGenSBigJungle)
        10,                 // clayPerChunk (original BiomeGenSBigJungle)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId (zone-determined color)
        FIRST_2_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.GREEN,
        -1,
        new TreeTypeWeight[] { new TreeTypeWeight("big_oak", 1.0) }
    );

    // --- SSNOW_BIG_JUNGLE ---
    // Consolidated from: BiomeGenSSnowBigJungle (IDs 147 × 2 tiers)
    // Snow-covered big jungle. Blue sky, enableSnow=true.
    // V7.0: nextInt(1)==0 -> huge jungle, fallback -> huge jungle = 100% huge trees.
    public static final BiomeDefinition SSNOW_BIG_JUNGLE = new BiomeDefinition(
        "bicbiome:ssnow_big_jungle",
        "Snow Big Jungle",
        new String[]{"BiomeGenSSnowBigJungle"},
        BiomeType.MEGA_JUNGLE,
        0x0033FF,           // skyColor
        0.1f,               // temperature (original from xz.java registration)
        0.1f,               // rainfall (original from xz.java registration)
        true,               // enableSnow (temp < 0.15)
        true,               // disableRain (original .m() call in xz.java)
        80,                 // treesPerChunk
        10,                 // flowersPerChunk (original BiomeGenSSnowBigJungle)
        10,                 // grassPerChunk (original BiomeGenSSnowBigJungle)
        0,                  // deadBushPerChunk
        10,                 // mushroomsPerChunk (original BiomeGenSSnowBigJungle)
        10,                 // reedsPerChunk (original BiomeGenSSnowBigJungle)
        10,                 // clayPerChunk (original BiomeGenSSnowBigJungle)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId (zone-determined color)
        FIRST_2_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.WHITE,
        -1,
        new TreeTypeWeight[] { new TreeTypeWeight("big_oak", 1.0) }
    );

    // --- SALL_TREES ---
    // Consolidated from: BiomeGenSAllTrees (IDs 143 × 5 tiers)
    // The most diverse biome — 8 different tree types. Extreme tree density.
    public static final BiomeDefinition SALL_TREES = new BiomeDefinition(
        "bicbiome:sall_trees",
        "Tung Wilds",
        new String[]{"BiomeGenSAllTrees"},
        BiomeType.ALL_TREES,
        0x24B01C,           // skyColor (original: decimal 2404380)
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        100,                // treesPerChunk
        10,                 // flowersPerChunk (original BiomeGenSAllTrees)
        24,                 // grassPerChunk (original BiomeGenSAllTrees)
        0,                  // deadBushPerChunk
        10,                 // mushroomsPerChunk (original BiomeGenSAllTrees)
        70,                 // reedsPerChunk (original BiomeGenSAllTrees)
        10,                 // clayPerChunk (original BiomeGenSAllTrees)
        20,                 // waterLilyPerChunk (original BiomeGenSAllTrees)
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId (uses all 8 tree types via decorator)
        FIRST_5_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.CHROMATIC,
        -1
    );


    // =====================================================================================
    //  RAINFOREST / ISLAND ARCHETYPES
    // =====================================================================================

    // --- TUNG_RAINFOREST ---
    // Consolidated from: BiomeGenTungRainforest (IDs 37 × 7 tiers)
    // Lush rainforest with deep purple sky.
    public static final BiomeDefinition TUNG_RAINFOREST = new BiomeDefinition(
        "bicbiome:tung_rainforest",
        "Tung Rainforest",
        new String[]{"BiomeGenTungRainforest"},
        BiomeType.RAINFOREST,
        0x660066,           // skyColor
        1.1f,               // temperature
        1.4f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        7,                  // treesPerChunk
        2,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.PURPLE,
        -1
    );

    // --- TUNG_FISLAND ---
    // Consolidated from: BiomeGenTungFIsland (IDs 38 × 7 tiers)
    // Island biome — base height below sea level (-0.8). Green-cyan sky.
    // Note: base height is handled by the terrain profile system, but this biome's
    // profile overrides baseHeight to -0.8 for the island effect.
    public static final BiomeDefinition TUNG_FISLAND = new BiomeDefinition(
        "bicbiome:tung_fisland",
        "Tung Island",
        new String[]{"BiomeGenTungFIsland"},
        BiomeType.ISLAND,
        0x33FF66,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        3,                  // grassPerChunk
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        null,               // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.GREEN,
        -1
    );


    // =====================================================================================
    //  WASTELAND ARCHETYPE
    // =====================================================================================

    // --- TUNG_WLAND ---
    // Consolidated from: BiomeGenTungWland (IDs 50 × 7 tiers)
    // Desolate wasteland — yellow trees on wland_block surface. Red-orange sky. Rain disabled.
    public static final BiomeDefinition TUNG_WLAND = new BiomeDefinition(
        "bicbiome:tung_wland",
        "Tung Wasteland",
        new String[]{"BiomeGenTungWland"},
        BiomeType.WASTELAND,
        0xFF3300,           // skyColor
        2.0f,               // temperature
        0.0f,               // rainfall
        false,              // enableSnow
        true,               // disableRain
        1,                  // treesPerChunk (V7.0 had 20 — reduced; wasteland should be barren, not forested)
        0,                  // flowersPerChunk (none — wasteland)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        5,                  // deadBushPerChunk (bumped — wastelands have lots of dead bushes)
        0,                  // mushroomsPerChunk
        -999,               // reedsPerChunk (none)
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "minecraft:sandstone",      // surfaceBlockA (V7.0: alf.T = sandstone, ID 24)
        "minecraft:sandstone",      // surfaceBlockB
        "bicbiome:yellow_tree",     // treeGeneratorId
        ALL_7_PROFILES,
        TUNG_MONSTERS,
        TUNG_CREATURES,         // creatureSpawns
        NO_SPAWNS,
        ColorScheme.YELLOW,
        -1
    );


    // =====================================================================================
    //  DEATH / NETHER ARCHETYPE
    // =====================================================================================

    // --- TUNG_DEATH ---
    // Consolidated from: BiomeGenTungDeath (IDs 139-142, 4 tiers)
    // Nether-surface biome — netherrack/soul sand surface, nether-type mob spawns,
    // nether trees with fire generation. Rain disabled. Red sky.
    private static final String[] DEATH_4_PROFILES = {
        "surface", "hills", "shallow", "elevated"
    };

    public static final BiomeDefinition TUNG_DEATH = new BiomeDefinition(
        "bicbiome:tung_death",
        "Tung Death",
        new String[]{"BiomeGenTungDeath"},
        BiomeType.DEATH,
        0xFF0000,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        true,               // disableRain
        1,                  // treesPerChunk (V7.0 had 5 — reduced; death should be desolate)
        0,                  // flowersPerChunk (none — hellscape)
        0,                  // grassPerChunk (none — netherrack surface)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        0,                  // clayPerChunk (none — netherrack surface)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "minecraft:netherrack",     // surfaceBlockA
        "minecraft:soul_sand",      // surfaceBlockB
        "bicbiome:nether_tree",     // treeGeneratorId (alternates with fire generation)
        DEATH_4_PROFILES,
        DEATH_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.DEAD,
        -1
    );


    // =====================================================================================
    //  GEOMETRIC ARCHETYPES — PILLAR (6 color variants)
    // =====================================================================================
    // Consolidated from: BiomeGenTungPillar, BiomeGenNetherPillar, BiomeGenGlassPillar,
    //   BiomeGenPurplePillar, BiomeGenWhitePillar, BiomeGenYellowPillar
    // All share: skyColor=0x00FFFF, treesPerChunk=10, grass=4, flowers=4, reeds=3, clay=4, mushrooms=3
    // Each uses its color-appropriate pillar tree generator and surface blocks.

    /** Shared terrain profiles for geometric biomes — single tier only */
    private static final String[] GEOMETRIC_1_PROFILE = {"surface"};

    // --- TUNG_PILLAR (ID 160) ---
    public static final BiomeDefinition TUNG_PILLAR = new BiomeDefinition(
        "bicbiome:tung_pillar",
        "Tung Pillar",
        new String[]{"BiomeGenTungPillar"},
        BiomeType.GEOMETRIC_PILLAR,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:tung_pillar_tree",    // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.TUNG,
        0x99FFFF
    );

    // --- NETHER_PILLAR (ID 161) ---
    public static final BiomeDefinition NETHER_PILLAR = new BiomeDefinition(
        "bicbiome:nether_pillar",
        "Nether Pillar",
        new String[]{"BiomeGenNetherPillar"},
        BiomeType.GEOMETRIC_PILLAR,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "minecraft:netherrack",
        "minecraft:soul_sand",
        "bicbiome:nether_pillar_tree",  // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        DEATH_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.NETHER,
        -1
    );

    // --- GLASS_PILLAR (ID 162) ---
    public static final BiomeDefinition GLASS_PILLAR = new BiomeDefinition(
        "bicbiome:glass_pillar",
        "Glass Pillar",
        new String[]{"BiomeGenGlassPillar"},
        BiomeType.GEOMETRIC_PILLAR,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "minecraft:glass",
        "minecraft:ice",
        "bicbiome:glass_pillar_tree",   // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.GLASS,
        -1
    );

    // --- PURPLE_PILLAR (ID 163) ---
    public static final BiomeDefinition PURPLE_PILLAR = new BiomeDefinition(
        "bicbiome:purple_pillar",
        "Purple Pillar",
        new String[]{"BiomeGenPurplePillar"},
        BiomeType.GEOMETRIC_PILLAR,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:purple_pillar_tree",  // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.PURPLE,
        -1
    );

    // --- WHITE_PILLAR (ID 164) ---
    public static final BiomeDefinition WHITE_PILLAR = new BiomeDefinition(
        "bicbiome:white_pillar",
        "White Pillar",
        new String[]{"BiomeGenWhitePillar"},
        BiomeType.GEOMETRIC_PILLAR,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:white_pillar_tree",   // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.WHITE,
        -1
    );

    // --- YELLOW_PILLAR (ID 165) ---
    public static final BiomeDefinition YELLOW_PILLAR = new BiomeDefinition(
        "bicbiome:yellow_pillar",
        "Yellow Pillar",
        new String[]{"BiomeGenYellowPillar"},
        BiomeType.GEOMETRIC_PILLAR,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:yellow_pillar_tree",  // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.YELLOW,
        -1
    );


    // =====================================================================================
    //  GEOMETRIC ARCHETYPES — TRIANGLE (6 color variants)
    // =====================================================================================
    // Consolidated from: BiomeGenTungTriangle, BiomeGenNetherTriangle, BiomeGenGlassTriangle,
    //   BiomeGenPurpleTriangle, BiomeGenWhiteTriangle, BiomeGenYellowTriangle
    // Same shared parameters as Pillar variants but with triangle tree generators.

    // --- TUNG_TRIANGLE (ID 166) ---
    public static final BiomeDefinition TUNG_TRIANGLE = new BiomeDefinition(
        "bicbiome:tung_triangle",
        "Tung Triangle",
        new String[]{"BiomeGenTungTriangle"},
        BiomeType.GEOMETRIC_TRIANGLE,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:tung_triangle_tree",  // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.TUNG,
        0x99FFFF
    );

    // --- NETHER_TRIANGLE (ID 167) ---
    public static final BiomeDefinition NETHER_TRIANGLE = new BiomeDefinition(
        "bicbiome:nether_triangle",
        "Nether Triangle",
        new String[]{"BiomeGenNetherTriangle"},
        BiomeType.GEOMETRIC_TRIANGLE,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "minecraft:netherrack",
        "minecraft:soul_sand",
        "bicbiome:nether_triangle_tree", // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        DEATH_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.NETHER,
        -1
    );

    // --- GLASS_TRIANGLE (ID 168) ---
    public static final BiomeDefinition GLASS_TRIANGLE = new BiomeDefinition(
        "bicbiome:glass_triangle",
        "Glass Triangle",
        new String[]{"BiomeGenGlassTriangle"},
        BiomeType.GEOMETRIC_TRIANGLE,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "minecraft:glass",
        "minecraft:ice",
        "bicbiome:glass_triangle_tree", // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.GLASS,
        -1
    );

    // --- PURPLE_TRIANGLE (ID 169) ---
    public static final BiomeDefinition PURPLE_TRIANGLE = new BiomeDefinition(
        "bicbiome:purple_triangle",
        "Purple Triangle",
        new String[]{"BiomeGenPurpleTriangle"},
        BiomeType.GEOMETRIC_TRIANGLE,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:purple_triangle_tree", // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.PURPLE,
        -1
    );

    // --- WHITE_TRIANGLE (ID 170) ---
    public static final BiomeDefinition WHITE_TRIANGLE = new BiomeDefinition(
        "bicbiome:white_triangle",
        "White Triangle",
        new String[]{"BiomeGenWhiteTriangle"},
        BiomeType.GEOMETRIC_TRIANGLE,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:white_triangle_tree", // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.WHITE,
        -1
    );

    // --- YELLOW_TRIANGLE (ID 171) ---
    public static final BiomeDefinition YELLOW_TRIANGLE = new BiomeDefinition(
        "bicbiome:yellow_triangle",
        "Yellow Triangle",
        new String[]{"BiomeGenYellowTriangle"},
        BiomeType.GEOMETRIC_TRIANGLE,
        0x00FFFF,           // skyColor
        1.0f,               // temperature
        1.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        10,                 // treesPerChunk
        4,                  // flowersPerChunk
        4,                  // grassPerChunk
        0,                  // deadBushPerChunk
        3,                  // mushroomsPerChunk
        3,                  // reedsPerChunk
        4,                  // clayPerChunk
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",
        "bicbiome:tung_dirt",
        "bicbiome:yellow_triangle_tree", // treeGeneratorId
        GEOMETRIC_1_PROFILE,
        TUNG_MONSTERS,
        TUNG_CREATURES,
        NO_SPAWNS,
        ColorScheme.YELLOW,
        -1
    );


    // =====================================================================================
    // Dead Code — Color Variants (never registered in V7.0, completed here)
    // =====================================================================================
    // These 13 BiomeGen classes existed as compiled .class files in V7.0 but were never
    // instantiated in xz.java (BiomeGenBase). They represent Color × BiomeType cross products
    // the original author planned but never finished wiring up.
    //
    // In the rebuild, each supplies decoration for a color zone of an existing BiomeType
    // (see ZONE_VARIANTS).
    // They are listed here explicitly so every original class is accounted for.

    // --- BLUE_GRASS ---
    public static final BiomeDefinition BLUE_GRASS = new BiomeDefinition(
        "bicbiome:blue_grass_biome",
        "Blue Grasslands",
        new String[]{"BiomeGenBlueGrass (V7.0 dead code — compiled but never registered)"},
        BiomeType.GRASSLAND,
        0x0000FF,           // skyColor
        1.0f,               // temperature
        0.5f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        0,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",      // surfaceBlockA (V7.0 referenced blue_grass — unregistered custom block)
        "bicbiome:tung_dirt",       // surfaceBlockB
        "bicbiome:white_tree",      // treeGeneratorId
        ALL_7_PROFILES,
        null,                       // monsterSpawns (inherited defaults)
        null,                       // creatureSpawns (inherited defaults)
        null,                       // waterCreatureSpawns (inherited defaults)
        ColorScheme.BLUE,
        -1
    );

    // --- GREEN_GRASS ---
    public static final BiomeDefinition GREEN_GRASS = new BiomeDefinition(
        "bicbiome:green_grass_biome",
        "Green Grasslands",
        new String[]{"BiomeGenGreenGrass (V7.0 dead code — compiled but never registered)"},
        BiomeType.GRASSLAND,
        0x66CC00,           // skyColor
        1.0f,               // temperature
        0.5f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        0,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",      // surfaceBlockA (V7.0 referenced green_grass — unregistered custom block)
        "bicbiome:tung_dirt",       // surfaceBlockB
        "bicbiome:yellow_tree",     // treeGeneratorId
        ALL_7_PROFILES,
        null,                       // monsterSpawns (inherited defaults)
        null,                       // creatureSpawns (inherited defaults)
        null,                       // waterCreatureSpawns (inherited defaults)
        ColorScheme.GREEN,
        -1
    );

    // --- ORANGE_GRASS ---
    public static final BiomeDefinition ORANGE_GRASS = new BiomeDefinition(
        "bicbiome:orange_grass_biome",
        "Orange Grasslands",
        new String[]{"BiomeGenOrangeGrass (V7.0 dead code — compiled but never registered)"},
        BiomeType.GRASSLAND,
        0xFF6600,           // skyColor
        1.0f,               // temperature
        0.5f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        0,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",      // surfaceBlockA (V7.0 referenced orange_grass — unregistered custom block)
        "bicbiome:tung_dirt",       // surfaceBlockB
        "bicbiome:nether_tree",     // treeGeneratorId
        ALL_7_PROFILES,
        null,                       // monsterSpawns (inherited defaults)
        null,                       // creatureSpawns (inherited defaults)
        null,                       // waterCreatureSpawns (inherited defaults)
        ColorScheme.ORANGE,
        -1
    );

    // --- PURPLE_GRASS ---
    public static final BiomeDefinition PURPLE_GRASS = new BiomeDefinition(
        "bicbiome:purple_grass_biome",
        "Purple Grasslands",
        new String[]{"BiomeGenPurpleGrass (V7.0 dead code — compiled but never registered)"},
        BiomeType.GRASSLAND,
        0xCC33FF,           // skyColor
        1.0f,               // temperature
        0.5f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        0,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",      // surfaceBlockA (V7.0 referenced purple_grass — unregistered custom block)
        "bicbiome:tung_dirt",       // surfaceBlockB
        "bicbiome:purple_tree",     // treeGeneratorId
        ALL_7_PROFILES,
        null,                       // monsterSpawns (inherited defaults)
        null,                       // creatureSpawns (inherited defaults)
        null,                       // waterCreatureSpawns (inherited defaults)
        ColorScheme.PURPLE,
        -1
    );

    // --- RED_GRASS ---
    public static final BiomeDefinition RED_GRASS = new BiomeDefinition(
        "bicbiome:red_grass_biome",
        "Red Grasslands",
        new String[]{"BiomeGenRedGrass (V7.0 dead code — compiled but never registered)"},
        BiomeType.GRASSLAND,
        0x993300,           // skyColor
        1.0f,               // temperature
        0.5f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        0,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",      // surfaceBlockA (V7.0 referenced red_grass — unregistered custom block)
        "bicbiome:tung_dirt",       // surfaceBlockB
        "bicbiome:nether_tree",     // treeGeneratorId
        ALL_7_PROFILES,
        null,                       // monsterSpawns (inherited defaults)
        null,                       // creatureSpawns (inherited defaults)
        null,                       // waterCreatureSpawns (inherited defaults)
        ColorScheme.RED,
        -1
    );

    // --- YELLOW_GRASS ---
    public static final BiomeDefinition YELLOW_GRASS = new BiomeDefinition(
        "bicbiome:yellow_grass_biome",
        "Yellow Grasslands",
        new String[]{"BiomeGenYellowGrass (V7.0 dead code — compiled but never registered)"},
        BiomeType.GRASSLAND,
        0xFFFF00,           // skyColor
        1.0f,               // temperature
        0.5f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        0,                  // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",      // surfaceBlockA (V7.0 referenced yellow_grass — unregistered custom block)
        "bicbiome:tung_dirt",       // surfaceBlockB
        "bicbiome:yellow_tree",     // treeGeneratorId
        ALL_7_PROFILES,
        null,                       // monsterSpawns (inherited defaults)
        null,                       // creatureSpawns (inherited defaults)
        null,                       // waterCreatureSpawns (inherited defaults)
        ColorScheme.YELLOW,
        -1
    );

    // --- BLUE_JUNGLE ---
    public static final BiomeDefinition BLUE_JUNGLE = new BiomeDefinition(
        "bicbiome:blue_jungle",
        "Blue Jungle",
        new String[]{"BiomeGenBlueJungle (V7.0 dead code — compiled but never registered)"},
        BiomeType.MEGA_JUNGLE,
        0x0000FF,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk (BiomeDecoratorBicBiome default — NOT 50)
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",          // surfaceBlockA (V7.0 referenced blue_grass — unregistered custom block)
        "bicbiome:tung_dirt",           // surfaceBlockB
        "bicbiome:white_huge_tree",     // treeGeneratorId
        ALL_7_PROFILES,
        null,                           // monsterSpawns (inherited defaults)
        NO_SPAWNS,                      // creatureSpawns
        null,                           // waterCreatureSpawns (inherited defaults)
        ColorScheme.BLUE,
        -1
    );

    // --- GREEN_JUNGLE ---
    public static final BiomeDefinition GREEN_JUNGLE = new BiomeDefinition(
        "bicbiome:green_jungle",
        "Green Jungle",
        new String[]{"BiomeGenGreenJungle (V7.0 dead code — compiled but never registered)"},
        BiomeType.MEGA_JUNGLE,
        0x66CC00,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk (BiomeDecoratorBicBiome default — NOT 50)
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",          // surfaceBlockA (V7.0 referenced green_grass — unregistered custom block)
        "bicbiome:tung_dirt",           // surfaceBlockB
        "bicbiome:yellow_huge_tree",    // treeGeneratorId
        ALL_7_PROFILES,
        null,                           // monsterSpawns (inherited defaults)
        NO_SPAWNS,                      // creatureSpawns
        null,                           // waterCreatureSpawns (inherited defaults)
        ColorScheme.GREEN,
        -1
    );

    // --- ORANGE_JUNGLE ---
    public static final BiomeDefinition ORANGE_JUNGLE = new BiomeDefinition(
        "bicbiome:orange_jungle",
        "Orange Jungle",
        new String[]{"BiomeGenOrangeJungle (V7.0 dead code — compiled but never registered)"},
        BiomeType.MEGA_JUNGLE,
        0xFF6600,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk (BiomeDecoratorBicBiome default — NOT 50)
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",          // surfaceBlockA (V7.0 referenced orange_grass — unregistered custom block)
        "bicbiome:tung_dirt",           // surfaceBlockB
        "bicbiome:nether_huge_tree",    // treeGeneratorId
        ALL_7_PROFILES,
        null,                           // monsterSpawns (inherited defaults)
        NO_SPAWNS,                      // creatureSpawns
        null,                           // waterCreatureSpawns (inherited defaults)
        ColorScheme.ORANGE,
        -1
    );

    // --- PURPLE_JUNGLE ---
    public static final BiomeDefinition PURPLE_JUNGLE = new BiomeDefinition(
        "bicbiome:purple_jungle",
        "Purple Jungle",
        new String[]{"BiomeGenPurpleJungle (V7.0 dead code — compiled but never registered)"},
        BiomeType.MEGA_JUNGLE,
        0xCC33FF,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk (BiomeDecoratorBicBiome default — NOT 50)
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",          // surfaceBlockA (V7.0 referenced purple_grass — unregistered custom block)
        "bicbiome:tung_dirt",           // surfaceBlockB
        "bicbiome:purple_huge_tree",    // treeGeneratorId
        ALL_7_PROFILES,
        null,                           // monsterSpawns (inherited defaults)
        NO_SPAWNS,                      // creatureSpawns
        null,                           // waterCreatureSpawns (inherited defaults)
        ColorScheme.PURPLE,
        -1
    );

    // --- RED_JUNGLE ---
    public static final BiomeDefinition RED_JUNGLE = new BiomeDefinition(
        "bicbiome:red_jungle",
        "Red Jungle",
        new String[]{"BiomeGenRedJungle (V7.0 dead code — compiled but never registered)"},
        BiomeType.MEGA_JUNGLE,
        0x993300,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk (BiomeDecoratorBicBiome default — NOT 50)
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",          // surfaceBlockA (V7.0 referenced red_grass — unregistered custom block)
        "bicbiome:tung_dirt",           // surfaceBlockB
        "bicbiome:nether_huge_tree",    // treeGeneratorId
        ALL_7_PROFILES,
        null,                           // monsterSpawns (inherited defaults)
        NO_SPAWNS,                      // creatureSpawns
        null,                           // waterCreatureSpawns (inherited defaults)
        ColorScheme.RED,
        -1
    );

    // --- YELLOW_JUNGLE ---
    public static final BiomeDefinition YELLOW_JUNGLE = new BiomeDefinition(
        "bicbiome:yellow_jungle",
        "Yellow Jungle",
        new String[]{"BiomeGenYellowJungle (V7.0 dead code — compiled but never registered)"},
        BiomeType.MEGA_JUNGLE,
        0xFFFF00,           // skyColor
        1.6f,               // temperature
        3.0f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        80,                 // treesPerChunk
        2,                  // flowersPerChunk (BiomeDecoratorBicBiome default — not overridden in original)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        0,                  // deadBushPerChunk
        0,                  // mushroomsPerChunk
        0,                  // reedsPerChunk (BiomeDecoratorBicBiome default — NOT 50)
        1,                  // clayPerChunk (BiomeDecoratorBicBiome default)
        0,                  // waterLilyPerChunk
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        true,               // hasVines (50 vine iterations at y=64)
        "bicbiome:tung_grass",          // surfaceBlockA (V7.0 referenced yellow_grass — unregistered custom block)
        "bicbiome:tung_dirt",           // surfaceBlockB
        "bicbiome:yellow_huge_tree",    // treeGeneratorId
        ALL_7_PROFILES,
        null,                           // monsterSpawns (inherited defaults)
        NO_SPAWNS,                      // creatureSpawns
        null,                           // waterCreatureSpawns (inherited defaults)
        ColorScheme.YELLOW,
        -1
    );

    // --- DEAD_CODE_SWAMP ---
    // BiomeGenSwamp: white sky, tung_grass surface, vanilla swamp trees.
    public static final BiomeDefinition DEAD_CODE_SWAMP = new BiomeDefinition(
        "bicbiome:dead_code_swamp",
        "Tung Swamp",
        new String[]{"BiomeGenSwamp (V7.0 dead code — compiled but never registered)"},
        BiomeType.SWAMP,
        0xFFFFFF,           // skyColor
        1.0f,               // temperature
        0.5f,               // rainfall
        false,              // enableSnow
        false,              // disableRain
        2,                  // treesPerChunk (original BiomeGenSwamp)
        -999,               // flowersPerChunk (original BiomeGenSwamp — none)
        1,                  // grassPerChunk (BiomeDecoratorBicBiome default)
        1,                  // deadBushPerChunk (original BiomeGenSwamp)
        8,                  // mushroomsPerChunk (original BiomeGenSwamp)
        10,                 // reedsPerChunk (original BiomeGenSwamp)
        1,                  // clayPerChunk (original BiomeGenSwamp)
        4,                  // waterLilyPerChunk (original BiomeGenSwamp)
        0,                  // cactiPerChunk
        0,                  // bigMushroomsPerChunk
        false,              // hasVines
        "bicbiome:tung_grass",      // surfaceBlockA
        "bicbiome:tung_dirt",       // surfaceBlockB
        null,                       // treeGeneratorId (vanilla swamp tree)
        ALL_7_PROFILES,
        null,                       // monsterSpawns (inherited defaults)
        null,                       // creatureSpawns (inherited defaults)
        null,                       // waterCreatureSpawns (inherited defaults)
        ColorScheme.TUNG,
        -1
    );


    // =====================================================================================
    //  ALL DEFINITIONS — master array for iteration
    // =====================================================================================

    public static final BiomeDefinition[] ALL = {
        // Grassland / Open Land
        TUNG_BASE, TUNG_MEADOW, TUNG_SLAND, TUNG_SAVANNA, TUNG_GHILLS,
        // Forest
        TUNG_SFOREST, TUNG_BTFOREST, TUNG_ATWOODS, TUNG_FHILLS, TUNG_GLACIER,
        SYELLOW_FOREST, SWINTER,
        // Hills / Mountain
        TUNG_TMOUNTAIN, TUNG_DMOUNTAIN,
        // Swamp
        TUNG_GSWAMP,
        // Jungle
        TUNG_JUNGLE,
        // Mega Jungle
        TUNG_MEGA_JUNGLE, NETHER_MEGA_JUNGLE, GLASS_MEGA_JUNGLE,
        PURPLE_MEGA_JUNGLE, WHITE_MEGA_JUNGLE, YELLOW_MEGA_JUNGLE,
        SBIG_JUNGLE, SSNOW_BIG_JUNGLE, SALL_TREES,
        // Rainforest / Island
        TUNG_RAINFOREST, TUNG_FISLAND,
        // Wasteland
        TUNG_WLAND,
        // Death / Nether
        TUNG_DEATH,
        // Geometric — Pillar
        TUNG_PILLAR, NETHER_PILLAR, GLASS_PILLAR,
        PURPLE_PILLAR, WHITE_PILLAR, YELLOW_PILLAR,
        // Geometric — Triangle
        TUNG_TRIANGLE, NETHER_TRIANGLE, GLASS_TRIANGLE,
        PURPLE_TRIANGLE, WHITE_TRIANGLE, YELLOW_TRIANGLE,
        // Dead Code — Color Variants (V7.0 compiled but never registered; 13 entries)
        BLUE_GRASS, GREEN_GRASS, ORANGE_GRASS, PURPLE_GRASS, RED_GRASS, YELLOW_GRASS,
        BLUE_JUNGLE, GREEN_JUNGLE, ORANGE_JUNGLE, PURPLE_JUNGLE, RED_JUNGLE, YELLOW_JUNGLE,
        DEAD_CODE_SWAMP
    };

    /**
     * The 19 archetype definitions that are actually registered as biomes.
     * This is the single source of truth for which definitions produce biome
     * registrations -- used by ModBiomes for registration and by
     * StructureTagGenerator for tag file generation.
     *
     * Excludes zone-specific color variants (e.g. NETHER_MEGA_JUNGLE) and
     * dead-code variants -- those exist in ALL for zone decoration lookup
     * but are not registered as separate biomes.
     */
    public static final BiomeDefinition[] REGISTERED_ARCHETYPES = {
        TUNG_BASE, TUNG_JUNGLE, TUNG_MEGA_JUNGLE,
        TUNG_SFOREST, TUNG_GSWAMP, TUNG_GHILLS,
        TUNG_TMOUNTAIN, TUNG_DMOUNTAIN, TUNG_PILLAR,
        TUNG_TRIANGLE, TUNG_DEATH, TUNG_FISLAND,
        TUNG_MEADOW, TUNG_SAVANNA, TUNG_WLAND,
        TUNG_GLACIER, TUNG_RAINFOREST, SALL_TREES,
        SWINTER,
    };

    /**
     * Look up a BiomeDefinition by its id.
     *
     * @param id the biome id (e.g. "bicbiome:tung_base")
     * @return the matching definition, or null if not found
     */
    public static BiomeDefinition byId(String id) {
        for (BiomeDefinition def : ALL) {
            if (def.id().equals(id)) {
                return def;
            }
        }
        return null;
    }

    /**
     * Return all definitions matching a given BiomeType archetype.
     *
     * @param type the archetype to filter by
     * @return array of matching definitions (never null, may be empty)
     */
    public static BiomeDefinition[] byType(BiomeType type) {
        int count = 0;
        for (BiomeDefinition def : ALL) {
            if (def.type() == type) count++;
        }
        BiomeDefinition[] result = new BiomeDefinition[count];
        int i = 0;
        for (BiomeDefinition def : ALL) {
            if (def.type() == type) result[i++] = def;
        }
        return result;
    }

    // =====================================================================================
    //  Zone-specific definitions
    // =====================================================================================

    /**
     * Definitions that supply decoration rates for a zone inside a registered archetype:
     * a NETHER zone in a MEGA_JUNGLE biome uses NETHER_MEGA_JUNGLE's sparse vegetation,
     * not the lush Tung archetype. A zone with no entry uses the archetype's own definition.
     *
     * Listed explicitly, not matched by ColorScheme, so a definition's color never decides
     * whether it is reachable. Where several original classes fit one slot, all are listed
     * (primary first) and {@link #forZone(BiomeType, ZoneType, long, int, int)} picks one
     * per zone region.
     */
    private static final Map<BiomeType, Map<ZoneType, List<BiomeDefinition>>> ZONE_VARIANTS = buildZoneVariants();

    private static Map<BiomeType, Map<ZoneType, List<BiomeDefinition>>> buildZoneVariants() {
        Map<BiomeType, Map<ZoneType, List<BiomeDefinition>>> table =
            new EnumMap<BiomeType, Map<ZoneType, List<BiomeDefinition>>>(BiomeType.class);
        ZoneType[] nether = {ZoneType.NETHER, ZoneType.NETHER_HYBRID};
        ZoneType[] glass = {ZoneType.GLASS, ZoneType.GLASS_HYBRID};

        put(table, BiomeType.GRASSLAND, ZoneType.TUNG, TUNG_BASE);
        put(table, BiomeType.GRASSLAND, ZoneType.PURPLE, PURPLE_GRASS);
        put(table, BiomeType.GRASSLAND, ZoneType.YELLOW, YELLOW_GRASS);
        put(table, BiomeType.GRASSLAND, ZoneType.BLUE, BLUE_GRASS);
        put(table, BiomeType.GRASSLAND, ZoneType.GREEN, GREEN_GRASS);
        put(table, BiomeType.GRASSLAND, ZoneType.ORANGE, ORANGE_GRASS);
        put(table, BiomeType.GRASSLAND, ZoneType.RED, RED_GRASS);
        put(table, BiomeType.GRASSLAND, nether, TUNG_SLAND);

        put(table, BiomeType.FOREST, ZoneType.TUNG, TUNG_FHILLS);
        put(table, BiomeType.FOREST, ZoneType.PURPLE, TUNG_BTFOREST);
        put(table, BiomeType.FOREST, ZoneType.WHITE, TUNG_SFOREST);
        put(table, BiomeType.FOREST, ZoneType.YELLOW, SYELLOW_FOREST);
        put(table, BiomeType.FOREST, ZoneType.GREEN, TUNG_ATWOODS);

        put(table, BiomeType.JUNGLE, ZoneType.TUNG, TUNG_JUNGLE);

        put(table, BiomeType.MEGA_JUNGLE, ZoneType.TUNG, TUNG_MEGA_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, ZoneType.PURPLE, PURPLE_MEGA_JUNGLE, PURPLE_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, ZoneType.WHITE, WHITE_MEGA_JUNGLE, SSNOW_BIG_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, ZoneType.YELLOW, YELLOW_MEGA_JUNGLE, YELLOW_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, ZoneType.BLUE, BLUE_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, ZoneType.GREEN, SBIG_JUNGLE, GREEN_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, ZoneType.ORANGE, ORANGE_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, ZoneType.RED, RED_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, nether, NETHER_MEGA_JUNGLE);
        put(table, BiomeType.MEGA_JUNGLE, glass, GLASS_MEGA_JUNGLE);

        put(table, BiomeType.SWAMP, ZoneType.TUNG, DEAD_CODE_SWAMP);
        put(table, BiomeType.SWAMP, ZoneType.GREEN, TUNG_GSWAMP);

        put(table, BiomeType.HILLS, ZoneType.ORANGE, TUNG_GHILLS);
        put(table, BiomeType.MOUNTAIN, ZoneType.TUNG, TUNG_TMOUNTAIN);
        put(table, BiomeType.DESERT_MOUNTAIN, ZoneType.YELLOW, TUNG_DMOUNTAIN);

        put(table, BiomeType.GEOMETRIC_PILLAR, ZoneType.TUNG, TUNG_PILLAR);
        put(table, BiomeType.GEOMETRIC_PILLAR, ZoneType.PURPLE, PURPLE_PILLAR);
        put(table, BiomeType.GEOMETRIC_PILLAR, ZoneType.WHITE, WHITE_PILLAR);
        put(table, BiomeType.GEOMETRIC_PILLAR, ZoneType.YELLOW, YELLOW_PILLAR);
        put(table, BiomeType.GEOMETRIC_PILLAR, nether, NETHER_PILLAR);
        put(table, BiomeType.GEOMETRIC_PILLAR, glass, GLASS_PILLAR);

        put(table, BiomeType.GEOMETRIC_TRIANGLE, ZoneType.TUNG, TUNG_TRIANGLE);
        put(table, BiomeType.GEOMETRIC_TRIANGLE, ZoneType.PURPLE, PURPLE_TRIANGLE);
        put(table, BiomeType.GEOMETRIC_TRIANGLE, ZoneType.WHITE, WHITE_TRIANGLE);
        put(table, BiomeType.GEOMETRIC_TRIANGLE, ZoneType.YELLOW, YELLOW_TRIANGLE);
        put(table, BiomeType.GEOMETRIC_TRIANGLE, nether, NETHER_TRIANGLE);
        put(table, BiomeType.GEOMETRIC_TRIANGLE, glass, GLASS_TRIANGLE);

        put(table, BiomeType.ISLAND, ZoneType.GREEN, TUNG_FISLAND);
        put(table, BiomeType.MEADOW, ZoneType.TUNG, TUNG_MEADOW);
        put(table, BiomeType.SAVANNA, ZoneType.TUNG, TUNG_SAVANNA);
        put(table, BiomeType.WASTELAND, ZoneType.YELLOW, TUNG_WLAND);
        put(table, BiomeType.GLACIER, glass, TUNG_GLACIER);
        put(table, BiomeType.RAINFOREST, ZoneType.PURPLE, TUNG_RAINFOREST);
        put(table, BiomeType.WINTER, ZoneType.WHITE, SWINTER);
        return table;
    }

    private static void put(Map<BiomeType, Map<ZoneType, List<BiomeDefinition>>> table,
                            BiomeType archetype, ZoneType zone, BiomeDefinition... candidates) {
        put(table, archetype, new ZoneType[] {zone}, candidates);
    }

    private static void put(Map<BiomeType, Map<ZoneType, List<BiomeDefinition>>> table,
                            BiomeType archetype, ZoneType[] zones, BiomeDefinition... candidates) {
        Map<ZoneType, List<BiomeDefinition>> byZone = table.get(archetype);
        if (byZone == null) {
            byZone = new EnumMap<ZoneType, List<BiomeDefinition>>(ZoneType.class);
            table.put(archetype, byZone);
        }
        List<BiomeDefinition> list = Collections.unmodifiableList(Arrays.asList(candidates.clone()));
        for (ZoneType zone : zones) {
            if (byZone.put(zone, list) != null) {
                throw new IllegalStateException("Duplicate zone slot " + archetype + ":" + zone);
            }
        }
    }

    /**
     * Every definition that supplies decoration for this zone in this archetype, primary
     * first. Empty when the archetype's own definition applies.
     */
    public static List<BiomeDefinition> zoneVariants(BiomeType archetype, ZoneType zone) {
        Map<ZoneType, List<BiomeDefinition>> byZone = ZONE_VARIANTS.get(archetype);
        List<BiomeDefinition> candidates = byZone != null && zone != null ? byZone.get(zone) : null;
        return candidates != null ? candidates : Collections.<BiomeDefinition>emptyList();
    }

    /**
     * The primary definition for a zone in an archetype, or null when the archetype's own
     * definition applies. Ignores alternates; see the positional overload.
     */
    public static BiomeDefinition forZone(BiomeType archetype, ZoneType zone) {
        List<BiomeDefinition> candidates = zoneVariants(archetype, zone);
        return candidates.isEmpty() ? null : candidates.get(0);
    }

    /**
     * The definition for the zone region at this position, or null when the archetype's
     * own definition applies. Slots with alternates pick one per Voronoi zone cell
     * ({@link ZoneResolver#regionVariant}), so a region keeps one choice throughout.
     */
    public static BiomeDefinition forZone(BiomeType archetype, ZoneType zone, long worldSeed, int x, int z) {
        List<BiomeDefinition> candidates = zoneVariants(archetype, zone);
        if (candidates.isEmpty()) return null;
        return candidates.get(ZoneResolver.regionVariant(worldSeed, x, z, candidates.size()));
    }
}
