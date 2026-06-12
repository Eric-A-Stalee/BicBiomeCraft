package com.bicbiomecraft.impl;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.event.server.ServerStartedEvent;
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
        boolean haveForcegen = spec != null && !spec.isEmpty();
        boolean haveCensus = censusSpec != null && !censusSpec.isEmpty();
        if (!haveForcegen && !haveCensus) return;

        ServerLevel level = event.getServer().overworld();
        if (haveCensus) {
            for (String areaSpec : censusSpec.split(";")) {
                runCensus(level, areaSpec.trim());
            }
        }
        if (haveForcegen) {
            for (String areaSpec : spec.split(";")) {
                generateArea(level, areaSpec.trim());
            }
        }
        LOGGER.info("[forcegen] all areas done — stopping server");
        event.getServer().halt(false);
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
        int generated = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.getChunk(centerCX + dx, centerCZ + dz, ChunkStatus.FULL, true);
                generated++;
            }
        }
        LOGGER.info("[forcegen] generated {} chunks around chunk {},{}", generated, centerCX, centerCZ);
    }
}
