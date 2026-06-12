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
        if (spec == null || spec.isEmpty()) return;

        ServerLevel level = event.getServer().overworld();
        for (String areaSpec : spec.split(";")) {
            generateArea(level, areaSpec.trim());
        }
        LOGGER.info("[forcegen] all areas done — stopping server");
        event.getServer().halt(false);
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
