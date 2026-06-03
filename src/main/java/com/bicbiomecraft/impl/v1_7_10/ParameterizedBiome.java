package com.bicbiomecraft.impl.v1_7_10;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.TerrainProfile;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * One biome class that handles all behavioral archetypes.
 * Parameters come from BiomeDefinition (behavior/content) and TerrainProfile (elevation).
 *
 * Color variation is handled at RENDER TIME:
 * - Biomes with ColorScheme.CHROMATIC use ChromaticColorProvider for position-based
 *   noise-driven color that varies smoothly across the landscape.
 * - All other biomes also use ChromaticColorProvider, fulfilling the design goal
 *   of having color variation come from the render system rather than from
 *   separate biome registrations per color.
 *
 * This replaces the old system of registering 54+ separate BiomeGen classes
 * (BiomeGenBlueGrass, BiomeGenYellowJungle, etc.) just for color differences.
 */
public class ParameterizedBiome extends BiomeGenBase {

    private final BiomeDefinition definition;
    private final TerrainProfile profile;

    /** Shared chromatic color provider instance for position-based color variation. */
    private static final ChromaticColorProvider CHROMATIC_COLORS = new ChromaticColorProvider();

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
            }
        }
        if (definition.creatureSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.creatureSpawns()) {
                // TODO: resolve entity class from entry.entityId()
            }
        }
        if (definition.waterCreatureSpawns() != null) {
            for (BiomeDefinition.SpawnEntry entry : definition.waterCreatureSpawns()) {
                // TODO: resolve entity class from entry.entityId()
            }
        }
    }

    /**
     * Returns the sky color for this biome.
     * Overrides the default temperature-based calculation with a fixed definition color.
     */
    @Override
    public int getSkyColorByTemp(float temp) {
        return definition.skyColor();
    }

    /**
     * Returns grass color based on world position using the chromatic color provider.
     * This replaces the need for separate biome registrations per color variant
     * (BlueGrass, GreenGrass, YellowGrass, etc.).
     *
     * For biomes with a fixed ColorScheme (non-CHROMATIC), we blend between
     * the scheme's base color and the chromatic noise for subtle variation.
     * For CHROMATIC biomes, full rainbow noise variation is used.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBiomeGrassColor(int x, int y, int z) {
        ColorScheme scheme = definition.colorScheme();
        if (scheme == null || scheme == ColorScheme.CHROMATIC) {
            // Full chromatic — position-based color from noise
            return CHROMATIC_COLORS.getGrassColor(0L, x, z);
        }
        // Blend: 70% scheme base color + 30% chromatic noise for subtle variation
        int baseColor = scheme.baseColor();
        int noiseColor = CHROMATIC_COLORS.getGrassColor(0L, x, z);
        return blendColors(baseColor, noiseColor, 0.3);
    }

    /**
     * Returns foliage color based on world position using the chromatic color provider.
     * Same approach as grass color but with offset noise for variety.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBiomeFoliageColor(int x, int y, int z) {
        ColorScheme scheme = definition.colorScheme();
        if (scheme == null || scheme == ColorScheme.CHROMATIC) {
            return CHROMATIC_COLORS.getFoliageColor(0L, x, z);
        }
        int baseColor = scheme.baseColor();
        int noiseColor = CHROMATIC_COLORS.getFoliageColor(0L, x, z);
        return blendColors(baseColor, noiseColor, 0.3);
    }

    /**
     * Blend two RGB colors by a factor t (0.0 = all c1, 1.0 = all c2).
     */
    private static int blendColors(int c1, int c2, double t) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (r << 16) | (g << 8) | b;
    }

    public BiomeDefinition getDefinition() {
        return definition;
    }

    public TerrainProfile getProfile() {
        return profile;
    }
}
