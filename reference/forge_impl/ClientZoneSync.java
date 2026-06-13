package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * Client-only body of the zone sync packet handler.
 *
 * Split out of ZoneSyncHandler for dist safety (task #38 sibling): the network
 * channel registers ZoneSyncHandler::handle during FMLCommonSetupEvent, which
 * classloads ZoneSyncHandler on BOTH dists. Bytecode verification of a method
 * loads the classes named in its stack map frames, so referencing ClientLevel /
 * Minecraft directly in ZoneSyncHandler.handle crashed the DEDICATED SERVER at
 * COMMON_SETUP (RuntimeDistCleaner). This class is only classloaded from the
 * DistExecutor client branch.
 */
public final class ClientZoneSync {

    private ClientZoneSync() {}

    public static void apply(int chunkX, int chunkZ, int zoneOrdinal) {
        ClientLevel world = Minecraft.getInstance().level;
        if (world == null) return;
        ZoneType[] values = ZoneType.values();
        if (zoneOrdinal < 0 || zoneOrdinal >= values.length) return;
        ZoneType zone = values[zoneOrdinal];
        ZoneStorage storage = ZoneStorage.get(world);
        ZoneType prev = storage.getZone(chunkX, chunkZ);
        storage.setZone(chunkX, chunkZ, zone);
        if (prev != zone) {
            int bx = chunkX * 16;
            int bz = chunkZ * 16;
            Minecraft.getInstance().levelRenderer.setBlocksDirty(
                bx, -64, bz, bx + 15, 319, bz + 15);
        }
    }
}
