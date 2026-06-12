# Forward Port Plan: mc/1.18.2 → mc/1.19.4 → mc/1.20.1

Status: PHASE 1 COMPLETE (2026-06-12, gate passed in production) — PHASE 2 READY
Tasks: #34 (→1.19.4) DONE, #35 (→1.20.1) next

## Phase 1 outcome (2026-06-12)

mc/1.19.4 at a2da086: full port + 17 follow-up commits from production playtesting. End-to-end
production verification passed (Prism + DH + Rubidium): coremod injection, ALL 36 biomes generating
(14 were dead at ~0% — three loss mechanisms, see design doc Phase 7a), zone system, trees and
vegetation, grass identity + blending, runtime data/resource packs, dedicated server, trimodal
terrain noise (flat=22/mod=40/dram=36 measured in production). Full evidence:
docs/archive/AGENT_SUMMARY_port_1.19.4.md. Backup remote: github.com/Eric-A-Stalee/BicBiomeCraft.

**Phase 2 must-carry (new since this plan was written):**
- BiomePrevalenceFilter + knobs (KEEP_RATIO=0.35, RESERVE_RATIO=0.04, VARIANT_SPLIT=0.5,
  SHADOW_ROTATION/SHADOW_WEIGHTS) — re-run the census on 1.20.1; distribution must match 1.19.4
- RuntimeDataPack: SERVER_DATA + CLIENT_RESOURCES in-memory packs — re-verify both pack_formats
  for 1.20.1 from SharedConstants
- BiomeJsonGenerator (pure Java) — biome JSON schema may shift on 1.20 (has_precipitation etc. —
  verify against vanilla 1.20.1 worldgen JSON)
- Dual-name reflection (TerrainNoiseInjector): re-verify 1.20.1 SRG ids via javap on the production
  srg jar — DEV RUNS CANNOT CATCH SRG BREAKS; production Prism verification is mandatory
- Dist-split client handlers (ClientRegistrationHandler, ClientZoneSync) — keep server-safe
- Biome modifier JSONs + zone tag; DebugWorldGenDriver + BBC_BIOMEDIAG census tooling

## Ground Rules

1. **Diff is the source of truth.** `git diff mc/1.19.4..mc/1.18.2` defines the scope —
   EVERYTHING that differs gets dispositioned. No checklists of "recent fixes"; the port
   covers all work ever done on 1.18.2.
2. **Sequential.** 1.19.4 is fully ported, built, and verified before 1.20.1 starts.
3. **Worktree isolation.** Port agents work in `isolation: worktree` on the target branch.
   The main checkout stays on mc/1.18.2 at all times.
4. **Every diff file gets one of four dispositions** (recorded in a disposition log):
   - **PORT** — copy verbatim (data layer, most resources, docs)
   - **ADAPT** — port content, translate APIs (impl layer, some resource formats)
   - **KEEP** — target branch's version-specific state is correct
     (build.gradle, gradle.properties, mods.toml Forge versions, pack.mcmeta format)
   - **DELETE** — removed on 1.18.2, remove on target too
     (ModDictionaries.java, BicChunkProvider.java)
5. **Port functionality, not just code.** Compilation is not success. The zone system,
   biome injection, and terrain noise must FUNCTION in-game.
6. **Preserve original values.** Climate parameters, noise thresholds, weights, colors —
   never changed without user approval.
7. **Backwards verification is mandatory.** After porting, re-run the diff. Every remaining
   hunk must be a justified version-specific API difference, listed in the agent summary.

## Preflight Audit (2026-06-11, vs mc/1.19.4)

261 files differ: 45 impl java, 5 data java, 99 assets, 77 data resources,
2 META-INF (coremod), 31 docs, pack.mcmeta, .gitignore.

**Java files that DO NOT EXIST on 1.19.4 (the core of sessions 5–6):**
- `data/StructureAffinity.java` — structure affinity data layer
- `impl/BiomeInjectionHook.java` — coremod hook, 36 biomes w/ climate params
- `impl/BiomeSourceInjector.java` — shelved reference (port as-is, unwired)
- `impl/TerrainNoiseInjector.java` — NoiseRouter finalDensity wrapper
- `impl/ZoneSurfaceFeature.java` — per-column zone surface replacement
- `impl/ZoneDecorationFeature.java` — per-position trees/vegetation/clouds/spawns
- `impl/ZoneWorldGenHandler.java` — feature + structure injection into biomes
- `impl/ParameterizedGrassBlock.java` — tinted grass blocks (DH LOD)
- `impl/StructureTagGenerator.java` — structure tag generation

**1.19.4-only files to DELETE:** `impl/ModDictionaries.java`, `impl/BicChunkProvider.java`
(removed on 1.18.2 in 055b246; tag JSONs / TerrainNoiseInjector supersede them).

**Changed data-layer files (PORT verbatim, must keep zero MC imports):**
BiomeDefinitions, BiomeType, MaterialDefinitions, StructureAffinity, ZoneType.

**META-INF (ADAPT):** `coremods.json` + `biome_injection_transformer.js` — SRG method
name for `OverworldBiomeBuilder.addBiomes` must be re-verified per version.

## Phase 1 — Port to 1.19.4 (task #34)

### Known API cliffs 1.18.2 → 1.19.4
Verify each against the existing mc/1.19.4 baseline (it compiles and uses the
correct event APIs already — e.g. RegisterEvent replaced RegistryEvent there).
Do not assume; check the baseline and Forge 1.19.4 sources.

