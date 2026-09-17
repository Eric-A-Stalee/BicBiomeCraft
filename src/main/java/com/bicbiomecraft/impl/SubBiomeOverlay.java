package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.ZoneType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

import java.util.Optional;

/**
 * Debug overlay for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - RenderGameOverlayEvent.Text removed -> CustomizeGuiOverlayEvent.DebugText
 *   (fires only while the F3 screen is showing, so no renderDebug check needed)
 * - Biome probe at surface height band (y=64) — 1.18+ biomes are 3D
 * - Key-based ParameterizedBiome lookup (JSON biomes can't match by identity)
 * - Terrain readout uses the cached world seed (matches server noise)
 */
@OnlyIn(Dist.CLIENT)
public class SubBiomeOverlay {
    @SubscribeEvent
    public void onRenderDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        Minecraft mc=Minecraft.getInstance();
        if (mc.player!=null && mc.level!=null) {
            Player player=mc.player; Level world=mc.level;
            int x=Mth.floor(player.getX()),y=Mth.floor(player.getY()),z=Mth.floor(player.getZ());
            // The actual player-height biome is the relevant tall-world
            // diagnostic, not the old fixed y=64 slice.
            Holder<Biome> holder=world.getBiome(new BlockPos(x,y,z));
            ParameterizedBiome paramBiome=null;
            Optional<ResourceKey<Biome>> keyOpt=holder.unwrapKey();
            if (keyOpt.isPresent()) paramBiome=ParameterizedBiome.getByKey(keyOpt.get());
            if (paramBiome!=null) {
                String displayName=paramBiome.getDefinition().displayName();
                BiomeType archetype=paramBiome.getDefinition().type();
                int cx=x>>4,cz=z>>4;
                ZoneStorage storage=ZoneStorage.get(world);
                long worldSeed=ZoneStorage.getCachedWorldSeed();
                ZoneType effectiveZone=storage != null
                    ? storage.resolveZoneReadOnly(worldSeed,cx,cz,archetype)
                    : com.bicbiomecraft.data.ZoneResolver.getZone(worldSeed,x,z,archetype);
                String visualName;
                if (effectiveZone==ZoneType.TUNG) { ColorScheme scheme=paramBiome.getDefinition().colorScheme(); visualName=(scheme!=null)?scheme.displayName():"Tung"; }
                else visualName=effectiveZone.displayName();
                String subBiomeName=buildSubBiomeName(displayName,visualName);
                StringBuilder overlay=new StringBuilder();
                overlay.append("Sub-biome: ").append(subBiomeName).append(" [").append(effectiveZone.displayName()).append("]");
                if (effectiveZone.generatesFire()) overlay.append(" [FIRE]");
                if (effectiveZone.suppressesHostileMobs()) overlay.append(" [PEACEFUL]");
                if (effectiveZone.isHybrid()) overlay.append(" [MIXED]");
                if (effectiveZone.spawnsMooshrooms()) overlay.append(" [MOOSHROOMS]");
                event.getLeft().add(overlay.toString());
                float[] terrain=new float[2]; BicTerrainNoise.getTerrainValues(worldSeed,x,z,terrain);
                event.getLeft().add(String.format("Terrain: h=%.2f v=%.2f",terrain[0],terrain[1]));
            }
        }
    }
    private static String buildSubBiomeName(String archetypeName, String zoneName) {
        if (archetypeName.startsWith("Tung ")) return zoneName+" "+archetypeName.substring(5);
        return zoneName+" "+archetypeName;
    }
}
