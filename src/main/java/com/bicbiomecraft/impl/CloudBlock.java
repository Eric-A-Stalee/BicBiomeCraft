package com.bicbiomecraft.impl;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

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
 * - All three types: onEntityWalk -> motionY += 1.5 (bounce upward)
 * - Drops itself
 *
 * Original reference: BlockCL.java, BlockRCL.java, BlockPCL.java (tungmod2.common)
 *
 * 1.16.5 mappings:
 * - Block.Properties.create() -> AbstractBlock.Properties.of()
 * - hardnessAndResistance() -> strength()
 * - lightValue() -> lightLevel()
 * - getOpacity() -> getLightBlock()
 * - onEntityWalk() -> stepOn()
 * - getMotion() -> getDeltaMovement()
 * - setMotion() -> setDeltaMovement()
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
        super(AbstractBlock.Properties.of(Material.WOOL)
            .strength(0.0F)
            .sound(SoundType.WOOL)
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
    public int getLightBlock(BlockState state, IBlockReader world, BlockPos pos) {
        return 3;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, IBlockReader reader, BlockPos pos) {
        return true;
    }

    /**
     * Entity walking on cloud: bounce upward.
     * V7.0: entity.x += 1.5 (obfuscated motionY).
     *
     * 1.16.5: onEntityWalk -> stepOn
     */
    @Override
    public void stepOn(World world, BlockPos pos, Entity entity) {
        if (entity instanceof LivingEntity) {
            entity.setDeltaMovement(entity.getDeltaMovement().x, entity.getDeltaMovement().y + 1.5, entity.getDeltaMovement().z);
        }
    }
}
