# Plan G: Fix Death/Nether Spawn Weights (F1)

## Goal
Fix DEATH_MONSTERS to match original spawn weights and add missing Blaze.

## Ground Truth
VERIFY against decompiled source:
```
decompiled/v7.0/tungmod2/common/BiomeGenTungDeath.java
```

Read the constructor — find where it clears and rebuilds the monster spawn list. The obfuscated entity classes (pp, pt, pr, pj) need to be identified. Cross-reference with the entity class mapping in `docs/BIOME_FIDELITY_CROSSREF.md` but VERIFY independently.

## Original (from BiomeGenTungDeath — VERIFY exact values)
```
J list (monsters) cleared, then re-added:
PigZombie: weight 30, min 4, max 4
Ghast: weight 30, min 4, max 4
MagmaCube: weight 5, min 4, max 4
TungMonster: weight 1, min 4, max 4
SoulEater: weight 1, min 4, max 4
Blaze: weight 30, min 4, max 4
```

Key: nether mobs (weight 30) massively outnumber custom mobs (weight 1). Total vanilla weight = 95, custom weight = 2. That's ~98% nether mobs, ~2% custom.

## Current (from BiomeDefinitions.java DEATH_MONSTERS)
```
PigZombie: 5, 4, 4
Ghast: 5, 4, 4
MagmaCube: 2, 4, 4
SoulEater: 2, 4, 4
TungMonster: 2, 4, 4
(no Blaze)
```

## Fix
Update DEATH_MONSTERS in BiomeDefinitions.java:
1. Add Blaze entry: `new SpawnEntry("minecraft:blaze", 30, 4, 4)`
2. Fix PigZombie weight: 5 → 30
3. Fix Ghast weight: 5 → 30
4. Fix MagmaCube weight: 2 → 5
5. Fix SoulEater weight: 2 → 1
6. Fix TungMonster weight: 2 → 1

## Entity Class Verification
The obfuscated→real mapping needs confirmation. Methods:
- Check which 4 vanilla nether mobs exist in MC 1.4.2: PigZombie, Ghast, MagmaCube, Blaze (exactly 4)
- The weights in the original (30, 30, 5, 30) → two very common, one rare, one very common
- This roughly matches vanilla Nether fortress spawning but applied to overworld death biome

## Verification
- Build: `cd /home/eas/BicBiomeCraft-1.14.4-dev && ./build-dev.sh build`
- Launch, create world, find death biome
- Verify: nether mobs spawn much more frequently than TungMonster/SoulEater
- Verify: Blazes appear
- Kill MC after verification

## Files Modified
- `src/main/java/com/bicbiomecraft/data/BiomeDefinitions.java` — DEATH_MONSTERS array only

## After Completion
Update `docs/UNCOMMITTED_CHANGES_TRACKER.md`.

---

## MANDATORY: Launch Verification
After ALL changes, the agent MUST:
1. Build: `cd /home/eas/BicBiomeCraft-1.14.4-dev && ./build-dev.sh build` — 0 errors
2. Launch: `timeout 120 ./build-dev.sh runClient 2>&1 | tail -30`
3. Verify client reaches main menu (look for sound engine, texture atlas, Realms checker)
4. Kill Minecraft after verification (timeout handles it)
5. If launch fails, fix the issue before reporting completion
