package com.bicbiomecraft.impl;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Headless worldgen verification driver, gated behind the BBC_FORCEGEN
 * environment variable (inert in normal play).
 *
 * Why: the dev harness runs the dedicated server through Gradle without a
 * console TTY, so `locate biome` / `forceload` commands cannot be fed via
 * stdin, and an already-generated world never re-runs worldgen features. This
 * driver makes worldgen verification self-contained:
 *
 *   BBC_FORCEGEN="x,z,radiusChunks[;x,z,radiusChunks...]" runServer
 *
 * On ServerStartedEvent, for each ';'-separated area spec it finds the closest
 * bicbiomecraft biome to block (x, z) (same search the /locate biome command
 * uses), synchronously generates a (2r+1)^2 chunk square around it —
 * exercising ZoneSurfaceFeature / ZoneDecorationFeature / tree generation on
 * guaranteed-fresh chunks — then stops the server cleanly. Multiple distant
 * areas land in different ~2000-block zone Voronoi cells, so several zone
 * types get exercised in one boot. Evidence lands in debug.log
 * ([zone_surface] / [trees] counters).
 */
public final class DebugWorldGenDriver {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");

    private DebugWorldGenDriver() {}

    public static void onServerStarted(ServerStartedEvent event) {
        String spec = System.getenv("BBC_FORCEGEN");
        String censusSpec = System.getenv("BBC_BIOMECENSUS");
        String diagSpec = System.getenv("BBC_BIOMEDIAG");
        String tallySpec = System.getenv("BBC_ZONETALLY");
        boolean haveForcegen = spec != null && !spec.isEmpty();
        boolean haveCensus = censusSpec != null && !censusSpec.isEmpty();
        boolean haveDiag = diagSpec != null && !diagSpec.isEmpty();
        boolean haveTally = tallySpec != null && !tallySpec.isEmpty();
        if (!haveForcegen && !haveCensus && !haveDiag && !haveTally) return;

        ServerLevel level = event.getServer().overworld();
        if (haveDiag) {
            runClimateDiag(level);
        }
        if (haveCensus) {
            for (String areaSpec : censusSpec.split(";")) {
                runCensus(level, areaSpec.trim());
            }
        }
        java.util.Set<Long> previousKeys = haveTally
            ? new java.util.HashSet<>(getStoredKeys()) : null;
        if (haveForcegen) {
            int areaIdx = 0;
            for (String areaSpec : spec.split(";")) {
                areaIdx++;
                generateArea(level, areaSpec.trim());
                if (haveTally) {
                    runAreaTally(areaIdx, areaSpec.trim(), previousKeys);
                    previousKeys = new java.util.HashSet<>(getStoredKeys());
                }
            }
        }
        if (haveTally) {
            LOGGER.info("[zonetally] === GLOBAL TOTALS ===");
            runZoneTally();
        }
        LOGGER.info("[forcegen] all areas done — stopping server");
        event.getServer().halt(false);
    }

    private static java.util.Set<Long> getStoredKeys() {
        ZoneStorage storage = ZoneStorage.getServerInstance();
        if (storage == null) return java.util.Collections.emptySet();
        return storage.snapshotZones().keySet();
    }

    private static void runAreaTally(int areaIdx, String areaSpec, java.util.Set<Long> previousKeys) {
        ZoneStorage storage = ZoneStorage.getServerInstance();
        if (storage == null) return;
        java.util.Map<Long, com.bicbiomecraft.data.ZoneType> snap = storage.snapshotZones();
        java.util.Map<Long, com.bicbiomecraft.data.BiomeType> archSnap = storage.snapshotArchetypes();
        java.util.Map<String, java.util.Map<com.bicbiomecraft.data.ZoneType, Integer>> byArch = new java.util.TreeMap<>();
        int newChunks = 0;
        for (java.util.Map.Entry<Long, com.bicbiomecraft.data.ZoneType> e : snap.entrySet()) {
            if (previousKeys != null && previousKeys.contains(e.getKey())) continue;
            newChunks++;
            com.bicbiomecraft.data.BiomeType arch = archSnap.get(e.getKey());
            byArch.computeIfAbsent(arch == null ? "-" : arch.name(),
                    k -> new java.util.EnumMap<>(com.bicbiomecraft.data.ZoneType.class))
                .merge(e.getValue(), 1, Integer::sum);
        }
        LOGGER.info("[zonetally] --- area {} '{}': {} new zone chunks ---", areaIdx, areaSpec, newChunks);
        for (java.util.Map.Entry<String, java.util.Map<com.bicbiomecraft.data.ZoneType, Integer>> a : byArch.entrySet()) {
            int archTotal = a.getValue().values().stream().mapToInt(Integer::intValue).sum();
            String dist = a.getValue().entrySet().stream()
                .sorted(java.util.Map.Entry.<com.bicbiomecraft.data.ZoneType, Integer>comparingByValue().reversed())
                .map(e -> e.getKey().name() + "=" + e.getValue())
                .reduce((x, y) -> x + ", " + y).orElse("-");
            LOGGER.info("[zonetally]   {} ({} chunks): {}", a.getKey(), archTotal, dist);
        }
    }

