# Agent Summary: Forward Port mc/1.18.2 → mc/1.19.4 (Task #34)

Scope: complete diff-based port of all mc/1.18.2 work (sessions 5–6: biome injection
coremod, terrain noise, zone worldgen features, tinted grass, fixes) onto the
mc/1.19.4 baseline. Source of truth: `git diff mc/1.19.4..mc/1.18.2` (261 files).

## Disposition log

### PORT (copied verbatim, content identical to mc/1.18.2)
- **Data layer (5)**: BiomeDefinitions, BiomeType, MaterialDefinitions, ZoneType,
  StructureAffinity (new). Verified zero Minecraft imports.
- **docs/ (31)**: whole tree synced to mc/1.18.2 state (docs are branch-shared);
  obsolete plans/research deleted, session-6 summaries + BIOME_INJECTION_PLAN +
  PLAN_forward_port_1.18.2 added.
- **.gitignore** (adds .claude/worktrees/).
- **Resources (~100)**: 8 tinted-grass blockstates + 8 item models, cloud model
  texture-name fixes (cloudpendulum/cloudred), moss.png/moss2.png, all loot table
  changes (`minecraft:alternative` is still correct on 1.19.4), 8 ore blasting
  recipes, forge ore/ingot tags, mineable tags, 18 has_structure biome tags.
- **META-INF coremod (2)**: coremods.json + biome_injection_transformer.js —
  byte-identical; SRG target re-verified for 1.19.4 (see below).
- **Impl (verbatim or near-verbatim)**: BicTerrainNoise (trimodal thresholds +
  abs(noise) tuning — these ARE the session-6 original values), ModWorldGen (ore
  vein generator, 10/chunk-style values from MaterialDefinitions untouched),
  StructureTagGenerator (pure Java), ParameterizedGrassBlock (Material/
  MaterialColor still exist on 1.19.4), ZoneSurfaceFeature, ZoneDecorationFeature.

### ADAPT (content ported, API translated — every adaptation listed below)
BicBiomeCraft, RegistrationHandler, ModBlocks, ModItems, ModBiomes,
ParameterizedBiome, ZoneWorldGenHandler, TerrainNoiseInjector, BiomeInjectionHook,
BiomeSourceInjector, ClientProxy, SubBiomeOverlay, SubBiomeSpawnHandler,
ZoneStorage (client fallback uses cached world seed — ported hunk), CloudBlock
(`.noOcclusion()` — ported occlusion fix), ParameterizedTreeGenerator (tung
grass/dirt soil check hunk).

### KEEP (1.19.4 baseline already correct; 1.18.2 delta was API-only)
build.gradle / gradle.properties / settings.gradle / mods.toml / pack.mcmeta
(pack_format 13), BicArmorMaterial (ArmorItem.Type), BicMossBlock / BicPlantBlock /
ParameterizedLeafBlock / ParameterizedOreBlock / ParameterizedSaplingBlock /
ParameterizedHugeSaplingBlock (RandomSource signatures), ParameterizedArmor /
ParameterizedIngot / ParameterizedStaff (no Item.Properties.tab on 1.19.4 —
creative tabs via CreativeModeTabEvent), ModEntities / ModRecipes,
TintedBlockModelLoader (baseline already is the full port of the current 1.18.2
content: ModelEvent.ModifyBakingResult, org.joml.Vector3f, RandomSource, new
ModelResourceLocation ctor), ZoneSyncEventHandler, EntityWonderer
(damageSources()), entity sound/damage APIs (DamageTypeTags.IS_FIRE,
Component.literal).
- **Recipes location**: mc/1.18.2 carries the 63 tool/armor/staff recipes under
  `assets/bicbiomecraft/recipes/` — a 1.12.2-era relic (commit c46e2f3); recipes
  under assets/ are DEAD since 1.13. The 1.19.4 location `data/bicbiomecraft/recipes/`
  is correct and kept (contents R100-identical). **This means those recipes are
  broken on the 1.18.2 branch** — flagged for backport.

### DELETE
ModDictionaries.java, BicChunkProvider.java (removed on 1.18.2 in 055b246) and the
`ModDictionaries.registerOreDictionary()` call site in BicBiomeCraft.

### NEW on 1.19.4 (no 1.18.2 counterpart — required by 1.19.3+ data-driven worldgen)
- `impl/BiomeJsonGenerator.java` — pure-Java generator emitting the 36 biome JSONs
  from BiomeDefinitions with EXACTLY the values ParameterizedBiome.buildBiome()
  used on 1.18.2 (water 4159204 / waterFog 329011 / fog 12638463, temperature-derived
  sky color via verbatim Mth.hsvToRgb reimplementation, grassColorOverride,
  0.90-scaled foliage, spawn lists with zombie_pigman→zombified_piglin +
  bicbiome:→bicbiomecraft: remaps, empty generation settings as on 1.18.2).
- `data/bicbiomecraft/worldgen/biome/*.json` (36 files, generated).
- `data/bicbiomecraft/worldgen/configured_feature/zone_{surface,decoration}.json`
- `data/bicbiomecraft/worldgen/placed_feature/zone_{surface,decoration}.json`
- `data/bicbiomecraft/forge/biome_modifier/zone_{surface,decoration}.json`
- `data/bicbiomecraft/tags/worldgen/biome/has_zone_features.json` (all 36 biomes)
- `assets/bicbiomecraft/atlases/blocks.json` (6 huge-sapling sprites —
  TextureStitchEvent.Pre removed in 1.19.3+)

## API adaptations (1.18.2 mechanism → 1.19.4 mechanism)

| Area | 1.18.2 | 1.19.4 |
|---|---|---|
| Biome registration | RegistryEvent.Register<Biome> + code-built Biome | **JSON biomes** (data/bicbiomecraft/worldgen/biome/). BuiltInRegistries has NO BIOME entry in 1.19.4 — the baseline's `event.register(Registries.BIOME, …)` silently never fired. ParameterizedBiome is now metadata-only; getByBiome (object identity) removed — all lookups via Holder.unwrapKey()→getByKey. |
| Zone feature injection | BiomeLoadingEvent (ZoneWorldGenHandler) | **forge:add_features biome modifier JSONs** + #bicbiomecraft:has_zone_features tag. Same steps preserved: zone_surface @ local_modifications, zone_decoration @ vegetal_decoration; bicbiomecraft-biomes-only targeting preserved. |
| Configured/placed features | code-registered into BuiltinRegistries | JSON (datapack registries since 1.19.3). Feature TYPES still code-registered via RegisterEvent (Registries.FEATURE). |
| World events | WorldEvent.Load/Unload (event.world pkg) | LevelEvent.Load/Unload (net.minecraftforge.event.level), getWorld()→getLevel() — BicBiomeCraft, TerrainNoiseInjector, BiomeSourceInjector. |
| BlockToolModificationEvent | net.minecraftforge.event.world.BlockEvent | net.minecraftforge.event.level.BlockEvent (shovel-flatten for tinted grass). |
| Huge-sapling sprites | TextureStitchEvent.Pre addSprite | assets/bicbiomecraft/atlases/blocks.json (event removed 1.19.3+). |
| Model injection | ModelBakeEvent | ModelEvent.ModifyBakingResult (baseline mechanism kept; registered during ModelEvent.RegisterGeometryLoaders). |
| F3 overlay | RenderGameOverlayEvent.Text | CustomizeGuiOverlayEvent.DebugText (baseline mechanism kept; ported 1.18.2 content: y=64 biome probe, cached-seed terrain readout, key-based lookup). |
| Render layers | ItemBlockRenderTypes.setRenderLayer | same API, deprecated-but-functional — kept because tinted models are dynamic (no JSON to carry render_type). |
| Mob spawn filtering | LivingSpawnEvent.CheckSpawn / EntityJoinWorldEvent | MobSpawnEvent.FinalizeSpawn(setSpawnCancelled) / EntityJoinLevelEvent (baseline kept); biome probes moved to y=64 + key lookup. |
| Creative tabs | Item.Properties.tab() | CreativeModeTabEvent.BuildContents (baseline kept; tinted grass added to NATURAL_BLOCKS; plant/moss/grass BlockItems now actually registered in ModItems). |
| FeaturePlaceContext random | java.util.Random | RandomSource — bridged via `new Random(context.random().nextLong())` in ZoneDecorationFeature; HUGE_*_MUSHROOM placement gets a derived RandomSource. |
| Projectile explosion | Explosion.BlockInteraction | Level.ExplosionInteraction.BLOCK (baseline kept). |

