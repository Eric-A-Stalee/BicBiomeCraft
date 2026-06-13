package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block registration for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - setRegistryName() removed -> RegisterEvent.RegisterHelper.register(ResourceLocation, T)
 * - IForgeRegistry<Block> -> RegisterEvent.RegisterHelper<Block>
 * - CreativeModeTab.TAB_* removed -> creative tab items added via CreativeModeTabEvent
 */
public class ModBlocks {
    private static final Map<String, Block> REGISTRY = new HashMap<>();
    public static Block[] oreBlocks;
    public static Block[] logBlocks;
    public static Block[] leafBlocks;
    public static Block[] saplingBlocks;
    public static Block[] hugeSaplingBlocks;
    public static Block[] plantBlocks;
    public static Block[] mossBlocks;
    public static Block[] cloudBlocks;
    public static Block[] tintedGrassBlocks;
    public static Map<String, Block> tintedGrassMap;

    public static void registerAll(RegisterEvent.RegisterHelper<Block> helper) {
        registerOreBlocks(helper);
        registerTreeBlocks(helper);
        registerHugeSaplingBlocks(helper);
        registerPlantBlocks(helper);
        registerMossBlocks(helper);
        registerCloudBlocks(helper);
        registerTintedGrassBlocks(helper);
    }
    private static void registerOreBlocks(RegisterEvent.RegisterHelper<Block> helper) {
        MaterialDefinition[] mats = MaterialDefinitions.ALL;
        oreBlocks = new Block[mats.length];
        for (int i = 0; i < mats.length; i++) {
            MaterialDefinition mat = mats[i];
            Block ore = new ParameterizedOreBlock(mat);
            String name = stripNamespace(mat.id()) + "_ore";
            helper.register(new ResourceLocation(BicBiomeCraft.MODID, name), ore);
            REGISTRY.put(mat.id() + "_ore", ore);
            oreBlocks[i] = ore;
        }
    }
    private static void registerTreeBlocks(RegisterEvent.RegisterHelper<Block> helper) {
        java.util.Set<String> uniqueLogIds = new java.util.LinkedHashSet<>();
        for (TreeDefinition tree : TreeDefinitions.ALL) { if (tree.shape() != TreeShape.NORMAL) continue; uniqueLogIds.add(tree.logBlockId()); }
        logBlocks = new Block[uniqueLogIds.size()];
        leafBlocks = new Block[uniqueLogIds.size()];
        saplingBlocks = new Block[uniqueLogIds.size()];
        int idx = 0;
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (REGISTRY.containsKey(tree.logBlockId())) continue;
            Block log = new ParameterizedLogBlock(tree);
            Block leaf = new ParameterizedLeafBlock(tree);
            String baseName = stripNamespace(tree.id()).replace("_tree", "");
            helper.register(new ResourceLocation(BicBiomeCraft.MODID, baseName + "_log"), log);
            helper.register(new ResourceLocation(BicBiomeCraft.MODID, baseName + "_leaf"), leaf);
            REGISTRY.put(tree.logBlockId(), log);
            REGISTRY.put(tree.leafBlockId(), leaf);
            Block sapling = new ParameterizedSaplingBlock(tree);
            helper.register(new ResourceLocation(BicBiomeCraft.MODID, baseName + "_sapling"), sapling);
            if (tree.saplingId() != null) REGISTRY.put(tree.saplingId(), sapling);
            logBlocks[idx] = log; leafBlocks[idx] = leaf; saplingBlocks[idx] = sapling; idx++;
        }
    }
    private static void registerHugeSaplingBlocks(RegisterEvent.RegisterHelper<Block> helper) {
        java.util.List<Block> hugeList = new java.util.ArrayList<>();
        java.util.Set<String> registered = new java.util.HashSet<>();
        for (TreeDefinition normalTree : TreeDefinitions.ALL) {
            if (normalTree.shape() != TreeShape.NORMAL) continue;
            String hugeSapId = normalTree.hugeSaplingId();
            if (hugeSapId == null) continue;
            if (registered.contains(hugeSapId)) continue;
            TreeDefinition hugeTree = findHugeTree(normalTree);
            if (hugeTree == null) continue;
            ParameterizedHugeSaplingBlock hugeSapling = new ParameterizedHugeSaplingBlock(normalTree, hugeTree);
            String name = stripNamespace(hugeSapId);
            helper.register(new ResourceLocation(BicBiomeCraft.MODID, name), hugeSapling);
            REGISTRY.put(hugeSapId, hugeSapling);
            registered.add(hugeSapId);
            hugeList.add(hugeSapling);
        }
        hugeSaplingBlocks = hugeList.toArray(new Block[0]);
    }

    private static TreeDefinition findHugeTree(TreeDefinition normalTree) {
        for (TreeDefinition t : TreeDefinitions.ALL) {
            if (t.shape() == TreeShape.HUGE
                    && t.logBlockId().equals(normalTree.logBlockId())
                    && t.leafBlockId().equals(normalTree.leafBlockId())) {
                return t;
            }
        }
        return null;
    }

    private static final String[] PLANT_NAMES = {"yamariki", "hamuraika", "sajamila", "reyuki"};

    private static void registerPlantBlocks(RegisterEvent.RegisterHelper<Block> helper) {
        plantBlocks = new Block[PLANT_NAMES.length];
        for (int i = 0; i < PLANT_NAMES.length; i++) {
            BicPlantBlock plant = new BicPlantBlock(PLANT_NAMES[i]);
            helper.register(new ResourceLocation(BicBiomeCraft.MODID, PLANT_NAMES[i]), plant);
            REGISTRY.put("bicbiome:" + PLANT_NAMES[i], plant);
            plantBlocks[i] = plant;
        }
    }

    private static void registerMossBlocks(RegisterEvent.RegisterHelper<Block> helper) {
        mossBlocks = new Block[2];
        BicMossBlock moss1 = new BicMossBlock(false);
        helper.register(new ResourceLocation(BicBiomeCraft.MODID, "moss"), moss1);
        REGISTRY.put("bicbiome:moss", moss1);
        mossBlocks[0] = moss1;
        BicMossBlock moss2 = new BicMossBlock(true);
        helper.register(new ResourceLocation(BicBiomeCraft.MODID, "moss2"), moss2);
        REGISTRY.put("bicbiome:moss2", moss2);
        mossBlocks[1] = moss2;
    }

    private static void registerCloudBlocks(RegisterEvent.RegisterHelper<Block> helper) {
        cloudBlocks = new Block[3];
        CloudBlock cloud = new CloudBlock(CloudBlock.CloudType.CLOUD);
        helper.register(new ResourceLocation(BicBiomeCraft.MODID, "cloud"), cloud);
        REGISTRY.put("bicbiome:cloud", cloud);
        cloudBlocks[0] = cloud;
        CloudBlock cloudRed = new CloudBlock(CloudBlock.CloudType.RED_CLOUD);
        helper.register(new ResourceLocation(BicBiomeCraft.MODID, "cloud_red"), cloudRed);
        REGISTRY.put("bicbiome:cloud_red", cloudRed);
        cloudBlocks[1] = cloudRed;
        CloudBlock cloudPendulum = new CloudBlock(CloudBlock.CloudType.PENDULUM_CLOUD);
        helper.register(new ResourceLocation(BicBiomeCraft.MODID, "cloud_pendulum"), cloudPendulum);
        REGISTRY.put("bicbiome:cloud_pendulum", cloudPendulum);
        cloudBlocks[2] = cloudPendulum;
    }

    /**
     * Zones that get tinted grass blocks. Exotic zones (NETHER, GLASS, CRYSTAL, MUSHROOM)
     * use non-grass surfaces and are excluded. Hybrid zones share the TUNG grass block.
     */
    private static final ZoneType[] GRASS_ZONES = {
        ZoneType.TUNG, ZoneType.BLUE, ZoneType.GREEN, ZoneType.ORANGE,
        ZoneType.PURPLE, ZoneType.RED, ZoneType.YELLOW, ZoneType.WHITE
    };

    private static void registerTintedGrassBlocks(RegisterEvent.RegisterHelper<Block> helper) {
        tintedGrassMap = new LinkedHashMap<>();
        List<Block> grassList = new ArrayList<>();
        for (ZoneType zone : GRASS_ZONES) {
            String zoneName = zone.name().toLowerCase();
            String blockName = zoneName + "_grass_block";
            ParameterizedGrassBlock grass = new ParameterizedGrassBlock(zoneName, zone.grassColor());
            helper.register(new ResourceLocation(BicBiomeCraft.MODID, blockName), grass);
            REGISTRY.put("bicbiome:" + blockName, grass);
            tintedGrassMap.put(zoneName, grass);
            grassList.add(grass);
            // Alias the canonical data-layer surface id to the TUNG variant.
            // ZoneType.surfaceBlock() / BiomeDefinitions.surfaceBlockA use
            // "bicbiome:tung_grass" (the V7.0 block id); without this alias every
            // lookup of that id (ZoneDecorationFeature.ensureZoneBlocksCached,
            // BicPlantBlock.mayPlaceOn, ZoneSurfaceFeature.resolveBlock) silently
            // returned null and fell back to vanilla GRASS_BLOCK.
            if (zone == ZoneType.TUNG) {
                REGISTRY.put("bicbiome:tung_grass", grass);
            }
        }
        tintedGrassBlocks = grassList.toArray(new Block[0]);
    }

    private static String stripNamespace(String id) { int c = id.indexOf(':'); return c >= 0 ? id.substring(c + 1) : id; }
    /** Warn once per unique missing id — get() is called per-column during worldgen
     *  (ZoneSurfaceFeature filler resolution, tree soil checks) and unconditional
     *  warnings flooded the log with hundreds of lines per chunk. */
    private static final java.util.Set<String> MISSING_WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public static Block get(String id) { Block b = REGISTRY.get(id); if (b == null && id != null && MISSING_WARNED.add(id)) System.err.println("[BicBiomeCraft] WARNING: Block not found: " + id); return b; }
}
