package com.bicbiomecraft.mixin;

import com.bicbiomecraft.impl.RuntimeDataPack;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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

    @Inject(method = "getAvailablePacks", at = @At("RETURN"), cancellable = true)
    private void bicbiomecraft$addRuntimePacks(
            CallbackInfoReturnable<java.util.Collection<Pack>> cir) {
        java.util.Collection<Pack> original = cir.getReturnValue();
        Map<String, Pack> combined = new LinkedHashMap<>();

        // Add all original packs
        for (Pack pack : original) {
            combined.put(pack.getId(), pack);
        }

        // Add our runtime data pack if not already present
        if (!combined.containsKey(RuntimeDataPack.PACK_ID)) {
            Pack dataPack = RuntimeDataPack.makePack();
            combined.put(dataPack.getId(), dataPack);
        }

        // Add our runtime client resources pack if not already present
        if (!combined.containsKey(RuntimeDataPack.CLIENT_PACK_ID)) {
            Pack clientPack = RuntimeDataPack.makeClientResourcesPack();
            combined.put(clientPack.getId(), clientPack);
        }

        cir.setReturnValue(combined.values());
    }
}
