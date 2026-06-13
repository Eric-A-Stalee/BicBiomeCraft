package com.bicbiomecraft.mixin;

import com.bicbiomecraft.impl.BiomeInjectionHook;
import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Mixin that injects BicBiomeCraft biomes into the overworld biome builder.
 *
 * Replaces the Forge JS coremod (biome_injection_transformer.js) which patched
 * OverworldBiomeBuilder.addBiomes() at bytecode level to insert an INVOKESTATIC
 * call to BiomeInjectionHook.injectBiomes() before the method's RETURN.
 *
 * This Mixin achieves the same result architecturally cleaner: @Inject at TAIL
 * appends our biomes after vanilla finishes adding its own.
 */
@Mixin(OverworldBiomeBuilder.class)
public class OverworldBiomeBuilderMixin {

    @Inject(method = "addBiomes", at = @At("TAIL"))
    protected void bicbiomecraft$injectBiomes(
            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer,
            CallbackInfo ci) {
        BiomeInjectionHook.injectBiomes(consumer);
    }
}
