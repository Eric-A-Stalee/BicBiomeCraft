package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneType;
import java.lang.management.ManagementFactory;
import java.util.Arrays;

/** Bounded CPU probe; compares common APIs with the baseline jar first on its classpath. */
public final class ZoneStorageCostProbe {
    private static final long SEED = 503584864489552398L;
    private static volatile long consumed;
    private static final int ENTRIES = 4096;
    private static final int HITS = 1_000_000;
    private static final int TRIALS = 5;

    public static void main(String[] args) {
        System.out.println("Cost probe class source: " + ZoneStorage.class.getProtectionDomain().getCodeSource().getLocation());
        var baseBean = ManagementFactory.getThreadMXBean();
        com.sun.management.ThreadMXBean bean = baseBean instanceof com.sun.management.ThreadMXBean b ? b : null;
        if (bean != null && bean.isThreadAllocatedMemorySupported()) bean.setThreadAllocatedMemoryEnabled(true);
        else bean = null;
        long threadId = Thread.currentThread().getId();
        ZoneStorage warm = populate();
        for (int i = 0; i < 3; i++) { hit(warm); populate(); }
        double[] hitNs = new double[TRIALS], missNs = new double[TRIALS];
        double[] hitBytes = new double[TRIALS], missBytes = new double[TRIALS];
        for (int i = 0; i < TRIALS; i++) {
            long allocated = allocated(bean, threadId), start = System.nanoTime();
            hit(warm);
            hitNs[i] = (System.nanoTime() - start) / (double) HITS;
            hitBytes[i] = (allocated(bean, threadId) - allocated) / (double) HITS;
            allocated = allocated(bean, threadId); start = System.nanoTime();
            populate();
            missNs[i] = (System.nanoTime() - start) / (double) ENTRIES;
            missBytes[i] = (allocated(bean, threadId) - allocated) / (double) ENTRIES;
        }
        System.out.printf(java.util.Locale.ROOT,
            "median of %d trials: cache-hit %.1f ns/op, %.1f allocated bytes/op; isolated-assignment %.1f ns/op, %.1f bytes/op%n",
            TRIALS, median(hitNs), median(hitBytes), median(missNs), median(missBytes));
        System.out.println("Raw hit ns/op=" + Arrays.toString(hitNs));
        System.out.println("Raw assignment ns/op=" + Arrays.toString(missNs));
        if (bean == null) System.out.println("Allocation counters unavailable; zero values are not allocation measurements.");
        System.out.println("No world generation measured. This is not a whole-stack throughput result. Sink=" + consumed);
    }

    private static long allocated(com.sun.management.ThreadMXBean bean, long threadId) {
        return bean != null ? bean.getThreadAllocatedBytes(threadId) : 0;
    }

    private static double median(double[] values) {
        double[] sorted = values.clone(); Arrays.sort(sorted); return sorted[sorted.length / 2];
    }

    private static ZoneStorage populate() {
        ZoneStorage storage = new ZoneStorage();
        long total = 0;
        for (int i = 0; i < ENTRIES; i++) {
            // No neighbors within radius 6; exercises the bounded worst-case miss scan.
            ZoneType zone = storage.getOrAssignZone(SEED, (i & 63) * 16, (i >> 6) * 16, BiomeType.SAVANNA);
            total += zone.ordinal();
        }
        consumed = total;
        return storage;
    }

    private static void hit(ZoneStorage storage) {
        long total = 0;
        for (int i = 0; i < HITS; i++) {
            int index = i & (ENTRIES - 1);
            total += storage.getOrAssignZone(SEED, (index & 63) * 16, (index >> 6) * 16, BiomeType.SAVANNA).ordinal();
        }
        consumed = total;
    }
}
