package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneBlendResult;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

/**
 * Adds the current sub-biome zone name to the F3 debug overlay (left side).
 *
 * In the chromatic biome system, each ParameterizedBiome has a base archetype name
 * (e.g. "Tung Jungle") but the actual local zone varies by position.
 * This overlay shows the resolved sub-biome name by combining the ZoneType display
 * name with the biome archetype name.
 *
 * Zone type is determined by reading the ACTUAL BLOCKS at the player's feet,
 * not from ZoneStorage.  This eliminates the timing gap where ZoneStorage may
 * have recorded a zone before terrain generation ran and placed different blocks.
 * Reading the blocks is always accurate — if netherrack is under the player,
 * this is a Nether zone regardless of what ZoneStorage says.
 *
 * For pure cosmetic zones (PURPLE, WHITE, YELLOW) that share tung_grass as their
 * surface block, the grass color at the player's position is used as a secondary
 * signal to distinguish them.  The grass color is computed by ParameterizedBiome's
 * getBiomeGrassColor(), which itself resolves the zone from ZoneStorage.  However,
 * color is only used as a TIEBREAKER when all blocks look identical — not as the
 * primary signal — so any timing mismatch merely gives a best-effort cosmetic-zone
 * label rather than a wrong exotic-zone label.
 *
 * The overlay keeps blend-transition info derived from ZoneResolver (pure noise,
 * no storage) so the blend strip display is unaffected by storage timing.
 *
 * Examples:
 *   Pure zone:     "Sub-biome: Nether Jungle [FIRE]"
 *   Hybrid zone:   "Sub-biome: Hybrid Nether Jungle [MIXED:EXOTIC]"
 *   Blend zone:    "Sub-biome: Crystal Hills [BLEND 8%] [PEACEFUL]"
 *   Peaceful:      "Sub-biome: Crystal Hills [PEACEFUL]"
 */
@SideOnly(Side.CLIENT)
public class SubBiomeOverlay {

    // -------------------------------------------------------------------------
    // Zone grass-color table — mirrors ParameterizedBiome.getColorForZone()
    // -------------------------------------------------------------------------

    /** Base grass color for each zone (no jitter, no foliage darkening). */
    private static final int COLOR_TUNG    = 0x99FFFF;
    private static final int COLOR_NETHER  = 0xFF4400;
    private static final int COLOR_GLASS   = 0xCCFFFF;
    private static final int COLOR_PURPLE  = 0xAA00FF;
    private static final int COLOR_WHITE   = 0xEEEEFF;
    private static final int COLOR_YELLOW  = 0xFFFF00;
    private static final int COLOR_CRYSTAL = 0xDDFFFF;
    private static final int COLOR_MUSH    = 0x8844AA;

    // -------------------------------------------------------------------------