| Area | 1.18.2 | 1.19.4 |
|---|---|---|
| World events | `WorldEvent.Load/Unload` (event.world) | `LevelEvent.Load/Unload` (event.level), `getWorld()` → `getLevel()` |
| Biome feature injection | `BiomeLoadingEvent` (ZoneWorldGenHandler) | **REMOVED** → Forge BiomeModifier system (JSON + codec). Biggest structural change of the port. |
| Atlas registration | `TextureStitchEvent.Pre` (huge saplings) | **REMOVED** (1.19.3+) → `assets/minecraft/atlases/blocks.json` |
| F3 overlay | `RenderGameOverlayEvent` | `RegisterGuiOverlaysEvent` / `IGuiOverlay` |
| Render layers | `ItemBlockRenderTypes.setRenderLayer` | deprecated → `render_type` field in block model JSON |
| Registration | `RegistryEvent.Register<T>` | `RegisterEvent` (baseline already migrated — fit new blocks/items into its pattern) |
| Biome registration | RegistryEvent + coremod injection | verify how baseline registers biomes; biome keys MUST exist before BiomeInjectionHook references them |
| Coremod SRG | `m_187175_` (addBiomes) | re-verify in 1.19.4 mappings; silent no-match = no biomes |
| TerrainNoiseInjector | NoiseGeneratorSettings record (1.18.2 shape) | record fields changed — reflection chain AND reconstruction constructor must match the 1.19.4 record signature |
| Loot conditions | `minecraft:alternative` | still `alternative` on 1.19.4 (renames to `any_of` in 1.20) — keep |
| Mob spawn filtering | `LivingSpawnEvent.CheckSpawn` | check for deprecation/rename in SubBiomeSpawnHandler |

### Procedure
1. **Audit first** (traceability-first): generate the full diff file list, write the
   disposition log (PORT/ADAPT/KEEP/DELETE per file) BEFORE changing any code.
2. Port data layer verbatim; verify zero MC imports survive (`javac` standalone if possible).
3. Port resources; adapt formats flagged above (atlases JSON is NEW, render_type in models).
4. Port/adapt impl layer, including the two DELETEs.
5. Adapt the coremod: correct SRG name, verify transformer targets resolve.
6. Build in `/home/eas/BicBiomeCraft-1.19.4-dev/`:
   - rsync java + resources from worktree into the dev workspace
   - sandbox notes: gradle daemon fork may fail — use `./run-gradle.sh`; ensure
     `/tmp/jdk17` symlink exists and matches `org.gradle.java.home` in gradle.properties
     (volatile /tmp — recreate per session; see 1.18.2-dev for the working setup)
7. **Backwards diff audit**: `git diff mc/1.19.4..mc/1.18.2` again — every remaining hunk
   justified in the summary as a version-specific difference.
8. Write `AGENT_SUMMARY` (disposition log + remaining-diff justification + risks) in the
   worktree, commit everything on mc/1.19.4.
9. Launch runClient (foreground, NOT a background task) — capture the log checklist below.
10. User does in-game verification before Phase 2 begins.

## Phase 2 — Port to 1.20.1 (task #35)

Same procedure, scope = `git diff mc/1.20.1..mc/1.19.4` AFTER Phase 1 lands.

### Additional API cliffs 1.19.4 → 1.20.1
| Area | 1.19.4 | 1.20.1 |
|---|---|---|
| Loot conditions | `minecraft:alternative` | renamed `minecraft:any_of` (full circle from 1.18.2) — flip all 31+ leaf loot tables |
| Creative tabs | `CreativeModeTab` builder / event (verify baseline) | `BuildCreativeModeTabContentsEvent` |
| Coremod SRG | 1.19.4 name | re-verify again for 1.20.1 mappings |
| NoiseGeneratorSettings | 1.19.4 record shape | re-verify record fields again |
| BiomeModifier codecs | 1.19.4 form | mostly stable; verify registration event names |
| Overlay API | `RegisterGuiOverlaysEvent` | still present on Forge 1.20.1; verify signature |

1.20.1 is the TARGET version (MC Eternal 2 compatibility) — verification here is the
strictest, including the Distant Horizons production test.

## Verification Checklist (per version)

- [ ] Build succeeds (zero errors)
- [ ] Game launches without crash
- [ ] Coremod log: patch applied + "injected 36 biomes"
- [ ] Terrain noise log: "Injected terrain noise into NoiseRouter"
- [ ] Biomes appear in worldgen (F3 shows our biome names)
- [ ] Zone surfaces render (glass on glaciers, netherrack on nether zones)
- [ ] Trees + vegetation generate in our biomes (incl. mountains/high-Y biomes)
- [ ] Grass color matches zone (client sync + fallback seed)
- [ ] Tinted grass blocks: sides not black, shovel-flatten works, drops dirt / silk-touch self
- [ ] Entities render correctly (64x32 textures, no faces-on-legs)
- [ ] Clouds at high altitude, translucent, no occlusion bug
- [ ] Structures spawn (mineshaft + stronghold minimum; temples/villages per affinity)
- [ ] F3 sub-biome overlay shows zone info (overlay API was replaced — confirm explicitly)
- [ ] 1.20.1 only: Distant Horizons production test via Prism (tinted grass LOD colors)

## Execution Model (auto mode)

- One opus agent per phase, 1M context, `isolation: worktree`, briefed with this plan +
  the full diff. Architect verifies between phases (build output, backwards diff,
  spot-read ported files — especially ZoneWorldGenHandler's BiomeModifier rewrite).
- Phase gates: user in-game verification after each version.
- Commits land on the target mc/* branch only. No pushes. Main checkout untouched.

## After Both Ports

- Update living docs (design doc Phase 7), memory, task list (#34, #35 → completed)
- Production test instance for 1.20.1 (Prism + DH)
- Next: #36 coremod extraction, #37 dye extractor chain
