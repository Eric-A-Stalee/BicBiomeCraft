# BicBiomeCraft

A reconstruction and modernization of the original BicBiomeCraft mod, preserving content provenance through incremental Minecraft/loader migrations.

## Current status

**Primary target: NeoForge 1.21.1**, BBC 8.0.0 with BiomeInjectionFix 2.0.0. The June migration builds and runs with ReTerraForged, Distant Horizons, Iris/Sodium and the associated test stack. Earlier Forge/Fabric/NeoForge version branches remain available.

The September 2026 boundary correction is **locally committed as `ef0504c`** on `mc/1.21.1-neoforge`, with the tested Strix workspace preserved. It has not been pushed, backported, or released. It fixes mixed-biome chunks inheriting the first column's zone and tree budget. Build/regression checks and desktop playtests passed; the user accepted the measured performance as sufficient on 2026-09-17. Additional performance scenarios are not open acceptance gates. The original pre-fix baseline is `cd982c9`; this checkout now contains the reviewed implementation and tests.

A separate Dynamic Height serializer issue discarded biome-only upper sections and produced saved Plains strips. Its local repair now passes the actual fresh-world/save/reload path with Dynamic Height retained: 6,465 completed chunks showed no original corruption signature, including 132 formerly partial chunks promoted after reload with identical biome data. Bounded repeated backend trials found no material generation slowdown, and the user accepted these checks as sufficient. Their documented measurement scope remains unchanged; no further performance gate is required. Both fixes are privately preserved, not submitted upstream.

- [Current state and operational handoff](docs/CURRENT_STATE.md)
- [Accepted September validation](docs/VALIDATION_2026_09.md)
- [Living design document](BicBiomeCraft_Rebuild_Design_Document.md), especially Part 14
- [Content catalog and provenance](docs/CONTENT_CATALOG.md)
- [Biome injection history and modern status](docs/BIOME_INJECTION_PLAN.md)

## Architecture

- **36 biome registrations:** 19 base archetypes and 17 terrain variants.
- **16 internal zone types:** cosmetic, exotic and hybrid variation inside those biomes, not hundreds of registered color biomes.
- **Three layers:** pure data definitions, abstraction interfaces, and loader/version-specific implementation.
- **Modern zone authority:** persisted assignments seeded by weighted Voronoi selection and bounded same-archetype consensus. The candidate stores each encountered archetype separately within a chunk. Local blend noise is not the authoritative zone selector.
- **Biome injection/prevalence:** the standalone BiomeInjectionFix Mixin API integrates climate entries; BBC adds its variant/shadow/reservation behavior. Terrain density shaping is a separate path.
- **Content fidelity:** extracted weights, definitions, density values, shapes and art are preserved unless a change is explicitly approved. The boundary candidate does not alter the data layer, textures or datapack content.

The canonical design document retains legacy 1.7.10 examples as history. Modern branches do not require the historical custom world-type selection or legacy OreDictionary APIs.

## Development and testing

Development lives on **Strix**, accessed from the desktop with `ssh strix`. The verified NeoForge workspace is:

```bash
ssh strix
cd /home/eas/BicBiomeCraft-1.21.1-neoforge-dev
./build-dev.sh boundaryRegressionTest
./build-dev.sh build
```

The wrapper launches Gradle with JDK 17 and uses the Java 21 toolchain. The reviewed build scaffold and tests are now tracked in this branch as well as the development workspace. A fresh checkout needs the separately supplied `libs/biomeinjectionfix-2.0.0.jar` with SHA256 `3142561216f8025fd74b9da25962848ee1df1c002ba427d751082301ecff9a4d`; compiled mod jars are not committed. The wrapper verifies that artifact rather than building through the older submodule/workspace link. The submodule pointer is intentionally unchanged. Optional `baselineZoneCost` requires the preserved baseline jar under `boundary-baseline/`; routine build/check does not require it.

Desktop Prism instances are test-only. **BBC Boundary - Dynamic Height Fix** (`bbc-boundary-heightfix`) is the working test instance; original reference and comparison instances are preserved. Pulls require explicit selection: `pull-bicbiomecraft-test-builds --instance bbc-boundary-heightfix` previews changes; add `--apply` with Minecraft closed to verify/deploy BBC/BIF with rollback copies. Dynamic Height/configs/worlds/accounts are not updated by that command. Nothing automatically pushes back to Strix. Changing a jar does not repair already-generated terrain or reverse a save-format upgrade.

See [CURRENT_STATE.md](docs/CURRENT_STATE.md) for instance names, evidence locations and pending verification. Game launches and substantial world-generation benchmarks require a machine-availability check and explicit authorization.

## Credits

- **tung362 / tung115**: original BicBiomeCraft creator.
- **PoisenFox**: 1.7.10 port and source contributor.
- **BicBiomeCraft Rebuild Team**: architecture consolidation and modernization.

## License

Based on tung362's original mod (MIT license, redistribution permitted with credit). This historical provenance statement does not establish licenses for bundled third-party mods or authorize publishing local candidate builds; check their own metadata before distribution.
