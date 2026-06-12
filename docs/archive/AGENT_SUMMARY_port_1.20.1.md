# Agent Summary: Forward Port mc/1.19.4 → mc/1.20.1 (Task #35, Phase 2)

Scope: complete diff-based port of all mc/1.19.4 work (Phase 1 port + 17 follow-up
commits: coremod biome injection, BiomePrevalenceFilter, runtime data/resource packs,
zone grass identity, sapling art, dist split, dual-name reflection) onto the
mc/1.20.1 baseline (old original migration + session-3 propagation).
Source of truth: `git diff mc/1.20.1..mc/1.19.4` (281 files).

## Disposition log (recorded before code changes)

### KEEP (32) — 1.20.1 baseline state is the correct version-specific form
- `src/main/resources/pack.mcmeta` — pack_format 15. VERIFIED against
  DetectedVersion bytecode (forge-1.20.1-47.4.20 mapped jar):
  `bipush 15 / putfield resourcePackVersion` and `bipush 15 / putfield
  dataPackVersion` — both formats are 15 on 1.20.1, so the 1.19.4 split
  (`forge:server_data_pack_format: 12` + `pack_format: 13`) is obsolete.
- 31 leaf loot tables `data/bicbiomecraft/loot_tables/blocks/*_leaf.json` (M):
  numstat 1/1 each; the ONLY hunk is `minecraft:alternative` (1.19.4) vs
  `minecraft:any_of` (1.20.1 rename). Baseline already correct; verified no other
  content drift. (`mods.toml` is identical across branches — not in the diff.)

### DELETE (83) — dead on 1.19.4, removed here too
- `impl/ModDictionaries.java`, `impl/BicChunkProvider.java` (removed on 1.18.2
  in 055b246; tags/TerrainNoiseInjector supersede).
- `assets/bicbiomecraft/lang/en_US.lang` + `en_us.lang` (1.7.10-era relics; the
  JSON lang file is authoritative).
- 79 `assets/bicbiomecraft/recipes/*.json` — recipes under assets/ are dead since
  1.13; the identical files already live at `data/bicbiomecraft/recipes/` on this
  branch (Phase 1 finding).
- `docs/AGENT_SUMMARY_forward_port_1.20.1.md` — MOVED to `docs/archive/` (1.20.1-only
  historical doc; archive convention from 2befbd2), not deleted.

### PORT (verbatim from mc/1.19.4)
- **Data layer (5)**: BiomeDefinitions, BiomeType, MaterialDefinitions, ZoneType,
  StructureAffinity (new). Zero MC imports (re-verified after port).
- **docs/ tree** (M/A files): branch-shared docs synced to mc/1.19.4 state.
- **.gitignore** (adds .claude/worktrees/).
- **META-INF coremod (2)**: coremods.json + biome_injection_transformer.js —
  SRG target re-verified for 1.20.1 (see SRG findings below).
- **Resources**: atlases/blocks.json, 6 plant/moss blockstates + models,
  6 huge-sapling + 6 custom-sapling static models (block+item), 8 sapling/moss
  PNGs, biome modifiers (2), configured/placed features (4), forge tags (3),
  20 minecraft has_structure tags, 8 ore blasting recipes, 14 new loot tables
  (8 grass blocks + hamuraika/moss/moss2/reyuki/sajamila/yamariki — none use
  `minecraft:alternative`, verified), en_us.json.
- **Impl (verbatim)**: BicTerrainNoise, StructureTagGenerator, BiomeInjectionHook,
  ModBiomes, ZoneWorldGenHandler, ClientResourceJsonGenerator, RuntimeDataPack
  (Pack APIs shape-identical on Forge 1.20.1 — verified via javap, below),
  TerrainNoiseInjector + BiomePrevalenceFilter + DebugWorldGenDriver (all SRG ids
  carry over unchanged — verified, below), BiomeSourceInjector (shelved/unwired).

### ADAPT (1.19.4 content ported, API translated to 1.20.1)
- **Material → MapColor** (Material removed in 1.20): BicMossBlock, BicPlantBlock,
  CloudBlock, ParameterizedGrassBlock, ParameterizedHugeSaplingBlock,
  ParameterizedLeafBlock, ParameterizedLogBlock, ParameterizedOreBlock,
  ParameterizedSaplingBlock — block Properties built per the existing baseline
  1.20.1 adaptation, all 1.19.4 session content (noOcclusion, loot/soil behavior,
  tint logic) carried.
