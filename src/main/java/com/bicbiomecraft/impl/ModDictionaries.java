package com.bicbiomecraft.impl;

/**
 * Tag-based replacement for OreDictionary registration.
 *
 * In 1.15.2, OreDictionary is removed. Block/item tags are defined as JSON files
 * in the data pack and loaded automatically by the game. Forge 1.15.2 does not
 * yet provide TagsUpdatedEvent for programmatic tag injection, so static JSON
 * files are used (same approach as 1.14.4).
 *
 * Tag files created:
 *   data/minecraft/tags/blocks/logs.json     -- all 31 mod log blocks
 *   data/minecraft/tags/blocks/leaves.json   -- all 31 mod leaf blocks
 *   data/minecraft/tags/blocks/saplings.json -- all 31 mod sapling blocks
 *   data/minecraft/tags/items/logs.json      -- item versions of log blocks
 *   data/minecraft/tags/items/leaves.json    -- item versions of leaf blocks
 *   data/minecraft/tags/items/saplings.json  -- item versions of sapling blocks
 *
 * These replace the 1.12.2 OreDictionary entries:
 *   "logWood"     -> minecraft:logs tag
 *   "treeLeaves"  -> minecraft:leaves tag
 *   "treeSapling" -> minecraft:saplings tag
 *
 * Plank crafting recipes (log -> 4 planks) are now JSON recipe files in
 * data/bicbiomecraft/recipes/ instead of programmatic GameRegistry calls.
 */
public class ModDictionaries {

    private ModDictionaries() {}

    public static void registerOreDictionary() {
        // Tags are loaded from JSON data pack files automatically.
        // Plank recipes are JSON recipe files in data/bicbiomecraft/recipes/.
        System.out.println("[BicBiomeCraft] Tags loaded from JSON data pack (logs, leaves, saplings).");
    }
}
