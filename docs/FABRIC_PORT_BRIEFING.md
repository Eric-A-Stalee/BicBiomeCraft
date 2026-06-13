# BicBiomeCraft Fabric Port Briefing

Written 2026-06-13 for the Fabric port agent (task #32). This file IS the context.
Read it completely before writing any code.

## What this mod is

BicBiomeCraft is a biome expansion mod adding 36 registered biomes × 16 sub-biome zones = 252
unique biome+zone combinations to the Minecraft overworld. Originally created for MC 1.4.2 by
tung362, rebuilt from decompiled sources across 13 incremental version migrations (1.7.10→1.20.1).
The 1.20.1 Forge version is fully working and production-verified.

## Architecture (three layers — the key to this port)

### Data layer (26 files, `com.bicbiomecraft.data`)
Pure Java records/enums. **ZERO Minecraft imports.** Port VERBATIM — do not touch.
- BiomeDefinition/BiomeDefinitions — 54 definitions, all V7.0 values
- BiomeType — 19 archetypes (GRASSLAND, FOREST, JUNGLE, etc.)
- ZoneType — 16 sub-biome zones (8 cosmetic, 4 exotic, 4 hybrid)
- ZoneResolver — Voronoi cell assignment, blend/edge sampling
- ZoneWeightTables — per-archetype zone probability tables
- ColorScheme, TerrainProfile, MaterialDefinition, TreeDefinition, etc.

### API layer (8 files, `com.bicbiomecraft.api`)
Interfaces: IBiomeBehavior, IBiomeFactory, IBlockFactory, IItemFactory, ITreeGenerator,
IColorProvider, IEntityFactory, IModRegistry. Port VERBATIM.

### Color layer (4 files, `com.bicbiomecraft.color`)
IColorProvider implementations. Port VERBATIM.

### Implementation layer (67 files, `com.bicbiomecraft.impl`)
ALL Forge-specific code lives here. This is what gets rewritten for Fabric. Details below.

## Forge mechanisms → Fabric equivalents

### 1. BIOME INJECTION (the crown jewel — highest priority)

**Forge**: JS coremod (`biome_injection_transformer.js`) patches `OverworldBiomeBuilder.addBiomes()`
at bytecode level (inserts INVOKESTATIC before last RETURN targeting SRG name `m_187175_`).
`BiomeInjectionHook.injectBiomes()` is the static callback — iterates BiomeDefinitions,
maps each to a `Climate.ParameterPoint`, hands (point, key) pairs to the consumer.

**Fabric**: Replace the JS coremod with a **Mixin** on `OverworldBiomeBuilder`. Target the same
method `addBiomes(Consumer<...>)` with `@Inject(method="addBiomes", at=@At("TAIL"))`. The
`BiomeInjectionHook` class stays nearly identical — just called from the Mixin instead of
the JS transformer. No SRG names needed (Fabric uses intermediary/yarn mappings; Mixin
handles remapping). This is architecturally CLEANER than the Forge version.

### 2. BIOME PREVALENCE FILTER (novel distribution system)

**Forge**: `BiomePrevalenceFilter` is a registered `BiomeSource` wrapper (codec-registered via
`ForgeRegistries`). It wraps `MultiNoiseBiomeSource`, intercepts `getNoiseBiome()`, and applies
four post-resolution mechanisms:
- KEEP_RATIO=0.35 thinning of plain TUNG/ORANGE
- RESERVE_RATIO=0.04 for rare archetypes (death/wasteland/geometric)
- VARIANT_SPLIT=0.50 rotation for duplicate-point pairs
- SHADOW_ROTATION for containment-shadowed biomes
Uses `ObfuscationReflectionHelper` to access `MultiNoiseBiomeSource.parameters` (SRG `m_274409_`)
and cached parameter list (SRG `f_62137_`).

**Fabric**: Replace reflection with **Mixin accessor interfaces** on `MultiNoiseBiomeSource`
(`@Accessor` for fields, `@Invoker` for methods). The filter logic (the algorithms, knobs,
seeded hashes) ports VERBATIM — it's pure Java math. Registration changes from ForgeRegistries
codec to Fabric's `Registry.register()` pattern for biome sources. The census tooling
(DebugWorldGenDriver, BBC_ZONETALLY, BBC_BIOMEDIAG, BBC_FORCEGEN) ports unchanged.

### 3. TERRAIN NOISE INJECTION

**Forge**: `TerrainNoiseInjector` uses reflection + `sun.misc.Unsafe` to wrap
`NoiseRouter.finalDensity` inside a `NoiseBasedChunkGenerator`. Reflects through:
generator.settings → Holder<NoiseGeneratorSettings> → record fields → reconstructs the record
→ swaps value inside Holder.Reference via Unsafe. Uses dual-name lookup (mojmap + SRG).

**Fabric**: Replace with a **Mixin** on `NoiseBasedChunkGenerator` or `NoiseRouter`. Either
`@Redirect` the finalDensity access, or `@Inject` at world creation to wrap the density
function. The Unsafe hack becomes unnecessary — Mixin can directly access and modify fields.
`BicTerrainNoise` and `BicTerrainDensityFunction` port verbatim (pure math + MC interfaces).

### 4. REGISTRATION

**Forge**: `RegistrationHandler` uses `RegisterEvent` (Forge 1.20.1 pattern). Blocks, items,
entity types, features registered via event callbacks. `ModBlocks`, `ModItems`, `ModEntities`,
`ModWorldGen` hold static registries.

**Fabric**: Use Fabric's `Registry.register()` in a mod initializer. Blocks/items/entities
register in `onInitialize()`. Features register similarly. The parameterized classes
(ParameterizedLogBlock, ParameterizedLeafBlock, etc.) port with minimal changes — they extend
vanilla MC classes, and Fabric uses the same MC class hierarchy.

### 5. EVENTS → FABRIC API CALLBACKS

| Forge Event | Fabric Equivalent |
|---|---|
| `RegisterEvent` | `Registry.register()` in initializer |
| `FMLCommonSetupEvent` | `ModInitializer.onInitialize()` |
| `FMLClientSetupEvent` | `ClientModInitializer.onInitializeClient()` |
| `RegisterColorHandlersEvent.Block/Item` | `ColorProviderRegistry.BLOCK/ITEM.register()` |
| `EntityRenderersEvent.RegisterLayerDefinitions` | `EntityModelLayerRegistry.registerModelLayer()` |
| `EntityRenderersEvent.RegisterRenderers` | `EntityRendererRegistry.register()` |
| `RegisterGuiOverlaysEvent` | `HudRenderCallback.EVENT.register()` |
| `LevelEvent.Load/Unload` | `ServerWorldEvents.LOAD/UNLOAD` |
| `ServerTickEvent` | `ServerTickEvents.END_SERVER_TICK` |
| `ServerStoppingEvent` | `ServerLifecycleEvents.SERVER_STOPPING` |
| `LivingSpawnEvent.CheckSpawn` | `ALLOW_SPAWN_MONSTER` or Mixin |
| `BlockToolModificationEvent` (shovel flatten) | Mixin on `ShovelItem` or use `UseBlockCallback` |
| `AddPackFindersEvent` | `ResourceManagerHelper.registerBuiltinResourcePack()` or Mixin on `PackRepository` |

### 6. NETWORKING (zone sync)

**Forge**: `SimpleChannel` (NetworkRegistry) with `ZoneSyncMessage` (encode/decode/handle).
`ZoneSyncEventHandler` sends zone data server→client on `ChunkWatchEvent.Watch`.
`ZoneSyncHandler` receives on client, stores in client-side `ZoneStorage`, triggers chunk re-render.
`ClientZoneSync` handles client-side operations (dist-split from server code).

**Fabric**: Use Fabric Networking API (`ServerPlayNetworking.send()` / `ClientPlayNetworking.
registerGlobalReceiver()`). Same packet structure, different registration. For chunk-watch
equivalent: `ServerChunkEvents.CHUNK_LOAD` or `ServerPlayConnectionEvents.JOIN` for initial sync.

### 7. RUNTIME DATA/RESOURCE PACKS

**Forge**: `RuntimeDataPack` implements `PackResources`, serves in-memory biome JSONs
(SERVER_DATA, format 15) and grass blockstate/model JSONs (CLIENT_RESOURCES, format 15).
Registered via `AddPackFindersEvent`, `required=true` for auto-enable.

**Fabric**: Fabric has `ResourceManagerHelper.registerBuiltinResourcePack()` but that's for
on-disk packs. For in-memory: implement `ResourcePack` interface (Fabric's name for
PackResources) and register via Mixin on `MinecraftServer` pack repository setup, OR use
the Fabric Resource Loader API's `ModResourcePack`. The biome/resource generators
(`BiomeJsonGenerator`, `ClientResourceJsonGenerator`) port verbatim — pure Java.

### 8. BIOME REGISTRATION (data-driven)

**Forge**: Biomes ship as JSON generated at runtime by `BiomeJsonGenerator` (in-memory datapack).
Zone features attached via `forge:add_features` biome modifier JSONs + `has_zone_features` tag.

**Fabric**: Biomes still data-driven JSON (same generator). Feature injection via Fabric's
biome modification API: `BiomeModifications.addFeature()` in the initializer, targeting biomes
by tag or predicate. No biome modifier JSONs needed — it's a direct API call.

### 9. DYNAMIC MODELS

**Forge**: `TintedBlockModelLoader` implements `IGeometryLoader` (Forge model extension).
Generates tinted log/leaf/sapling models at bake time from vanilla textures.
`ClientRegistrationHandler` registers it on `ModelEvent.RegisterGeometryLoaders`.

**Fabric**: Fabric has `ModelLoadingPlugin` (FRAPI/FAPI model loading). Register a
`ModelResolver` that generates the same tinted models. Alternatively, use Fabric Rendering API
(`FabricBakedModel`) for custom quad generation. The model generation LOGIC ports verbatim.

### 10. BLOCK RENDER LAYERS

**Forge**: Already uses `render_type` field in block model JSONs for most blocks.
Some set via deprecated `ItemBlockRenderTypes.setRenderLayer()`.

**Fabric**: `BlockRenderLayerMap.INSTANCE.putBlock()` in client initializer. Direct API, no
deprecation concerns.

## Files that port VERBATIM (zero or trivial changes)

- ALL 26 data layer files
- ALL 8 api layer files  
- ALL 4 color layer files
- `BicTerrainNoise.java` (pure math)
- `BiomeJsonGenerator.java` (pure Java, zero MC imports)
- `ClientResourceJsonGenerator.java` (pure Java)
- `ParameterizedBiome.java` (mostly data mapping — MC imports are standard classes)
- `ZoneStorage.java` (SavedData → Fabric's `PersistentState`, otherwise identical)
- `ZoneResolver` is in the data layer (verbatim)
- `DebugWorldGenDriver.java` (env-gated, standard MC server APIs)
- All entity classes (extend vanilla MC entity classes, same on Fabric)
- All parameterized block/item classes (extend vanilla MC classes)
- `StructureTagGenerator.java`, `BiomeInjectionHook.java` (near-verbatim)

## Files that need REWRITING for Fabric

- `BicBiomeCraft.java` → split into `BicBiomeCraftMod` (ModInitializer) + 
  `BicBiomeCraftClient` (ClientModInitializer)
- `RegistrationHandler.java` → inline into initializer using Registry.register()
- `ClientRegistrationHandler.java` → client initializer
- `TerrainNoiseInjector.java` → Mixin (replaces reflection+Unsafe)
- `BiomePrevalenceFilter.java` → Mixin accessors (replaces ObfuscationReflectionHelper)
- `RuntimeDataPack.java` → Fabric resource pack API
- `TintedBlockModelLoader.java` → Fabric model loading API
- `SubBiomeOverlay.java` → HudRenderCallback
- `SubBiomeSpawnHandler.java` → Fabric spawn restriction API or Mixin
- `ZoneSyncEventHandler.java` → Fabric networking + ServerChunkEvents
- `ZoneSyncHandler.java` → ClientPlayNetworking receiver
- `ClientZoneSync.java` → merge into client networking
- `ZoneSyncMessage.java` → Fabric CustomPayload or manual encode/decode
- `ZoneWorldGenHandler.java` → BiomeModifications API (replaces biome modifier JSONs)
- `ClientProxy.java` → client initializer (color handlers, render layers, renderers)
- `biome_injection_transformer.js` → DELETE (replaced by Mixin)
- `coremods.json` → DELETE
- `ModWorldGen.java` → adapt registration
- `ModBiomes.java` → adapt if biome key registration differs

## Build system

**Forge**: ForgeGradle + mods.toml + coremods.json
**Fabric**: Fabric Loom + fabric.mod.json + Mixin config JSON

The new branch needs a complete `build.gradle` for Fabric Loom targeting MC 1.20.1.
Use Fabric template generator or write from scratch.
Fabric API version for 1.20.1: check https://modrinth.com/mod/fabric-api for the latest
0.92.x build (verify — don't guess).
Yarn mappings for 1.20.1: `net.fabricmc:yarn:1.20.1+build.10` (verify).

## Key constants (preserve exactly)

- EXOTIC_AMPLIFIER=2.0, EXOTIC_SEED_CAP=0.10
- KEEP_RATIO=0.35, RESERVE_RATIO=0.04, VARIANT_SPLIT=0.50
- CONSENSUS_RADIUS=16, ZONE_BLEND_WIDTH=3
- EXOTIC_SEED_OFFSET=0xEE501C_5EED_00L
- Terrain noise: sharpness=0.15, intensity=0.6
- Climate parameters: all values in BiomeInjectionHook.getClimateParameters()
- Zone weights: all values in ZoneWeightTables
- Colors: all values in BiomeDefinitions, ColorScheme, ZoneType

## What SUCCESS looks like

1. `./gradlew build` produces a working jar
2. Game launches with Fabric Loader + Fabric API + the mod
3. "injected 36 biomes" equivalent log line (from the Mixin, not a coremod)
4. Terrain noise injection working (via Mixin, not Unsafe)
5. All 36 biomes generate; prevalence filter active; census matches Forge numbers
6. Zone surfaces, trees, vegetation, grass identity all working
7. F3 overlay shows sub-biome info
8. Zone sync server→client working
9. DH + Sodium + Iris all compatible (this is the DRIVING GOAL of the port)
10. Tinted grass blocks render with MaterialColor for DH LOD

## What to read from the Forge branch

All source is on mc/1.20.1. Read files via `git show mc/1.20.1:<path>`.
Key files to study before writing code:
- `impl/BicBiomeCraft.java` — mod entry, event wiring, understand the full init sequence
- `impl/BiomeInjectionHook.java` — the climate parameter mapping (port near-verbatim)
- `impl/BiomePrevalenceFilter.java` — the distribution algorithms (port the logic)
- `impl/TerrainNoiseInjector.java` — understand what it wraps and why
- `impl/ZoneStorage.java` — consensus, persistence, exotic seed-through
- `impl/ZoneSurfaceFeature.java` + `ZoneDecorationFeature.java` — the worldgen features
- `impl/RuntimeDataPack.java` — in-memory pack pattern
- `impl/ClientProxy.java` — all client-side wiring
- `resources/META-INF/biome_injection_transformer.js` — understand what it patches (to write the Mixin)
- `docs/archive/AGENT_SUMMARY_port_1.20.1.md` — full evidence log

## DH + Shaders: the driving goal

The entire reason for this Fabric port is Distant Horizons + Iris shader compatibility.
On Forge 1.20.1, Oculus (the Iris fork) cannot render DH LODs while shaders are active.
On Fabric 1.20.1, Iris 1.7+ natively supports DH 2.1+ with shader-aware LOD rendering.
The mod must be tested with: Sodium + Iris + Distant Horizons + a DH-compatible shaderpack.
Tinted grass blocks must render correct MaterialColor in DH LODs at distance.
