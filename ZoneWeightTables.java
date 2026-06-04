package com.bicbiomecraft.data;

/**
 * Zone weight distribution tables derived from original V7.0 BiomeGen class inventory.
 *
 * DERIVATION METHODOLOGY:
 * Each weight table is based on which color variants ACTUALLY EXISTED as active
 * BiomeGen classes in V7.0 for the given archetype. Source: CONTENT_CATALOG.md
 * and BiomeDefinitions.java extraction from xz.java (obfuscated BiomeGenBase).
 *
 * - If ALL 6 color variants existed (Tung/Nether/Glass/Purple/White/Yellow):
 *   distribute roughly evenly across zone types, Tung slightly higher as the
 *   "home" variant. Hybrids fill the gaps.
 *
 * - If only TUNG variant existed: 85-90% TUNG, with small hybrid/exotic chances
 *   as our innovation (completing the original author's unfinished vision).
 *
 * - If a specific non-Tung variant was the SOLE identity (DEATH=Nether,
 *   GLACIER=Glass): heavily favor that specific zone.
 *
 * - Dead-code variants (compiled but never registered) may appear at low weight,
 *   fulfilling what the original author started but never finished.
 *
 * These constants are referenced by BiomeType enum constructors and must be
 * in a separate class because Java enums cannot have static fields that are
 * referenced by enum constant constructors.
 */
final class ZoneWeightTables {

    private ZoneWeightTables() {}

