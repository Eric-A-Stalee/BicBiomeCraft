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
 *
 * In 1.12.2, item registration is event-driven via RegistryEvent.Register<Item>.
 * The IForgeRegistry is passed in from RegistrationHandler.
 *
 * Consolidated from: 113 individual Item* classes in the original
 * PoisenFox-1.7.10 source (SkinkiumSword, TungPick, ItemTungArmor, etc.).
 */
public class ModItems {

    // Flat registry: plain name (no namespace) -> Item instance
    private static final Map<String, Item> REGISTRY = new HashMap<String, Item>();

    // -------------------------------------------------------------------------

    /**
     * Called from RegistrationHandler during RegistryEvent.Register<Item>.
     */
    public static void registerAll(IForgeRegistry<Item> registry) {
        registerBlockItems(registry);
        registerMaterialItems(registry);
        registerStaffs(registry);
    }

    // -------------------------------------------------------------------------
    // ItemBlocks for all registered blocks (1.12.2 requires separate registration)
    // -------------------------------------------------------------------------

    private static void registerBlockItems(IForgeRegistry<Item> registry) {
        // Ore blocks
        if (ModBlocks.oreBlocks != null) {
            for (Block block : ModBlocks.oreBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new net.minecraft.item.Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        // Log blocks: use NamedItemBlock for localized names
        if (ModBlocks.logBlocks != null) {
            for (Block block : ModBlocks.logBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new net.minecraft.item.Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        // Leaf blocks: use NamedItemBlock for localized names
        if (ModBlocks.leafBlocks != null) {
            for (Block block : ModBlocks.leafBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new net.minecraft.item.Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        // Sapling blocks: use NamedItemBlock for localized names
        if (ModBlocks.saplingBlocks != null) {
            for (Block block : ModBlocks.saplingBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new net.minecraft.item.Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        // Huge sapling blocks
        if (ModBlocks.hugeSaplingBlocks != null) {
            for (Block block : ModBlocks.hugeSaplingBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new net.minecraft.item.Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        // Plant blocks (yamariki, hamuraika, sajamila, reyuki)
        if (ModBlocks.plantBlocks != null) {
            for (Block block : ModBlocks.plantBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new net.minecraft.item.Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        // Moss blocks
        if (ModBlocks.mossBlocks != null) {
            for (Block block : ModBlocks.mossBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new net.minecraft.item.Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
        // Cloud blocks
        if (ModBlocks.cloudBlocks != null) {
            for (Block block : ModBlocks.cloudBlocks) {
                if (block != null) {
                    BlockItem itemBlock = new BlockItem(block, new net.minecraft.item.Item.Properties());
                    itemBlock.setRegistryName(block.getRegistryName());
                    registry.register(itemBlock);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Per-material tools, armor and ingots
    // -------------------------------------------------------------------------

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

    // -------------------------------------------------------------------------
    // Staffs
    // -------------------------------------------------------------------------

    private static void registerStaffs(IForgeRegistry<Item> registry) {
        for (StaffDefinition staff : StaffDefinitions.ALL) {
            String name = stripNamespace(staff.id());
            register(registry, new ParameterizedStaff(staff), name);
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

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
