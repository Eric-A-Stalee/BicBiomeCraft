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
 * ensuring the overlay is consistent with surface blocks, trees, spawns, and colors.
 *
 * Examples:
 *   Pure zone:   "Sub-biome: Nether Jungle [FIRE]"
 *   Hybrid zone: "Sub-biome: Hybrid Nether Jungle [FIRE] [MIXED]"
 *   Peaceful:    "Sub-biome: Crystal Hills [PEACEFUL]"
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

                // Resolve the zone type with blend info at the player's current position
                long worldSeed = world.getSeed();
                ZoneBlendResult blend = ZoneResolver.getZoneWithBlend(worldSeed, x, z,
                        paramBiome.getDefinition().type());
                ZoneType zone = blend.primary();
                String zoneName = zone.displayName();

                // Build sub-biome name: replace "Tung" prefix with zone type name
                String subBiomeName = buildSubBiomeName(displayName, zoneName);

                // Build overlay with zone-specific tags
                StringBuilder overlay = new StringBuilder();
                overlay.append("Sub-biome: ").append(subBiomeName);

                // Show blend transition info
                if (blend.isBlending()) {
                    String secondaryName = blend.secondary().displayName();
                    String secondarySubName = buildSubBiomeName(displayName, secondaryName);
                    int pct = (int) (blend.blendRatio() * 100);
                    overlay.append(" -> ").append(secondarySubName);
                    overlay.append(" [BLEND ").append(pct).append("%]");
                }

                if (zone.generatesFire()) {
                    overlay.append(" [FIRE]");
                }
                if (zone.suppressesHostileMobs()) {
                    overlay.append(" [PEACEFUL]");
                }
                if (zone.isHybrid()) {
                    overlay.append(" [MIXED]");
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
