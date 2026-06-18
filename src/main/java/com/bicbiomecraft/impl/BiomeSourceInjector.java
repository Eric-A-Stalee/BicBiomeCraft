package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Injects our biomes into the MultiNoiseBiomeSource's climate parameter list.
 *
 * Forge 1.18.2 (40.x) has a TODO for BiomeManager.addBiome() integration with
 * MultiNoiseBiomeSource -- it was never implemented. The addBiome() list is
 * populated but nothing consumes it. This class works around that by directly
 * injecting our biomes into the MultiNoiseBiomeSource on world load.
 *
 * Each BiomeType maps to a climate parameter region (temperature, humidity,
 * continentalness, erosion, depth, weirdness) based on its characteristics.
 * The injected biomes coexist with vanilla biomes in the same parameter space.
 */
public final class BiomeSourceInjector {

    private static boolean injected = false;

    private BiomeSourceInjector() {}

    /** SHELVED REFERENCE — unwired on 1.19.4 (superseded by the JS coremod).
     *  Note: on 1.19.4 MultiNoiseBiomeSource wraps the parameter list in an Either
     *  (direct vs. Holder<MultiNoiseBiomeSourceParameterList>), so the reflection
     *  below would need rework before re-enabling.
     *  WARNING: the getDeclaredField calls below use dev (mojmap) names only —
     *  they throw NoSuchFieldException in production, where Forge ships SRG
     *  member names (f_xxxxx_). If this is ever re-enabled, every lookup must
     *  try both names (see TerrainNoiseInjector.getField) or use
     *  ObfuscationReflectionHelper with SRG names (see BiomePrevalenceFilter). */
    public static void onWorldLoad(LevelEvent.Load event) {
        if (injected) return;
        if (!(event.getLevel() instanceof ServerLevel)) return;

        ServerLevel level = (ServerLevel) event.getLevel();
        // Only inject in the overworld
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;

        try {
            ChunkGenerator chunkGen = level.getChunkSource().getGenerator();
            BiomeSource biomeSource = chunkGen.getBiomeSource();

            if (!(biomeSource instanceof MultiNoiseBiomeSource)) {
                System.out.println("[BicBiomeCraft] BiomeSource is not MultiNoiseBiomeSource ("
                    + biomeSource.getClass().getSimpleName() + "), skipping injection.");
                return;
            }

            MultiNoiseBiomeSource multiNoise = (MultiNoiseBiomeSource) biomeSource;
            Registry<Biome> biomeRegistry = level.registryAccess().registryOrThrow(Registries.BIOME);

            // Get existing parameter list
            Field parametersField = MultiNoiseBiomeSource.class.getDeclaredField("parameters");
            parametersField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Climate.ParameterList<Holder<Biome>> existingParams =
                (Climate.ParameterList<Holder<Biome>>) parametersField.get(multiNoise);

            List<Pair<Climate.ParameterPoint, Holder<Biome>>> combined = new ArrayList<>(existingParams.values());
            int added = 0;

            for (BiomeDefinition def : BiomeDefinitions.REGISTERED_ARCHETYPES) {
                BiomeType type = def.type();
                String baseName = def.id().replace("bicbiome:", "");

                // Add base (surface) variant
                String baseRegName = baseName + "_" + type.baseProfile().id();
                added += addBiomeEntry(combined, biomeRegistry, baseRegName, type, false);

                // Add hills variant if it exists
                if (type.hillsProfile() != null && hasHillsProfile(def)) {
                    String hillsRegName = baseName + "_" + type.hillsProfile().id();
                    added += addBiomeEntry(combined, biomeRegistry, hillsRegName, type, true);
                }
            }

            if (added == 0) {
                System.err.println("[BicBiomeCraft] WARNING: No biomes were injected into MultiNoiseBiomeSource!");
                return;
            }

            // Build new parameter list and biome source
            // The 2-arg constructor is package-private, so we use reflection
            Climate.ParameterList<Holder<Biome>> newParams = new Climate.ParameterList<>(combined);
            java.lang.reflect.Constructor<MultiNoiseBiomeSource> ctor =
                MultiNoiseBiomeSource.class.getDeclaredConstructor(Climate.ParameterList.class, Optional.class);
            ctor.setAccessible(true);
            MultiNoiseBiomeSource newSource = ctor.newInstance(newParams, Optional.empty());

            // Replace biomeSource and runtimeBiomeSource on the chunk generator
            Field biomeSourceField = ChunkGenerator.class.getDeclaredField("biomeSource");
            biomeSourceField.setAccessible(true);
            biomeSourceField.set(chunkGen, newSource);

            Field runtimeField = ChunkGenerator.class.getDeclaredField("runtimeBiomeSource");
            runtimeField.setAccessible(true);
            runtimeField.set(chunkGen, newSource);

            injected = true;
            System.out.println("[BicBiomeCraft] Injected " + added + " biomes into MultiNoiseBiomeSource ("
                + combined.size() + " total entries).");

        } catch (Exception e) {
            System.err.println("[BicBiomeCraft] ERROR: Failed to inject biomes into MultiNoiseBiomeSource: " + e);
            e.printStackTrace();
        }
    }

