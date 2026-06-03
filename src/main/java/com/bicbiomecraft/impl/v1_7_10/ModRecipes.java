package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Registers all crafting and smelting recipes.
 *
 * Consolidated from: hundreds of {@code GameRegistry.addRecipe} /
 * {@code GameRegistry.addSmelting} calls in the original Bicbiome.java init()
 * and any companion recipe classes.
 *
 * Tool patterns (matches PoisenFox-1.7.10 originals):
 *   pickaxe   "XXX / _S_ / _S_"
 *   axe       "XX_ / XS_ / _S_"
 *   sword     "_X_ / _X_ / _S_"
 *   hoe       "XX_ / _S_ / _S_"
 *   spade     "_X_ / _S_ / _S_"
 *
 * Armor patterns:
 *   helmet      "XXX / X_X"
 *   chestplate  "X_X / XXX / XXX"
 *   leggings    "XXX / X_X / X_X"
 *   boots       "X_X / X_X"
 *
 * Staff upgrade pattern (Warsong / Legendary):
 *   "_X_ / XSX / _X_"  where X = tungingot, S = base staff
 *
 * TODO: flesh out each registration block once ParameterizedIngot /
 *       ParameterizedSword etc. are fully implemented and the item registry
 *       lookup via ModItems.get() is reliable.
 */
public class ModRecipes {

    public static void registerAll() {
        registerToolRecipes();
        registerArmorRecipes();
        registerSmeltingRecipes();
        registerStaffRecipes();
    }

    // -------------------------------------------------------------------------
    // Tools — one full set per material
    // -------------------------------------------------------------------------

    private static void registerToolRecipes() {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base   = stripNamespace(mat.id());
            Item   ingot  = ModItems.get(base + "_ingot");
            if (ingot == null) continue;  // skip if item not yet registered

            Item pick   = ModItems.get(base + "_pickaxe");
            Item axe    = ModItems.get(base + "_axe");
            Item sword  = ModItems.get(base + "_sword");
            Item hoe    = ModItems.get(base + "_hoe");
            Item spade  = ModItems.get(base + "_spade");

            if (pick  != null) GameRegistry.addRecipe(new ItemStack(pick),  "XXX", " S ", " S ", 'X', ingot, 'S', Items.stick);
            if (axe   != null) GameRegistry.addRecipe(new ItemStack(axe),   "XX ", "XS ", " S ", 'X', ingot, 'S', Items.stick);
            if (sword != null) GameRegistry.addRecipe(new ItemStack(sword),  " X ", " X ", " S ", 'X', ingot, 'S', Items.stick);
            if (hoe   != null) GameRegistry.addRecipe(new ItemStack(hoe),   "XX ", " S ", " S ", 'X', ingot, 'S', Items.stick);
            if (spade != null) GameRegistry.addRecipe(new ItemStack(spade),  " X ", " S ", " S ", 'X', ingot, 'S', Items.stick);
        }
    }

    // -------------------------------------------------------------------------
    // Armor — one full set per material
    // -------------------------------------------------------------------------

    private static void registerArmorRecipes() {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base  = stripNamespace(mat.id());
            Item   ingot = ModItems.get(base + "_ingot");
            if (ingot == null) continue;

            Item helmet     = ModItems.get(base + "_helmet");
            Item chestplate = ModItems.get(base + "_chestplate");
            Item leggings   = ModItems.get(base + "_leggings");
            Item boots      = ModItems.get(base + "_boots");

            if (helmet     != null) GameRegistry.addRecipe(new ItemStack(helmet),     "XXX", "X X",           'X', ingot);
            if (chestplate != null) GameRegistry.addRecipe(new ItemStack(chestplate), "X X", "XXX", "XXX",    'X', ingot);
            if (leggings   != null) GameRegistry.addRecipe(new ItemStack(leggings),   "XXX", "X X", "X X",    'X', ingot);
            if (boots      != null) GameRegistry.addRecipe(new ItemStack(boots),      "X X", "X X",           'X', ingot);
        }
    }

    // -------------------------------------------------------------------------
    // Smelting — ore block → ingot
    // -------------------------------------------------------------------------

    private static void registerSmeltingRecipes() {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base    = stripNamespace(mat.id());
            Item   ingot   = ModItems.get(base + "_ingot");
            net.minecraft.block.Block oreBlock = ModBlocks.get(mat.id() + "_ore");
            if (ingot != null && oreBlock != null) {
                // XP reward scales loosely with harvest level, matching the
                // values in the original Bicbiome.java (2.0 – 6.0 XP).
                float xp = 2.0f + mat.harvestLevel() * 0.5f;
                GameRegistry.addSmelting(oreBlock, new ItemStack(ingot), xp);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Staff recipes — base craft + Warsong/Legendary upgrade chain
    // -------------------------------------------------------------------------

    private static void registerStaffRecipes() {
        // The tung ingot is the universal staff component (matches original).
        Item tungIngot = ModItems.get("tung_ingot");

        for (StaffDefinition staff : StaffDefinitions.ALL) {
            Item staffItem = ModItems.get(stripNamespace(staff.id()));
            if (staffItem == null) continue;

            switch (staff.tier()) {
                case BASE: {
                    // Base staff: "  S / _X_ / X  "  where X = tungIngot,
                    // S = the ammo/component item.
                    Item ammo = resolveAmmoItem(staff.ammoItemId());
                    if (tungIngot != null && ammo != null) {
                        GameRegistry.addRecipe(new ItemStack(staffItem),
                                "  S", " X ", "X  ", 'X', tungIngot, 'S', ammo);
                    }
                    break;
                }
                case WARSONG:
                case OMEGA:
                case LEGENDARY: {
                    // Upgrade staff: " X_ / XSX / _X_"  where X = tungIngot,
                    // S = the staff being upgraded (craftFrom).
                    Item source = resolveStaffItem(staff.craftFrom());
                    if (tungIngot != null && source != null) {
                        GameRegistry.addRecipe(new ItemStack(staffItem),
                                " X ", "XSX", " X ", 'X', tungIngot, 'S', source);
                    }
                    break;
                }
                default:
                    break;
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Resolve an ammo item id (may be a vanilla item name or a mod item). */
    private static Item resolveAmmoItem(String ammoId) {
        if (ammoId == null || ammoId.isEmpty()) return null;
        // Try mod registry first, fall back to vanilla Items field lookup.
        Item mod = ModItems.get(stripNamespace(ammoId));
        if (mod != null) return mod;
        // Common vanilla ammo items used in the original recipes:
        if ("minecraft:coal".equals(ammoId))      return Items.coal;
        if ("minecraft:gunpowder".equals(ammoId)) return Items.gunpowder;
        if ("minecraft:porkchop".equals(ammoId))  return Items.porkchop;
        if ("minecraft:glass".equals(ammoId))     return net.minecraft.init.Blocks.glass != null ? Item.getItemFromBlock(net.minecraft.init.Blocks.glass) : null;
        if ("minecraft:obsidian".equals(ammoId))  return Item.getItemFromBlock(net.minecraft.init.Blocks.obsidian);
        return null;
    }

    /** Resolve the source staff item for an upgrade recipe. */
    private static Item resolveStaffItem(String staffId) {
        if (staffId == null || staffId.isEmpty()) return null;
        return ModItems.get(stripNamespace(staffId));
    }

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
