package com.bicbiomecraft.mixin;

import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes the package-private Holder.Reference#bindValue method so
 * TerrainNoiseInjector can replace the value inside an existing Reference
 * without Unsafe reflection. Method calls are remapped by Fabric Loom at
 * build time, so this works correctly in production unlike string-based
 * reflection which is not remapped.
 */
@Mixin(Holder.Reference.class)
public interface HolderReferenceAccessor<T> {

    @Invoker("bindValue")
    void bicbiomecraft$bindValue(T value);
}
