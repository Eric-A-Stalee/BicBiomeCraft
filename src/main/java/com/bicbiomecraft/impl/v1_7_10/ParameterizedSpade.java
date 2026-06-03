package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.ItemSpade;
import net.minecraftforge.common.util.EnumHelper;

/**
 * One spade class for all 8 materials.
 * Consolidated from: ItemHarmuraSpade, ItemSkinkiumSpade, etc.
 */
public class ParameterizedSpade extends ItemSpade {

    private final MaterialDefinition material;

    public ParameterizedSpade(MaterialDefinition material) {
        super(EnumHelper.addToolMaterial(
            material.id() + "_spade",
            material.harvestLevel(),
            material.durability(),
            material.miningSpeed(),
            material.attackDamage(),
            material.enchantability()
        ));
        this.material = material;
        String baseName = material.id().replace("bicbiome:", "");
        this.setUnlocalizedName(baseName + "_spade");
        // Texture: e.g. "bicbiomecraft:harmurashovel" -> assets/bicbiomecraft/textures/items/harmurashovel.png
        this.setTextureName("bicbiomecraft:" + baseName + "shovel");
    }
}
