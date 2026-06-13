package com.bicbiomecraft.impl;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Registers zone features and wires them into biomes for Fabric 1.20.1.
 *
 * On Forge, features were registered via RegisterEvent, and wired into biomes
 * via forge:add_features biome modifier JSONs targeting #has_zone_features tag.
 *
 * On Fabric, features are registered via Registry.register() and wired into
 * biomes via BiomeModifications.addFeature() API calls.
 */
public class ZoneWorldGenHandler {

    public static Feature<NoneFeatureConfiguration> ZONE_SURFACE_FEATURE;
    public static Feature<NoneFeatureConfiguration> ZONE_DECORATION_FEATURE;

    private static final TagKey<Biome> HAS_ZONE_FEATURES =
        TagKey.create(Registries.BIOME, new ResourceLocation(BicBiomeCraftMod.MODID, "has_zone_features"));

    /**
     * Register the Feature instances and wire them into biomes.
     * Called from onInitialize().
     */
    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;

        // Register feature types
        ZONE_SURFACE_FEATURE = new ZoneSurfaceFeature(NoneFeatureConfiguration.CODEC);
        Registry.register(BuiltInRegistries.FEATURE,
            new ResourceLocation(BicBiomeCraftMod.MODID, "zone_surface"), ZONE_SURFACE_FEATURE);

        ZONE_DECORATION_FEATURE = new ZoneDecorationFeature(NoneFeatureConfiguration.CODEC);
        Registry.register(BuiltInRegistries.FEATURE,
            new ResourceLocation(BicBiomeCraftMod.MODID, "zone_decoration"), ZONE_DECORATION_FEATURE);

        // Wire features into biomes via Fabric BiomeModifications API
        // These replace the Forge biome modifier JSONs (forge:add_features)
        ResourceKey<PlacedFeature> zoneSurfacePlaced = ResourceKey.create(
            Registries.PLACED_FEATURE,
            new ResourceLocation(BicBiomeCraftMod.MODID, "zone_surface"));
        ResourceKey<PlacedFeature> zoneDecorationPlaced = ResourceKey.create(
            Registries.PLACED_FEATURE,
            new ResourceLocation(BicBiomeCraftMod.MODID, "zone_decoration"));

        BiomeModifications.addFeature(
            BiomeSelectors.tag(HAS_ZONE_FEATURES),
            GenerationStep.Decoration.LOCAL_MODIFICATIONS,
            zoneSurfacePlaced);

        BiomeModifications.addFeature(
            BiomeSelectors.tag(HAS_ZONE_FEATURES),
            GenerationStep.Decoration.VEGETAL_DECORATION,
            zoneDecorationPlaced);

        System.out.println("[BicBiomeCraft] Registered ZoneSurfaceFeature and ZoneDecorationFeature "
            + "via Registry.register() + BiomeModifications API.");
    }
}
