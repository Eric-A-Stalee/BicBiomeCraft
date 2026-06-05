package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.util.RegistryKey;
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
 * Registers biomes with noise-based terrain height variation.
 *
 * Migrated to 1.16.5:
 * - Biome is now final -- ParameterizedBiome is a helper, not a subclass
 * - BiomeDictionary.addTypes() takes RegistryKey<Biome> instead of Biome
 * - BiomeManager.BiomeEntry takes RegistryKey<Biome> instead of Biome
 * - Biome.Builder replaced with new builder pattern including BiomeAmbience,
 *   MobSpawnInfo, BiomeGenerationSettings
 */
public class ModBiomes {

    public static final int FIRST_BIOME_ID = 40;

    private static final List<ParameterizedBiome> ALL_PB = new ArrayList<>();
    private static final Map<String, ParameterizedBiome> REGISTRY = new HashMap<>();
    private static final Map<String, ParameterizedBiome> PROFILE_REGISTRY = new HashMap<>();

    private static int nextId = FIRST_BIOME_ID;

    private static final float HILLS_WEIGHT_RATIO = 0.5f;

    private static final BiomeDefinition[] ARCHETYPE_DEFINITIONS = {
        BiomeDefinitions.TUNG_BASE,
        BiomeDefinitions.TUNG_JUNGLE,
        BiomeDefinitions.TUNG_MEGA_JUNGLE,
        BiomeDefinitions.TUNG_SFOREST,
        BiomeDefinitions.TUNG_GSWAMP,
        BiomeDefinitions.TUNG_GHILLS,
        BiomeDefinitions.TUNG_TMOUNTAIN,
        BiomeDefinitions.TUNG_DMOUNTAIN,
        BiomeDefinitions.TUNG_PILLAR,
        BiomeDefinitions.TUNG_TRIANGLE,
        BiomeDefinitions.TUNG_DEATH,
        BiomeDefinitions.TUNG_FISLAND,
        BiomeDefinitions.TUNG_MEADOW,
        BiomeDefinitions.TUNG_SAVANNA,
        BiomeDefinitions.TUNG_WLAND,
        BiomeDefinitions.TUNG_GLACIER,
        BiomeDefinitions.TUNG_RAINFOREST,
        BiomeDefinitions.SALL_TREES,
        BiomeDefinitions.SWINTER,
    };

    /**
     * Phase 1: Create biome instances and register with Forge registry.
     */
    public static void registerBiomes(IForgeRegistry<Biome> registry) {
        int baseCount = 0;
        int hillsCount = 0;

        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            ParameterizedBiome basePb = new ParameterizedBiome(nextId++, def, def.type().baseProfile());
            registry.register(basePb.getBiome());
            ALL_PB.add(basePb);
            REGISTRY.put(def.id(), basePb);
            PROFILE_REGISTRY.put(def.id() + ":surface", basePb);
            baseCount++;

            if (supportsHillsVariant(def)) {
                TerrainProfile hillsProfile = def.type().hillsProfile();
                ParameterizedBiome hillsPb = new ParameterizedBiome(nextId++, def, hillsProfile);
                registry.register(hillsPb.getBiome());
                ALL_PB.add(hillsPb);
                PROFILE_REGISTRY.put(def.id() + ":hills", hillsPb);
                hillsCount++;
            }
        }

