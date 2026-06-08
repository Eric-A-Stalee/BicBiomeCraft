# Agent Summary: Zone Worldgen System on mc/1.16.5

## Problem
On 1.16.5, `Biome` is final -- the 1.14.4/1.15.2 approach of subclassing `Biome` with `ParameterizedBiome extends Biome` and overriding `buildSurface()`, `decorate()`, `getGrassColor()`, `getFoliageColor()` does not work. Previous agents copied data layer and got it compiling, but zones had zero runtime effect. Biomes appeared with vanilla grass, no zone surfaces, no zone-colored trees, no zone decoration.

## Solution Architecture

Three new components replace the four `Biome` method overrides:

### 1. ZoneSurfaceBuilder (replaces buildSurface override)
- `ZoneSurfaceBuilder extends SurfaceBuilder<SurfaceBuilderConfig>`
- Reads ZoneStorage at each column during surface generation
- Places zone-appropriate surface blocks: netherrack for NETHER, glass for GLASS, quartz for CRYSTAL, mycelium for MUSHROOM, tung_grass/grass_block for cosmetic zones
- Handles hybrid zone mix noise (30-40% exotic surface in hybrid zones)
- Handles blend transitions between zones
- Falls back to biome definition's native surface blocks for non-zone biomes

### 2. ZoneDecorationFeature (replaces decorate override)
- `ZoneDecorationFeature extends Feature<NoFeatureConfig>`
- Full port of ALL decoration logic from 1.15.2 ParameterizedBiome.decorate():
  - Zone-aware tree generation (color from zone, shape from archetype, chromatic support)
  - Zone fire (NETHER/NETHER_HYBRID with per-position blend checking)
  - Crystal scatter (CRYSTAL/CRYSTAL_HYBRID: ice, packed ice, glowstone)
  - Mushroom decoration (MUSHROOM/MUSHROOM_HYBRID: giant + scatter)
  - Cloud generation (per zone type: TCL, PTCL, TTPCL, TRCL with noise-driven altitude)
  - Vegetation (flowers, tall grass, dead bushes, reeds, water lilies, cacti, mushrooms, mod plants, moss, vines)
  - Ore generation (8 custom ores, nether-zone gating for biome-gated ores)
  - Zone-gated mob spawning during decoration

### 3. Zone Color Handlers (replaces getGrassColor/getFoliageColor overrides)
- Registered via `ColorHandlerEvent.Block` in `ClientProxy.registerBlockColors()`
- Grass block color handler: checks if position is in a BicBiomeCraft biome, resolves zone via ZoneStorage, returns zone-appropriate color with brightness jitter
- Foliage color handler: same zone resolution for oak/birch/spruce/jungle/acacia/dark_oak leaves and vines
- Chromatic color support for CHROMATIC scheme biomes in TUNG zones

### Wiring: ZoneWorldGenHandler
- `ZoneWorldGenHandler` orchestrates registration:
  - SurfaceBuilder registered during `RegistryEvent.Register<SurfaceBuilder<?>>`
  - Feature registered during `RegistryEvent.Register<Feature<?>>`
  - ConfiguredSurfaceBuilder and ConfiguredFeature created during FMLCommonSetupEvent
  - BiomeLoadingEvent listener injects both into all `bicbiomecraft:*` biomes

## Critical Fix: Dynamic Registry Biome Lookup
In 1.16.5, dynamic registries recreate Biome instances at world load. The `ParameterizedBiome.getByBiome(Biome)` lookup was identity-based and would fail for dynamically-created instances. Fixed with a ResourceLocation-based fallback that caches results.

## Files Created
- `src/main/java/com/bicbiomecraft/impl/ZoneSurfaceBuilder.java` -- Custom surface builder
- `src/main/java/com/bicbiomecraft/impl/ZoneDecorationFeature.java` -- Custom decoration feature
- `src/main/java/com/bicbiomecraft/impl/ZoneWorldGenHandler.java` -- Registration + BiomeLoadingEvent handler

## Files Modified
- `src/main/java/com/bicbiomecraft/impl/ModWorldGen.java` -- Full ore gen implementation, delegates to ZoneWorldGenHandler
- `src/main/java/com/bicbiomecraft/impl/RegistrationHandler.java` -- Added SurfaceBuilder and Feature registry event handlers
- `src/main/java/com/bicbiomecraft/impl/ClientProxy.java` -- Added zone-aware grass/foliage color handlers
- `src/main/java/com/bicbiomecraft/impl/ParameterizedBiome.java` -- ResourceLocation-based biome lookup for dynamic registries

## Build Status
BUILD SUCCESSFUL, no errors, no warnings.

## What Should Work
1. Zone surfaces: netherrack/glass/quartz/mycelium in appropriate zones, tung_grass in cosmetic zones
2. Zone tree colors: trees match zone color (purple in PURPLE, nether in NETHER, etc.)
3. Zone grass/foliage color: per-position zone color visible on grass blocks and leaves
4. Zone decoration: fire in NETHER, crystal in CRYSTAL, mushrooms in MUSHROOM
5. Cloud generation: per zone type with noise-driven altitude
6. Vegetation: flowers, grass, reeds, dead bushes, mod plants, moss at correct heights
7. Custom ore generation with nether-zone gating
8. Zone-gated mob spawning

## Verification Needed
- In-game testing to verify BiomeLoadingEvent actually fires for our biomes and properly replaces the surface builder
- Verify that the ConfiguredSurfaceBuilder config replacement works (the surface builder receives our config, not the default GRASS config)
- Verify zone sync to client works for color rendering
- Verify tree generation with zone color selection
