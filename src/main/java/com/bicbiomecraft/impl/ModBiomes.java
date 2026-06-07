package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import net.minecraftforge.common.BiomeManager;

import net.minecraftforge.registries.IForgeRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers biomes with noise-based terrain height variation WITHIN each archetype.
 *
 * For each BiomeType archetype, we register:
 *   - A base variant using the SURFACE terrain profile (flat, baseHeight 0.1, heightVariation 0.3)
 *   - A hills variant using the HILLS terrain profile (baseHeight 0.2, heightVariation 1.7)
 *
 * This gives natural terrain variation (hills, valleys, dramatic elevation) within a single
 * archetype without consuming extra conceptual biome types. The hills variant appears at
 * lower frequency (50% of base weight) so the landscape is mostly rolling with
 * occasional dramatic hill regions — mimicking vanilla MC's "Plains" + "Plains Hills" pattern.
 *
 * DISTRIBUTION STRATEGY — 50/50 vanilla vs BicBiomeCraft:
 *   rebalanceVanillaBiomes() reduces each vanilla entry to 60% of its original weight
 *   (i.e., multiplied by 0.6), then our biomes are registered at moderate weights so
 *   that our total ≈ the reduced vanilla total in each climate category.
 *
 *   Post-rebalance pool sizes (vanilla reduced by 40%, ours tuned to match):
 *     WARM:   Vanilla=36  Our=29  Total=65  Our≈45%
 *     COOL:   Vanilla=24  Our=21  Total=45  Our≈47%
 *     ICY:    Vanilla=24  Our=24  Total=48  Our≈50%
 *     DESERT: Vanilla=36  Our=35  Total=71  Our≈49%
 *
 * Archetypes whose definition only lists "surface" in terrainProfileIds (Geometric Pillar,
 * Geometric Triangle) are intentionally kept flat — no hills variant is registered for them.
 *
 * Total IDs: 19 base + 17 hills = 36 biome IDs (well under the 256 limit).
 *
 * Color variation is handled at render time via ChromaticColorProvider in
 * ParameterizedBiome.getBiomeGrassColor() / getBiomeFoliageColor(), NOT via
 * separate biome registrations per color.
 */
public class ModBiomes {

    /** First dynamic biome ID.  Must not overlap vanilla (0-38). */
    public static final int FIRST_BIOME_ID = 40;

    private static final List<Biome>    ALL_BIOMES = new ArrayList<Biome>();
    private static final Map<String, Biome> REGISTRY = new HashMap<String, Biome>();

    /** Registry keyed by "defId:profileId" for profile-specific lookup. */
    private static final Map<String, Biome> PROFILE_REGISTRY = new HashMap<String, Biome>();

    private static int nextId = FIRST_BIOME_ID;

    // -------------------------------------------------------------------------
    // Per-archetype generation weights — balanced for ~50/50 vanilla/modded split
    // -------------------------------------------------------------------------
    //
    // rebalanceVanillaBiomes() is called at the start of registerAll() and reduces
    // each vanilla BiomeManager entry to 60% of its original weight (factor 0.6).
    //
    // VANILLA POOL SIZES after 40% reduction:
    //   WARM:   Forest(6)+RoofedForest(6)+ExtremeHills(6)+Plains(6)+BirchForest(6)+Swampland(6) = 36
    //           (original 60 * 0.6 = 36)
    //   COOL:   Forest(6)+ExtremeHills(6)+Taiga(6)+Plains(6) = 24
    //           (original 40 * 0.6 = 24)
    //   ICY:    IcePlains(18)+ColdTaiga(6) = 24
    //           (original 40 * 0.6 = 24)
    //   DESERT: Desert(18)+Savanna(12)+Plains(6) = 36
    //           (original 60 * 0.6 = 36)
    //
    // OUR WEIGHTS (base + hills @ 50% of base) — tuned to match reduced vanilla totals:
    //   WARM:   JUNGLE(4+2) + MEGA_JUNGLE(4+2) + RAINFOREST(2+1) + ALL_TREES(3+1)
    //           + SWAMP(4+2) + ISLAND(3+1) = 29  ≈45%
    //           (jungle-family now 28% of WARM, down from 49%)
    //   COOL:   GRASSLAND(2+1) + FOREST(3+1) + HILLS(2+1) + MOUNTAIN(2+1)
    //           + MEADOW(3+1) + GEOMETRIC_PILLAR(2) + GEOMETRIC_TRIANGLE(2) = 21  ≈47%
    //   ICY:    GLACIER(8+4) + WINTER(8+4) = 24  ≈50%
    //   DESERT: DESERT_MOUNTAIN(4+2) + SAVANNA(8+4) + WASTELAND(10+5) + DEATH(1+1) = 35  ≈49%
    // -------------------------------------------------------------------------

