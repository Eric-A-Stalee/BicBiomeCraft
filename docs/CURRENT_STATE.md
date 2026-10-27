# Current State

## Explicit zone decoration slots and chromatic rainbow biome, October 2026

Data-layer commit `ca78384` on `data-layer`, integrated through a subtree pull. The user approved all three changes and asked that the previously unreachable definitions be included, not dropped.

- **Explicit zone slots.** `BiomeDefinitions.ZONE_VARIANTS` lists every (archetype, zone) decoration slot, replacing the first-match `(BiomeType, ColorScheme)` key. Primaries are unchanged. SSNOW_BIG_JUNGLE, GREEN_JUNGLE, PURPLE_JUNGLE and YELLOW_JUNGLE were never reachable before; they now share their mega-jungle color slots as alternates, picked once per Voronoi zone cell. The two-argument `forZone()` keeps primary-only behavior for other version branches.
- **Death's behavior flag.** `BiomeType.fixedZone()` (DEATH → NETHER) replaces the NETHER/DEAD ColorScheme checks for zone-variation opt-out and nether ores.
- **Rainbow biome.** `ALL_TREES` now rolls only the TUNG zone, so the CHROMATIC palette colors the whole biome instead of competing with fixed-color zones; its former exotic zones are gone too. Chromatic tree colors now use the same fixed palette seed as the client grass tint (`ChromaticColorProvider.DISPLAY_SEED`). Previously trees used the world seed, so they did not match the grass under them except in seed-0 worlds.

Existing saves keep stored zone assignments, and consensus can extend them into adjacent new chunks, so already-explored rainbow-biome areas may keep old color zones nearby. Equivalence: getZone() is unchanged for every other archetype (389,664 sampled rolls), and primary lookups are unchanged for all 304 (archetype, zone) pairs. `zoneVariantTableTest` (part of `check`) re-derives the old color-keyed lookup independently. Not yet seen in game.

## Datapack JSON migrated to 1.21.1 formats, October 2026

The shipped datapack still used pre-1.21 folder names, which 1.21.1 ignores without warning: `recipes/`, `loot_tables/`, `tags/blocks/` and `tags/items/` are now `recipe/`, `loot_table/`, `tags/block/` and `tags/item/`. Block loot table IDs keep their `blocks/` subfolder, and `tags/worldgen/biome/` and `neoforge/biome_modifier/` were already correct. All 126 recipe results now use the 1.20.5+ item stack shape (`{"id": ...}`; cooking results were bare strings). The 39 silk-touch `match_tool` conditions now use `predicates` → `minecraft:enchantments`; the old top-level `enchantments` key is ignored in 1.21, so those conditions would have matched any tool. These formats were checked against vanilla 1.21.1 data. `dataPackFormatTest` (part of `check`) passes on this tree and on vanilla 1.21.1 data, and fails on the previous tree. It has not yet been confirmed in game (crafting, smelting, block drops, leaf shears/silk touch, tool-gated mining).

## Shared biome classification integrated, September 2026

Pure-data metadata is committed as `2471d27` on `data-layer`, integrated into NeoForge 1.21.1 through subtree merge `f64e65b`. The version subtree matches the shared branch exactly. The separate implementation commit adds runtime general tags, preserved vanilla structure exclusions, optional adapters and regression tests. The committed build remains on BIF 2.1.0. See [classification design and validation](BIOME_COMPATIBILITY_2026_09.md).

Fresh checks pass: 1,910 classification checks, 103 ownership checks, mixed-tree suite and 36 surface-freezing integration cases. Actual registry tests, optional-mod absence and seven natural structure starts through FULL generation/save/reload pass within the documented scope. User approved the existing canonical Tung Forest temperature correction to 0.5 rather than the older installed 0.0; this can change its low-altitude snow and derived sky colour. Private operational evidence/deployment details remain outside the public update.

