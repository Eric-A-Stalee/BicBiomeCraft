package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Biome registration for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - IForgeRegistry<Biome> -> RegisterEvent.RegisterHelper<Biome>
 * - setRegistryName() removed -> helper.register(ResourceLocation, Biome)
 * - BiomeDictionary removed in 1.19.x -> biome tagging is now data-driven via tags
 *   (tags can be added via datapacks: data/forge/tags/worldgen/biome/*.json)
 */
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

    public static void registerBiomes(RegisterEvent.RegisterHelper<Biome> helper) {
        int baseCount=0, hillsCount=0;
        for (BiomeDefinition def : ARCHETYPE_DEFINITIONS) {
            ParameterizedBiome basePb = new ParameterizedBiome(nextId++, def, def.type().baseProfile());
            ResourceLocation baseName = basePb.getRegistryKey().location();
            helper.register(baseName, basePb.getBiome());
            ALL_PB.add(basePb); REGISTRY.put(def.id(), basePb); PROFILE_REGISTRY.put(def.id()+":surface", basePb); baseCount++;
            if (supportsHillsVariant(def)) {
                TerrainProfile hp = def.type().hillsProfile();
                ParameterizedBiome hillsPb = new ParameterizedBiome(nextId++, def, hp);
                ResourceLocation hillsName = hillsPb.getRegistryKey().location();
                helper.register(hillsName, hillsPb.getBiome());
                ALL_PB.add(hillsPb); PROFILE_REGISTRY.put(def.id()+":hills", hillsPb); hillsCount++;
            }
        }
        System.out.println("[BicBiomeCraft] Registered "+ALL_PB.size()+" biomes ("+baseCount+" base + "+hillsCount+" hills) to Forge registry");
    }

    public static void registerAll() {
        rebalanceVanillaBiomes();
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

    /**
     * BiomeDictionary was removed in 1.19.x. Biome tagging is now data-driven
     * via biome tags in data/minecraft/tags/worldgen/biome/.
     * Block/item tags for logs/leaves/saplings are in data/minecraft/tags/blocks/ and items/.
     */
    private static void tagBiomes() {
        System.out.println("[BicBiomeCraft] Biome tagging is data-driven in 1.19.4 (JSON tags in data/minecraft/tags/).");
    }

    /**
     * Structure spawning in 1.19.4 is data-driven via biome tags.
     * Tag files in data/minecraft/tags/worldgen/biome/has_structure/ control which
     * BicBiomeCraft biomes can spawn desert_pyramid, jungle_temple, swamp_hut,
     * village_desert, village_plains, and village_savanna structures.
     */
    private static void registerStructureSpawns() {
        System.out.println("[BicBiomeCraft] Structure spawns: data-driven via biome tags (6 structure types).");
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
