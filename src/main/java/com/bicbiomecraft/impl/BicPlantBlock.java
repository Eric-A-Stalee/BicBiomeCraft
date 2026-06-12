package com.bicbiomecraft.impl;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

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
 * 1.20.1: Material removed -> Properties.of().mapColor(MapColor.PLANT).
 */
public class BicPlantBlock extends BushBlock {

    private static final VoxelShape SHAPE = Block.box(
        4.8, 0.0, 4.8, 11.2, 9.6, 11.2);

    private final String plantName;

    public BicPlantBlock(String plantName) {
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT)
            .noCollission()
            .strength(0.0F)
            .sound(SoundType.GRASS));
        this.plantName = plantName;
    }

    public String getPlantName() {
        return plantName;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter world, BlockPos pos) {
        Block block = state.getBlock();
        if (super.mayPlaceOn(state, world, pos)) {
            return true;
        }
        // Zone surfaces are per-zone tinted ParameterizedGrassBlock variants (blue,
        // green, ... — not just tung), so accept them all as plant soil. The old
        // single "bicbiome:tung_grass" lookup also never resolved before the
        // ModBlocks registry alias existed.
        if (block instanceof ParameterizedGrassBlock) {
            return true;
        }
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        if (tungGrass != null && block == tungGrass) {
            return true;
        }
        return false;
    }
}
