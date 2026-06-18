package com.bicbiomecraft.impl;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;
import sun.misc.Unsafe;

/**
 * Injects BicTerrainNoise into the NoiseRouter's finalDensity function at world load.
 *
 * On 1.18.2, terrain shape comes from DensityFunction composition in the NoiseRouter,
 * not per-biome depth/scale. This injector wraps the vanilla finalDensity function
 * with one that adds our 3-octave fractal terrain noise on top.
 *
 * The density function determines solid vs air: positive = solid, negative = air.
 * The surface is where density crosses zero. Our noise shifts that crossing point
 * vertically to create the terrain variation defined in BicTerrainNoise.
 *
 * Reflection path:
 *   NoiseBasedChunkGenerator.settings (Holder<NoiseGeneratorSettings>)
 *     -> NoiseGeneratorSettings.noiseRouter (NoiseRouter)
 *       -> NoiseRouter.finalDensity (DensityFunction)
 *
 * 1.19.4 changes from 1.18.2 (verified against srg_to_official_1.19.4.tsrg):
 * - WorldEvent -> LevelEvent (net.neoforged.neoforge.event.level), getWorld() -> getLevel()
 * - NoiseRouterWithOnlyNoises -> NoiseRouter (merged in 1.19; same 15 components,
 *   vegetation moved to position 5 in the canonical constructor)
 * - NoiseGeneratorSettings record gained spawnTarget (List<Climate.ParameterPoint>)
 *   at constructor position 5
 * - DensityFunction.codec() now returns KeyDispatchDataCodec instead of Codec
 * - NoiseBasedChunkGenerator.settings field name unchanged ("settings" / f_64318_)
 * - Holder.Reference.value field name unchanged ("value" / f_205752_)
 *
 * PRODUCTION vs DEV field names: in the dev workspace MC classes carry mojmap
 * (official) member names ("settings"), but in production Forge ships SRG member
 * names ("f_64318_") on official class names. Every reflective lookup below
 * therefore tries BOTH names via getField(). SRG names verified with javap -p
 * against the production jar
 * (client-1.19.4-20230314.122934-srg.jar) and srg_to_official_1.19.4.tsrg:
 * - NoiseBasedChunkGenerator: Holder<NoiseGeneratorSettings> settings = f_64318_
 * - NoiseGeneratorSettings (record): NoiseRouter noiseRouter = f_209353_
 * - Holder.Reference: T value = f_205752_
 *
 * Registered on LevelEvent.Load/Unload in BicBiomeCraft.java.
 */
public final class TerrainNoiseInjector {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");

    private static final float DEFAULT_INTENSITY = 0.6f;
    private static final int BASE_SURFACE_Y = 64;
    private static final double SURFACE_SHARPNESS = 0.15;

    private static boolean injected = false;

    private TerrainNoiseInjector() {}

    /**
     * Looks up a declared field by its dev (mojmap) name first, then by its
     * production SRG name. Dev runs remap MC to official names; production
     * Forge ships SRG member names — reflection must handle both.
     */
    private static Field getField(Class<?> cls, String devName, String srgName)
            throws NoSuchFieldException {
        try {
            Field f = cls.getDeclaredField(devName);
            LOGGER.debug("[BicTerrain] Resolved {}.{} via dev (mojmap) name.",
                    cls.getSimpleName(), devName);
            return f;
        } catch (NoSuchFieldException ignored) {
            // fall through to SRG
        }
        try {
            Field f = cls.getDeclaredField(srgName);
            LOGGER.debug("[BicTerrain] Resolved {}.{} via SRG name {}.",
                    cls.getSimpleName(), devName, srgName);
            return f;
        } catch (NoSuchFieldException ignored) {
            throw new NoSuchFieldException(cls.getName()
                    + " has neither dev name '" + devName + "' nor SRG name '" + srgName + "'");
        }
    }