- **Entity#level() method** (field private since 1.20): EntityEvilMob, EntityTungBoss,
  EntityTungMonster, EntityTungSoulEater, EntityTungTurret, ParameterizedProjectile,
  + any `this.level` uses in handlers.
- **Creative tabs**: CreativeModeTabEvent.BuildContents (1.19.4) →
  BuildCreativeModeTabContentsEvent + getTabKey() == CreativeModeTabs.X (baseline
  pattern kept; 1.19.4 tab content — incl. tinted grass in NATURAL_BLOCKS — ported):
  RegistrationHandler, ModBlocks, ModItems, ParameterizedIngot.
- **BiomeJsonGenerator**: `"precipitation": "rain"/"snow"/"none"` →
  `"has_precipitation": true/false` (1.20 schema — verified against vanilla
  1.20.1 plains.json from client-extra.jar, quoted below).
- **Remaining impl** (BicBiomeCraft, ClientProxy, ClientRegistrationHandler,
  ClientZoneSync, SubBiomeOverlay, SubBiomeSpawnHandler, TintedBlockModelLoader,
  ZoneStorage, ZoneSurfaceFeature, ZoneDecorationFeature, ZoneSyncEventHandler,
  ZoneSyncHandler, ParameterizedBiome, ParameterizedTreeGenerator, ModWorldGen):
  ported as content; compile-driven translation for any 1.20.1 API drift, each
  adaptation listed in the table below.

## SRG / schema / pack-format findings (all verified against
`srg_to_official_1.20.1.tsrg`, mcp_config 1.20.1-20230612.114412, and the
forge-1.20.1-47.4.20 mapped jar via javap)

| Item | 1.19.4 | 1.20.1 | Evidence |
|---|---|---|---|
| OverworldBiomeBuilder.addBiomes | `m_187175_` | `m_187175_` UNCHANGED | tsrg 160196: `m_187175_ (Ljava/util/function/Consumer;)V addBiomes` |
| NoiseBasedChunkGenerator.settings | `f_64318_` | `f_64318_` UNCHANGED | tsrg 186216 under NoiseBasedChunkGenerator (186213) |
| NoiseGeneratorSettings.noiseRouter | `f_209353_` | `f_209353_` UNCHANGED | tsrg 186661 under NoiseGeneratorSettings (186656) |
| Holder$Reference.value | `f_205752_` | `f_205752_` UNCHANGED | tsrg 64668 under Holder$Reference (64664) |
| MultiNoiseBiomeSource.parameters() | `m_274409_` | `m_274409_` UNCHANGED | tsrg 160036: `m_274409_ ()...Climate$ParameterList; parameters` |
| ChunkGenerator.biomeSource | `f_62137_` | `f_62137_` UNCHANGED | tsrg 180533 under ChunkGenerator (180529) |
| NoiseGeneratorSettings record | 11 components, spawnTarget @5 | IDENTICAL | tsrg 186679-186690: `<init>(NoiseSettings, BlockState, BlockState, NoiseRouter, RuleSource, List, I, Z, Z, Z, Z)`, arg 5 = f_224370_ spawnTarget |
| addBiomes bytecode shape | debug early-return + final return | SAME shape | javap: `ifeq 12 ... 11: return ... 27: return` (last-RETURN insertion point valid) |
| Climate.ParameterPoint ctor | 6 Parameters + long | UNCHANGED | javap: `ParameterPoint(Parameter ×6, long)` |
| pack_format SERVER_DATA / CLIENT_RESOURCES | 12 / 13 | **15 / 15** | DetectedVersion bytecode: `bipush 15` → resourcePackVersion, `bipush 15` → dataPackVersion |
| Pack.create / Pack.Info | 9-arg create, Forge 5-arg Info | SHAPE-IDENTICAL | javap Pack: `create(String, Component, boolean, ResourcesSupplier, Info, PackType, Position, boolean, PackSource)`; `Info(Component, int, int, FeatureFlagSet, boolean)` |
| PackRepository.rebuildSelected | required force-insert | SAME | javap -c: `Pack.isRequired:()Z` → `Pack$Position.insert(...)` loop |
| MinecraftServer auto-add | shouldAddAutomatically | SAME | javap -c MinecraftServer: 1 reference to shouldAddAutomatically |
| Biome JSON schema | `"precipitation": "rain"` | `"has_precipitation": true` | vanilla 1.20.1 plains.json: `{'downfall': 0.4, 'has_precipitation': True, 'temperature': 0.8}` |
| Vanilla preset file | ships multi_noise_biome_source_parameter_list/overworld.json | SAME | zip entry list of minecraft_repo/versions/1.20.1/client-extra.jar |
| Loot condition | `minecraft:alternative` | `minecraft:any_of` | baseline loot tables already renamed; 1.19.4 sources use `alternative` in exactly the 31 leaf tables |

