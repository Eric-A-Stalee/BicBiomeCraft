# Tags System Migration Research (2026-06-05)

Replacing OreDictionary (removed in 1.13) with the Tags system for BicBiomeCraft's dynamic block system.

## Key Constraint

Blocks are created dynamically from `TreeDefinitions.ALL` at runtime. We can't use static JSON tag files because the data layer drives which blocks exist. We need programmatic tag injection.

## Original System (1.12.2 ModDictionaries.java)

- `logWood` — all log blocks
- `treeLeaves` — all leaf blocks
- `treeSapling` — all sapling blocks
- Plank recipes: each log → correct vanilla plank type based on `vanillaTreeType`

## By Version

### 1.13.2–1.14.4: JSON Only (No Programmatic API)

- OreDictionary completely removed
- Tags are data-pack based only (JSON files in `data/<namespace>/tags/`)
- **No programmatic API** to add blocks to tags at runtime
- All recipes must be JSON

**Approach**: Build-time JSON generator (Gradle task) that reads `TreeDefinitions.ALL` and generates:
- `data/minecraft/tags/blocks/logs.json`
- `data/minecraft/tags/blocks/leaves.json`
- `data/minecraft/tags/blocks/saplings.json`
- `data/bicbiomecraft/recipes/*.json` for plank recipes

This is the weakest approach — generated JSON files need regenerating whenever TreeDefinitions changes.

### 1.15.2–1.16.5: Programmatic via TagsUpdatedEvent

**First version where runtime tag injection works.**

```java
@SubscribeEvent
public static void onTagsUpdated(TagsUpdatedEvent event) {
    for (Block log : ModBlocks.logBlocks) {
        event.getTagManager(Registry.BLOCK).getTag(BlockTags.LOGS).add(log);
    }
    // Same for leaves, saplings
}
```

Recipes: `RecipeProvider` available (programmatic recipe generation from TreeDefinitions).

### 1.18.2+: Improved TagsUpdatedEvent

Same approach as 1.15.2, but:
- More stable event handling
- Forge tag constants available (`Tags.Blocks.LOGS`, etc.)
- Mature RecipeProvider API

### 1.20.1: Current Recommended

Identical to 1.18.2. Stable API. Also supports Data Generators for build-time JSON, but `TagsUpdatedEvent` is simpler for dynamic blocks.

## Summary Table

| Feature | 1.13–1.14 | 1.15–1.16 | 1.18+ | 1.20.1 |
|---------|-----------|-----------|-------|--------|
| Programmatic tags | NO | YES | YES | YES |
| Programmatic recipes | NO | YES | YES | YES |
| Approach | Build-time JSON gen | TagsUpdatedEvent | TagsUpdatedEvent | TagsUpdatedEvent |
| Difficulty | HARD | MEDIUM | EASY | EASY |

## Implementation Plan

### For 1.13.2–1.14.4
Create a Gradle task or startup hook that generates tag JSON files from TreeDefinitions. Ship the generated JSON. Plank recipes also as generated JSON.

### For 1.15.2–1.20.1
New files (~200 lines total):
- `ModTags.java` — `TagsUpdatedEvent` handler, iterates ModBlocks collections, injects into `BlockTags.LOGS`, `BlockTags.LEAVES`, `BlockTags.SAPLINGS`
- `BicRecipeProvider.java` — extends `RecipeProvider`, iterates `TreeDefinitions.ALL`, generates plank recipes using `vanillaTreeType` field

Zero JSON files needed. Scales automatically with new TreeDefinitions.

## Vanilla Tags to Target

| Tag | Purpose |
|-----|---------|
| `minecraft:logs` | All log blocks (enables log-related recipes, tool behavior) |
| `minecraft:leaves` | All leaf blocks (decay, shears behavior) |
| `minecraft:saplings` | All sapling blocks |
| `minecraft:planks` | NOT needed (we don't add custom planks) |
| `forge:logs` | Forge cross-mod compatibility (1.18+) |