    public static void onWorldLoad(LevelEvent.Load event) {
        if (injected) return;
        if (!(event.getLevel() instanceof ServerLevel)) return;

        ServerLevel level = (ServerLevel) event.getLevel();
        if (level.dimension() != Level.OVERWORLD) return;

        try {
            ChunkGenerator chunkGen = level.getChunkSource().getGenerator();
            if (!(chunkGen instanceof NoiseBasedChunkGenerator)) {
                LOGGER.info("[BicTerrain] ChunkGenerator is {} — skipping terrain noise injection.",
                        chunkGen.getClass().getSimpleName());
                return;
            }

            NoiseBasedChunkGenerator noiseGen = (NoiseBasedChunkGenerator) chunkGen;
            long worldSeed = level.getSeed();

            // Step 1: Get NoiseGeneratorSettings via reflection
            // (dev mojmap "settings" / production SRG "f_64318_")
            Field settingsField = getField(NoiseBasedChunkGenerator.class, "settings", "f_64318_");
            settingsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Holder<NoiseGeneratorSettings> settingsHolder =
                    (Holder<NoiseGeneratorSettings>) settingsField.get(noiseGen);
            NoiseGeneratorSettings settings = settingsHolder.value();

            // Step 2: Get NoiseRouter (1.19+: NoiseRouterWithOnlyNoises merged into NoiseRouter)
            // Record component field (dev mojmap "noiseRouter" / production SRG "f_209353_")
            Field routerField = getField(NoiseGeneratorSettings.class, "noiseRouter", "f_209353_");
            routerField.setAccessible(true);
            NoiseRouter router = (NoiseRouter) routerField.get(settings);

            // Step 3: Wrap the finalDensity function
            DensityFunction originalFinal = router.finalDensity();
            DensityFunction wrappedFinal = new BicTerrainDensityFunction(originalFinal, worldSeed);

            // Step 4: Reconstruct NoiseRouter with wrapped finalDensity
            // (1.19.4 canonical constructor order verified via mappings: barrier,
            // fluidFloodedness, fluidSpread, lava, temperature, vegetation, continents,
            // erosion, depth, ridges, initialDensityWithoutJaggedness, finalDensity,
            // veinToggle, veinRidged, veinGap)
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

            // Step 5: NoiseGeneratorSettings is a record — fields are truly immutable.
            // Reconstruct the entire settings with the new router, then replace the
            // Holder on the ChunkGenerator (which IS a regular class, not a record).
            // 1.19.4: spawnTarget (List<Climate.ParameterPoint>) added at position 5.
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

            // Replace the value inside the existing Holder.Reference via Unsafe.
            // Using Holder.direct() would crash on serialization ("Calling .codec() on HolderHolder").
            // The Reference holder's 'value' field is non-final, so Unsafe works.
            // Unsafe is a JDK class — never remapped, single name is correct.
            Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            Unsafe unsafe = (Unsafe) unsafeField.get(null);
            // (dev mojmap "value" / production SRG "f_205752_")
            Field valueField = getField(Holder.Reference.class, "value", "f_205752_");
            long valueOffset = unsafe.objectFieldOffset(valueField);
            unsafe.putObject(settingsHolder, valueOffset, newSettings);

            injected = true;
            LOGGER.info("[BicTerrain] Injected terrain noise into NoiseRouter finalDensity "
                    + "(seed={}, sharpness={}, intensity={}).", worldSeed, SURFACE_SHARPNESS, DEFAULT_INTENSITY);

            // Sample noise and report percentile boundaries for trimodal tuning
            int N = 10000;
            float[] samples = new float[N];
            float[] buf = new float[2];
            double totalOffset = 0;
            for (int i = 0; i < N; i++) {
                int sx = (i % 100) * 64 - 3200;
                int sz = (i / 100) * 64 - 3200;
                BicTerrainNoise.getTerrainValues(worldSeed, sx, sz, buf, DEFAULT_INTENSITY);
                samples[i] = buf[0] / DEFAULT_INTENSITY;
                totalOffset += buf[0] * 16.0;
            }
            java.util.Arrays.sort(samples);
            float p22 = samples[(int)(N * 0.22)];
            float p63 = samples[(int)(N * 0.63)];
            int flat = 0, moderate = 0, dramatic = 0;
            for (float s : samples) {
                if (s <= p22) flat++;
                else if (s <= p63) moderate++;
                else dramatic++;
            }
            LOGGER.info("[BicTerrain] Percentiles: p22={} p63={} | flat={}% mod={}% dram={}% | " +
                "range=[{}, {}] | avg Y-offset={} blocks",
                String.format("%.3f", p22), String.format("%.3f", p63),
                flat * 100 / N, moderate * 100 / N, dramatic * 100 / N,
                String.format("%.3f", samples[0]), String.format("%.3f", samples[N - 1]),
                String.format("%.1f", totalOffset / N));

        } catch (NoSuchFieldException e) {
            LOGGER.error("[BicTerrain] Reflection field not found — field names may have "
                    + "changed in this Forge version: {}", e.getMessage());
            LOGGER.error("[BicTerrain] Terrain noise injection FAILED.", e);
        } catch (Exception e) {
            LOGGER.error("[BicTerrain] Terrain noise injection FAILED.", e);
        }
    }

