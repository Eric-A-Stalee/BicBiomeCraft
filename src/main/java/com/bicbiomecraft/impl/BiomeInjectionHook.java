package com.bicbiomecraft.impl;

import com.bicbiomecraft.data.BiomeDefinition;
import com.bicbiomecraft.data.BiomeDefinitions;
import com.bicbiomecraft.data.BiomeType;
import com.bicbiomecraft.data.TerrainProfile;
import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class BiomeInjectionHook {

    private static final Logger LOGGER = LogManager.getLogger("BicBiomeCraft");

    private BiomeInjectionHook() {}

    public static void init() {
        com.bicbiomecraft.biomefix.BiomeInjectionAPI.register(BiomeInjectionHook::injectBiomes);
    }

    public static void injectBiomes(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer) {
        LOGGER.info("BiomeInjectionHook.injectBiomes() called by coremod");

        int count = 0;

        for (BiomeDefinition def : BiomeDefinitions.REGISTERED_ARCHETYPES) {
            BiomeType type = def.type();
            String baseName = def.id().replace("bicbiome:", "");

            String baseRegName = baseName + "_" + type.baseProfile().id();
            ResourceKey<Biome> baseKey = ResourceKey.create(Registries.BIOME,
                new ResourceLocation(BicBiomeCraft.MODID, baseRegName));
            Climate.ParameterPoint baseParams = getClimateParameters(type, false);
            try {
                consumer.accept(Pair.of(baseParams, baseKey));
                count++;
            } catch (Exception e) {
                LOGGER.error("Failed to inject biome {}: {}", baseRegName, e.getMessage());
            }

            if (type.hillsProfile() != null && hasHillsProfile(def)) {
                String hillsRegName = baseName + "_" + type.hillsProfile().id();
                ResourceKey<Biome> hillsKey = ResourceKey.create(Registries.BIOME,
                    new ResourceLocation(BicBiomeCraft.MODID, hillsRegName));
                Climate.ParameterPoint hillsParams = getClimateParameters(type, true);
                try {
                    consumer.accept(Pair.of(hillsParams, hillsKey));
                    count++;
                } catch (Exception e) {
                    LOGGER.error("Failed to inject hills biome {}: {}", hillsRegName, e.getMessage());
                }
            }
        }

        LOGGER.info("Coremod hook: injected {} biomes into OverworldBiomeBuilder", count);
    }

    private static boolean hasHillsProfile(BiomeDefinition def) {
        String[] profiles = def.terrainProfileIds();
        if (profiles == null) return false;
        for (String p : profiles) {
            if ("hills".equals(p)) return true;
        }
        return false;
    }

    private static Climate.ParameterPoint getClimateParameters(BiomeType type, boolean isHills) {
        Climate.Parameter temperature;
        Climate.Parameter humidity;
        Climate.Parameter continentalness;
        Climate.Parameter erosion;
        Climate.Parameter weirdness;
        long offset;

        Climate.Parameter inland = Climate.Parameter.span(0.03f, 1.0f);
        Climate.Parameter coastal = Climate.Parameter.span(-0.19f, 0.03f);
        Climate.Parameter flat = Climate.Parameter.span(-1.0f, -0.375f);
        Climate.Parameter moderate = Climate.Parameter.span(-0.375f, 0.05f);
        Climate.Parameter rough = Climate.Parameter.span(0.05f, 0.45f);
        Climate.Parameter veryRough = Climate.Parameter.span(0.45f, 1.0f);
        Climate.Parameter surface = Climate.Parameter.point(0.0f);
        Climate.Parameter fullRange = Climate.Parameter.span(-1.0f, 1.0f);
        // Weirdness halves used to DE-DUPLICATE variant pairs that would
        // otherwise declare identical ParameterPoints (see NOTE below) —
        // ONLY for boxes isolated from the crowded moderate-erosion band
        // (MOUNTAIN; DEATH/WASTELAND use narrower custom bands). The two
        // halves tile fullRange exactly, so a pair split across them claims
        // the same region as the original undivided box.
        Climate.Parameter weirdLow = Climate.Parameter.span(-1.0f, 0.0f);
        Climate.Parameter weirdHigh = Climate.Parameter.span(0.0f, 1.0f);

        offset = 0L;

        switch (type) {
            case GRASSLAND:
                temperature = Climate.Parameter.span(-0.25f, 0.60f);
                humidity = Climate.Parameter.span(-1.0f, -0.1f);
                continentalness = inland;
                erosion = isHills ? moderate : Climate.Parameter.span(0.05f, 1.0f);
                weirdness = fullRange;
                break;
            case FOREST:
                temperature = Climate.Parameter.span(-0.22f, 0.55f);
                humidity = Climate.Parameter.span(-0.1f, 0.25f); // was 0.3: narrow slightly, cede humid edge to jungle/swamp
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                // Duplicate-point caveat: FOREST-hills and MEADOW-hills share
                // T/H/C and both use moderate erosion, so they declare
                // IDENTICAL points and only one (sforest_hills) can ever win.
                // Splitting this box along weirdness was MEASURED to reshuffle
                // the whole crowded moderate-erosion band (RTree rebuild
                // flipped unrelated ties: swinter_hills 2.59->4.55%,
                // gswamp_hills 1.08->3.29%, sforest_hills 3.22->0.23%), so the
                // box is left untouched; BiomePrevalenceFilter.VARIANT_ROTATION
                // delivers meadow_hills from sforest_hills' wins post-selection
                // (zero RTree impact).
                weirdness = fullRange;
                break;
            case JUNGLE:
                temperature = Climate.Parameter.span(0.15f, 1.0f); // was 0.2: widen into temperate for more presence
                humidity = Climate.Parameter.span(0.0f, 1.0f); // was 0.1: widen into moderate humidity
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case MEGA_JUNGLE:
                temperature = Climate.Parameter.span(0.15f, 1.0f); // was 0.2: match JUNGLE lower bound
                humidity = Climate.Parameter.span(0.3f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case SWAMP:
                temperature = Climate.Parameter.span(-0.15f, 0.55f);
                humidity = Climate.Parameter.span(0.1f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : veryRough;
                weirdness = fullRange;
                break;
            case HILLS:
                temperature = Climate.Parameter.span(-0.45f, 0.2f);
                humidity = Climate.Parameter.span(-0.35f, 0.1f);
                continentalness = inland;
                erosion = moderate;
                // Duplicate-point caveat: erosion has no isHills branch, so
                // base and hills variants declare IDENTICAL points and only
                // ghills_surface can ever win. Splitting this box was MEASURED
                // to reshuffle the crowded moderate-erosion band (ghills
                // collapsed 1.87->0.19% total and unrelated biomes moved by
                // whole points), so the box is left untouched;
                // BiomePrevalenceFilter.VARIANT_ROTATION delivers
                // ghills_hills_moderate post-selection instead.
                weirdness = fullRange;
                break;
            case MOUNTAIN:
                temperature = Climate.Parameter.span(-0.45f, 0.2f);
                humidity = Climate.Parameter.span(-0.35f, 0.1f);
                continentalness = inland;
                erosion = flat;
                // De-dup: same no-isHills-branch duplicate as HILLS (diag:
                // tmountain_surface won 0/243, hills_dramatic took all).
                weirdness = isHills ? weirdHigh : weirdLow;
                break;
            case DESERT_MOUNTAIN:
                temperature = Climate.Parameter.span(0.55f, 1.0f);
                humidity = Climate.Parameter.span(-1.0f, -0.25f); // was -0.35: widen dry band for more presence
                continentalness = inland;
                erosion = isHills ? flat : moderate;
                weirdness = fullRange;
                break;
            case GEOMETRIC_PILLAR:
                temperature = Climate.Parameter.span(-0.15f, 0.2f);
                humidity = Climate.Parameter.span(-0.1f, 0.1f);
                continentalness = inland;
                erosion = flat;
                // De-dup: PILLAR and TRIANGLE used to share one case and so
                // declared IDENTICAL points. Their former W[0.4..1] band is
                // split between them. (Both remain climate-shadowed by
                // tmountain — they generate via the reserved-cell mechanism —
                // but two distinct biomes must not declare one point.)
                weirdness = Climate.Parameter.span(0.4f, 0.7f);
                break;
            case GEOMETRIC_TRIANGLE:
                temperature = Climate.Parameter.span(-0.15f, 0.2f);
                humidity = Climate.Parameter.span(-0.1f, 0.1f);
                continentalness = inland;
                erosion = flat;
                weirdness = Climate.Parameter.span(0.7f, 1.0f);
                break;
            case DEATH:
                temperature = Climate.Parameter.span(0.55f, 1.0f);
                humidity = Climate.Parameter.span(-1.0f, -0.35f);
                continentalness = inland;
                erosion = veryRough;
                // De-dup: no isHills branch existed, so death_surface and
                // death_hills_dramatic declared IDENTICAL points and the
                // hills variant could never win. Split the former
                // W[-1..-0.4] band: surface keeps the outer half, hills the
                // inner. (The box itself is near-zero-measure in real noise;
                // real presence comes from reserved cells.)
                weirdness = isHills
                    ? Climate.Parameter.span(-0.7f, -0.4f)
                    : Climate.Parameter.span(-1.0f, -0.7f);
                break;
            case ISLAND:
                temperature = Climate.Parameter.span(0.2f, 1.0f);
                humidity = Climate.Parameter.span(-0.1f, 0.3f);
                continentalness = Climate.Parameter.span(-0.25f, 0.05f); // was coastal [-0.19,0.03]: widen for more coastal presence
                erosion = veryRough;
                // Duplicate-point caveat: no isHills branch, identical points,
                // only fisland_island can win. Splitting this box was MEASURED
                // to LOSE most of the pair's coastal ties to vanilla
                // (beach/mangrove_swamp; pair total 0.10->0.04%), so the box
                // is left untouched; BiomePrevalenceFilter.VARIANT_ROTATION
                // delivers fisland_hills_gentle post-selection instead.
                weirdness = fullRange;
                break;
            case MEADOW:
                temperature = Climate.Parameter.span(-0.25f, 0.60f);
                humidity = Climate.Parameter.span(-0.15f, 0.35f);
                continentalness = inland;
                erosion = isHills ? moderate : veryRough;
                // MEADOW-hills duplicates FOREST-hills (see the FOREST case);
                // delivered by VARIANT_ROTATION, box left untouched.
                weirdness = fullRange;
                break;
            case SAVANNA:
                temperature = Climate.Parameter.span(0.2f, 1.0f);
                humidity = Climate.Parameter.span(-1.0f, -0.1f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case WASTELAND:
                temperature = Climate.Parameter.span(0.55f, 1.0f);
                humidity = Climate.Parameter.span(-1.0f, -0.1f);
                continentalness = inland;
                erosion = rough;
                // De-dup: no isHills branch existed, so wland_surface and
                // wland_hills_moderate declared IDENTICAL points. Split the
                // former W[-1..-0.2] band. (Both halves remain climate-
                // shadowed by tung_savanna_surface — real presence comes from
                // reserved cells, which now rotate surface/hills variants.)
                weirdness = isHills
                    ? Climate.Parameter.span(-0.6f, -0.2f)
                    : Climate.Parameter.span(-1.0f, -0.6f);
                break;
            case GLACIER:
                temperature = Climate.Parameter.span(-1.0f, -0.45f);
                humidity = Climate.Parameter.span(-1.0f, 0.1f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case RAINFOREST:
                temperature = Climate.Parameter.span(0.15f, 0.60f); // was [0.2,0.55]: widen T band for more presence
                humidity = Climate.Parameter.span(0.3f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            case ALL_TREES:
                temperature = Climate.Parameter.span(-0.15f, 0.55f);
                humidity = Climate.Parameter.span(0.1f, 1.0f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = Climate.Parameter.span(0.05f, 1.0f); // was 0.2: widen for more presence
                break;
            case WINTER:
                temperature = Climate.Parameter.span(-0.55f, -0.28f);
                humidity = Climate.Parameter.span(-0.35f, 0.3f);
                continentalness = inland;
                erosion = isHills ? moderate : rough;
                weirdness = fullRange;
                break;
            default:
                temperature = fullRange;
                humidity = fullRange;
                continentalness = inland;
                erosion = moderate;
                weirdness = fullRange;
                break;
        }

        // NOTE on prevalence: do NOT try to thin biomes by shrinking these
        // climate boxes. Vanilla's parameter list tiles the whole overworld at
        // fitness 0, so our entries only generate by winning exact-fitness
        // TIES, and Climate.RTree tie-breaking is a build-order artifact —
        // empirically all-or-nothing per box shape (census: a 35%-weirdness
        // band collapsed ghills 5.50% -> 0.14%, and the pre-gated DEATH/
        // WASTELAND/GEOMETRIC archetypes sit at ~0% for the same reason).
        // Partial prevalence is handled post-selection by
        // BiomePrevalenceFilter (world-load biome source wrapper).
        //
        // NOTE on duplicates (BBC_BIOMEDIAG finding): two entries that declare
        // the IDENTICAL ParameterPoint have equal fitness at every target, so
        // the RTree tie-break permanently silences one of them — dead
        // registered content. Two fixes exist, chosen per pair by MEASURED
        // census impact:
        //
        // 1. PARTITION (used for MOUNTAIN, DEATH, WASTELAND, the GEOMETRIC
        //    pair): split the duplicated box into two disjoint weirdness
        //    halves whose union is exactly the original box. For any target,
        //    min(fitness(halfA), fitness(halfB)) == fitness(original box), so
        //    the pair as a unit claims the same region as before. BUT the
        //    RTree is rebuilt around the new leaves and exact-fitness-0 tie
        //    winners are a structure artifact, so partitions are only safe
        //    for boxes whose ties are with themselves/vanilla in sparse
        //    regions — verified by census (tmountain pair sum conserved).
        //
        // 2. VARIANT_ROTATION in BiomePrevalenceFilter (used for HILLS,
        //    FOREST/MEADOW-hills, ISLAND): leave the climate list bit-for-bit
        //    unchanged and swap a seeded 50% of the WINNING twin's cells to
        //    the silenced sibling after biome resolution. Zero RTree impact —
        //    partitioning these crowded moderate-erosion/coastal boxes was
        //    measured to reshuffle unrelated biomes by whole percentage
        //    points (swinter_hills 2.59->4.55%, gswamp_hills 1.08->3.29%,
        //    sforest_hills 3.22->0.23%) or lose the pair's ties to vanilla
        //    (fisland 0.10->0.04%).
        return new Climate.ParameterPoint(temperature, humidity, continentalness,
            erosion, surface, weirdness, offset);
    }
}
