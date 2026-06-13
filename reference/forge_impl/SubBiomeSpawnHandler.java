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
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

/**
 * Spawn handler for Forge 1.19.4.
 *
 * Migrated from 1.18.2:
 * - EntityJoinWorldEvent -> EntityJoinLevelEvent
 * - LivingSpawnEvent.CheckSpawn -> MobSpawnEvent.FinalizeSpawn
 *   (CheckSpawn removed; use FinalizeSpawn with setSpawnCancelled)
 * - event.getWorld() -> event.getLevel()
 * - Key-based ParameterizedBiome lookup (JSON biomes can't match by identity)
 */
public class SubBiomeSpawnHandler {
    private static ParameterizedBiome lookupPB(net.minecraft.core.Holder<Biome> holder) {
        var keyOpt = holder.unwrapKey();
        return keyOpt.isPresent() ? ParameterizedBiome.getByKey(keyOpt.get()) : null;
    }

    @SubscribeEvent
    public void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getEntity()==null||event.getLevel()==null) return;
        net.minecraft.world.level.LevelAccessor iworld=event.getLevel();
        if (!(iworld instanceof Level)) return;
        Level world=(Level)iworld;
        int x=Mth.floor(event.getX()),z=Mth.floor(event.getZ());
        ParameterizedBiome pb=lookupPB(world.getBiome(new BlockPos(x,64,z)));
        if (pb==null) return;
        int cx=x>>4,cz=z>>4; ZoneStorage storage=ZoneStorage.get(world);
        ZoneType zone=storage.getOrAssignZone(world,cx,cz,pb.getDefinition().type());
        if (zone.suppressesHostileMobs()&&isHostileMob(event.getEntity())) { event.setSpawnCancelled(true); return; }
        if (isNetherMob(event.getEntity())) {
            if (!zone.spawnsNetherMobs()) { event.setSpawnCancelled(true); }
            else if (event.getEntity() instanceof Ghast && zone==ZoneType.NETHER_HYBRID) { event.setSpawnCancelled(true); }
            return;
        }
        if (event.getEntity() instanceof MushroomCow) { if (!zone.spawnsMooshrooms()) event.setSpawnCancelled(true); return; }
    }
    private static boolean isNetherMob(net.minecraft.world.entity.Entity entity) {
        return entity instanceof ZombifiedPiglin||entity instanceof MagmaCube||entity instanceof Ghast;
    }
    private static boolean isHostileMob(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.monster.Monster||entity instanceof Ghast||entity instanceof MagmaCube||entity instanceof net.minecraft.world.entity.monster.Slime;
    }
    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel()==null||event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof MushroomCow)) return;
        int x=Mth.floor(event.getEntity().getX()),z=Mth.floor(event.getEntity().getZ());
        ParameterizedBiome pb=lookupPB(event.getLevel().getBiome(new BlockPos(x,64,z)));
        if (pb==null||!pb.isZoneVariationEnabled()) return;
        int cx=x>>4,cz=z>>4; ZoneStorage storage=ZoneStorage.get(event.getLevel());
        ZoneType zone=storage.getOrAssignZone(event.getLevel(),cx,cz,pb.getDefinition().type());
        if (!zone.spawnsMooshrooms()) event.setCanceled(true);
    }
}