    /**
     * Realized sub-biome zone census, gated behind BBC_ZONETALLY=1. Dumps the
     * authoritative ZoneStorage assignments (fresh from this boot's
     * BBC_FORCEGEN generation AND, now that persistence works, entries loaded
     * from bicbiomecraft_zones.dat): per-ZoneType chunk counts at INFO, a
     * per-archetype breakdown at INFO (the stored archetype that bounds
     * neighbor consensus; "-" = legacy/null), and a per-chunk
     * "[zonetally] chunk x,z ZONE ARCHETYPE" line at DEBUG (debug.log) for
     * offline aggregation. Measures REALIZED zone frequencies (after
     * neighbor-consensus dynamics), as opposed to the DECLARED weights in
     * ZoneWeightTables. On its own (no BBC_FORCEGEN) it dumps whatever the
     * .dat held at boot — the persistence round-trip check.
     */
    private static void runZoneTally() {
        ZoneStorage storage = ZoneStorage.getServerInstance();
        if (storage == null) {
            LOGGER.warn("[zonetally] no ZoneStorage server instance — nothing to tally");
            return;
        }
        java.util.Map<Long, com.bicbiomecraft.data.ZoneType> snap = storage.snapshotZones();
        java.util.Map<Long, com.bicbiomecraft.data.BiomeType> archSnap = storage.snapshotArchetypes();
        java.util.Map<com.bicbiomecraft.data.ZoneType, Integer> counts =
            new java.util.EnumMap<>(com.bicbiomecraft.data.ZoneType.class);
        for (com.bicbiomecraft.data.ZoneType z : snap.values()) {
            counts.merge(z, 1, Integer::sum);
        }
        final int total = Math.max(1, snap.size());
        LOGGER.info("[zonetally] {} chunks have zone assignments", snap.size());
        counts.entrySet().stream()
            .sorted(java.util.Map.Entry.<com.bicbiomecraft.data.ZoneType, Integer>comparingByValue().reversed())
            .forEach(e -> LOGGER.info("[zonetally]   {} = {} ({}%)",
                e.getKey().name(), e.getValue(),
                String.format("%.2f", 100.0 * e.getValue() / total)));

        // Per-archetype realized distribution (archetype-bounded consensus
        // means each archetype's biome regions roll zones independently).
        java.util.Map<String, java.util.Map<com.bicbiomecraft.data.ZoneType, Integer>> byArch =
            new java.util.TreeMap<>();
        for (java.util.Map.Entry<Long, com.bicbiomecraft.data.ZoneType> e : snap.entrySet()) {
            com.bicbiomecraft.data.BiomeType arch = archSnap.get(e.getKey());
            byArch.computeIfAbsent(arch == null ? "-" : arch.name(),
                    k -> new java.util.EnumMap<>(com.bicbiomecraft.data.ZoneType.class))
                .merge(e.getValue(), 1, Integer::sum);
        }
        for (java.util.Map.Entry<String, java.util.Map<com.bicbiomecraft.data.ZoneType, Integer>> a : byArch.entrySet()) {
            int archTotal = a.getValue().values().stream().mapToInt(Integer::intValue).sum();
            String dist = a.getValue().entrySet().stream()
                .sorted(java.util.Map.Entry.<com.bicbiomecraft.data.ZoneType, Integer>comparingByValue().reversed())
                .map(e -> e.getKey().name() + "=" + e.getValue())
                .reduce((x, y) -> x + ", " + y).orElse("-");
            LOGGER.info("[zonetally] archetype {} ({} chunks): {}", a.getKey(), archTotal, dist);
        }

        for (java.util.Map.Entry<Long, com.bicbiomecraft.data.ZoneType> e : snap.entrySet()) {
            com.bicbiomecraft.data.BiomeType arch = archSnap.get(e.getKey());
            LOGGER.debug("[zonetally] chunk {},{} {} {}",
                ZoneStorage.chunkXOf(e.getKey()), ZoneStorage.chunkZOf(e.getKey()),
                e.getValue().name(), arch == null ? "-" : arch.name());
        }
    }

