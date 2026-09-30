# Biome classification and compatibility

NeoForge 1.21.1 source update, September 2026. Pure-data metadata is shared through the `data-layer` branch; the NeoForge subtree contains the same data revision. This implementation requires BIF 2.1.0 and does not include the experimental family-noise offsets.

## Design

`BiomeTrait` and immutable `BiomeClassification` separate biome identity from explicit `StructureAffinity` suitability. Archetype defaults support per-definition replacement and terrain-profile traits. Actual biome temperature determines hot/temperate/cold; climate-placement ranges are not weather values. Ecology, wet/dry, snow/ice and family classifications are authored deliberately.

The existing 19 registered definitions still expand to 36 biome IDs. Internal zones and unregistered colour/dead-code definitions are not additional biomes. The pure data layer remains Java 8 compatible and has no Minecraft or external-mod imports.

The runtime datapack generates additive, deterministic, deduplicated vanilla/common biome tags and selected optional integration tags. Explicit vanilla structure exclusions remove only BBC IDs from inherited membership; foreign biome entries are never removed. Higher-priority user datapacks may intentionally override this policy.

## Classification coverage

All registered BBC biomes have Overworld identity, including exotic or volcanic-looking biomes. They do not acquire Nether, End, ocean, beach, birch-forest or snowy-plains identity merely to satisfy a structure selector.

| Archetype | Identity and climate | Registered variants |
|---|---|---:|
| Grassland | plains, hot | 2 |
| Jungle | jungle, hot, wet, dense | 2 |
| Mega Jungle | jungle, hot, wet, dense | 2 |
| Forest | forest, temperate | 2 |
| Swamp | swamp, temperate, wet | 2 |
| Hills | hill, hot, wet | 2 |
| Mountain | mountain, forest, hot, wet | 2 |
| Desert Mountain | desert, mountain, hot, dry, sparse | 2 |
| Pillar | exotic, hot | 1 |
| Triangle | exotic, hot | 1 |
| Death | dead/wasteland, hot, dry, sparse | 2 |
| Island | forest, hot, wet | 2 |
| Meadow | plains, temperate, wet | 2 |
| Savanna | savanna, hot, dry, sparse | 2 |
| Wasteland | dead/wasteland, hot, dry, sparse | 2 |
| Glacier | icy, snowy, cold | 2 |
| Rainforest | jungle, hot, wet | 2 |
| All Trees | forest, hot, wet, dense | 2 |
| Winter | forest, cold, snowy, wet | 2 |

Terrain variants preserve their profile distinction without automatically acquiring Extreme Hills or mountain-peak identity. Winter is snowy forest, not snowy plains; Glacier is ice-bearing terrain, not ordinary forest. Hot spruce-bearing Mountain is not automatically cold taiga. The mixed All Trees biome is not automatically birch/dark forest or jungle.

An installed-build comparison exposed an older Tung Forest temperature of 0.0 despite the committed V7.0 correction to 0.5. The user explicitly approved retaining the committed 0.5 value. Both forest variants therefore differ from that older installed build in temperature and derived sky colour; low-altitude snow/freezing may differ. Other compared original definition/archetype/terrain values are unchanged.

## Integrations

General tags serve standard consumers. Additional adapters are enabled only when their owning mod is loaded:

- YUNG's Better Dungeons: four Overworld dungeon selectors, with explicit exotic/death exclusions from the adapter.
- Repurposed Structures: normal temperate forest and snowy forest collections where literal lists miss BBC.
- Block Factory's Bosses: appropriate sandworm and dragon-tower habitats. No yeti, Nether-arena or ocean-kraken identity workaround.
- When Dungeons Arise: the literal-list giant-mushroom selector; other applicable structures consume general categories.

AE2, Modern Foundry and other category-aware consumers use the ordinary tags. Roguelike Dungeons has a separate dimension/ground/placement path; this change does not rewrite it.

General classification intentionally affects more than structures: appropriate ores, plants, mob lists, wolf variants and other tag consumers can now include BBC biomes. Actual feature/spawn success still depends on each consumer's placement rules. A structure's biome eligibility is checked at its sample point, not at every block of its footprint. New structures appear through new generation, not retroactive filling of existing terrain.

## Validation

Executed checks:

- Pure-data compilation with `javac --release 8`.
- 1,910 classification/tag/preservation checks, including real NeoForge tag decoding/merging and BBC-only exclusions, immutable metadata, variants, optional-mod generation, registered-ID parity and original-jar comparison with only the approved forest-temperature delta normalized.
- 103 ownership checks, mixed-tree-budget regressions and 36 surface-freezing integration cases against BIF 2.1.0.
- Matched baseline/candidate headless NeoForge 21.1.238 runtime checks with an active RTF preset: 937 baseline and 945 candidate assertions. All 36-by-18 explicit vanilla structure memberships remained unchanged.
- Seven representative natural starts in BBC biomes through ordinary placement and STRUCTURE_STARTS/FULL generation, retained through save/reload; ten excluded-biome predicate cases rejected. No forced `/place` or production predicate bypass.
- A separate load without the four optional adapter mods, and a final packaged-artifact load, passed and saved normally.

Observed structures included an AE2 meteorite, YUNG dungeon, two Dungeons Arise structures, a Repurposed Structures oak outpost and icy pyramid, and a sandworm nest. A Dungeons Arise wishing well did not appear within the bounded 600-candidate search; loaded eligibility is verified, natural generation remains unproven for that case. No universal seed/modpack guarantee or graphical/full-footprint validation is claimed. Existing unrelated pack errors were not silently fixed. Private manifests, exact matrices, seed/config records and test worlds are retained outside Git.

The tested build changes no BIF selection, zone ownership, terrain-density or tree-budget code. This is separate from the unresolved gradual-family-preference experiment. Existing performance acceptance remains closed.

## Build and tests

Use the branch's existing Java 17 Gradle launcher / Java 21 toolchain and hash-pinned BIF 2.1.0 dependency:

```sh
./build-dev.sh biomeClassificationTest surfaceFreezingTest boundaryRegressionTest build
```

For the optional original-jar comparison, supply `-PclassificationBaselineJar=/path/to/accepted-bbc.jar`. Without that property, normal classification checks still run and explicitly report original-jar parity skipped. The comparator currently targets the recorded pre-correction installed baseline.

The obsolete unexpanded Forge `META-INF/mods.toml` template is excluded from this NeoForge build. NeoForge dependency metadata remains unchanged. Test drivers and third-party binaries are not shipped. Other-version subtree propagation is deliberate, not automatic.
