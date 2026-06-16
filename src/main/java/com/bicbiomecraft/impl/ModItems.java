package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;

import java.util.HashMap;
import java.util.Map;

/**
 * Item registration for Fabric 1.20.1.
 * Uses Registry.register() instead of Forge's RegisterEvent.
 */
public class ModItems {
    private static final Map<String, Item> REGISTRY = new HashMap<>();

    public static void registerAll() {
        registerBlockItems();
        registerMaterialItems();
        registerStaffs();
    }

    private static void registerBlockItems() {
        Block[][] arrays = {
            ModBlocks.oreBlocks, ModBlocks.logBlocks, ModBlocks.leafBlocks,
            ModBlocks.saplingBlocks, ModBlocks.hugeSaplingBlocks,
            ModBlocks.cloudBlocks, ModBlocks.plantBlocks, ModBlocks.mossBlocks,
            ModBlocks.tintedGrassBlocks
        };
        for (Block[] blocks : arrays) {
            if (blocks == null) continue;
            for (Block block : blocks) {
                if (block != null) {
                    BlockItem itemBlock = createBlockItem(block, new Item.Properties());
                    ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
                    if (key != null) {
                        Registry.register(BuiltInRegistries.ITEM, key, itemBlock);
                    }
                }
            }
        }
    }

    private static BlockItem createBlockItem(Block block, Item.Properties props) {
        if (block instanceof ParameterizedLeafBlock leaf && leaf.getTree().dyeColorName() != null)
            return new TintedBlockItem(block, leaf.getTree(), "leaves", props);
        if (block instanceof ParameterizedLogBlock log && log.getTree().dyeColorName() != null)
            return new TintedBlockItem(block, log.getTree(), "log", props);
        if (block instanceof ParameterizedSaplingBlock sap && sap.getTree().dyeColorName() != null)
            return new TintedBlockItem(block, sap.getTree(), "sapling", props);
        if (block instanceof ParameterizedGrassBlock grass) {
            return new BlockItem(block, props) {
                @Override
                public net.minecraft.network.chat.Component getName(net.minecraft.world.item.ItemStack stack) {
                    return grass.getName();
                }
            };
        }
        return new BlockItem(block, props);
    }

    private static void registerMaterialItems() {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base = stripNamespace(mat.id());
            register(new ParameterizedSword(mat), base + "_sword");
            register(new ParameterizedPickaxe(mat), base + "_pickaxe");
            register(new ParameterizedAxe(mat), base + "_axe");
            register(new ParameterizedSpade(mat), base + "_spade");
            register(new ParameterizedHoe(mat), base + "_hoe");
            register(new ParameterizedArmor(mat, 0), base + "_helmet");
            register(new ParameterizedArmor(mat, 1), base + "_chestplate");
            register(new ParameterizedArmor(mat, 2), base + "_leggings");
            register(new ParameterizedArmor(mat, 3), base + "_boots");
            register(new ParameterizedIngot(mat), base + "_ingot");
        }
    }

    private static void registerStaffs() {
        for (StaffDefinition staff : StaffDefinitions.ALL) {
            register(new ParameterizedStaff(staff), stripNamespace(staff.id()));
        }
    }

    private static void register(Item item, String name) {
        Registry.register(BuiltInRegistries.ITEM, new ResourceLocation(BicBiomeCraftMod.MODID, name), item);
        REGISTRY.put(name, item);
    }

    private static String stripNamespace(String id) {
        int c = id.indexOf(':');
        return c >= 0 ? id.substring(c + 1) : id;
    }

    public static Item get(String name) {
        Item i = REGISTRY.get(name);
        if (i == null && name != null)
            System.err.println("[BicBiomeCraft] WARNING: Item not found: " + name);
        return i;
    }
}