    /**
     * Climate-parameter diagnosis for injected biomes that never generate,
     * gated behind BBC_BIOMEDIAG=1 (task #40). For every bicbiomecraft entry
     * in the live multi-noise parameter list it probes a 3-per-axis interior
     * grid of its declared ParameterPoint box, asks the real RTree
     * (ParameterList.findValue) who wins each probe, and logs win counts plus
     * the manual fitness math (sum of squared axis distances + squared
     * offset) — concrete numbers for WHY an entry loses: positive-fitness
     * loss vs exact-fitness tie lost to RTree ordering. Also reports exact
     * duplicate ParameterPoints among our entries (duplicates can never both
     * win anywhere).
     */
    @SuppressWarnings("unchecked")
    private static void runClimateDiag(ServerLevel level) {
        net.minecraft.world.level.biome.BiomeSource src =
            level.getChunkSource().getGenerator().getBiomeSource();
        if (src instanceof BiomePrevalenceFilter) {
            src = ((BiomePrevalenceFilter) src).delegateSource();
        }
        if (!(src instanceof net.minecraft.world.level.biome.MultiNoiseBiomeSource)) {
            LOGGER.warn("[diag] biome source is {} (not MultiNoiseBiomeSource) — cannot diagnose",
                src.getClass().getSimpleName());
            return;
        }
        net.minecraft.world.level.biome.Climate.ParameterList<Holder<Biome>> list;
        try {
            // TODO: Replace with Access Transformer for 1.21.1
            // ObfuscationReflectionHelper removed in NeoForge 1.21; use plain reflection for now
            java.lang.reflect.Method parametersMethod =
                net.minecraft.world.level.biome.MultiNoiseBiomeSource.class.getDeclaredMethod("parameters");
            parametersMethod.setAccessible(true);
            list = (net.minecraft.world.level.biome.Climate.ParameterList<Holder<Biome>>)
                parametersMethod.invoke(src);
        } catch (Exception e) {
            LOGGER.error("[diag] failed to reflect parameter list", e);
            return;
        }

        java.util.List<Pair<net.minecraft.world.level.biome.Climate.ParameterPoint, Holder<Biome>>> entries =
            list.values();
        LOGGER.info("[diag] parameter list has {} entries total", entries.size());

        // Exact-duplicate ParameterPoints among our entries
        for (int i = 0; i < entries.size(); i++) {
            if (!isOurs(entries.get(i).getSecond())) continue;
            for (int j = i + 1; j < entries.size(); j++) {
                if (!isOurs(entries.get(j).getSecond())) continue;
                if (entries.get(i).getFirst().equals(entries.get(j).getFirst())) {
                    LOGGER.info("[diag] DUPLICATE point: entry {} ({}) == entry {} ({}) — only one can ever win",
                        i, name(entries.get(i).getSecond()), j, name(entries.get(j).getSecond()));
                }
            }
        }

        for (int i = 0; i < entries.size(); i++) {
            if (!isOurs(entries.get(i).getSecond())) continue;
            diagnoseEntry(list, entries, i);
        }
    }

    private static boolean isOurs(Holder<Biome> biome) {
        return biome.unwrapKey()
            .map(k -> k.location().getNamespace().equals(BicBiomeCraft.MODID))
            .orElse(false);
    }

    private static String name(Holder<Biome> biome) {
        return biome.unwrapKey().map(k -> k.location().toString()).orElse("?");
    }

