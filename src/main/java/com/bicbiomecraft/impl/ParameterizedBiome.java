package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.util.HashMap;
import java.util.Map;

/**
 * Parameterized biome for Forge 1.20.1.
 *
 * Migrated from 1.18.2:
 * - Registry.BIOME_REGISTRY -> Registries.BIOME
 * - setRegistryName() removed -> registration handled by RegisterEvent in ModBiomes
 * - Biome.BiomeCategory removed -> biome categorization is now tag-based
 * - Biome.Precipitation: SNOW/RAIN/NONE still exist but BiomeBuilder.precipitation()
 *   changed: hasPrecipitation(boolean) replaces precipitation(Precipitation)
 * - BiomeGenerationSettings.Builder now takes PlainBiomeGenerationSettings.InLookup
 * - Entity spawns wired from BiomeDefinition spawn lists
 */
public class ParameterizedBiome {
    private final BiomeDefinition definition;
    private final TerrainProfile profile;
    private final Biome biome;
    private final ResourceKey<Biome> registryKey;
    private final boolean zoneVariationEnabled;
    private static final ChromaticColorProvider CHROMATIC_PROVIDER = new ChromaticColorProvider(0.007);
    private static final Map<ResourceKey<Biome>, ParameterizedBiome> METADATA = new HashMap<>();
    private static final Map<Biome, ParameterizedBiome> BIOME_METADATA = new HashMap<>();

    public ParameterizedBiome(int biomeId, BiomeDefinition definition, TerrainProfile profile) {
        this.definition = definition; this.profile = profile;
        this.zoneVariationEnabled = shouldEnableZoneVariation(definition);
        String regName = definition.id().replace("bicbiome:","")+"_"+profile.id();
        this.registryKey = ResourceKey.create(Registries.BIOME, new ResourceLocation(BicBiomeCraft.MODID, regName));
        this.biome = buildBiome(definition, profile);
        METADATA.put(registryKey, this); BIOME_METADATA.put(biome, this);
    }

