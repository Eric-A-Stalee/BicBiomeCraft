# Forward Port Plan: mc/1.18.2 → 1.19.4 → 1.20.1

## Approach

**Diff-based, not checklist-based.** The agent runs `git diff mc/1.19.4..mc/1.18.2`
to find EVERY changed file, then ports each one. No assumptions about what changed —
the diff is the source of truth.

## Sequence

1. Commit all uncommitted mc/1.18.2 work
2. Port mc/1.18.2 → mc/1.19.4 (build + in-game verify before proceeding)
3. Port mc/1.19.4 → mc/1.20.1 (build + in-game verify)

Each step is sequential — never parallel across branches.

## What's on mc/1.18.2

Accumulated across sessions 5-6+:

### Biome Injection (session 5-6)
- `BiomeInjectionHook.java` — static hook called by coremod, all 19 archetypes with climate params
- `biome_injection_transformer.js` — JS coremod patching OverworldBiomeBuilder.addBiomes()
- `coremods.json` — coremod registration
- `BiomeSourceInjector.java` — shelved reflection approach (keep as reference)
- Biome registration via RegistryEvent + BiomeManager.addBiome()

### Terrain Noise (session 6)
- `TerrainNoiseInjector.java` — wraps NoiseRouter.finalDensity via reflection + Unsafe
- `BicTerrainNoise.java` — updated thresholds, abs(noise) mapping, trimodal 22/41/36
- Custom `BicTerrainDensityFunction` using tanh surface shaping

### Zone System (session 5-6)
- `ZoneSurfaceFeature.java` — per-column surface replacement, heightmap-based probes
- `ZoneDecorationFeature.java` — per-position biome check for trees, chunk-level for vegetation
- `ZoneWorldGenHandler.java` — BiomeLoadingEvent feature injection + structure injection
- Per-position `lookupPB()` at surface height (not hardcoded y=64)

### Tinted Grass Blocks (session 6)
- `ParameterizedGrassBlock.java` — extends GrassBlock with zone tint + MaterialColor
- Registration in ModBlocks + ModItems
- Blockstate JSONs, loot tables (silk touch → self, otherwise → dirt)
- Surface feature places zone-specific grass instead of vanilla grass_block

### Rendering (session 5-6)
- `ClientProxy.java` — 64x32 model baking for V7.0 entity textures
- Zone-aware grass/foliage color handlers (client-side ZoneStorage + noise fallback)
- `TintedBlockModelLoader.java` — TextureStitchEvent.Pre for huge sapling atlas registration
- Render layers for clouds (translucent + noOcclusion)

### Clouds (session 6)
- `CloudBlock.java` — noOcclusion() added
- Height raised to y=192-232 (from 90-150)
- Density reduced to 0.2-0.5 (from 0.6-1.4)

### Structures (session 5-6)
- 12 structure tag JSON files in data/minecraft/tags/worldgen/biome/has_structure/
- `StructureAffinity.java` data enum
- `StructureTagGenerator.java`
- BiomeType.structureAffinities field

### Fixes (session 5-6)
- Ore generation: 10 veins/chunk, size 5, Y range -64 to 72
- Leaf loot tables: any_of → alternative (31 files)
- Plant/moss loot tables: 6 new drop-self tables
- Plant/moss BlockItem registration in ModItems
- Moss textures copied from 1.16.5
- Tree soil check: added tung_grass/tung_dirt to isSoilBlock()
- Far-chunk fix: removed +8 offset from all decoration positions
- SubBiomeOverlay: biome lookup at surface height

### Entities (session 4-6)
- EntityEvilMob base class
- Entity rendering: HumanoidModel with 64x32 LayerDefinition
- Flying model suppression (soul eater, boss)
- RenderBicBiomeMob, RenderTurret, RenderProjectile

## API Differences to Watch

### 1.18.2 → 1.19.4
- `RenderGameOverlayEvent` may be replaced with `RegisterGuiOverlaysEvent`
- `ItemBlockRenderTypes` deprecated → use block model JSON renderType
- SRG name for `OverworldBiomeBuilder.addBiomes()` changes — check mappings
- `NoiseGeneratorSettings` record fields may differ
- `BiomeLoadingEvent` may be modified or replaced
- `WorldEvent.Load/Unload` → check event class names

### 1.19.4 → 1.20.1
- `ResourceLocation` constructor changes (no direct string constructor)
- Registry API changes (BuiltinRegistries reorganized)
- Potential `BiomeLoadingEvent` removal (replaced by data-driven approach)
- `ForgeRegistries` changes

## Verification Checklist (per version)

- [ ] Build succeeds (zero errors)
- [ ] Game launches without crash
- [ ] Biome injection log: "injected 36 biomes"
- [ ] Terrain noise log: "Injected terrain noise into NoiseRouter"
- [ ] Biomes appear in worldgen (F3 shows our biome names)
- [ ] Zone surfaces render (glass on glaciers, netherrack on nether zones)
- [ ] Trees generate in our biomes
- [ ] Grass color matches zone
- [ ] Entities render with correct textures
- [ ] Clouds at high altitude, translucent
- [ ] Structures spawn (stronghold, mineshaft at minimum)