## Coremod / TerrainNoiseInjector findings (verified against
`srg_to_official_1.19.4.tsrg`, mcp_config 1.19.4-20230314.122934)

- **SRG**: `m_187175_ (Ljava/util/function/Consumer;)V addBiomes` EXISTS unchanged in
  1.19.4 OverworldBiomeBuilder — coremod target valid; transformer ported verbatim.
- **Call path on 1.19.4**: the vanilla jar ships
  `data/minecraft/worldgen/multi_noise_biome_source_parameter_list/overworld.json`
  (verified via zip entry names in client-extra.jar); resolving that preset calls
  `OverworldBiomeBuilder.generateOverworldBiomes` (m_274403_) → `addBiomes(Consumer)`
  → our hook fires per-world during datapack registry load, and the injected
  ResourceKeys resolve against the JSON biome registry (hence the biome JSONs).
- **Climate.ParameterPoint**: construction unchanged (temp, humidity, continentalness,
  erosion, depth, weirdness, offset) — all 1.18.2 climate parameter values preserved
  exactly.
- **NoiseRouterWithOnlyNoises → NoiseRouter**: merged in 1.19; same 15 accessors;
  canonical ctor order verified (vegetation at position 5).
- **NoiseGeneratorSettings**: record gained `spawnTarget` (List<Climate.ParameterPoint>)
  at ctor position 5 — reconstruction updated; all other components passed through.
- **DensityFunction.codec()**: now returns `KeyDispatchDataCodec` — wrapper updated.
- Reflection field names unchanged: NoiseBasedChunkGenerator `settings` (f_64318_),
  Holder.Reference `value` (f_205752_).
- All tuned values preserved: DEFAULT_INTENSITY 0.6, BASE_SURFACE_Y 64,
  SURFACE_SHARPNESS 0.15, blend 0.4, y-window 20–250, trimodal thresholds/heights.

## Bugs found in the mc/1.19.4 baseline (fixed in this port)

1. **Branch tip did not compile**: 6 files used `this.level()` — a 1.20-only method
   (1.19.4 has `getLevel()`/public `level` field). The session-4 propagation commit
   was never built. Fixed → `this.level`.
2. **Biome registration was a silent no-op** (RegisterEvent never fires for the
   dynamic BIOME registry) — biomes could never appear in-game on the baseline.
3. ModItems never created BlockItems for plants/moss (creative tab code referenced
   them but asItem() was AIR) — fixed via ported 1.18.2 arrays.

## Build result (VERIFIED in /home/eas/BicBiomeCraft-1.19.4-dev)

- Full `./build-dev.sh build`: **BUILD SUCCESSFUL** — zero errors, 43 warnings
  (all deprecation: ResourceLocation ctor "marked for removal" on this Forge build,
  setRenderLayer, FMLJavaModLoadingContext.get() — intentional, see ADAPT notes).
- Jar `bicbiomecraft-8.0.0-1.19.4.jar` verified to contain: META-INF/coremods.json,
  META-INF/biome_injection_transformer.js, BiomeInjectionHook.class, all 36
  worldgen/biome JSONs, both biome_modifier JSONs, has_zone_features tag,
  atlases/blocks.json, structure tags.
- **Biome JSON cross-check**: BiomeJsonGenerator run against the compiled data layer
  produces output byte-identical to the 36 committed JSONs
  ("BIOME JSONS MATCH GENERATOR").

## runClient verification (240s foreground run, killed at timeout)

- Client launched, loaded to the main menu, idled without crash.
- Coremod loaded and its transformer registered:
  `Adding transformer … CoreModMethodTransformer … Target : METHOD
  {Lnet/minecraft/world/level/biome/OverworldBiomeBuilder;} {addBiomes}
  {(Ljava/util/function/Consumer;)V}` (FML auto-mapped m_187175_ → addBiomes in dev).
- All registrations fired: blocks, items (incl. plant/moss/tinted-grass BlockItems),
  8 entity types + attributes, ZoneSurfaceFeature + ZoneDecorationFeature via
  RegisterEvent, biome metadata (36), block/item colors.
- TintedBlockModelLoader generated 25 log + 25 leaf + 35 sapling dynamic models.
- Render layers applied: 31 leaves, 31 saplings, 3 clouds, 4 plants, 2 moss,
  6 huge saplings, 8 tinted grass.
- Confirmed quirk: getAtlas() is stale during ModifyBakingResult on first bake →
  the 6 custom-art huge sapling sprites are unavailable to the dynamic loader.
  FIX: static JSON blockstate models added
  (models/block+item/huge_{tung,nether,glass,purple,white,yellow}_sapling.json);
  the dynamic loader now skips those and keeps the JSON-baked models.
- NOT verified at main menu (needs world creation): coremod patch execution
  ("Patching OverworldBiomeBuilder" fires when the class loads at world creation),
  "injected 36 biomes", terrain noise injection, zone surfaces/decoration,
  in-world rendering.

## Verification status

- VERIFIED: compile + full build, jar contents, runClient to main menu with all
  registrations, coremod transformer targeting, SRG name, NoiseRouter/
  NoiseGeneratorSettings record shapes, Holder.Reference/settings field names,
  vanilla jar ships worldgen JSONs + parameter-list preset file, BuiltInRegistries
  has no BIOME field, data layer zero MC imports, biome JSONs == generator output.
- UNVERIFIED (needs in-game world creation): biome injection at world creation,
  zone surfaces/decoration via biome modifiers, terrain noise injection, tinted
  grass world rendering, structures, DH map colors.

## Known risks for in-game testing

1. **Biome modifier path is new** — if `forge:add_features` doesn't apply (tag typo,
   placed feature codec), zone surfaces/decoration silently vanish. Check in-game
   glass/netherrack zone surfaces after world creation.
2. **Coremod fires during per-world registry load** (earlier than 1.18.2's
   world-creation path). Watch for `Patching OverworldBiomeBuilder` +
   `injected 36 biomes` in the log when creating a world.
3. **getOrThrow on injected keys**: if a biome JSON fails to parse, world creation
   will hard-fail with our key name — fix the JSON rather than the hook.
4. **Huge-sapling first-load visuals** now come from static JSON models; after a
   resource reload (F3+T) the dynamic loader may replace them — visuals should be
   identical (same texture, cross model). Verify both states once in-game.
5. **Mob spawns in JSON biomes**: spawners now come from biome JSON (vanilla mobs
   incl. DEATH_MONSTERS nether set); our custom mobs still spawn via zone-gated
   decoration — verify TungMonster/SoulEater appear.
6. **1.18.2 recipe regression** (pre-existing): 63 recipes live under assets/ on
   mc/1.18.2 and are dead there; 1.19.4 keeps them under data/ — verify crafting
   works here and backport the location fix to 1.18.2.

## Backwards diff residuals (`git diff mc/1.19.4..mc/1.18.2` after port)

Every remaining hunk falls in one of these justified categories:
1. KEEP files (gradle/forge/MC versions, pack.mcmeta pack_format 13).
2. API translations listed in the ADAPT table (incl. the ParameterizedBiome/
   ModBiomes/ZoneWorldGenHandler restructures mandated by 1.19.3+ data-driven
   registries).
3. 1.19.4-only NEW files (biome JSONs + generator, worldgen JSONs, modifiers, tag,
   atlases, static huge-sapling models).
4. Recipe location: 63 R100-identical recipes intentionally kept under data/
   (assets/ location on 1.18.2 is a dead 1.12-era relic).
5. RandomSource-vs-Random signatures and other 1.19.4 API forms already present in
   the baseline (1.18.2 files use the older API for the same logic).
No unexplained leftovers.

## Follow-up: runtime-generated biome data pack (replaces static biome JSONs)