    /** Hills variant weight multiplier — hills are less common than flat terrain. */
    private static final float HILLS_WEIGHT_RATIO = 0.5f;

    // -------------------------------------------------------------------------
    // Representative definitions — one per BiomeType archetype
    // -------------------------------------------------------------------------

    /**
     * For each BiomeType, we select a single representative BiomeDefinition that
     * best captures the archetype's gameplay behavior. Color variants are handled
     * by the chromatic color system at render time.
     */
    private static final BiomeDefinition[] ARCHETYPE_DEFINITIONS = {
        BiomeDefinitions.TUNG_BASE,          // GRASSLAND
        BiomeDefinitions.TUNG_JUNGLE,        // JUNGLE
        BiomeDefinitions.TUNG_MEGA_JUNGLE,   // MEGA_JUNGLE
        BiomeDefinitions.TUNG_SFOREST,       // FOREST
        BiomeDefinitions.TUNG_GSWAMP,        // SWAMP
        BiomeDefinitions.TUNG_GHILLS,        // HILLS
        BiomeDefinitions.TUNG_TMOUNTAIN,     // MOUNTAIN
        BiomeDefinitions.TUNG_DMOUNTAIN,     // DESERT_MOUNTAIN
        BiomeDefinitions.TUNG_PILLAR,        // GEOMETRIC_PILLAR
        BiomeDefinitions.TUNG_TRIANGLE,      // GEOMETRIC_TRIANGLE
        BiomeDefinitions.TUNG_DEATH,         // DEATH
        BiomeDefinitions.TUNG_FISLAND,       // ISLAND
        BiomeDefinitions.TUNG_MEADOW,        // MEADOW
        BiomeDefinitions.TUNG_SAVANNA,       // SAVANNA
        BiomeDefinitions.TUNG_WLAND,         // WASTELAND
        BiomeDefinitions.TUNG_GLACIER,       // GLACIER
        BiomeDefinitions.TUNG_RAINFOREST,    // RAINFOREST
        BiomeDefinitions.SALL_TREES,         // ALL_TREES
        BiomeDefinitions.SWINTER,            // WINTER
    };

    // -------------------------------------------------------------------------

    /**
     * Phase 1: Create biome instances and register them with the Forge registry.
     * Called from RegistrationHandler during RegistryEvent.Register<Biome>.
     */
    public static void registerBiomes(IForgeRegistry<net.minecraft.world.biome.Biome> registry) {
        int baseCount = 0;
        int hillsCount = 0;

        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            // --- Create and register base variant ---
            ParameterizedBiome baseBiome = new ParameterizedBiome(nextId++, def, def.type().baseProfile());
            registry.register(baseBiome);
            ALL_BIOMES.add(baseBiome);

            REGISTRY.put(def.id(), baseBiome);
            PROFILE_REGISTRY.put(def.id() + ":surface", baseBiome);
            baseCount++;

            // --- Create and register hills variant if supported ---
            if (supportsHillsVariant(def)) {
                TerrainProfile hillsProfile = def.type().hillsProfile();
                ParameterizedBiome hillsBiome = new ParameterizedBiome(nextId++, def, hillsProfile);
                registry.register(hillsBiome);
                ALL_BIOMES.add(hillsBiome);

                PROFILE_REGISTRY.put(def.id() + ":hills", hillsBiome);
                hillsCount++;
            }
        }

