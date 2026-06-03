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
 * Generation weights are per-archetype to prevent over-representation:
 * - Common (grassland, forest, hills, etc.): weight 25
 * - Jungle/Mega Jungle: weight 8 (uncommon — high tree density makes them visually dominant)
 * - Rainforest/All Trees: weight 5 (rare — extreme density)
 * - Death/Wasteland/Savanna/Geometric: weight 5 (rare exotic)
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
    // Per-archetype generation weights
    // -------------------------------------------------------------------------
    // Common archetypes (grassland, forest, hills) get high weight.
    // Jungle-family archetypes get reduced weight to prevent over-representation:
    //   4 jungle-ish archetypes at weight 25 = 22% jungle, which is excessive.
    // Rare/exotic archetypes (death, geometric) also get lower weight.
    // Hills variants are always lower than their base to keep terrain mostly rolling.
    // -------------------------------------------------------------------------

    /** Default base weight for common archetypes (grassland, forest, hills, etc.). */
    private static final int WEIGHT_COMMON = 25;

    /** Weight for jungle and mega-jungle archetypes — uncommon. */
    private static final int WEIGHT_JUNGLE = 8;

    /** Weight for rainforest and all-trees archetypes — rare dense vegetation. */
    private static final int WEIGHT_DENSE_RARE = 5;

    /** Weight for death/wasteland/geometric archetypes — rare exotic. */
    private static final int WEIGHT_EXOTIC = 5;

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
                return BiomeManager.BiomeType.COOL;
        }
    }

    /**
     * Returns the base generation weight for a given biome archetype.
     * Common biomes (grassland, forest, hills) are weighted heavily.
     * Jungle-family biomes are uncommon. Exotic biomes (death, geometric) are rare.
     */
    private static int getBaseWeight(BiomeType type) {
        switch (type) {
            // Common terrain — the bread and butter of the landscape
            case GRASSLAND:
            case FOREST:
            case HILLS:
            case MOUNTAIN:
            case SWAMP:
            case MEADOW:
            case ISLAND:
            case GLACIER:
            case WINTER:
                return WEIGHT_COMMON;

            // Jungle-family — uncommon, visually dominant due to high tree density
            case JUNGLE:
            case MEGA_JUNGLE:
                return WEIGHT_JUNGLE;

            // Dense vegetation biomes — rare, even more dominant than jungle
            case RAINFOREST:
            case ALL_TREES:
                return WEIGHT_DENSE_RARE;

            // Exotic/barren biomes — rare, dramatic contrast to green terrain
            case DEATH:
            case WASTELAND:
            case SAVANNA:
            case GEOMETRIC_PILLAR:
            case GEOMETRIC_TRIANGLE:
                return WEIGHT_EXOTIC;

            default:
                return WEIGHT_COMMON;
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
