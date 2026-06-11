package com.bicbiomecraft.impl;

/**
 * Recipe registration -- STUBBED for 1.13.2.
 *
 * In 1.13.2, all recipes (including smelting) must be JSON files in
 * data/bicbiomecraft/recipes/. GameRegistry.addSmelting() is removed.
 *
 * Smelting recipe JSON format:
 *   { "type": "minecraft:smelting",
 *     "ingredient": { "item": "bicbiomecraft:harmura_ore" },
 *     "result": "bicbiomecraft:harmura_ingot",
 *     "experience": 1.0, "cookingtime": 200 }
 *
 * TODO: Generate smelting JSON files for all 8 materials.
 */
public class ModRecipes {

    public static void registerAll() {
        // All recipes are now JSON-based in 1.13.2.
        System.out.println("[BicBiomeCraft] Recipe registration skipped (1.13.2 uses JSON recipes).");
    }
}