    public static void onWorldUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel) {
            ServerLevel level = (ServerLevel) event.getLevel();
            if (level.dimension() == Level.OVERWORLD) {
                injected = false;
                LOGGER.debug("[BicTerrain] Cleared terrain injection flag on overworld unload.");
            }
        }
    }

    /**
     * Wraps vanilla finalDensity and shifts the surface vertically based on
     * BicTerrainNoise. Instead of adding a tiny density offset, this computes
     * a target surface Y from the noise and adjusts density to move the
     * zero-crossing (surface) to that target.
     *
     * baseHeight from BicTerrainNoise maps to blocks of vertical offset:
     *   SURFACE (0.1): +1 block offset → surface at ~65
     *   ROLLING (0.3): +5 blocks → ~69
     *   HILLS   (0.6): +10 blocks → ~74
     *   DRAMATIC(1.5): +25 blocks → ~89
     *   PEAKS   (4.0): +64 blocks → ~128
     * (all before intensity scaling)
     */
    static final class BicTerrainDensityFunction implements DensityFunction.SimpleFunction {

        private final DensityFunction wrapped;
        private final long worldSeed;

        private static final ThreadLocal<float[]> TERRAIN_BUFFER =
                ThreadLocal.withInitial(() -> new float[2]);

        BicTerrainDensityFunction(DensityFunction wrapped, long worldSeed) {
            this.wrapped = wrapped;
            this.worldSeed = worldSeed;
        }

        @Override
        public double compute(DensityFunction.FunctionContext ctx) {
            double vanilla = wrapped.compute(ctx);

            int x = ctx.blockX();
            int y = ctx.blockY();
            int z = ctx.blockZ();

            if (y < 20 || y > 250) return vanilla;

            float[] buf = TERRAIN_BUFFER.get();
            BicTerrainNoise.getTerrainValues(worldSeed, x, z, buf, DEFAULT_INTENSITY);
            float baseHeight = buf[0];

            // Convert baseHeight to a Y offset in blocks (16 blocks per unit of baseHeight)
            double targetSurface = BASE_SURFACE_Y + baseHeight * 16.0;

            // Distance from target: positive below target (should be solid),
            // negative above target (should be air)
            double distFromTarget = targetSurface - y;

            // tanh creates a smooth S-curve: solid below target, air above
            // SURFACE_SHARPNESS controls the transition width
            double terrainPush = Math.tanh(distFromTarget * SURFACE_SHARPNESS);

            // Scale the push so it can actually override vanilla density
            // At the target surface, terrainPush ≈ 0. Below, it's positive (add solid).
            // Above, it's negative (add air). The blend with vanilla lets vanilla
            // features (caves, cliffs) still show through.
            double blend = terrainPush * 0.4;

            return vanilla + blend;
        }

        @Override
        public double minValue() {
            return wrapped.minValue() - 0.4;
        }

        @Override
        public double maxValue() {
            return wrapped.maxValue() + 0.4;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            // 1.19+: codec() returns KeyDispatchDataCodec instead of Codec
            return wrapped.codec();
        }
    }
}
