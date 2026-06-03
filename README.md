# BicBiomeCraft

A Minecraft biome expansion mod — rebuilt and modernized from tung362's original 1.4.2 mod.

## Status
- **Current version:** 8.0.0-1.7.10 (Forge 1.7.10-10.13.4.1614)
- **Phase:** 4 complete — mod compiles, loads, and runs in MC 1.7.10

## What This Mod Does

BicBiomeCraft adds rich, varied biomes to Minecraft through an innovative sub-biome zone system. Instead of registering hundreds of biome IDs (the original mod's approach), the rebuild uses position-based noise to create seamless variation within a small number of registered biomes.

### Features
- **18 biome archetypes** (Tung Jungle, Tung Death, Tung Glacier, etc.) with terrain height variants
- **6 zone types** (Tung, Nether, Glass, Purple, White, Yellow) that vary by world position within each biome
- Zone-specific surface blocks (netherrack in Nether zones, glass in Glass zones)
- Zone-specific mob spawns (nether mobs only in Nether zones)
- Zone-specific fire generation and decoration
- Position-noise-matched tree colors (trees match their surrounding grass color)
- **8 material tiers** with full tool/armor sets (Harmura through Tung)
- **12 staff weapons** across 5 weapon lines with tiered upgrades
- **12 turret variants** (4 types x 3 tiers)
- **6 mob types** including the Tung Boss (5000 HP)
- Custom world type "BicBiomeCraft" for per-position terrain height variation
- BiomeDictionary and OreDictionary integration
- F3 debug overlay showing current sub-biome zone

### Content Consolidation
The original mod had ~300 copy-paste classes. This rebuild consolidates them into ~70 parameterized files with full provenance tracking — every definition traces back to its original class(es).

## Architecture

Three-layer design:
- **Data Layer** (19 files) — Pure Java definitions, zero Minecraft imports. Survives any version migration.
- **API Layer** (8 files) — Generic factory/behavior interfaces bridging data to implementation.
- **Implementation Layer** (~40 files) — Forge 1.7.10-specific code. This is what gets rewritten at version cliffs.

## Building

```bash
cd ~/BicBiomeCraft-dev
./build-dev.sh build    # Compile and create JAR
./build-dev.sh runClient  # Launch dev client
```

Requires JDK 8 (configured automatically by build-dev.sh).

## Credits
- **tung362 / tung115** — Original BicBiomeCraft creator (MC 1.4.2, 2012)
- **PoisenFox** — 1.7.10 port and source contributor
- **BicBiomeCraft Rebuild Team** — Architecture redesign and modernization

## License
Based on tung362's original mod (MIT license, redistribution permitted with credit).
