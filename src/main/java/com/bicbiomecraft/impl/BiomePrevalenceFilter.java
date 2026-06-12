package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ColorScheme;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Biome source wrapper that thins over-prevalent biomes to a target share of
 * the world.
 *
 * USER DECISION (playtest 2026-06-12): "reduce the prevalence of 'plain'
 * Tung Biomes ... by like, half or even 60-70%? there's too much orange".
 * Census baseline: tung_ghills (ORANGE scheme) was the single largest biome
 * at 5.50% of sampled terrain; plain TUNG-scheme biomes (F3 "Tung ...")
 * totalled another ~7.5%.
 *
 * WHY NOT climate boxes (the obvious knob): vanilla's parameter list tiles
 * the entire overworld at fitness 0, so injected entries only generate by
 * winning exact-fitness TIES, and Climate.RTree tie-breaking is a
 * build-order artifact — empirically all-or-nothing per box shape. Census
 * evidence: narrowing ghills' weirdness to a 35% band collapsed it
 * 5.50% -> 0.14% (not the expected ~1.9%), with the vacated space absorbed
 * by OTHER mod biomes (white forests grew 15.2% -> 20.0%) instead of
 * vanilla. fitness = sum(square(axisDistance)) + square(offset) (verified
 * via javap), so a positive offset cannot blend either — it loses every tie.
 *
 * Mechanism: getNoiseBiome delegates to the full multi-noise source; when
 * the winner is a THINNED biome (plain TUNG-scheme or ORANGE-scheme
 * definition via ParameterizedBiome metadata), a seeded hash of the
 * 1024-block cell keeps it with probability KEEP_RATIO, otherwise the
 * position is re-resolved against a VANILLA-ONLY parameter list — so the
 * vacated terrain becomes true vanilla, not a neighboring mod biome. Cell
 * granularity keeps the result spatially coherent (whole biome patches are
 * kept or dropped, not confetti).
 *
 * Lifecycle: installed by replacing ChunkGenerator.biomeSource (f_62137_) on
 * LevelEvent.Load — the TerrainNoiseInjector surgery point. Because saving
 * re-serializes the LIVE chunk generator into level.dat (first attempt
 * without a codec broke the shutdown save with a ClassCastException in
 * MultiNoiseBiomeSource.CODEC), the filter is a REGISTERED biome source type
 * ("bicbiomecraft:prevalence_filter", codec = its delegate) — saves encode
 * cleanly, and worlds saved with the filter decode it directly (it then
 * self-initializes seed + vanilla list on the next LevelEvent.Load).
 */
public final class BiomePrevalenceFilter extends BiomeSource {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");

