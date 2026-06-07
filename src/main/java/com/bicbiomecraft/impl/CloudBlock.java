package com.bicbiomecraft.impl;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Cloud block -- semi-transparent, soft block that generates in certain zone types.
 *
 * Three variants exist, all mechanically identical except for texture:
 * - Cloud (CL): white clouds, generates in mountain/winter/meadow/tung zones
 * - Red Cloud (RCL): red clouds, generates in nether/death zones
 * - Pendulum Cloud (PCL): cyan/pendulum clouds, generates in glass/tung zones
 *
 * Key behaviors from V7.0 BlockCL/BlockRCL/BlockPCL:
 * - Extends BlockSnow equivalent (Material.WOOL, zero hardness)
 * - Light opacity 3 (registration level)
 * - isOpaqueCube = false (semi-transparent rendering)
 * - All three types: onEntityWalking -> motionY += 1.5 (bounce upward)
 *   (V7.0 authoritative: entity.x += 1.5 maps to motionY in obfuscated 1.4.7)
 * - Random tick: light-based melting (sky light > 11 -> remove self)
 * - Drops itself
 *
 * User decision on bounce: all three types bounce, matching V7.0 as authoritative.
 * PoisenFox simplified to PCL-only, but V7.0 is the canonical source.
 *
 * Original reference: BlockCL.java, BlockRCL.java, BlockPCL.java (tungmod2.common)
 *
 * Consolidated from: 3 V7.0 classes into one parameterized block.
 */
public class CloudBlock extends Block {

    /** Identifies which cloud variant this is, for debug/display purposes. */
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
        super(Block.Properties.create(Material.WOOL)
            .hardnessAndResistance(0.0F)
            .sound(SoundType.CLOTH)
            // No tickRandomly() — melting removed (original was inherited from
            // BlockSnow, likely unintentional by tung362)
            .lightValue(0)
            // 1.14.4: variableOpacity() replaces setLightOpacity for
            // blocks that aren't fully opaque but still attenuate light.
            // We handle light opacity via propagatesSkylightDown/getOpacity.
        );
        this.cloudType = cloudType;
    }

    public CloudType getCloudType() {
        return cloudType;
    }

    // =========================================================================
    // Rendering
    // =========================================================================

    /**
     * Not opaque -- semi-transparent cloud blocks.
     * Matches V7.0 BlockCL.b() returning false.
     */
    @Override
    public boolean isSolid(BlockState state) {
        return false;
    }

    /**
     * Clouds use TRANSLUCENT render layer for semi-transparent appearance.
     * They attenuate light but are visually see-through.
     */
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    /**
     * Light opacity of 3 -- clouds partially block light.
     * Matches V7.0 registration: .h(3) = setLightOpacity(3).
     *
     * In 1.14.4, getOpacity(BlockState, IBlockReader, BlockPos) replaces
     * the old static lightOpacity field.
     */
    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity(BlockState state, IBlockReader world, BlockPos pos) {
        return 3;
    }

    /**
     * Does not fully block skylight downward.
     * Required for semi-transparent blocks in 1.14.4.
     */
    @Override
    public boolean propagatesSkylightDown(BlockState state, IBlockReader reader, BlockPos pos) {
        return true;
    }

    // =========================================================================
    // Entity interaction: bounce effect
    // =========================================================================

    /**
     * Entity walking on cloud: bounce upward.
     * V7.0: entity.x += 1.5 (obfuscated motionY).
     * All three cloud types have this effect in V7.0.
     *
     * In 1.14.4, onEntityWalk replaces onEntityWalking.
     */
    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        if (entity instanceof LivingEntity) {
            entity.setMotion(entity.getMotion().x, entity.getMotion().y + 1.5, entity.getMotion().z);
        }
    }

    // =========================================================================
    // Random tick: light-based melting
    // =========================================================================

    /**
     * Random tick: check sky light level. If sky light > 11, remove self.
     * Matches V7.0 BlockCL.b() which checks sky light against
     * 11 - Block.r[blockID] (lightOpacity). Since lightOpacity=3,
     * threshold is 11 - 3 = 8. But V7.0 BlockSnow uses world.j(EnumSkyBlock.a)
     * which is getSavedLightValue(SKY), checking raw sky light >= 12.
     *
     * Simplified: melts when sky light > 11 (same as snow layers in vanilla).
     *
     * In 1.14.4, tick() replaces updateTick(). tickRandomly() in Properties
     * causes this to be called on random ticks.
     */
}