    @SubscribeEvent
    public void onRenderDebugText(RenderGameOverlayEvent.Text event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.showDebugInfo && mc.thePlayer != null && mc.theWorld != null) {
            EntityPlayer player = mc.thePlayer;
            World world = mc.theWorld;

            int x = MathHelper.floor_double(player.posX);
            int y = MathHelper.floor_double(player.posY);
            int z = MathHelper.floor_double(player.posZ);

            BiomeGenBase biome = world.getBiomeGenForCoords(x, z);

            if (biome instanceof ParameterizedBiome) {
                ParameterizedBiome paramBiome = (ParameterizedBiome) biome;
                String displayName = paramBiome.getDefinition().displayName();
                BiomeType archetype = paramBiome.getDefinition().type();
                long worldSeed = world.getSeed();

                // --- PRIMARY: determine zone from actual blocks under the player ---
                ZoneType blockZone = getZoneFromBlocks(world, x, y, z);

                // --- SECONDARY: for tung-surface zones (TUNG/PURPLE/WHITE/YELLOW),
                //     use grass color as a tiebreaker to identify cosmetic zones ---
                ZoneType effectiveZone = blockZone;
                if (blockZone == ZoneType.TUNG) {
                    int grassColor = biome.getBiomeGrassColor(x, y, z);
                    ZoneType colorZone = getZoneFromGrassColor(grassColor);
                    // Only override when the color clearly points to a cosmetic zone
                    // (PURPLE, WHITE, or YELLOW).  Keep TUNG if color is ambiguous.
                    if (colorZone != ZoneType.TUNG) {
                        effectiveZone = colorZone;
                    }
                }

                // --- Hybrid surface detection ---
                // If the stored zone says this is a hybrid and the block check found
                // a tung surface, show the hybrid zone name (the hybrid is correct;
                // the specific block at the player's feet is the tung portion).
                // If the block check found the EXOTIC surface, show the pure variant.
                ZoneType storedZone = getStoredZone(world, x, z, archetype);
                if (storedZone != null && storedZone.isHybrid()) {
                    // Block says tung  → the tung portion of the hybrid is under foot
                    // Block says exotic → the exotic portion is under foot
                    // Either way, report the hybrid zone so it matches what the
                    // terrain generator assigned to this chunk.
                    if (effectiveZone == ZoneType.TUNG
                            || effectiveZone == storedZone.pureVariant()) {
                        effectiveZone = storedZone;
                    }
                }

                // --- Determine whether the exotic surface patch is underfoot for hybrids ---
                boolean isExoticSurface = false;
                if (effectiveZone.isHybrid()) {
                    // The block scan already found the actual surface block.
                    // If the scan returned a non-tung zone this means exotic block was
                    // found, but we clamped back to hybrid above.  Re-check the block
                    // directly to decide if exotic is underfoot.
                    ZoneType pureVar = effectiveZone.pureVariant();
                    isExoticSurface = (blockZone == pureVar);
                }

                // --- Blend info via ZoneResolver (pure noise, no storage timing issue) ---
                ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z, archetype);

                String effectiveName = effectiveZone.displayName();
                String subBiomeName = buildSubBiomeName(displayName, effectiveName);

                // Build overlay
                StringBuilder overlay = new StringBuilder();
                overlay.append("Sub-biome: ").append(subBiomeName);

                // Show blend transition info
                if (blend.isBlending()) {
                    int pct = (int) (blend.blendRatio() * 100);
                    overlay.append(" [BLEND ").append(pct).append("%]");
                }

                if (effectiveZone.generatesFire()) {
                    overlay.append(" [FIRE]");
                }
                if (effectiveZone.suppressesHostileMobs()) {
                    overlay.append(" [PEACEFUL]");
                }
                if (effectiveZone.isHybrid()) {
                    overlay.append(" [MIXED");
                    if (isExoticSurface) {
                        overlay.append(":EXOTIC");
                    }
                    overlay.append("]");
                }
                if (effectiveZone.spawnsMooshrooms()) {
                    overlay.append(" [MOOSHROOMS]");
                }

                event.left.add(overlay.toString());

                // Show terrain profile info if using BicBiomeCraft world type
                float terrainHeight = BicTerrainNoise.getRootHeight(worldSeed, x, z);
                float terrainVariation = BicTerrainNoise.getHeightVariation(worldSeed, x, z);
                event.left.add(String.format("Terrain: h=%.2f v=%.2f", terrainHeight, terrainVariation));
            }
        }
    }

    // -------------------------------------------------------------------------
    // Block-based zone detection
    // -------------------------------------------------------------------------

    /**
     * Determines the zone type by scanning the blocks at and below the player's feet.
     *
     * Scans downward up to 5 blocks from the player's foot level to find the topmost
     * solid surface block.  Recognises each zone's characteristic surface blocks:
     *   NETHER  → netherrack or soul_sand
     *   GLASS   → glass or bookshelf
     *   CRYSTAL → quartz_block or ice or packed_ice
     *   MUSHROOM→ mycelium
     *   TUNG    → tung_grass, tung_dirt (mod blocks), or vanilla grass/dirt fallback
     *
     * Returns TUNG as the default when no other surface is matched, which is also
     * used as the starting point for the grass-color tiebreaker.
     */
    private static ZoneType getZoneFromBlocks(World world, int x, int y, int z) {
        // Resolve mod blocks once (lazily, same pattern as ParameterizedBiome)
        Block tungGrass = ModBlocks.get("bicbiome:tung_grass");
        Block tungDirt  = ModBlocks.get("bicbiome:tung_dirt");

        for (int dy = 0; dy > -5; dy--) {
            Block block = world.getBlock(x, y + dy, z);
            if (block == null || block == Blocks.air) continue;

            // --- Nether surface ---
            if (block == Blocks.netherrack || block == Blocks.soul_sand) {
                return ZoneType.NETHER;
            }

            // --- Glass zone surface ---
            if (block == Blocks.glass || block == Blocks.bookshelf) {
                return ZoneType.GLASS;
            }

            // --- Crystal zone surface ---
            if (block == Blocks.quartz_block
                    || block == Blocks.ice
                    || block == Blocks.packed_ice) {
                return ZoneType.CRYSTAL;
            }

            // --- Mushroom zone surface ---
            if (block == Blocks.mycelium) {
                return ZoneType.MUSHROOM;
            }

            // --- Tung surface (mod blocks) ---
            if (tungGrass != null && block == tungGrass) return ZoneType.TUNG;
            if (tungDirt  != null && block == tungDirt)  return ZoneType.TUNG;

            // Vanilla grass/dirt fallback for worlds where tung blocks haven't
            // registered yet, or for genuine vanilla biome transitions
            if (block == Blocks.grass || block == Blocks.dirt) return ZoneType.TUNG;

            // Any other solid block stops the scan — treat as TUNG (default zone).
            // This handles non-surface blocks like stone, gravel, sand, etc.
            return ZoneType.TUNG;
        }
        return ZoneType.TUNG; // nothing solid found in scan range
    }

    // -------------------------------------------------------------------------
    // Grass-color tiebreaker for cosmetic zones
    // -------------------------------------------------------------------------

    /**
     * Maps a grass color returned by getBiomeGrassColor() back to a ZoneType.
     *
     * The jitter applied by ParameterizedBiome can shift a channel by ±12%, so
     * colour-zone matching uses perceptual distance rather than exact comparison.
     * The zone with the lowest weighted RGB distance to the observed colour wins.
     *
     * Returns TUNG when no cosmetic zone is decisively closer than the TUNG baseline,
     * preserving safe fallback behaviour.
     */
    private static ZoneType getZoneFromGrassColor(int color) {
        // Candidate zone colors with their associated ZoneType
        // (only TUNG-surface cosmetic variants need to be distinguished here;
        //  exotic-surface zones are already caught by block detection above)
        int[] colors = {
            COLOR_TUNG,
            COLOR_NETHER,
            COLOR_GLASS,
            COLOR_PURPLE,
            COLOR_WHITE,
            COLOR_YELLOW,
            COLOR_CRYSTAL,
            COLOR_MUSH
        };
        ZoneType[] zones = {
            ZoneType.TUNG,
            ZoneType.NETHER,
            ZoneType.GLASS,
            ZoneType.PURPLE,
            ZoneType.WHITE,
            ZoneType.YELLOW,
            ZoneType.CRYSTAL,
            ZoneType.MUSHROOM
        };

        int bestIdx = 0;
        long bestDist = Long.MAX_VALUE;
        for (int i = 0; i < colors.length; i++) {
            long dist = colorDistance(color, colors[i]);
            if (dist < bestDist) {
                bestDist = dist;
                bestIdx = i;
            }
        }

        // Only use the colour match if it's significantly closer than TUNG.
        // If the nearest match is barely better than TUNG, keep TUNG to avoid
        // false positives from jitter pushing a TUNG color toward WHITE.
        long tungDist = colorDistance(color, COLOR_TUNG);
        if (bestIdx != 0 && bestDist < tungDist * 7 / 10) {
            return zones[bestIdx];
        }
        return ZoneType.TUNG;
    }

    /**
     * Euclidean-ish squared distance in RGB space.
     * The red channel is weighted 2x because human perception is more sensitive to it.
     */
    private static long colorDistance(int a, int b) {
        int dr = ((a >> 16) & 0xFF) - ((b >> 16) & 0xFF);
        int dg = ((a >>  8) & 0xFF) - ((b >>  8) & 0xFF);
        int db = ( a        & 0xFF) - ( b        & 0xFF);
        return (long)(2 * dr * dr) + (long)(dg * dg) + (long)(db * db);
    }

    // -------------------------------------------------------------------------
    // ZoneStorage read (fast, no flood-fill side-effects)
    // -------------------------------------------------------------------------

    /**
     * Returns the stored zone for the chunk at (x, z), or null if not yet assigned.
     * Used only to check for hybrid zone context — never to determine the primary zone.
     */
    private static ZoneType getStoredZone(World world, int x, int z, BiomeType archetype) {
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        ZoneStorage storage = ZoneStorage.get(world);
        return storage.getZone(chunkX, chunkZ);
    }

    // -------------------------------------------------------------------------
    // Name building
    // -------------------------------------------------------------------------

    /**
     * Builds the sub-biome display name by replacing the "Tung" prefix in the
     * biome's archetype name with the local zone type name.
     *
     * If the biome name starts with "Tung ", strip it and prepend the zone name.
     * If it doesn't start with "Tung ", just prepend the zone name.
     *
     * Examples:
     *   ("Tung Jungle", "Nether")         -> "Nether Jungle"
     *   ("Tung Jungle", "Hybrid Nether")  -> "Hybrid Nether Jungle"
     *   ("Tung Pillar", "Glass")          -> "Glass Pillar"
     *   ("Tung Jungle", "Tung")           -> "Tung Jungle" (no change)
     *   ("Yellow Forest", "Nether")       -> "Nether Yellow Forest"
     */
    private static String buildSubBiomeName(String archetypeName, String zoneName) {
        if (archetypeName.startsWith("Tung ")) {
            String suffix = archetypeName.substring(5); // strip "Tung "
            return zoneName + " " + suffix;
        }
        // For non-Tung-prefixed biomes, prepend zone name
        return zoneName + " " + archetypeName;
    }
}
