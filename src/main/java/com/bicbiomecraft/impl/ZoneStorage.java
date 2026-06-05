package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ZoneStorage extends SavedData {
    private static final String DATA_NAME = "bicbiomecraft_zones";
    private static final boolean DEBUG_FLOODFILL = Boolean.getBoolean("bicbiome.debug.floodfill");
    private final Map<Long, ZoneType> chunkZones = new ConcurrentHashMap<>();
    private static final int MAX_RADIUS = 32;
    private static final ZoneType[] ZONE_VALUES = ZoneType.values();
    private static final Map<String, ZoneType> ZONE_BY_NAME = new HashMap<>();
    static { for (ZoneType z : ZONE_VALUES) ZONE_BY_NAME.put(z.name(), z); }

    public ZoneStorage() { }
    public ZoneStorage(CompoundTag nbt) { load(nbt); }

    private static long key(int cx, int cz) { return ((long)cx<<32)|(cz&0xFFFFFFFFL); }
    private static int keyX(long key) { return (int)(key>>32); }
    private static int keyZ(long key) { return (int)(key&0xFFFFFFFFL); }

    public ZoneType getZone(int cx, int cz) { return chunkZones.get(key(cx,cz)); }
    public void setZone(int cx, int cz, ZoneType zone) { chunkZones.put(key(cx,cz), zone); setDirty(); }

    public ZoneType getOrAssignZone(Level world, int chunkX, int chunkZ, BiomeType archetype) {
        ZoneType existing = getZone(chunkX, chunkZ);
        if (existing != null) return existing;
        if (world.isClientSide) {
            int blockX=chunkX*16+8, blockZ=chunkZ*16+8;
            long seed = (world instanceof ServerLevel) ? ((ServerLevel)world).getSeed() : 0L;
            return ZoneResolver.getZone(seed, blockX, blockZ, archetype);
        }
        int blockX=chunkX*16+8, blockZ=chunkZ*16+8;
        long worldSeed = ((ServerLevel)world).getSeed();
        ZoneType zone = ZoneResolver.getZone(worldSeed, blockX, blockZ, archetype);
        ZoneType raceWinner = chunkZones.putIfAbsent(key(chunkX,chunkZ), zone);
        if (raceWinner != null) return raceWinner;
        setDirty();
        if (DEBUG_FLOODFILL) {
            long t0=System.nanoTime(); floodFillZone(world,chunkX,chunkZ,zone,archetype);
            long elapsed=System.nanoTime()-t0;
            if (elapsed > 500000) System.out.println("[BicBiome] floodFill took "+(elapsed/1000000.0)+"ms, zone="+zone);
        } else { floodFillZone(world,chunkX,chunkZ,zone,archetype); }
        return zone;
    }

    private void floodFillZone(Level world, int startX, int startZ, ZoneType zone, BiomeType archetype) {
        Queue<Long> queue = new LinkedList<>(); Set<Long> visited = new HashSet<>();
        long startKey = key(startX,startZ); queue.add(startKey); visited.add(startKey);
        int[][] directions = {{1,0},{-1,0},{0,1},{0,-1}};
        while (!queue.isEmpty()) {
            long current = queue.poll(); int cx=keyX(current), cz=keyZ(current);
            if (Math.abs(cx-startX)>MAX_RADIUS || Math.abs(cz-startZ)>MAX_RADIUS) continue;
            if (current!=startKey && chunkZones.containsKey(current)) continue;
            if (current!=startKey) {
                Biome biome = world.getBiome(new BlockPos(cx*16+8, 0, cz*16+8)).value();
                ParameterizedBiome pb = ParameterizedBiome.getByBiome(biome);
                if (pb==null||pb.getDefinition().type()!=archetype) continue;
                chunkZones.putIfAbsent(current, zone);
            }
            for (int[] dir:directions) { int nx=cx+dir[0],nz=cz+dir[1]; long nk=key(nx,nz);
                if (!visited.contains(nk)&&!chunkZones.containsKey(nk)) { visited.add(nk); queue.add(nk); }
            }
        }
        setDirty();
    }

    private void load(CompoundTag nbt) {
        chunkZones.clear(); if (!nbt.contains("chunkX")) return;
        int[] xs=nbt.getIntArray("chunkX"), zs=nbt.getIntArray("chunkZ");
        if (nbt.contains("zoneNames")) {
            String[] names=nbt.getString("zoneNames").split(";",-1);
            int count=Math.min(xs.length,Math.min(zs.length,names.length));
            for (int i=0;i<count;i++) { ZoneType z=ZONE_BY_NAME.get(names[i]); if(z!=null) chunkZones.put(key(xs[i],zs[i]),z); }
        } else if (nbt.contains("zone")) {
            int[] zones=nbt.getIntArray("zone"); int count=Math.min(xs.length,Math.min(zs.length,zones.length));
            for (int i=0;i<count;i++) { int o=zones[i]; if(o>=0&&o<ZONE_VALUES.length) chunkZones.put(key(xs[i],zs[i]),ZONE_VALUES[o]); }
        }
    }

    @Override @SuppressWarnings("unchecked")
    public CompoundTag save(CompoundTag nbt) {
        Map.Entry<Long,ZoneType>[] entries=chunkZones.entrySet().toArray(new Map.Entry[0]);
        int size=entries.length; int[] xs=new int[size],zs=new int[size]; StringBuilder names=new StringBuilder();
        for (int i=0;i<size;i++) { long k=entries[i].getKey(); xs[i]=keyX(k); zs[i]=keyZ(k); if(i>0)names.append(';'); names.append(entries[i].getValue().name()); }
        nbt.putIntArray("chunkX",xs); nbt.putIntArray("chunkZ",zs); nbt.putString("zoneNames",names.toString());
        return nbt;
    }

    public static ZoneStorage get(Level world) {
        if (world instanceof ServerLevel) {
            ServerLevel serverWorld = (ServerLevel)world;
            return serverWorld.getDataStorage().computeIfAbsent(ZoneStorage::new, ZoneStorage::new, DATA_NAME);
        }
        return getClientInstance();
    }
    private static ZoneStorage clientInstance;
    private static ZoneStorage getClientInstance() { if (clientInstance==null) clientInstance=new ZoneStorage(); return clientInstance; }
}
