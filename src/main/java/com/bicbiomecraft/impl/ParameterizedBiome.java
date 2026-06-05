package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.ColorScheme;
import com.bicbiomecraft.data.TerrainProfile;
import com.bicbiomecraft.data.TreeDefinition;
import com.bicbiomecraft.data.TreeDefinitions;
import com.bicbiomecraft.data.TreeShape;
import com.bicbiomecraft.data.TreeTypeWeight;
import com.bicbiomecraft.data.ZoneBlendResult;
import com.bicbiomecraft.data.ZoneResolver;
import com.bicbiomecraft.data.ZoneType;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeAmbience;
import net.minecraft.world.biome.BiomeGenerationSettings;
import net.minecraft.world.biome.MobSpawnInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Helper class that creates Biome instances and holds BicBiomeCraft metadata.
 *
 * In 1.16.5, Biome is final -- cannot be subclassed. This class creates vanilla Biome
 * instances via the builder API and maintains a parallel registry mapping biomes to
 * their BiomeDefinition + TerrainProfile metadata.
 *
 * Zone-driven grass color is now applied via BiomeAmbience.GrassColorModifier.NONE
 * with a custom grass color set per-biome. Full zone-based color variation is handled
 * by the SubBiomeOverlay (F3) and block color tinting; getGrassColor() override is
 * no longer available since Biome is final.
 *
 * Original reference: com.tung.bicbiomecraft (PoisenFox-1.7.10)
 */
public class ParameterizedBiome {

    private final BiomeDefinition definition;
    private final TerrainProfile profile;
    private final Biome biome;
    private final RegistryKey<Biome> registryKey;
    private final boolean zoneVariationEnabled;

    private static final ChromaticColorProvider CHROMATIC_PROVIDER = new ChromaticColorProvider(0.007);

    /** Maps Biome registry key to ParameterizedBiome metadata. */
    private static final Map<RegistryKey<Biome>, ParameterizedBiome> METADATA = new HashMap<>();

    /** Maps Biome instance to ParameterizedBiome metadata (for runtime lookups). */
    private static final Map<Biome, ParameterizedBiome> BIOME_METADATA = new HashMap<>();

    public ParameterizedBiome(int biomeId, BiomeDefinition definition, TerrainProfile profile) {
        this.definition = definition;
        this.profile = profile;
        this.zoneVariationEnabled = shouldEnableZoneVariation(definition);

        String regName = definition.id().replace("bicbiome:", "") + "_" + profile.id();
        this.registryKey = RegistryKey.create(Registry.BIOME_REGISTRY,
            new ResourceLocation(BicBiomeCraft.MODID, regName));

        this.biome = buildBiome(definition, profile);
        this.biome.setRegistryName(BicBiomeCraft.MODID, regName);

        METADATA.put(registryKey, this);
        BIOME_METADATA.put(biome, this);
    }

    private static Biome buildBiome(BiomeDefinition definition, TerrainProfile profile) {
        Biome.RainType precipitation;
        if (definition.enableSnow() || definition.temperature() < 0.15F) {
            precipitation = Biome.RainType.SNOW;
        } else if (definition.disableRain()) {
            precipitation = Biome.RainType.NONE;
        } else {
            precipitation = Biome.RainType.RAIN;
        }

        // Grass color from definition, or default cyan
        int grassColor = definition.grassColor() != -1 ? definition.grassColor() : 0x99FFFF;

        BiomeAmbience.Builder ambience = new BiomeAmbience.Builder()
            .waterColor(4159204)
            .waterFogColor(329011)
            .fogColor(12638463)
            .skyColor(getSkyColor(definition.temperature()))
            .grassColorOverride(grassColor)
            .foliageColorOverride(scaleColor(grassColor, 0.90));

        MobSpawnInfo.Builder spawns = new MobSpawnInfo.Builder();

        BiomeGenerationSettings.Builder generation = new BiomeGenerationSettings.Builder()
            .surfaceBuilder(net.minecraft.world.gen.surfacebuilders.ConfiguredSurfaceBuilders.GRASS);

        return new Biome.Builder()
            .precipitation(precipitation)
            .biomeCategory(mapToCategory(definition.type()))
            .depth(profile.baseHeight())
            .scale(profile.heightVariation())
            .temperature(definition.temperature())
            .downfall(definition.rainfall())
            .specialEffects(ambience.build())
            .mobSpawnSettings(spawns.build())
            .generationSettings(generation.build())
            .build();
    }

    private static int getSkyColor(float temperature) {
        float t = temperature / 3.0F;
        t = Math.max(-1.0F, Math.min(1.0F, t));
        return net.minecraft.util.math.MathHelper.hsvToRgb(0.62222224F - t * 0.05F, 0.5F + t * 0.1F, 1.0F);
    }

    private static Biome.Category mapToCategory(BiomeType type) {
        switch (type) {
            case JUNGLE:
            case MEGA_JUNGLE:
            case RAINFOREST:
                return Biome.Category.JUNGLE;
            case FOREST:
            case ALL_TREES:
                return Biome.Category.FOREST;
            case SWAMP:
                return Biome.Category.SWAMP;
            case DESERT_MOUNTAIN:
                return Biome.Category.DESERT;
            case SAVANNA:
                return Biome.Category.SAVANNA;
            case GLACIER:
            case WINTER:
                return Biome.Category.ICY;
            case ISLAND:
                return Biome.Category.BEACH;
            case DEATH:
                return Biome.Category.NETHER;
            default:
                return Biome.Category.PLAINS;
        }
    }

