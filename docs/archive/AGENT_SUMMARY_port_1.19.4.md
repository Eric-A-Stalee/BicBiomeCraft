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
