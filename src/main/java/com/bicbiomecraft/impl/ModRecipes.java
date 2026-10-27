package com.bicbiomecraft.impl;

/**
 * Recipe registration -- STUBBED since 1.13.2.
 *
 * All recipes (including smelting and blasting) are JSON files in
 * data/bicbiomecraft/recipe/ (singular since 1.21). GameRegistry.addSmelting() is removed.
 *
 * Smelting recipe JSON format (1.21.1):
 *   { "type": "minecraft:smelting",
 *     "ingredient": { "item": "bicbiomecraft:harmura_ore" },
 *     "result": { "id": "bicbiomecraft:harmura_ingot" },
 *     "experience": 1.0, "cookingtime": 200 }
 */
public class ModRecipes {

    public static void registerAll() {
        // All recipes are now JSON-based in 1.13.2.
        System.out.println("[BicBiomeCraft] Recipe registration skipped (1.13.2 uses JSON recipes).");
    }
}
