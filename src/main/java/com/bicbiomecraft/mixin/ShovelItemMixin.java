package com.bicbiomecraft.mixin;

import com.bicbiomecraft.impl.ParameterizedGrassBlock;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes tinted grass blocks flattenable by shovels (creates dirt path).
 * Replaces Forge's BlockToolModificationEvent.
 */
@Mixin(ShovelItem.class)
public class ShovelItemMixin {

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void bicbiomecraft$flattenTintedGrass(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = world.getBlockState(pos);

        if (state.getBlock() instanceof ParameterizedGrassBlock) {
            if (!world.isClientSide) {
                world.setBlockAndUpdate(pos, Blocks.DIRT_PATH.defaultBlockState());
            }
            cir.setReturnValue(InteractionResult.sidedSuccess(world.isClientSide));
        }
    }
}
