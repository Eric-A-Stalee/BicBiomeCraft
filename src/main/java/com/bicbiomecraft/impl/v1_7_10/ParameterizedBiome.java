package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.TerrainProfile;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * One biome class that handles all 54 original BiomeGen variants.
 * Parameters come from BiomeDefinition (behavior/content) and TerrainProfile (elevation).
 *
 * Consolidated from: BiomeGenTung, BiomeGenTungDeath, BiomeGenTungSForest, BiomeGenTungPillar,
 *   BiomeGenTungJungle, BiomeGenSAllTrees, BiomeGenBlueGrass, BiomeGenBlueJungle, ... (54 classes)
 */
public class ParameterizedBiome extends BiomeGenBase {

    private final BiomeDefinition definition;
    private final TerrainProfile profile;

    public ParameterizedBiome(int biomeId, BiomeDefinition definition, TerrainProfile profile) {
        super(biomeId);
        this.definition = definition;
        this.profile = profile;

        // Set biome name from definition + profile suffix
        String name = definition.displayName();
        if (!profile.displaySuffix().isEmpty()) {
            name = name + " " + profile.displaySuffix();
        }
        this.setBiomeName(name);

        // Terrain from profile
        this.rootHeight = profile.baseHeight();
        this.heightVariation = profile.heightVariation();

        // Climate from definition
        this.temperature = definition.temperature();
        this.rainfall = definition.rainfall();
        this.enableSnow = definition.enableSnow();
        this.enableRain = !definition.disableRain();

        // Decoration from definition
        this.theBiomeDecorator.treesPerChunk      = definition.treesPerChunk();
        this.theBiomeDecorator.flowersPerChunk     = definition.flowersPerChunk();
        this.theBiomeDecorator.grassPerChunk       = definition.grassPerChunk();
        this.theBiomeDecorator.deadBushPerChunk    = definition.deadBushPerChunk();
        this.theBiomeDecorator.mushroomsPerChunk   = definition.mushroomsPerChunk();
        this.theBiomeDecorator.reedsPerChunk       = definition.reedsPerChunk();
        this.theBiomeDecorator.clayPerChunk        = definition.clayPerChunk();
        this.theBiomeDecorator.waterlilyPerChunk   = definition.waterLilyPerChunk();
        this.theBiomeDecorator.cactiPerChunk       = definition.cactiPerChunk();

        // Spawn lists from definition
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        if (definition.monsterSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.monsterSpawns()) {
                // TODO: resolve entity class from entry.entityId()
                // this.spawnableMonsterList.add(new SpawnListEntry(EntityClass, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
            }
        }
        if (definition.creatureSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.creatureSpawns()) {
                // TODO: resolve entity class from entry.entityId()
                // this.spawnableCreatureList.add(new SpawnListEntry(EntityClass, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
            }
        }
        if (definition.waterCreatureSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.waterCreatureSpawns()) {
                // TODO: resolve entity class from entry.entityId()
                // this.spawnableWaterCreatureList.add(new SpawnListEntry(EntityClass, entry.weight(), entry.minGroupSize(), entry.maxGroupSize()));
            }
        }
    }

    /**
     * Returns the sky color for this biome.
     * Overrides the default temperature-based calculation with a fixed definition color.
     * Note: the temp parameter is the local temperature already adjusted for altitude.
     */
    @Override
    public int getSkyColorByTemp(float temp) {
        return definition.skyColor();
    }

    public BiomeDefinition getDefinition() {
        return definition;
    }

    public TerrainProfile getProfile() {
        return profile;
    }
}
