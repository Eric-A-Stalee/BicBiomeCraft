package com.bicbiomecraft.impl.v1_7_10;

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
 * ensuring the overlay is consistent with surface blocks, trees, spawns, and colors.
 *
 * Examples:
 *   Standing in NETHER zone within "Tung Jungle" shows "Sub-biome: Nether Jungle"
 *   Standing in GLASS zone within "Tung Hills" shows "Sub-biome: Glass Hills"
 *   Standing in TUNG zone within "Tung Jungle" shows "Sub-biome: Tung Jungle"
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

                // Resolve the zone type at the player's current position
                long worldSeed = world.getSeed();
                ZoneType zone = ZoneResolver.getZone(worldSeed, x, z);
                String zoneName = zone.displayName();

                // Build sub-biome name: replace "Tung" prefix with zone type name
                String subBiomeName = buildSubBiomeName(displayName, zoneName);

                // Also show zone-specific info
                StringBuilder overlay = new StringBuilder();
                overlay.append("Sub-biome: ").append(subBiomeName);

                if (zone.generatesFire()) {
                    overlay.append(" [FIRE]");
                }
                if (zone.spawnsNetherMobs()) {
                    overlay.append(" [NETHER MOBS]");
                }
                if (zone.suppressesHostileMobs()) {
                    overlay.append(" [PEACEFUL]");
                }
                if (zone.spawnsMooshrooms()) {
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
     * Builds the sub-biome display name by replacing the "Tung" prefix in the
     * biome's archetype name with the local zone type name.
     *
     * If the biome name starts with "Tung ", strip it and prepend the zone name.
     * If it doesn't start with "Tung ", just prepend the zone name.
     *
     * Examples:
     *   ("Tung Jungle", "Nether")  -> "Nether Jungle"
     *   ("Tung Pillar", "Glass")   -> "Glass Pillar"
     *   ("Tung Jungle", "Tung")    -> "Tung Jungle" (no change when zone = archetype prefix)
     *   ("Yellow Forest", "Nether") -> "Nether Yellow Forest"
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
