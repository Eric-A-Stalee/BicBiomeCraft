# Biome Injection Plan: Fixing Forge's Broken addBiome()

## Modern status (2026-09-16)

This file preserves the **historical 1.18.2 JavaScript-coremod implementation**. Modern NeoForge 1.21.1 uses the standalone **BiomeInjectionFix 2.0.0 Mixin API**, not `biome_injection_transformer.js`:

- BIF hooks `OverworldBiomeBuilder.addBiomes` and modded climate-entry/prevalence selection.
- BBC supplies 36 registered biomes and its variant/shadow/reservation wrapper. June simplex/family work affects biome allocation, not zone identity inside a biome.
- `BiomeSourceInjector.java` remains a historical reference, not an active alternate injector.
- The tested ETcodehome ReTerraForged 0.0.6003R2 NeoForge 1.21.1 stack does generate BBC biomes. The blanket older TerraForged compatibility predictions below must not be applied to every fork/version.
- A biome-section storage defect in Dynamic Height is being investigated separately. BIF is not a substitute for preserving existing biome palettes. A correct initialization path should use the effective resolver/sampler rather than arbitrarily replace a default Plains value.

See [the living design document, Part 14](../BicBiomeCraft_Rebuild_Design_Document.md#part-14-current-architecture-and-validation) and [CURRENT_STATE.md](CURRENT_STATE.md) for current candidate status, testing and integration boundaries.

## Historical status: IMPLEMENTED (2026-06-08, mc/1.18.2)

The coremod approach described in this document is in production on the `mc/1.18.2` branch.

**Actual files created:**
- `src/main/java/com/bicbiomecraft/impl/BiomeInjectionHook.java` — static hook, all 19 archetypes with `Climate.ParameterPoint` assignments
- `src/main/resources/coremods/biome_injection_transformer.js` — JS coremod patching `OverworldBiomeBuilder.addBiomes()` at method tail
- `src/main/resources/META-INF/coremods.json` — coremod registration

`BiomeSourceInjector.java` (the reflection approach) is retained as a reference but not wired.

**Portability note:** The `OverworldBiomeBuilder.addBiomes()` target method and the JS coremod body are identical across 1.18.2 → 1.20.1. Only the SRG/intermediary name for the method changes per version — update `biome_injection_transformer.js` with the correct mapping for each target version.

---

## The Problem

Forge's `BiomeManager.addBiome()` has been broken since 1.18.2. The method
populates an `additionalOverworldBiomes` list, but nothing ever reads it.
There is a literal TODO comment in Forge's `OverworldBiomes.java.patch`:

```
// TODO: getAdditionalOverworldBiomes, likely in this class. -C
```

This TODO is present in Forge 1.18.2, 1.19.4, and 1.20.1. NeoForge
inherited it unchanged. PR #8316 (MultiNoiseBiomeSourceLoadingEvent)
attempted to fix it, was open for 4 years with multiple approvals, and
LexManos closed it saying "TerraBlender is the common Biome/Terrain API."

PR #8316: https://github.com/MinecraftForge/MinecraftForge/pull/8316
PR #8421: https://github.com/MinecraftForge/MinecraftForge/pull/8421

## Why Not TerraBlender?

TerraBlender is the de facto standard for biome injection (used by Biomes
O'Plenty, Oh The Biomes We've Gone, Terralith, etc). However:

- TerraBlender injects into `MultiNoiseBiomeSource` specifically
- TerraForged/ReTerraForged replaces the BiomeSource entirely
- BYG (TerraBlender dep) crashes with ReTerraForged
- **TerraBlender and TerraForged are incompatible**

Our biomes are biomes -- vegetation, colors, mobs, zones, structures.
They should work with any terrain generation system. Marrying them to
TerraBlender makes them incompatible with TerraForged worlds.

## The Solution: Coremod Patching OverworldBiomeBuilder

### Target Method

```java
// net.minecraft.world.level.biome.OverworldBiomeBuilder
public void addBiomes(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer)
```

This is where vanilla builds the biome-to-climate-parameter list that
becomes the `MultiNoiseBiomeSource`. Our coremod hooks the end of this
method and appends entries from `BiomeManager.getAdditionalOverworldBiomes()`.

### Climate Parameters

Each biome needs a `Climate.ParameterPoint` defining its position in 7D
climate space: temperature, humidity, continentalness, erosion, depth,
weirdness, offset.

This data lives on `BiomeType` in the data layer (same pattern as
`StructureAffinity`). Each archetype declares its climate ranges based on
its thematic character:

| BiomeType | Temperature | Humidity | Continentalness | Erosion |
|---|---|---|---|---|
| GRASSLAND | neutral-warm | arid-neutral | inland | rough (flat for hills) |
| FOREST | neutral-warm | neutral-wet | inland | rough |
| JUNGLE | warm-hot | wet-humid | inland | rough |
| SWAMP | neutral-warm | wet-humid | inland | very rough |
| DESERT_MOUNTAIN | hot | arid | inland | moderate-flat |
| GLACIER | frozen | arid-neutral | inland | rough |
| WINTER | frozen-cold | dry-wet | inland | rough |
| etc. | | | | |

Full mapping in `BiomeSourceInjector.getClimateParameters()` (shelved but
contains the complete parameter assignments for all 19 archetypes).

### Implementation Files

1. **Data layer** (version-independent):
   - Add climate parameter fields to `BiomeType` enum
   - Similar to how `StructureAffinity` was added

2. **Coremod** (per-version, same target method):
   - Mixin or JS coremod targeting `OverworldBiomeBuilder.addBiomes()`
   - At method tail, iterate `BiomeManager.getAdditionalOverworldBiomes()`
   - Look up climate parameters from BiomeType
   - Feed `Pair<ParameterPoint, ResourceKey<Biome>>` into the consumer

3. **Detection** (mod constructor):
   - Log what terrain gen environment is detected
   - If TerraForged present: warn that coremod hook won't fire, biomes
     won't generate in TerraForged worlds (enhancement, not a crash)
   - If nothing detected and coremod didn't fire: warn user

4. **Shelve/delete**:
   - `BiomeSourceInjector.java` -- reflection approach replaced by coremod

### Portability

`OverworldBiomeBuilder.addBiomes()` exists in 1.18.2 through 1.20.1 with
the same signature. Only the obfuscated/intermediary name changes per
version. The coremod body is identical across versions.

### TerraForged Compatibility

If TerraForged is present, it replaces the `BiomeSource` entirely. Our
coremod patches `OverworldBiomeBuilder.addBiomes()` which only runs when
vanilla's `MultiNoiseBiomeSource` is being constructed. If TerraForged
replaced it, our hook simply never fires -- no crash, no conflict. Our
biomes just don't appear in TerraForged worlds.

A future `TerraForgedAdapter` could use TerraForged's API (if it has one)
to inject our biomes into its custom biome source. This is an enhancement,
not a blocker.

## Structure Affinity Backport

Separate from biome injection, the structure-to-biome mapping
(`StructureAffinity` on `BiomeType`) needs backporting to 1.14.4-1.16.5.
The data layer ports as-is. Implementation differs per version:

| Version | Structure Registration Mechanism |
|---|---|
| 1.18.2+ | JSON biome tags in `has_structure/` (DONE, generated by `StructureTagGenerator`) |
| 1.16.5 | `BiomeLoadingEvent` + `event.getGeneration().addStructure()` |
| 1.14.4-1.15.2 | `Biome.addStructure()` in registration |

## Session 5 Reference (mc/1.18.2 commits)

1. `d24e0ef` -- Giant mushroom rendering (vanilla Features) + floating mushroom fix
2. `2458179` -- Remove ALL_TREES from jungle_temple tag
3. `cb9ff4c` -- 12 new structure tag files (stronghold, mineshaft, pillager_outpost, etc.)
4. `6213ac4` -- StructureAffinity data-driven + StructureTagGenerator + REGISTERED_ARCHETYPES
5. `e62ac02` -- Biome registration timing fix + correct tag registry names
6. `87df8fb` -- BiomeSourceInjector (shelved, compiles, not wired)
