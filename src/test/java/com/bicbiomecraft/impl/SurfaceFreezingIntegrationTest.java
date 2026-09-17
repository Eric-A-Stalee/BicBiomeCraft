package com.bicbiomecraft.impl;

import com.bicbiomecraft.biomefix.BiomeInjectionAPI;
import com.bicbiomecraft.biomefix.VanillaSurfaceFreezingModifier;
import com.mojang.serialization.Lifecycle;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.MiscOverworldPlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforge.common.world.BiomeModifier.Phase;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Checks BBC's real registration hook against BIF; no game or world launch. */
public final class SurfaceFreezingIntegrationTest {
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        Bootstrap.bootStrap();
        BiomeInjectionHook.init();
        Set<ResourceKey<Biome>> injected = new HashSet<>();
        BiomeInjectionAPI.fireAll(pair -> injected.add(pair.getSecond()));
        Set<ResourceKey<Biome>> generated = new HashSet<>();
        String prefix = "data/bicbiomecraft/worldgen/biome/";
        for (String path : BiomeJsonGenerator.generateEntries().keySet()) {
            if (path.startsWith(prefix) && path.endsWith(".json")) {
                generated.add(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("bicbiomecraft",
                    path.substring(prefix.length(), path.length() - 5))));
            }
        }
        require(generated.size() == 36 && generated.equals(injected), "36 generated biome IDs match injected IDs");
        var features = new MappedRegistry<PlacedFeature>(Registries.PLACED_FEATURE, Lifecycle.stable());
        var freeze = features.register(MiscOverworldPlacements.FREEZE_TOP_LAYER, new PlacedFeature(
            Holder.direct(new ConfiguredFeature<>(Feature.FREEZE_TOP_LAYER, NoneFeatureConfiguration.INSTANCE)),
            List.of(BiomeFilter.biome())), RegistrationInfo.BUILT_IN);
        features.freeze();
        var biomes = new MappedRegistry<Biome>(Registries.BIOME, Lifecycle.stable());
        var modifier = new VanillaSurfaceFreezingModifier(freeze);
        for (ResourceKey<Biome> key : injected) {
            require(BiomeInjectionAPI.getVanillaFreezeTopLayerParticipation(key), "BBC opted in " + key.location());
            Biome value = new Biome.BiomeBuilder().hasPrecipitation(true).temperature(0).downfall(0.9f)
                .specialEffects(new BiomeSpecialEffects.Builder().fogColor(0).waterColor(0).waterFogColor(0).skyColor(0).build())
                .mobSpawnSettings(MobSpawnSettings.EMPTY).generationSettings(BiomeGenerationSettings.EMPTY).build();
            var holder = biomes.register(key, value, RegistrationInfo.BUILT_IN);
            var builder = ModifiableBiomeInfo.BiomeInfo.Builder.copyOf(value.modifiableBiomeInfo().getOriginalBiomeInfo());
            modifier.modify(holder, Phase.ADD, builder);
            require(builder.getGenerationSettings().getFeatures(Decoration.TOP_LAYER_MODIFICATION).equals(List.of(freeze)),
                "BIF adds exact vanilla holder for " + key.location());
        }
        System.out.println("SurfaceFreezingIntegrationTest PASS: 36 BBC biome defaults and modifier results; generated IDs match");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
