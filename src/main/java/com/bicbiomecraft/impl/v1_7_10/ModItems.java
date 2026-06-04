package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import com.bicbiomecraft.data.MaterialDefinitions;
import com.bicbiomecraft.data.StaffDefinition;
import com.bicbiomecraft.data.StaffDefinitions;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;

import java.util.HashMap;
import java.util.Map;

/**
 * Registers all mod items driven by data definitions.
 *
 * Consolidated from: 113 individual Item* classes in the original
 * PoisenFox-1.7.10 source (SkinkiumSword, TungPick, ItemTungArmor, etc.).
 *
 * Item name convention mirrors the original mod so that existing inventory NBT
 * continues to resolve correctly:
 *   tools  → <materialId>_sword / _pickaxe / _axe / _spade / _hoe
 *   armor  → <materialId>_helmet / _chestplate / _leggings / _boots
 *   ingots → <materialId>_ingot
 *   staffs → <staffId>  (namespace stripped)
 *
 * Parameterized item classes are stubs that will be fleshed out as full Item
 * subclasses in subsequent commits.  Tool/armor materials are constructed
 * inside the parameterized classes from MaterialDefinition data fields.
 *
 * Armor slot indices (matching ItemArmor convention):
 *   0 = helmet, 1 = chestplate, 2 = leggings, 3 = boots
 */
public class ModItems {

    // Flat registry: plain name (no namespace) → Item instance
    private static final Map<String, Item> REGISTRY = new HashMap<String, Item>();

    // -------------------------------------------------------------------------

    public static void registerAll() {
        registerMaterialItems();
        registerStaffs();
    }

    // -------------------------------------------------------------------------
    // Per-material tools, armor and ingots
    // -------------------------------------------------------------------------

    private static void registerMaterialItems() {
        for (MaterialDefinition mat : MaterialDefinitions.ALL) {
            String base = stripNamespace(mat.id());

            register(new ParameterizedSword(mat),      base + "_sword");
            register(new ParameterizedPickaxe(mat),    base + "_pickaxe");
            register(new ParameterizedAxe(mat),        base + "_axe");
            register(new ParameterizedSpade(mat),      base + "_spade");
            register(new ParameterizedHoe(mat),        base + "_hoe");
            register(new ParameterizedArmor(mat, 0),   base + "_helmet");
            register(new ParameterizedArmor(mat, 1),   base + "_chestplate");
            register(new ParameterizedArmor(mat, 2),   base + "_leggings");
            register(new ParameterizedArmor(mat, 3),   base + "_boots");
            register(new ParameterizedIngot(mat),      base + "_ingot");
        }
    }

    // -------------------------------------------------------------------------
    // Staffs
    // -------------------------------------------------------------------------

    private static void registerStaffs() {
        for (StaffDefinition staff : StaffDefinitions.ALL) {
            String name = stripNamespace(staff.id());
            register(new ParameterizedStaff(staff), name);
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static void register(Item item, String name) {
        item.setRegistryName(name);
        GameRegistry.register(item);
        REGISTRY.put(name, item);
    }

    /**
     * Returns the part of a namespaced id after the colon, or the full string
     * if no colon is present.
     */
    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    /**
     * Look up a registered item by its plain registry name (no namespace),
     * e.g. {@code "skinkium_sword"}.
     */
    public static Item get(String name) {
        Item item = REGISTRY.get(name);
        if (item == null && name != null) {
            System.err.println("[BicBiomeCraft] WARNING: Item not found: " + name);
        }
        return item;
    }
}
