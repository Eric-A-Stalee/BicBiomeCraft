package com.bicbiomecraft.impl;

/**
 * Recipe registration for Forge 1.19.4.
 *
 * All recipes are JSON-based in data/bicbiomecraft/recipes/:
 * - 79 tool/armor shaped crafting recipes (8 materials x ~10 items)
 * - 31 plank shapeless crafting recipes (all log types -> planks)
 * - 8 ore smelting recipes (ore -> ingot)
 *
 * Total: 118 recipe JSON files.
 *
 * In 1.13+, recipes must be in data/ (not assets/). The JSON datapack system
 * handles discovery and loading automatically -- no programmatic registration needed.
 */
public class ModRecipes {

    public static void registerAll() {
        // All recipes are JSON-based in data/bicbiomecraft/recipes/.
        // 79 crafting + 31 plank + 8 smelting = 118 recipe files.
        System.out.println("[BicBiomeCraft] Recipe registration: 118 JSON recipes in data/bicbiomecraft/recipes/.");
    }
}
