package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.HashMap;
import java.util.Map;

public class ModItems {
    private static final Map<String, Item> REGISTRY = new HashMap<>();

    public static void registerAll(IForgeRegistry<Item> registry) {
        registerBlockItems(registry);
        registerMaterialItems(registry);
        registerStaffs(registry);
    }
    private static void registerBlockItems(IForgeRegistry<Item> registry) {
        Block[][] arrays = { ModBlocks.oreBlocks, ModBlocks.logBlocks, ModBlocks.leafBlocks, ModBlocks.saplingBlocks,
                             ModBlocks.hugeSaplingBlocks, ModBlocks.cloudBlocks,
                             ModBlocks.plantBlocks, ModBlocks.mossBlocks,
                             ModBlocks.tintedGrassBlocks };
        for (Block[] blocks : arrays) {
            if (blocks == null) continue;
            for (Block block : blocks) {
                if (block != null) {
                    Item.Properties props = new Item.Properties().tab(CreativeModeTab.TAB_BUILDING_BLOCKS);
                    BlockItem itemBlock = createBlockItem(block, props);
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
    }

    private static BlockItem createBlockItem(Block block, Item.Properties props) {
        if (block instanceof ParameterizedLeafBlock) {
            ParameterizedLeafBlock leaf = (ParameterizedLeafBlock) block;
            if (leaf.getTree().dyeColorName() != null)
                return new TintedBlockItem(block, leaf.getTree(), "leaves", props);
        } else if (block instanceof ParameterizedLogBlock) {
            ParameterizedLogBlock log = (ParameterizedLogBlock) block;
            if (log.getTree().dyeColorName() != null)
                return new TintedBlockItem(block, log.getTree(), "log", props);
        } else if (block instanceof ParameterizedSaplingBlock) {
            ParameterizedSaplingBlock sap = (ParameterizedSaplingBlock) block;
            if (sap.getTree().dyeColorName() != null)
                return new TintedBlockItem(block, sap.getTree(), "sapling", props);
        }
        return new BlockItem(block, props);
    }
    private static void registerMaterialItems(IForgeRegistry<Item> registry) {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base = stripNamespace(mat.id());
            register(registry, new ParameterizedSword(mat), base + "_sword");
            register(registry, new ParameterizedPickaxe(mat), base + "_pickaxe");
            register(registry, new ParameterizedAxe(mat), base + "_axe");
            register(registry, new ParameterizedSpade(mat), base + "_spade");
            register(registry, new ParameterizedHoe(mat), base + "_hoe");
            register(registry, new ParameterizedArmor(mat, 0), base + "_helmet");
            register(registry, new ParameterizedArmor(mat, 1), base + "_chestplate");
            register(registry, new ParameterizedArmor(mat, 2), base + "_leggings");
            register(registry, new ParameterizedArmor(mat, 3), base + "_boots");
            register(registry, new ParameterizedIngot(mat), base + "_ingot");
        }
    }
    private static void registerStaffs(IForgeRegistry<Item> registry) {
        for (StaffDefinition staff : StaffDefinitions.ALL) { register(registry, new ParameterizedStaff(staff), stripNamespace(staff.id())); }
    }
    private static void register(IForgeRegistry<Item> registry, Item item, String name) {
        item.setRegistryName(BicBiomeCraft.MODID, name); registry.register(item); REGISTRY.put(name, item);
    }
    private static String stripNamespace(String id) { int c = id.indexOf(':'); return c >= 0 ? id.substring(c + 1) : id; }
    public static Item get(String name) { Item i = REGISTRY.get(name); if (i == null && name != null) System.err.println("[BicBiomeCraft] WARNING: Item not found: " + name); return i; }
}
