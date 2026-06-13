package com.bicbiomecraft.mixin;

import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Accessor mixin for ChunkGenerator.biomeSource protected field.
 * Replaces ObfuscationReflectionHelper.findField("f_62137_") from Forge.
 * The field is protected final, so the setter needs @Mutable for Java 17.
 */
@Mixin(ChunkGenerator.class)
public interface ChunkGeneratorAccessor {

    @Accessor("biomeSource")
    BiomeSource bicbiomecraft$getBiomeSource();

    @Mutable
    @Accessor("biomeSource")
    void bicbiomecraft$setBiomeSource(BiomeSource source);
}
