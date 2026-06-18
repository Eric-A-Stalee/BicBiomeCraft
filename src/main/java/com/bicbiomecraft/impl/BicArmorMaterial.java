package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ArmorMaterial factory for 1.21.1.
 *
 * In 1.21, ArmorMaterial is a final record (not an interface). Material instances
 * are data-driven and must be registered as Holders. For programmatic registration
 * we create ArmorMaterial records and wrap them in direct Holders.
 */
public class BicArmorMaterial {
    private static final Map<String, Holder<ArmorMaterial>> HOLDER_CACHE = new HashMap<>();
    private static final int[] DURABILITY_BY_TYPE = {11, 16, 15, 13}; // BOOTS, LEGGINGS, CHESTPLATE, HELMET

    public static Holder<ArmorMaterial> getOrCreate(MaterialDefinition material) {
        return HOLDER_CACHE.computeIfAbsent(material.id(), id -> {
            MaterialDefinition.ArmorStats stats = material.armorStats();
            Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
            defense.put(ArmorItem.Type.BOOTS, stats.boots());
            defense.put(ArmorItem.Type.LEGGINGS, stats.leggings());
            defense.put(ArmorItem.Type.CHESTPLATE, stats.chestplate());
            defense.put(ArmorItem.Type.HELMET, stats.helmet());

            String layerName = "bicbiomecraft:" + material.id().replace("bicbiome:", "");
            ArmorMaterial mat = new ArmorMaterial(
                defense,
                stats.enchantability(),
                SoundEvents.ARMOR_EQUIP_IRON,
                () -> Ingredient.EMPTY,
                List.of(new ArmorMaterial.Layer(ResourceLocation.parse(layerName))),
                0.0F,
                0.0F
            );
            return Holder.direct(mat);
        });
    }

    /** Returns the durability multiplier for a given armor type based on material stats. */
    public static int getDurability(MaterialDefinition material, ArmorItem.Type type) {
        return DURABILITY_BY_TYPE[type.ordinal()] * (material.armorStats().durability() / 15);
    }
}
