package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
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

    /** Maps slot index (0=head,1=chest,2=legs,3=feet) to EntityEquipmentSlot. */
    private static final EntityEquipmentSlot[] SLOT_MAP = {
        EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST,
        EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET
    };

    public ParameterizedArmor(MaterialDefinition material, int armorSlot) {
        super(createArmorMaterial(material), 0, SLOT_MAP[armorSlot]);
        this.material = material;
        String baseName = material.id().replace("bicbiome:", "");
        this.setUnlocalizedName(baseName + "_" + SLOT_NAMES[armorSlot]);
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
            "bicbiomecraft:" + mat.id().replace("bicbiome:", ""),
            stats.durability(),
            new int[]{stats.boots(), stats.leggings(), stats.chestplate(), stats.helmet()},
            stats.enchantability(),
            SoundEvents.ITEM_ARMOR_EQUIP_IRON,
            0.0F
        );
        ARMOR_MATERIAL_CACHE.put(mat.id(), created);
        return created;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String type) {
        String baseName = material.id().replace("bicbiome:", "");
        if (slot == EntityEquipmentSlot.LEGS) {
            return "bicbiomecraft:textures/armor/" + baseName + "_2.png";
        }
        return "bicbiomecraft:textures/armor/" + baseName + "_1.png";
    }
}