Earlier context remains active: family-noise offsets were playtested but not accepted as a convincing visual improvement, and are not included here. Gradual family preference remains an unresolved separate proposal, preserving surprising colours and exotic identities without simultaneous surface/decor/scale/weight changes. Dynamic Height upstream reporting, provenance-backed content work, climate refactors and deferred version migration remain separate TODOs. Previously accepted performance sign-off stays closed. Other-version subtree propagation is not automatic.

Updated 2026-09-17 (local date; repaired Dynamic Height save/reload verified). This is the operational companion to [the living design document](../BicBiomeCraft_Rebuild_Design_Document.md#part-14-current-architecture-and-validation), not a release announcement.

## Source publication scope, 2026-09-17

After the passed visual/reload/save smoke check, the user explicitly authorized committing and pushing the tested BBC and BIF source from Strix: BBC `mc/1.21.1-neoforge` (including prior local boundary commits) and BIF `neoforge-1.21.1`. This supersedes the earlier local-only/no-push restriction for those two source branches. It does not authorize binary releases, backports or Dynamic Height publication. Private Dynamic Height patch/binary, workspace handoffs, logs, worlds, unrelated Migration files and the existing submodule state stay outside this source publication. Git branch history and remote HEADs identify the resulting commits.

## Current work: optional vanilla ground snow and freezing through BIF

**2026-09-17:** implemented on Strix by the main session after the stopped implementation agent left no edits. BIF 2.1.0 and BBC integration build and pass CPU-only regressions. User authorized launch: a new desktop instance `bbc-snow-freezing` (BBC Snow - BIF Surface Freezing) received the hash-verified candidate pair, accepted Dynamic Height local.4, unchanged configs, and the preserved fresh same-seed template/preset. Existing instances/worlds remained untouched. First launch entered the world at 11:38 and saved all dimensions normally at 11:44; Java subsequently stopped and no crash report was created. BIF 2.1.0, all 36 injected biome keys and the dedicated config loaded. The user reported snow "massively improved if not fixed outright" and, after reopening, "still looks alright." Reload at 11:51 restored 4,205 sparse assignments; further exploration completed and the final save at 12:03:24 recorded 25,707 assignments and all dimensions saved. Minecraft then exited; no Java process or crash report remained. Visual and reload smoke checks pass for this seed/preset/stack. This is a tested release candidate, not a universal boundary guarantee. Runtime opt-out and an instrumented feature-list audit were not performed; their CPU/source coverage is recorded below, not a new required test campaign. The tested source is included in the authorized BBC/BIF branch publication described above. Evidence: Strix BBC `boundary-validation/snow-first-launch/` and `boundary-validation/snow-reload/latest.log`.

### Implemented policy and validation

- `BiomeInjectionAPI.setVanillaFreezeTopLayerParticipation(key, boolean)` registers a mod default; the matching getter reads that default. Unspecified defaults are false. Only keys actually emitted through BIF injection are eligible. BBC opts in all 36 generated biome IDs.
- Separate NeoForge SERVER config `biomeinjectionfix-surface-freezing.toml`: `enabled_biomes = []`, `disabled_biomes = []`; full biome IDs, disabled > enabled > API default. Config snapshots compile on Loading, ignore live Reloading, clear on Unloading. Restart/reopen the world for changes. Prevalence config is untouched.
- One BIF modifier adds the exact `minecraft:freeze_top_layer` holder at `TOP_LAYER_MODIFICATION` in `ADD`. Existing registrations are not duplicated or removed; unusual off-stage registrations warn and remain where their author placed them. No new snow algorithm or decoration mixin.
- Opt-out controls BIF's addition, not every possible snow block. Vanilla feature-origin biome filtering gates a whole-chunk pass, which then checks temperature per column. Weather, neighboring passes and other mods remain independent.
- Verified scheduling: vanilla deduplicates the same placed feature across nearby biome lists, but first applies `BiomeFilter` at the feature origin. Missing BBC membership can suppress that entire pass. The exact accepted RTF preset appends `decorate_snow` in `AFTER_EVERYTHING`; its implementation smooths/erodes existing snow, not initial freezing. BIF's ADD phase preserves vanilla-before-RTF processing order. NeoForge loads server configs before modifiers and refreshes feature indexes afterward. No late server-start registration was used.
- BIF regression: **70 CPU-only checks** including defaults/precedence, invalid IDs, real config Loading/Unloading and cross-world reset, exact resource codec resolution, feature phases, idempotence/off-stage preservation, shared-holder dedup and append ordering with vanilla's sorter. BBC integration checks all **36 IDs** against generated biome IDs and the real BIF modifier. Existing **103 ownership checks** and mixed-tree-budget suite still pass.
- Package inspection: BBC's original data-layer classes, assets and datapack entries unchanged; only injection-hook bytecode and required-dependency metadata differ from the accepted boundary jar. No tests packaged. Existing BIF prevalence/filter/mixin classes unchanged.
- Candidate BIF 2.1.0 SHA256: `dcf2340b3df49b269e2f75f0aa44a6f7660186e9a5c6d03af7a54df5bc50ebad`; candidate BBC SHA256: `90742ab9be30af99cc980b35756be0cd3e3293eee128d377345f88b59ccd6da8`. BBC build/dependency metadata now requires/pins BIF 2.1.0. Both accepted baseline jars are preserved separately.
- Final same-seed visual/reload/save smoke check passed. Consolidate the tested candidate; no new generation/performance campaign is planned. Only claim the tested scope: config opt-out has CPU regression coverage, not a separate gameplay comparison. The desktop pull helper remains pinned to old BIF 2.0.0 and MUST NOT be used to apply this new BBC jar until updated for a single installed BIF 2.1.0 jar. The authorized first deployment bypassed that helper and hash-verified both jars into the separate new `bbc-snow-freezing` instance; exactly one BIF jar is installed there.

### Accepted constraints

- Reuse the existing vanilla feature through BIF, not an additional BBC modifier. Do not create a global noise/zone redesign or duplicate custom snow feature.
- User accepts vanilla temperature-driven snow and water freezing throughout the biome's internal zones, including exotic zones, snow on eligible trees/surfaces, and possible covering of distinctive ground art. No zone-specific exemptions need to be designed unless testing reveals a concrete problem.
- New-generation-only behavior is fine. Compare fresh worlds with the same seed/preset; do not retrofit or repaint existing terrain.
- Keep the intentional ice/packed-ice overlap into vanilla biomes. User explicitly corrected the suggestion to add strict crystal placement guards: overlap smooths the transition and is not the defect under discussion.

### Findings already established; do not repeat the broad investigation

- Reported edge near X=-6794,Z=-5103 is BBC `swinter_surface` / WINTER with CRYSTAL_HYBRID adjoining vanilla `old_growth_spruce_taiga`. Nearby BBC chunks keep the same zone. Block-level biome zoom produces a curved boundary, not a universal16-block cutoff.
- BBC Winter base temperature0.0, downfall0.9, precipitation enabled; vanilla old-growth spruce taiga temperature0.25, downfall0.8, precipitation enabled. Vanilla snow threshold is temperature<0.15 after altitude/noise adjustment. Exact sample: taiga(-6794,164,-5109)0.14640; winter(-6794,165,-5103)-0.10678. BBC is colder, so warmth/dryness does not explain its missing snow.
- Text-only saved-block sample across63 boundary chunks: exposed-ground actual `minecraft:snow` coverage ~65% vanilla (2734/4192 columns), ~4% BBC (155/4236). Snow layers were distinguished from quartz/white grass/ice/canopies. These are static counts, not proof of scheduling causation.
- Vanilla `SnowAndFreezeFeature` loops16×16 but resolves biome separately per column at motion-blocking height. `Biome.shouldSnow` checks temperature, vertical limits, block light and survival, not downfall/climate humidity. Sharp temperature borders are possible; automatic whole-chunk snowy/non-snowy classification is not its rule.
- Current `BiomeJsonGenerator.biomeJson` emits `features: []`; BBC resource modifiers add zone surface at local_modifications and decoration at vegetal_decoration, not vanilla freeze_top_layer. Vanilla Overworld biomes normally include surface freezing at TOP_LAYER_MODIFICATION.
- The source-level scheduling check is complete (above). Missing registration is a verified mechanism that can gate the pass; the subsequent full-stack visual improvement and reload smoke check support this fix for the reported case. No exact per-column causal replay was performed. Don't add competing passes or alter temperatures/data values.

### Execution boundaries and references

Develop/build only in the Strix1.21.1 workspace via `ssh strix`; desktop host Prism is testing only. Use accepted repaired-height instance `bbc-boundary-heightfix` as the input set for a separate fresh same-seed comparison (503584864489552398, exact exported RTF preset, Dynamic Height local.4 and DH FEATURES). Recheck availability before any later authorized launch. Existing accepted performance validation is CLOSED; no broad benchmark campaign or migration restart.

No tool-reading image files, cropping/re-encoding or dumping image data. If visual evidence is needed, ask the user to upload it; text logs/NBT/source are fine. Prior code commits: BBC `ef0504c`, docs `51cb643`, Dynamic Height `f2132f8e`. BBC's prior commits are part of the authorized source push; Dynamic Height remains local-only. Main repo's unrelated submodule/untracked Migration state must remain untouched. Update living docs with the eventual verified outcome, not just session memory.

Text diagnostic leads: Strix BBC `boundary-validation/snow-temperature-check/SnowTemperatureProbe.java`; portable scratch `bbc-snow-temperature.Ss9TBk` holds `inspect_snow.py` and samples.json if still present. These scripts are evidence, not new production source.

## What is current

| Item | State |
|---|---|
| Primary target | NeoForge 1.21.1; 1.21.2 migration deliberately deferred |
| Main repository source | `mc/1.21.1-neoforge`; reviewed implementation locally committed as `ef0504c`, pre-fix baseline `cd982c9` |
| BBC boundary correction | Reviewed implementation/tests/build scaffold included in authorized source branch publication; tested Strix workspace retained; no backport/binary release |
| Visual feedback | User reports more natural boundaries; targeted saved ownership/log checks agree |
| Performance | Accepted by the user as sufficient, 2026-09-17. Recorded test scope is unchanged; no further performance gate is open. |
| Dynamic Height biome loss | Accepted local.4 serializer fix/harness locally committed as `f2132f8e` on `biome-preservation-fix`; no push/submission |
| Accepted tradeoff | Briefly stale neighboring blended tint is known and acceptable; no broad redraw fix requested |

## Hosts and workspaces

**Development remains on Strix.** Connect from the desktop with `ssh strix`; Strix's home is `/home/eas`.

- Main repository: `/run/media/eas/DATA/Games/NXT/BicBiomeCraft`
- BBC 1.21.1 workspace: `/home/eas/BicBiomeCraft-1.21.1-neoforge-dev`
- BIF 1.21.1 workspace: `/home/eas/BiomeInjectionFix-1.21.1-dev`
- Desktop Prism data: `/home/ghostinshell/.local/share/PrismLauncher`

Within the BBC workspace:
- `AGENT_SUMMARY.md`: implementation handoff and verification limits.
- `boundary-baseline/`: original source, build inputs, jars and compact regression evidence.
- `boundary-validation/`: `regression-pass.log`, `storage-cost.log`, `clean-build.log`, and `no-dynamicheight-result.json`.
- `build/libs/bicbiomecraft-8.0.0-1.21.1.jar`: current snow candidate, deployed only to desktop `bbc-snow-freezing`; accepted boundary jar preserved at `boundary-validation/snow-feature-baseline/` and existing `local-patch/`.

The corrected wrapper `build-dev.sh` and build scaffold are tracked in the BBC branch and workspace. The current tested snow candidate requires the separately built and hash-pinned BIF 2.1.0 jar; the accepted boundary commits used BIF 2.0.0. Binary mods are excluded from commits. The wrapper does not build through `libs/BiomeInjectionFix`, whose symlink points to the older dependency workspace. Do not blindly normalize this checkout/submodule arrangement or synchronize all workspaces.

## Desktop testing matrix

Instance IDs beneath Prism's `instances/` directory:

| ID | Display name / role | BBC jar | Dynamic Height |
|---|---|---|---|
| `1.21.1-neoforge` | Original played reference; `New World` preserved | Baseline | Present |
| `bbc-boundary-control` | BBC Boundary - Baseline Control; fresh control not yet launched at this update | Baseline | Present |
| `bbc-boundary-candidate` | BBC Boundary - Candidate; boundary playtest | Candidate | Present |
| `bbc-boundary-no-dynamicheight` | BBC Boundary - No Dynamic Height; diagnostic comparison only | Candidate | Absent only here |
| `bbc-boundary-heightfix` | BBC Boundary - Dynamic Height Fix; fresh-world and reload test passed | Accepted boundary candidate / BIF 2.0.0 | Repaired biomefix-local.4 |
| `bbc-snow-freezing` | BBC Snow - BIF Surface Freezing; visual improvement and reload/save smoke check passed | Snow candidate / BIF 2.1.0 | Repaired biomefix-local.4 |

The test worlds are named **Boundary Test - Fresh**, seed **503584864489552398**. They began from identical fresh creative metadata and the exact reference world's exported RTF datapack, not copied regions, zone files, player records or map caches. The candidate/control initially differed only by BBC jar; the no-height-mod comparison matched the candidate's runtime inputs except Dynamic Height. Java21, 2048–30224 MiB memory, and Distant Horizons FEATURES mode were retained.

Both candidate and no-Dynamic-Height runs have since saved and shut down. Do not describe either as still running without rechecking. The no-mod instance is a control, **not a decision to abandon Dynamic Height**.

**Current snow-test instance: `bbc-snow-freezing`.** The accepted boundary comparison remains in `bbc-boundary-heightfix`; reference worlds are preserved. The older desktop pull helper still targets heightfix and BIF 2.0.0, so its `--apply` must not be used with the new BBC build. Snow deployment used a separate hash-verified transfer. Updating the helper is a distinct remaining convenience task, not a snow-validation gate. Dynamic Height, worlds and credentials must not be overwritten by future BBC/BIF pulls; nothing pushes back to Strix.

### Artifact identities

- Baseline BBC: `c7ec9ae9277524bdde099d8359a49b614a70024586b932b79a7a89d38c7ac2ea`
- Candidate BBC: `1d65375f7d88de648cde5688587ee4f7928ccd684cc257271685b553eb75468c`
- BIF 2.0.0: `3142561216f8025fd74b9da25962848ee1df1c002ba427d751082301ecff9a4d`
- Installed Dynamic Height 0.3.5: `21dab944f7e36735a1479e74f823d95c7cbbb7746912d873c58105ed0e756fbe`
- Exported RTF datapack: `330e7a125786a643ca5c9106d9f1e51ceb7bfd755bf00d5277574dc44b310db7`

## What the BBC candidate fixes

The previous `ZoneStorage` cache returned a single chunk zone without checking the requested archetype. Minecraft's biome zoom can pull a thin biome strip across the chunk edge; if that strip supplied the first column, it controlled all later zone reads. Decoration separately selected a whole-chunk tree budget from the first biome found.

The candidate stores sparse `(chunk, archetype)` ownership, resolves generation once per encountered archetype, and apportions mixed tree budgets by actual coverage. Rendering/spawn/overlay queries are read-only. Legacy chunks retain their old assignments; corrected new chunks sync revisioned sparse snapshots (protocol 2). There is no global simplex replacement or automatic old-world repair.

**Measured regression scenes:** near blocks `(-7720,-4204)`, chunks `(-484,-264)` and `(-482,-264)` now retain SAVANNA/GREEN and MEGA_JUNGLE/NETHER simultaneously. DH feature logs show 246/10 and 242/14 jungle/savanna columns, with 90/87 tree attempts instead of the baseline's 1/0. A uniform neighbor remains at 97. The second scene near `(-6726,-5057)` includes a separate vanilla/BBC boundary.

Build and tests passed: 103 ownership/persistence/codec checks; mixed-budget coverage and uniform RNG tests; original packaged data-layer classes/assets/datapacks unchanged. An independent source review found no confirmed blocker. Subsequent reload and bounded performance results are recorded below. The user has accepted the available validation; additional scenarios are not required acceptance work.

## Separate Dynamic Height defect

Completed saved chunks exhibit correct biomes only in bottom sections -4,-3 and default Plains in higher terrain sections. Observed in 94 completed prepatch-world chunks and 142 candidate-world chunks; do not compare those counts as rates because exploration differs. A rectangular strip spans region files, so it is not a region-file edge.

The no-Dynamic-Height control entered and saved the same tall world successfully. All 4,248 completed chunks inspected retain 67 biome sections and none exhibit the specific loss pattern. At `(-429,-359)`, `(-450,-359)` and `(-458,-350)`, former Plains surfaces are taiga/snow. `(-400,-330)` was not generated in that comparison, so no result there is claimed.

Both dimension and noise settings are **min_y=-64, height=1072**, valid block Y=-64..1007. Vanilla 1.21.1 accepts those datapack bounds. Dynamic Height adds sparse section/window behavior; omitting it need not shorten the world but can affect memory/performance.

The loss path is now isolated to `ChunkSerializerMixin.dynamicheight$desiredMaxLightSectionExclusive`, which used highest non-air block section to restrict the serializer loop. An all-air BIOMES chunk can have meaningful upper biome palettes; the original helper saves only two bottom sections. The actual-jar helper regression returns exclusive -2 originally and 64 with the proposed fix for 67-section height. The strengthened helper test uses test-registered Taiga/Plains holders, verifies actual upper non-Plains palette entries, early-status parity, later statuses, unchanged section identities and air blocks, and legitimate Plains retention under `-Xverify:all`. Actual applied-Mixin game/save/reload validation subsequently passed for the tested world (below); this is not a universal-height/seed guarantee.

The local candidate preserves the allocated section range for BIOMES-and-later saves without changing allocation code or recomputing biomes. Main verified that only the serializer class and identifying metadata changed. An earlier GenerationBounds proposal was rejected and is absent from the candidate. Save size/time effects are not yet measured.

Workspace: `/home/eas/DynamicHeight-biome-fix-dev`; local fix commit `f2132f8e` on `biome-preservation-fix`; authoritative handoff: `SHORT_AGENT_SUMMARY.md`. A clean build from staged source alone reproduced the tested local.4 jar before commit. No matching 0.3.5 NeoForge source/tag was found in the authorized upstream repository, so the candidate is a local transformation of the exact installed jar. Central verification completed input-SHA guarding, consistent artifact labeling, expanded helper tests and byte-identical repeat builds. Reproduce with `bash ./build-and-test-biomefix.sh`. Authoritative candidate: `candidate-transform/verified-run.p30MwJ/dynamicheight-0.3.5+neoforge-1.21.1-biomefix-local.4.jar`, SHA256 `98706dd23a385d9df5d4a95717caf66c93ecc458f2acffcabad5d09b27913998`. Do not install the obsolete sidecar or earlier local.1/.2/.3 artifacts. The candidate is a replacement jar, not an addon. Original installed jars/worlds remain untouched; only the authorized NEW desktop `bbc-boundary-heightfix` instance contains the repair. No release/publishing authorization exists. The user still wants Dynamic Height repaired, not removed.

**Preserved local-only bundle:** `/home/eas/DynamicHeight-biome-fix-dev/local-patch/` contains the minimal source-view patch, transformer source, regression source, verified local.4 replacement jar, a short README and SHA256SUMS (about124 KiB, no build caches/log archive). Checksums were verified after copying. The full reproducible build/test workspace and runtime evidence remain separately available. User decision: keep private now; a future upstream submission is only an intention, not authorization. Do not publish a binary or open an issue/PR without approval and provenance/license review.

BiomeInjectionFix is not needed by this preservation fix. The existing computed palettes survive, so no arbitrary biome substitution, BIF source change or added dependency was introduced.

### Actual repaired-mod reload result

Authorized desktop test, local logs 2026-09-17. First run saved5319 FULL chunks and338 BIOMES chunks, all with67 biome sections and zero old corruption signatures. Reload restored7739 sparse BBC assignments, entered normally, generated further terrain and saved all dimensions before shutdown. After reload:6465 FULL chunks and387 BIOMES chunks, all67 sections; zero corruption signatures.

All5319 previously FULL chunks retained identical entire biome-palette hashes. Critically,132 previously saved BIOMES chunks became FULL after reload and all132 retained identical biome-palette hashes. All four old strip coordinates remained taiga. Evidence in DynamicHeight workspace `validation/save-reload-20260917/` includes result.json, before/after per-chunk hashes and both logs. The game is stopped after the second orderly shutdown.

One2.885-second tick-lag warning occurred on reload; first-run vanilla large_dripstone far-chunk errors and baseline narrator warnings are not claimed fixed. The bounded comparison below and user acceptance supersede the earlier open-performance gate.

## Bounded backend performance and preservation

Three measured trials per variant after small pilots, rotated order; desktop Java21/G1/Xms2048m/Xmx30224m, seed/preset/config and two9×9 generation areas identical. Dedicated loopback test runtime omitted client rendering and DH LOD work. All trials saved the same status counts, including211 FULL and160 BIOMES chunks; area relocation centers matched. No crashes/timeouts.

| Median | Original BBC/height mod | BBC fix/original height mod | Both fixes |
|---|---:|---:|---:|
| Two-area generation |23.309s|22.953s|23.017s|
| Shutdown-to-save completion (includes drain) |15.146s|15.203s|15.237s|
| Region files |12.512MiB|12.520MiB|12.680MiB|
| Compressed live chunk payload |4.585MiB|4.610MiB|4.813MiB|

No material generation slowdown observed; trial ranges overlap. Height fix adds about1.28% region-file space /4.41% compressed live payload versus corrected BBC alone, consistent with preserving data. Corrected BBC performs about7.5% more tree attempts, the intended density restoration. Peak RSS varies2.6–6.2GiB across runs, so memory parity is not proven. The tests did not isolate full interactive behavior, long-run GC or precise serialization CPU; those are scope limitations, not remaining required work. The user explicitly accepted the result as good enough and closed the performance gate.

Evidence: Strix BBC `boundary-validation/performance-20260917/PERFORMANCE.md`, analysis.json and trial manifests/measurements; full disposable worlds/logs on desktop `/home/ghostinshell/.local/share/BicBiomeCraftBench/`. Servers exited, not running publicly.

BBC patch also preserved locally at `~/BicBiomeCraft-1.21.1-neoforge-dev/local-patch/` (~864KiB): applicable source/build/test diff against the recorded workspace baseline, source hashes, verified candidate jar, README and checksums. Patch dry-run against baseline passed. The reviewed BBC implementation is now locally committed as `ef0504c`; no push/upstream submission. Dynamic Height bundle remains separate.

## Acceptance and follow-up boundaries

**User acceptance, 2026-09-17:** the current correctness/performance evidence is sufficient. Do not reopen performance sign-off or add further benchmarks unless a new observed issue or user request warrants it. The user subsequently authorized local commits of the reviewed BBC implementation/documentation and separate Dynamic Height fix; that does not authorize pushes, upstream submission or backports.

1. Serializer-helper regression and observed real save/reload/promotion path now pass. Preserve the tested local.4 artifact and its provenance.
2. Before additional launches or deployment elsewhere, get explicit authorization and recheck machine availability. Additional seeds/heights/dedicated-server coverage remain optional validation work, not completed checks.
3. Performance validation is accepted and closed. Retain the measurements as evidence; investigate new concrete problems if they arise, not an indefinite benchmark backlog.
4. Preserve worlds. Saved Plains palettes cannot be repaired with a graphics refresh; any terrain/biome repair needs a separate decision and backups.
5. The later explicit authorization permits committing/pushing the reviewed BBC and BIF 1.21.1 source branches from Strix. No Dynamic Height push/submission, binary release or version backport is authorized. Any future propagation must be deliberate between isolated version workspaces.
