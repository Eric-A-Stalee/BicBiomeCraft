package com.bicbiomecraft.data;

/**
 * All 12 staff weapons consolidated from the original mod's individual item classes.
 *
 * Original pattern: Each staff was a separate ItemStaff subclass — 12 classes total.
 * Consolidated here into 12 StaffDefinition records parameterized by line and tier.
 *
 * Crafting progression: Base → Warsong (4× TungIngot + Base) → Legendary/Omega (4× TungIngot + Warsong)
 *
 * Values extracted from: ItemBongikaStaff.java, ItemWarsongBongikaStaff.java, etc. (V7.0 decompile + PoisenFox ref)
 */
public final class StaffDefinitions {

    private StaffDefinitions() {}

    // === Bongika Line (Explosive) ===
    public static final StaffDefinition BONGIKA = new StaffDefinition(
        "bicbiome:bongika_staff", "Bongika Staff",
        new String[]{"ItemBongikaStaff"},
        StaffDefinition.StaffLine.BONGIKA, StaffDefinition.StaffTier.BASE,
        "bicbiome:bongika_arrow", "minecraft:coal", 0, null
    );
    public static final StaffDefinition WARSONG_BONGIKA = new StaffDefinition(
        "bicbiome:warsong_bongika_staff", "Warsong Bongika Staff",
        new String[]{"ItemWarsongBongikaStaff"},
        StaffDefinition.StaffLine.BONGIKA, StaffDefinition.StaffTier.WARSONG,
        "bicbiome:warsong_bongika_arrow", "minecraft:coal", 0, "bicbiome:bongika_staff"
    );
    public static final StaffDefinition OMEGA_BONGIKA = new StaffDefinition(
        "bicbiome:omega_bongika_staff", "Omega Bongika Staff",
        new String[]{"ItemOmegaBongikaStaff"},
        StaffDefinition.StaffLine.BONGIKA, StaffDefinition.StaffTier.OMEGA,
        "bicbiome:omega_bongika_arrow", "minecraft:coal", 0, "bicbiome:warsong_bongika_staff"
    );

    // === Firerar Line (Fire) ===
    public static final StaffDefinition FIRERAR = new StaffDefinition(
        "bicbiome:firerar_staff", "Firerar Staff",
        new String[]{"ItemFirerarStaff"},
        StaffDefinition.StaffLine.FIRERAR, StaffDefinition.StaffTier.BASE,
        "bicbiome:firerar_arrow", "minecraft:coal", 0, null
    );
    public static final StaffDefinition WARSONG_FIRERAR = new StaffDefinition(
        "bicbiome:warsong_firerar_staff", "Warsong Firerar Staff",
        new String[]{"ItemWarsongFirerarStaff"},
        StaffDefinition.StaffLine.FIRERAR, StaffDefinition.StaffTier.WARSONG,
        "bicbiome:warsong_firerar_arrow", "minecraft:coal", 0, "bicbiome:firerar_staff"
    );

    // === Glassium (standalone, no tiers) ===
    public static final StaffDefinition GLASSIUM = new StaffDefinition(
        "bicbiome:glassium_staff", "Glassium Staff",
        new String[]{"ItemGlassiumStaff"},
        StaffDefinition.StaffLine.GLASSIUM, StaffDefinition.StaffTier.BASE,
        "bicbiome:glassium_arrow", "minecraft:coal", 0, null
    );

    // === Teleporium Line (Teleportation/Summoning) ===
    public static final StaffDefinition TELEPORIUM = new StaffDefinition(
        "bicbiome:teleporium_staff", "Goodmaki Staff",
        new String[]{"ItemTeleporiumStaff (displayed as 'Goodmaki Staff')"},
        StaffDefinition.StaffLine.TELEPORIUM, StaffDefinition.StaffTier.BASE,
        "bicbiome:teleporium_arrow", "minecraft:coal", 0, null
    );
    public static final StaffDefinition WARSONG_TELEPORIUM = new StaffDefinition(
        "bicbiome:warsong_teleporium_staff", "Warsong Teleporium Staff",
        new String[]{"ItemWarsongTeleporiumStaff"},
        StaffDefinition.StaffLine.TELEPORIUM, StaffDefinition.StaffTier.WARSONG,
        "bicbiome:warsong_teleporium_arrow", "minecraft:coal", 0, "bicbiome:teleporium_staff"
    );
    public static final StaffDefinition LEGENDARY_TELEPORIUM = new StaffDefinition(
        "bicbiome:legendary_warsong_teleporium_staff", "Legendary Warsong Teleporium Staff",
        new String[]{"ItemLegendaryWarsongTeleporiumStaff"},
        StaffDefinition.StaffLine.TELEPORIUM, StaffDefinition.StaffTier.LEGENDARY,
        "bicbiome:legendary_warsong_teleporium_arrow", "minecraft:coal", 384, "bicbiome:warsong_teleporium_staff"
    );

    // === Forbidden Line (Entity Replacement/Summoning) ===
    public static final StaffDefinition FORBIDDEN = new StaffDefinition(
        "bicbiome:forbidden_staff", "Forbidden Staff",
        new String[]{"ItemForbiddenStaff"},
        StaffDefinition.StaffLine.FORBIDDEN, StaffDefinition.StaffTier.BASE,
        "bicbiome:forbidden_arrow", "minecraft:coal", 0, null
    );
    public static final StaffDefinition WARSONG_FORBIDDEN = new StaffDefinition(
        "bicbiome:warsong_forbidden_staff", "Warsong Forbidden Staff",
        new String[]{"ItemWarsongForbiddenStaff"},
        StaffDefinition.StaffLine.FORBIDDEN, StaffDefinition.StaffTier.WARSONG,
        "bicbiome:warsong_forbidden_arrow", "minecraft:coal", 0, "bicbiome:forbidden_staff"
    );
    public static final StaffDefinition LEGENDARY_FORBIDDEN = new StaffDefinition(
        "bicbiome:legendary_warsong_forbidden_staff", "Legendary Warsong Forbidden Staff",
        new String[]{"ItemLegendaryWarsongForbiddenStaff"},
        StaffDefinition.StaffLine.FORBIDDEN, StaffDefinition.StaffTier.LEGENDARY,
        "bicbiome:legendary_warsong_forbidden_arrow", "minecraft:coal", 0, "bicbiome:warsong_forbidden_staff"
    );

    public static final StaffDefinition[] ALL = {
        BONGIKA, WARSONG_BONGIKA, OMEGA_BONGIKA,
        FIRERAR, WARSONG_FIRERAR,
        GLASSIUM,
        TELEPORIUM, WARSONG_TELEPORIUM, LEGENDARY_TELEPORIUM,
        FORBIDDEN, WARSONG_FORBIDDEN, LEGENDARY_FORBIDDEN
    };
}
