package com.bicbiomecraft.impl;

import com.bicbiomecraft.color.ChromaticColorProvider;
import com.bicbiomecraft.data.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.HashMap;
import java.util.Map;

/**
 * Parameterized biome METADATA for Forge 1.19.4.
 *
 * Migrated from 1.18.2 — this class no longer constructs a Biome object:
 * - 1.19.3+ biomes are per-world datapack registry entries loaded from JSON
 *   (data/bicbiomecraft/worldgen/biome/*.json, emitted by BiomeJsonGenerator with
 *   the exact values 1.18.2's buildBiome() used: water 4159204 / waterFog 329011 /
 *   fog 12638463, temperature-derived sky color, grassColorOverride + 0.90-scaled
 *   foliage, definition spawn lists).
 * - Object-identity lookups (getByBiome) can never match JSON-loaded biome
 *   instances, so all lookups are key-based (getByKey via Holder.unwrapKey()).
 * - Biome.BiomeCategory was removed in 1.19 -> categorization is tag-based.
 *
 * Everything zone-related (color resolution, jitter, zone lookup) is unchanged.
 */
public class ParameterizedBiome {
    private final BiomeDefinition definition;
    private final TerrainProfile profile;
    private final ResourceKey<Biome> registryKey;
    private final boolean zoneVariationEnabled;
    private static final ChromaticColorProvider CHROMATIC_PROVIDER = new ChromaticColorProvider(0.007);
    private static final Map<ResourceKey<Biome>, ParameterizedBiome> METADATA = new HashMap<>();

    public ParameterizedBiome(int biomeId, BiomeDefinition definition, TerrainProfile profile) {
        this.definition = definition; this.profile = profile;
        this.zoneVariationEnabled = shouldEnableZoneVariation(definition);
        String regName = definition.id().replace("bicbiome:","")+"_"+profile.id();
        this.registryKey = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, regName));
        METADATA.put(registryKey, this);
    }

    public static int getColorForZone(ZoneType zone, BiomeDefinition def) {
        if (zone == ZoneType.TUNG) {
            // USER DECISION (playtest 2026-06-12): when the TUNG zone inherits a
            // real scheme variant (the placed block is e.g. white_grass_block),
            // the identity color is that variant's REGISTERED block color — the
            // definition's custom grassColor int does NOT override it ("we'll
            // pass on the blue tinted grass in a white zone"). Ground and plants
            // both use this color, so they keep matching. Deliberate deviation
            // from the extracted 1.18.2 3-tier order for scheme-variant biomes.
            ZoneType variant = getTungGrassZone(def);
            if (variant != ZoneType.TUNG) return variant.grassColor();
            // Tung-variant biomes (TUNG/NETHER/GLASS/DEAD/CHROMATIC schemes):
            // original 1.18.2 3-tier fallback unchanged — custom grassColor
            // (e.g. tung_meadow's green) -> scheme baseColor -> tung cyan.
            if (def.grassColor()!=-1) return def.grassColor();
            ColorScheme scheme = def.colorScheme();
            if (scheme!=null&&!scheme.isDynamic()&&scheme.baseColor()!=-1) return scheme.baseColor();
        }
        return zone.grassColor();
    }

    /**
     * TUNG zones inherit the biome's color identity (same principle as
     * ZoneDecorationFeature's getDefinitionTreeFamily for TUNG-zone trees):
     * maps the definition's ColorScheme to the matching registered grass zone,
     * so TUNG-zone surfaces in a scheme-colored biome place that scheme's
     * grass block instead of cyan tung grass. Schemes with no grass variant
     * (TUNG, NETHER, GLASS, DEAD, CHROMATIC) keep TUNG.
     */
    public static ZoneType getTungGrassZone(BiomeDefinition def) {
        ColorScheme scheme = def.colorScheme();
        if (scheme == null) return ZoneType.TUNG;
        switch (scheme) {
            case PURPLE: return ZoneType.PURPLE;
            case BLUE:   return ZoneType.BLUE;
            case GREEN:  return ZoneType.GREEN;
            case ORANGE: return ZoneType.ORANGE;
            case RED:    return ZoneType.RED;
            case YELLOW: return ZoneType.YELLOW;
            case WHITE:  return ZoneType.WHITE;
            default:     return ZoneType.TUNG;
        }
    }

    /** Registered-block map key for {@link #getTungGrassZone}. */
    public static String getTungGrassVariant(BiomeDefinition def) {
        return getTungGrassZone(def).name().toLowerCase();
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
    /**
     * Resolves a zone for an already-classified archetype. Client and render
     * callers take the read-only path and never create assignment/dirty state.
     */
    public static ZoneType resolveZone(Level world, long worldSeed, int blockX, int blockZ, BiomeType archetype) {
        if (world != null) {
            int cx = blockX >> 4;
            int cz = blockZ >> 4;
            ZoneStorage storage = ZoneStorage.get(world);
            if (storage != null) {
                return storage.resolveZoneReadOnly(worldSeed, cx, cz, archetype);
            }
        }
        return ZoneResolver.getZone(worldSeed, blockX, blockZ, archetype);
    }
    private static boolean shouldEnableZoneVariation(BiomeDefinition def) {
        ColorScheme scheme=def.colorScheme(); return scheme!=ColorScheme.NETHER&&scheme!=ColorScheme.DEAD;
    }
    private static final String[] CHROMATIC_TREE_FAMILIES = {"blue","green","red","yellow","orange","purple","green","tung","purple","orange"};

    public BiomeDefinition getDefinition() { return definition; }
    public TerrainProfile getProfile() { return profile; }
    public boolean isZoneVariationEnabled() { return zoneVariationEnabled; }
    public ResourceKey<Biome> getRegistryKey() { return registryKey; }
    public static ParameterizedBiome getByKey(ResourceKey<Biome> key) { return METADATA.get(key); }
}
