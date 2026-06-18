package com.bicbiomecraft.impl;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers the zone surface and decoration features for Forge 1.19.4.
 *
 * 1.19.4 changes from 1.18.2 (BIGGEST structural change of the port):
 * - BiomeLoadingEvent was REMOVED in 1.19. Feature injection into biomes is now
 *   fully data-driven via Forge's BiomeModifier system:
 *     data/bicbiomecraft/forge/biome_modifier/zone_surface.json
 *       -> forge:add_features, step=local_modifications
 *     data/bicbiomecraft/forge/biome_modifier/zone_decoration.json
 *       -> forge:add_features, step=vegetal_decoration
 *   Both target the biome tag #bicbiomecraft:has_zone_features which lists all
 *   36 of our biomes (data/bicbiomecraft/tags/worldgen/biome/has_zone_features.json).
 *   This preserves the exact 1.18.2 behavior: ZoneSurfaceFeature at
 *   LOCAL_MODIFICATIONS and ZoneDecorationFeature at VEGETAL_DECORATION, applied
 *   only to bicbiomecraft-namespace biomes.
 * - ConfiguredFeature/PlacedFeature are per-world datapack registries in 1.19.3+
 *   (BuiltinRegistries removed from runtime). They ship as JSON:
 *     data/bicbiomecraft/worldgen/configured_feature/zone_surface.json
 *     data/bicbiomecraft/worldgen/configured_feature/zone_decoration.json
 *     data/bicbiomecraft/worldgen/placed_feature/zone_surface.json   (placement: [])
 *     data/bicbiomecraft/worldgen/placed_feature/zone_decoration.json (placement: [])
 * - Only the Feature TYPES (the code) are still registered in code, via
 *   RegisterEvent on Registries.FEATURE (a BuiltInRegistry).
 */
public class ZoneWorldGenHandler {

    public static Feature<NoneFeatureConfiguration> ZONE_SURFACE_FEATURE;
    public static Feature<NoneFeatureConfiguration> ZONE_DECORATION_FEATURE;

    /**
     * Register the Feature instances with the vanilla feature registry.
     * Called from RegistrationHandler during RegisterEvent (Registries.FEATURE).
     */
    public static void registerFeatures(RegisterEvent.RegisterHelper<Feature<?>> helper) {
        ZONE_SURFACE_FEATURE = new ZoneSurfaceFeature(NoneFeatureConfiguration.CODEC);
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "zone_surface"), ZONE_SURFACE_FEATURE);

        ZONE_DECORATION_FEATURE = new ZoneDecorationFeature(NoneFeatureConfiguration.CODEC);
        helper.register(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "zone_decoration"), ZONE_DECORATION_FEATURE);

        System.out.println("[BicBiomeCraft] Registered ZoneSurfaceFeature and ZoneDecorationFeature via RegisterEvent.");
    }

    /**
     * Called during FMLCommonSetupEvent. On 1.19.4 the wiring (configured/placed
     * features + biome modifiers) is entirely JSON — nothing to do at runtime.
     */
    public static void register() {
        System.out.println("[BicBiomeCraft] Zone worldgen configured: features wired via JSON "
            + "(worldgen/configured_feature + worldgen/placed_feature + forge/biome_modifier).");
    }
}
