package com.bicbiomecraft.impl;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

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
        super(BlockBehaviour.Properties.of()
            .mapColor(MapColor.SNOW)
            .strength(0.0F)
            .sound(SoundType.WOOL)
        );
        this.cloudType = cloudType;
    }

    public CloudType getCloudType() {
        return cloudType;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getLightBlock(BlockState state, BlockGetter world, BlockPos pos) {
        return 3;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }

    @Override
    public void stepOn(Level world, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof LivingEntity) {
            entity.setDeltaMovement(entity.getDeltaMovement().x, entity.getDeltaMovement().y + 1.5, entity.getDeltaMovement().z);
        }
    }
}
