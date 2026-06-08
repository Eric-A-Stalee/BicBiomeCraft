package com.bicbiomecraft.impl;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.List;

/**
 * Registers the zone surface and decoration features, and wires them
 * into our biomes via BiomeLoadingEvent.
 *
 * 1.18.2 changes from 1.16.5:
 * - SurfaceBuilder removed: replaced by ZoneSurfaceFeature at LOCAL_MODIFICATIONS step
 * - Feature registration: Feature -> ConfiguredFeature -> PlacedFeature
 * - WorldGenRegistries -> BuiltinRegistries
 * - GenerationStage -> GenerationStep
 * - NoFeatureConfig -> NoneFeatureConfiguration
 * - BiomeLoadingEvent.getGeneration().addFeature() now takes Holder<PlacedFeature>
 * - Placement.NOPE removed: use empty List.of() for placement modifiers
 */
public class ZoneWorldGenHandler {

    // --- Surface Feature ---
    public static Feature<NoneFeatureConfiguration> ZONE_SURFACE_FEATURE;
    private static Holder<PlacedFeature> surfacePlacedHolder;

    // --- Decoration Feature ---
    public static Feature<NoneFeatureConfiguration> ZONE_DECORATION_FEATURE;
    private static Holder<PlacedFeature> decorationPlacedHolder;

    /**
     * Register the Feature instances with the Forge registry.
     * Called from RegistrationHandler during RegistryEvent.Register<Feature>.
     */
    public static void registerFeatures(IForgeRegistry<Feature<?>> registry) {
        ZONE_SURFACE_FEATURE = new ZoneSurfaceFeature(NoneFeatureConfiguration.CODEC);
        ZONE_SURFACE_FEATURE.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "zone_surface"));
        registry.register(ZONE_SURFACE_FEATURE);

        ZONE_DECORATION_FEATURE = new ZoneDecorationFeature(NoneFeatureConfiguration.CODEC);
        ZONE_DECORATION_FEATURE.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "zone_decoration"));
        registry.register(ZONE_DECORATION_FEATURE);

        System.out.println("[BicBiomeCraft] Registered ZoneSurfaceFeature and ZoneDecorationFeature to Forge registry.");
    }

    /**
     * Called during FMLCommonSetupEvent (after Forge registries are frozen).
     * Creates ConfiguredFeature + PlacedFeature instances, registers them
     * to BuiltinRegistries, and sets up the BiomeLoadingEvent listener.
     */
    public static void register() {
        // Create and register ConfiguredFeature + PlacedFeature for surface
        if (ZONE_SURFACE_FEATURE != null) {
            ConfiguredFeature<?, ?> configuredSurface = new ConfiguredFeature<>(
                ZONE_SURFACE_FEATURE, NoneFeatureConfiguration.INSTANCE);
            Registry.register(BuiltinRegistries.CONFIGURED_FEATURE,
                new ResourceLocation(BicBiomeCraft.MODID, "zone_surface"),
                configuredSurface);

            PlacedFeature placedSurface = new PlacedFeature(
                Holder.direct(configuredSurface), List.of());
            Registry.register(BuiltinRegistries.PLACED_FEATURE,
                new ResourceLocation(BicBiomeCraft.MODID, "zone_surface"),
                placedSurface);

            surfacePlacedHolder = Holder.direct(placedSurface);
        }

        // Create and register ConfiguredFeature + PlacedFeature for decoration
        if (ZONE_DECORATION_FEATURE != null) {
            ConfiguredFeature<?, ?> configuredDecoration = new ConfiguredFeature<>(
                ZONE_DECORATION_FEATURE, NoneFeatureConfiguration.INSTANCE);
            Registry.register(BuiltinRegistries.CONFIGURED_FEATURE,
                new ResourceLocation(BicBiomeCraft.MODID, "zone_decoration"),
                configuredDecoration);

            PlacedFeature placedDecoration = new PlacedFeature(
                Holder.direct(configuredDecoration), List.of());
            Registry.register(BuiltinRegistries.PLACED_FEATURE,
                new ResourceLocation(BicBiomeCraft.MODID, "zone_decoration"),
                placedDecoration);

            decorationPlacedHolder = Holder.direct(placedDecoration);
        }

        // Register the event handler for BiomeLoadingEvent on the Forge bus
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, ZoneWorldGenHandler::onBiomeLoading);

        System.out.println("[BicBiomeCraft] Zone worldgen configured: surface feature + decoration feature + BiomeLoadingEvent handler.");
    }

    /**
     * Fired when biomes are loaded. We inject our custom surface and
     * decoration features into biomes that belong to our mod.
     */
    private static int biomeInjectionCount = 0;

    private static void onBiomeLoading(BiomeLoadingEvent event) {
        ResourceLocation biomeName = event.getName();
        if (biomeName == null) return;

        if (!BicBiomeCraft.MODID.equals(biomeName.getNamespace())) return;

        if (surfacePlacedHolder != null) {
            event.getGeneration().addFeature(
                GenerationStep.Decoration.LOCAL_MODIFICATIONS,
                surfacePlacedHolder);
        }

        if (decorationPlacedHolder != null) {
            event.getGeneration().addFeature(
                GenerationStep.Decoration.VEGETAL_DECORATION,
                decorationPlacedHolder);
        }
        biomeInjectionCount++;
        if (biomeInjectionCount <= 5) {
            org.apache.logging.log4j.LogManager.getLogger("BicBiomeCraft")
                .info("BiomeLoadingEvent: injected zone features into {}", biomeName);
        }
    }
}
