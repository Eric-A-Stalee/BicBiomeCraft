package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;

/**
 * One armor class for all materials and slots.
 * Consolidated from: ItemHarmuraHelmet, ItemHarmuraChest, ItemHarmuraLegs, ItemHarmuraBoots,
 *   ItemSkinkiumHelmet, ... (8 materials x 4 slots = 32 original classes)
 */
public class ParameterizedArmor extends ItemArmor {

    private final MaterialDefinition material;
    private static final String[] SLOT_NAMES = {"helmet", "chestplate", "leggings", "boots"};

    private static final String[] TEXTURE_NAMES = {"helmet", "chest", "legs", "boots"};

    public ParameterizedArmor(MaterialDefinition material, int armorSlot) {
        super(createArmorMaterial(material), 0, armorSlot);
        this.material = material;
        String baseName = material.id().replace("bicbiome:", "");
        this.setUnlocalizedName(baseName + "_" + SLOT_NAMES[armorSlot]);
        // Texture: e.g. "bicbiomecraft:harmurahelmet" -> assets/bicbiomecraft/textures/items/harmurahelmet.png
        this.setTextureName("bicbiomecraft:" + baseName + TEXTURE_NAMES[armorSlot]);
    }

    private static final Map<String, ArmorMaterial> ARMOR_MATERIAL_CACHE = new HashMap<String, ArmorMaterial>();

    private static ArmorMaterial createArmorMaterial(MaterialDefinition mat) {
        ArmorMaterial cached = ARMOR_MATERIAL_CACHE.get(mat.id());
        if (cached != null) {
            return cached;
        }
        MaterialDefinition.ArmorStats stats = mat.armorStats();
        ArmorMaterial created = EnumHelper.addArmorMaterial(
            mat.id() + "_armor",
            stats.durability(),
            new int[]{stats.helmet(), stats.chestplate(), stats.leggings(), stats.boots()},
            stats.enchantability()
        );
        ARMOR_MATERIAL_CACHE.put(mat.id(), created);
        return created;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        String baseName = material.id().replace("bicbiome:", "");
        if (this.armorType == 2) {
            return "bicbiomecraft:textures/armor/" + baseName + "_2.png";
        }
        return "bicbiomecraft:textures/armor/" + baseName + "_1.png";
    }
}
