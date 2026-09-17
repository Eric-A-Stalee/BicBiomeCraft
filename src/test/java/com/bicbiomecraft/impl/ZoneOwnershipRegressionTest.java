package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Storage and codec tests only: never boot a server or open a world. */
public final class ZoneOwnershipRegressionTest {
    private static final long SEED = 503584864489552398L;
    private static int checks;

    public static void main(String[] args) throws Exception {
        exactSlotsAndOrder();
        concurrentSlots();
        readOnlyAndCacheHits();
        historicalFormats();
        neighborEligibility();
        persistenceAndSync();
        packetCodec();
        System.out.println("ZoneOwnershipRegressionTest PASS: " + checks + " checks");
    }

    private static ZoneStorage seeded() {
        ZoneStorage s = new ZoneStorage();
        s.setSyncedAssignments(-2, -1, 1, null,
            Map.of(BiomeType.SAVANNA, ZoneType.GLASS, BiomeType.MEGA_JUNGLE, ZoneType.NETHER));
        return s;
    }

    private static void exactSlotsAndOrder() {
        for (boolean reverse : new boolean[]{false, true}) {
            ZoneStorage s = seeded();
            BiomeType first = reverse ? BiomeType.MEGA_JUNGLE : BiomeType.SAVANNA;
            BiomeType second = reverse ? BiomeType.SAVANNA : BiomeType.MEGA_JUNGLE;
            s.getOrAssignZone(SEED, -1, -1, first);
            s.getOrAssignZone(SEED, -1, -1, second);
            require(s.getZone(-1, -1, BiomeType.SAVANNA) == ZoneType.GLASS, "savanna ownership/order");
            require(s.getZone(-1, -1, BiomeType.MEGA_JUNGLE) == ZoneType.NETHER, "jungle ownership/order");
            require(s.getZone(-1, -1) == null, "new assignment exposed through legacy getter");
            require(s.getAssignmentSnapshot(-1, -1).archetypeZones().size() == 2, "sparse slot count");
            long key = s.snapshotAssignments().keySet().stream()
                .filter(k -> ZoneStorage.chunkXOf(k) == -1).findFirst().orElseThrow();
            require(ZoneStorage.chunkZOf(key) == -1, "negative chunk coordinates");
        }
    }

    private static void concurrentSlots() throws Exception {
        for (int round = 0; round < 32; round++) {
            ZoneStorage s = seeded();
            CountDownLatch start = new CountDownLatch(1);
            AtomicReference<Throwable> failure = new AtomicReference<>();
            Thread a = assignThread(s, start, failure, BiomeType.SAVANNA, ZoneType.GLASS);
            Thread b = assignThread(s, start, failure, BiomeType.MEGA_JUNGLE, ZoneType.NETHER);
            a.start(); b.start(); start.countDown(); a.join(5000); b.join(5000);
            require(!a.isAlive() && !b.isAlive(), "assignment race timeout");
            if (failure.get() != null) throw new AssertionError("assignment race", failure.get());
            require(s.getAssignmentSnapshot(-1, -1).archetypeZones().size() == 2, "raced-in slot lost");
        }
    }

    private static Thread assignThread(ZoneStorage s, CountDownLatch start, AtomicReference<Throwable> failure,
            BiomeType arch, ZoneType expected) {
        Thread t = new Thread(() -> {
            try {
                if (!start.await(5, TimeUnit.SECONDS)) throw new AssertionError("start timeout");
                if (s.getOrAssignZone(SEED, -1, -1, arch) != expected) throw new AssertionError("foreign race winner");
            } catch (Throwable e) { failure.compareAndSet(null, e); }
        });
        t.setDaemon(true);
        return t;
    }

    private static void readOnlyAndCacheHits() {
        ZoneStorage s = new ZoneStorage();
        s.resolveZoneReadOnly(SEED, -484, -264, BiomeType.SAVANNA);
        s.flushDirty();
        require(s.getAssignmentSnapshot(-484, -264) == null && !s.isDirty(), "read-only miss mutated storage");
        s.getOrAssignZone(SEED, -484, -264, BiomeType.SAVANNA);
        s.flushDirty(); s.setDirty(false);
        var before = s.getAssignmentSnapshot(-484, -264);
        for (int i = 0; i < 100_000; i++) {
            s.resolveZoneReadOnly(SEED, -484, -264, BiomeType.SAVANNA);
            s.getOrAssignZone(SEED, -484, -264, BiomeType.SAVANNA);
            if (s.getAssignmentSnapshot(-484, -264) != before) throw new AssertionError("cache hit replaced snapshot");
        }
        s.flushDirty();
        require(!s.isDirty(), "cache-hit loop marked dirty");
        require(before.archetypeZones().size() == 1, "uniform sparse size");
        try { before.archetypeZones().put(BiomeType.FOREST, ZoneType.BLUE); throw new AssertionError("mutable snapshot"); }
        catch (UnsupportedOperationException expected) { checks++; }
    }

