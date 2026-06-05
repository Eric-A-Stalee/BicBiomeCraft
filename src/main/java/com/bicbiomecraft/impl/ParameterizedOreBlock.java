package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.BlockState;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldReader;

import java.util.Random;

/**
 * One ore block class for all 8 material ores.
 * Migrated to 1.16.5 official mappings.
 */
public class ParameterizedOreBlock extends Block {

    private final MaterialDefinition material;
    private final Random dropRand = new Random();

    public ParameterizedOreBlock(MaterialDefinition material) {
        super(Block.Properties.of(Material.STONE)
            .strength(3.0F, 5.0F)
            .sound(SoundType.STONE)
            .requiresCorrectToolForDrops());
        this.material = material;
    }

    @Override
    public int getExpDrop(BlockState state, IWorldReader world, BlockPos pos, int fortune, int silktouch) {
        if (silktouch == 0) {
            return 1 + dropRand.nextInt(5);
        }
        return 0;
    }

    @Override
    public int getHarvestLevel(BlockState state) {
        return material.harvestLevel();
    }

    public MaterialDefinition getMaterialDefinition() {
        return material;
    }
}
