package com.bicbiomecraft.impl;

/**
 * OreDictionary registration -- STUBBED for 1.13.2.
 *
 * In 1.13.2, OreDictionary is removed. Item/block tags (data packs) replace
 * ore dictionary entries. Tag JSON files should be placed in
 * data/bicbiomecraft/tags/items/ and data/bicbiomecraft/tags/blocks/.
 *
 * For now, this class is a no-op stub. Tag-based registration will be added
 * when data pack support is fully implemented.
 *
 * TODO: Create tag JSON files for:
 *   - forge:ores/<material> for each ore block
 *   - forge:ingots/<material> for each ingot
 *   - forge:gems/<material> for crystal materials
 *   - minecraft:logs for all mod logs
 *   - minecraft:leaves for all mod leaves
 *   - minecraft:saplings for all mod saplings
 */
public class ModDictionaries {

    private ModDictionaries() {}

    public static void registerOreDictionary() {
        // OreDictionary removed in 1.13.2 -- tags replace it.
        // Plank crafting recipes should be JSON recipe files.
        System.out.println("[BicBiomeCraft] OreDictionary registration skipped (1.13.2 uses tags).");
    }
}
