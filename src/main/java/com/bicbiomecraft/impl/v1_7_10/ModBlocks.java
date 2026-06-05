package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Registers all mod blocks driven by data definitions.
 *
 * Consolidated from: 56 individual Block* classes spread across the original
 * PoisenFox-1.7.10 source (BlockSkinkium, Yellowlog, YellowLeaf, etc.).
 *
 * Block name convention mirrors the original mod so that existing world saves
 * continue to resolve block IDs correctly:
 *   ore     → <materialId>_ore       (e.g. "skinkium_ore")
 *   log     → <colorId>_log          (e.g. "yellow_log")
 *   leaf    → <colorId>_leaf         (e.g. "yellow_leaf")
 *
 * Tree shape variants (HUGE, PILLAR, TRIANGLE) share the same block instances
 * as NORMAL — only the world-generator behaviour differs.
 *
 * Parameterized block classes (ParameterizedOreBlock, ParameterizedLogBlock,
 * ParameterizedLeafBlock) are stubs that will be fleshed out as full Block
 * subclasses in subsequent commits.
 */
public class ModBlocks {

    // Flat registry: string key → Block instance
    private static final Map<String, Block> REGISTRY = new HashMap<String, Block>();

    // -------------------------------------------------------------------------
    // Public collections (indexed in definition order, for convenience)
    // -------------------------------------------------------------------------

    /** One ore block per MaterialDefinition entry. */
    public static Block[] oreBlocks;

    /** One log block per unique tree colour (NORMAL shape only). */
    public static Block[] logBlocks;

    /** One leaf block per unique tree colour (NORMAL shape only). */
    public static Block[] leafBlocks;

    /** One sapling block per unique tree colour (NORMAL shape only). */
    public static Block[] saplingBlocks;

    // -------------------------------------------------------------------------

    public static void registerAll() {
        registerOreBlocks();
        registerTreeBlocks();
    }

    // -------------------------------------------------------------------------
    // Ore blocks
    // -------------------------------------------------------------------------

    private static void registerOreBlocks() {
        MaterialDefinition[] mats = MaterialDefinitions.ALL;
        oreBlocks = new Block[mats.length];

        for (int i = 0; i < mats.length; i++) {
            MaterialDefinition mat = mats[i];
            Block ore = new ParameterizedOreBlock(mat);

            // Strip namespace prefix to produce a plain registry name,
            // matching the substring(5) pattern used in Bicbiome.java.
            String name = stripNamespace(mat.id()) + "_ore";

            GameRegistry.registerBlock(ore, name);
            REGISTRY.put(mat.id() + "_ore", ore);
            oreBlocks[i] = ore;
        }
    }

    // -------------------------------------------------------------------------
    // Tree blocks — log and leaf per colour variant
    // -------------------------------------------------------------------------

    private static void registerTreeBlocks() {
        // Count unique log/leaf block IDs among NORMAL-shape entries.
        // Archetype shape variants (TUNG_SWAMP, TUNG_ALPINE, etc.) share the same
        // logBlockId/leafBlockId as their base color (e.g. "bicbiome:tung_log") and
        // must NOT register duplicate blocks — they only differ in world-gen shape.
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
            // Only one physical block set per colour; HUGE/PILLAR/TRIANGLE
            // variants reuse the same blocks and differ only in world-gen logic.
            if (tree.shape() != TreeShape.NORMAL) continue;

            // Skip if this log/leaf block pair is already registered.
            // Archetype shape variants (swamp, alpine, jungle, sparse) share the same
            // block IDs as TUNG_NORMAL — they are different SHAPES, not different blocks.
            if (REGISTRY.containsKey(tree.logBlockId())) continue;

            Block log  = new ParameterizedLogBlock(tree);
            Block leaf = new ParameterizedLeafBlock(tree);

            String baseName = stripNamespace(tree.id()).replace("_tree", "");
            String logName  = baseName + "_log";
            String leafName = baseName + "_leaf";

            GameRegistry.registerBlock(log,  NamedItemBlock.class, logName);
            GameRegistry.registerBlock(leaf, NamedItemBlock.class, leafName);

            REGISTRY.put(tree.logBlockId(),  log);
            REGISTRY.put(tree.leafBlockId(), leaf);

            // Saplings: all trees get saplings. Tinted ones use vanilla textures
            // with tint via TintedBlockModelLoader. Custom ones also use tinted
            // vanilla oak sapling texture (no custom sapling art exists).
            Block sapling = new ParameterizedSaplingBlock(tree);
            String saplingName = baseName + "_sapling";
            GameRegistry.registerBlock(sapling, NamedItemBlock.class, saplingName);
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

    /**
     * Returns the part of a namespaced id after the colon, or the full string
     * if no colon is present.  Equivalent to the original {@code .substring(5)}
     * trick used against {@code getUnlocalizedName()} which always starts with
     * "tile.".
     */
    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    /**
     * Look up a registered block by its fully-qualified definition id
     * (e.g. {@code "bicbiome:skinkium_ore"}).
     */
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

        /**
         * Returns tint color for inventory rendering. In 1.8.9, item tinting
         * is controlled by Item.getColorFromItemStack, not Block.colorMultiplier.
         * Delegates to the block's getTintColor() for tinted tree blocks.
         */
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public int getColorFromItemStack(ItemStack stack, int renderPass) {
            if (this.block instanceof ParameterizedLogBlock) {
                return ((ParameterizedLogBlock) this.block).getTintColor();
            }
            if (this.block instanceof ParameterizedLeafBlock) {
                return ((ParameterizedLeafBlock) this.block).getTintColor();
            }
            if (this.block instanceof ParameterizedSaplingBlock) {
                return ((ParameterizedSaplingBlock) this.block).getTintColor();
            }
            return super.getColorFromItemStack(stack, renderPass);
        }
    }
}
