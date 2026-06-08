package com.bicbiomecraft.impl;

import com.mojang.serialization.Codec;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.WorldGenRegistries;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.surfacebuilders.ConfiguredSurfaceBuilder;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilder;
import net.minecraft.world.gen.surfacebuilders.SurfaceBuilderConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.registries.IForgeRegistry;

/**
 * Registers the zone surface builder and decoration feature, and wires them
 * into our biomes via BiomeLoadingEvent.
 *
 * In 1.16.5, Biome is final -- we cannot override buildSurface() or decorate().
 * Instead:
 * 1. Register a custom SurfaceBuilder (ZoneSurfaceBuilder) during
 *    RegistryEvent.Register<SurfaceBuilder> via registerSurfaceBuilders().
 * 2. Register a custom Feature (ZoneDecorationFeature) during
 *    RegistryEvent.Register<Feature> via registerFeatures().
 * 3. During commonSetup, create ConfiguredSurfaceBuilder and ConfiguredFeature
 *    instances and register them to WorldGenRegistries.
 * 4. Listen to BiomeLoadingEvent and inject our surface builder + feature into
 *    any biome whose registry name starts with "bicbiomecraft:".
 *
 * This replaces the 1.15.2 approach of ParameterizedBiome extending Biome.
 */
public class ZoneWorldGenHandler {

    // --- Surface Builder ---
    public static SurfaceBuilder<SurfaceBuilderConfig> ZONE_SURFACE_BUILDER;
    public static ConfiguredSurfaceBuilder<SurfaceBuilderConfig> CONFIGURED_ZONE_SURFACE;

    // --- Decoration Feature ---
    public static Feature<NoFeatureConfig> ZONE_DECORATION_FEATURE;
    public static ConfiguredFeature<?, ?> CONFIGURED_ZONE_DECORATION;

    /**
     * Register the SurfaceBuilder instance with the Forge registry.
     * Called from RegistrationHandler during RegistryEvent.Register<SurfaceBuilder>.
     */
    public static void registerSurfaceBuilders(IForgeRegistry<SurfaceBuilder<?>> registry) {
        ZONE_SURFACE_BUILDER = new ZoneSurfaceBuilder(SurfaceBuilderConfig.CODEC);
        ZONE_SURFACE_BUILDER.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "zone_surface"));
        registry.register(ZONE_SURFACE_BUILDER);
        System.out.println("[BicBiomeCraft] Registered ZoneSurfaceBuilder to Forge registry.");
    }

    /**
     * Register the Feature instance with the Forge registry.
     * Called from RegistrationHandler during RegistryEvent.Register<Feature>.
     */
    public static void registerFeatures(IForgeRegistry<Feature<?>> registry) {
        ZONE_DECORATION_FEATURE = new ZoneDecorationFeature(NoFeatureConfig.CODEC);
        ZONE_DECORATION_FEATURE.setRegistryName(new ResourceLocation(BicBiomeCraft.MODID, "zone_decoration"));
        registry.register(ZONE_DECORATION_FEATURE);
        System.out.println("[BicBiomeCraft] Registered ZoneDecorationFeature to Forge registry.");
    }

    /**
     * Called during FMLCommonSetupEvent (after Forge registries are frozen).
     * Creates ConfiguredSurfaceBuilder and ConfiguredFeature, registers them
     * to WorldGenRegistries, and sets up the BiomeLoadingEvent listener.
     */
    public static void register() {
        // Create and register ConfiguredSurfaceBuilder
        if (ZONE_SURFACE_BUILDER != null) {
            CONFIGURED_ZONE_SURFACE = ZONE_SURFACE_BUILDER.configured(
                SurfaceBuilder.CONFIG_GRASS);
            Registry.register(WorldGenRegistries.CONFIGURED_SURFACE_BUILDER,
                new ResourceLocation(BicBiomeCraft.MODID, "zone_surface"),
                CONFIGURED_ZONE_SURFACE);
        }

        // Create and register ConfiguredFeature
        if (ZONE_DECORATION_FEATURE != null) {
            CONFIGURED_ZONE_DECORATION = ZONE_DECORATION_FEATURE
                .configured(NoFeatureConfig.INSTANCE)
                .decorated(net.minecraft.world.gen.placement.Placement.NOPE.configured(
                    net.minecraft.world.gen.placement.NoPlacementConfig.INSTANCE));
            Registry.register(WorldGenRegistries.CONFIGURED_FEATURE,
                new ResourceLocation(BicBiomeCraft.MODID, "zone_decoration"),
                CONFIGURED_ZONE_DECORATION);
        }

        // Register the event handler for BiomeLoadingEvent on the Forge bus
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, ZoneWorldGenHandler::onBiomeLoading);

        System.out.println("[BicBiomeCraft] Zone worldgen configured: surface builder + decoration feature + BiomeLoadingEvent handler.");
    }

    /**
     * Fired when biomes are loaded. We inject our custom surface builder and
     * decoration feature into biomes that belong to our mod.
     */
    private static void onBiomeLoading(BiomeLoadingEvent event) {
        ResourceLocation biomeName = event.getName();
        if (biomeName == null) return;

        // Only modify our own biomes
        if (!BicBiomeCraft.MODID.equals(biomeName.getNamespace())) return;

        // Replace the surface builder with our zone-aware one
        if (CONFIGURED_ZONE_SURFACE != null) {
            event.getGeneration().surfaceBuilder(CONFIGURED_ZONE_SURFACE);
        }

        // Add our zone decoration feature at VEGETAL_DECORATION stage
        if (CONFIGURED_ZONE_DECORATION != null) {
            event.getGeneration().addFeature(
                GenerationStage.Decoration.VEGETAL_DECORATION,
                CONFIGURED_ZONE_DECORATION);
        }
    }
}