    private static void diagnoseEntry(
            net.minecraft.world.level.biome.Climate.ParameterList<Holder<Biome>> list,
            java.util.List<Pair<net.minecraft.world.level.biome.Climate.ParameterPoint, Holder<Biome>>> entries,
            int ourIdx) {
        net.minecraft.world.level.biome.Climate.ParameterPoint p = entries.get(ourIdx).getFirst();
        String ourName = name(entries.get(ourIdx).getSecond());

        long[][] axisProbes = new long[][] {
            interiorProbes(p.temperature()), interiorProbes(p.humidity()),
            interiorProbes(p.continentalness()), interiorProbes(p.erosion()),
            interiorProbes(p.depth()), interiorProbes(p.weirdness())
        };

        int probeCount = 0, ourWins = 0;
        java.util.Map<String, Integer> winners = new java.util.HashMap<>();
        long ourCenterFitness = -1;
        long bestCenterFitness = Long.MAX_VALUE;
        int centerZeroTies = 0;
        StringBuilder centerTieNames = new StringBuilder();

        long[] center = new long[] {
            mid(p.temperature()), mid(p.humidity()), mid(p.continentalness()),
            mid(p.erosion()), mid(p.depth()), mid(p.weirdness())
        };

        // Manual fitness at box center against every entry
        for (int j = 0; j < entries.size(); j++) {
            long f = fitness(entries.get(j).getFirst(), center);
            if (j == ourIdx) ourCenterFitness = f;
            if (f < bestCenterFitness) bestCenterFitness = f;
        }
        for (int j = 0; j < entries.size(); j++) {
            long f = fitness(entries.get(j).getFirst(), center);
            if (f == bestCenterFitness) {
                centerZeroTies++;
                if (centerTieNames.length() < 220) {
                    if (centerTieNames.length() > 0) centerTieNames.append(", ");
                    centerTieNames.append(j).append(':').append(name(entries.get(j).getSecond()));
                }
            }
        }

        for (long t : axisProbes[0]) for (long h : axisProbes[1]) for (long c : axisProbes[2])
        for (long e : axisProbes[3]) for (long d : axisProbes[4]) for (long w : axisProbes[5]) {
            net.minecraft.world.level.biome.Climate.TargetPoint target =
                new net.minecraft.world.level.biome.Climate.TargetPoint(t, h, c, e, d, w);
            Holder<Biome> winner = list.findValue(target);
            probeCount++;
            String wn = name(winner);
            winners.merge(wn, 1, Integer::sum);
            if (wn.equals(ourName)) ourWins++;
        }

        String topWinners = winners.entrySet().stream()
            .sorted(java.util.Map.Entry.<String, Integer>comparingByValue().reversed())
            .limit(4)
            .map(e -> e.getKey() + "=" + e.getValue())
            .reduce((a, b) -> a + ", " + b).orElse("-");

        LOGGER.info("[diag] entry {} {}: T[{}] H[{}] C[{}] E[{}] D[{}] W[{}] off={}",
            ourIdx, ourName,
            span(p.temperature()), span(p.humidity()), span(p.continentalness()),
            span(p.erosion()), span(p.depth()), span(p.weirdness()), p.offset());
        LOGGER.info("[diag]   center fitness: ours={} best={} tiedAtBest={} [{}]",
            ourCenterFitness, bestCenterFitness, centerZeroTies, centerTieNames);
        LOGGER.info("[diag]   interior probes: wins {}/{}; top winners: {}",
            ourWins, probeCount, topWinners);
    }

    /** Strictly interior probe values: {25%, 50%, 75%} of the span (or the point itself). */
    private static long[] interiorProbes(net.minecraft.world.level.biome.Climate.Parameter par) {
        if (par.min() == par.max()) return new long[] { par.min() };
        long quarter = (par.max() - par.min()) / 4;
        return new long[] { par.min() + quarter, mid(par), par.max() - quarter };
    }

    private static long mid(net.minecraft.world.level.biome.Climate.Parameter par) {
        return (par.min() + par.max()) / 2;
    }

    private static String span(net.minecraft.world.level.biome.Climate.Parameter par) {
        return String.format("%.3f..%.3f", par.min() / 10000.0, par.max() / 10000.0);
    }

    /** fitness = sum(square(axis distance)) + square(offset), per Climate.RTree (javap-verified). */
    private static long fitness(net.minecraft.world.level.biome.Climate.ParameterPoint p, long[] c) {
        long f = sq(axisDist(p.temperature(), c[0]))
               + sq(axisDist(p.humidity(), c[1]))
               + sq(axisDist(p.continentalness(), c[2]))
               + sq(axisDist(p.erosion(), c[3]))
               + sq(axisDist(p.depth(), c[4]))
               + sq(axisDist(p.weirdness(), c[5]))
               + sq(p.offset());
        return f;
    }

    private static long axisDist(net.minecraft.world.level.biome.Climate.Parameter par, long v) {
        if (v < par.min()) return par.min() - v;
        if (v > par.max()) return v - par.max();
        return 0L;
    }

    private static long sq(long v) {
        return v * v;
    }

