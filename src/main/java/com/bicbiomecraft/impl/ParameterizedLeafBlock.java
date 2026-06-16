package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.TreeDefinition;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * Leaf block for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - Random -> RandomSource in randomTick/animateTick signatures
 * - Material removed in 1.20 -> Properties.of().mapColor(MapColor.PLANT)
 * - BlockState.getMaterial().isSolid() -> BlockState.isSolid()
 */
public class ParameterizedLeafBlock extends Block {
    private final TreeDefinition tree;
    private int[] leafDecayCache;

    public ParameterizedLeafBlock(TreeDefinition tree) {
        super(Block.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).sound(SoundType.GRASS).randomTicks().noOcclusion());
        this.tree = tree;
    }
    public int getTintColor() { return tree.isTinted() ? tree.tintColor() : 0xFFFFFF; }
    public String getVanillaTreeType() { return tree.vanillaTreeType(); }

    @Override
    public MutableComponent getName() {
        if (tree.dyeColorName() != null && tree.vanillaTreeType() != null) {
            return Component.translatable("block.bicbiomecraft.tinted_format",
                Component.translatable("color.minecraft." + tree.dyeColorName()),
                Component.translatable("block.minecraft." + tree.vanillaTreeType() + "_leaves"));
        }
        return super.getName();
    }

    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource rand) {
        if (world.isClientSide) return;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        final int reach = 4, width = 32, area = width * width, half = width / 2, span = reach + 1;
        if (leafDecayCache == null) leafDecayCache = new int[width * width * width];
        BlockPos min = pos.offset(-span, -span, -span);
        BlockPos max = pos.offset(span, span, span);
        if (!world.hasChunksAt(min, max)) return;
        boolean hasLog = false;
        for (int dx = -reach; dx <= reach; dx++) for (int dy = -reach; dy <= reach; dy++) for (int dz = -reach; dz <= reach; dz++) {
            BlockPos checkPos = new BlockPos(x + dx, y + dy, z + dz);
            BlockState checkState = world.getBlockState(checkPos);
            Block b = checkState.getBlock();
            int idx = (dx + half) * area + (dy + half) * width + (dz + half);
            if (checkState.is(BlockTags.LOGS) || b instanceof ParameterizedLogBlock) { leafDecayCache[idx] = 0; hasLog = true; }
            else if (checkState.is(BlockTags.LEAVES) || b instanceof ParameterizedLeafBlock) { leafDecayCache[idx] = -2; }
            else { leafDecayCache[idx] = -1; }
        }
        if (!hasLog) { dropResources(state, world, pos); world.removeBlock(pos, false); return; }
        for (int dist = 1; dist <= reach; dist++) for (int dx = -reach; dx <= reach; dx++) for (int dy = -reach; dy <= reach; dy++) for (int dz = -reach; dz <= reach; dz++) {
            int idx = (dx + half) * area + (dy + half) * width + (dz + half);
            if (leafDecayCache[idx] == dist - 1) {
                tryPropagate(leafDecayCache, dx-1,dy,dz,half,area,width,dist);
                tryPropagate(leafDecayCache, dx+1,dy,dz,half,area,width,dist);
                tryPropagate(leafDecayCache, dx,dy-1,dz,half,area,width,dist);
                tryPropagate(leafDecayCache, dx,dy+1,dz,half,area,width,dist);
                tryPropagate(leafDecayCache, dx,dy,dz-1,half,area,width,dist);
                tryPropagate(leafDecayCache, dx,dy,dz+1,half,area,width,dist);
            }
        }
        int centerVal = leafDecayCache[half * area + half * width + half];
        if (centerVal < 0) { dropResources(state, world, pos); world.removeBlock(pos, false); }
    }
    private static void tryPropagate(int[] cache, int dx, int dy, int dz, int half, int area, int width, int dist) {
        int idx = (dx + half) * area + (dy + half) * width + (dz + half);
        if (idx >= 0 && idx < cache.length && cache[idx] == -2) cache[idx] = dist;
    }
    @Override @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource rand) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (world.isRaining() && !world.getBlockState(pos.below()).canOcclude() && rand.nextInt(15) == 1) {
            world.addParticle(ParticleTypes.DRIPPING_WATER, false, x + rand.nextFloat(), y - 0.05D, z + rand.nextFloat(), 0,0,0);
        }
        if (tree.id().contains("nether")) {
            if (rand.nextInt(4) == 0) world.addParticle(ParticleTypes.FLAME, false, x + rand.nextFloat(), y + 1.2F, z + rand.nextFloat(), 0,0,0);
            if (rand.nextInt(4) == 0) world.addParticle(ParticleTypes.SMOKE, false, x + rand.nextFloat(), y + 1.2F, z + rand.nextFloat(), 0,0,0);
        }
    }
    public TreeDefinition getTree() { return tree; }
}
