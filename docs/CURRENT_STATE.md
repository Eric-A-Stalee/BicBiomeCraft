# Current State

Updated 2026-09-17 (local date; repaired Dynamic Height save/reload verified). This is the operational companion to [the living design document](../BicBiomeCraft_Rebuild_Design_Document.md#part-14-current-architecture-and-validation), not a release announcement.

## What is current

| Item | State |
|---|---|
| Primary target | NeoForge 1.21.1; 1.21.2 migration deliberately deferred |
| Main repository source | `mc/1.21.1-neoforge`; reviewed implementation locally committed as `ef0504c`, pre-fix baseline `cd982c9` |
| BBC boundary correction | Reviewed implementation/tests/build scaffold committed locally; tested Strix workspace retained; no push/backport/release |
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
- `build/libs/bicbiomecraft-8.0.0-1.21.1.jar`: boundary candidate, not baseline.

The corrected wrapper `build-dev.sh` and build scaffold are now tracked in the BBC branch as well as this workspace. Fresh checkouts must supply the separately preserved pinned BIF 2.0.0 jar; binary mods are excluded from commits. It no longer builds through `libs/BiomeInjectionFix`, whose symlink points to the older dependency workspace. It verifies the BIF 2.0.0 jar instead. Do not blindly normalize this checkout/submodule arrangement or synchronize all workspaces.

## Desktop testing matrix

Instance IDs beneath Prism's `instances/` directory:

| ID | Display name / role | BBC jar | Dynamic Height |
|---|---|---|---|
| `1.21.1-neoforge` | Original played reference; `New World` preserved | Baseline | Present |
| `bbc-boundary-control` | BBC Boundary - Baseline Control; fresh control not yet launched at this update | Baseline | Present |
| `bbc-boundary-candidate` | BBC Boundary - Candidate; boundary playtest | Candidate | Present |
| `bbc-boundary-no-dynamicheight` | BBC Boundary - No Dynamic Height; diagnostic comparison only | Candidate | Absent only here |
| `bbc-boundary-heightfix` | BBC Boundary - Dynamic Height Fix; fresh-world and reload test passed | Candidate | Repaired biomefix-local.4 |

The test worlds are named **Boundary Test - Fresh**, seed **503584864489552398**. They began from identical fresh creative metadata and the exact reference world's exported RTF datapack, not copied regions, zone files, player records or map caches. The candidate/control initially differed only by BBC jar; the no-height-mod comparison matched the candidate's runtime inputs except Dynamic Height. Java21, 2048–30224 MiB memory, and Distant Horizons FEATURES mode were retained.

Both candidate and no-Dynamic-Height runs have since saved and shut down. Do not describe either as still running without rechecking. The no-mod instance is a control, **not a decision to abandon Dynamic Height**.

**Working test instance: `bbc-boundary-heightfix`.** Reference/comparison instances remain preserved; no further clones or cleanup are implied. The desktop command now REQUIRES `pull-bicbiomecraft-test-builds --instance bbc-boundary-heightfix`; this is a dry run. Add `--apply` only with Minecraft closed to hash-check and install staged BBC/BIF jars with rollback copies. Baseline/comparison targets are rejected. Dynamic Height, configs, worlds and credentials are never touched by that command, and nothing pushes back to Strix. Syntax/help/dry-run verified; apply path not executed during consolidation.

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
5. Local commits are authorized. No pushes, upstream submissions or backports are authorized. Any future propagation must be deliberate between isolated version workspaces.
