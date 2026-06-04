package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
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
 * Staff upgrade pattern (Warsong / Legendary / Omega):
 *   " X_ / XSX / _X_"  where X = tung_ingot, S = base staff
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
            String prefix = mat.id().replace("bicbiome:", "");
            Item ingot = ModItems.get(prefix + "_ingot");
            if (ingot == null) {
                System.err.println("[BicBiomeCraft] WARNING: Skipping tool recipes for " + mat.id() + " — missing ingot");
                continue;
            }

            Item sword   = ModItems.get(prefix + "_sword");
            Item pickaxe = ModItems.get(prefix + "_pickaxe");
            Item axe     = ModItems.get(prefix + "_axe");
            Item spade   = ModItems.get(prefix + "_spade");
            Item hoe     = ModItems.get(prefix + "_hoe");

            if (sword != null) {
                GameRegistry.addRecipe(new ItemStack(sword),
                        " I ", " I ", " S ",
                        'I', new ItemStack(ingot), 'S', new ItemStack(Items.stick));
            }
            if (pickaxe != null) {
                GameRegistry.addRecipe(new ItemStack(pickaxe),
                        "III", " S ", " S ",
                        'I', new ItemStack(ingot), 'S', new ItemStack(Items.stick));
            }
            if (axe != null) {
                GameRegistry.addRecipe(new ItemStack(axe),
                        "II ", "IS ", " S ",
                        'I', new ItemStack(ingot), 'S', new ItemStack(Items.stick));
            }
            if (spade != null) {
                GameRegistry.addRecipe(new ItemStack(spade),
                        " I ", " S ", " S ",
                        'I', new ItemStack(ingot), 'S', new ItemStack(Items.stick));
            }
            if (hoe != null) {
                GameRegistry.addRecipe(new ItemStack(hoe),
                        "II ", " S ", " S ",
                        'I', new ItemStack(ingot), 'S', new ItemStack(Items.stick));
            }
        }
    }

    // -------------------------------------------------------------------------
    // Armor — one full set per material
    // -------------------------------------------------------------------------

    private static void registerArmorRecipes() {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String prefix = mat.id().replace("bicbiome:", "");
            Item ingot = ModItems.get(prefix + "_ingot");
            if (ingot == null) {
                System.err.println("[BicBiomeCraft] WARNING: Skipping armor recipes for " + mat.id() + " — missing ingot");
                continue;
            }

            Item helmet     = ModItems.get(prefix + "_helmet");
            Item chestplate = ModItems.get(prefix + "_chestplate");
            Item leggings   = ModItems.get(prefix + "_leggings");
            Item boots      = ModItems.get(prefix + "_boots");

            if (helmet != null) {
                GameRegistry.addRecipe(new ItemStack(helmet),
                        "III", "I I",
                        'I', new ItemStack(ingot));
            }
            if (chestplate != null) {
                GameRegistry.addRecipe(new ItemStack(chestplate),
                        "I I", "III", "III",
                        'I', new ItemStack(ingot));
            }
            if (leggings != null) {
                GameRegistry.addRecipe(new ItemStack(leggings),
                        "III", "I I", "I I",
                        'I', new ItemStack(ingot));
            }
            if (boots != null) {
                GameRegistry.addRecipe(new ItemStack(boots),
                        "I I", "I I",
                        'I', new ItemStack(ingot));
            }
        }
    }

    // -------------------------------------------------------------------------
    // Smelting — ore block → ingot (1.0 XP each)
    // -------------------------------------------------------------------------

    private static void registerSmeltingRecipes() {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String prefix = mat.id().replace("bicbiome:", "");
            Block ore   = ModBlocks.get(mat.id() + "_ore");
            Item  ingot = ModItems.get(prefix + "_ingot");
            if (ore != null && ingot != null) {
                GameRegistry.addSmelting(ore, new ItemStack(ingot), 1.0f);
            } else {
                System.err.println("[BicBiomeCraft] WARNING: Skipping smelting recipe for " + mat.id() + " — missing " + (ore == null ? "ore block" : "ingot item"));
            }
        }
    }

    // -------------------------------------------------------------------------
    // Staff upgrade recipes — Warsong / Legendary / Omega only
    // BASE staffs are not crafted here (they require unique ammo items not
    // covered by this data-driven loop).
    // -------------------------------------------------------------------------

    private static void registerStaffRecipes() {
        Item tungIngot = ModItems.get("tung_ingot");
        if (tungIngot == null) {
            System.err.println("[BicBiomeCraft] WARNING: Skipping all staff upgrade recipes — tung_ingot not found");
            return;
        }

        for (StaffDefinition staff : StaffDefinitions.ALL) {
            if (staff.tier() == StaffDefinition.StaffTier.BASE) continue;

            String staffName = staff.id().replace("bicbiome:", "");
            Item staffItem = ModItems.get(staffName);
            String craftFromId = staff.craftFrom();
            if (craftFromId == null || staffItem == null) {
                System.err.println("[BicBiomeCraft] WARNING: Skipping staff recipe for " + staff.id() + " — missing " + (staffItem == null ? "staff item" : "craftFrom definition"));
                continue;
            }

            String baseStaffName = craftFromId.replace("bicbiome:", "");
            Item baseStaff = ModItems.get(baseStaffName);
            if (baseStaff == null) {
                System.err.println("[BicBiomeCraft] WARNING: Skipping staff recipe for " + staff.id() + " — base staff not found: " + baseStaffName);
                continue;
            }

            // Cross pattern: TungIngot on 4 cardinal sides, base staff in centre
            GameRegistry.addRecipe(new ItemStack(staffItem),
                    " I ", "ISI", " I ",
                    'I', new ItemStack(tungIngot), 'S', new ItemStack(baseStaff));
        }
    }
}
