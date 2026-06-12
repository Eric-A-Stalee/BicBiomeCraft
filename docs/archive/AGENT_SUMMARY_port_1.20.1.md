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

(Sections below — API adaptation table, build/server/census/client results,
backwards-diff audit, verification status — filled in as the port executes.)
