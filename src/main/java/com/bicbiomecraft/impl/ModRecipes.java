package com.bicbiomecraft.impl;

/**
 * Recipe registration for 1.14.4.
 *
 * All recipes are now JSON files loaded from the data pack:
 *   data/bicbiomecraft/recipes/*_log_to_planks.json  -- 31 log-to-plank shapeless recipes
 *   data/bicbiomecraft/recipes/*_ore_smelting.json    -- ore smelting (TODO)
 *
 * No programmatic recipe registration is needed. GameRegistry.addSmelting() and
 * GameRegistry.addShapelessRecipe() are removed in 1.13.2+.
 */
public class ModRecipes {

    public static void registerAll() {
        // All recipes are JSON-based in 1.14.4. Nothing to register programmatically.
        // 31 plank recipes + 5 reyuki dye recipes = 36 total
        System.out.println("[BicBiomeCraft] Recipes loaded from JSON data pack (36 recipes).");
    }
}
