package com.bicbiomecraft.data;

/**
 * All 8 material tiers consolidated from the original mod's individual item/block classes.
 *
 * Original pattern: Each material had separate classes for sword, pickaxe, axe, spade, hoe,
 * helmet, chestplate, leggings, boots, ore block, and ingot — 8 materials × ~14 classes = ~112 classes.
 * Consolidated here into 8 MaterialDefinition records that parameterize a single set of tool/armor classes.
 *
 * Values extracted from: Bicbiome.java (PoisenFox 1.7.10 reference) EnumHelper.addToolMaterial / addArmorMaterial
 */
public final class MaterialDefinitions {

    private MaterialDefinitions() {}

    // === Tier 1: Harmura (lowest) ===
    // Consolidated from: ItemHarmuraPickaxe, ItemHarmuraAxe, ItemHarmuraSpade, ItemHarmuraHoe,
    //   ItemHarmuraSword, ItemHarmuraHelmet, ItemHarmuraChest, ItemHarmuraLegs, ItemHarmuraBoots,
    //   BlockHarmura (ore), ItemHarmuraIngot
    public static final MaterialDefinition HARMURA = new MaterialDefinition(
        "bicbiome:harmura",
        "Harmura",
        new String[]{"ItemHarmura*", "BlockHarmura", "ItemHarmuraIngot"},
        2,      // harvestLevel
        232,    // durability
        5.0f,   // miningSpeed
        2.0f,   // attackDamage
        5,      // enchantability (tool)
        new MaterialDefinition.ArmorStats(200, 2, 3, 3, 2, 9),
        0xCC9900,  // color (golden brown)
        new MaterialDefinition.OreGeneration(true, false, false, -64, 72, 5, 10),
        SpecialEffect.NONE,
        SpecialEffect.NONE
    );

    // === Tier 2: Skinkium ===
    // Consolidated from: ItemSkinkium*, BlockSkinkium, ItemSkinkiumCrystal
    public static final MaterialDefinition SKINKIUM = new MaterialDefinition(
        "bicbiome:skinkium",
        "Skinkium",
        new String[]{"ItemSkinkium*", "BlockSkinkium", "ItemSkinkiumCrystal"},
        3,      // harvestLevel
        500,    // durability
        7.0f,   // miningSpeed
        2.0f,   // attackDamage
        5,      // enchantability
        new MaterialDefinition.ArmorStats(300, 3, 5, 4, 2, 5),
        0x33CCFF,  // color (cyan crystal)
        new MaterialDefinition.OreGeneration(true, false, false, -64, 72, 5, 10),
        SpecialEffect.NONE,
        SpecialEffect.NONE
    );

    // === Tier 3: Wakadewia (V7.0 name: Wawokinium) — FIRE effect ===
    // Consolidated from: ItemWawokinium* (V7.0) / ItemWakadewia* (1.7.10), BlockWawokinium, ItemWawokiniumCrystal
    public static final MaterialDefinition WAKADEWIA = new MaterialDefinition(
        "bicbiome:wakadewia",
        "Wakadewia",
        new String[]{"ItemWawokinium* (V7.0)", "ItemWakadewia* (1.7.10)", "BlockWawokinium", "ItemWawokiniumCrystal"},
        2,      // harvestLevel
        500,    // durability
        12.0f,  // miningSpeed
        4.0f,   // attackDamage
        7,      // enchantability
        new MaterialDefinition.ArmorStats(800, 6, 10, 4, 4, 4),
        0xFF6600,  // color (fiery orange)
        new MaterialDefinition.OreGeneration(true, false, false, -64, 72, 5, 10),
        SpecialEffect.FIRE,
        SpecialEffect.NONE
    );

    // === Tier 4: BicBoinium ===
    // Consolidated from: ItemBicBoinium*, BlockBicBoinium, ItemBicBoiniumIngot
    public static final MaterialDefinition BICBOINIUM = new MaterialDefinition(
        "bicbiome:bicboinium",
        "BicBoinium",
        new String[]{"ItemBicBoinium*", "BlockBicBoinium", "ItemBicBoiniumIngot"},
        2,      // harvestLevel
        300,    // durability
        10.0f,  // miningSpeed
        3.0f,   // attackDamage
        5,      // enchantability
        new MaterialDefinition.ArmorStats(400, 3, 7, 6, 2, 5),
        0x9933FF,  // color (purple)
        new MaterialDefinition.OreGeneration(true, false, false, -64, 72, 5, 10),
        SpecialEffect.NONE,
        SpecialEffect.NONE
    );

