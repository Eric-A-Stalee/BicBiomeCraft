package com.bicbiomecraft.impl;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BushBlock;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;

/**
 * Decorative plant block used for Yamariki, Hamuraika, Sajamila, and Reyuki.
 *
 * All four plants are mechanically identical (only texture differs).
 * They extend BushBlock (cross-shaped, no collision, grass step sound).
 *
 * Can place on: grass, dirt, farmland, and all colored grass variants.
 *
 * Original reference: BlockYamariki, Blockhamuraika, Blocksajamila, Blockreyuki
 * (tungmod2.common)
 *
 * 1.16.5 mappings:
 * - Block.Properties.create() -> AbstractBlock.Properties.of()
 * - doesNotBlockMovement() -> noCollission()
 * - hardnessAndResistance() -> strength()
 * - makeCuboidShape() -> box()
 */
public class BicPlantBlock extends BushBlock {

    private static final VoxelShape SHAPE = Block.box(
        4.8, 0.0, 4.8, 11.2, 9.6, 11.2);

    private final String plantName;

    public BicPlantBlock(String plantName) {
        super(AbstractBlock.Properties.of(Material.PLANT)
            .noCollission()
            .strength(0.0F)
            .sound(SoundType.GRASS));
        this.plantName = plantName;
    }

    public String getPlantName() {
        return plantName;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, IBlockReader world, BlockPos pos) {
        Block block = state.getBlock();
        if (super.mayPlaceOn(state, world, pos)) {
            return true;
        }
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        if (tungGrass != null && block == tungGrass) {
            return true;
        }
        return false;
    }
}
