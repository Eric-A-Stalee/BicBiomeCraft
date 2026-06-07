package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.HashMap;
import java.util.Map;

/**
 * Registers all mod blocks driven by data definitions.
 *
 * In 1.12.2, block registration is event-driven via RegistryEvent.Register<Block>.
 * The IForgeRegistry is passed in from RegistrationHandler.
 *
 * Consolidated from: 56 individual Block* classes spread across the original
 * PoisenFox-1.7.10 source (BlockSkinkium, Yellowlog, YellowLeaf, etc.).
 */
public class ModBlocks {

    // Flat registry: string key -> Block instance
    private static final Map<String, Block> REGISTRY = new HashMap<String, Block>();

    /** One ore block per MaterialDefinition entry. */
    public static Block[] oreBlocks;

    /** One log block per unique tree colour (NORMAL shape only). */
    public static Block[] logBlocks;

    /** One leaf block per unique tree colour (NORMAL shape only). */
    public static Block[] leafBlocks;

    /** One sapling block per unique tree colour (NORMAL shape only). */
    public static Block[] saplingBlocks;

    /** One huge sapling block per tree family that has a HUGE shape. */
    public static Block[] hugeSaplingBlocks;

    /** Decorative plant blocks: yamariki, hamuraika, sajamila, reyuki. */
    public static Block[] plantBlocks;

    /** Moss blocks: moss (Z-strip) and moss2 (X-strip). */
    public static Block[] mossBlocks;

    /** Cloud blocks: cloud (CL), cloud_red (RCL), cloud_pendulum (PCL). */
    public static Block[] cloudBlocks;

    // -------------------------------------------------------------------------

    /**
     * Called from RegistrationHandler during RegistryEvent.Register<Block>.
     */
    public static void registerAll(IForgeRegistry<Block> registry) {
        registerOreBlocks(registry);
        registerTreeBlocks(registry);
        registerHugeSaplingBlocks(registry);
        registerPlantBlocks(registry);
        registerMossBlocks(registry);
        registerCloudBlocks(registry);
    }

    // -------------------------------------------------------------------------
    // Ore blocks
    // -------------------------------------------------------------------------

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

    // -------------------------------------------------------------------------
    // Tree blocks -- log, leaf, and sapling per colour variant
    // -------------------------------------------------------------------------

    private static void registerTreeBlocks(IForgeRegistry<Block> registry) {
        java.util.Set<String> uniqueLogIds = new java.util.LinkedHashSet<String>();
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            uniqueLogIds.add(tree.logBlockId());
        }

        logBlocks     = new Block[uniqueLogIds.size()];
        leafBlocks    = new Block[uniqueLogIds.size()];
        saplingBlocks = new Block[uniqueLogIds.size()];

        int idx = 0;
        for (TreeDefinition tree : TreeDefinitions.ALL) {
            if (tree.shape() != TreeShape.NORMAL) continue;
            if (REGISTRY.containsKey(tree.logBlockId())) continue;

            Block log  = new ParameterizedLogBlock(tree);
            Block leaf = new ParameterizedLeafBlock(tree);

            String baseName = stripNamespace(tree.id()).replace("_tree", "");
            String logName  = baseName + "_log";
            String leafName = baseName + "_leaf";

            log.setRegistryName(BicBiomeCraft.MODID, logName);
            registry.register(log);
            leaf.setRegistryName(BicBiomeCraft.MODID, leafName);
            registry.register(leaf);

            REGISTRY.put(tree.logBlockId(),  log);
            REGISTRY.put(tree.leafBlockId(), leaf);

            // Saplings: all trees get saplings. Tinted ones use vanilla textures
            // with tint via TintedBlockModelLoader. Custom ones also use tinted
            // vanilla oak sapling texture (no custom sapling art exists).
            Block sapling = new ParameterizedSaplingBlock(tree);
            String saplingName = baseName + "_sapling";
            sapling.setRegistryName(BicBiomeCraft.MODID, saplingName);
            registry.register(sapling);
            if (tree.saplingId() != null) {
                REGISTRY.put(tree.saplingId(), sapling);
            }

            logBlocks[idx]     = log;
            leafBlocks[idx]    = leaf;
            saplingBlocks[idx] = sapling;
            idx++;
        }
    }

    // -------------------------------------------------------------------------
    // Huge sapling blocks -- one per tree family that has a HUGE shape variant
    // -------------------------------------------------------------------------

    private static void registerHugeSaplingBlocks(IForgeRegistry<Block> registry) {
        // Find all NORMAL trees that reference a hugeSaplingId, then pair with their HUGE variant
        java.util.List<Block> hugeList = new java.util.ArrayList<Block>();
        java.util.Set<String> registered = new java.util.HashSet<String>();

        for (TreeDefinition normalTree : TreeDefinitions.ALL) {
            if (normalTree.shape() != TreeShape.NORMAL) continue;
            String hugeSapId = normalTree.hugeSaplingId();
            if (hugeSapId == null) continue;
            if (registered.contains(hugeSapId)) continue;

            // Find the matching HUGE tree definition for this family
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

    /**
     * Find the HUGE shape TreeDefinition that shares the same log/leaf blocks
     * as the given NORMAL tree.
     */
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

    // -------------------------------------------------------------------------
    // Plant blocks -- yamariki, hamuraika, sajamila, reyuki
    // -------------------------------------------------------------------------

    /** Plant names matching V7.0 registration order and original texture names. */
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

    // -------------------------------------------------------------------------
    // Moss blocks -- shade-seeking, two rotational variants
    // -------------------------------------------------------------------------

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

    // -------------------------------------------------------------------------
    // Cloud blocks -- cloud, cloud_red, cloud_pendulum
    // -------------------------------------------------------------------------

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

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    public static Block get(String id) {
        Block block = REGISTRY.get(id);
        if (block == null && id != null) {
            System.err.println("[BicBiomeCraft] WARNING: Block not found: " + id);
        }
        return block;
    }

    /**
     * BlockItem subclass for mod blocks.
     * In 1.13.2, BlockItem requires (Block, Item.Properties).
     * Display name comes from the block's translation key.
     */
    public static class NamedItemBlock extends BlockItem {
        public NamedItemBlock(Block block) {
            super(block, new net.minecraft.item.Item.Properties().group(net.minecraft.item.ItemGroup.BUILDING_BLOCKS));
        }
    }
}
