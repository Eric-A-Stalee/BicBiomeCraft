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
 * Task #40 (inverse direction): the same filter also RESERVES a small
 * fraction of cells (RESERVE_RATIO) for the four archetypes whose climate
 * points can never win — DEATH / WASTELAND / GEOMETRIC_PILLAR /
 * GEOMETRIC_TRIANGLE (see the diagnosis block at the constants). In a
 * reserved cell a vanilla LAND pick is replaced by one of those biomes
 * (V7.0 generation-weight proportional); bicbiomecraft picks and
 * ocean/river/beach/cave picks are never replaced.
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

    // ------------------------------------------------------------------
    // Task #40: reserved rare cells for the climate-gated archetypes.
    //
    // Diagnosis (BBC_BIOMEDIAG, census baseline 0,0,±12800,step64):
    //   - tung_pillar_surface / tung_triangle_surface declare IDENTICAL
    //     ParameterPoints (only one could ever win anywhere) and BOTH lose
    //     all 243 interior probes of their box to our own
    //     tung_tmountain_hills_dramatic, whose box fully contains theirs and
    //     wins the exact-fitness-0 tie (RTree build-order artifact).
    //   - tung_wland_surface loses all 243 probes to our own
    //     tung_savanna_surface (containing box, earlier tie order;
    //     minecraft:desert also ties at 0).
    //   - tung_death_surface WINS its whole box (243/243 probes) but the box
    //     (T>=0.55, H<=-0.35, E>=0.45, W<=-0.4) is a near-zero-measure region
    //     of the actual noise field: 9 / 160801 census samples = 0.01%.
    //   Climate-point adjustment cannot fix this without displacing the
    //   tmountain/savanna boxes (forbidden — would disturb the other 32
    //   biomes' shares) and ties flip all-or-nothing (measured, fbdfe5b).
    //
    // Mechanism (inverse of thinning): a seeded hash reserves RESERVE_RATIO
    // of the 1024-block cells; in a reserved cell, a VANILLA land pick is
    // replaced by one of the four archetype biomes (weighted by their V7.0
    // BiomeType.generationWeight provenance: WASTELAND 10, PILLAR 2,
    // TRIANGLE 2, DEATH 1). Ocean/river/beach/cave picks and ALL bicbiomecraft
    // picks are never replaced, so the other 32 mod biomes' shares are
    // mathematically untouched.
    //
    // Target share: in V7.0 these four were 15/75 = 20% of the mod rotation
    // weight (~4% of the world at the mod's current 21% share) — but per the
    // current playtest direction (less mod-biome dominance) the combined
    // SURFACED target is ~1-1.5% of the world. Only ~1/3 of samples are
    // replaceable vanilla land (census-measured; the rest is ocean/river/
    // beach/our biomes), so the cell ratio is set ~3x the surfaced target:
    // RESERVE_RATIO=0.04 → measured ~1.3% combined. TUNE HERE.
    // ------------------------------------------------------------------

    /** Fraction of 1024-block cells reserved for the gated archetypes (task #40). */
    private static final double RESERVE_RATIO = 0.04;

    /** Registered biome ids reserved cells resolve to (surface variants). */
    private static final String[] RESERVED_BIOME_IDS = {
        "tung_wland_surface", "tung_pillar_surface", "tung_triangle_surface", "tung_death_surface"
    };

    /** V7.0 generation weights of the reserved archetypes (same order as ids). */
    private static final int[] RESERVED_WEIGHTS = {
        com.bicbiomecraft.data.BiomeType.WASTELAND.generationWeight(),
        com.bicbiomecraft.data.BiomeType.GEOMETRIC_PILLAR.generationWeight(),
        com.bicbiomecraft.data.BiomeType.GEOMETRIC_TRIANGLE.generationWeight(),
        com.bicbiomecraft.data.BiomeType.DEATH.generationWeight()
    };

    private final BiomeSource delegate;
    /** Set on LevelEvent.Load (not known at codec-decode time). */
    private volatile MultiNoiseBiomeSource vanillaOnly;
    /** Reserved-archetype holders, same order as RESERVED_BIOME_IDS; null until initialized. */
    private volatile Holder<Biome>[] reservedBiomes;
    private volatile long worldSeed;

    private BiomePrevalenceFilter(BiomeSource delegate) {
        this.delegate = delegate;
    }

    /** The wrapped full multi-noise source (for DebugWorldGenDriver diagnosis). */
    BiomeSource delegateSource() {
        return delegate;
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
            chosen = fallback.getNoiseBiome(qx, qy, qz, sampler);
        }
        // Task #40: reserved rare cells override replaceable VANILLA land
        // picks with one of the gated archetypes (never bicbiomecraft picks,
        // never ocean/river/beach/cave — keeps coasts, cave layers and the
        // other 32 mod biomes' shares intact).
        Holder<Biome>[] reserved = this.reservedBiomes;
        if (reserved != null && isReplaceableVanilla(chosen)) {
            int idx = reservedIndex(qx, qz);
            if (idx >= 0) return reserved[idx];
        }
        return chosen;
    }

    /** Vanilla land biomes only; oceans/rivers/beaches/caves stay as-is. */
    private static boolean isReplaceableVanilla(Holder<Biome> biome) {
        Optional<ResourceKey<Biome>> keyOpt = biome.unwrapKey();
        if (keyOpt.isEmpty()) return false;
        if (!"minecraft".equals(keyOpt.get().location().getNamespace())) return false;
        String path = keyOpt.get().location().getPath();
        return !path.contains("ocean") && !path.contains("river") && !path.contains("beach")
            && !path.contains("shore") && !path.contains("deep_dark") && !path.contains("lush_caves")
            && !path.contains("dripstone_caves") && !path.contains("mushroom");
    }

    /**
     * Deterministic seeded reservation per 1024-block cell: returns the index
     * into RESERVED_BIOME_IDS for reserved cells (weighted pick), or -1.
     * Different hash constants than cellKept() so the two decisions are
     * uncorrelated.
     */
    private int reservedIndex(int qx, int qz) {
        long cellX = qx >> CELL_SHIFT_QUARTS;
        long cellZ = qz >> CELL_SHIFT_QUARTS;
        long h = (worldSeed + 0x9E3779B97F4A7C15L) ^ (cellX * 2862933555777941757L) ^ (cellZ * 3202034522624059733L);
        h = h * 2862933555777941757L + 3037000493L;
        h ^= (h >>> 32);
        double r = Math.floorMod(h, 1_000_000) / 1_000_000.0;
        if (r >= RESERVE_RATIO) return -1;
        double u = r / RESERVE_RATIO; // uniform in [0,1) within reserved cells
        int totalWeight = 0;
        for (int w : RESERVED_WEIGHTS) totalWeight += w;
        double cumulative = 0;
        for (int i = 0; i < RESERVED_WEIGHTS.length; i++) {
            cumulative += (double) RESERVED_WEIGHTS[i] / totalWeight;
            if (u < cumulative) return i;
        }
        return RESERVED_WEIGHTS.length - 1;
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
        if (this.reservedBiomes == null) {
            resolveReservedBiomes();
        }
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

    /** Resolves the reserved-archetype holders from the delegate's biome set (task #40). */
    @SuppressWarnings("unchecked")
    private void resolveReservedBiomes() {
        Holder<Biome>[] resolved = new Holder[RESERVED_BIOME_IDS.length];
        int found = 0;
        for (Holder<Biome> holder : delegate.possibleBiomes()) {
            Optional<ResourceKey<Biome>> keyOpt = holder.unwrapKey();
            if (keyOpt.isEmpty()) continue;
            if (!BicBiomeCraft.MODID.equals(keyOpt.get().location().getNamespace())) continue;
            String path = keyOpt.get().location().getPath();
            for (int i = 0; i < RESERVED_BIOME_IDS.length; i++) {
                if (resolved[i] == null && RESERVED_BIOME_IDS[i].equals(path)) {
                    resolved[i] = holder;
                    found++;
                }
            }
        }
        if (found == RESERVED_BIOME_IDS.length) {
            this.reservedBiomes = resolved;
            LOGGER.info("[prevalence] reserved rare cells active: {}% of 1024-block cells assigned to"
                + " wland/pillar/triangle/death (V7.0 weights {}:{}:{}:{}).",
                RESERVE_RATIO * 100, RESERVED_WEIGHTS[0], RESERVED_WEIGHTS[1],
                RESERVED_WEIGHTS[2], RESERVED_WEIGHTS[3]);
        } else {
            LOGGER.warn("[prevalence] reserved-cell assignment disabled: only {}/{} reserved biomes"
                + " resolved from the delegate biome set.", found, RESERVED_BIOME_IDS.length);
        }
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