    private static Biome buildBiome(BiomeDefinition definition, TerrainProfile profile) {
        boolean hasPrecipitation = !(definition.disableRain() && !definition.enableSnow() && definition.temperature() >= 0.15F);
        int grassColor = definition.grassColor() != -1 ? definition.grassColor() : 0x99FFFF;
        BiomeSpecialEffects.Builder ambience = new BiomeSpecialEffects.Builder()
            .waterColor(4159204).waterFogColor(329011).fogColor(12638463)
            .skyColor(getSkyColor(definition.temperature()))
            .grassColorOverride(grassColor).foliageColorOverride(scaleColor(grassColor, 0.90));
        MobSpawnSettings.Builder spawns = new MobSpawnSettings.Builder();
        addSpawns(spawns, definition);
        BiomeGenerationSettings.PlainBuilder generation = new BiomeGenerationSettings.PlainBuilder();
        return new Biome.BiomeBuilder()
            .hasPrecipitation(hasPrecipitation)
            .temperature(definition.temperature())
            .downfall(definition.rainfall())
            .specialEffects(ambience.build())
            .mobSpawnSettings(spawns.build())
            .generationSettings(generation.build())
            .build();
    }
    /**
     * Adds mob spawns from BiomeDefinition to the MobSpawnSettings builder.
     * Maps entity IDs from the data layer to registered EntityType instances.
     */
    private static void addSpawns(MobSpawnSettings.Builder spawns, BiomeDefinition definition) {
        if (definition.monsterSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.monsterSpawns()) {
                net.minecraft.world.entity.EntityType<?> type = resolveEntityType(entry.entityId());
                if (type != null) {
                    spawns.addSpawn(net.minecraft.world.entity.MobCategory.MONSTER,
                        new MobSpawnSettings.SpawnerData(type, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
                }
            }
        }
        if (definition.creatureSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.creatureSpawns()) {
                net.minecraft.world.entity.EntityType<?> type = resolveEntityType(entry.entityId());
                if (type != null) {
                    spawns.addSpawn(net.minecraft.world.entity.MobCategory.CREATURE,
                        new MobSpawnSettings.SpawnerData(type, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
                }
            }
        }
        if (definition.waterCreatureSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.waterCreatureSpawns()) {
                net.minecraft.world.entity.EntityType<?> type = resolveEntityType(entry.entityId());
                if (type != null) {
                    spawns.addSpawn(net.minecraft.world.entity.MobCategory.WATER_CREATURE,
                        new MobSpawnSettings.SpawnerData(type, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
                }
            }
        }
    }

    /**
     * Maps data-layer entity IDs to registered EntityType instances.
     * Handles both mod entities (bicbiome:*) and vanilla entities (minecraft:*).
     */
    private static net.minecraft.world.entity.EntityType<?> resolveEntityType(String entityId) {
        if (entityId == null) return null;
        // Mod entities
        if ("bicbiome:tung_monster".equals(entityId)) return ModEntities.TUNG_MONSTER;
        if ("bicbiome:tung_soul_eater".equals(entityId)) return ModEntities.TUNG_SOUL_EATER;
        if ("bicbiome:tung_boss".equals(entityId)) return ModEntities.TUNG_BOSS;
        if ("bicbiome:wonderer".equals(entityId)) return ModEntities.WONDERER;
        if ("bicbiome:ninja".equals(entityId)) return ModEntities.NINJA;
        // Vanilla entities
        if ("minecraft:zombie_pigman".equals(entityId)) return net.minecraft.world.entity.EntityType.ZOMBIFIED_PIGLIN;
        if ("minecraft:ghast".equals(entityId)) return net.minecraft.world.entity.EntityType.GHAST;
        if ("minecraft:magma_cube".equals(entityId)) return net.minecraft.world.entity.EntityType.MAGMA_CUBE;
        // Unknown entity
        System.err.println("[BicBiomeCraft] WARNING: Unknown entity ID for biome spawn: " + entityId);
        return null;
    }

    private static int getSkyColor(float temperature) {
        float t = temperature / 3.0F; t = Math.max(-1.0F, Math.min(1.0F, t));
        return Mth.hsvToRgb(0.62222224F - t * 0.05F, 0.5F + t * 0.1F, 1.0F);
    }

    public static int getColorForZone(ZoneType zone, BiomeDefinition def) {
        if (zone == ZoneType.TUNG) {
            if (def.grassColor()!=-1) return def.grassColor();
            ColorScheme scheme = def.colorScheme();
            if (scheme!=null&&!scheme.isDynamic()&&scheme.baseColor()!=-1) return scheme.baseColor();
        }
        return zone.grassColor();
    }
    public static int applyBrightnessJitter(int color, int x, int z) {
        long hash=((long)x*6364136223846793005L)^((long)z*1442695040888963407L);
        hash=hash*6364136223846793005L+1442695040888963407L;
        double jitter=0.88+0.24*((double)(hash>>>1)/(double)Long.MAX_VALUE);
        return scaleColor(color, jitter);
    }
    static int scaleColor(int color, double factor) {
        int r=Math.min(255,Math.max(0,(int)(((color>>16)&0xFF)*factor)));
        int g=Math.min(255,Math.max(0,(int)(((color>>8)&0xFF)*factor)));
        int b=Math.min(255,Math.max(0,(int)((color&0xFF)*factor)));
        return (r<<16)|(g<<8)|b;
    }
    public static ZoneType resolveZone(Level world, long worldSeed, int blockX, int blockZ, BiomeType archetype) {
        if (world!=null) { int cx=blockX>>4,cz=blockZ>>4; ZoneStorage storage=ZoneStorage.get(world);
            ZoneType stored=storage.getZone(cx,cz); if(stored!=null)return stored;
            return storage.getOrAssignZone(world,cx,cz,archetype); }
        return ZoneResolver.getZone(worldSeed,blockX,blockZ,archetype);
    }
    private static boolean shouldEnableZoneVariation(BiomeDefinition def) {
        ColorScheme scheme=def.colorScheme(); return scheme!=ColorScheme.NETHER&&scheme!=ColorScheme.DEAD;
    }
    private static final String[] CHROMATIC_TREE_FAMILIES = {"blue","green","red","yellow","orange","purple","green","tung","purple","orange"};

    public BiomeDefinition getDefinition() { return definition; }
    public TerrainProfile getProfile() { return profile; }
    public boolean isZoneVariationEnabled() { return zoneVariationEnabled; }
    public Biome getBiome() { return biome; }
    public ResourceKey<Biome> getRegistryKey() { return registryKey; }
    public static ParameterizedBiome getByKey(ResourceKey<Biome> key) { return METADATA.get(key); }
    public static ParameterizedBiome getByBiome(Biome biome) { return BIOME_METADATA.get(biome); }
}
