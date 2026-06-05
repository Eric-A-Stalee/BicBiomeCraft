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
 * Adds the current sub-biome zone name to the F3 debug overlay.
 * Migrated to 1.16.5: getPosX/Y/Z -> getX/Y/Z, gameSettings -> options,
 * showDebugInfo -> renderDebug
 */
@OnlyIn(Dist.CLIENT)
public class SubBiomeOverlay {

    @SubscribeEvent
    public void onRenderDebugText(RenderGameOverlayEvent.Text event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.renderDebug && mc.player != null && mc.level != null) {
            PlayerEntity player = mc.player;
            World world = mc.level;

            int x = MathHelper.floor(player.getX());
            int y = MathHelper.floor(player.getY());
            int z = MathHelper.floor(player.getZ());

            Biome biome = world.getBiome(new net.minecraft.util.math.BlockPos(x, 0, z));
            ParameterizedBiome paramBiome = ParameterizedBiome.getByBiome(biome);

            if (paramBiome != null) {
                String displayName = paramBiome.getDefinition().displayName();
                BiomeType archetype = paramBiome.getDefinition().type();
                // Client-side seed: not directly available, use 0 for display
                long worldSeed = 0L;

                int chunkX = x >> 4;
                int chunkZ = z >> 4;
                ZoneStorage storage = ZoneStorage.get(world);
                ZoneType effectiveZone = storage.getOrAssignZone(world, chunkX, chunkZ, archetype);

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
                overlay.append(" [").append(effectiveZone.displayName()).append("]");

                if (effectiveZone.generatesFire()) overlay.append(" [FIRE]");
                if (effectiveZone.suppressesHostileMobs()) overlay.append(" [PEACEFUL]");
                if (effectiveZone.isHybrid()) overlay.append(" [MIXED]");
                if (effectiveZone.spawnsMooshrooms()) overlay.append(" [MOOSHROOMS]");

                event.getLeft().add(overlay.toString());

                float[] terrain = new float[2];
                BicTerrainNoise.getTerrainValues(worldSeed, x, z, terrain);
                event.getLeft().add(String.format("Terrain: h=%.2f v=%.2f", terrain[0], terrain[1]));
            }
        }
    }

    private static String buildSubBiomeName(String archetypeName, String zoneName) {
        if (archetypeName.startsWith("Tung ")) {
            String suffix = archetypeName.substring(5);
            return zoneName + " " + suffix;
        }
        return zoneName + " " + archetypeName;
    }
}
