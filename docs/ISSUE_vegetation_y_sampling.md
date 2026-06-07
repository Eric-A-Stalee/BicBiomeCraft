# Issue: Vegetation Y-Sampling Bug (random.nextInt vs Heightmap)

## The Problem

Several vegetation types in `generateVegetation()` place decorations by picking a random Y coordinate between 0 and 127:

```java
int y = random.nextInt(128);
```

This is copied from vanilla 1.7.10's `BiomeDecorator.decorate()`, which uses the same pattern. In vanilla, this works because:

1. Vanilla runs **many attempts per feature** — `grassPerChunk=10` in plains, and each "attempt" internally loops 128 times trying random positions. The sheer volume of attempts compensates for the low hit rate.
2. Vanilla's decorator values (10, 20, etc.) are tuned assuming this inefficiency.

In our code, we use the BiomeDefinition's `grassPerChunk` / `flowersPerChunk` values directly from V7.0 — values like 1, 2, 4. These values were set by the original author assuming vanilla's multi-iteration decorator, not our single-attempt-per-count loop.

## Why It Fails

Overworld terrain surface is roughly Y=63-70. The random Y range is 0-127. That means only about **5% of random Y picks** will land at a height where:
- The picked position is air
- The block below is grass_block/dirt

So `grassPerChunk=1` doesn't mean "1 tallgrass per chunk." It means "1 attempt per chunk, with a ~5% chance of actually placing anything." In practice: **1 tallgrass per ~20 chunks**.

For `flowersPerChunk=2`: ~10% chance per chunk of getting even one flower.

For `grassPerChunk=12` (meadow): only ~0.6 tallgrass per chunk instead of 12.

## The Fix

Replace `random.nextInt(128)` with the heightmap query:

```java
int y = iworld.getHeight(Heightmap.Type.WORLD_SURFACE, x, z);
```

This guarantees every attempt lands at the actual terrain surface. Now `grassPerChunk=1` means exactly 1 tallgrass per chunk (if the surface is plantable).

## Affected Decoration Types

Need to audit all vegetation placement in `generateVegetation()` for this pattern:

| Feature | Uses random Y? | BiomeDefinition field | Typical values |
|---------|:-:|---|---|
| Flowers | Check | `flowersPerChunk()` | 1-10 |
| Tallgrass | **Fixed** | `grassPerChunk()` | 1-24 |
| Dead bushes | Check | `deadBushPerChunk()` | 0-5 |
| Mushrooms | Check | `mushroomsPerChunk()` | 0-10 |
| Reeds/sugarcane | Check | `reedsPerChunk()` | 0-70 |
| Cacti | Check | `cactiPerChunk()` | 0-10 |
| Water lilies | Check | `waterLilyPerChunk()` | 0-20 |

Reeds and water lilies need water-surface placement, not just heightmap. Mushrooms can generate underground (random Y is intentional there). Each type needs individual assessment.

## Impact on V7.0 Values

After switching to heightmap, the V7.0 `grassPerChunk` / `flowersPerChunk` values become ~20x more effective. Values that were tuned for the random-Y miss rate will now produce much denser vegetation. May need to scale down some values if results are too dense — but the original values were already low (1-12 range), so heightmap placement should produce reasonable density.

## Related

This same pattern exists in the 1.7.10 workspace (`impl/v1_7_10/ParameterizedBiome.java`) but is less visible there because 1.7.10's single-threaded decorator runs vanilla's own internal loops with `random.nextInt(128)` baked in. The 1.14.4 version exposed the issue because we replaced vanilla's decorator with our own `generateVegetation()` loop.
