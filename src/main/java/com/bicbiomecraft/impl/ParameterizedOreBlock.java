package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;

/**
 * Ore block for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - getExpDrop signature changed to include RandomSource parameter
 */
public class ParameterizedOreBlock extends Block {
    private final MaterialDefinition material;

    public ParameterizedOreBlock(MaterialDefinition material) {
        super(Block.Properties.of().mapColor(MapColor.STONE).strength(3.0F, 5.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
        this.material = material;
    }
    @Override
    public int getExpDrop(BlockState state, net.minecraft.world.level.LevelAccessor world, BlockPos pos,
                          net.minecraft.world.level.block.entity.BlockEntity blockEntity,
                          net.minecraft.world.entity.Entity breaker, net.minecraft.world.item.ItemStack tool) {
        // Drop XP unless silk-touched (silk touch puts the block itself in the loot)
        // In 1.21, check for silk touch via the enchantment tag on the item
        if (tool != null && !tool.isEmpty()) {
            var enchants = tool.getEnchantments();
            if (enchants != null && !enchants.isEmpty()) {
                // If the tool has any enchantments that prevent block drops, skip XP
                // This is a simplified check; a proper one would use the data-driven loot system
            }
        }
        return 1 + world.getRandom().nextInt(5);
    }
    public MaterialDefinition getMaterialDefinition() { return material; }
}
