package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneBlendResult;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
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
 * Uses {@link ZoneResolver} to determine the zone type at the player's position,
 * replicating the EXACT same noise calls and blend roll that genTerrainBlocks() uses
 * so the overlay matches what was actually generated on the ground.
 *
 * In blend strips, the overlay shows the EFFECTIVE zone (whichever zone's surface
 * won the per-position blend roll), not just the primary zone. For hybrid zones,
 * it also indicates whether the exotic or tung surface is at the player's feet.
 *
 * Examples:
 *   Pure zone:     "Sub-biome: Nether Jungle [FIRE]"
 *   Hybrid zone:   "Sub-biome: Hybrid Nether Jungle [FIRE] [MIXED:EXOTIC]"
 *   Blend zone:    "Sub-biome: Crystal Hills [BLEND 8% from Tung] [PEACEFUL]"
 *   Peaceful:      "Sub-biome: Crystal Hills [PEACEFUL]"
 */
@SideOnly(Side.CLIENT)
public class SubBiomeOverlay {

    @SubscribeEvent
    public void onRenderDebugText(RenderGameOverlayEvent.Text event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.showDebugInfo && mc.thePlayer != null && mc.theWorld != null) {
            EntityPlayer player = mc.thePlayer;
            World world = mc.theWorld;

            int x = MathHelper.floor_double(player.posX);
            int z = MathHelper.floor_double(player.posZ);

            BiomeGenBase biome = world.getBiomeGenForCoords(x, z);

            if (biome instanceof ParameterizedBiome) {
                ParameterizedBiome paramBiome = (ParameterizedBiome) biome;
                String displayName = paramBiome.getDefinition().displayName();

                // Resolve the zone type with blend info at the player's current position.
                // IMPORTANT: must use the same noise parameters as genTerrainBlocks():
                //   - worldSeed from world.getSeed()
                //   - block coordinates (not chunk coordinates)
                //   - same archetype parameter
                //   - same seed offset (98765, built into ZoneResolver)
                //   - same noise scale (0.002, built into ZoneResolver)
                long worldSeed = world.getSeed();
                BiomeType archetype = paramBiome.getDefinition().type();

                // Use ZoneStorage for the primary zone (flood-fill coherent).
                // getOrAssignZone ensures the zone is assigned if the chunk hasn't
                // been stored yet (shouldn't happen client-side since the player is here).
                int chunkX = x >> 4;
                int chunkZ = z >> 4;
                ZoneStorage storage = ZoneStorage.get(world);
                ZoneType zone = storage.getOrAssignZone(world, chunkX, chunkZ, archetype);

                // Blend info is still computed via Voronoi for per-block transition display
                ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z,
                        archetype);

                // Determine the EFFECTIVE zone at this exact position — this is what
                // genTerrainBlocks() actually placed on the ground. In blend strips,
                // the per-position blend roll decides whether primary or secondary
                // zone's surface was used. We replicate that same roll here so the
                // overlay matches the visual terrain exactly.
                // Only apply blend if the secondary zone exists in a neighboring chunk's
                // ZoneStorage (same validation as genTerrainBlocks).
                ZoneType effectiveZone = zone;
                if (blend.isBlending() && blend.secondary() != null && blend.secondary() != zone
                        && neighborHasZone(storage, chunkX, chunkZ, blend.secondary())) {
                    double roll = ZoneResolver.sampleBlendNoise(worldSeed, x, z);
                    if (roll < blend.blendRatio()) {
                        effectiveZone = blend.secondary();
                    }
                }

                // For hybrid zones, determine the effective surface at this position
                // (tung grass or exotic) using the same mix noise as genTerrainBlocks()
                boolean isExoticSurface = false;
                if (effectiveZone.isHybrid()) {
                    double mixValue = ZoneResolver.sampleMixNoise(worldSeed, x, z);
                    if (mixValue < effectiveZone.secondaryMixRate()) {
                        isExoticSurface = true;
                    }
                }

                String effectiveName = effectiveZone.displayName();
                String subBiomeName = buildSubBiomeName(displayName, effectiveName);

                // Build overlay with zone-specific tags
                StringBuilder overlay = new StringBuilder();
                overlay.append("Sub-biome: ").append(subBiomeName);

                // Show blend transition info (which zones are meeting here)
                if (blend.isBlending()) {
                    int pct = (int) (blend.blendRatio() * 100);
                    overlay.append(" [BLEND ").append(pct).append("%");
                    if (effectiveZone != zone) {
                        // The secondary zone won the roll at this position
                        overlay.append(" from ").append(zone.displayName());
                    }
                    overlay.append("]");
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

    /**
     * Checks whether any of the 4 cardinal neighbor chunks in ZoneStorage has the
     * given zone type. Validates Voronoi blend secondaries against stored zones.
     */
    private static boolean neighborHasZone(ZoneStorage storage, int chunkX, int chunkZ, ZoneType zone) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : dirs) {
            ZoneType nz = storage.getZone(chunkX + dir[0], chunkZ + dir[1]);
            if (nz == zone) {
                return true;
            }
        }
        return false;
    }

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
