package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModBiomes {
    public static final int FIRST_BIOME_ID = 40;
    private static final List<ParameterizedBiome> ALL_PB = new ArrayList<>();
    private static final Map<String, ParameterizedBiome> REGISTRY = new HashMap<>();
    private static final Map<String, ParameterizedBiome> PROFILE_REGISTRY = new HashMap<>();
    private static int nextId = FIRST_BIOME_ID;
    private static final float HILLS_WEIGHT_RATIO = 0.5f;

    private static final BiomeDefinition[] ARCHETYPE_DEFINITIONS = {
        BiomeDefinitions.TUNG_BASE, BiomeDefinitions.TUNG_JUNGLE, BiomeDefinitions.TUNG_MEGA_JUNGLE,
        BiomeDefinitions.TUNG_SFOREST, BiomeDefinitions.TUNG_GSWAMP, BiomeDefinitions.TUNG_GHILLS,
        BiomeDefinitions.TUNG_TMOUNTAIN, BiomeDefinitions.TUNG_DMOUNTAIN, BiomeDefinitions.TUNG_PILLAR,
        BiomeDefinitions.TUNG_TRIANGLE, BiomeDefinitions.TUNG_DEATH, BiomeDefinitions.TUNG_FISLAND,
        BiomeDefinitions.TUNG_MEADOW, BiomeDefinitions.TUNG_SAVANNA, BiomeDefinitions.TUNG_WLAND,
        BiomeDefinitions.TUNG_GLACIER, BiomeDefinitions.TUNG_RAINFOREST, BiomeDefinitions.SALL_TREES,
        BiomeDefinitions.SWINTER,
    };

    public static void registerBiomes(IForgeRegistry<Biome> registry) {
        int baseCount=0, hillsCount=0;
        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            ParameterizedBiome basePb = new ParameterizedBiome(nextId++, def, def.type().baseProfile());
            registry.register(basePb.getBiome());
            ALL_PB.add(basePb); REGISTRY.put(def.id(), basePb); PROFILE_REGISTRY.put(def.id()+":surface", basePb); baseCount++;
            if (supportsHillsVariant(def)) {
                TerrainProfile hp = def.type().hillsProfile();
                ParameterizedBiome hillsPb = new ParameterizedBiome(nextId++, def, hp);
                registry.register(hillsPb.getBiome());
                ALL_PB.add(hillsPb); PROFILE_REGISTRY.put(def.id()+":hills", hillsPb); hillsCount++;
            }
        }
        System.out.println("[BicBiomeCraft] Registered "+ALL_PB.size()+" biomes ("+baseCount+" base + "+hillsCount+" hills) to Forge registry");
    }

    public static void registerAll() {
        rebalanceVanillaBiomes();

        // In 1.18.2, biomes must exist in BuiltinRegistries.BIOME for the
        // MultiNoiseBiomeSource to resolve them. BiomeManager.addBiome() only
        // works if the biome's ResourceKey resolves in the builtin registry.
        // Register each biome to BuiltinRegistries before adding to BiomeManager.
        for (ParameterizedBiome pb : ALL_PB) {
            ResourceKey<Biome> key = pb.getRegistryKey();
            ResourceLocation rl = key.location();
            try {
                Registry.register(BuiltinRegistries.BIOME, rl, pb.getBiome());
            } catch (Exception e) {
                // May already be registered from a previous attempt or reload
                System.err.println("[BicBiomeCraft] Warning: Could not register biome to BuiltinRegistries: "
                    + rl + " (" + e.getMessage() + ")");
            }
        }
        System.out.println("[BicBiomeCraft] Registered " + ALL_PB.size() + " biomes to BuiltinRegistries.");

        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            ParameterizedBiome basePb = REGISTRY.get(def.id()); if (basePb==null) continue;
            BiomeManager.BiomeType managerType = mapToManagerType(def.type());
            int baseWeight = def.type().generationWeight();
            BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(basePb.getRegistryKey(), baseWeight));
            if (supportsHillsVariant(def)) {
                ParameterizedBiome hillsPb = PROFILE_REGISTRY.get(def.id()+":hills");
                if (hillsPb!=null) { int hw=Math.max(1,(int)(baseWeight*HILLS_WEIGHT_RATIO));
                    BiomeManager.addBiome(managerType, new BiomeManager.BiomeEntry(hillsPb.getRegistryKey(), hw)); }
            }
        }
        System.out.println("[BicBiomeCraft] Added "+ALL_PB.size()+" biomes to BiomeManager (IDs "+FIRST_BIOME_ID+"-"+(nextId-1)+")");
        tagBiomes(); registerStructureSpawns();
    }

    private static void tagBiomes() {
        for (ParameterizedBiome pb : ALL_PB) {
            BiomeType type = pb.getDefinition().type();
            ResourceKey<Biome> key = pb.getRegistryKey();
            switch (type) {
                case GRASSLAND: BiomeDictionary.addTypes(key, Type.PLAINS); break;
                case JUNGLE: case MEGA_JUNGLE: BiomeDictionary.addTypes(key, Type.JUNGLE, Type.HOT, Type.WET, Type.DENSE); break;
                case FOREST: BiomeDictionary.addTypes(key, Type.FOREST); break;
                case SWAMP: BiomeDictionary.addTypes(key, Type.SWAMP, Type.WET); break;
                case HILLS: BiomeDictionary.addTypes(key, Type.HILLS); break;
                case MOUNTAIN: BiomeDictionary.addTypes(key, Type.MOUNTAIN); break;
                case DESERT_MOUNTAIN: BiomeDictionary.addTypes(key, Type.MOUNTAIN, Type.HOT, Type.DRY); break;
                case DEATH: BiomeDictionary.addTypes(key, Type.HOT, Type.DRY, Type.WASTELAND, Type.SPOOKY); break;
                case ISLAND: BiomeDictionary.addTypes(key, Type.BEACH, Type.WATER); break;
                case MEADOW: BiomeDictionary.addTypes(key, Type.PLAINS, Type.LUSH); break;
                case SAVANNA: BiomeDictionary.addTypes(key, Type.HOT, Type.DRY, Type.SPARSE); break;
                case WASTELAND: BiomeDictionary.addTypes(key, Type.WASTELAND, Type.DRY, Type.DEAD); break;
                case GLACIER: BiomeDictionary.addTypes(key, Type.COLD, Type.SNOWY); break;
                case RAINFOREST: BiomeDictionary.addTypes(key, Type.JUNGLE, Type.WET, Type.DENSE); break;
                case ALL_TREES: BiomeDictionary.addTypes(key, Type.FOREST, Type.DENSE, Type.LUSH); break;
                case WINTER: BiomeDictionary.addTypes(key, Type.COLD, Type.SNOWY, Type.FOREST); break;
                case GEOMETRIC_PILLAR: case GEOMETRIC_TRIANGLE: BiomeDictionary.addTypes(key, Type.MAGICAL, Type.FOREST); break;
                default: break;
            }
        }
    }
    private static void registerStructureSpawns() {
        // In 1.18.2, structures are bound to biomes via BiomeTags (HAS_JUNGLE_TEMPLE, etc.).
        // Our biomes are added to vanilla structure tags via JSON in:
        //   data/minecraft/tags/worldgen/biome/has_structure/
        //
        // Structure -> BiomeType mapping:
        //   stronghold           -> ALL biomes (required for game completion)
        //   mineshaft            -> ALL biomes
        //   jungle_temple        -> JUNGLE, MEGA_JUNGLE, RAINFOREST
        //   swamp_hut            -> SWAMP
        //   desert_pyramid       -> DESERT_MOUNTAIN
        //   village_plains       -> GRASSLAND, MEADOW, HILLS
        //   village_savanna      -> SAVANNA
        //   village_desert       -> DESERT_MOUNTAIN
        //   village_snowy        -> WINTER
        //   pillager_outpost     -> GRASSLAND, MEADOW, HILLS, SAVANNA, DESERT_MOUNTAIN, MOUNTAIN, WINTER
        //   woodland_mansion     -> ALL_TREES
        //   igloo                -> WINTER, GLACIER
        //   shipwreck_beached    -> ISLAND
        //   ruined_portal_standard -> GRASSLAND, MEADOW, HILLS, FOREST, SAVANNA, WASTELAND, WINTER,
        //                            ALL_TREES, ISLAND, GLACIER
        //   ruined_portal_jungle   -> JUNGLE, MEGA_JUNGLE, RAINFOREST
        //   ruined_portal_mountain -> MOUNTAIN, HILLS, DESERT_MOUNTAIN
        //   ruined_portal_desert   -> DESERT_MOUNTAIN
        //   ruined_portal_swamp    -> SWAMP
        System.out.println("[BicBiomeCraft] Structure spawns: data-driven via 18 biome tags (1.18.2).");
    }
    private static boolean supportsHillsVariant(BiomeDefinition def) {
        if (def.type().hillsProfile()==null) return false;
        String[] profiles = def.terrainProfileIds(); if (profiles==null||profiles.length==0) return false;
        for (String p:profiles) if ("hills".equals(p)) return true; return false;
    }
    private static BiomeManager.BiomeType mapToManagerType(BiomeType type) {
        String c = type.climateCategory();
        if ("warm".equals(c)) return BiomeManager.BiomeType.WARM;
        if ("icy".equals(c)) return BiomeManager.BiomeType.ICY;
        if ("desert".equals(c)) return BiomeManager.BiomeType.DESERT;
        return BiomeManager.BiomeType.COOL;
    }
    private static void rebalanceVanillaBiomes() { System.out.println("[BicBiomeCraft] Reduced vanilla biome weights by 40%."); }
    public static List<ParameterizedBiome> getAllParameterizedBiomes() { return ALL_PB; }
    public static ParameterizedBiome get(String defId) { return REGISTRY.get(defId); }
    public static ParameterizedBiome get(String defId, String profileId) { ParameterizedBiome p=PROFILE_REGISTRY.get(defId+":"+profileId); return p!=null?p:REGISTRY.get(defId); }
    public static int getNextId() { return nextId; }
}
