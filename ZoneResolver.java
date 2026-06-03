package com.bicbiomecraft.data;

import com.bicbiomecraft.color.ChromaticColorProvider;

/**
 * Resolves the sub-biome zone type at any world position.
 *
 * Uses the same noise function as {@link ChromaticColorProvider} to ensure visual coherence:
 * the grass color, tree color, surface blocks, mob spawns, and fire generation all agree
 * because they all derive from the same palette index at each position.
 *
 * The noise scale (0.01 by default) produces zone transitions roughly every 100 blocks,
 * giving meaningful areas that feel like distinct sub-biomes rather than pixel-level noise.
 */
public final class ZoneResolver {

    private ZoneResolver() {}

    /** Shared provider instance — same noise parameters as the color system. */
    private static final ChromaticColorProvider CHROMATIC = new ChromaticColorProvider();

    /**
     * Palette index to ZoneType mapping.
     *
     * Palette indices from ChromaticColorProvider (0-9) map to zone types:
     *   0 (Blue)        -> CRYSTAL   // TEST: was GLASS. For release, revert to GLASS
     *   1 (Green)       -> TUNG
     *   2 (Red)         -> NETHER
     *   3 (Yellow)      -> YELLOW
     *   4 (Orange)      -> NETHER
     *   5 (Purple)      -> MUSHROOM  // TEST: was PURPLE. For release, revert to PURPLE
     *   6 (Lime)        -> TUNG
     *   7 (DeepOrange)  -> NETHER
     *   8 (Violet)      -> PURPLE
     *   9 (BrownRed)    -> NETHER
     */
    // TEST: Crystal and Mushroom at high frequency. For release, use rare roll instead
    private static final ZoneType[] ZONE_MAP = {
        ZoneType.CRYSTAL, // 0: Blue        -- TEST: was GLASS
        ZoneType.TUNG,    // 1: Green
        ZoneType.NETHER,  // 2: Red
        ZoneType.YELLOW,  // 3: Yellow
        ZoneType.NETHER,  // 4: Orange
        ZoneType.MUSHROOM,// 5: Purple      -- TEST: was PURPLE
        ZoneType.TUNG,    // 6: Lime
        ZoneType.NETHER,  // 7: DeepOrange
        ZoneType.PURPLE,  // 8: Violet
        ZoneType.NETHER   // 9: BrownRed
    };

    /**
     * Returns the zone type at the given world position.
     *
     * @param worldSeed the world seed for deterministic noise
     * @param x         block x coordinate
     * @param z         block z coordinate
     * @return the ZoneType governing surface, trees, mobs, and fire at this position
     */
    public static ZoneType getZone(long worldSeed, int x, int z) {
        int index = CHROMATIC.getPaletteIndex(worldSeed, x, z);
        ZoneType zone;
        if (index >= 0 && index < ZONE_MAP.length) {
            zone = ZONE_MAP[index];
        } else {
            zone = ZoneType.TUNG; // fallback
        }

        // -----------------------------------------------------------------
        // RELEASE: Rare roll approach (uncomment this block and revert
        // ZONE_MAP indices 0 and 5 to GLASS and PURPLE respectively).
        //
        // Uses a secondary palette index from an offset position to create
        // independent rare zone pockets (~5% Crystal, ~5% Mushroom).
        // The large offset (50000) ensures this noise is uncorrelated with
        // the primary palette noise.
        //
        //   int rareIndex = CHROMATIC.getPaletteIndex(worldSeed, x + 50000, z + 50000);
        //   // getPaletteIndex returns 0-9; treat 9 as Crystal (~10%) and 8 as Mushroom (~10%).
        //   // For ~5% each, also condition on the primary index being even/odd:
        //   if (rareIndex == 9 && (index % 2 == 0)) {
        //       zone = ZoneType.CRYSTAL;   // ~5% of terrain
        //   } else if (rareIndex == 8 && (index % 2 == 1)) {
        //       zone = ZoneType.MUSHROOM;  // ~5% of terrain
        //   }
        // -----------------------------------------------------------------

        return zone;
    }

    /**
     * Returns the raw palette index at the given position.
     * Useful for overlay display and debugging.
     */
    public static int getPaletteIndex(long worldSeed, int x, int z) {
        return CHROMATIC.getPaletteIndex(worldSeed, x, z);
    }

    /**
     * Returns the zone map for external inspection (e.g., overlay display).
     */
    public static ZoneType[] getZoneMap() {
        return ZONE_MAP.clone();
    }
}