    // -------------------------------------------------------------------------
    // TUNG_DOMINANT — shared by all archetypes that had ONLY a Tung variant
    // -------------------------------------------------------------------------
    // Used by: GRASSLAND, JUNGLE, HILLS, MOUNTAIN, ISLAND, MEADOW, SAVANNA, RAINFOREST
    //
    // Rationale: The original mod shipped ONLY a Tung variant for these archetypes.
    // Dead-code grassland classes (BlueGrass/GreenGrass/OrangeGrass/PurpleGrass/
    // RedGrass/YellowGrass) show the author INTENDED color variation but never
    // finished it. We honor the Tung-dominant identity at 85% while allowing small
    // exotic chances as our extension of the original vision.
    static final ZoneWeight[] TUNG_DOMINANT = {
        new ZoneWeight(ZoneType.TUNG,              0.85),
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.03),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
        new ZoneWeight(ZoneType.PURPLE,            0.03),
        new ZoneWeight(ZoneType.WHITE,             0.03),
        new ZoneWeight(ZoneType.YELLOW,            0.02),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.01),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.01),
    };

    // -------------------------------------------------------------------------
    // FOREST — BiomeGenTungSForest (white trees), BiomeGenTungBTForest,
    //          BiomeGenTungATWoods, BiomeGenTungFHills, BiomeGenSYellowForest
    // -------------------------------------------------------------------------
    // All Tung-only variants. SForest specifically had WHITE trees, SYellowForest
    // had yellow. But no Nether/Glass/Purple/etc. forest classes existed.
    // Slightly more variety than raw TUNG_DOMINANT since the forest archetypes
    // already used mixed tree colors (white, yellow, purple per-biome), suggesting
    // the author wanted forests to feel more colorful.
    static final ZoneWeight[] FOREST = {
        new ZoneWeight(ZoneType.TUNG,              0.80),
        new ZoneWeight(ZoneType.WHITE,             0.04),   // SForest had white trees
        new ZoneWeight(ZoneType.YELLOW,            0.04),   // SYellowForest had yellow trees
        new ZoneWeight(ZoneType.PURPLE,            0.04),   // BTForest had purple ColorScheme
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.03),
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.02),
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.02),
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.01),
    };

    // -------------------------------------------------------------------------
    // MEGA_JUNGLE — had ALL 6 color variants as active BiomeGen classes
    // -------------------------------------------------------------------------
    // Active classes: BiomeGenTTungJungle (153), BiomeGenTNetherJungle (154),
    //   BiomeGenTGlassJungle (155), BiomeGenTPurpleJungle (156),
    //   BiomeGenTWhiteJungle (157), BiomeGenTYellowJungle (158).
    // Dead code: BiomeGenBlueJungle, GreenJungle, OrangeJungle, PurpleJungle,
    //   RedJungle, YellowJungle (6 more — these were a SECOND set, overlapping
    //   with the active typed jungles).
    //
    // Rationale: 6 active variants means this archetype was DESIGNED for full
    // color diversity. Tung gets a modest lead as the "default" variant; the
    // other 5 are distributed roughly evenly. Hybrids fill small gaps for
    // transition variety.
    static final ZoneWeight[] MEGA_JUNGLE = {
        new ZoneWeight(ZoneType.TUNG,              0.25),   // BiomeGenTTungJungle
        new ZoneWeight(ZoneType.NETHER,            0.16),   // BiomeGenTNetherJungle
        new ZoneWeight(ZoneType.GLASS,             0.13),   // BiomeGenTGlassJungle
        new ZoneWeight(ZoneType.PURPLE,            0.14),   // BiomeGenTPurpleJungle
        new ZoneWeight(ZoneType.WHITE,             0.12),   // BiomeGenTWhiteJungle
        new ZoneWeight(ZoneType.YELLOW,            0.11),   // BiomeGenTYellowJungle
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.04),   // transition regions
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.03),   // transition regions
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.01),   // innovation: rare crystal patches
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.01),   // innovation: rare mushroom patches
    };

    // -------------------------------------------------------------------------
    // GEOMETRIC_PILLAR — had ALL 6 color variants as active BiomeGen classes
    // -------------------------------------------------------------------------
    // Active classes: BiomeGenTungPillar (160), BiomeGenNetherPillar (161),
    //   BiomeGenGlassPillar (162), BiomeGenPurplePillar (163),
    //   BiomeGenWhitePillar (164), BiomeGenYellowPillar (165).
    //
    // Rationale: Identical color distribution to MEGA_JUNGLE — all 6 variants
    // existed. Geometric biomes were the most "showcase" biomes, meant to
    // demonstrate all color themes equally. More even distribution than jungle.
    static final ZoneWeight[] GEOMETRIC_PILLAR = {
        new ZoneWeight(ZoneType.TUNG,              0.22),   // BiomeGenTungPillar
        new ZoneWeight(ZoneType.NETHER,            0.17),   // BiomeGenNetherPillar
        new ZoneWeight(ZoneType.GLASS,             0.16),   // BiomeGenGlassPillar
        new ZoneWeight(ZoneType.PURPLE,            0.16),   // BiomeGenPurplePillar
        new ZoneWeight(ZoneType.WHITE,             0.15),   // BiomeGenWhitePillar
        new ZoneWeight(ZoneType.YELLOW,            0.14),   // BiomeGenYellowPillar
    };

    // -------------------------------------------------------------------------
    // GEOMETRIC_TRIANGLE — had ALL 6 color variants as active BiomeGen classes
    // -------------------------------------------------------------------------
    // Active classes: BiomeGenTungTriangle (166), BiomeGenNetherTriangle (167),
    //   BiomeGenGlassTriangle (168), BiomeGenPurpleTriangle (169),
    //   BiomeGenWhiteTriangle (170), BiomeGenYellowTriangle (171).
    //
    // Rationale: Same as PILLAR — all 6 existed, evenly distributed.
    static final ZoneWeight[] GEOMETRIC_TRIANGLE = {
        new ZoneWeight(ZoneType.TUNG,              0.22),   // BiomeGenTungTriangle
        new ZoneWeight(ZoneType.NETHER,            0.17),   // BiomeGenNetherTriangle
        new ZoneWeight(ZoneType.GLASS,             0.16),   // BiomeGenGlassTriangle
        new ZoneWeight(ZoneType.PURPLE,            0.16),   // BiomeGenPurpleTriangle
        new ZoneWeight(ZoneType.WHITE,             0.15),   // BiomeGenWhiteTriangle
        new ZoneWeight(ZoneType.YELLOW,            0.14),   // BiomeGenYellowTriangle
    };

    // -------------------------------------------------------------------------
    // DEATH — ONLY BiomeGenTungDeath (IDs 139-142), nether surface
    // -------------------------------------------------------------------------
    // The SOLE variant had netherrack/soul_sand surface with death spawns
    // (zombie pigman, ghast, magma cube). This IS a nether biome by identity.
    // Pure NETHER zone is the only valid choice.
    static final ZoneWeight[] DEATH = {
        new ZoneWeight(ZoneType.NETHER, 1.0),
    };

    // -------------------------------------------------------------------------
    // GLACIER — ONLY BiomeGenTungGlass (IDs 41), glass/bookshelf surface
    // -------------------------------------------------------------------------
    // Glass surface IS the core identity of this biome — it was the only active
    // class, and its surface blocks were minecraft:glass / minecraft:bookshelf.
    // Heavily favor GLASS and GLASS_HYBRID. Include CRYSTAL (thematic cousin)
    // and WHITE (ice-like feel). Small TUNG presence for grounding contrast.
    // No NETHER — antithetical to the frozen/crystalline aesthetic.
    static final ZoneWeight[] GLACIER = {
        new ZoneWeight(ZoneType.GLASS,             0.45),   // BiomeGenTungGlass — core identity
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.20),   // transition: glass + tung grass mix
        new ZoneWeight(ZoneType.CRYSTAL,           0.12),   // thematic cousin: quartz surfaces
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.08),   // transition: crystal + tung grass
        new ZoneWeight(ZoneType.WHITE,             0.08),   // ice-like: white trees on tung grass
        new ZoneWeight(ZoneType.TUNG,              0.04),   // small grounding contrast
        new ZoneWeight(ZoneType.PURPLE,            0.02),   // rare mystical accent
        new ZoneWeight(ZoneType.YELLOW,            0.01),   // trace variety
    };

    // -------------------------------------------------------------------------
    // WINTER — ONLY BiomeGenSWinter (IDs 145), TUNG surface with WHITE trees
    // -------------------------------------------------------------------------
    // Had normal tung_grass surface (NOT glass) but specifically white trees.
    // The biome's identity is snowy/ethereal — split between TUNG base and WHITE
    // tree dominance. No GLASS (that's GLACIER's territory). CRYSTAL for rare
    // frozen-ground patches. Small PURPLE for mystical winter feeling.
    static final ZoneWeight[] WINTER = {
        new ZoneWeight(ZoneType.TUNG,              0.50),   // BiomeGenSWinter — tung grass surface
        new ZoneWeight(ZoneType.WHITE,             0.30),   // white trees were the signature
        new ZoneWeight(ZoneType.CRYSTAL,           0.06),   // rare frozen quartz ground patches
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.05),   // mixed crystal + tung transition
        new ZoneWeight(ZoneType.PURPLE,            0.05),   // mystical winter accent
        new ZoneWeight(ZoneType.YELLOW,            0.02),   // trace: golden winter light accent
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),   // trace: frozen mushroom patches
    };

    // -------------------------------------------------------------------------
    // SWAMP — ONLY BiomeGenTungGSwamp (IDs 45), dead code BiomeGenSwamp
    // -------------------------------------------------------------------------
    // Only Tung variant existed (tung_grass surface, swamp trees, lilypads,
    // mushrooms=8, reeds=10). Dead-code BiomeGenSwamp was identical behavior.
    // Swamps thematically fit MUSHROOM zones (mycelium, mooshrooms) better than
    // other exotics. No GLASS/CRYSTAL — too clean for swamps.
    static final ZoneWeight[] SWAMP = {
        new ZoneWeight(ZoneType.TUNG,              0.65),   // BiomeGenTungGSwamp — sole active class
        new ZoneWeight(ZoneType.MUSHROOM,          0.10),   // thematic: swamp -> mushroom ecosystem
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.08),   // mixed: mycelium patches in tung swamp
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.05),   // dead swamp -> nether corruption feel
        new ZoneWeight(ZoneType.PURPLE,            0.04),   // mystical bog accent
        new ZoneWeight(ZoneType.YELLOW,            0.04),   // golden marsh accent
        new ZoneWeight(ZoneType.WHITE,             0.02),   // misty swamp accent
        new ZoneWeight(ZoneType.NETHER,            0.02),   // rare: fully corrupted swamp pocket
    };

    // -------------------------------------------------------------------------
    // WASTELAND — ONLY BiomeGenTungWland (IDs 50), wland_block surface, YELLOW trees
    // -------------------------------------------------------------------------
    // Had unique wland_block surface with yellow trees. The biome's identity is
    // desolate and golden/scorched. TUNG presence reduced vs TUNG_DOMINANT since
    // wland_block is the defining surface. Yellow is prominent (the tree type).
    // NETHER_HYBRID for scorched/corrupted patches. No GLASS/CRYSTAL — too
    // pristine for wasteland.
    static final ZoneWeight[] WASTELAND = {
        new ZoneWeight(ZoneType.TUNG,              0.55),   // BiomeGenTungWland — tung-derived base
        new ZoneWeight(ZoneType.YELLOW,            0.22),   // yellow trees were the signature
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.10),   // scorched/corrupted wasteland patches
        new ZoneWeight(ZoneType.NETHER,            0.05),   // rare: fully nether-blighted pocket
        new ZoneWeight(ZoneType.PURPLE,            0.04),   // trace: withered mystical zones
        new ZoneWeight(ZoneType.WHITE,             0.02),   // trace: bleached/ashen patches
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.02),   // trace: decay/fungal patches
    };

    // -------------------------------------------------------------------------
    // ALL_TREES — ONLY BiomeGenSAllTrees (IDs 143), mixed ALL 8 tree types
    // -------------------------------------------------------------------------
    // The most diverse biome in the original mod — deliberately mixed all tree
    // families. Its decorator cycled through tung/nether/glass/purple/white/yellow
    // trees. This rainbow identity means zone variety should be HIGH — every zone
    // type is plausible. Roughly even distribution with TUNG as anchor.
    static final ZoneWeight[] ALL_TREES = {
        new ZoneWeight(ZoneType.TUNG,              0.15),   // anchor zone — chromatic grass in this zone
        new ZoneWeight(ZoneType.NETHER,            0.11),   // nether trees were in the mix
        new ZoneWeight(ZoneType.GLASS,             0.11),   // glass trees were in the mix
        new ZoneWeight(ZoneType.PURPLE,            0.13),   // purple trees were in the mix
        new ZoneWeight(ZoneType.WHITE,             0.11),   // white trees were in the mix
        new ZoneWeight(ZoneType.YELLOW,            0.11),   // yellow trees were in the mix
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.06),   // transition variety
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.06),   // transition variety
        new ZoneWeight(ZoneType.CRYSTAL,           0.05),   // innovation: crystal fits rainbow
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.04),   // transition variety
        new ZoneWeight(ZoneType.MUSHROOM,          0.04),   // innovation: mushroom fits rainbow
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.03),   // transition variety
    };

    // -------------------------------------------------------------------------
    // DESERT_MOUNTAIN — chromatic desert, high variety but warm-biased
    // -------------------------------------------------------------------------
    // Original V7.0 only had one variant (purple trees on sand — copy-paste bug).
    // As a CHROMATIC biome, every zone is plausible. Distribution skews warm/dry:
    // YELLOW and NETHER zones are more likely than CRYSTAL or MUSHROOM.
    static final ZoneWeight[] DESERT_MOUNTAIN = {
        new ZoneWeight(ZoneType.TUNG,              0.10),   // chromatic grass on sand
        new ZoneWeight(ZoneType.YELLOW,            0.22),   // golden desert — natural fit
        new ZoneWeight(ZoneType.NETHER,            0.15),   // scorched desert peaks
        new ZoneWeight(ZoneType.NETHER_HYBRID,     0.10),   // partly scorched
        new ZoneWeight(ZoneType.PURPLE,            0.12),   // mystical desert
        new ZoneWeight(ZoneType.WHITE,             0.12),   // bleached/salt flat desert
        new ZoneWeight(ZoneType.GLASS,             0.08),   // crystallized desert
        new ZoneWeight(ZoneType.GLASS_HYBRID,      0.05),   // partly crystallized
        new ZoneWeight(ZoneType.CRYSTAL_HYBRID,    0.03),   // rare frozen peaks
        new ZoneWeight(ZoneType.MUSHROOM_HYBRID,   0.03),   // rare fungal desert
    };
}
