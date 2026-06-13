package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.item.Item;

/**
 * Ingot item for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - CreativeModeTab.TAB_MATERIALS removed -> creative tab items added via CreativeModeTabEvent
 * - Item.Properties.tab() removed -> use event-based creative tab registration
 */
public class ParameterizedIngot extends Item {
    private final MaterialDefinition material;
    public ParameterizedIngot(MaterialDefinition material) {
        super(new Item.Properties().stacksTo(64));
        this.material = material;
    }
    public MaterialDefinition getMaterial() { return material; }
}
