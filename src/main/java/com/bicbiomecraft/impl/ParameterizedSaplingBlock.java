package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

import java.util.Random;

public class ParameterizedSaplingBlock extends BushBlock implements BonemealableBlock {
    private final TreeDefinition tree;
    public ParameterizedSaplingBlock(TreeDefinition tree) {
        super(Block.Properties.of(Material.PLANT).noCollission().sound(SoundType.GRASS).randomTicks());
        this.tree = tree;
    }
    public TreeDefinition getTree() { return tree; }

    @Override
    public MutableComponent getName() {
        if (tree.dyeColorName() != null && tree.vanillaTreeType() != null) {
            return new TranslatableComponent("block.bicbiomecraft.tinted_format",
                new TranslatableComponent("color.minecraft." + tree.dyeColorName()),
                new TranslatableComponent("block.minecraft." + tree.vanillaTreeType() + "_sapling"));
        }
        return super.getName();
    }

    public int getTintColor() {
        if (tree.tintColor() != 0) return tree.tintColor();
        return ZoneType.colorForFamily(tree.id());
    }
    public String getVanillaTreeType() { return tree.vanillaTreeType(); }

    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, Random rand) {
        if (!world.isClientSide) {
            super.randomTick(state, world, pos, rand);
            if (world.getMaxLocalRawBrightness(pos.above()) >= 9 && rand.nextInt(7) == 0) {
                growTree(world, pos, rand);
            }
        }
    }
    private void growTree(Level world, BlockPos pos, Random rand) {
        world.removeBlock(pos, false);
        ParameterizedTreeGenerator gen = new ParameterizedTreeGenerator(tree);
        if (!gen.generateTree(world, rand, pos)) {
            world.setBlockAndUpdate(pos, this.defaultBlockState());
        }
    }
    @Override public boolean isValidBonemealTarget(BlockGetter world, BlockPos pos, BlockState state, boolean isClient) { return true; }
    @Override public boolean isBonemealSuccess(Level world, Random rand, BlockPos pos, BlockState state) { return rand.nextFloat() < 0.45f; }
    @Override public void performBonemeal(ServerLevel world, Random rand, BlockPos pos, BlockState state) { growTree(world, pos, rand); }
}
