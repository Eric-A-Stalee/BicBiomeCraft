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

import com.bicbiomecraft.biomefix.SimplexNoise2D;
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

    private static final double NOISE_SCALE = 2500.0;
    private static final double TRANSITION_WIDTH = 0.15;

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

    /**
     * Registered biome ids reserved cells resolve to. WASTELAND and DEATH
     * register two terrain variants each (surface + hills); both are listed
     * so the reservation rotates them — without this the hills variants
     * could never occur anywhere (wland is climate-shadowed by savanna
     * everywhere; death's natural climate box is near-zero-measure in the
     * real noise field).
     */
    private static final String[] RESERVED_BIOME_IDS = {
        "tung_wland_surface", "tung_wland_hills_moderate",
        "tung_pillar_surface", "tung_triangle_surface",
        "tung_death_surface", "tung_death_hills_dramatic"
    };

    /**
     * Generation weights, same order as RESERVED_BIOME_IDS. Each
     * archetype's weight is split evenly across its registered variants at a
     * x2 integer scale so the ARCHETYPE proportions stay 10:7:7:4
     * (wland 10+10, pillar 14, triangle 14, death 4+4 — total 56).
     * Geometric bumped from V7.0's 2→7, death 1→4 for visibility (user tuning 2026-06-13).
     */
    private static final int[] RESERVED_WEIGHTS = {
        com.bicbiomecraft.data.BiomeType.WASTELAND.generationWeight(),
        com.bicbiomecraft.data.BiomeType.WASTELAND.generationWeight(),
        2 * com.bicbiomecraft.data.BiomeType.GEOMETRIC_PILLAR.generationWeight(),
        2 * com.bicbiomecraft.data.BiomeType.GEOMETRIC_TRIANGLE.generationWeight(),
        com.bicbiomecraft.data.BiomeType.DEATH.generationWeight(),
        com.bicbiomecraft.data.BiomeType.DEATH.generationWeight()
    };

    // ------------------------------------------------------------------
    // Variant rotation: de-duplication fix for the pairs whose climate
    // boxes must NOT be touched.
    //
    // BBC_BIOMEDIAG found seven variant pairs declaring IDENTICAL
    // ParameterPoints (a no-isHills-branch bug in BiomeInjectionHook's
    // 1.18.2-era mapping) — equal fitness everywhere, so the RTree tie-break
    // permanently silences one member of each pair. For boxes inside the
    // crowded moderate-erosion / coastal bands, fixing the points themselves
    // (disjoint weirdness partition) was MEASURED to reshuffle UNRELATED
    // biomes by whole percentage points, because the rebuilt RTree resolves
    // exact-fitness-0 ties by structure, not by distance (swinter_hills
    // 2.59->4.55%, gswamp_hills 1.08->3.29%, sforest_hills 3.22->0.23%,
    // fisland pair total 0.10->0.04% lost to vanilla).
    //
    // So those pairs are fixed HERE instead: the climate list stays
    // bit-for-bit identical (zero RTree impact, the tuned distribution is
    // untouchable by construction), and after the delegate resolves a biome,
    // a seeded per-1024-block-cell hash swaps VARIANT_SPLIT of the winning
    // twin's cells to its silenced sibling. The pair's combined share is
    // exactly the winner's old share; the split is exactly the configured
    // ratio. 50/50 follows the V7.0 weight provenance (FOREST=3 vs MEADOW=3
    // are equal; surface-vs-hills tiers of one biome had no distinct V7.0
    // weights). TUNE HERE: VARIANT_SPLIT.
    // ------------------------------------------------------------------

    /** winner id -> silenced sibling id (both bicbiomecraft paths). */
    private static final String[][] VARIANT_ROTATION = {
        { "tung_ghills_surface", "tung_ghills_hills_moderate" },     // HILLS: base/hills duplicate
        { "tung_sforest_hills_moderate", "tung_meadow_hills_moderate" }, // FOREST-hills == MEADOW-hills
        { "tung_fisland_island", "tung_fisland_hills_gentle" },      // ISLAND: base/hills duplicate
    };

    /** Fraction of the winning twin's cells handed to its silenced sibling. */
    private static final double VARIANT_SPLIT = 0.5;

    // ------------------------------------------------------------------
    // Shadow rotation: de-shadowing fix for CONTAINMENT-shadowed entries.
    //
    // Third distinct loss mechanism found by BBC_BIOMEDIAG (after the
    // climate-gated archetypes and the exact-duplicate pairs): five entries
    // declare boxes that are strict SUBSETS of a DIFFERENT biome's box, so
    // the containing box ties at fitness 0 everywhere inside them and the
    // RTree order silences the subset on every seed (0/243 probes, 0 census
    // samples): mega_jungle_surface inside jungle_surface;
    // mega_jungle_hills AND rainforest_hills inside jungle_hills;
    // sall_trees_hills inside gswamp_hills (its W>=0.2 part);
    // dmountain_surface inside savanna_hills (its hot-dry corner).
    //
    // Same cure as the duplicate pairs — never touch the climate list
    // (measured RTree fragility) — but containment needs one extra step:
    // unlike a duplicate twin, the WINNER also wins legitimately OUTSIDE
    // the shadowed sub-box, where the shadowed biome has no claim. So when
    // the delegate picks a registered winner, the actual climate target is
    // sampled and each shadowed entry becomes a candidate ONLY where its
    // declared box CONTAINS the target — exactly where the fitness tie is
    // mathematically real. Among the tied candidates (winner + containing
    // shadowed entries) a seeded per-1024-block-cell pick proportional to
    // the archetypes' V7.0 generationWeights decides. Outside the shadowed
    // boxes nothing changes, no third biome can be affected by
    // construction, and the group's combined share is exactly the winner's
    // old share.
    //
    // The depth axis is ignored in the containment test: every injected
    // entry declares depth=point(0) and offset=0, so depth contributes the
    // same penalty to winner and shadowed alike and cancels out of the
    // tie. T/H/C/E/W noise is also y-independent, which makes the test
    // constant per column (no biome flicker down the column).
    //
    // Deliberate residual: rainforest_surface also shadows part of
    // mega_jungle_surface's box (rainforest's surface box is itself a
    // subset of mega's). rainforest_surface is NOT registered as a winner
    // here — with V7.0 weights 2 vs 4 it would hand 2/3 of its healthy
    // 0.22% share to mega. mega_jungle gets its presence from the
    // jungle_surface-won regions instead.
    // ------------------------------------------------------------------

    /**
     * Shadow groups: winner path first, then the entries it shadows.
     * Weights are the V7.0 BiomeType.generationWeights (data provenance),
     * resolved positionally from SHADOW_WEIGHTS below.
     */
    private static final String[][] SHADOW_ROTATION = {
        { "tung_jungle_surface",         "tung_mega_jungle_surface" },
        { "tung_jungle_hills_jungle",    "tung_mega_jungle_hills_jungle", "tung_rainforest_hills_jungle" },
        { "tung_gswamp_hills_gentle",    "sall_trees_hills_jungle" },
        { "tung_savanna_hills_moderate", "tung_dmountain_surface" },
    };

    /** V7.0 generationWeight for each SHADOW_ROTATION row, same positions. */
    private static final int[][] SHADOW_WEIGHTS = {
        { com.bicbiomecraft.data.BiomeType.JUNGLE.generationWeight(),
          com.bicbiomecraft.data.BiomeType.MEGA_JUNGLE.generationWeight() },
        { com.bicbiomecraft.data.BiomeType.JUNGLE.generationWeight(),
          com.bicbiomecraft.data.BiomeType.MEGA_JUNGLE.generationWeight(),
          com.bicbiomecraft.data.BiomeType.RAINFOREST.generationWeight() },
        { com.bicbiomecraft.data.BiomeType.SWAMP.generationWeight(),
          com.bicbiomecraft.data.BiomeType.ALL_TREES.generationWeight() },
        { com.bicbiomecraft.data.BiomeType.SAVANNA.generationWeight(),
          com.bicbiomecraft.data.BiomeType.DESERT_MOUNTAIN.generationWeight() },
    };

    /** Resolved shadow group; index 0 = winner (its point is not needed). */
    private static final class ShadowGroup {
        final Holder<Biome>[] holders;
        final Climate.ParameterPoint[] points;
        final int[] weights;
        ShadowGroup(Holder<Biome>[] holders, Climate.ParameterPoint[] points, int[] weights) {
            this.holders = holders;
            this.points = points;
            this.weights = weights;
        }
    }

    private final BiomeSource delegate;
    /** Set on LevelEvent.Load (not known at codec-decode time). */
    private volatile MultiNoiseBiomeSource vanillaOnly;
    /** Reserved-archetype holders, same order as RESERVED_BIOME_IDS; null until initialized. */
    private volatile Holder<Biome>[] reservedBiomes;
    /** Rotation winner key -> sibling holder; null until initialized. */
    private volatile java.util.Map<ResourceKey<Biome>, Holder<Biome>> rotationSiblings;
    /** Shadow winner key -> resolved group; null until initialized. */
    private volatile java.util.Map<ResourceKey<Biome>, ShadowGroup> shadowGroups;
    private volatile long worldSeed;
    private volatile SimplexNoise2D noiseThin;
    private volatile SimplexNoise2D noiseRotate;
    private volatile SimplexNoise2D noiseShadow;
    private volatile SimplexNoise2D noiseReserve;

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
        // Variant rotation (duplicate-point fix): if the SURVIVING pick is a
        // twin that permanently shadows its sibling, hand half its cells to
        // the sibling. Runs after thinning so culled cells are not
        // resurrected; only ever swaps a biome for its own sibling variant,
        // so no other biome's share can move.
        java.util.Map<ResourceKey<Biome>, Holder<Biome>> rotation = this.rotationSiblings;
        if (rotation != null) {
            Optional<ResourceKey<Biome>> keyOpt = chosen.unwrapKey();
            if (keyOpt.isPresent()) {
                Holder<Biome> sibling = rotation.get(keyOpt.get());
                if (sibling != null && rotateToSibling(qx, qz)) {
                    chosen = sibling;
                }
            }
        }
        // Shadow rotation (containment fix): if the surviving pick is a
        // winner whose box fully contains other entries' boxes, sample the
        // real climate target and split the cells where the tie is real
        // among the tied candidates (V7.0-weight proportional).
        java.util.Map<ResourceKey<Biome>, ShadowGroup> shadows = this.shadowGroups;
        if (shadows != null) {
            Optional<ResourceKey<Biome>> keyOpt = chosen.unwrapKey();
            if (keyOpt.isPresent()) {
                ShadowGroup group = shadows.get(keyOpt.get());
                if (group != null) {
                    Holder<Biome> shadowPick = pickFromShadowGroup(group, qx, qy, qz, sampler);
                    if (shadowPick != null) chosen = shadowPick;
                }
            }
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

    private boolean rotateToSibling(int qx, int qz) {
        double blockX = qx * 4.0;
        double blockZ = qz * 4.0;
        double n = noiseRotate.sample(blockX / NOISE_SCALE, blockZ / NOISE_SCALE);
        double unit = (n + 1.0) * 0.5 + positionJitter(worldSeed, qx, qz, 0x61C8864680B583EBL);
        return unit < VARIANT_SPLIT;
    }

    /**
     * Weighted per-cell pick among the winner and the shadowed entries whose
     * box contains the sampled climate target. Returns null when the winner
     * keeps the position (no contained candidate, or the pick landed on the
     * winner's own weight slice).
     */
    private Holder<Biome> pickFromShadowGroup(ShadowGroup group, int qx, int qy, int qz, Climate.Sampler sampler) {
        Climate.TargetPoint target = sampler.sample(qx, qy, qz);
        // Collect tied candidates: winner (index 0) always; shadowed entries
        // only where their declared box contains the target on the five
        // y-independent axes (see the SHADOW_ROTATION comment for why depth
        // is excluded).
        int candidateMask = 1;
        int totalWeight = group.weights[0];
        for (int i = 1; i < group.points.length; i++) {
            if (boxContains(group.points[i], target)) {
                candidateMask |= (1 << i);
                totalWeight += group.weights[i];
            }
        }
        if (candidateMask == 1) return null; // no tie here — winner keeps it
        double u = cellUnit(qx, qz) * totalWeight;
        double cumulative = 0;
        for (int i = 0; i < group.points.length; i++) {
            if ((candidateMask & (1 << i)) == 0) continue;
            cumulative += group.weights[i];
            if (u < cumulative) {
                return i == 0 ? null : group.holders[i];
            }
        }
        return null;
    }

    /** Containment on the five y-independent climate axes (depth excluded). */
    private static boolean boxContains(Climate.ParameterPoint p, Climate.TargetPoint t) {
        return within(p.temperature(), t.temperature())
            && within(p.humidity(), t.humidity())
            && within(p.continentalness(), t.continentalness())
            && within(p.erosion(), t.erosion())
            && within(p.weirdness(), t.weirdness());
    }

    private static boolean within(Climate.Parameter par, long v) {
        return v >= par.min() && v <= par.max();
    }

    private double cellUnit(int qx, int qz) {
        double blockX = qx * 4.0;
        double blockZ = qz * 4.0;
        double n = noiseShadow.sample(blockX / NOISE_SCALE, blockZ / NOISE_SCALE);
        return Math.max(0.0, Math.min(1.0, (n + 1.0) * 0.5));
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

    private int reservedIndex(int qx, int qz) {
        double blockX = qx * 4.0;
        double blockZ = qz * 4.0;
        double n = noiseReserve.sample(blockX / NOISE_SCALE, blockZ / NOISE_SCALE);
        double r = Math.max(0.0, Math.min(1.0,
                (n + 1.0) * 0.5 + positionJitter(worldSeed, qx, qz, 0xAF251AF3B0F025B5L)));
        if (r >= RESERVE_RATIO) return -1;
        double u = r / RESERVE_RATIO;
        int totalWeight = 0;
        for (int w : RESERVED_WEIGHTS) totalWeight += w;
        double cumulative = 0;
        for (int i = 0; i < RESERVED_WEIGHTS.length; i++) {
            cumulative += (double) RESERVED_WEIGHTS[i] / totalWeight;
            if (u < cumulative) return i;
        }
        return RESERVED_WEIGHTS.length - 1;
    }

    private static double positionJitter(long seed, int qx, int qz, long salt) {
        long h = (seed ^ salt) ^ ((long) qx * 0x6C62272E07BB0142L) ^ ((long) qz * 0x517CC1B727220A95L);
        h = h * 6364136223846793005L + 1442695040888963407L;
        h ^= (h >>> 32);
        return ((h & 0xFFFFL) / (double) 0xFFFFL - 0.5) * TRANSITION_WIDTH;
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

    private boolean cellKept(int qx, int qz) {
        double blockX = qx * 4.0;
        double blockZ = qz * 4.0;
        double n = noiseThin.sample(blockX / NOISE_SCALE, blockZ / NOISE_SCALE);
        double unit = (n + 1.0) * 0.5 + positionJitter(worldSeed, qx, qz, 0xD1342543DE82EF95L);
        return unit < KEEP_RATIO;
    }

    /** Builds the vanilla-only fallback list from the delegate's parameters. */
    private void initialize(long seed) throws Exception {
        this.worldSeed = seed;
        this.noiseThin = new SimplexNoise2D(seed);
        this.noiseRotate = new SimplexNoise2D(seed ^ 0x9E3779B97F4A7C15L);
        this.noiseShadow = new SimplexNoise2D(seed ^ 0x6C62272E07BB0142L);
        this.noiseReserve = new SimplexNoise2D(seed ^ 0x517CC1B727220A95L);
        if (this.reservedBiomes == null) {
            resolveReservedBiomes();
        }
        if (this.rotationSiblings == null) {
            resolveRotationSiblings();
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

        if (this.shadowGroups == null) {
            resolveShadowGroups(all);
        }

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
            + " (noise scale {} blocks); vanilla-only fallback list has {} entries ({} mod entries excluded).",
            (int) (KEEP_RATIO * 100), (int) NOISE_SCALE, vanillaEntries.size(), removed);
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
                + " wland/pillar/triangle/death incl. terrain variants (weights {}).",
                RESERVE_RATIO * 100, java.util.Arrays.toString(RESERVED_WEIGHTS));
        } else {
            LOGGER.warn("[prevalence] reserved-cell assignment disabled: only {}/{} reserved biomes"
                + " resolved from the delegate biome set.", found, RESERVED_BIOME_IDS.length);
        }
    }

    /**
     * Resolves the shadow groups against the LIVE parameter list: holders by
     * key path, ParameterPoints straight from the injected entries (ground
     * truth — the same boxes the RTree was built from).
     */
    @SuppressWarnings("unchecked")
    private void resolveShadowGroups(Climate.ParameterList<Holder<Biome>> all) {
        java.util.Map<String, Pair<Climate.ParameterPoint, Holder<Biome>>> ourEntries = new java.util.HashMap<>();
        for (Pair<Climate.ParameterPoint, Holder<Biome>> entry : all.values()) {
            entry.getSecond().unwrapKey().ifPresent(k -> {
                if (BicBiomeCraft.MODID.equals(k.location().getNamespace())) {
                    ourEntries.put(k.location().getPath(), entry);
                }
            });
        }
        java.util.Map<ResourceKey<Biome>, ShadowGroup> map = new java.util.HashMap<>();
        for (int g = 0; g < SHADOW_ROTATION.length; g++) {
            String[] paths = SHADOW_ROTATION[g];
            Holder<Biome>[] holders = new Holder[paths.length];
            Climate.ParameterPoint[] points = new Climate.ParameterPoint[paths.length];
            boolean complete = true;
            for (int i = 0; i < paths.length; i++) {
                Pair<Climate.ParameterPoint, Holder<Biome>> entry = ourEntries.get(paths[i]);
                if (entry == null) {
                    LOGGER.warn("[prevalence] shadow group member {} not found in parameter list; group {} skipped",
                        paths[i], paths[0]);
                    complete = false;
                    break;
                }
                holders[i] = entry.getSecond();
                points[i] = entry.getFirst();
            }
            if (complete && holders[0].unwrapKey().isPresent()) {
                map.put(holders[0].unwrapKey().get(),
                    new ShadowGroup(holders, points, SHADOW_WEIGHTS[g]));
            }
        }
        if (!map.isEmpty()) {
            this.shadowGroups = map;
            LOGGER.info("[prevalence] shadow rotation active: {} containment groups split by V7.0"
                + " weights inside the shadowed boxes (climate list untouched).", map.size());
        }
    }

    /** Resolves the winner->sibling rotation map from the delegate's biome set. */
    private void resolveRotationSiblings() {
        java.util.Map<String, Holder<Biome>> byPath = new java.util.HashMap<>();
        for (Holder<Biome> holder : delegate.possibleBiomes()) {
            holder.unwrapKey().ifPresent(k -> {
                if (BicBiomeCraft.MODID.equals(k.location().getNamespace())) {
                    byPath.put(k.location().getPath(), holder);
                }
            });
        }
        java.util.Map<ResourceKey<Biome>, Holder<Biome>> map = new java.util.HashMap<>();
        for (String[] pair : VARIANT_ROTATION) {
            Holder<Biome> winner = byPath.get(pair[0]);
            Holder<Biome> sibling = byPath.get(pair[1]);
            if (winner != null && sibling != null && winner.unwrapKey().isPresent()) {
                map.put(winner.unwrapKey().get(), sibling);
            } else {
                LOGGER.warn("[prevalence] variant rotation pair {} -> {} not resolved; skipping",
                    pair[0], pair[1]);
            }
        }
        if (!map.isEmpty()) {
            this.rotationSiblings = map;
            LOGGER.info("[prevalence] variant rotation active: {} duplicate-point pairs split"
                + " {}/{} per 1024-block cell (climate list untouched).",
                map.size(), (int) ((1 - VARIANT_SPLIT) * 100), (int) (VARIANT_SPLIT * 100));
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
