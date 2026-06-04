package com.bicbiomecraft.data;

public final class MaterialDefinition {
    private final String id;
    private final String displayName;
    private final String[] consolidatedFrom;
    private final int harvestLevel;
    private final int durability;
    private final float miningSpeed;
    private final float attackDamage;
    private final int enchantability;
    private final ArmorStats armorStats;
    private final int color;
    private final OreGeneration oreGen;
    private final SpecialEffect weaponEffect;
    private final SpecialEffect armorEffect;

    public MaterialDefinition(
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
            SpecialEffect armorEffect) {
        this.id = id;
        this.displayName = displayName;
        this.consolidatedFrom = consolidatedFrom;
        this.harvestLevel = harvestLevel;
        this.durability = durability;
        this.miningSpeed = miningSpeed;
        this.attackDamage = attackDamage;
        this.enchantability = enchantability;
        this.armorStats = armorStats;
        this.color = color;
        this.oreGen = oreGen;
        this.weaponEffect = weaponEffect;
        this.armorEffect = armorEffect;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String[] consolidatedFrom() { return consolidatedFrom; }
    public int harvestLevel() { return harvestLevel; }
    public int durability() { return durability; }
    public float miningSpeed() { return miningSpeed; }
    public float attackDamage() { return attackDamage; }
    public int enchantability() { return enchantability; }
    public ArmorStats armorStats() { return armorStats; }
    public int color() { return color; }
    public OreGeneration oreGen() { return oreGen; }
    public SpecialEffect weaponEffect() { return weaponEffect; }
    public SpecialEffect armorEffect() { return armorEffect; }

    public static final class ArmorStats {
        private final int durability;
        private final int helmet;
        private final int chestplate;
        private final int leggings;
        private final int boots;
        private final int enchantability;

        public ArmorStats(int durability, int helmet, int chestplate, int leggings, int boots, int enchantability) {
            this.durability = durability;
            this.helmet = helmet;
            this.chestplate = chestplate;
            this.leggings = leggings;
            this.boots = boots;
            this.enchantability = enchantability;
        }

        public int durability() { return durability; }
        public int helmet() { return helmet; }
        public int chestplate() { return chestplate; }
        public int leggings() { return leggings; }
        public int boots() { return boots; }
        public int enchantability() { return enchantability; }

        public int totalProtection() {
            return helmet + chestplate + leggings + boots;
        }
    }

    public static final class OreGeneration {
        private final boolean spawnsInOverworld;
        private final boolean spawnsInNether;
        private final boolean biomeGated;
        private final int minY;
        private final int maxY;
        private final int veinSize;
        private final int veinsPerChunk;

        public OreGeneration(
                boolean spawnsInOverworld,
                boolean spawnsInNether,
                boolean biomeGated,
                int minY,
                int maxY,
                int veinSize,
                int veinsPerChunk) {
            this.spawnsInOverworld = spawnsInOverworld;
            this.spawnsInNether = spawnsInNether;
            this.biomeGated = biomeGated;
            this.minY = minY;
            this.maxY = maxY;
            this.veinSize = veinSize;
            this.veinsPerChunk = veinsPerChunk;
        }

        public boolean spawnsInOverworld() { return spawnsInOverworld; }
        public boolean spawnsInNether() { return spawnsInNether; }
        public boolean biomeGated() { return biomeGated; }
        public int minY() { return minY; }
        public int maxY() { return maxY; }
        public int veinSize() { return veinSize; }
        public int veinsPerChunk() { return veinsPerChunk; }
    }
}