The 36 committed biome JSONs were a drift point: data-layer changes would not
reach the shipped files. They are now generated **at every startup** by the
running mod — the data layer is the runtime source of truth again, as it was on
1.18.2 via code registration.

**Mechanism (in-memory, no disk fallback needed):**
- `impl/RuntimeDataPack.java` — a `PackResources` serving, from memory, the 36
  biome JSONs (`data/bicbiomecraft/worldgen/biome/*.json`) plus the
  `has_zone_features` biome tag (also definition-derived, so its static copy was
  deleted too). Content comes from `BiomeJsonGenerator.generateEntries()` — the
  generator gained an in-memory mode returning relative-path → JSON
  (`generate(Path)` file mode retained; still pure Java, zero MC imports;
  generated VALUES unchanged).
- Registered via `AddPackFindersEvent` (mod bus) for `PackType.SERVER_DATA` in
  `BicBiomeCraft.addPackFinders`. Forge 45.4.3 posts this event from its
  `ServerPacksSource.createPackRepository` patch
  (`ModLoader.get().postEvent(new AddPackFindersEvent(PackType.SERVER_DATA,
  packRepository::addPackFinder))`) — i.e. for every server-data PackRepository:
  create-world screen, singleplayer load, dedicated server. Content is therefore
  regenerated per repository construction.
- The static `data/bicbiomecraft/worldgen/biome/*.json` (36 files) and
  `data/bicbiomecraft/tags/worldgen/biome/has_zone_features.json` were deleted.
  Biome modifiers / configured_feature / placed_feature / structure tags stay
  static (structural, not value-bearing).

**Auto-enable (no datapack-screen action), verified against Forge 1.19.x
sources and the 45.4.3 jar:**
- `Pack.create(id, title, required=true, supplier, info, SERVER_DATA,
  Position.TOP, fixedPosition=false, PackSource.BUILT_IN)`.
- `required=true` → vanilla `PackRepository.rebuildSelected` force-inserts
  required packs into the selected list on every `setSelected`/`reload`. This
  covers Forge's initMode branch of `MinecraftServer.configurePackRepository`
  (create-world screen selects only vanilla + `mod:` packs) and existing worlds
  whose level.dat predates the pack. Forge's own always-on `mod_resources` pack
  uses the same flag. The selection UI cannot deselect required packs.
- `PackSource.BUILT_IN` → `shouldAddAutomatically()` adds the pack to the
  enabled list in `configurePackRepository` for existing worlds (persisted to
  level.dat).
- `Pack.Info` uses the Forge-patched 5-arg ctor `(description, dataFormat,
  resourceFormat, requestedFeatures, hidden=false)`.

**pack_format:** not hardcoded — `SharedConstants.getCurrentVersion()
.getPackVersion(PackType.SERVER_DATA)` (the API Forge itself uses in
ClientModLoader), which is 12 on 1.19.4 — verified in DetectedVersion bytecode
(`dataPackVersion = 12`, `resourcePackVersion = 13`); matches the mod's own
pack.mcmeta `forge:server_data_pack_format: 12`. The resolved value is logged
at pack registration.

**Verification (all on forge-1.19.4-45.4.3_mapped_official via javap + dev
workspace build):**
- API signatures: `Pack.create(String, Component, boolean, ResourcesSupplier,
  Info, PackType, Position, boolean, PackSource)`, Forge `Pack.Info(Component,
  int, int, FeatureFlagSet, boolean)`, `PackSource.BUILT_IN` +
  `shouldAddAutomatically()`, `RepositorySource.loadPacks(Consumer<Pack>)`,
  `AbstractPackResources.getMetadataFromStream`, `FeatureFlagSet.of()`,
  `WorldVersion.getPackVersion(PackType)` — all match.
- `PackRepository.rebuildSelected` bytecode: `isRequired()` →
  `Position.insert(...)` force-include loop confirmed. `MinecraftServer`
  bytecode references `shouldAddAutomatically` (auto-add loop) confirmed.
- `compileJava` + full `build`: BUILD SUCCESSFUL, zero errors (29 deprecation
  warnings, same set as the baseline port).
