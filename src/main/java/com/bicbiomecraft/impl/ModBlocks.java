package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    public static void registerAll(IForgeRegistry<Block> registry) {
        registerOreBlocks(registry);
        registerTreeBlocks(registry);
        registerHugeSaplingBlocks(registry);
        registerPlantBlocks(registry);
        registerMossBlocks(registry);
        registerCloudBlocks(registry);
        registerTintedGrassBlocks(registry);
    }
    private static void registerOreBlocks(IForgeRegistry<Block> registry) {
        MaterialDefinition[] mats = MaterialDefinitions.ALL;
        oreBlocks = new Block[mats.length];
        for (int i = 0; i < mats.length; i++) {
            MaterialDefinition mat = mats[i];
            Block ore = new ParameterizedOreBlock(mat);
            String name = stripNamespace(mat.id()) + "_ore";
            ore.setRegistryName(BicBiomeCraft.MODID, name);
            registry.register(ore);
            REGISTRY.put(mat.id() + "_ore", ore);
            oreBlocks[i] = ore;
        }
    }
    private static void registerTreeBlocks(IForgeRegistry<Block> registry) {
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
            log.setRegistryName(BicBiomeCraft.MODID, baseName + "_log");
            registry.register(log);
            leaf.setRegistryName(BicBiomeCraft.MODID, baseName + "_leaf");
            registry.register(leaf);
            REGISTRY.put(tree.logBlockId(), log);
            REGISTRY.put(tree.leafBlockId(), leaf);
            Block sapling = new ParameterizedSaplingBlock(tree);
            sapling.setRegistryName(BicBiomeCraft.MODID, baseName + "_sapling");
            registry.register(sapling);
            if (tree.saplingId() != null) REGISTRY.put(tree.saplingId(), sapling);
            logBlocks[idx] = log; leafBlocks[idx] = leaf; saplingBlocks[idx] = sapling; idx++;
        }
    }
    private static void registerHugeSaplingBlocks(IForgeRegistry<Block> registry) {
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
            hugeSapling.setRegistryName(BicBiomeCraft.MODID, name);
            registry.register(hugeSapling);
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

    private static void registerPlantBlocks(IForgeRegistry<Block> registry) {
        plantBlocks = new Block[PLANT_NAMES.length];
        for (int i = 0; i < PLANT_NAMES.length; i++) {
            BicPlantBlock plant = new BicPlantBlock(PLANT_NAMES[i]);
            plant.setRegistryName(BicBiomeCraft.MODID, PLANT_NAMES[i]);
            registry.register(plant);
            REGISTRY.put("bicbiome:" + PLANT_NAMES[i], plant);
            plantBlocks[i] = plant;
        }
    }

    private static void registerMossBlocks(IForgeRegistry<Block> registry) {
        mossBlocks = new Block[2];
        BicMossBlock moss1 = new BicMossBlock(false);
        moss1.setRegistryName(BicBiomeCraft.MODID, "moss");
        registry.register(moss1);
        REGISTRY.put("bicbiome:moss", moss1);
        mossBlocks[0] = moss1;
        BicMossBlock moss2 = new BicMossBlock(true);
        moss2.setRegistryName(BicBiomeCraft.MODID, "moss2");
        registry.register(moss2);
        REGISTRY.put("bicbiome:moss2", moss2);
        mossBlocks[1] = moss2;
    }

    private static void registerCloudBlocks(IForgeRegistry<Block> registry) {
        cloudBlocks = new Block[3];
        CloudBlock cloud = new CloudBlock(CloudBlock.CloudType.CLOUD);
        cloud.setRegistryName(BicBiomeCraft.MODID, "cloud");
        registry.register(cloud);
        REGISTRY.put("bicbiome:cloud", cloud);
        cloudBlocks[0] = cloud;
        CloudBlock cloudRed = new CloudBlock(CloudBlock.CloudType.RED_CLOUD);
        cloudRed.setRegistryName(BicBiomeCraft.MODID, "cloud_red");
        registry.register(cloudRed);
        REGISTRY.put("bicbiome:cloud_red", cloudRed);
        cloudBlocks[1] = cloudRed;
        CloudBlock cloudPendulum = new CloudBlock(CloudBlock.CloudType.PENDULUM_CLOUD);
        cloudPendulum.setRegistryName(BicBiomeCraft.MODID, "cloud_pendulum");
        registry.register(cloudPendulum);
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

    private static void registerTintedGrassBlocks(IForgeRegistry<Block> registry) {
        tintedGrassMap = new LinkedHashMap<>();
        List<Block> grassList = new ArrayList<>();
        for (ZoneType zone : GRASS_ZONES) {
            String zoneName = zone.name().toLowerCase();
            String blockName = zoneName + "_grass_block";
            ParameterizedGrassBlock grass = new ParameterizedGrassBlock(zoneName, zone.grassColor());
            grass.setRegistryName(BicBiomeCraft.MODID, blockName);
            registry.register(grass);
            REGISTRY.put("bicbiome:" + blockName, grass);
            tintedGrassMap.put(zoneName, grass);
            grassList.add(grass);
        }
        tintedGrassBlocks = grassList.toArray(new Block[0]);
    }

    private static String stripNamespace(String id) { int c = id.indexOf(':'); return c >= 0 ? id.substring(c + 1) : id; }
    public static Block get(String id) { Block b = REGISTRY.get(id); if (b == null && id != null) System.err.println("[BicBiomeCraft] WARNING: Block not found: " + id); return b; }
    public static class NamedItemBlock extends BlockItem {
        public NamedItemBlock(Block block) { super(block, new net.minecraft.world.item.Item.Properties().tab(CreativeModeTab.TAB_BUILDING_BLOCKS)); }
    }
}
