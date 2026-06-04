package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import net.minecraftforge.common.BiomeManager;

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
 *     WARM:   Vanilla=36  Our=35  Total=71  Our≈49%
 *     COOL:   Vanilla=24  Our=26  Total=50  Our≈52%
 *     ICY:    Vanilla=24  Our=24  Total=48  Our≈50%
 *     DESERT: Vanilla=36  Our=36  Total=72  Our≈50%
 *
 * Archetypes whose definition only lists "surface" in terrainProfileIds (Geometric Pillar,
 * Geometric Triangle) are intentionally kept flat — no hills variant is registered for them.
 *
 * Total IDs: 18 base + 16 hills = 34 biome IDs (well under the 256 limit).
 *
 * Color variation is handled at render time via ChromaticColorProvider in
 * ParameterizedBiome.getBiomeGrassColor() / getBiomeFoliageColor(), NOT via
 * separate biome registrations per color.
 */
public class ModBiomes {

    /** First dynamic biome ID.  Must not overlap vanilla (0-38). */
    public static final int FIRST_BIOME_ID = 40;

    private static final List<BiomeGenBase>    ALL_BIOMES = new ArrayList<BiomeGenBase>();
    private static final Map<String, BiomeGenBase> REGISTRY = new HashMap<String, BiomeGenBase>();

    /** Registry keyed by "defId:profileId" for profile-specific lookup. */
    private static final Map<String, BiomeGenBase> PROFILE_REGISTRY = new HashMap<String, BiomeGenBase>();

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
    //           + MEADOW(3+1) + GEOMETRIC×2(2) = 20  ≈45%
    //   ICY:    GLACIER(8+4) + WINTER(8+4) = 24  ≈50%
    //   DESERT: SAVANNA(8+4) + WASTELAND(10+5) + DEATH(6+3) = 36  ≈50%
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

    public static void registerAll() {
        rebalanceVanillaBiomes();

        int baseCount = 0;
        int hillsCount = 0;

        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            if (nextId >= 256) {
                System.err.println("[BicBiomeCraft] Biome ID limit reached (256). Skipping: "
                    + def.id());
                continue;
            }

            // --- Register base variant (SURFACE) ---
            ParameterizedBiome baseBiome = new ParameterizedBiome(nextId++, def, TerrainProfile.SURFACE);
            ALL_BIOMES.add(baseBiome);

            BiomeManager.BiomeType managerType = mapToManagerType(def.type());
            int baseWeight = getBaseWeight(def.type());
            BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(baseBiome, baseWeight));

            REGISTRY.put(def.id(), baseBiome);
            PROFILE_REGISTRY.put(def.id() + ":surface", baseBiome);
            baseCount++;

            // --- Register hills variant if the definition supports it ---
            if (supportsHillsVariant(def)) {
                if (nextId >= 256) {
                    System.err.println("[BicBiomeCraft] Biome ID limit reached (256). "
                        + "Skipping hills variant for: " + def.id());
                    continue;
                }

                TerrainProfile hillsProfile = getHillsProfileForArchetype(def.type());
                ParameterizedBiome hillsBiome = new ParameterizedBiome(nextId++, def, hillsProfile);
                ALL_BIOMES.add(hillsBiome);

                // Hills variant weight is proportional to its base, keeping the ratio consistent
                int hillsWeight = Math.max(1, (int) (baseWeight * HILLS_WEIGHT_RATIO));
                BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(hillsBiome, hillsWeight));

