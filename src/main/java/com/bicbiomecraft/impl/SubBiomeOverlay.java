package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

/**
 * Adds the current sub-biome zone name to the F3 debug overlay (left side).
 *
 * Each ParameterizedBiome has a base archetype name (e.g. "Tung Jungle") but the
 * actual local zone varies by position. This overlay reads the server-authoritative
 * zone assignment from ZoneStorage (synced via ZoneSyncMessage packets) and displays
 * the resolved sub-biome name.
 *
 * Examples:
 *   Pure zone:     "Sub-biome: Nether Jungle [FIRE]"
 *   Hybrid zone:   "Sub-biome: Hybrid Nether Jungle [MIXED]"
 *   Peaceful:      "Sub-biome: Crystal Hills [PEACEFUL]"
 */
@OnlyIn(Dist.CLIENT)
public class SubBiomeOverlay {

    @SubscribeEvent
    public void onRenderDebugText(RenderGameOverlayEvent.Text event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameSettings.showDebugInfo && mc.player != null && mc.world != null) {
            PlayerEntity player = mc.player;
            World world = mc.world;

            int x = MathHelper.floor(player.getPosX());
            int y = MathHelper.floor(player.getPosY());
            int z = MathHelper.floor(player.getPosZ());

            Biome biome = world.getBiome(new net.minecraft.util.math.BlockPos(x, 0, z));

            if (biome instanceof ParameterizedBiome) {
                ParameterizedBiome paramBiome = (ParameterizedBiome) biome;
                String displayName = paramBiome.getDefinition().displayName();
                BiomeType archetype = paramBiome.getDefinition().type();
                long worldSeed = world.getSeed();

                int chunkX = x >> 4;
                int chunkZ = z >> 4;
                ZoneStorage storage = ZoneStorage.get(world);
                ZoneType effectiveZone = storage.getOrAssignZone(world, chunkX, chunkZ, archetype);

                // For the display name, use the zone name — UNLESS the zone is
                // TUNG, in which case the biome's own ColorScheme drives the visuals.
                // A WHITE-schemed forest in a TUNG zone should say "White Forest",
                // not "Tung Forest", because the player sees white everything.
                String visualName;
                if (effectiveZone == ZoneType.TUNG) {
                    ColorScheme scheme = paramBiome.getDefinition().colorScheme();
                    visualName = (scheme != null) ? scheme.displayName() : "Tung";
                } else {
                    visualName = effectiveZone.displayName();
                }
                String subBiomeName = buildSubBiomeName(displayName, visualName);

                StringBuilder overlay = new StringBuilder();
                overlay.append("Sub-biome: ").append(subBiomeName);
                // if (effectiveZone != ZoneType.TUNG) {
                //     overlay.append(" [").append(effectiveZone.displayName()).append("]");
                // }

                if (effectiveZone.generatesFire()) {
                    overlay.append(" [FIRE]");
                }
                if (effectiveZone.suppressesHostileMobs()) {
                    overlay.append(" [PEACEFUL]");
                }
                if (effectiveZone.isHybrid()) {
                    overlay.append(" [MIXED]");
                }
                if (effectiveZone.spawnsMooshrooms()) {
                    overlay.append(" [MOOSHROOMS]");
                }

                event.getLeft().add(overlay.toString());

                float[] terrain = new float[2];
                BicTerrainNoise.getTerrainValues(worldSeed, x, z, terrain);
                event.getLeft().add(String.format("Terrain: h=%.2f v=%.2f", terrain[0], terrain[1]));
            }
        }
    }

    /**
     * Builds the sub-biome display name by replacing the "Tung" prefix in the
     * biome's archetype name with the local zone type name.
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
            String suffix = archetypeName.substring(5);
            return zoneName + " " + suffix;
        }
        return zoneName + " " + archetypeName;
    }
}