- Jar: contains RuntimeDataPack.class; contains NO
  data/bicbiomecraft/worldgen/biome/*.json and NO has_zone_features.json;
  biome modifiers + configured/placed features still present.
- **Byte parity**: BiomeJsonGenerator run standalone against the built classes
  — all 36 generated biome JSONs hash-identical (git hash-object) to the
  deleted committed files, and the generated has_zone_features.json is
  hash-identical to the deleted static tag (19cd026a). Values unchanged.
- runClient (foreground, killed after main menu): client reached main menu
  (Sound engine started, atlases created), no crash; startup log line fired at
  mod construction:
  `[BicBiomeCraft] Runtime data pack finder registered:
  'bicbiomecraft_runtime_data' will serve 36 biome JSONs + has_zone_features
  tag generated from BiomeDefinitions (37 entries total; regenerated per world
  create/load)`.
- NOT verified in-game (needs interactive world creation): the
  SERVER_DATA-repository registration line from makePack() (fires when the
  create-world screen / world load builds the server pack repo) and biome
  parsing/coremod key resolution against the runtime pack. The Forge event
  wiring for those paths was verified at source/bytecode level only.

**Pre-existing bug found while attempting a headless dedicated-server
verification:** the mod cannot boot a DEDICATED server on this branch at all —
`RuntimeDistCleaner: Attempted to load class net/minecraft/client/color/block/
BlockColors for invalid dist DEDICATED_SERVER` during CONSTRUCT (mod-bus
reflection over RegistrationHandler's client-only @SubscribeEvent event types:
RegisterColorHandlersEvent/EntityRenderersEvent/ModelEvent). Unrelated to the
runtime datapack change (same crash path exists in the baseline); needs a
client/common handler split in a follow-up.

---

## Playtest bug fixes (2026-06-12)

Four fixes from the first 1.19.4 playtest round, verified on a headless
dedicated server (`runServer` in the dev workspace, exit 0, clean stop).

### 1. Dedicated server crash at CONSTRUCT (task #38)

**Symptom:** dedicated server could not boot — `RuntimeDistCleaner: Attempted
to load class net/minecraft/client/color/block/BlockColors for invalid dist
DEDICATED_SERVER` (the pre-existing bug noted above).

**Root cause:** the mod event bus reflects over every `@SubscribeEvent` method
of a registered listener and classloads each event parameter type.
`RegistrationHandler` subscribed to `RegisterColorHandlersEvent`,
`EntityRenderersEvent`, and `ModelEvent` — client-only classes. The runtime
`isClient()` checks inside the method bodies could never help; the crash
happened at registration time.

**Fix:** client-only handlers moved to new `ClientRegistrationHandler`,
registered on the mod bus only when `FMLEnvironment.dist.isClient()`
(BicBiomeCraft constructor). Commit `c0c3f23`.

### 2. Dedicated server crash at COMMON_SETUP (#38 sibling)

**Symptom:** with fix 1 in place the server crashed next at common_setup
(`crash-2026-06-12_09.00.52-fml.txt`): `BootstrapMethodError: Attempted to
load class net/minecraft/client/multiplayer/ClientLevel for invalid dist
DEDICATED_SERVER` from `BicBiomeCraft.commonSetup` (network channel
registration).

**Root cause:** registering `ZoneSyncHandler::handle` on the network channel
classloads `ZoneSyncHandler` on both dists, and bytecode verification of
`handle()` loads the classes named in its stack map frames —
`ClientLevel`/`Minecraft` were referenced directly in the lambda body.

**Fix:** client-only body (ZoneStorage update + `setBlocksDirty` re-render)
split into `ClientZoneSync`, reached only via a `DistExecutor` client branch.
Client behavior unchanged. Commit `9d00966`.

### 3. Zero trees in our biomes

**Symptom:** biomes generated with no trees at all.

**Root cause (two parts):** `ZoneSurfaceFeature` (LOCAL_MODIFICATIONS step)
replaces every grassy zone column with a per-zone tinted
`ParameterizedGrassBlock` BEFORE trees run at VEGETAL_DECORATION, and
`ParameterizedTreeGenerator.isSoilBlock` did not accept it — so the soil check
failed on ALL grassy zone surfaces. Its tung_grass/tung_dirt fallback lookups
also used unnamespaced ids (`ModBlocks.get("tung_grass")`) while registry keys
are namespaced (`bicbiome:tung_grass`) — always null, plus per-column
missing-block warning spam.

**Fix:** `isSoilBlock` accepts `ParameterizedGrassBlock` and uses the cached
zone blocks from `ZoneDecorationFeature` (namespaced); `ModBlocks.get` warns
once per unique missing id; DEBUG per-chunk counters
(`attempts/pbMiss/placed/failed`) added. Commit `49694ea`.

**Server-log evidence** (debug.log; spawn landed in `bicbiome:tung_sforest`,
seed 3856978937433817112):

```
[trees] chunk 0,1 biome=bicbiome:tung_sforest target=7 attempts=7 pbMiss=1 placed=4 failed=2
[trees] chunk 1,0 biome=bicbiome:tung_sforest target=9 attempts=9 pbMiss=1 placed=6 failed=2
[trees] chunk 1,-5 biome=bicbiome:tung_sforest target=9 attempts=9 pbMiss=1 placed=7 failed=1
[trees] chunk -1,4 biome=bicbiome:swinter target=6 attempts=6 pbMiss=0 placed=5 failed=1
```

Totals across spawn generation: **262 chunks, attempts=1820, pbMiss=409,
placed=898, failed=513**. Remaining `soil rejected` lines are all leaf blocks
(`white_birch_leaf`, `white_leaf`) — WORLD_SURFACE heightmap positions on top
of already-placed canopies, expected. `pbMiss` = sample positions outside our
biome (chunk borders), also expected.

### 4. Wrong grass colors / tiny off-color patches

**Symptom:** zone-surfaced grass rendered the shared TUNG/hybrid static cyan
(0x99FFFF) regardless of the biome's grassColor, mismatching the zone-aware
handler coloring adjacent vanilla grass/plants ("teeny patches").

**Root cause:** `ParameterizedGrassBlock` had its own color handler returning
the baked static tint, registered separately from the zone-aware handler used
for vanilla grass blocks.

**Fix:** tinted grass blocks now share the SAME zone-aware `BlockColor`
handler as vanilla grass (1.18.2 color functions preserved:
`getColorForZone` + `applyBrightnessJitter`); the static tint remains only as
the item/no-world fallback; DH `MaterialColor` untouched. Commit `265eb79`.
Visual confirmation needs in-game eyes (client-side rendering).

### Server verification summary

- `Done (12.254s)!`, graceful `stop`, gradle exit 0, no crash report from the
  run.
- Coremod: `[BicBiomeCraft] Biome injection hook applied to
  OverworldBiomeBuilder.addBiomes` + `Coremod hook: injected 36 biomes`.
- Runtime datapack served 36 biome JSONs + tag on the SERVER_DATA path
  (previously only source-verified — now exercised for real).
- `[BicTerrain] Injected terrain noise into NoiseRouter finalDensity`.

## Zone grass block system fixes (2026-06-12, session 8)

Playtest finding: "grass does NOT behave like separate registered blocks —
looks like plain render-tinted grass", later refined by the user to: blocks
must render their REGISTERED per-zone color (never the overarching biome
definition/archetype color), blending must be the native Minecraft render
path, plus "name cosmetic issues".

### Placement audit (hypothesis: lookups broken like the tree-soil bug)

**REFUTED for the main path.** `ZoneSurfaceFeature.getZoneGrassTop` resolves
through `ModBlocks.tintedGrassMap` (keyed by zone name) which always worked;
all 8 `ParameterizedGrassBlock` variants are registered on 1.19.4 identically
to 1.18.2. The "single block" impression came from (a) 265eb79's handler
painting every grass block with the position-based zone color, erasing block
identity, (b) missing lang entries (all 8 showed raw
`block.bicbiomecraft.*_grass_block` keys), and (c) TUNG-dominant zone weights
making most terrain genuinely tung-only.

**Dead lookups found (same never-matching-id class as 49694ea), fixed in
`5c0bcd4`:**
- `ZoneDecorationFeature.ensureZoneBlocksCached()` looked up
  `"bicbiome:tung_grass"` / `"bicbiome:tung_dirt"`; REGISTRY keys are
  `"bicbiome:<zone>_grass_block"` and no tung dirt exists at all (1.18.2
  identical) → cached vanilla GRASS_BLOCK/DIRT silently. ModBlocks now
  aliases the canonical data-layer id `bicbiome:tung_grass` → TUNG variant.
  `bicbiome:tung_dirt` intentionally stays vanilla DIRT (no such block was
  ever registered; documented).
- All 7 vegetation soil checks (`belowBlock == tungGrass`) and
  `BicPlantBlock.mayPlaceOn` compared against the single cached block while
  zone surfaces are per-zone variants → vegetation/plants never spawned on
  zone ground. Now accept any `ParameterizedGrassBlock`.

### Color design (commit `d1ada18`)

- Tinted grass blocks: dedicated BlockColor handler returns
  `getTintColor()` — the registered ZoneType.grassColor() — always
  (user-specified; replaces 265eb79). No jitter; DH MaterialColor matches.
- Vanilla grass/plants: zone color through the NATIVE pipeline — custom
  `ColorResolver` registered via `RegisterColorHandlersEvent.ColorResolvers`,
  sampled with `BlockAndTintGetter.getBlockTint` (ClientLevel tint cache +
  player's Biome Blend radius — the BiomeColors mechanism), then 1.18.2
  brightness jitter. Zone borders smooth natively; interiors flat.
- Known trade-off (per user direction): in TUNG zones of biomes with custom
  `grassColor`, the tung block (0x99FFFF) and handler-colored plants
  (definition color) can differ — flag in playtest if it reads wrong.
- Added 8 missing `en_us.json` names ("Blue Grass Block" etc.).

### Runtime client resources (commit `1b05a9c`)

- New pure-Java `ClientResourceJsonGenerator` (map mode + file mode + main),
  zone list derived from ZoneType; `RuntimeDataPack` generalized over
  PackType; second in-memory pack on
  `AddPackFindersEvent(CLIENT_RESOURCES)`, id
  `bicbiomecraft_runtime_resources`.
- pack_format from `SharedConstants.getCurrentVersion().getPackVersion(type)`:
  **CLIENT_RESOURCES = 13, SERVER_DATA = 12** on 1.19.4 (log-confirmed).
- Generated JSONs verified **byte-identical** (sha1 `25f02e50…` blockstates,
  `0d37b421…` item models) to the 16 static files, then the static files were
  deleted.
- `DebugWorldGenDriver` (env-gated `BBC_FORCEGEN="x,z,r[;…]"`): the Gradle
  harness has no server console TTY (stdin-fed locate/forceload never
  arrives — discovered this session), so the driver self-locates our biomes
  and generates fresh chunks, then halts cleanly. Helper:
  `drive-server-grass.sh` (untracked).

### Evidence

Dedicated server (runServer exit 0, clean self-stop, no new crash reports):
```
[zone_surface] chunk 494,496 biome=bicbiomecraft:tung_ghills_surface placed={TUNG=bicbiomecraft:tung_grass_block=248}
[zone_surface] chunk -474,504 biome=bicbiomecraft:tung_sforest_surface placed={YELLOW=bicbiomecraft:yellow_grass_block=239}
[zone_surface] chunk 498,-503 biome=bicbiomecraft:tung_sforest_hills_moderate placed={NETHER_HYBRID=bicbiomecraft:tung_grass_block=1, NETHER_HYBRID=minecraft:netherrack=213}
```
Totals: TUNG=tung_grass_block ×275 chunks, CRYSTAL_HYBRID=tung_grass_block
×75 (+quartz mix), NETHER_HYBRID=tung_grass_block ×34 (+netherrack mix),
YELLOW=yellow_grass_block ×21.

runClient (foreground, ~2.5 min to world + clean `Stopping!`):
```
Runtime resource pack 'bicbiomecraft_runtime_resources' registered: 16 tinted grass blockstate/item-model JSONs generated from ZoneType (resource pack_format 13)
[BicBiomeCraft] Zone grass color resolver registered (native tint blend).
[zone_surface] chunk 1,0 biome=bicbiomecraft:tung_savanna_hills_moderate placed={WHITE=bicbiomecraft:white_grass_block=232}
```
Zero missing-model/blockstate errors for any `*_grass_block` (the remaining
log/leaf/sapling ModelBakery warnings are the pre-existing dynamic-model
bakes handled by TintedBlockModelLoader). Jar copied to the Prism 1.19.4
instance.

### Needs in-game eyes

- 8 distinct ground colors per zone; block identity when picking/breaking
  (names now display); silk touch → self, otherwise dirt; shovel flatten.
- Native smoothing of vanilla plant colors across zone borders; whether the
  TUNG-block-vs-plant color trade-off above reads acceptably.
- Vegetation (flowers/tall grass/plants/reeds) now actually spawning on
  zone-tinted ground (was silently impossible before `5c0bcd4`).

## TUNG zones inherit biome grass identity (2026-06-12, session 8 cont.)

USER DECISION resolving the documented d1ada18 trade-off ("in TUNG zones of
biomes with custom grassColor, the tung block and handler-colored plants can
differ"): TUNG is the neutral/inherit zone — inside a biome with a custom
grass color identity, TUNG-zone surfaces must place the BLOCK matching that
identity, not cyan tung_grass_block. Mirrors the existing TUNG-zone tree
precedent (`getDefinitionTreeFamily`: TUNG zones take the definition's tree
family).

### Implementation

- `ParameterizedBiome.getTungGrassVariant(def)` (new, next to the 1.18.2
  3-tier `getColorForZone`): definition ColorScheme → grass variant key
  (PURPLE/BLUE/GREEN/ORANGE/RED/YELLOW/WHITE → that variant; TUNG and
  schemes with no grass variant — NETHER/GLASS/DEAD/CHROMATIC → "tung").
- `ZoneSurfaceFeature.getZoneGrassTop`: cosmetic TUNG zone only resolves
  through that mapping before the `tintedGrassMap` lookup. Hybrids and all
  other zones untouched; no color VALUES changed anywhere.
- `ClientRegistrationHandler`-fed tinted-grass BlockColor (ClientProxy): in a
  TUNG zone, the block matching the definition's resolved variant renders the
  1.18.2 3-tier color (`definition.grassColor` (!= -1) → scheme baseColor →
  zone color) so custom grassColor ints render EXACTLY and ground matches
  plants. Guarded by `getZoneName().equals(getTungGrassVariant(def))`:
  blend-scattered foreign variants at zone borders keep their registered
  color (d1ada18 blending untouched), zone interiors stay uniform/flat.
- DH MaterialColor, loot/silk-touch, soil/plant checks all key off the placed
  block or `instanceof ParameterizedGrassBlock` — verified no tung
  special-cases (loot tables per-variant; isSoilBlock/isZoneGrass/mayPlaceOn
  accept any variant).

### Evidence (drive-server-grass.sh, fresh chunk areas, runServer exit 0)

Scheme-colored biomes — TUNG zone places the scheme variant:
```
[zone_surface] chunk -1490,-1490 biome=bicbiomecraft:tung_sforest_surface placed={TUNG=bicbiomecraft:white_grass_block=234}   (sforest: ColorScheme.WHITE, grassColor 0x0033FF)
[zone_surface] chunk 349,1787 biome=bicbiomecraft:tung_gswamp_hills_gentle placed={TUNG=bicbiomecraft:green_grass_block=104}  (gswamp: ColorScheme.GREEN)
```
Plain-TUNG biome — unchanged:
```
[zone_surface] chunk 354,1787 biome=bicbiomecraft:tung_jungle_hills_jungle placed={TUNG=bicbiomecraft:tung_grass_block=256}   (jungle: ColorScheme.TUNG)
```
Run totals: TUNG=green_grass_block ×46 chunks, TUNG=white_grass_block ×37,
TUNG=tung_grass_block ×8 (tung-scheme biome), hybrids still tung+exotic mixes.
No new crash reports; clean self-stop. Jar rebuilt and rsynced to the Prism
1.19.4 instance.

### Needs in-game eyes

- TUNG-zone ground in e.g. tung_sforest should read as the definition's blue
  0x0033FF (custom grassColor) on WHITE grass blocks, matching plants; silk
  touch there yields white_grass_block.
- Chromatic biome TUNG ground stays cyan tung grass (plants stay chromatic) —
  pre-existing, unchanged by this fix.

## Playtest follow-ups: white means white + biome border ring (2026-06-12)

In-game report (F3 `Sub-biome: White Forest [Tung]`,
`bicbiomecraft:tung_sforest_surface`): (a) white grass rendered BLUE inside
the biome (white outside / in inventory) — confirmed working-as-implemented
(tier-1 custom grassColor 0x0033FF), but REJECTED by the user: "I do indeed
want the grass to actually be white for that zone. we'll pass on the blue
tinted grass in a white zone." (b) the biome is not ringed by vanilla grass —
confirmed a real bug.

### USER DECISION: scheme-variant color wins over custom grassColor int

`getColorForZone(TUNG, def)` now returns the inherited variant's REGISTERED
block color (ZoneType.grassColor(), e.g. WHITE 0xBBCCEE) whenever the scheme
maps to a real variant — the definition's custom grassColor int no longer
overrides it. Ground and plants still match (both use getColorForZone); the
ClientProxy block override becomes a no-op for scheme variants (block renders
its intrinsic color everywhere — biome, outside, inventory all consistent).
Tung-variant biomes (TUNG/NETHER/GLASS/DEAD/CHROMATIC schemes) keep the
original 3-tier fallback, so e.g. tung_meadow (TUNG scheme, 0x006600) still
renders its custom green on ground + plants. **Deliberate, user-approved
deviation from the extracted 1.18.2 tier order.** Affected scheme-variant
biomes with custom ints (now variant-colored in TUNG zones): sforest
(0x0033FF→white), btforest (0x9900FF→purple 0xAA00FF), dmountain
(0x00FFFF→yellow 0xFFFF00). grassColor stays in F3/biome JSON.

### Border bug: per-column biome gating in ZoneSurfaceFeature

`place()` resolved ONE ParameterizedBiome per chunk (probe) and replaced all
256 columns — paving tinted grass up to 15 blocks into neighboring vanilla
biomes, exactly the strip where vanilla grass would render its native blend
ring. Now every column resolves ITS OWN biome at surface height: vanilla
columns are skipped (counted as `foreignCols` in the debug line), our columns
use their own definition (also fixes chunks straddling two of our biomes —
previously the whole chunk used whichever biome the probe hit). The
non-zone-variation (uniform surface) path got the same per-column gating;
`replaceSurfaceUniform` removed as dead code. Additionally the vanilla-biome
branch of the grass BlockColor now blends through ZONE_GRASS_RESOLVER instead
of BiomeColors, so the ring outside our borders averages the ACTUAL zone
colors rendered inside (white), not the JSON grassColorOverride (blue).

### Evidence (drive-server-grass.sh, fresh areas, runServer exit 0, no new crashes)

Border chunks leave vanilla columns untouched (gradient into the interior):
```
[zone_surface] chunk -2027,2018 biome=bicbiomecraft:tung_jungle_surface foreignCols=254 placed={TUNG=bicbiomecraft:tung_grass_block=2}
[zone_surface] chunk 2514,516 biome=bicbiomecraft:swinter_hills_moderate foreignCols=126 placed={TUNG=bicbiomecraft:white_grass_block=5}
[zone_surface] chunk -2028,2020 biome=bicbiomecraft:tung_jungle_surface foreignCols=0 placed={TUNG=bicbiomecraft:tung_grass_block=243}
```
Multi-our-biome chunk, per-column definitions:
```
[zone_surface] chunk -2028,2028 biome=bicbiomecraft:tung_rainforest_surface foreignCols=0 placed={TUNG=bicbiomecraft:purple_grass_block=183, TUNG=bicbiomecraft:tung_grass_block=6}
```
Totals: TUNG=white ×118 chunks, TUNG=tung ×78, TUNG=purple ×3,
PURPLE=purple ×100, CRYSTAL=quartz ×91 — all zones intact. Jar redeployed to
the Prism instance.

### Needs in-game eyes (updated)

- tung_sforest TUNG zones: ground AND plants now icy white 0xBBCCEE; white
  grass block looks identical in-biome / outside / in inventory.
- Biome borders: vanilla grass now survives up to the boundary and should
  blend toward the zone colors over the Biome Blend radius.
- Known residual bleed: ZoneDecorationFeature (trees/vegetation) is still
  chunk-granular — our trees can root on vanilla columns in border chunks
  (and vanilla features on ours). Separate follow-up if it reads badly.

## White saplings + biome prevalence (2026-06-12, session 8 cont.)

Playtest asks: (a) "our white saplings need to be tinted a bit more hardcore
'white'", (b) "reduce the prevalence of 'plain' Tung Biomes? by like, half
or even 60-70%? there's too much orange".

### (a) White sapling: V7.0 art instead of tinted oak sprite

white_sapling had NO art — TintedBlockModelLoader generated it from the
vanilla OAK sapling sprite tinted 0xBBCCEE. Multiplicative tint over a green
texture can never read white. Fix: static JSON models
(models/block+item/white_sapling.json) using the V7.0 huge_white_sapling
texture (genuinely white art); the dynamic loader excludes white_sapling
(34 sapling models now, was 35); `ZoneType.colorForFamily` returns pure
0xFFFFFF for the white family so the art shows untinted (only the custom
white trees reach that path — white_birch/spruce/acacia carry explicit
per-definition tintColor 0xEEEEFF, unchanged). runClient: zero
white_sapling model errors (it vanished from the expected dynamic-bake
warning list).

### (b) Biome prevalence: BiomePrevalenceFilter (new registered biome source)

New census tool first: `BBC_BIOMECENSUS="x,z,half,step"` in
DebugWorldGenDriver samples the biome source on a grid (uncached noise
queries, no chunkgen; 160k samples in ~3s) and logs per-biome areal share.

**Baseline (±12.8k blocks, y=64):** ours 30.1% of the world; tung_ghills
(ORANGE) the single largest biome at 5.50%; plain TUNG-scheme biomes
(savanna 3.60, jungle 1.61, base 1.21, tmountain 0.87, meadow 0.22) ≈7.5%.

**Climate boxes are NOT a prevalence knob (measured):** vanilla's parameter
list tiles the whole overworld at fitness 0, so our entries only generate by
winning exact-fitness ties; Climate.RTree tie-breaking is a build-order
artifact and flips all-or-nothing when a box changes shape. Narrowing
ghills' weirdness to a 35% band collapsed it 5.50%→0.14% AND the vacated
space went to OTHER mod biomes (white forests 15.2%→20.0%), not vanilla.
The pre-gated DEATH/WASTELAND/GEOMETRIC archetypes sit at ~0% for the same
reason (pre-existing, flagged). fitness = Σsquare(axisDist)+square(offset)
(javap-verified) → positive offset loses every tie; can't blend either.

**Mechanism shipped:** `BiomePrevalenceFilter`, a REGISTERED biome source
type ("bicbiomecraft:prevalence_filter", codec encodes its delegate),
installed by replacing ChunkGenerator.biomeSource (SRG f_62137_, via
ObfuscationReflectionHelper) on LevelEvent.Load. getNoiseBiome delegates;
when the winner is a plain-TUNG/ORANGE-scheme biome (ParameterizedBiome
metadata), a seeded 1024-block-cell hash keeps it at KEEP_RATIO=35%,
otherwise re-resolves against a vanilla-only parameter list (delegate's
entries minus bicbiomecraft) — vacated terrain becomes TRUE vanilla.
Registered codec matters: saving re-serializes the live generator into
level.dat; the first unregistered version broke the shutdown save
(ClassCastException). Verified: clean save, level.dat round-trip reboot
decodes the filter and re-initializes.

**Census after:** ghills 5.50→1.87% (-66%), savanna 3.60→1.02 (-72%),
base→-70%, tmountain→-76%; white/green/purple biomes EXACTLY at baseline
(no absorption); ours total 30.1→21.1%. Forcegen + runClient (world loaded,
worldgen ran, filter active on integrated server) clean; jar deployed.

### Needs in-game eyes

- White saplings (world + inventory) read as white V7.0 art.
- Noticeably less orange terrain; plain "Tung X" biomes rarer; vanilla
  biomes filling the gaps. Existing chunks keep their stored biomes —
  borders between old/new generation may show seams (expected).
- KEEP_RATIO is one constant in BiomePrevalenceFilter if 35% needs tuning.
- Flagged follow-up: DEATH/WASTELAND/GEOMETRIC (+ALL_TREES partially)
  archetypes essentially never generate (~0% census) due to the same
  tie-break behavior — needs its own decision (maybe filter-style boosting
  or full-weirdness boxes + thinning).

## Five custom saplings: genuine V7.0 art (2026-06-12, session 8 cont.)

Same one-step fix as white_sapling (bb74507) applied to the five custom
saplings still rendering as tinted vanilla oak. Mappings verified THREE
ways before touching anything — the memory traceability table, the V7.0
source itself (`mod_tung.java` lines 226-241: second ctor arg = sprite
index, image_part_{index+1}.png), and a visual palette check against each
family's leaf art:

| Sapling | Sprite idx | V7.0 file | Named copy |
|---|---|---|---|
| glass_sapling  | 32 | image_part_033 | textures/block/glass_sapling.png |
| nether_sapling | 33 | image_part_034 | textures/block/nether_sapling.png |
| purple_sapling | 34 | image_part_035 | textures/block/purple_sapling.png |
| tung_sapling   | 35 | image_part_036 | textures/block/tung_sapling.png |
| yellow_sapling | 36 | image_part_037 | textures/block/yellow_sapling.png |

None skipped — all five mappings were unambiguous. Static block models
(`minecraft:block/cross`) + item models (`minecraft:item/generated`);
TintedBlockModelLoader now excludes the whole STATIC_ART_SAPLING_COLORS
set (the six custom families) from dynamic oak-sprite generation;
`ZoneType.colorForFamily` returns 0xFFFFFF for all six so the art shows
untinted (tinted-vanilla variants keep their explicit per-definition
tintColor — they never reach that path).

Verified via runClient: dynamic sapling models **34 → 29** (exactly the 5
converted), zero model/texture errors mentioning any of the five, atlas
built, menu reached. Commit 75638fc.

## Task #40: DEATH/WASTELAND/GEOMETRIC never generate (2026-06-12, session 8 cont.)

### Diagnosis (new BBC_BIOMEDIAG mode in DebugWorldGenDriver)

Probes every bicbiomecraft entry's declared climate box on a 3-per-axis
interior grid against the LIVE parameter list (7629 entries) using the real
RTree (`ParameterList.findValue`) plus manual fitness math. Three distinct
mechanisms, all quantified:

- **tung_pillar_surface / tung_triangle_surface**: declare IDENTICAL
  ParameterPoints (duplicate — only one could ever win anywhere), and both
  win **0/243** probes: every probe goes to our own
  `tung_tmountain_hills_dramatic`, whose box (T[-0.45..0.2] H[-0.35..0.1]
  E[-1..-0.375] W[full]) fully contains the geometric box (T[-0.15..0.2]
  H[-0.1..0.1] E[-1..-0.375] W[0.4..1]) and wins the exact-fitness-0 tie.
- **tung_wland_surface**: wins **0/243** probes — fully shadowed by our own
  `tung_savanna_surface` (T[0.2..1] H[-1..-0.1] E[0.05..0.45] W[full]
  contains wland's box; minecraft:desert also ties at fitness 0).
- **tung_death_surface**: wins **243/243** probes of its own box — but the
  box (T≥0.55, H≤-0.35, E≥0.45, W≤-0.4) is a near-zero-measure region of
  the actual noise field: **9/160801 census samples = 0.01%**. Its
  hills_dramatic variant is an exact duplicate → permanent 0%.

Bonus finding (pre-existing, NOT touched): tung_ghills, tung_tmountain,
tung_fisland and tung_death hills/base pairs are exact duplicates of each
other, and tung_sforest_hills == tung_meadow_hills — same all-or-nothing
shadowing within our own list.

### Remedy

Option (a) climate-point adjustment REJECTED on diagnosis: winning would
require displacing the containing tmountain/savanna boxes (disturbs the
other biomes — forbidden) and fbdfe5b already measured tie flips as
all-or-nothing. Option (b) implemented: **reserved rare cells** in the
existing registered BiomePrevalenceFilter (inverse of thinning). A second
seeded hash (different constants than KEEP_RATIO's) reserves
**RESERVE_RATIO = 0.04** of the 1024-block cells; in a reserved cell a
VANILLA LAND pick is replaced by one of the four archetype biomes, chosen
per-cell proportional to their V7.0 `BiomeType.generationWeight` provenance
(WASTELAND 10 : PILLAR 2 : TRIANGLE 2 : DEATH 1). Ocean/river/beach/cave
picks and ALL bicbiomecraft picks are never replaced → the other 32 biomes
are mathematically untouched. No new codec state — same save-safe
registered biome source.

### Census proof (same world/seed, matched windows)

±12.8k step 64 (160801 samples), before → after:
wland 0→**0.70%**, triangle 0→**0.31%**, pillar 0→**0.09%**,
death 0.01→**0.04%**; ours 21.1→22.2%. ±25.6k step 128 (less lumpy):
wland **0.88%**, pillar **0.22%**, triangle **0.17%**, death **0.13%** —
combined **1.40%**, inside the 1-3% target. Stability: every other biome's
sample count is **byte-identical** to baseline in the matched window
(swinter 7525, sforest 7494/5178, ghills 3015, gswamp 1736, savanna
1024/614, ... dmountain 19). Five consecutive boot/save/reload cycles:
filter decoded from level.dat each time, zero ERROR lines, clean
"All dimensions are saved".

### Needs in-game eyes (task #40 + saplings)

- The five sapling items/blocks read as their V7.0 art (pink-red tung, red
  nether, cyan glass, purple, yellow) in world and inventory, untinted.
- New terrain: occasional 1024-block patches of Tung Wasteland (sandstone,
  dead bushes), rarer Pillar/Triangle geometric patches, rare Tung Death
  (netherrack/soul sand). Patch edges are hard cell borders — judge whether
  the transition reads acceptably.
- RESERVE_RATIO (BiomePrevalenceFilter) is the single tuning knob:
  0.04 of cells ≈ 1.4% surfaced combined share (~1/3 of cells are
  replaceable vanilla land). Per-archetype mix follows the V7.0 weights.

## Duplicate climate points: every variant pair now generates (2026-06-12, session 8 cont.)

Follow-up to task #40: BBC_BIOMEDIAG had flagged seven variant pairs that
declare IDENTICAL ParameterPoints, so the RTree fitness tie silences one
member of each pair forever (dead registered content). Root cause is a
systematic bug in the 1.18.2-era getClimateParameters mapping: five
archetype cases (HILLS, MOUNTAIN, ISLAND, DEATH, WASTELAND) never branch
on isHills, GEOMETRIC_PILLAR/TRIANGLE shared one case, and FOREST-hills /
MEADOW-hills coincidentally resolve to the same (T,H,C,E=moderate,W=full)
tuple.

### What was tried first, and what the census measured

The "honest" fix — partition each duplicated box into two disjoint
weirdness halves whose union is exactly the original box — is
share-conserving on paper (min of the halves' fitness == the original
box's fitness at every target). Applied to ALL seven pairs it passed the
probe diagnosis (every dead variant started winning its half) but the
census showed the rebuilt RTree had reshuffled exact-fitness-0 ties among
UNRELATED biomes in the crowded erosion=moderate band: swinter_hills
2.59→4.55%, gswamp_hills 1.08→3.29%, base_hills 0.30→1.27%, while
sforest_hills collapsed 3.22→0.23% and ghills 1.87→0.19% total; the
coastal fisland pair lost most of its ties to vanilla (0.10→0.04%).
Conclusion: partitions are only safe for boxes whose fitness-0 ties are
with themselves or sparse vanilla regions.

### Shipped hybrid

1. **Climate partitions kept** for the isolated boxes — MOUNTAIN
   (surface W[-1..0] / hills W[0..1]), DEATH (W[-1..-0.7] / [-0.7..-0.4]),
   WASTELAND (W[-1..-0.6] / [-0.6..-0.2]), and GEOMETRIC split into two
   real cases (PILLAR W[0.4..0.7], TRIANGLE W[0.7..1.0]). These give
   organic, noise-shaped variant boundaries.
2. **VARIANT_ROTATION (new, in BiomePrevalenceFilter)** for the contested
   pairs — ghills surface↔hills, sforest_hills↔meadow_hills,
   fisland island↔hills_gentle. The climate list stays bit-for-bit
   unchanged (zero RTree impact possible, by construction); after the
   delegate resolves a biome (and after thinning), a third seeded
   per-1024-block-cell hash swaps VARIANT_SPLIT=50% of the winning twin's
   cells to its silenced sibling. 50/50 follows V7.0 provenance
   (FOREST=3 vs MEADOW=3 equal; profile tiers of one biome carry no
   distinct V7.0 weights).
3. **Reservation now rotates terrain variants** for wland/death
   (weights [10,10,4,4,1,1] — archetype proportions still exactly
   10:2:2:1), so wland_hills_moderate and tung_death_hills_dramatic also
   occur in reserved cells.

### Census proof (same world/seed, matched windows, post-#40 baseline)

±12.8k step 64: sforest_hills 5178 → 2687 + meadow_hills 2491 (**sum
5178, exact**); ghills 3015 → 1535 + 1480 (**3015, exact**); fisland
158 → 58 + 100 (**158, exact**); tmountain 335 → 172 + 142 (314, −6%);
wland 1119 → 711 + 507. Previously-reshuffled biomes byte-identical
again: swinter_hills 4157, gswamp_hills 1736, base_hills 480,
savanna_hills 1024, jungle_hills 513, all the rest unchanged.
±25.6k step 128: sforest+meadow 2562+2608 = 5170 (exact), ghills
1449+1473 = 2922 (exact), fisland 86+138 = 224 (exact), pillar 357 and
triangle 280 exact, death total 202 vs 203, tmountain 415 vs 487
(−0.04pp), wland 1520 vs 1420 (+0.06pp), savanna_surface 765 vs 800
(−0.02pp); ours total 21.8% unchanged. Zero ERROR lines; clean
"All dimensions are saved" on every cycle.

Residual (documented in code): the three rotation pairs still declare
duplicate points in the climate list BY DESIGN (BBC_BIOMEDIAG still
prints 3 DUPLICATE lines for them — expected); the de-dup is delivered
post-selection. Remaining containment-shadowed singles (mega_jungle both
variants, rainforest_hills, sall_trees_hills, dmountain_surface — losers
to a CONTAINING box of a different biome, not duplicates) are a separate
follow-up with the same two options.

### Needs in-game eyes (variants)

- Former tung_sforest_hills areas: half are now Tung Meadow hills
  (sparse-tree meadow vs forest) in 1024-block patches.
- ghills areas: half now use the hills_moderate terrain profile —
  same ORANGE biome, hillier ground, square patch borders.
- tmountain/death/wland variant borders follow weirdness noise
  (organic shapes, no grid).
- VARIANT_SPLIT (BiomePrevalenceFilter) tunes the rotation ratio;
  RESERVE_RATIO and KEEP_RATIO unchanged.

## Containment-shadowed singles: all 36 biomes now generate (2026-06-12, session 8 cont.)

The last known distribution gap. Re-verified before touching anything:
five entries still won 0/243 diag probes and had 0 census samples in
every window — the third distinct loss mechanism after the climate-gated
archetypes (#40) and the exact-duplicate pairs:

- mega_jungle_surface ⊂ jungle_surface (H[0.3..1] ⊂ H[0.1..1]; its
  T≤0.55 corner additionally under rainforest_surface)
- mega_jungle_hills ⊂ jungle_hills
- rainforest_hills ⊂ jungle_hills (one winner shadowing TWO entries)
- sall_trees_hills ⊂ gswamp_hills (its W≥0.2 part)
- dmountain_surface ⊂ savanna_hills (its hot-dry T≥0.55/H≤−0.35 corner)

A box that is a strict SUBSET of another biome's box ties at fitness 0
everywhere inside it; the RTree structure artifact gives every such tie
to the containing box, on every seed, forever.

### Mechanism: SHADOW_ROTATION (BiomePrevalenceFilter)

Climate list again untouched (the partition experiment already proved
RTree rebuilds reshuffle unrelated biomes). Unlike a duplicate twin, a
containment winner ALSO wins legitimately OUTSIDE the shadowed sub-box,
so blind cell rotation would leak the shadowed biome into climate
regions it never declared. Therefore: when the delegate picks a
registered winner, the actual Climate.TargetPoint is sampled
(`sampler.sample(qx,qy,qz)`), each shadowed entry becomes a candidate
ONLY where its declared box CONTAINS the target on the five
y-independent axes (depth excluded — all injected entries declare
depth=point(0)/offset=0, so its penalty cancels out of the tie; T/H/C/
E/W are y-independent, making the test constant per column), and a
seeded per-1024-block-cell pick weighted by the archetypes' V7.0
generationWeights (JUNGLE 4 : MEGA_JUNGLE 4 : RAINFOREST 2; SWAMP 4 :
ALL_TREES 3; SAVANNA 8 : DESERT_MOUNTAIN 4) chooses among the tied
candidates. Outside the shadowed boxes nothing changes; no third biome
can move, by construction. Resample cost only on the ~2% of positions
where a registered winner was picked.

Deliberate residual (documented in code): rainforest_surface also
shadows part of mega_jungle_surface's box but is NOT registered as a
winner — weights 2-vs-4 would hand 2/3 of its healthy 0.22% share to
mega. Mega gets its presence from the jungle_surface regions instead.

### Census proof (both windows, vs previous commit's state)

Group sums conserve EXACTLY, everything else byte-identical:
±12.8k step 64 — jungle_surface 217 → 124 + mega_surface 93 (=217);
jungle_hills 513 → 390 + mega_hills 62 + rainforest_hills 61 (=513);
gswamp_hills 1736 → 1572 + sall_trees_hills 164 (=1736); savanna_hills
1024 → 980 + dmountain_surface 44 (=1024). ±25.6k step 128 —
210→179+31, 700→525+119+56, 1411→1225+186, 1091→1075+16, all exact;
rainforest_surface 512/357 untouched; ours 22.3%/21.8% unchanged; zero
errors, clean saves.

**Milestone: every one of the 36 registered biomes now has nonzero
presence in a single ±12.8k census window.** Previously dead at ~0%:
14 of 36 (4 gated archetype entries incl. variants, 7 duplicate-pair
members, 5 containment-shadowed; some overlap) — all now generating.

### Needs in-game eyes (shadow groups)

- Humid jungle areas: some former Tung Jungle patches are now Mega
  Jungle (bigger trees) or Rainforest hills — borders follow climate
  contours within 1024-block cell granularity.
- gswamp hills areas with high weirdness: some patches now Sall Trees
  hills (mixed tree types).
- Hot-dry savanna hills corners: occasional Desert Mountain surface.
- Knobs: SHADOW_ROTATION/SHADOW_WEIGHTS (per-group), VARIANT_SPLIT,
  RESERVE_RATIO, KEEP_RATIO — all in BiomePrevalenceFilter.

## Production-only fix: TerrainNoiseInjector SRG names (2026-06-12, session 8 cont.)

### The bug

User's production Prism log:
`NoSuchFieldException: settings` at TerrainNoiseInjector.onWorldLoad:78 →
"[BicTerrain] Terrain noise injection FAILED." → terrain ran pure vanilla.
Root cause: reflection used dev (mojmap) member names only. Dev runs remap
MC to official names so it always worked there; production Forge 1.19.4
ships OFFICIAL class names but SRG member names (f_xxxxx_/m_xxxxx_), so the
first `getDeclaredField("settings")` threw. A dev run can never catch this.

### The fix

New `TerrainNoiseInjector.getField(Class, devName, srgName)` helper: tries
the mojmap name, falls back to the SRG name; DEBUG-logs which one matched;
throws NoSuchFieldException naming BOTH if neither exists (the existing
LOUD ERROR catch is unchanged). Applied to all three MC reflective lookups:

| Class | dev (mojmap) | production SRG |
|---|---|---|
| NoiseBasedChunkGenerator | settings | f_64318_ |
| NoiseGeneratorSettings (record) | noiseRouter | f_209353_ |
| Holder.Reference | value | f_205752_ |

`Unsafe.theUnsafe` is JDK — never remapped, left single-name.

### Ground truth (production SRG jar + tsrg)

javap -p against PrismLauncher's
client-1.19.4-20230314.122934-srg.jar (the actual production classes):
- `private final net.minecraft.core.Holder<...NoiseGeneratorSettings> f_64318_;`
  on NoiseBasedChunkGenerator (only Holder<NoiseGeneratorSettings> field)
- `private final net.minecraft.world.level.levelgen.NoiseRouter f_209353_;`
  on NoiseGeneratorSettings (only NoiseRouter field)
- `private T f_205752_;` on Holder$Reference (only T field; non-final, so
  the Unsafe swap still works)

Cross-checked in srg_to_official_1.19.4.tsrg (ForgeGradle cache): line
182787 `f_64318_ settings` under NoiseBasedChunkGenerator (182784), 183232
`f_209353_ noiseRouter` under NoiseGeneratorSettings (183227), 63407
`f_205752_ value` under Holder$Reference (63403). Record accessors and the
`new NoiseRouter(...)` / `new NoiseGeneratorSettings(...)` constructor
calls are direct (non-reflective) — reobfJar remaps those at build time.

### Whole-tree reflection audit

Grepped src/main/java for getDeclaredField/Method, Class.forName,
getMethod/getField, getDeclaredConstructor, MethodHandles, unreflect,
setAccessible, ObfuscationReflectionHelper. Only 4 files use reflection:
- **TerrainNoiseInjector** — 3 MC lookups, dev-names only → FIXED (dual-name).
- **BiomePrevalenceFilter** (wired) — ObfuscationReflectionHelper with SRG
  `m_274409_` (MultiNoiseBiomeSource#parameters, tsrg 157179) and `f_62137_`
  (ChunkGenerator#biomeSource, tsrg 177180). ORH remaps SRG→runtime in dev;
  SRG IS the runtime name in production → already correct, untouched.
- **DebugWorldGenDriver** (wired, env-var gated, inert in play) — ORH with
  SRG `m_274409_` → already correct, untouched.
- **BiomeSourceInjector** — SHELVED/unwired (no event registration anywhere);
  uses dev-only names → not production-reachable; added a WARNING comment so
  re-enabling it doesn't reintroduce this bug class.
- Coremod `biome_injection_transformer.js` uses SRG `m_187175_`
  (MultiNoiseBiomeSource#addBiomes, tsrg 157351) — confirmed working in
  production, untouched. ZoneStorage/ClientProxy/TintedBlockModelLoader/
  ClientZoneSync etc.: no reflection.

### Verification

- compileJava + full build clean (reobfJar OK).
- Reobf'd jar bytecode (javap -c) carries all three dual-name string pairs.
- Dev runServer:
  `[BicTerrain] Injected terrain noise into NoiseRouter finalDensity (seed=3856978937433817112, sharpness=0.15, intensity=0.6).`
  plus DEBUG `Resolved NoiseBasedChunkGenerator.settings via dev (mojmap) name.`
  (and noiseRouter/value equivalents).
- Jar deployed to PrismLauncher instances/1.19.4/minecraft/mods/ (694937 bytes).
- Production proof = next Prism launch: grep latest.log for
  `[BicTerrain] Injected terrain noise into NoiseRouter finalDensity`.
