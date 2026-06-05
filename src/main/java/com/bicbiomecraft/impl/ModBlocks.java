package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.HashMap;
import java.util.Map;

public class ModBlocks {
    private static final Map<String, Block> REGISTRY = new HashMap<>();
    public static Block[] oreBlocks;
    public static Block[] logBlocks;
    public static Block[] leafBlocks;
    public static Block[] saplingBlocks;

    public static void registerAll(IForgeRegistry<Block> registry) {
        registerOreBlocks(registry);
        registerTreeBlocks(registry);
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
    private static String stripNamespace(String id) { int c = id.indexOf(':'); return c >= 0 ? id.substring(c + 1) : id; }
    public static Block get(String id) { Block b = REGISTRY.get(id); if (b == null && id != null) System.err.println("[BicBiomeCraft] WARNING: Block not found: " + id); return b; }
    public static class NamedItemBlock extends BlockItem {
        public NamedItemBlock(Block block) { super(block, new net.minecraft.world.item.Item.Properties().tab(CreativeModeTab.TAB_BUILDING_BLOCKS)); }
    }
}