    private static int addBiomeEntry(List<Pair<Climate.ParameterPoint, Holder<Biome>>> list,
            Registry<Biome> registry, String regName, BiomeType type, boolean isHills) {
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, regName));

        // 1.19.4: getHolder returns Optional<Holder.Reference<Biome>>
        Optional<Holder.Reference<Biome>> holderOpt = registry.getHolder(key);
        if (holderOpt.isEmpty()) {
            System.err.println("[BicBiomeCraft] WARNING: Biome not found in registry: " + key.location());
            return 0;
        }

        Holder<Biome> holder = holderOpt.get();
        Climate.ParameterPoint params = getClimateParameters(type, isHills);
        list.add(Pair.of(params, holder));
        return 1;
    }

    /**
     * Maps a BiomeType to MultiNoiseBiomeSource climate parameters.
     *
     * The 1.18.2 climate system uses 7 axes: temperature, humidity, continentalness,
     * erosion, depth, weirdness, and offset. Each is quantized to longs via
     * Climate.quantizeCoord(float) = (long)(float * 10000).
     *
     * Climate.Parameter.span(min, max) defines a range on an axis.
     * Climate.Parameter.point(value) defines a single point.
     * Offset (long) is the selection priority -- lower offset = selected first in ties.
     *
     * Vanilla temperature bins (from OverworldBiomeBuilder):
     *   0: [-1.0, -0.45]  (frozen)
     *   1: [-0.45, -0.15] (cold)
     *   2: [-0.15, 0.2]   (neutral)
     *   3: [0.2, 0.55]    (warm)
     *   4: [0.55, 1.0]    (hot)
     *
     * Vanilla humidity bins:
     *   0: [-1.0, -0.35]  (arid)
     *   1: [-0.35, -0.1]  (dry)
     *   2: [-0.1, 0.1]    (neutral)
     *   3: [0.1, 0.3]     (wet)
     *   4: [0.3, 1.0]     (humid)
     */
    private static Climate.ParameterPoint getClimateParameters(BiomeType type, boolean isHills) {
        Climate.Parameter temperature;
        Climate.Parameter humidity;
        Climate.Parameter continentalness;
        Climate.Parameter erosion;
        Climate.Parameter weirdness;
        long offset;

        // Continentalness: inland for most biomes
        Climate.Parameter inland = Climate.Parameter.span(0.03f, 1.0f);
        Climate.Parameter coastal = Climate.Parameter.span(-0.19f, 0.03f);
        // Erosion: controls terrain flatness vs roughness
        Climate.Parameter flat = Climate.Parameter.span(-1.0f, -0.375f);
        Climate.Parameter moderate = Climate.Parameter.span(-0.375f, 0.05f);
        Climate.Parameter rough = Climate.Parameter.span(0.05f, 0.45f);
        Climate.Parameter veryRough = Climate.Parameter.span(0.45f, 1.0f);
        // Depth: surface only
        Climate.Parameter surface = Climate.Parameter.point(0.0f);
        // Weirdness: positive or negative controls valleys vs ridges
        Climate.Parameter fullRange = Climate.Parameter.span(-1.0f, 1.0f);

        // Lower offset = higher selection priority. We use a slightly higher offset
        // than vanilla (0) so our biomes blend into the vanilla landscape rather than
        // completely replacing it.
        offset = 100L;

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

        return new Climate.ParameterPoint(temperature, humidity, continentalness,
            erosion, surface, weirdness, offset);
    }

    private static boolean hasHillsProfile(BiomeDefinition def) {
        String[] profiles = def.terrainProfileIds();
        if (profiles == null) return false;
        for (String p : profiles) {
            if ("hills".equals(p)) return true;
        }
        return false;
    }

    /** Called when a world is unloaded to allow re-injection on next load. */
    public static void onWorldUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel) {
            ServerLevel level = (ServerLevel) event.getLevel();
            if (level.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
                injected = false;
            }
        }
    }
}
