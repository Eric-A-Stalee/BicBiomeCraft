package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.*;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
        this.registryKey = ResourceKey.create(Registry.BIOME_REGISTRY, new ResourceLocation(BicBiomeCraft.MODID, regName));
        this.biome = buildBiome(definition, profile);
        this.biome.setRegistryName(BicBiomeCraft.MODID, regName);
        METADATA.put(registryKey, this); BIOME_METADATA.put(biome, this);
    }

    private static Biome buildBiome(BiomeDefinition definition, TerrainProfile profile) {
        Biome.Precipitation precipitation;
        if (definition.enableSnow() || definition.temperature() < 0.15F) precipitation = Biome.Precipitation.SNOW;
        else if (definition.disableRain()) precipitation = Biome.Precipitation.NONE;
        else precipitation = Biome.Precipitation.RAIN;
        int grassColor = definition.grassColor() != -1 ? definition.grassColor() : 0x99FFFF;
        BiomeSpecialEffects.Builder ambience = new BiomeSpecialEffects.Builder()
            .waterColor(4159204).waterFogColor(329011).fogColor(12638463)
            .skyColor(getSkyColor(definition.temperature()))
            .grassColorOverride(grassColor).foliageColorOverride(scaleColor(grassColor, 0.90));
        MobSpawnSettings.Builder spawns = new MobSpawnSettings.Builder();
        addSpawnEntries(spawns, definition.monsterSpawns(), MobCategory.MONSTER);
        addSpawnEntries(spawns, definition.creatureSpawns(), MobCategory.CREATURE);
        addSpawnEntries(spawns, definition.waterCreatureSpawns(), MobCategory.WATER_CREATURE);
        BiomeGenerationSettings.Builder generation = new BiomeGenerationSettings.Builder();
        return new Biome.BiomeBuilder()
            .precipitation(precipitation)
            .biomeCategory(mapToCategory(definition.type()))
            .temperature(definition.temperature())
            .downfall(definition.rainfall())
            .specialEffects(ambience.build())
            .mobSpawnSettings(spawns.build())
            .generationSettings(generation.build())
            .build();
    }

    /**
     * Resolves entity IDs from BiomeDefinition spawn entries to EntityType instances
     * and adds them to the MobSpawnSettings builder.
     *
     * Handles ID remapping:
     *   - "bicbiome:" prefix -> "bicbiomecraft:" (mod namespace)
     *   - "minecraft:zombie_pigman" -> "minecraft:zombified_piglin" (renamed in 1.16)
     */
    private static void addSpawnEntries(MobSpawnSettings.Builder builder,
            List<BiomeDefinition.SpawnEntry> entries, MobCategory category) {
        if (entries == null || entries.isEmpty()) return;
        for (BiomeDefinition.SpawnEntry entry : entries) {
            EntityType<?> entityType = resolveEntityType(entry.entityId());
            if (entityType != null) {
                builder.addSpawn(category, new MobSpawnSettings.SpawnerData(
                    entityType, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
            }
        }
    }

    /** ID remapping table for entities renamed between MC versions */
    private static final Map<String, String> ENTITY_ID_REMAP = new HashMap<>();
    static {
        ENTITY_ID_REMAP.put("minecraft:zombie_pigman", "minecraft:zombified_piglin");
    }

    private static EntityType<?> resolveEntityType(String entityId) {
        if (entityId == null) return null;
        // Apply version remaps
        String remapped = ENTITY_ID_REMAP.get(entityId);
        if (remapped != null) entityId = remapped;
        // Normalize "bicbiome:" to "bicbiomecraft:" (data layer uses short prefix)
        if (entityId.startsWith("bicbiome:")) {
            entityId = BicBiomeCraft.MODID + ":" + entityId.substring("bicbiome:".length());
        }
        ResourceLocation rl = new ResourceLocation(entityId);
        EntityType<?> type = ForgeRegistries.ENTITIES.getValue(rl);
        if (type == null || type == EntityType.PIG) {
            // ForgeRegistries returns PIG as default for unknown IDs
            if (!"minecraft:pig".equals(entityId)) {
                System.err.println("[BicBiomeCraft] WARNING: Entity not found for spawn: " + entityId);
                return null;
            }
        }
        return type;
    }
    private static int getSkyColor(float temperature) {
        float t = temperature / 3.0F; t = Math.max(-1.0F, Math.min(1.0F, t));
        return Mth.hsvToRgb(0.62222224F - t * 0.05F, 0.5F + t * 0.1F, 1.0F);
    }
    private static Biome.BiomeCategory mapToCategory(BiomeType type) {
        switch (type) {
            case JUNGLE: case MEGA_JUNGLE: case RAINFOREST: return Biome.BiomeCategory.JUNGLE;
            case FOREST: case ALL_TREES: return Biome.BiomeCategory.FOREST;
            case SWAMP: return Biome.BiomeCategory.SWAMP;
            case DESERT_MOUNTAIN: return Biome.BiomeCategory.DESERT;
            case SAVANNA: return Biome.BiomeCategory.SAVANNA;
            case GLACIER: case WINTER: return Biome.BiomeCategory.ICY;
            case ISLAND: return Biome.BiomeCategory.BEACH;
            case DEATH: return Biome.BiomeCategory.NETHER;
            default: return Biome.BiomeCategory.PLAINS;
        }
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
