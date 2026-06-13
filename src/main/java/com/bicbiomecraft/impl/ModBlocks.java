package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Block registration for Fabric 1.20.1.
 * Uses Registry.register() instead of Forge's RegisterEvent.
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

    public static void registerAll() {
        registerOreBlocks();
        registerTreeBlocks();
        registerHugeSaplingBlocks();
        registerPlantBlocks();
        registerMossBlocks();
        registerCloudBlocks();
        registerTintedGrassBlocks();
    }

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, new ResourceLocation(BicBiomeCraftMod.MODID, name), block);
    }

    private static void registerOreBlocks() {
        MaterialDefinition[] mats = MaterialDefinitions.ALL;
        oreBlocks = new Block[mats.length];
        for (int i = 0; i < mats.length; i++) {
            MaterialDefinition mat = mats[i];
            Block ore = new ParameterizedOreBlock(mat);
            String name = stripNamespace(mat.id()) + "_ore";
            register(name, ore);
            REGISTRY.put(mat.id() + "_ore", ore);
            oreBlocks[i] = ore;
        }
    }

    private static void registerTreeBlocks() {
        Set<String> uniqueLogIds = new LinkedHashSet<>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            uniqueLogIds.add(tree.logBlockId());
        }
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
            register(baseName + "_log", log);
            register(baseName + "_leaf", leaf);
            REGISTRY.put(tree.logBlockId(), log);
            REGISTRY.put(tree.leafBlockId(), leaf);
            Block sapling = new ParameterizedSaplingBlock(tree);
            register(baseName + "_sapling", sapling);
            if (tree.saplingId() != null) REGISTRY.put(tree.saplingId(), sapling);
            logBlocks[idx] = log;
            leafBlocks[idx] = leaf;
            saplingBlocks[idx] = sapling;
            idx++;
        }
    }

    private static void registerHugeSaplingBlocks() {
        List<Block> hugeList = new ArrayList<>();
        Set<String> registered = new HashSet<>();
        for (TreeDefinition normalTree : TreeDefinitions.ALL) {
            if (normalTree.shape() != TreeShape.NORMAL) continue;
            String hugeSapId = normalTree.hugeSaplingId();
            if (hugeSapId == null) continue;
            if (registered.contains(hugeSapId)) continue;
            TreeDefinition hugeTree = findHugeTree(normalTree);
            if (hugeTree == null) continue;
            ParameterizedHugeSaplingBlock hugeSapling = new ParameterizedHugeSaplingBlock(normalTree, hugeTree);
            String name = stripNamespace(hugeSapId);
            register(name, hugeSapling);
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

    private static void registerPlantBlocks() {
        plantBlocks = new Block[PLANT_NAMES.length];
        for (int i = 0; i < PLANT_NAMES.length; i++) {
            BicPlantBlock plant = new BicPlantBlock(PLANT_NAMES[i]);
            register(PLANT_NAMES[i], plant);
            REGISTRY.put("bicbiome:" + PLANT_NAMES[i], plant);
            plantBlocks[i] = plant;
        }
    }

    private static void registerMossBlocks() {
        mossBlocks = new Block[2];
        BicMossBlock moss1 = new BicMossBlock(false);
        register("moss", moss1);
        REGISTRY.put("bicbiome:moss", moss1);
        mossBlocks[0] = moss1;
        BicMossBlock moss2 = new BicMossBlock(true);
        register("moss2", moss2);
        REGISTRY.put("bicbiome:moss2", moss2);
        mossBlocks[1] = moss2;
    }

    private static void registerCloudBlocks() {
        cloudBlocks = new Block[3];
        CloudBlock cloud = new CloudBlock(CloudBlock.CloudType.CLOUD);
        register("cloud", cloud);
        REGISTRY.put("bicbiome:cloud", cloud);
        cloudBlocks[0] = cloud;
        CloudBlock cloudRed = new CloudBlock(CloudBlock.CloudType.RED_CLOUD);
        register("cloud_red", cloudRed);
        REGISTRY.put("bicbiome:cloud_red", cloudRed);
        cloudBlocks[1] = cloudRed;
        CloudBlock cloudPendulum = new CloudBlock(CloudBlock.CloudType.PENDULUM_CLOUD);
        register("cloud_pendulum", cloudPendulum);
        REGISTRY.put("bicbiome:cloud_pendulum", cloudPendulum);
        cloudBlocks[2] = cloudPendulum;
    }

    private static final ZoneType[] GRASS_ZONES = {
        ZoneType.TUNG, ZoneType.BLUE, ZoneType.GREEN, ZoneType.ORANGE,
        ZoneType.PURPLE, ZoneType.RED, ZoneType.YELLOW, ZoneType.WHITE
    };

    private static void registerTintedGrassBlocks() {
        tintedGrassMap = new LinkedHashMap<>();
        List<Block> grassList = new ArrayList<>();
        for (ZoneType zone : GRASS_ZONES) {
            String zoneName = zone.name().toLowerCase();
            String blockName = zoneName + "_grass_block";
            ParameterizedGrassBlock grass = new ParameterizedGrassBlock(zoneName, zone.grassColor());
            register(blockName, grass);
            REGISTRY.put("bicbiome:" + blockName, grass);
            tintedGrassMap.put(zoneName, grass);
            grassList.add(grass);
            if (zone == ZoneType.TUNG) {
                REGISTRY.put("bicbiome:tung_grass", grass);
            }
        }
        tintedGrassBlocks = grassList.toArray(new Block[0]);
    }

    private static String stripNamespace(String id) {
        int c = id.indexOf(':');
        return c >= 0 ? id.substring(c + 1) : id;
    }

    private static final Set<String> MISSING_WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static Block get(String id) {
        Block b = REGISTRY.get(id);
        if (b == null && id != null && MISSING_WARNED.add(id))
            System.err.println("[BicBiomeCraft] WARNING: Block not found: " + id);
        return b;
    }
}
