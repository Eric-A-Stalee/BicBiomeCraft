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
 * Ore block for Forge 1.20.1.
 *
 * Migrated from 1.19.4:
 * - Material removed -> BlockBehaviour.Properties.of() with mapColor
 */
public class ParameterizedOreBlock extends Block {
    private final MaterialDefinition material;

    public ParameterizedOreBlock(MaterialDefinition material) {
        super(Block.Properties.of().mapColor(MapColor.STONE).strength(3.0F, 5.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
        this.material = material;
    }
    @Override
    public int getExpDrop(BlockState state, LevelReader world, RandomSource randomSource, BlockPos pos, int fortune, int silktouch) {
        if (silktouch == 0) return 1 + randomSource.nextInt(5);
        return 0;
    }
    public MaterialDefinition getMaterialDefinition() { return material; }
}