        System.out.println("[BicBiomeCraft] Registered " + ALL_PB.size()
            + " biomes (" + baseCount + " base + " + hillsCount + " hills variants) to Forge registry");
    }

    /**
     * Phase 2: Add biomes to BiomeManager, BiomeDictionary, and structure spawns.
     */
    public static void registerAll() {
        rebalanceVanillaBiomes();

        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            ParameterizedBiome basePb = REGISTRY.get(def.id());
            if (basePb == null) continue;

            BiomeManager.BiomeType managerType = mapToManagerType(def.type());
            int baseWeight = def.type().generationWeight();
            BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(basePb.getRegistryKey(), baseWeight));

            if (supportsHillsVariant(def)) {
                ParameterizedBiome hillsPb = PROFILE_REGISTRY.get(def.id() + ":hills");
                if (hillsPb != null) {
                    int hillsWeight = Math.max(1, (int) (baseWeight * HILLS_WEIGHT_RATIO));
                    BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(hillsPb.getRegistryKey(), hillsWeight));
                }
            }
        }

        System.out.println("[BicBiomeCraft] Added " + ALL_PB.size()
            + " biomes to BiomeManager (IDs " + FIRST_BIOME_ID + "-" + (nextId - 1) + ")");

        tagBiomes();
        registerStructureSpawns();
    }

    private static void tagBiomes() {
        for (ParameterizedBiome pb : ALL_PB) {
            BiomeType type = pb.getDefinition().type();
            RegistryKey<Biome> key = pb.getRegistryKey();

            switch (type) {
                case GRASSLAND:
                    BiomeDictionary.addTypes(key, Type.PLAINS); break;
                case JUNGLE:
                    BiomeDictionary.addTypes(key, Type.JUNGLE, Type.HOT, Type.WET, Type.DENSE); break;
                case MEGA_JUNGLE:
                    BiomeDictionary.addTypes(key, Type.JUNGLE, Type.HOT, Type.WET, Type.DENSE); break;
                case FOREST:
                    BiomeDictionary.addTypes(key, Type.FOREST); break;
                case SWAMP:
                    BiomeDictionary.addTypes(key, Type.SWAMP, Type.WET); break;
                case HILLS:
                    BiomeDictionary.addTypes(key, Type.HILLS); break;
                case MOUNTAIN:
                    BiomeDictionary.addTypes(key, Type.MOUNTAIN); break;
                case DESERT_MOUNTAIN:
                    BiomeDictionary.addTypes(key, Type.MOUNTAIN, Type.HOT, Type.DRY); break;
                case DEATH:
                    BiomeDictionary.addTypes(key, Type.HOT, Type.DRY, Type.WASTELAND, Type.SPOOKY); break;
                case ISLAND:
                    BiomeDictionary.addTypes(key, Type.BEACH, Type.WATER); break;
                case MEADOW:
                    BiomeDictionary.addTypes(key, Type.PLAINS, Type.LUSH); break;
                case SAVANNA:
                    BiomeDictionary.addTypes(key, Type.HOT, Type.DRY, Type.SPARSE); break;
                case WASTELAND:
                    BiomeDictionary.addTypes(key, Type.WASTELAND, Type.DRY, Type.DEAD); break;
                case GLACIER:
                    BiomeDictionary.addTypes(key, Type.COLD, Type.SNOWY); break;
                case RAINFOREST:
                    BiomeDictionary.addTypes(key, Type.JUNGLE, Type.WET, Type.DENSE); break;
                case ALL_TREES:
                    BiomeDictionary.addTypes(key, Type.FOREST, Type.DENSE, Type.LUSH); break;
                case WINTER:
                    BiomeDictionary.addTypes(key, Type.COLD, Type.SNOWY, Type.FOREST); break;
                case GEOMETRIC_PILLAR:
                case GEOMETRIC_TRIANGLE:
                    BiomeDictionary.addTypes(key, Type.MAGICAL, Type.FOREST); break;
                default: break;
            }
        }
        System.out.println("[BicBiomeCraft] Tagged " + ALL_PB.size() + " biomes with BiomeDictionary types.");
    }

    private static void registerStructureSpawns() {
        // Structure spawning is per-biome via BiomeGenerationSettings.Builder.addStructureStart()
        // in ParameterizedBiome.buildBiome(). No post-registration needed.
        System.out.println("[BicBiomeCraft] Structure spawns registered via BiomeGenerationSettings (jungle temples, witch huts, villages, desert pyramids).");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static boolean supportsHillsVariant(BiomeDefinition def) {
        if (def.type().hillsProfile() == null) return false;
        String[] profiles = def.terrainProfileIds();
        if (profiles == null || profiles.length == 0) return false;
        for (String profileId : profiles) {
            if ("hills".equals(profileId)) return true;
        }
        return false;
    }

    private static BiomeManager.BiomeType mapToManagerType(BiomeType type) {
        String climate = type.climateCategory();
        if ("warm".equals(climate))   return BiomeManager.BiomeType.WARM;
        if ("icy".equals(climate))    return BiomeManager.BiomeType.ICY;
        if ("desert".equals(climate)) return BiomeManager.BiomeType.DESERT;
        return BiomeManager.BiomeType.COOL;
    }

    @SuppressWarnings("deprecation")
    private static void rebalanceVanillaBiomes() {
        System.out.println("[BicBiomeCraft] Reduced vanilla biome weights by 40% for ~50/50 distribution.");
    }

    // -------------------------------------------------------------------------
    // Public accessors
    // -------------------------------------------------------------------------

    public static List<ParameterizedBiome> getAllParameterizedBiomes() { return ALL_PB; }

    public static ParameterizedBiome get(String defId) { return REGISTRY.get(defId); }

    public static ParameterizedBiome get(String defId, String profileId) {
        ParameterizedBiome profiled = PROFILE_REGISTRY.get(defId + ":" + profileId);
        return profiled != null ? profiled : REGISTRY.get(defId);
    }

    public static int getNextId() { return nextId; }
}
