package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.item.Item;

/**
 * Ingot/crystal item for each material.
 * Consolidated from: ItemTungIngot, ItemHarmuraIngot, ItemSkinkiumCrystal, etc.
 */
public class ParameterizedIngot extends Item {

    private final MaterialDefinition material;

    public ParameterizedIngot(MaterialDefinition material) {
        this.material = material;
        String baseName = material.id().replace("bicbiome:", "");
        this.setUnlocalizedName(baseName + "_ingot");
        this.setMaxStackSize(64);
        // Texture mapping: most materials use "<name>ingot" but skinkium and crevbura
        // use "<name>crystal" (matching the original mod's SkinkiumCrystal/CrevburaCrystal items)
        String textureSuffix = (baseName.equals("skinkium") || baseName.equals("crevbura"))
            ? "crystal" : "ingot";
        this.setTextureName("bicbiomecraft:" + baseName + textureSuffix);
    }

    public MaterialDefinition getMaterial() {
        return material;
    }
}
