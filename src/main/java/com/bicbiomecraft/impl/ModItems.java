package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.BlockItem;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.HashMap;
import java.util.Map;

/**
 * Registers all mod items driven by data definitions.
 * Migrated to 1.16.5 official mappings.
 */
public class ModItems {

    private static final Map<String, Item> REGISTRY = new HashMap<>();

    public static void registerAll(IForgeRegistry<Item> registry) {
        registerBlockItems(registry);
        registerMaterialItems(registry);
        registerStaffs(registry);
    }

    private static void registerBlockItems(IForgeRegistry<Item> registry) {
        if (ModBlocks.oreBlocks != null) {
            for (Block block : ModBlocks.oreBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        if (ModBlocks.logBlocks != null) {
            for (Block block : ModBlocks.logBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        if (ModBlocks.leafBlocks != null) {
            for (Block block : ModBlocks.leafBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        if (ModBlocks.saplingBlocks != null) {
            for (Block block : ModBlocks.saplingBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        if (ModBlocks.hugeSaplingBlocks != null) {
            for (Block block : ModBlocks.hugeSaplingBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        if (ModBlocks.cloudBlocks != null) {
            for (Block block : ModBlocks.cloudBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
    }

    private static void registerMaterialItems(IForgeRegistry<Item> registry) {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base = stripNamespace(mat.id());
            register(registry, new ParameterizedSword(mat),      base + "_sword");
            register(registry, new ParameterizedPickaxe(mat),    base + "_pickaxe");
            register(registry, new ParameterizedAxe(mat),        base + "_axe");
            register(registry, new ParameterizedSpade(mat),      base + "_spade");
            register(registry, new ParameterizedHoe(mat),        base + "_hoe");
            register(registry, new ParameterizedArmor(mat, 0),   base + "_helmet");
            register(registry, new ParameterizedArmor(mat, 1),   base + "_chestplate");
            register(registry, new ParameterizedArmor(mat, 2),   base + "_leggings");
            register(registry, new ParameterizedArmor(mat, 3),   base + "_boots");
            register(registry, new ParameterizedIngot(mat),      base + "_ingot");
        }
    }

    private static void registerStaffs(IForgeRegistry<Item> registry) {
        for (StaffDefinition staff : StaffDefinitions.ALL) {
            String name = stripNamespace(staff.id());
            register(registry, new ParameterizedStaff(staff), name);
        }
    }

    private static void register(IForgeRegistry<Item> registry, Item item, String name) {
        item.setRegistryName(BicBiomeCraft.MODID, name);
        registry.register(item);
        REGISTRY.put(name, item);
    }

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    public static Item get(String name) {
        Item item = REGISTRY.get(name);
        if (item == null && name != null) {
            System.err.println("[BicBiomeCraft] WARNING: Item not found: " + name);
        }
        return item;
    }
}