    /**
     * Biome-source census, gated behind BBC_BIOMECENSUS="x,z,halfExtent,step"
     * (blocks). Samples the multi-noise biome source on a grid WITHOUT
     * generating chunks (uncached noise-biome queries at y=64) and logs the
     * areal share of every bicbiomecraft biome — the direct measurement for
     * biome-prevalence tuning (USER: "reduce the prevalence of plain Tung
     * biomes ... there's too much orange").
     */
    private static void runCensus(ServerLevel level, String areaSpec) {
        int centerX = 0, centerZ = 0, half = 12800, step = 64;
        try {
            String[] parts = areaSpec.split(",");
            if (parts.length >= 2) {
                centerX = Integer.parseInt(parts[0].trim());
                centerZ = Integer.parseInt(parts[1].trim());
            }
            if (parts.length >= 3) half = Integer.parseInt(parts[2].trim());
            if (parts.length >= 4) step = Integer.parseInt(parts[3].trim());
        } catch (NumberFormatException e) {
            LOGGER.warn("[census] Bad BBC_BIOMECENSUS area spec '{}', using defaults", areaSpec);
        }

        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        int total = 0, ours = 0;
        int qy = net.minecraft.core.QuartPos.fromBlock(64);
        for (int x = centerX - half; x <= centerX + half; x += step) {
            for (int z = centerZ - half; z <= centerZ + half; z += step) {
                Holder<Biome> biome = level.getUncachedNoiseBiome(
                    net.minecraft.core.QuartPos.fromBlock(x), qy,
                    net.minecraft.core.QuartPos.fromBlock(z));
                total++;
                String id = biome.unwrapKey().map(k -> k.location().toString()).orElse("?");
                if (id.startsWith(BicBiomeCraft.MODID + ":")) {
                    ours++;
                    counts.merge(id, 1, Integer::sum);
                }
            }
        }

        final int totalSamples = Math.max(1, total);
        LOGGER.info("[census] center {},{} half={} step={}: samples={} ours={} ({}%)",
            centerX, centerZ, half, step, total, ours,
            String.format("%.1f", 100.0 * ours / totalSamples));
        counts.entrySet().stream()
            .sorted(java.util.Map.Entry.<String, Integer>comparingByValue().reversed())
            .forEach(e -> LOGGER.info("[census]   {} = {} ({}%)", e.getKey(), e.getValue(),
                String.format("%.2f", 100.0 * e.getValue() / totalSamples)));
    }

    private static void generateArea(ServerLevel level, String areaSpec) {
        int originX = 8000, originZ = 8000, radius = 7;
        try {
            String[] parts = areaSpec.split(",");
            if (parts.length >= 2) {
                originX = Integer.parseInt(parts[0].trim());
                originZ = Integer.parseInt(parts[1].trim());
            }
            if (parts.length >= 3) radius = Integer.parseInt(parts[2].trim());
        } catch (NumberFormatException e) {
            LOGGER.warn("[forcegen] Bad BBC_FORCEGEN area spec '{}', using defaults", areaSpec);
        }

        BlockPos origin = new BlockPos(originX, 64, originZ);
        LOGGER.info("[forcegen] area '{}': locating closest bicbiomecraft biome to {}", areaSpec, origin);

        // Same search as /locate biome (radius 6400, horizontal step 32, vertical step 64)
        Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(
            holder -> holder.unwrapKey()
                .map(key -> key.location().getNamespace().equals(BicBiomeCraft.MODID))
                .orElse(false),
            origin, 6400, 32, 64);

        BlockPos center = origin;
        if (found != null) {
            center = found.getFirst();
            LOGGER.info("[forcegen] found biome {} at {}",
                found.getSecond().unwrapKey().map(k -> k.location().toString()).orElse("?"), center);
        } else {
            LOGGER.warn("[forcegen] no bicbiomecraft biome within 6400 blocks of {}; generating around origin", origin);
        }

        int centerCX = center.getX() >> 4;
        int centerCZ = center.getZ() >> 4;
        int side = 2 * radius + 1;
        int totalChunks = side * side;
        int generated = 0;
        long startMs = System.currentTimeMillis();
        LOGGER.info("[forcegen] generating {} chunks ({}x{}) around chunk {},{}", totalChunks, side, side, centerCX, centerCZ);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.getChunk(centerCX + dx, centerCZ + dz, ChunkStatus.FULL, true);
                generated++;
                if (generated % 1000 == 0) {
                    long elapsed = System.currentTimeMillis() - startMs;
                    double rate = 1000.0 * generated / Math.max(1, elapsed);
                    double etaMin = (totalChunks - generated) / rate / 60.0;
                    LOGGER.info("[forcegen] progress: {}/{} chunks ({} %) — {}/s — ETA {}",
                        generated, totalChunks,
                        String.format("%.1f", 100.0 * generated / totalChunks),
                        String.format("%.0f", rate),
                        String.format("%.1f min", etaMin));
                }
            }
        }
        long totalSec = (System.currentTimeMillis() - startMs) / 1000;
        LOGGER.info("[forcegen] generated {} chunks around chunk {},{} in {}m {}s", generated, centerCX, centerCZ, totalSec / 60, totalSec % 60);
    }
}
