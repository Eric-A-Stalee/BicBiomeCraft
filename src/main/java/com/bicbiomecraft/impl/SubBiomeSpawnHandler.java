package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.ZoneType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.BlockPos;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

public class SubBiomeSpawnHandler {
    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntity()==null||event.getWorld()==null) return;
        net.minecraft.world.level.LevelAccessor iworld=event.getWorld();
        if (!(iworld instanceof Level)) return;
        Level world=(Level)iworld;
        int x=Mth.floor(event.getX()),z=Mth.floor(event.getZ());
        Biome biome=world.getBiome(new BlockPos(x,0,z)).value();
        ParameterizedBiome pb=ParameterizedBiome.getByBiome(biome);
        if (pb==null) return;
        int cx=x>>4,cz=z>>4; ZoneStorage storage=ZoneStorage.get(world);
        ZoneType zone=storage.getOrAssignZone(world,cx,cz,pb.getDefinition().type());
        if (zone.suppressesHostileMobs()&&isHostileMob(event.getEntity())) { event.setResult(Event.Result.DENY); return; }
        if (isNetherMob(event.getEntity())) {
            if (!zone.spawnsNetherMobs()) { event.setResult(Event.Result.DENY); }
            else if (event.getEntity() instanceof Ghast && zone==ZoneType.NETHER_HYBRID) { event.setResult(Event.Result.DENY); }
            return;
        }
        if (event.getEntity() instanceof MushroomCow) { if (!zone.spawnsMooshrooms()) event.setResult(Event.Result.DENY); return; }
    }
    private static boolean isNetherMob(net.minecraft.world.entity.Entity entity) {
        return entity instanceof ZombifiedPiglin||entity instanceof MagmaCube||entity instanceof Ghast;
    }
    private static boolean isHostileMob(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.monster.Monster||entity instanceof Ghast||entity instanceof MagmaCube||entity instanceof net.minecraft.world.entity.monster.Slime;
    }
    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld()==null||event.getWorld().isClientSide) return;
        if (!(event.getEntity() instanceof MushroomCow)) return;
        int x=Mth.floor(event.getEntity().getX()),z=Mth.floor(event.getEntity().getZ());
        Biome biome=event.getWorld().getBiome(new BlockPos(x,0,z)).value();
        ParameterizedBiome pb=ParameterizedBiome.getByBiome(biome);
        if (pb==null||!pb.isZoneVariationEnabled()) return;
        int cx=x>>4,cz=z>>4; ZoneStorage storage=ZoneStorage.get(event.getWorld());
        ZoneType zone=storage.getOrAssignZone(event.getWorld(),cx,cz,pb.getDefinition().type());
        if (!zone.spawnsMooshrooms()) event.setCanceled(true);
    }
}
