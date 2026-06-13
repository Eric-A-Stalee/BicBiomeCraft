package com.bicbiomecraft.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Accessor mixin for NoiseBasedChunkGenerator.settings field.
 * Replaces the reflection + dual-name lookup used in the Forge version.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public interface NoiseBasedChunkGeneratorAccessor {

    @Accessor("settings")
    Holder<NoiseGeneratorSettings> bicbiomecraft$getSettings();

    @Accessor("settings")
    void bicbiomecraft$setSettings(Holder<NoiseGeneratorSettings> settings);
}
