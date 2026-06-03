package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.world.biome.BiomeGenBase;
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
 * Generation weights are tuned per-archetype relative to the vanilla biome pool.
 * Since our biomes are ADDED to the vanilla BiomeManager pool (not replacing it),
 * weights are set so our total represents ~30-40% of each climate category:
 * - COOL archetypes (grassland, forest, hills, etc.): weight 2-3 (vanilla COOL pool=40)
 * - WARM archetypes (jungle, mega jungle, rainforest): weight 3-6 (vanilla WARM pool=60)
 * - ICY archetypes (glacier, winter): weight 6 (vanilla ICY pool=40)
 * - DESERT archetypes (savanna, wasteland, death): weight 4-8 (vanilla DESERT pool=60)
 * - Geometric: weight 1 (very rare exotic)
 * Archetypes that overlap vanilla biome types are penalized relative to unique ones.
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
    // Per-archetype generation weights — balanced against vanilla 1.7.10
    // -------------------------------------------------------------------------
    //
    // PROBLEM: Our biomes are ADDED to the vanilla BiomeManager pool, not replacing it.
    // The total pool = vanilla biomes + our biomes. If we use high weights, our biomes
    // will overwhelm vanilla and players will rarely see original Minecraft terrain.
    //
    // VANILLA POOL SIZES (from BiomeManager.setupBiomes + GenLayerBiome constructor):
    //   WARM:   Forest(10) + RoofedForest(10) + ExtremeHills(10) + Plains(10)
    //           + BirchForest(10) + Swampland(10) = 60
    //           (Note: vanilla Jungle is hardcoded as a rare variant in GenLayerBiome,
    //            NOT part of the WARM weighted pool)
    //   COOL:   Forest(10) + ExtremeHills(10) + Taiga(10) + Plains(10) = 40
    //           (MegaTaiga is hardcoded as a rare variant, not in pool)
    //   ICY:    IcePlains(30) + ColdTaiga(10) = 40
    //   DESERT: Desert(30) + Savanna(20) + Plains(10) = 60
    //           (added in GenLayerBiome constructor, not BiomeManager.setupBiomes)
    //
    // TARGET: Our biomes = ~30-40% of each category's total weight.
    //
    // OVERLAP PENALTY: Archetypes that overlap vanilla biome types get lower weight
    // since the vanilla version already provides that gameplay. Unique archetypes
    // (death, geometric, meadow, wasteland) get slightly higher weight since they
    // add genuinely new content.
    //
    // RESULTING DISTRIBUTION (base + hills):
    //   WARM:   Our=29, Vanilla=60, Total=89,  Our%=32.6%
    //   COOL:   Our=24, Vanilla=40, Total=64,  Our%=37.5%
    //   ICY:    Our=18, Vanilla=40, Total=58,  Our%=31.0%
    //   DESERT: Our=27, Vanilla=60, Total=87,  Our%=31.0%
    //   GRAND:  Our=98, Vanilla=200, Total=298, Our%=32.9%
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
     *   WARM:   Jungle, MegaJungle, Rainforest, AllTrees (tropical dense vegetation)
     *   COOL:   Grassland, Forest, Swamp, Hills, Mountain, Island, Meadow,
     *           GeometricPillar, GeometricTriangle (temperate — matches vanilla's
     *           ExtremeHills, Forest, Plains, Taiga placement in COOL)
     *   ICY:    Glacier, Winter (cold/snowy)
     *   DESERT: Savanna, Wasteland, Death (hot/dry/barren)
     *
     * Mountain stays in COOL because vanilla ExtremeHills is in both WARM and COOL.
     * Island stays in COOL as a temperate island archetype.
     * Geometric biomes are placed in COOL as neutral/magical terrain.
     */
    private static BiomeManager.BiomeType mapToManagerType(BiomeType type) {
        switch (type) {
            case JUNGLE:
            case MEGA_JUNGLE:
            case RAINFOREST:
            case ALL_TREES:
                return BiomeManager.BiomeType.WARM;
            case GLACIER:
            case WINTER:
                return BiomeManager.BiomeType.ICY;
            case SAVANNA:
            case WASTELAND:
            case DEATH:
                return BiomeManager.BiomeType.DESERT;
            default:
                // COOL: grassland, forest, swamp, hills, mountain, island,
                //       meadow, geometric_pillar, geometric_triangle
                return BiomeManager.BiomeType.COOL;
        }
    }

    /**
     * Returns the base generation weight for a given biome archetype.
     *
     * Weights are tuned so our biomes represent ~30-40% of each BiomeManager
     * category's total weight pool (vanilla + ours). Archetypes that overlap
     * vanilla biome types are penalized; unique archetypes are given slightly
     * more room.
     *
     * See the weight distribution table in the constants section above for
     * the full breakdown per category.
     */
    private static int getBaseWeight(BiomeType type) {
        switch (type) {
            // --- WARM pool (vanilla=60) ---
            // Jungle/MegaJungle: overlap with vanilla's hardcoded Jungle variant
            case JUNGLE:        return 6;
            case MEGA_JUNGLE:   return 6;
            // Rainforest: unique dense tropical, keep moderate
            case RAINFOREST:    return 5;
            // All Trees: extremely dense, very rare
            case ALL_TREES:     return 3;

            // --- COOL pool (vanilla=40) ---
            // Overlapping archetypes: vanilla already has Forest, Plains, ExtremeHills,
            // Taiga, Swampland (in WARM), so we keep these low
            case GRASSLAND:     return 2;  // overlaps Plains
            case FOREST:        return 2;  // overlaps Forest/BirchForest/RoofedForest
            case SWAMP:         return 2;  // overlaps Swampland (in WARM pool)
            case HILLS:         return 2;  // overlaps ExtremeHills
            case MOUNTAIN:      return 2;  // overlaps ExtremeHills
            case ISLAND:        return 2;  // no direct vanilla equivalent
            // Unique archetypes — slightly higher to reward exploration
            case MEADOW:        return 3;  // no vanilla equivalent, lush variety
            // Geometric: very rare exotic, no hills
            case GEOMETRIC_PILLAR:   return 1;
            case GEOMETRIC_TRIANGLE: return 1;

            // --- ICY pool (vanilla=40) ---
            // Both overlap vanilla ice biomes but add unique Tung flavor
            case GLACIER:       return 6;  // overlaps IcePlains
            case WINTER:        return 6;  // overlaps ColdTaiga

            // --- DESERT pool (vanilla=60) ---
            case SAVANNA:       return 6;  // overlaps vanilla Savanna(20)
            case WASTELAND:     return 8;  // unique signature content, slightly common
            case DEATH:         return 4;  // unique nether-surface, rare but findable

            default:            return 2;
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
