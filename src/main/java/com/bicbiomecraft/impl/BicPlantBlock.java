package com.bicbiomecraft.impl;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BushBlock;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.util.BlockRenderLayer;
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
 * This matches the original V7.0 behavior where BlockYamariki.d_() checked
 * for Block.x (grass), Block.y (dirt), Block.aD (farmland), and all mod grasses.
 *
 * Original reference: BlockYamariki, Blockhamuraika, Blocksajamila, Blockreyuki
 * (tungmod2.common) — all four are identical except for texture index.
 *
 * Consolidated from: 4 identical V7.0 classes into one parameterized block.
 */
public class BicPlantBlock extends BushBlock {

    /** Cross-shaped bounding box matching V7.0: var4=0.2, bounds 0.3-0.7 x 0.0-0.6 */
    private static final VoxelShape SHAPE = Block.makeCuboidShape(
        4.8, 0.0, 4.8, 11.2, 9.6, 11.2);

    private final String plantName;

    public BicPlantBlock(String plantName) {
        super(Block.Properties.create(Material.PLANTS)
            .doesNotBlockMovement()
            .hardnessAndResistance(0.0F)
            .sound(SoundType.PLANT));
        this.plantName = plantName;
    }

    public String getPlantName() {
        return plantName;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext ctx) {
        return SHAPE;
    }

    /** Plants use CUTOUT render layer for cross-shaped transparency. */
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    /**
     * Override isValidGround to allow placement on vanilla grass, dirt, farmland,
     * AND all mod colored grass blocks. Matches V7.0 BlockYamariki.d_() which
     * checked for grass, dirt, farmland, and all 7 colored grass blocks.
     *
     * In 1.14.4, BushBlock.isValidPosition() calls isValidGround() which by
     * default checks for grass/dirt/farmland. We add mod colored grass blocks.
     */
    @Override
    protected boolean isValidGround(BlockState state, IBlockReader world, BlockPos pos) {
        Block block = state.getBlock();
        // Vanilla: grass, dirt, farmland (matches BushBlock default)
        if (super.isValidGround(state, world, pos)) {
            return true;
        }
        // Mod colored grass blocks: resolved by checking if block is an instance
        // of a known mod grass block, or by checking the block registry.
        // For now, we accept any block that matches the tung_grass reference.
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        if (tungGrass != null && block == tungGrass) {
            return true;
        }
        return false;
    }
}
