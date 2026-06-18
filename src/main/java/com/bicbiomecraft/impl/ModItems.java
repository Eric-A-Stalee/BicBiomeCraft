package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Item registration for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - setRegistryName() removed -> RegisterEvent.RegisterHelper.register(ResourceLocation, T)
 * - IForgeRegistry<Item> -> RegisterEvent.RegisterHelper<Item>
 * - block.getRegistryName() removed -> BuiltInRegistries.BLOCK.getKey(block)
 */
public class ModItems {
    private static final Map<String, Item> REGISTRY = new HashMap<>();

    public static void registerAll(RegisterEvent.RegisterHelper<Item> helper) {
        registerBlockItems(helper);
        registerMaterialItems(helper);
        registerStaffs(helper);
    }
    private static void registerBlockItems(RegisterEvent.RegisterHelper<Item> helper) {
        Block[][] arrays = { ModBlocks.oreBlocks, ModBlocks.logBlocks, ModBlocks.leafBlocks, ModBlocks.saplingBlocks,
                             ModBlocks.hugeSaplingBlocks, ModBlocks.cloudBlocks,
                             ModBlocks.plantBlocks, ModBlocks.mossBlocks,
                             ModBlocks.tintedGrassBlocks };
        for (Block[] blocks : arrays) {
            if (blocks == null) continue;
            for (Block block : blocks) {
                if (block != null) {
                    Item.Properties props = new Item.Properties();
                    BlockItem itemBlock = createBlockItem(block, props);
                    ResourceLocation key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
                    if (key != null) {
                        helper.register(key, itemBlock);
                    }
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
        } else if (block instanceof ParameterizedGrassBlock) {
            ParameterizedGrassBlock grass = (ParameterizedGrassBlock) block;
            return new BlockItem(block, props) {
                @Override
                public net.minecraft.network.chat.Component getName(net.minecraft.world.item.ItemStack stack) {
                    return grass.getName();
                }
            };
        }
        return new BlockItem(block, props);
    }
    private static void registerMaterialItems(RegisterEvent.RegisterHelper<Item> helper) {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base = stripNamespace(mat.id());
            register(helper, new ParameterizedSword(mat), base + "_sword");
            register(helper, new ParameterizedPickaxe(mat), base + "_pickaxe");
            register(helper, new ParameterizedAxe(mat), base + "_axe");
            register(helper, new ParameterizedSpade(mat), base + "_spade");
            register(helper, new ParameterizedHoe(mat), base + "_hoe");
            register(helper, new ParameterizedArmor(mat, 0), base + "_helmet");
            register(helper, new ParameterizedArmor(mat, 1), base + "_chestplate");
            register(helper, new ParameterizedArmor(mat, 2), base + "_leggings");
            register(helper, new ParameterizedArmor(mat, 3), base + "_boots");
            register(helper, new ParameterizedIngot(mat), base + "_ingot");
        }
    }
    private static void registerStaffs(RegisterEvent.RegisterHelper<Item> helper) {
        for (StaffDefinition staff : StaffDefinitions.ALL) { register(helper, new ParameterizedStaff(staff), stripNamespace(staff.id())); }
    }
    private static void register(RegisterEvent.RegisterHelper<Item> helper, Item item, String name) {
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, name), item);
        REGISTRY.put(name, item);
    }
    private static String stripNamespace(String id) { int c = id.indexOf(':'); return c >= 0 ? id.substring(c + 1) : id; }
    public static Item get(String name) { Item i = REGISTRY.get(name); if (i == null && name != null) System.err.println("[BicBiomeCraft] WARNING: Item not found: " + name); return i; }
}
