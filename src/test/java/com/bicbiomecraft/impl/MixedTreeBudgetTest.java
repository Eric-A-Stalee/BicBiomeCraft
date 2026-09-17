package com.bicbiomecraft.impl;

/** Dependency-free pure test harness; invoke with java -ea after compilation. */
public final class MixedTreeBudgetTest {
    private MixedTreeBudgetTest() {
    }

    public static void main(String[] args) {
        long seed = 503584864489552398L;
        long savanna = 0x534156414E4E414CL;
        long megaJungle = 0x4D4547414A554E47L;
        assertMinorityCoverage(seed, savanna, 11, 245);
        assertMinorityCoverage(seed, savanna, 14, 242);
        assertDeterministicAndBounded(seed, megaJungle);
        assertUniformRandomParity();
        System.out.println("MixedTreeBudgetTest PASS: minority fixtures, 0..256 coverage, uniform RNG parity");
    }

    private static void assertUniformRandomParity() {
        for (int density : new int[]{-999, 0, 1, 4, 35, 97}) {
            for (long seed = 0; seed < 1000; seed++) {
                java.util.Random original = new java.util.Random(seed);
                java.util.Random candidate = new java.util.Random(seed);
                int expected = density;
                if (density > 0) {
                    int jitter = Math.max(2, density / 4);
                    expected = Math.max(0, density - jitter + original.nextInt(jitter * 2 + 1));
                } else if (density == 0 && original.nextInt(10) == 0) {
                    expected = 1;
                }
                if (MixedTreeBudget.uniform(density, candidate) != Math.max(0, expected)) {
                    throw new AssertionError("uniform density changed");
                }
                for (int i = 0; i < Math.max(0, expected); i++) {
                    int column = (original.nextInt(16) << 4) | original.nextInt(16);
                    if (MixedTreeBudget.uniformColumn(candidate) != column) throw new AssertionError("uniform root sequence");
                    // Model subsequent tree shape RNG draws before the next root.
                    if (original.nextLong() != candidate.nextLong()) throw new AssertionError("uniform RNG drift");
                }
                if (original.nextLong() != candidate.nextLong()) throw new AssertionError("post-budget RNG drift");
            }
        }
    }

    private static void assertMinorityCoverage(long seed, long minorityKey,
            int minorityCoverage, int majorityCoverage) {
        for (int chunkX = -10_000; chunkX <= 10_000; chunkX++) {
            int minority = MixedTreeBudget.apportion(0, minorityCoverage, seed,
                chunkX, -264, minorityKey);
            if (minority < 0 || minority > 1) {
                throw new AssertionError("minority selected a whole-chunk budget: " + minority);
            }
            int majority = MixedTreeBudget.apportion(35, majorityCoverage, seed,
                chunkX, -264, 0x4D4547414A554E47L);
            if (majority <= 0 || majority > 44) {
                throw new AssertionError("majority budget escaped its density envelope: " + majority);
            }
        }
    }

    private static void assertDeterministicAndBounded(long seed, long groupKey) {
        for (int density : new int[] {0, 1, 4, 35, 97}) {
            for (int coverage = 0; coverage <= MixedTreeBudget.CHUNK_COLUMNS; coverage++) {
                int first = MixedTreeBudget.apportion(density, coverage, seed, -482, -264, groupKey);
                int second = MixedTreeBudget.apportion(density, coverage, seed, -482, -264, groupKey);
                if (first != second || first < 0) {
                    throw new AssertionError("budget must be deterministic and nonnegative");
                }
            }
        }
        if (MixedTreeBudget.apportion(35, 0, seed, -482, -264, groupKey) != 0) {
            throw new AssertionError("zero coverage must have no budget");
        }
    }
}
