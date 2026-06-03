package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.ItemPickaxe;
import net.minecraftforge.common.util.EnumHelper;

/**
 * One pickaxe class for all 8 materials.
 * Consolidated from: ItemHarmuraPickaxe, ItemSkinkiumPickaxe, etc.
 */
public class ParameterizedPickaxe extends ItemPickaxe {

    private final MaterialDefinition material;

    public ParameterizedPickaxe(MaterialDefinition material) {
        super(EnumHelper.addToolMaterial(
            material.id() + "_pick",
            material.harvestLevel(),
            material.durability(),
            material.miningSpeed(),
            material.attackDamage(),
            material.enchantability()
        ));
        this.material = material;
        String baseName = material.id().replace("bicbiome:", "");
        this.setUnlocalizedName(baseName + "_pickaxe");
        // Texture: e.g. "bicbiomecraft:harmurapick" -> assets/bicbiomecraft/textures/items/harmurapick.png
        this.setTextureName("bicbiomecraft:" + baseName + "pick");
    }
}
