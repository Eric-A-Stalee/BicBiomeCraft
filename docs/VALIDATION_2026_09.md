# September 2026 validation and acceptance

User accepted the current correctness/performance evidence as sufficient on2026-09-17. There are no further required performance gates. This record preserves measurement scope rather than claiming unperformed tests.

## Local commits and artifact identities

- BBC implementation/tests/build scaffold: `ef0504c` on `mc/1.21.1-neoforge`; original baseline `cd982c9`.
- Dynamic Height patch/transformer/regression harness: `f2132f8e` on separate `biome-preservation-fix` branch in `/home/eas/DynamicHeight-biome-fix-dev`.
- BBC tested jar: `1d65375f7d88de648cde5688587ee4f7928ccd684cc257271685b553eb75468c`.
- Dynamic Height tested replacement local.4: `98706dd23a385d9df5d4a95717caf66c93ecc458f2acffcabad5d09b27913998`.

No push, upstream issue/PR, release or backport. Binary mods remain outside Git; only standard Gradle wrapper jars are tracked as build inputs. Dynamic Height exact-base transformation is local-only because the authorized upstream tree lacks matching0.3.5 NeoForge source and license metadata conflicts.

## Correctness

BBC: clean build,103 ownership/persistence/codec checks, mixed-tree coverage fixtures and uniform RNG parity. Packaged data-layer classes/assets/datapack content unchanged. Playtest shows more natural borders, and saved mixed chunks retain distinct SAVANNA/GREEN and MEGA_JUNGLE/NETHER ownership.

Dynamic Height: actual original serializer helper reproduces truncation of non-default biome-only upper sections; transformed helper preserves range while leaving early-status behavior, section identities, air blocks and legitimate Plains unchanged. A clean staged-source-only build reproduced the exact tested jar under JVM verification.

Real game save/reload with1072-height RTF datapack and DH FEATURES:6465 FULL chunks had no old Plains-loss signature. All5319 previously FULL chunks retained identical full biome-palette hashes.132 chunks saved at BIOMES status became FULL after reload and all132 retained identical hashes. Four previously affected locations remained taiga. Both sessions saved/shut down normally; original worlds untouched. Accepted transient blended tint is not a blocker.

## Performance

Desktop5800X, Java21.0.12, NeoForge21.1.233, G1, Xms2048m/Xmx30224m.3 pilots excluded, then3 trials per variant in rotated order. Fresh seed503584864489552398, identical RTF/prevalence/template, two9×9 target areas. All trials saved identical status counts (211 FULL,112 INITIALIZE_LIGHT,136 CARVERS,160 BIOMES,1784 STRUCTURE_STARTS). No crash/timeout. Dedicated loopback backend excludes client renderer and DH LOD work.

| Median | Baseline | BBC fix only | Both fixes |
|---|---:|---:|---:|
| Timed generation |23.309s|22.953s|23.017s|
| Process wall time |53.536s|53.538s|54.033s|
| Stop request to saved (includes drain) |15.146s|15.203s|15.237s|
| Region files |12.512MiB|12.520MiB|12.680MiB|
| Compressed live chunk payload |4.585MiB|4.610MiB|4.813MiB|
| Tree attempts |8726|9380|9373|
| Trees placed |1054|1138|1133|

Ranges overlap; no material generation slowdown observed. Height fix adds1.28% region-file size /4.41% compressed payload versus corrected BBC alone, preserving formerly dropped data. Corrected BBC performs about7.5% more tree attempts as intended. RSS peaks varied2.6–6.2GiB and do not establish memory parity; long-session/full-interactive behavior was not isolated. These are measurement limitations, not open work after user acceptance.

## Evidence retained outside Git

- BBC Strix workspace `boundary-validation/performance-20260917/`: runner, manifests, results, analysis.json, process/GC samples and detailed PERFORMANCE.md.
- Dynamic Height workspace `validation/save-reload-20260917/`: exact before/after biome hashes, result.json and logs.
- Private patch bundles in each workspace's `local-patch/`.
- Desktop disposable benchmark runs at `/home/ghostinshell/.local/share/BicBiomeCraftBench/`; no benchmark server remains running.

Working desktop instance is **BBC Boundary - Dynamic Height Fix**. Explicit-target pull updates BBC/BIF only, defaults dry-run and preserves rollback jars on apply. Other instances/worlds are preserved. No further benchmark, world repair, push or backport is implied by these commits.
