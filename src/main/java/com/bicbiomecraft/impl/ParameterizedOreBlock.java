package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;

import java.util.Random;

public class ParameterizedOreBlock extends Block {
    private final MaterialDefinition material;
    private final Random dropRand = new Random();

    public ParameterizedOreBlock(MaterialDefinition material) {
        super(Block.Properties.of(Material.STONE).strength(3.0F, 5.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
        this.material = material;
    }
    @Override
    public int getExpDrop(BlockState state, LevelReader world, BlockPos pos, int fortune, int silktouch) {
        if (silktouch == 0) return 1 + dropRand.nextInt(5);
        return 0;
    }
    public MaterialDefinition getMaterialDefinition() { return material; }
}
