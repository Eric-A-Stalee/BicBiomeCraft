package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.registries.RegisterEvent;

import java.util.HashMap;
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

    public static void registerAll(RegisterEvent.RegisterHelper<Block> helper) {
        registerOreBlocks(helper);
        registerTreeBlocks(helper);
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
    private static String stripNamespace(String id) { int c = id.indexOf(':'); return c >= 0 ? id.substring(c + 1) : id; }
    public static Block get(String id) { Block b = REGISTRY.get(id); if (b == null && id != null) System.err.println("[BicBiomeCraft] WARNING: Block not found: " + id); return b; }
}