    private static CompoundTag legacy(BiomeType arch) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("chunkX", new int[]{0}); tag.putIntArray("chunkZ", new int[]{0});
        ListTag names = new ListTag(); names.add(StringTag.valueOf("NETHER")); tag.put("zoneNameList", names);
        if (arch != null) {
            ListTag arches = new ListTag(); arches.add(StringTag.valueOf(arch.name())); tag.put("archetypeNameList", arches);
        }
        return tag;
    }

    private static void historicalFormats() {
        for (int format = 0; format < 4; format++) {
            CompoundTag tag = legacy(BiomeType.SAVANNA);
            if (format > 0) {
                tag.remove("zoneNameList"); tag.remove("archetypeNameList");
                if (format == 3) tag.putIntArray("zone", new int[]{ZoneType.NETHER.ordinal()});
                else { tag.putString("zoneNames", "NETHER"); if (format == 1) tag.putString("archetypeNames", "SAVANNA"); }
            }
            ZoneStorage s = new ZoneStorage(tag);
            require(s.getOrAssignZone(SEED, 0, 0, BiomeType.MEGA_JUNGLE) == ZoneType.NETHER, "legacy behavior changed");
            ZoneStorage loaded = new ZoneStorage(s.save(new CompoundTag(), null));
            require(loaded.getZone(0, 0, BiomeType.FOREST) == ZoneType.NETHER, "legacy round trip");
        }
    }

    private static void neighborEligibility() {
        ZoneType pure = ZoneResolver.getZone(SEED, 24, 8, BiomeType.MEGA_JUNGLE);
        for (BiomeType arch : new BiomeType[]{null, BiomeType.SAVANNA, BiomeType.MEGA_JUNGLE}) {
            ZoneStorage s = new ZoneStorage(legacy(arch));
            ZoneType expected = arch == BiomeType.MEGA_JUNGLE ? ZoneType.NETHER : pure;
            require(s.getAssignmentSnapshot(0, 0).neighborZone(BiomeType.MEGA_JUNGLE)
                == (arch == BiomeType.MEGA_JUNGLE ? ZoneType.NETHER : null), "legacy neighbor eligibility");
            require(s.getOrAssignZone(SEED, 1, 0, BiomeType.MEGA_JUNGLE) == expected, "legacy bridge/continuity");
        }
    }

    private static void persistenceAndSync() {
        ZoneStorage server = seeded();
        server.getOrAssignZone(SEED, -1, -1, BiomeType.SAVANNA);
        var first = server.getAssignmentSnapshot(-1, -1);
        ZoneStorage client = new ZoneStorage();
        require(client.setSyncedAssignments(-1, -1, first.revision(), null, first.archetypeZones()), "first sync");
        server.getOrAssignZone(SEED, -1, -1, BiomeType.MEGA_JUNGLE);
        var second = server.getAssignmentSnapshot(-1, -1);
        require(second.revision() > first.revision(), "late assignment revision");
        require(client.setSyncedAssignments(-1, -1, second.revision(), null, second.archetypeZones()), "late sync ignored");
        require(!client.setSyncedAssignments(-1, -1, first.revision(), null, first.archetypeZones()), "stale sync accepted");
        require(!client.setSyncedAssignments(-1, -1, second.revision()+1, null, second.archetypeZones()), "identical update invalidated geometry");
        client.flushDirty(); require(!client.isDirty(), "sync marked persistence dirty");
        ZoneStorage loaded = new ZoneStorage(server.save(new CompoundTag(), null));
        require(loaded.getAssignmentSnapshot(-1, -1).archetypeZones().equals(second.archetypeZones()), "sparse round trip");
    }

    private static void packetCodec() {
        ZoneStorage s = seeded();
        var packet = ZoneSyncMessage.fromSnapshot(-2, -1, s.getAssignmentSnapshot(-2, -1));
        var buffer = Unpooled.buffer();
        try {
            ZoneSyncMessage.STREAM_CODEC.encode(buffer, packet);
            require(buffer.readableBytes() <= 64 + packet.assignments().size()*10, "wire size exceeded bound");
            require(packet.equals(ZoneSyncMessage.STREAM_CODEC.decode(buffer)), "codec round trip");
            require(!buffer.isReadable(), "codec trailing bytes");
        } finally { buffer.release(); }
        try {
            new ZoneSyncMessage(0, 0, 1, -1, java.util.List.of(
                new ZoneSyncMessage.Assignment(0, 0), new ZoneSyncMessage.Assignment(0, 1)));
            throw new AssertionError("duplicate archetype accepted");
        } catch (IllegalArgumentException expected) { checks++; }
    }

    private static void require(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
