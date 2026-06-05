package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.MaterialDefinition;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.material.Material;
import net.minecraft.util.IItemProvider;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import java.util.Random;

/**
 * One ore block class for all 8 material ores.
 *
 * Migrated to 1.13.2:
 * - Block constructor takes Block.Properties
 * - setHardness/setResistance -> hardnessAndResistance in Properties
 * - setCreativeTab -> group in Properties
 * - setHarvestLevel -> harvestLevel in Properties (or via IForgeBlock)
 * - getItemDropped returns IItemProvider
 */
public class ParameterizedOreBlock extends Block {

    private final MaterialDefinition material;
    private final Random dropRand = new Random();

    public ParameterizedOreBlock(MaterialDefinition material) {
        super(Block.Properties.create(Material.ROCK)
            .hardnessAndResistance(3.0F, 5.0F)
            .sound(SoundType.STONE));
        this.material = material;
    }

    /**
     * Drops the corresponding ingot item rather than the ore block itself.
     */
    @Override
    public IItemProvider getItemDropped(IBlockState state, World world, BlockPos pos, int fortune) {
        net.minecraft.item.Item ingot = ModItems.get(material.id().replace("bicbiome:", "") + "_ingot");
        return ingot != null ? ingot : this;
    }

    /**
     * Drops 1-5 XP when mined.
     */
    public int getExpDrop(IBlockState state, IBlockReader world, BlockPos pos, int fortune) {
        if (this.getItemDropped(this.getDefaultState(), null, pos, fortune) != this) {
            return 1 + dropRand.nextInt(5);
        }
        return 0;
    }

    @Override
    public int getHarvestLevel(IBlockState state) {
        return material.harvestLevel();
    }

    public MaterialDefinition getMaterialDefinition() {
        return material;
    }
}
