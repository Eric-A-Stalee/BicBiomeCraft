package com.bicbiomecraft.impl;

/**
 * Recipe registration for 1.15.2.
 *
 * All recipes are JSON files in data/bicbiomecraft/recipes/.
 * GameRegistry.addSmelting() and programmatic recipe APIs are not available.
 * Forge 1.15.2 does not yet provide RecipeProvider for data generation,
 * so static JSON files are used (same approach as 1.14.4).
 *
 * Crafting recipes created (31 total):
 *   data/bicbiomecraft/recipes/<color>_log_to_planks.json
 *     -- shapeless: 1 mod log -> 4 vanilla planks matching vanillaTreeType()
 *     -- custom trees (tung, nether, glass) -> oak_planks
 *     -- tinted trees -> planks matching their archetype (birch, spruce, acacia, oak)
 *
 * Smelting recipe JSON format (for future ore smelting):
 *   { "type": "minecraft:smelting",
 *     "ingredient": { "item": "bicbiomecraft:harmura_ore" },
 *     "result": "bicbiomecraft:harmura_ingot",
 *     "experience": 1.0, "cookingtime": 200 }
 *
 * TODO: Generate smelting JSON files for all 8 materials.
 */
public class ModRecipes {

    public static void registerAll() {
        // All recipes are now JSON-based in 1.15.2.
        // Plank recipes: data/bicbiomecraft/recipes/*_log_to_planks.json
        System.out.println("[BicBiomeCraft] Recipes loaded from JSON data pack (31 plank recipes).");
    }
}
