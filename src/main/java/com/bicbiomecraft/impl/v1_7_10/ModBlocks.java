package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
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

    // -------------------------------------------------------------------------

    /**
     * Called from RegistrationHandler during RegistryEvent.Register<Block>.
     */
    public static void registerAll(IForgeRegistry<Block> registry) {
        registerOreBlocks(registry);
        registerTreeBlocks(registry);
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
     * ItemBlock subclass that delegates display name to the block's getLocalizedName().
     * This ensures inventory tooltips show the constructed name (e.g., "White Spruce Log")
     * instead of the raw unlocalized key (tile.white_spruce_log.name).
     */
    public static class NamedItemBlock extends ItemBlock {
        public NamedItemBlock(Block block) {
            super(block);
        }

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            return this.block.getLocalizedName();
        }
    }
}