## API adaptations (1.19.4 mechanism → 1.20.1 mechanism)

The full compile-error list after the verbatim bulk port was 60 errors falling in
EXACTLY four categories (no surprises beyond the predicted cliffs):

| Area | 1.19.4 | 1.20.1 | Files |
|---|---|---|---|
| Block materials | `Properties.of(Material.X[, MaterialColor.Y])` | `Properties.of().mapColor(MapColor.Y)` (Material removed in 1.20; mirrors the baseline's existing adaptation; MapColor constants name-identical to MaterialColor — DH LOD mapping unchanged) | BicMossBlock, BicPlantBlock, CloudBlock (WOOL→mapColor SNOW per baseline), ParameterizedGrassBlock, ParameterizedHugeSaplingBlock, ParameterizedLeafBlock (LEAVES→PLANT per baseline), ParameterizedLogBlock, ParameterizedOreBlock, ParameterizedSaplingBlock |
| Entity level access | `this.level` / `player.level` (public field) | `this.level()` / `player.level()` (field private since 1.20) | EntityEvilMob, EntityTungBoss, EntityTungMonster, EntityTungSoulEater, EntityTungTurret, ParameterizedProjectile, ZoneSyncEventHandler |
| Creative tabs | `CreativeModeTabEvent.BuildContents` + `event.getTab() == CreativeModeTabs.X` | `BuildCreativeModeTabContentsEvent` + `event.getTabKey() == CreativeModeTabs.X` (tab constants are ResourceKeys in 1.20.1) — same tab contents incl. tinted grass in NATURAL_BLOCKS | RegistrationHandler |
| Material on BlockState | `state.getMaterial().isSolid()` | `state.isSolid()` | ZoneDecorationFeature (3 sites) |

**Confirmed NO adaptation needed (compiled + ran verbatim):** RuntimeDataPack
(Pack/Pack.Info/AddPackFindersEvent shape-identical), TerrainNoiseInjector +
BiomePrevalenceFilter + DebugWorldGenDriver (all SRG ids unchanged, record shapes
identical), BiomeInjectionHook (Climate.ParameterPoint unchanged), coremod JS
(m_187175_ unchanged; addBiomes keeps the debug-early-return + final-return shape),
BiomeJsonGenerator (`has_precipitation` landed in 1.19.4 itself — already correct
for 1.20.1), TintedBlockModelLoader, ClientProxy/ClientRegistrationHandler/
ClientZoneSync (dist split), SubBiomeOverlay (CustomizeGuiOverlayEvent.DebugText
exists on 1.20.1), ZoneSurfaceFeature, ParameterizedTreeGenerator, ModWorldGen,
ModBiomes, ModBlocks, ModItems, BicBiomeCraft, ZoneStorage, ZoneSyncHandler.

## Build result (VERIFIED in /home/eas/BicBiomeCraft-1.20.1-dev)

- `compileJava`: zero errors. Full `./build-dev.sh build`: **BUILD SUCCESSFUL**.
- Jar `bicbiomecraft-8.0.0-1.20.1.jar` verified to contain: META-INF/coremods.json,
  META-INF/biome_injection_transformer.js, BiomeInjectionHook.class,
  BiomePrevalenceFilter.class, RuntimeDataPack.class, TerrainNoiseInjector.class,
  atlases/blocks.json, both biome_modifier JSONs; contains **zero** static
  data/bicbiomecraft/worldgen/biome JSONs, **no** static has_zone_features.json,
  **zero** assets/recipes (127 recipes under data/); pack.mcmeta pack_format 15.

## Dedicated server verification (runServer, fresh world, seed 3856978937433817112)

Boot 1 (fresh world creation) — `Done (8.671s)!`, **0 ERROR/FATAL lines**:

```
[BicBiomeCraft] Runtime data pack 'bicbiomecraft_runtime_data' registered: 36 biome JSONs + has_zone_features tag generated from BiomeDefinitions (data pack_format 15)
[BicBiomeCraft] Patching OverworldBiomeBuilder.addBiomes for biome injection
[BicBiomeCraft] Biome injection hook applied to OverworldBiomeBuilder.addBiomes
Coremod hook: injected 36 biomes into OverworldBiomeBuilder
[BicTerrain] Injected terrain noise into NoiseRouter finalDensity (seed=3856978937433817112, sharpness=0.15, intensity=0.6).
[BicTerrain] Percentiles: p22=0.400 p63=1.206 | flat=25% mod=37% dram=36% | range=[0.050, 4.000] | avg Y-offset=13.8 blocks
[prevalence] reserved rare cells active: 4.0% ... [prevalence] variant rotation active: 3 duplicate-point pairs ... [prevalence] shadow rotation active: 4 containment groups ...
[prevalence] BiomePrevalenceFilter active: plain TUNG/ORANGE biome cells kept at 35% ...; vanilla-only fallback list has 7593 entries
[zone_surface] chunk 1,0 biome=bicbiomecraft:tung_sforest_surface foreignCols=6 placed={TUNG=bicbiomecraft:white_grass_block=244}
[trees] chunk 1,0 biome=bicbiome:tung_sforest target=9 attempts=9 pbMiss=1 placed=6 failed=2
```

318 `[zone_surface]` chunk lines + 656 `[trees]` lines in debug.log during spawn
generation; spawn landed in tung_sforest exactly as on 1.19.4 with this seed; TUNG
zones place white_grass_block (grass-identity inheritance carried). pack_format 15
resolved from SharedConstants at runtime (quoted above) — matches the bytecode
verification.

Boot 2 (existing world + BBC_BIOMEDIAG + BBC_BIOMECENSUS): clean self-halt via the
driver, `All dimensions are saved`, 0 errors. Boot 3 (decode of the gracefully
saved level.dat): `Done (1.789s)!`, prevalence filter + terrain noise active again,
no ClassCastException — registered-codec round-trip confirmed on 1.20.1.

## Census (BBC_BIOMEDIAG + BBC_BIOMECENSUS, same seed and windows as 1.19.4)

Diag: live parameter list has **7629 entries** (same count as 1.19.4); the 3
expected DUPLICATE lines for the by-design rotation pairs printed; containment
relationships unchanged.

**±12.8k step 64 (160801 samples): ours = 35793 (22.3%) — and every single
per-biome count is BYTE-IDENTICAL to the documented 1.19.4 numbers.** All 36
biomes present with nonzero counts in the two windows combined. Spot table
(1.19.4 documented → 1.20.1 measured):

| Biome | 1.19.4 | 1.20.1 |
|---|---|---|
| swinter_surface | 7525 | 7525 |
| swinter_hills_moderate | 4157 | 4157 |
| sforest_hills + meadow_hills (rotation pair) | 2687 + 2491 | 2687 + 2491 |
| ghills surface + hills (rotation pair) | 1535 + 1480 | 1535 + 1480 |
| fisland island + hills_gentle (rotation pair) | 58 + 100 | 58 + 100 |
| gswamp_hills + sall_trees_hills (shadow group) | 1572 + 164 | 1572 + 164 |
| savanna_hills + dmountain_surface (shadow group) | 980 + 44 | 980 + 44 |
| jungle + mega_jungle surface (shadow group) | 124 + 93 | 124 + 93 |
| jungle_hills + mega_hills + rainforest_hills | 390 + 62 + 61 | 390 + 62 + 61 |

Four rare archetypes (reserved cells):

| Archetype | 1.19.4 ±12.8k/64 | 1.20.1 ±12.8k/64 | 1.19.4 ±25.6k/128 | 1.20.1 ±25.6k/128 |
|---|---|---|---|---|
| wland (surface+hills) | 0.70% (711+507) | 0.76% (711+507) | 1520 | 817+703 = 1520 |
| triangle | 0.31% | 506 (0.31%) | 280 | 280 |
| pillar | 0.09% | 137 (0.09%) | 357 | 357 |
| death (surface+hills) | 0.04% | 54+6 (0.04%) | 202 | 175+27 = 202 |

±25.6k step 128: ours = 35019 (21.8%) — also exactly the 1.19.4 value. The
byte-identical distribution proves the vanilla 1.20.1 overworld parameter list and
noise are tie-compatible with 1.19.4 for every one of our entries, and that the
filter's seeded hashes behave identically.

## runClient verification (foreground to main menu, console captured)

- Client reached the main menu (`Sound engine started`, all atlases created,
  Realms availability check fired); zero crash reports, zero FATAL lines.
- `[BicBiomeCraft] Runtime resource pack 'bicbiomecraft_runtime_resources'
  registered: 16 tinted grass blockstate/item-model JSONs generated from
  ZoneType (resource pack_format 15)` — and the pack appears in
  `Reloading ResourceManager: vanilla, mod_resources,
  bicbiomecraft_runtime_resources`.
- `[BicBiomeCraft] ModelEvent.ModifyBakingResult: generated 25 log models
  (x3 axes), 25 leaf models, 29 sapling models -- all with tintindex=0.`
  — exactly the 1.19.4 final counts (29 saplings = 35 minus the 6 custom-art
  V7.0 saplings served by static JSON models).
- `Render layers: 1 glass logs (translucent), 31 leaves (cutoutMipped), 31
  saplings (cutout), 3 clouds (translucent), 4 plants (cutout), 2 moss
  (cutout), 6 huge saplings (cutout), 8 tinted grass` — matches 1.19.4.
- `Zone grass color resolver registered (native tint blend).`; block/item
  color registration complete; 8 entity types registered.
- **Zero** missing-model/blockstate errors for any `*_grass_block` (runtime
  resource pack serving correctly). The remaining `Unable to load model:
  ...#inventory` ModelBakery warnings are exactly the pre-existing
  expected set for tinted log/leaf/sapling dynamic bakes that
  TintedBlockModelLoader replaces in ModifyBakingResult (same on 1.19.4).

## Backwards diff audit (`git diff <HEAD>..mc/1.19.4` after the port commits)

52 files remain different; every hunk audited and justified:
1. **KEEP files**: pack.mcmeta (pack_format 15 vs 13/12), 31 leaf loot tables
   (`any_of` vs `alternative`).
2. **API translations**: 18 impl java files — a category-filtered diff (excluding
   level()/MapColor/creative-tab/isSolid/comment lines) leaves only the
   `Properties.of()` line-halves of the mapColor edits. Zero unexplained hunks.
3. **1.20.1-only archive docs**: docs/archive/AGENT_SUMMARY_forward_port_1.20.1.md
   (moved from docs/), docs/archive/AGENT_SUMMARY_port_1.20.1.md (this file).

## Verification status

- **VERIFIED (dev)**: compile + full build, jar contents, dedicated server boots
  fresh + existing world, coremod patch + injection of all 36 biomes, terrain
  noise injection + trimodal percentiles, runtime SERVER_DATA pack (format 15),
  BiomePrevalenceFilter all four mechanisms + level.dat codec round-trip, census
  distribution byte-identical to 1.19.4, zone surfaces + grass identity + trees
  on the server worldgen path, zero ERROR lines in all three boots, data layer
  zero MC imports, backwards diff fully justified.
- **VERIFIED (dev, client)**: see client section below.
- **UNVERIFIED — needs production Prism testing** (dev runs CANNOT catch SRG
  breaks because dev remaps MC to official names):
  1. TerrainNoiseInjector reflection under production SRG names — grep the Prism
     latest.log for `[BicTerrain] Injected terrain noise into NoiseRouter
     finalDensity`; failure mode is `[BicTerrain] Terrain noise injection FAILED`.
     (Dual-name fallback ships f_64318_/f_209353_/f_205752_, all re-verified in
     the 1.20.1 tsrg — but production is the only true test.)
  2. Coremod SRG target `m_187175_` in production — grep for `Patching
     OverworldBiomeBuilder` + `Coremod hook: injected 36 biomes`.
  3. BiomePrevalenceFilter's ObfuscationReflectionHelper names `m_274409_` /
     `f_62137_` — grep for `[prevalence] BiomePrevalenceFilter active`.
  4. In-game rendering: 8 zone grass colors, sapling V7.0 art, clouds, entity
     textures, DH LOD colors (MapColor rename is name-only — same constants).
  5. Structures per affinity tags; mob spawns; F3 overlay zone line.