    public static final Codec<BiomePrevalenceFilter> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            BiomeSource.CODEC.fieldOf("delegate").forGetter(f -> f.delegate)
        ).apply(instance, BiomePrevalenceFilter::new));

    /** Fraction of plain-TUNG/ORANGE biome cells kept (USER: cut by ~65%). */
    private static final double KEEP_RATIO = 0.35;

    /** Cell size for the keep/cull decision: 256 quarts = 1024 blocks. */
    private static final int CELL_SHIFT_QUARTS = 8;

    private final BiomeSource delegate;
    /** Set on LevelEvent.Load (not known at codec-decode time). */
    private volatile MultiNoiseBiomeSource vanillaOnly;
    private volatile long worldSeed;

    private BiomePrevalenceFilter(BiomeSource delegate) {
        this.delegate = delegate;
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return delegate.possibleBiomes().stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        Holder<Biome> chosen = delegate.getNoiseBiome(qx, qy, qz, sampler);
        MultiNoiseBiomeSource fallback = this.vanillaOnly;
        if (fallback != null && isThinned(chosen) && !cellKept(qx, qz)) {
            return fallback.getNoiseBiome(qx, qy, qz, sampler);
        }
        return chosen;
    }

    /** Plain TUNG-scheme and ORANGE-scheme definitions are thinned. */
    private static boolean isThinned(Holder<Biome> biome) {
        Optional<ResourceKey<Biome>> keyOpt = biome.unwrapKey();
        if (keyOpt.isEmpty()) return false;
        ParameterizedBiome pb = ParameterizedBiome.getByKey(keyOpt.get());
        if (pb == null) return false;
        ColorScheme scheme = pb.getDefinition().colorScheme();
        return scheme == ColorScheme.TUNG || scheme == ColorScheme.ORANGE;
    }

    /** Deterministic seeded keep/cull decision per 1024-block cell. */
    private boolean cellKept(int qx, int qz) {
        long cellX = qx >> CELL_SHIFT_QUARTS;
        long cellZ = qz >> CELL_SHIFT_QUARTS;
        long h = worldSeed ^ (cellX * 6364136223846793005L) ^ (cellZ * 1442695040888963407L);
        h = h * 6364136223846793005L + 1442695040888963407L;
        h ^= (h >>> 32);
        return Math.floorMod(h, 10000) < (int) (KEEP_RATIO * 10000);
    }

    /** Builds the vanilla-only fallback list from the delegate's parameters. */
    private void initialize(long seed) throws Exception {
        this.worldSeed = seed;
        if (this.vanillaOnly != null) return;
        if (!(delegate instanceof MultiNoiseBiomeSource)) {
            LOGGER.warn("[prevalence] delegate is {} (not MultiNoiseBiomeSource); filter inactive (passthrough)",
                delegate.getClass().getSimpleName());
            return;
        }
        // private Climate.ParameterList<Holder<Biome>> parameters() — resolves
        // the direct-vs-preset Either (SRG m_274409_).
        Method parametersMethod = ObfuscationReflectionHelper.findMethod(
            MultiNoiseBiomeSource.class, "m_274409_");
        @SuppressWarnings("unchecked")
        Climate.ParameterList<Holder<Biome>> all =
            (Climate.ParameterList<Holder<Biome>>) parametersMethod.invoke(delegate);

        List<Pair<Climate.ParameterPoint, Holder<Biome>>> vanillaEntries = new ArrayList<>();
        for (Pair<Climate.ParameterPoint, Holder<Biome>> entry : all.values()) {
            boolean ours = entry.getSecond().unwrapKey()
                .map(k -> k.location().getNamespace().equals(BicBiomeCraft.MODID))
                .orElse(false);
            if (!ours) vanillaEntries.add(entry);
        }
        int removed = all.values().size() - vanillaEntries.size();
        this.vanillaOnly = MultiNoiseBiomeSource.createFromList(new Climate.ParameterList<>(vanillaEntries));
        LOGGER.info("[prevalence] BiomePrevalenceFilter active: plain TUNG/ORANGE biome cells kept at {}%"
            + " (1024-block cells); vanilla-only fallback list has {} entries ({} mod entries excluded).",
            (int) (KEEP_RATIO * 100), vanillaEntries.size(), removed);
    }

    // ------------------------------------------------------------------
    // Installation (LevelEvent.Load, overworld only)
    // ------------------------------------------------------------------

    public static void onWorldLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel)) return;
        ServerLevel level = (ServerLevel) event.getLevel();
        if (level.dimension() != Level.OVERWORLD) return;

        try {
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            BiomeSource source = generator.getBiomeSource();
            if (source instanceof BiomePrevalenceFilter) {
                // Decoded straight from level.dat — just finish initialization.
                ((BiomePrevalenceFilter) source).initialize(level.getSeed());
                return;
            }
            if (!(source instanceof MultiNoiseBiomeSource)) {
                LOGGER.info("[prevalence] biome source is {} (not MultiNoiseBiomeSource), skipping filter",
                    source.getClass().getSimpleName());
                return;
            }

            BiomePrevalenceFilter filter = new BiomePrevalenceFilter(source);
            filter.initialize(level.getSeed());

            // protected final BiomeSource biomeSource (SRG f_62137_)
            Field biomeSourceField = ObfuscationReflectionHelper.findField(ChunkGenerator.class, "f_62137_");
            biomeSourceField.set(generator, filter);
        } catch (Throwable t) {
            LOGGER.error("[prevalence] Failed to install BiomePrevalenceFilter", t);
        }
    }
}