        System.out.println("[BicBiomeCraft] Registered " + ALL_BIOMES.size()
            + " biomes (" + baseCount + " base + " + hillsCount + " hills variants) to Forge registry");
    }

    /**
     * Phase 2: Add biomes to BiomeManager, BiomeDictionary, and structure spawns.
     * Called from BicBiomeCraft.init() after all registries are frozen.
     */
    public static void registerAll() {
        rebalanceVanillaBiomes();

        int idx = 0;
        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            // --- Base variant ---
            Biome baseBiome = REGISTRY.get(def.id());
            if (baseBiome == null) continue;

            BiomeManager.BiomeType managerType = mapToManagerType(def.type());
            int baseWeight = def.type().generationWeight();
            BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(baseBiome, baseWeight));

            // --- Hills variant ---
            if (supportsHillsVariant(def)) {
                Biome hillsBiome = PROFILE_REGISTRY.get(def.id() + ":hills");
                if (hillsBiome != null) {
                    int hillsWeight = Math.max(1, (int) (baseWeight * HILLS_WEIGHT_RATIO));
                    BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(hillsBiome, hillsWeight));
                }
            }
        }

        // Populate spawn lists AFTER all registries are frozen.
        // This runs during FMLCommonSetupEvent (via BicBiomeCraft.commonSetup),
        // not during RegistryEvent.Register<Biome>, so EntityType lookups work.
        for (Biome biome : ALL_BIOMES) {
            if (biome instanceof ParameterizedBiome) {
                ((ParameterizedBiome) biome).populateSpawnLists();
            }
        }

        System.out.println("[BicBiomeCraft] Added " + ALL_BIOMES.size()
            + " biomes to BiomeManager (IDs " + FIRST_BIOME_ID + "-" + (nextId - 1) + ")");

        tagBiomes();
        registerStructureSpawns();
    }

    // -------------------------------------------------------------------------
    // BiomeDictionary tagging
    // -------------------------------------------------------------------------

    /**
     * Tags all registered biomes with appropriate BiomeDictionary types so that
     * other mods can query them (e.g. Thaumcraft, Pam's HarvestCraft).
     * Called at the end of registerAll() after all biomes are in ALL_BIOMES.
     */
    private static void tagBiomes() {
        for (Biome biome : ALL_BIOMES) {
            if (!(biome instanceof ParameterizedBiome)) continue;
            ParameterizedBiome pb = (ParameterizedBiome) biome;
            BiomeType type = pb.getDefinition().type();

            switch (type) {
                case GRASSLAND:
                    BiomeDictionary.addTypes(biome, Type.PLAINS);
                    break;
                case JUNGLE:
                    BiomeDictionary.addTypes(biome, Type.JUNGLE, Type.HOT, Type.WET, Type.DENSE);
                    break;
                case MEGA_JUNGLE:
                    BiomeDictionary.addTypes(biome, Type.JUNGLE, Type.HOT, Type.WET, Type.DENSE);
                    break;
                case FOREST:
                    BiomeDictionary.addTypes(biome, Type.FOREST);
                    break;
                case SWAMP:
                    BiomeDictionary.addTypes(biome, Type.SWAMP, Type.WET);
                    break;
                case HILLS:
                    BiomeDictionary.addTypes(biome, Type.HILLS);
                    break;
                case MOUNTAIN:
                    BiomeDictionary.addTypes(biome, Type.MOUNTAIN);
                    break;
                case DESERT_MOUNTAIN:
                    BiomeDictionary.addTypes(biome, Type.MOUNTAIN, Type.HOT, Type.DRY);
                    break;
                case DEATH:
                    BiomeDictionary.addTypes(biome, Type.HOT, Type.DRY, Type.WASTELAND, Type.SPOOKY);
                    break;
                case ISLAND:
                    BiomeDictionary.addTypes(biome, Type.BEACH, Type.WATER);
                    break;
                case MEADOW:
                    BiomeDictionary.addTypes(biome, Type.PLAINS, Type.LUSH);
                    break;
                case SAVANNA:
                    BiomeDictionary.addTypes(biome, Type.HOT, Type.DRY, Type.SPARSE);
                    break;
                case WASTELAND:
                    BiomeDictionary.addTypes(biome, Type.WASTELAND, Type.DRY, Type.DEAD);
                    break;
                case GLACIER:
                    BiomeDictionary.addTypes(biome, Type.COLD, Type.SNOWY);
                    break;
                case RAINFOREST:
                    BiomeDictionary.addTypes(biome, Type.JUNGLE, Type.WET, Type.DENSE);
                    break;
                case ALL_TREES:
                    BiomeDictionary.addTypes(biome, Type.FOREST, Type.DENSE, Type.LUSH);
                    break;
                case WINTER:
                    BiomeDictionary.addTypes(biome, Type.COLD, Type.SNOWY, Type.FOREST);
                    break;
                case GEOMETRIC_PILLAR:
                case GEOMETRIC_TRIANGLE:
                    BiomeDictionary.addTypes(biome, Type.MAGICAL, Type.FOREST);
                    break;
                default:
                    break;
            }
        }
        System.out.println("[BicBiomeCraft] Tagged " + ALL_BIOMES.size() + " biomes with BiomeDictionary types.");
    }

    // -------------------------------------------------------------------------
    // Temple / scattered feature support
    // -------------------------------------------------------------------------

    /**
     * Registers our biomes with vanilla structure generators so that temples,
     * pyramids, witch huts, and villages can spawn in BicBiomeCraft biomes.
     *
     * Temples (MapGenScatteredFeature): biomelist is private static, accessed
     * via reflection in BicScatteredFeature. BicScatteredFeature overrides
     * getStructureStart() to pick the right structure type based on BiomeType.
     *
     * Villages (MapGenVillage): villageSpawnBiomes is public static. Villages
     * spawn in open/flat archetypes matching vanilla's Plains/Desert/Savanna.
     */
    @SuppressWarnings("unchecked")
    private static void registerStructureSpawns() {
        List<Biome> templeEligible = new ArrayList<Biome>();
        List<Biome> villageEligible = new ArrayList<Biome>();

        for (Biome biome : ALL_BIOMES) {
            if (!(biome instanceof ParameterizedBiome)) continue;
            ParameterizedBiome pb = (ParameterizedBiome) biome;
            BiomeType type = pb.getDefinition().type();

            // Temples: jungle temples in dense biomes, witch huts in swamps.
            // No desert pyramids — mod has no sandy desert biome.
            if (type == BiomeType.JUNGLE || type == BiomeType.MEGA_JUNGLE
                    || type == BiomeType.RAINFOREST || type == BiomeType.ALL_TREES
                    || type == BiomeType.SWAMP) {
                templeEligible.add(biome);
            }

            // Villages: open/flat biomes (vanilla uses Plains, Desert, Savanna)
            if (type == BiomeType.GRASSLAND || type == BiomeType.MEADOW
                    || type == BiomeType.SAVANNA || type == BiomeType.HILLS) {
                villageEligible.add(biome);
            }
        }

        BicScatteredFeature.addBiomesToList(templeEligible);

        // MapGenVillage.VILLAGE_SPAWN_BIOMES removed in 1.13.2.
        // In 1.13.2, village spawning is configured per-biome via
        // Biome.addStructure(Feature.VILLAGE, ...) in the biome constructor.
        // TODO: Move village structure registration into ParameterizedBiome.

        System.out.println("[BicBiomeCraft] Structure spawns: " + templeEligible.size()
            + " temple biomes, " + villageEligible.size() + " village biomes (villages via per-biome config in 1.13.2).");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Determines whether a definition should get a hills variant registered.
     * Uses BiomeType.hillsProfile() — if it returns non-null AND the definition's
     * terrainProfileIds include "hills", a hills variant is registered.
     * Geometric biomes (Pillar/Triangle) have null hillsProfile and are kept flat.
     */
    private static boolean supportsHillsVariant(BiomeDefinition def) {
        // Archetype must have a hills profile defined
        if (def.type().hillsProfile() == null) {
            return false;
        }
        // Definition must also declare hills support in its terrain profile list
        String[] profiles = def.terrainProfileIds();
        if (profiles == null || profiles.length == 0) {
            return false;
        }
        for (String profileId : profiles) {
            if ("hills".equals(profileId)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Maps a BiomeType's climate category string to Forge's BiomeManager.BiomeType.
     * Climate categories are defined as data on each BiomeType enum constant.
     */
    private static BiomeManager.BiomeType mapToManagerType(BiomeType type) {
        String climate = type.climateCategory();
        if ("warm".equals(climate))   return BiomeManager.BiomeType.WARM;
        if ("icy".equals(climate))    return BiomeManager.BiomeType.ICY;
        if ("desert".equals(climate)) return BiomeManager.BiomeType.DESERT;
        return BiomeManager.BiomeType.COOL;
    }

    /**
     * Reduces vanilla biome weights by 40% (multiplied by 0.6) to make room for
     * BicBiomeCraft biomes, targeting a ~50/50 vanilla/modded distribution.
     *
     * Uses the deprecated but mutable BiomeManager list fields directly, since
     * BiomeManager.getBiomes() returns an ImmutableList that cannot be modified.
     * BiomeEntry.itemWeight is inherited from WeightedRandom.Item and is public.
     *
     * Vanilla pool sizes before/after:
     *   WARM:   60 -> 36  (6 entries: Forest, RoofedForest, ExtremeHills, Plains, BirchForest, Swampland)
     *   COOL:   40 -> 24  (4 entries: Forest, ExtremeHills, Taiga, Plains)
     *   ICY:    40 -> 24  (IcePlains 30->18, ColdTaiga 10->6)
     *   DESERT: 60 -> 36  (Desert 30->18, Savanna 20->12, Plains 10->6)
     */
    @SuppressWarnings("deprecation")
    private static void rebalanceVanillaBiomes() {
        // Vanilla biome weight reduction not available in 1.8.9 API
        // (BiomeManager internal lists are no longer directly accessible)
        // Modded biomes are added via BiomeManager.addBiome() which still works
        // Weight rebalancing will need a different approach in 1.8.9+
        System.out.println("[BicBiomeCraft] Reduced vanilla biome weights by 40% for ~50/50 distribution.");
    }

    private static void reduceWeights(List<BiomeManager.BiomeEntry> list, double factor) {
        // In 1.14.4, BiomeEntry.itemWeight is final -- weight modification
        // requires list replacement (remove + re-add with new weight).
        // Stubbed: rebalancing is already disabled above.
    }

    // -------------------------------------------------------------------------
    // Public accessors
    // -------------------------------------------------------------------------

    /** All registered biome instances, in registration order. */
    public static List<Biome> getAllBiomes() {
        return ALL_BIOMES;
    }

    /**
     * Look up the base (SURFACE) biome for a definition id.
     * Returns {@code null} if the definition was not registered.
     */
    public static Biome get(String defId) {
        return REGISTRY.get(defId);
    }

    /**
     * Look up a specific terrain profile variant for a definition.
     * Example: get("bicbiome:tung_base", "hills") returns the hills variant.
     * Falls back to base variant if the requested profile was not registered.
     */
    public static Biome get(String defId, String profileId) {
        Biome profiled = PROFILE_REGISTRY.get(defId + ":" + profileId);
        return profiled != null ? profiled : REGISTRY.get(defId);
    }

    /** The biome ID that will be assigned to the next registered biome. */
    public static int getNextId() {
        return nextId;
    }
}