                PROFILE_REGISTRY.put(def.id() + ":hills", hillsBiome);
                hillsCount++;
            }
        }

        System.out.println("[BicBiomeCraft] Registered " + ALL_BIOMES.size()
            + " biomes (" + baseCount + " base + " + hillsCount + " hills variants, "
            + "IDs " + FIRST_BIOME_ID + "-" + (nextId - 1) + ")");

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
        for (BiomeGenBase biome : ALL_BIOMES) {
            if (!(biome instanceof ParameterizedBiome)) continue;
            ParameterizedBiome pb = (ParameterizedBiome) biome;
            BiomeType type = pb.getDefinition().type();

            switch (type) {
                case GRASSLAND:
                    BiomeDictionary.registerBiomeType(biome, Type.PLAINS);
                    break;
                case JUNGLE:
                    BiomeDictionary.registerBiomeType(biome, Type.JUNGLE, Type.HOT, Type.WET, Type.DENSE);
                    break;
                case MEGA_JUNGLE:
                    BiomeDictionary.registerBiomeType(biome, Type.JUNGLE, Type.HOT, Type.WET, Type.DENSE);
                    break;
                case FOREST:
                    BiomeDictionary.registerBiomeType(biome, Type.FOREST);
                    break;
                case SWAMP:
                    BiomeDictionary.registerBiomeType(biome, Type.SWAMP, Type.WET);
                    break;
                case HILLS:
                    BiomeDictionary.registerBiomeType(biome, Type.HILLS);
                    break;
                case MOUNTAIN:
                    BiomeDictionary.registerBiomeType(biome, Type.MOUNTAIN);
                    break;
                case DESERT_MOUNTAIN:
                    BiomeDictionary.registerBiomeType(biome, Type.MOUNTAIN, Type.HOT, Type.DRY);
                    break;
                case DEATH:
                    BiomeDictionary.registerBiomeType(biome, Type.HOT, Type.DRY, Type.WASTELAND, Type.SPOOKY);
                    break;
                case ISLAND:
                    BiomeDictionary.registerBiomeType(biome, Type.BEACH, Type.WATER);
                    break;
                case MEADOW:
                    BiomeDictionary.registerBiomeType(biome, Type.PLAINS, Type.LUSH);
                    break;
                case SAVANNA:
                    BiomeDictionary.registerBiomeType(biome, Type.HOT, Type.DRY, Type.SPARSE);
                    break;
                case WASTELAND:
                    BiomeDictionary.registerBiomeType(biome, Type.WASTELAND, Type.DRY, Type.DEAD);
                    break;
                case GLACIER:
                    BiomeDictionary.registerBiomeType(biome, Type.COLD, Type.SNOWY);
                    break;
                case RAINFOREST:
                    BiomeDictionary.registerBiomeType(biome, Type.JUNGLE, Type.WET, Type.DENSE);
                    break;
                case ALL_TREES:
                    BiomeDictionary.registerBiomeType(biome, Type.FOREST, Type.DENSE, Type.LUSH);
                    break;
                case WINTER:
                    BiomeDictionary.registerBiomeType(biome, Type.COLD, Type.SNOWY, Type.FOREST);
                    break;
                case GEOMETRIC_PILLAR:
                case GEOMETRIC_TRIANGLE:
                    BiomeDictionary.registerBiomeType(biome, Type.MAGICAL, Type.FOREST);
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
        List<BiomeGenBase> templeEligible = new ArrayList<BiomeGenBase>();
        List<BiomeGenBase> villageEligible = new ArrayList<BiomeGenBase>();

        for (BiomeGenBase biome : ALL_BIOMES) {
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

        // villageSpawnBiomes is public but backed by Arrays.asList (fixed-size)
        ArrayList<BiomeGenBase> mutableVillages = new ArrayList<BiomeGenBase>(MapGenVillage.villageSpawnBiomes);
        mutableVillages.addAll(villageEligible);
        MapGenVillage.villageSpawnBiomes = mutableVillages;

        System.out.println("[BicBiomeCraft] Structure spawns: " + templeEligible.size()
            + " temple biomes, " + villageEligible.size() + " village biomes.");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Returns the appropriate hills terrain profile for a given biome archetype.
     * Prevents terrain mismatches like swamps with massive cliffs.
     */
    private static TerrainProfile getHillsProfileForArchetype(BiomeType type) {
        switch (type) {
            case SWAMP:
            case ISLAND:
                // Swamps and islands need gentle rolling — no cliffs
                return TerrainProfile.HILLS_GENTLE;
            case MOUNTAIN:
            case DESERT_MOUNTAIN:
            case DEATH:
                // Mountains and death biomes get dramatic terrain
                return TerrainProfile.HILLS_DRAMATIC;
            case JUNGLE:
            case MEGA_JUNGLE:
            case RAINFOREST:
            case ALL_TREES:
                // Jungle-family gets moderate hills
                return TerrainProfile.HILLS_JUNGLE;
            case GRASSLAND:
            case FOREST:
            case MEADOW:
            case SAVANNA:
            case HILLS:
            case WASTELAND:
            case GLACIER:
            case WINTER:
                // Standard biomes get moderate hills
                return TerrainProfile.HILLS_MODERATE;
            default:
                // Fallback — original hills profile
                return TerrainProfile.HILLS;
        }
    }

    /**
     * Determines whether a definition should get a hills variant registered.
     * A definition supports hills if its terrainProfileIds array includes "hills".
     * Geometric biomes (Pillar/Triangle) only list "surface" and are kept flat.
     */
    private static boolean supportsHillsVariant(BiomeDefinition def) {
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
     * Map our BiomeType archetypes to Forge's BiomeManager.BiomeType categories
     * for world generation placement.
     *
     * Climate zone assignments:
     *   WARM:   Jungle, MegaJungle, Rainforest, AllTrees, Swamp, Island
     *           (tropical/warm biomes — vanilla Swampland is in WARM)
     *   COOL:   Grassland, Forest, Hills, Mountain, Meadow,
     *           GeometricPillar, GeometricTriangle (temperate)
     *   ICY:    Glacier, Winter (cold/snowy)
     *   DESERT: Savanna, Wasteland, Death (hot/dry/barren)
     */
    private static BiomeManager.BiomeType mapToManagerType(BiomeType type) {
        switch (type) {
            case JUNGLE:
            case MEGA_JUNGLE:
            case RAINFOREST:
            case ALL_TREES:
            case SWAMP:
            case ISLAND:
                return BiomeManager.BiomeType.WARM;
            case GLACIER:
            case WINTER:
                return BiomeManager.BiomeType.ICY;
            case SAVANNA:
            case WASTELAND:
            case DEATH:
            case DESERT_MOUNTAIN:
                return BiomeManager.BiomeType.DESERT;
            default:
                // COOL: grassland, forest, hills, mountain,
                //       meadow, geometric_pillar, geometric_triangle
                return BiomeManager.BiomeType.COOL;
        }
    }

    /**
     * Returns the base generation weight for a given biome archetype.
     *
     * Weights are tuned so that our total weight per climate category approximately
     * matches the reduced vanilla total (after rebalanceVanillaBiomes() cuts vanilla
     * weights by 40%), producing a ~50/50 vanilla/modded distribution.
     *
     * See the weight distribution table in the constants section above for the full
     * breakdown per category.
     */
    private static int getBaseWeight(BiomeType type) {
        switch (type) {
            // --- WARM pool (vanilla reduced to 36) — our target: ~35 ---
            // Jungle-family reduced from 8 each to avoid jungle domination.
            // Swamp and Island moved here from COOL (vanilla Swampland is WARM).
            case JUNGLE:        return 4;   // tropical, reduced from 8
            case MEGA_JUNGLE:   return 4;   // tropical, reduced from 8
            case RAINFOREST:    return 2;   // similar to jungle, rare
            case ALL_TREES:     return 3;   // extremely dense wilds, rare
            case SWAMP:         return 4;   // warm/wet (vanilla Swampland is WARM)
            case ISLAND:        return 3;   // tropical island

            // --- COOL pool (vanilla reduced to 24) — our target: ~20 ---
            case GRASSLAND:     return 2;   // overlaps Plains
            case FOREST:        return 3;   // overlaps Forest/BirchForest/RoofedForest
            case HILLS:         return 2;   // overlaps ExtremeHills
            case MOUNTAIN:      return 2;   // overlaps ExtremeHills
            case MEADOW:        return 3;   // unique lush variety
            // Geometric: rare exotic, no hills variant
            case GEOMETRIC_PILLAR:   return 2;
            case GEOMETRIC_TRIANGLE: return 2;

            // --- ICY pool (vanilla reduced to 24) — our target: ~24 ---
            case GLACIER:       return 8;   // overlaps IcePlains
            case WINTER:        return 8;   // overlaps ColdTaiga

            // --- DESERT pool (vanilla reduced to 36) — our target: ~36 ---
            case SAVANNA:       return 8;   // overlaps vanilla Savanna
            case WASTELAND:     return 10;  // unique signature barren content
            case DEATH:         return 6;   // unique nether-surface, rare
            case DESERT_MOUNTAIN: return 4; // desert variant of mountain

            default:            return 3;
        }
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
        reduceWeights(BiomeManager.warmBiomes,   0.6);
        reduceWeights(BiomeManager.coolBiomes,   0.6);
        reduceWeights(BiomeManager.icyBiomes,    0.6);
        reduceWeights(BiomeManager.desertBiomes, 0.6);
        System.out.println("[BicBiomeCraft] Reduced vanilla biome weights by 40% for ~50/50 distribution.");
    }

    private static void reduceWeights(List<BiomeManager.BiomeEntry> list, double factor) {
        if (list == null) return;
        for (BiomeManager.BiomeEntry entry : list) {
            entry.itemWeight = Math.max(1, (int) (entry.itemWeight * factor));
        }
    }

    // -------------------------------------------------------------------------
    // Public accessors
    // -------------------------------------------------------------------------

    /** All registered biome instances, in registration order. */
    public static List<BiomeGenBase> getAllBiomes() {
        return ALL_BIOMES;
    }

    /**
     * Look up the base (SURFACE) biome for a definition id.
     * Returns {@code null} if the definition was not registered.
     */
    public static BiomeGenBase get(String defId) {
        return REGISTRY.get(defId);
    }

    /**
     * Look up a specific terrain profile variant for a definition.
     * Example: get("bicbiome:tung_base", "hills") returns the hills variant.
     * Falls back to base variant if the requested profile was not registered.
     */
    public static BiomeGenBase get(String defId, String profileId) {
        BiomeGenBase profiled = PROFILE_REGISTRY.get(defId + ":" + profileId);
        return profiled != null ? profiled : REGISTRY.get(defId);
    }

    /** The biome ID that will be assigned to the next registered biome. */
    public static int getNextId() {
        return nextId;
    }
}
