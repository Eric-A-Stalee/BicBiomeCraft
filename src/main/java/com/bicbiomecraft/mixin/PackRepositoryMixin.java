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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Injects BicBiomeCraft's runtime-generated resource packs into the pack
 * discovery system. Both server data packs (biome JSONs) and client resource
 * packs (tinted grass models) are injected here.
 *
 * Replaces Forge's AddPackFindersEvent which does not exist in Fabric.
 *
 * IMPORTANT: reload() rebuilds 'available' then 'selected' (the list the
 * resource manager actually loads from). Our @Inject(TAIL) fires AFTER
 * both, so we must add packs to BOTH fields -- adding only to 'available'
 * would make the packs discoverable but not loaded.
 */
@Mixin(PackRepository.class)
public class PackRepositoryMixin {

    @Shadow
    private Map<String, Pack> available;

    @Shadow
    private List<Pack> selected;

    @Inject(method = "reload", at = @At("TAIL"))
    private void bicbiomecraft$addRuntimePacks(CallbackInfo ci) {
        // The 'available' field is an ImmutableMap after vanilla's reload.
        // Build a new mutable map, add our packs, then replace the field.
        Map<String, Pack> mutableAvailable = new LinkedHashMap<>(available);
        List<Pack> mutableSelected = new ArrayList<>(selected);

        Pack dataPack = RuntimeDataPack.makePack();
        if (dataPack != null && !mutableAvailable.containsKey(dataPack.getId())) {
            mutableAvailable.put(dataPack.getId(), dataPack);
            mutableSelected.add(dataPack);
        }
        Pack clientPack = RuntimeDataPack.makeClientResourcesPack();
        if (clientPack != null && !mutableAvailable.containsKey(clientPack.getId())) {
            mutableAvailable.put(clientPack.getId(), clientPack);
            mutableSelected.add(clientPack);
        }

        this.available = mutableAvailable;
        this.selected = mutableSelected;
    }
}
