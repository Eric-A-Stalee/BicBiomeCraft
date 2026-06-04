package com.bicbiomecraft.data;

import java.util.List;

public final class BiomeDefinition {
    private final String id;
    private final String displayName;
    private final String[] consolidatedFrom;
    private final BiomeType type;
    private final int skyColor;
    private final float temperature;
    private final float rainfall;
    private final boolean enableSnow;
    private final boolean disableRain;
    private final int treesPerChunk;
    private final int flowersPerChunk;
    private final int grassPerChunk;
    private final int deadBushPerChunk;
    private final int mushroomsPerChunk;
    private final int reedsPerChunk;
    private final int clayPerChunk;
    private final int waterLilyPerChunk;
    private final int cactiPerChunk;
    private final String surfaceBlockA;
    private final String surfaceBlockB;
    private final String treeGeneratorId;
    private final String[] terrainProfileIds;
    private final List<SpawnEntry> monsterSpawns;
    private final List<SpawnEntry> creatureSpawns;
    private final List<SpawnEntry> waterCreatureSpawns;
    private final ColorScheme colorScheme;
    private final int grassColor;

    public BiomeDefinition(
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
            ColorScheme colorScheme,
            int grassColor) {
        this.id = id;
        this.displayName = displayName;
        this.consolidatedFrom = consolidatedFrom;
        this.type = type;
        this.skyColor = skyColor;
        this.temperature = temperature;
        this.rainfall = rainfall;
        this.enableSnow = enableSnow;
        this.disableRain = disableRain;
        this.treesPerChunk = treesPerChunk;
        this.flowersPerChunk = flowersPerChunk;
        this.grassPerChunk = grassPerChunk;
        this.deadBushPerChunk = deadBushPerChunk;
        this.mushroomsPerChunk = mushroomsPerChunk;
        this.reedsPerChunk = reedsPerChunk;
        this.clayPerChunk = clayPerChunk;
        this.waterLilyPerChunk = waterLilyPerChunk;
        this.cactiPerChunk = cactiPerChunk;
        this.surfaceBlockA = surfaceBlockA;
        this.surfaceBlockB = surfaceBlockB;
        this.treeGeneratorId = treeGeneratorId;
        this.terrainProfileIds = terrainProfileIds;
        this.monsterSpawns = monsterSpawns;
        this.creatureSpawns = creatureSpawns;
        this.waterCreatureSpawns = waterCreatureSpawns;
        this.colorScheme = colorScheme;
        this.grassColor = grassColor;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public String[] consolidatedFrom() { return consolidatedFrom; }
    public BiomeType type() { return type; }
    public int skyColor() { return skyColor; }
    public float temperature() { return temperature; }
    public float rainfall() { return rainfall; }
    public boolean enableSnow() { return enableSnow; }
    public boolean disableRain() { return disableRain; }
    public int treesPerChunk() { return treesPerChunk; }
    public int flowersPerChunk() { return flowersPerChunk; }
    public int grassPerChunk() { return grassPerChunk; }
    public int deadBushPerChunk() { return deadBushPerChunk; }
    public int mushroomsPerChunk() { return mushroomsPerChunk; }
    public int reedsPerChunk() { return reedsPerChunk; }
    public int clayPerChunk() { return clayPerChunk; }
    public int waterLilyPerChunk() { return waterLilyPerChunk; }
    public int cactiPerChunk() { return cactiPerChunk; }
    public String surfaceBlockA() { return surfaceBlockA; }
    public String surfaceBlockB() { return surfaceBlockB; }
    public String treeGeneratorId() { return treeGeneratorId; }
    public String[] terrainProfileIds() { return terrainProfileIds; }
    public List<SpawnEntry> monsterSpawns() { return monsterSpawns; }
    public List<SpawnEntry> creatureSpawns() { return creatureSpawns; }
    public List<SpawnEntry> waterCreatureSpawns() { return waterCreatureSpawns; }
    public ColorScheme colorScheme() { return colorScheme; }
    public int grassColor() { return grassColor; }

    public static final class SpawnEntry {
        private final String entityId;
        private final int weight;
        private final int minGroupSize;
        private final int maxGroupSize;

        public SpawnEntry(String entityId, int weight, int minGroupSize, int maxGroupSize) {
            this.entityId = entityId;
            this.weight = weight;
            this.minGroupSize = minGroupSize;
            this.maxGroupSize = maxGroupSize;
        }

        public String entityId() { return entityId; }
        public int weight() { return weight; }
        public int minGroupSize() { return minGroupSize; }
        public int maxGroupSize() { return maxGroupSize; }
    }
}