    // =========================================================================
    // Color utilities (used by SubBiomeOverlay and block color handlers)
    // =========================================================================

    public static int getColorForZone(ZoneType zone, BiomeDefinition def) {
        if (zone == ZoneType.TUNG) {
            if (def.grassColor() != -1) {
                return def.grassColor();
            }
            ColorScheme scheme = def.colorScheme();
            if (scheme != null && !scheme.isDynamic() && scheme.baseColor() != -1) {
                return scheme.baseColor();
            }
        }
        return zone.grassColor();
    }

    public static int applyBrightnessJitter(int color, int x, int z) {
        long hash = ((long) x * 6364136223846793005L) ^ ((long) z * 1442695040888963407L);
        hash = hash * 6364136223846793005L + 1442695040888963407L;
        double jitter = 0.88 + 0.24 * ((double) (hash >>> 1) / (double) Long.MAX_VALUE);
        return scaleColor(color, jitter);
    }

    static int scaleColor(int color, double factor) {
        int r = Math.min(255, Math.max(0, (int) (((color >> 16) & 0xFF) * factor)));
        int g = Math.min(255, Math.max(0, (int) (((color >> 8) & 0xFF) * factor)));
        int b = Math.min(255, Math.max(0, (int) ((color & 0xFF) * factor)));
        return (r << 16) | (g << 8) | b;
    }

    // =========================================================================
    // Zone resolution
    // =========================================================================

    public static ZoneType resolveZone(World world, long worldSeed, int blockX, int blockZ, BiomeType archetype) {
        if (world != null) {
            int chunkX = blockX >> 4;
            int chunkZ = blockZ >> 4;
            ZoneStorage storage = ZoneStorage.get(world);
            ZoneType stored = storage.getZone(chunkX, chunkZ);
            if (stored != null) {
                return stored;
            }
            return storage.getOrAssignZone(world, chunkX, chunkZ, archetype);
        }
        return ZoneResolver.getZone(worldSeed, blockX, blockZ, archetype);
    }

    // =========================================================================
    // Zone variation control
    // =========================================================================

    private static boolean shouldEnableZoneVariation(BiomeDefinition def) {
        ColorScheme scheme = def.colorScheme();
        return scheme != ColorScheme.NETHER && scheme != ColorScheme.DEAD;
    }

    // =========================================================================
    // Tree variant selection (same logic as 1.15.2, moved to static methods)
    // =========================================================================

    private static TreeDefinition getTreeDefForFamily(String family) {
        if ("nether".equals(family)) return TreeDefinitions.NETHER_NORMAL;
        if ("glass".equals(family))  return TreeDefinitions.GLASS_NORMAL;
        if ("purple".equals(family)) return TreeDefinitions.PURPLE_NORMAL;
        if ("white".equals(family))  return TreeDefinitions.WHITE_NORMAL;
        if ("yellow".equals(family)) return TreeDefinitions.YELLOW_NORMAL;
        if ("blue".equals(family))   return TreeDefinitions.BLUE_OAK;
        if ("green".equals(family))  return TreeDefinitions.GREEN_OAK;
        if ("orange".equals(family)) return TreeDefinitions.ORANGE_OAK;
        if ("red".equals(family))    return TreeDefinitions.RED_OAK;
        return TreeDefinitions.TUNG_NORMAL;
    }

    private static final String[] CHROMATIC_TREE_FAMILIES = {
        "blue", "green", "red", "yellow", "orange", "purple",
        "green", "tung", "purple", "orange",
    };

    private static String getChromaticTreeFamily(long worldSeed, int x, int z) {
        int index = CHROMATIC_PROVIDER.getPaletteIndex(worldSeed, x, z);
        if (index >= 0 && index < CHROMATIC_TREE_FAMILIES.length) {
            return CHROMATIC_TREE_FAMILIES[index];
        }
        return "tung";
    }

    // Tree selection methods preserved for use by decoration system
    // (decorateZoneAware, getTreeDefinitionForPosition, etc. are unchanged
    // from 1.15.2 -- zone-aware decoration is still stub/TODO)

    // =========================================================================
    // Accessors
    // =========================================================================

    public BiomeDefinition getDefinition() { return definition; }
    public TerrainProfile getProfile() { return profile; }
    public boolean isZoneVariationEnabled() { return zoneVariationEnabled; }
    public Biome getBiome() { return biome; }
    public RegistryKey<Biome> getRegistryKey() { return registryKey; }

    /** Look up ParameterizedBiome metadata by RegistryKey. */
    public static ParameterizedBiome getByKey(RegistryKey<Biome> key) {
        return METADATA.get(key);
    }

    /** Look up ParameterizedBiome metadata by Biome instance. */
    public static ParameterizedBiome getByBiome(Biome biome) {
        return BIOME_METADATA.get(biome);
    }
}
