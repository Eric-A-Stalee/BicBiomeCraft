package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class BiomeInjectionHook {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");

    private BiomeInjectionHook() {}

    public static void injectBiomes(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer) {
        LOGGER.info("BiomeInjectionHook.injectBiomes() called by coremod");

        int count = 0;

        for (BiomeDefinition def : BiomeDefinitions.REGISTERED_ARCHETYPES) {
            BiomeType type = def.type();
            String baseName = def.id().replace("bicbiome:", "");

            String baseRegName = baseName + "_" + type.baseProfile().id();
            ResourceKey<Biome> baseKey = ResourceKey.create(Registries.BIOME,
                new ResourceLocation(BicBiomeCraft.MODID, baseRegName));
            Climate.ParameterPoint baseParams = getClimateParameters(type, false);
            try {
                consumer.accept(Pair.of(baseParams, baseKey));
                count++;
            } catch (Exception e) {
                LOGGER.error("Failed to inject biome {}: {}", baseRegName, e.getMessage());
            }

            if (type.hillsProfile() != null && hasHillsProfile(def)) {
                String hillsRegName = baseName + "_" + type.hillsProfile().id();
                ResourceKey<Biome> hillsKey = ResourceKey.create(Registries.BIOME,
                    new ResourceLocation(BicBiomeCraft.MODID, hillsRegName));
                Climate.ParameterPoint hillsParams = getClimateParameters(type, true);
                try {
                    consumer.accept(Pair.of(hillsParams, hillsKey));
                    count++;
                } catch (Exception e) {
                    LOGGER.error("Failed to inject hills biome {}: {}", hillsRegName, e.getMessage());
                }
            }
        }

        LOGGER.info("Coremod hook: injected {} biomes into OverworldBiomeBuilder", count);
    }

    private static boolean hasHillsProfile(BiomeDefinition def) {
        String[] profiles = def.terrainProfileIds();
        if (profiles == null) return false;
        for (String p : profiles) {
            if ("hills".equals(p)) return true;
        }
        return false;
    }

    private static Climate.ParameterPoint getClimateParameters(BiomeType type, boolean isHills) {
        Climate.Parameter temperature;
        Climate.Parameter humidity;
        Climate.Parameter continentalness;
        Climate.Parameter erosion;
        Climate.Parameter weirdness;
        long offset;

        Climate.Parameter inland = Climate.Parameter.span(0.03f, 1.0f);
        Climate.Parameter coastal = Climate.Parameter.span(-0.19f, 0.03f);
        Climate.Parameter flat = Climate.Parameter.span(-1.0f, -0.375f);
        Climate.Parameter moderate = Climate.Parameter.span(-0.375f, 0.05f);
        Climate.Parameter rough = Climate.Parameter.span(0.05f, 0.45f);
        Climate.Parameter veryRough = Climate.Parameter.span(0.45f, 1.0f);
        Climate.Parameter surface = Climate.Parameter.point(0.0f);
        Climate.Parameter fullRange = Climate.Parameter.span(-1.0f, 1.0f);

        offset = 0L;

        switch (type) {
            case GRASSLAND:
                temperature = Climate.Parameter.span(-0.15f, 0.55f);
                humidity = Climate.Parameter.span(-1.0f, -0.1f);
                continentalness = inland;
                erosion = isHills ? moderate : Climate.Parameter.span(0.05f, 1.0f);
                weirdness = fullRange;
                break;
            case FOREST:
                temperature = Climate.Parameter.span(-0.15f, 0.55f);
                humidity = Climate.Parameter.span(-0.1f, 0.3f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case JUNGLE:
                temperature = Climate.Parameter.span(0.2f, 1.0f);
                humidity = Climate.Parameter.span(0.1f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case MEGA_JUNGLE:
                temperature = Climate.Parameter.span(0.2f, 1.0f);
                humidity = Climate.Parameter.span(0.3f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case SWAMP:
                temperature = Climate.Parameter.span(-0.15f, 0.55f);
                humidity = Climate.Parameter.span(0.1f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : veryRough;
                weirdness = fullRange;
                break;
            case HILLS:
                temperature = Climate.Parameter.span(-0.45f, 0.2f);
                humidity = Climate.Parameter.span(-0.35f, 0.1f);
                continentalness = inland;
                erosion = moderate;
                weirdness = fullRange;
                break;
            case MOUNTAIN:
                temperature = Climate.Parameter.span(-0.45f, 0.2f);
                humidity = Climate.Parameter.span(-0.35f, 0.1f);
                continentalness = inland;
                erosion = flat;
                weirdness = fullRange;
                break;
            case DESERT_MOUNTAIN:
                temperature = Climate.Parameter.span(0.55f, 1.0f);
                humidity = Climate.Parameter.span(-1.0f, -0.35f);
                continentalness = inland;
                erosion = isHills ? flat : moderate;
                weirdness = fullRange;
                break;
            case GEOMETRIC_PILLAR:
            case GEOMETRIC_TRIANGLE:
                temperature = Climate.Parameter.span(-0.15f, 0.2f);
                humidity = Climate.Parameter.span(-0.1f, 0.1f);
                continentalness = inland;
                erosion = flat;
                weirdness = Climate.Parameter.span(0.4f, 1.0f);
                break;
            case DEATH:
                temperature = Climate.Parameter.span(0.55f, 1.0f);
                humidity = Climate.Parameter.span(-1.0f, -0.35f);
                continentalness = inland;
                erosion = veryRough;
                weirdness = Climate.Parameter.span(-1.0f, -0.4f);
                break;
            case ISLAND:
                temperature = Climate.Parameter.span(0.2f, 1.0f);
                humidity = Climate.Parameter.span(-0.1f, 0.3f);
                continentalness = coastal;
                erosion = veryRough;
                weirdness = fullRange;
                break;
            case MEADOW:
                temperature = Climate.Parameter.span(-0.15f, 0.55f);
                humidity = Climate.Parameter.span(-0.1f, 0.3f);
                continentalness = inland;
                erosion = isHills ? moderate : veryRough;
                weirdness = fullRange;
                break;
            case SAVANNA:
                temperature = Climate.Parameter.span(0.2f, 1.0f);
                humidity = Climate.Parameter.span(-1.0f, -0.1f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case WASTELAND:
                temperature = Climate.Parameter.span(0.55f, 1.0f);
                humidity = Climate.Parameter.span(-1.0f, -0.1f);
                continentalness = inland;
                erosion = rough;
                weirdness = Climate.Parameter.span(-1.0f, -0.2f);
                break;
            case GLACIER:
                temperature = Climate.Parameter.span(-1.0f, -0.45f);
                humidity = Climate.Parameter.span(-1.0f, 0.1f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case RAINFOREST:
                temperature = Climate.Parameter.span(0.2f, 0.55f);
                humidity = Climate.Parameter.span(0.3f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case ALL_TREES:
                temperature = Climate.Parameter.span(-0.15f, 0.55f);
                humidity = Climate.Parameter.span(0.1f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = Climate.Parameter.span(0.2f, 1.0f);
                break;
            case WINTER:
                temperature = Climate.Parameter.span(-1.0f, -0.15f);
                humidity = Climate.Parameter.span(-0.35f, 0.3f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            default:
                temperature = fullRange;
                humidity = fullRange;
                continentalness = inland;
                erosion = moderate;
                weirdness = fullRange;
                break;
        }

        // NOTE on prevalence: do NOT try to thin biomes by shrinking these
        // climate boxes. Vanilla's parameter list tiles the whole overworld at
        // fitness 0, so our entries only generate by winning exact-fitness
        // TIES, and Climate.RTree tie-breaking is a build-order artifact —
        // empirically all-or-nothing per box shape (census: a 35%-weirdness
        // band collapsed ghills 5.50% -> 0.14%, and the pre-gated DEATH/
        // WASTELAND/GEOMETRIC archetypes sit at ~0% for the same reason).
        // Partial prevalence is handled post-selection by
        // BiomePrevalenceFilter (world-load biome source wrapper).
        return new Climate.ParameterPoint(temperature, humidity, continentalness,
            erosion, surface, weirdness, offset);
    }
}
