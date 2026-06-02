package com.bicbiomecraft.data;

public record MaterialDefinition(
    String id,
    String displayName,
    String[] consolidatedFrom,
    int harvestLevel,
    int durability,
    float miningSpeed,
    float attackDamage,
    int enchantability,
    ArmorStats armorStats,
    int color,
    OreGeneration oreGen,
    SpecialEffect weaponEffect,
    SpecialEffect armorEffect
) {
    public record ArmorStats(
        int durability,
        int helmet,
        int chestplate,
        int leggings,
        int boots,
        int enchantability
    ) {
        public int totalProtection() {
            return helmet + chestplate + leggings + boots;
        }
    }

    public record OreGeneration(
        boolean spawnsInOverworld,
        boolean spawnsInNether,
        boolean biomeGated,
        int minY,
        int maxY,
        int veinSize,
        int veinsPerChunk
    ) {}
}
