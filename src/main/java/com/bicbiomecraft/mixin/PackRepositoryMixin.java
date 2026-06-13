package com.bicbiomecraft.mixin;

import com.bicbiomecraft.impl.RuntimeDataPack;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Injects BicBiomeCraft's runtime-generated resource packs into the pack
 * discovery system. Both server data packs (biome JSONs) and client resource
 * packs (tinted grass models) are injected here.
 *
 * Replaces Forge's AddPackFindersEvent which does not exist in Fabric.
 */
@Mixin(PackRepository.class)
public class PackRepositoryMixin {

    @Shadow
    private Map<String, Pack> available;

    @Inject(method = "reload", at = @At("TAIL"))
    private void bicbiomecraft$addRuntimePacks(CallbackInfo ci) {
        // The 'available' field is an ImmutableMap after vanilla's reload.
        // Build a new mutable map, add our packs, then replace the field.
        Map<String, Pack> mutable = new LinkedHashMap<>(available);

        Pack dataPack = RuntimeDataPack.makePack();
        if (dataPack != null && !mutable.containsKey(dataPack.getId())) {
            mutable.put(dataPack.getId(), dataPack);
        }
        Pack clientPack = RuntimeDataPack.makeClientResourcesPack();
        if (clientPack != null && !mutable.containsKey(clientPack.getId())) {
            mutable.put(clientPack.getId(), clientPack);
        }

        this.available = mutable;
    }
}
