package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

import com.mojang.serialization.MapCodec;
import java.util.Random;

/**
 * Sapling block for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - randomTick/isBonemealSuccess/performBonemeal: Random -> RandomSource
 * - ParameterizedTreeGenerator still takes Random; wrap RandomSource via toJavaRandom()
 *   or just pass it since RandomSource extends Random behavior
 */
public class ParameterizedSaplingBlock extends BushBlock implements BonemealableBlock {
    // 1.21: BushBlock requires codec() override. This block is registered programmatically,
    // not via data-driven JSON, so the codec is not used in practice.
    private static final MapCodec<ParameterizedSaplingBlock> CODEC = MapCodec.unit(() -> { throw new UnsupportedOperationException("ParameterizedSaplingBlock is not data-driven"); });
    @Override public MapCodec<ParameterizedSaplingBlock> codec() { return CODEC; }
    private final TreeDefinition tree;
    public ParameterizedSaplingBlock(TreeDefinition tree) {
        super(Block.Properties.of().mapColor(MapColor.PLANT).noCollission().sound(SoundType.GRASS).randomTicks());
        this.tree = tree;
    }
    public TreeDefinition getTree() { return tree; }

    @Override
    public MutableComponent getName() {
        if (tree.dyeColorName() != null && tree.vanillaTreeType() != null) {
            return Component.translatable("block.bicbiomecraft.tinted_format",
                Component.translatable("color.minecraft." + tree.dyeColorName()),
                Component.translatable("block.minecraft." + tree.vanillaTreeType() + "_sapling"));
        }
        return super.getName();
    }

    public int getTintColor() {
        if (tree.tintColor() != 0) return tree.tintColor();
        return ZoneType.colorForFamily(tree.id());
    }
    public String getVanillaTreeType() { return tree.vanillaTreeType(); }

    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource rand) {
        if (!world.isClientSide) {
            super.randomTick(state, world, pos, rand);
            if (world.getMaxLocalRawBrightness(pos.above()) >= 9 && rand.nextInt(7) == 0) {
                growTree(world, pos, new Random(rand.nextLong()));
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
    @Override public boolean isValidBonemealTarget(LevelReader world, BlockPos pos, BlockState state) { return true; }
    @Override public boolean isBonemealSuccess(Level world, RandomSource rand, BlockPos pos, BlockState state) { return rand.nextFloat() < 0.45f; }
    @Override public void performBonemeal(ServerLevel world, RandomSource rand, BlockPos pos, BlockState state) { growTree(world, pos, new Random(rand.nextLong())); }
}
