package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.ItemAxe;
import net.minecraftforge.common.util.EnumHelper;

/**
 * One axe class for all 8 materials.
 * Consolidated from: ItemHarmuraAxe, ItemSkinkiumAxe, etc.
 */
public class ParameterizedAxe extends ItemAxe {

    private final MaterialDefinition material;

    public ParameterizedAxe(MaterialDefinition material) {
        super(EnumHelper.addToolMaterial(
            material.id() + "_axe",
            material.harvestLevel(),
            material.durability(),
            material.miningSpeed(),
            material.attackDamage(),
            material.enchantability()
        ));
        this.material = material;
        String baseName = material.id().replace("bicbiome:", "");
        this.setUnlocalizedName(baseName + "_axe");
        // Texture: e.g. "bicbiomecraft:harmuraaxe" -> assets/bicbiomecraft/textures/items/harmuraaxe.png
        this.setTextureName("bicbiomecraft:" + baseName + "axe");
    }
}
