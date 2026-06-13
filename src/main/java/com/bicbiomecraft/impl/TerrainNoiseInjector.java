package com.bicbiomecraft.impl;

import com.bicbiomecraft.mixin.NoiseBasedChunkGeneratorAccessor;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import sun.misc.Unsafe;

/**
 * Injects BicTerrainNoise into the NoiseRouter's finalDensity function.
 *
 * On Fabric, this uses a Mixin accessor (NoiseBasedChunkGeneratorAccessor)
 * instead of the Forge version's reflection + sun.misc.Unsafe approach.
 * The density function wrapping logic is identical.
 *
 * Called from ServerWorldEvents.LOAD in BicBiomeCraftMod.
 */
public final class TerrainNoiseInjector {

    private static final Logger LOGGER = LoggerFactory.getLogger("BicBiomeCraft");

    private static boolean injected = false;

    private TerrainNoiseInjector() {}

    public static void onWorldLoad(ServerLevel level) {
        if (injected) return;
        if (level.dimension() != Level.OVERWORLD) return;

        try {
            ChunkGenerator chunkGen = level.getChunkSource().getGenerator();
            if (!(chunkGen instanceof NoiseBasedChunkGenerator)) {
                LOGGER.info("[BicTerrain] ChunkGenerator is {} -- skipping terrain noise injection.",
                        chunkGen.getClass().getSimpleName());
                return;
            }

            NoiseBasedChunkGenerator noiseGen = (NoiseBasedChunkGenerator) chunkGen;
            long worldSeed = level.getSeed();

            // Step 1: Get NoiseGeneratorSettings via Mixin accessor (no reflection needed)
            @SuppressWarnings("cast")
            NoiseBasedChunkGeneratorAccessor accessor = (NoiseBasedChunkGeneratorAccessor) (Object) noiseGen;
            Holder<NoiseGeneratorSettings> settingsHolder = accessor.bicbiomecraft$getSettings();
            NoiseGeneratorSettings settings = settingsHolder.value();

            // Step 2: Get NoiseRouter and wrap finalDensity
            NoiseRouter router = settings.noiseRouter();
            DensityFunction originalFinal = router.finalDensity();
            DensityFunction wrappedFinal = new BicTerrainDensityFunction(originalFinal, worldSeed);

            // Step 3: Reconstruct NoiseRouter with wrapped finalDensity
            NoiseRouter newRouter = new NoiseRouter(
                    router.barrierNoise(),
                    router.fluidLevelFloodednessNoise(),
                    router.fluidLevelSpreadNoise(),
                    router.lavaNoise(),
                    router.temperature(),
                    router.vegetation(),
                    router.continents(),
                    router.erosion(),
                    router.depth(),
                    router.ridges(),
                    router.initialDensityWithoutJaggedness(),
                    wrappedFinal,
                    router.veinToggle(),
                    router.veinRidged(),
                    router.veinGap()
            );

            // Step 4: Reconstruct NoiseGeneratorSettings with new router
            NoiseGeneratorSettings newSettings = new NoiseGeneratorSettings(
                    settings.noiseSettings(),
                    settings.defaultBlock(),
                    settings.defaultFluid(),
                    newRouter,
                    settings.surfaceRule(),
                    settings.spawnTarget(),
                    settings.seaLevel(),
                    settings.disableMobGeneration(),
                    settings.isAquifersEnabled(),
                    settings.oreVeinsEnabled(),
                    settings.useLegacyRandomSource()
            );

            // Step 5: Replace the settings INSIDE the existing Holder.Reference.
            // Using Holder.direct() would create a HolderHolder which crashes on
            // serialization ("Calling .codec() on HolderHolder") when Minecraft
            // saves the world. Instead, use Unsafe to write the new settings into
            // the Reference's 'value' field — same approach as the Forge version.
            if (settingsHolder instanceof Holder.Reference) {
                Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
                unsafeField.setAccessible(true);
                Unsafe unsafe = (Unsafe) unsafeField.get(null);
                Field valueField = Holder.Reference.class.getDeclaredField("value");
                long valueOffset = unsafe.objectFieldOffset(valueField);
                unsafe.putObject(settingsHolder, valueOffset, newSettings);
            } else {
                // Fallback: if somehow not a Reference, use the accessor setter
                // (this would create a HolderHolder and may crash on save, but
                // at least the runtime injection works)
                LOGGER.warn("[BicTerrain] settings holder is {} not Reference; using Holder.direct() fallback",
                    settingsHolder.getClass().getSimpleName());
                accessor.bicbiomecraft$setSettings(Holder.direct(newSettings));
            }

            injected = true;
            LOGGER.info("[BicTerrain] Injected terrain noise into NoiseRouter finalDensity "
                    + "(seed={}).", worldSeed);

        } catch (Exception e) {
            LOGGER.error("[BicTerrain] Terrain noise injection FAILED.", e);
        }
    }

    public static void onWorldUnload(ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            injected = false;
            LOGGER.debug("[BicTerrain] Cleared terrain injection flag on overworld unload.");
        }
    }
}
