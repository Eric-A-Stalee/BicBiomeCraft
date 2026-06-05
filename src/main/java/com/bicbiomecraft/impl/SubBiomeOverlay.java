package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

@OnlyIn(Dist.CLIENT)
public class SubBiomeOverlay {
    @SubscribeEvent
    public void onRenderDebugText(RenderGameOverlayEvent.Text event) {
        Minecraft mc=Minecraft.getInstance();
        if (mc.options.renderDebug && mc.player!=null && mc.level!=null) {
            Player player=mc.player; Level world=mc.level;
            int x=Mth.floor(player.getX()),y=Mth.floor(player.getY()),z=Mth.floor(player.getZ());
            Biome biome=world.getBiome(new BlockPos(x,0,z)).value();
            ParameterizedBiome paramBiome=ParameterizedBiome.getByBiome(biome);
            if (paramBiome!=null) {
                String displayName=paramBiome.getDefinition().displayName();
                BiomeType archetype=paramBiome.getDefinition().type();
                long worldSeed=0L;
                int cx=x>>4,cz=z>>4;
                ZoneStorage storage=ZoneStorage.get(world);
                ZoneType effectiveZone=storage.getOrAssignZone(world,cx,cz,archetype);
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
