package com.bicbiomecraft.impl;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

/**
 * Cloud block -- semi-transparent, soft block that generates in certain zone types.
 *
 * Three variants exist, all mechanically identical except for texture:
 * - Cloud (CL): white clouds, generates in mountain/winter/meadow/tung zones
 * - Red Cloud (RCL): red clouds, generates in nether/death zones
 * - Pendulum Cloud (PCL): cyan/pendulum clouds, generates in glass/tung zones
 *
 * Key behaviors from V7.0 BlockCL/BlockRCL/BlockPCL:
 * - Material.WOOL, zero hardness
 * - Light opacity 3
 * - All three types: stepOn -> motionY += 1.5 (bounce upward)
 * - Drops itself
 *
 * Original reference: BlockCL.java, BlockRCL.java, BlockPCL.java (tungmod2.common)
 *
 * 1.18.2: same API as 1.16.5 (BlockBehaviour.Properties.of() etc.)
 * stepOn() gains a BlockState parameter in 1.17+.
 */
public class CloudBlock extends Block {

    public enum CloudType {
        CLOUD("Cloud"),
        RED_CLOUD("Cloud of the Dieing Light"),
        PENDULUM_CLOUD("Cloud of Pendulum");

        private final String displayName;

        CloudType(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() { return displayName; }
    }

    private final CloudType cloudType;

    public CloudBlock(CloudType cloudType) {
        super(BlockBehaviour.Properties.of(Material.WOOL)
            .strength(0.0F)
            .sound(SoundType.WOOL)
            .noOcclusion()
        );
        this.cloudType = cloudType;
    }

    public CloudType getCloudType() {
        return cloudType;
    }

    /**
     * Light opacity of 3 -- clouds partially block light.
     */
    @Override
    @SuppressWarnings("deprecation")
    public int getLightBlock(BlockState state, BlockGetter world, BlockPos pos) {
        return 3;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }

    /**
     * Entity walking on cloud: bounce upward.
     * V7.0: entity.x += 1.5 (obfuscated motionY).
     *
     * 1.17+: stepOn() gains BlockState parameter.
     */
    @Override
    public void stepOn(Level world, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof LivingEntity) {
            entity.setDeltaMovement(entity.getDeltaMovement().x, entity.getDeltaMovement().y + 1.5, entity.getDeltaMovement().z);
        }
    }
}
