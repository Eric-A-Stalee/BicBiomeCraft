package com.bicbiomecraft.impl;

/**
 * Tag registration for Forge 1.19.4 (replaces OreDictionary from pre-1.13).
 *
 * All tags are JSON-based in data/minecraft/tags/:
 * - blocks/logs.json: 31 mod log blocks -> minecraft:logs tag
 * - blocks/leaves.json: 31 mod leaf blocks -> minecraft:leaves tag
 * - blocks/saplings.json: 31 mod sapling blocks -> minecraft:saplings tag
 * - items/logs.json: 31 mod log items -> minecraft:logs tag
 * - items/leaves.json: 31 mod leaf items -> minecraft:leaves tag
 * - items/saplings.json: 31 mod sapling items -> minecraft:saplings tag
 *
 * The JSON datapack system handles discovery and loading automatically.
 * Plank crafting recipes reference individual items (not tags) since each
 * log type maps to a specific plank type (oak/birch/spruce/acacia).
 */
public class ModDictionaries {

    private ModDictionaries() {}

    public static void registerOreDictionary() {
        // Tags are data-driven in 1.19.4 via JSON files in data/minecraft/tags/.
        // 6 tag files: blocks/{logs,leaves,saplings} + items/{logs,leaves,saplings}.
        System.out.println("[BicBiomeCraft] Tag registration: 6 JSON tag files in data/minecraft/tags/ (logs, leaves, saplings).");
    }
}
