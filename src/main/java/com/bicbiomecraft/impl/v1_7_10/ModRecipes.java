package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Registers smelting recipes programmatically.
 *
 * In 1.12.2, shaped/shapeless crafting recipes must be JSON files under
 * assets/bicbiomecraft/recipes/. Tool, armor, and staff upgrade recipes
 * are defined there. Smelting recipes can still be registered via
 * GameRegistry.addSmelting().
 *
 * JSON recipe files are generated for:
 *   - Tools (sword, pickaxe, axe, spade, hoe) per material
 *   - Armor (helmet, chestplate, leggings, boots) per material
 *   - Staff upgrades (Warsong / Legendary / Omega tiers)
 */
public class ModRecipes {

    public static void registerAll() {
        registerSmeltingRecipes();
        System.out.println("[BicBiomeCraft] Registered smelting recipes. Crafting recipes loaded from JSON.");
    }

    // -------------------------------------------------------------------------
    // Smelting — ore block -> ingot (1.0 XP each)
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
}