    // === Tier 5: Whlopmore ===
    // Consolidated from: ItemWhlopmore*, BlockWhlopmore, ItemWhlopmoreIngot
    public static final MaterialDefinition WHLOPMORE = new MaterialDefinition(
        "bicbiome:whlopmore",
        "Whlopmore",
        new String[]{"ItemWhlopmore*", "BlockWhlopmore", "ItemWhlopmoreIngot"},
        2,      // harvestLevel
        3000,   // durability
        19.0f,  // miningSpeed
        4.5f,   // attackDamage
        5,      // enchantability
        new MaterialDefinition.ArmorStats(700, 4, 9, 9, 4, 8),
        0x00CC66,  // color (green)
        new MaterialDefinition.OreGeneration(true, false, true, -64, 72, 5, 10),
        SpecialEffect.NONE,
        SpecialEffect.NONE
    );

    // === Tier 6: Crevbura — WITHER effect ===
    // Consolidated from: ItemCrevbura*, BlockCrevbura, ItemCrevburaCrystal
    public static final MaterialDefinition CREVBURA = new MaterialDefinition(
        "bicbiome:crevbura",
        "Crevbura",
        new String[]{"ItemCrevbura*", "BlockCrevbura", "ItemCrevburaCrystal"},
        2,      // harvestLevel
        2500,   // durability
        18.0f,  // miningSpeed
        4.5f,   // attackDamage
        5,      // enchantability
        new MaterialDefinition.ArmorStats(750, 4, 9, 8, 4, 6),
        0x660000,  // color (dark red)
        new MaterialDefinition.OreGeneration(true, false, true, -64, 72, 5, 10),
        SpecialEffect.WITHER,
        SpecialEffect.NONE
    );

    // === Tier 7: Penoium ===
    // Consolidated from: ItemPenoium*, BlockPenoium, ItemPenoiumIngot
    public static final MaterialDefinition PENOIUM = new MaterialDefinition(
        "bicbiome:penoium",
        "Penoium",
        new String[]{"ItemPenoium*", "BlockPenoium", "ItemPenoiumIngot"},
        2,      // harvestLevel
        2500,   // durability
        15.0f,  // miningSpeed
        4.0f,   // attackDamage
        5,      // enchantability
        new MaterialDefinition.ArmorStats(700, 6, 9, 7, 4, 6),
        0xFFCC00,  // color (gold)
        new MaterialDefinition.OreGeneration(true, false, true, -64, 72, 5, 10),
        SpecialEffect.NONE,
        SpecialEffect.NONE
    );

    // === Tier 8: Tung (highest) ===
    // Consolidated from: ItemTung* (Pickaxe/Axe/Spade/Hoe/Sword/Helmet/Chest/Legs/Boots),
    //   BlockTungOre, ItemTungIngot
    // Note: Armor was deliberately nerfed — original values were {4,10,8,4}=26 with comment "Make less op"
    public static final MaterialDefinition TUNG = new MaterialDefinition(
        "bicbiome:tung",
        "Tung",
        new String[]{"ItemTung*", "BlockTungOre (ID 225)", "ItemTungIngot"},
        20,     // harvestLevel (extremely high — mines anything)
        5000,   // durability
        20.0f,  // miningSpeed
        5.0f,   // attackDamage
        5,      // enchantability
        new MaterialDefinition.ArmorStats(1000, 4, 7, 5, 4, 7),
        0x00FFFF,  // color (cyan/tung blue)
        new MaterialDefinition.OreGeneration(true, false, false, -64, 72, 5, 10),
        SpecialEffect.NONE,
        SpecialEffect.NONE
    );

    public static final MaterialDefinition[] ALL = {
        HARMURA, SKINKIUM, WAKADEWIA, BICBOINIUM, WHLOPMORE, CREVBURA, PENOIUM, TUNG
    };
}
