package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.ZoneType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.Optional;

/**
 * Debug overlay for Fabric 1.20.1.
 *
 * On Forge: CustomizeGuiOverlayEvent.DebugText (F3 screen only).
 * On Fabric: uses a simple HUD text overlay when F3 is active.
 *
 * Shows sub-biome name, zone type, terrain noise values, and zone flags.
 */
@Environment(EnvType.CLIENT)
public class SubBiomeOverlay {

    public static void register() {
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            if (!mc.options.renderDebug) return;

            // The F3 overlay is handled by vanilla's DebugScreenOverlay.
            // We can't easily append to it via HudRenderCallback.
            // Instead, we'll render our info at a fixed position.
            Player player = mc.player;
            Level world = mc.level;
            int x = Mth.floor(player.getX());
            int z = Mth.floor(player.getZ());

            Holder<Biome> holder = world.getBiome(new BlockPos(x, 64, z));
            ParameterizedBiome paramBiome = null;
            Optional<ResourceKey<Biome>> keyOpt = holder.unwrapKey();
            if (keyOpt.isPresent()) paramBiome = ParameterizedBiome.getByKey(keyOpt.get());

            if (paramBiome != null) {
                String displayName = paramBiome.getDefinition().displayName();
                BiomeType archetype = paramBiome.getDefinition().type();
                int cx = x >> 4, cz = z >> 4;
                ZoneStorage storage = ZoneStorage.get(world);
                ZoneType effectiveZone = storage.getOrAssignZone(world, cx, cz, archetype);

                String visualName;
                if (effectiveZone == ZoneType.TUNG) {
                    ColorScheme scheme = paramBiome.getDefinition().colorScheme();
                    visualName = (scheme != null) ? scheme.displayName() : "Tung";
                } else {
                    visualName = effectiveZone.displayName();
                }

                String subBiomeName = buildSubBiomeName(displayName, visualName);
                StringBuilder overlay = new StringBuilder();
                overlay.append("Sub-biome: ").append(subBiomeName)
                    .append(" [").append(effectiveZone.displayName()).append("]");
                if (effectiveZone.generatesFire()) overlay.append(" [FIRE]");
                if (effectiveZone.suppressesHostileMobs()) overlay.append(" [PEACEFUL]");
                if (effectiveZone.isHybrid()) overlay.append(" [MIXED]");
                if (effectiveZone.spawnsMooshrooms()) overlay.append(" [MOOSHROOMS]");

                long worldSeed = ZoneStorage.getCachedWorldSeed();
                float[] terrain = new float[2];
                BicTerrainNoise.getTerrainValues(worldSeed, x, z, terrain);
                String terrainLine = String.format("Terrain: h=%.2f v=%.2f", terrain[0], terrain[1]);

                // Render at right side of screen, below vanilla F3 text
                int screenW = mc.getWindow().getGuiScaledWidth();
                int y1 = 2;
                drawContext.drawString(mc.font, overlay.toString(), screenW - mc.font.width(overlay.toString()) - 2, y1, 0xFFFFFF);
                drawContext.drawString(mc.font, terrainLine, screenW - mc.font.width(terrainLine) - 2, y1 + 10, 0xAAAAAA);
            }
        });
    }

    private static String buildSubBiomeName(String archetypeName, String zoneName) {
        if (archetypeName.startsWith("Tung "))
            return zoneName + " " + archetypeName.substring(5);
        return zoneName + " " + archetypeName;
    }
}
