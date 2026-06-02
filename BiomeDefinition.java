package com.bicbiomecraft.data;

import java.util.List;

public record BiomeDefinition(
    String id,
    String displayName,
    String[] consolidatedFrom,
    BiomeType type,
    int skyColor,
    float temperature,
    float rainfall,
    boolean enableSnow,
    boolean disableRain,
    int treesPerChunk,
    int flowersPerChunk,
    int grassPerChunk,
    int deadBushPerChunk,
    int mushroomsPerChunk,
    int reedsPerChunk,
    int clayPerChunk,
    int waterLilyPerChunk,
    int cactiPerChunk,
    String surfaceBlockA,
    String surfaceBlockB,
    String treeGeneratorId,
    String[] terrainProfileIds,
    List<SpawnEntry> monsterSpawns,
    List<SpawnEntry> creatureSpawns,
    List<SpawnEntry> waterCreatureSpawns,
    ColorScheme colorScheme
) {
    public record SpawnEntry(
        String entityId,
        int weight,
        int minGroupSize,
        int maxGroupSize
    ) {}
}
