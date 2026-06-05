# Plan: Tinted Vanilla Tree Block System

## Context

Our biomes generate trees using our own ParameterizedTreeGenerator, but tinted zones (BLUE/GREEN/ORANGE/RED) currently always use oak-textured blocks regardless of biome archetype. A blue tree in savanna should look like a blue acacia, not a blue oak. Additionally, vanilla trees were leaking through BiomeDecorator's 10% chance (fixed with the -1 trick), and savanna has no trees at all (treesPerChunk = -999).

The goal: tinted zones produce trees with archetype-appropriate vanilla textures (acacia for savanna, birch for forest, spruce for winter, oak for grassland) and our zone tint color applied.

## Design: Option A — BiomeType.vanillaTreeTexture()

### Data Layer Changes

**TreeDefinition** — add one field:
- `vanillaTreeType` (String, nullable) — e.g., `"oak"`, `"birch"`, `"acacia"`, `"spruce"`. Null = custom texture (tung/nether/etc). The impl layer maps this to actual texture names.

Single canonical constructor gains `vanillaTreeType` as its last parameter (nullable). All existing callers pass `null`.

**TreeShape** — add two enum values:
- `ACACIA` — flat-topped with diagonal trunk
- `SPRUCE` — layered conical (like a Christmas tree)

**BiomeType** — add one field:
- `treeTypeWeights` (`TreeTypeWeight[]`, nullable) — weighted list of vanilla tree SHAPE/TEXTURE families. Determines tree shape variety per-tree. Zone determines tree COLOR independently. Null = use archetype's baseTreeId shape only (DEATH, GEOMETRIC).

New data class `TreeTypeWeight` (in data layer):
```java
public final class TreeTypeWeight {
    private final String type;    // "oak", "birch", "acacia", "spruce"
    private final double weight;  // 0.0-1.0, weights sum to 1.0
}
```

Weights derived from vanilla's actual `genBigTreeChance()` implementations:

```
FOREST        → [oak 0.70, birch 0.30]           (vanilla: rand.nextInt(3)==0 ? birch : oak)
HILLS/MOUNTAIN→ [spruce 0.67, oak 0.33]           (vanilla: rand.nextInt(3)>0 ? spruce : oak)
SAVANNA       → [acacia 1.0]
DESERT_MOUNTAIN→ [acacia 1.0]
WINTER/GLACIER→ [spruce 0.67, oak 0.33]           (matching taiga/hills)
GRASSLAND/MEADOW/ISLAND → [oak 1.0]
RAINFOREST    → [oak 1.0]
JUNGLE/MEGA_JUNGLE → [oak 1.0]                    (shape already jungle via baseTreeId)
SWAMP         → [oak 1.0]                          (shape already swamp via baseTreeId)
ALL_TREES     → [oak 0.12, birch 0.10, spruce 0.10, acacia 0.08, jungle 0.15, huge 0.12, pillar 0.08, triangle 0.08, nether 0.05, glass 0.05, crystal 0.04, mushroom 0.03]  (original "8 different tree types" — all types including exotics mixed together)
GEOMETRIC_*   → null
DEATH         → null
```

Tree selection in `getTreeDefinitionForPosition()`: for tinted zones, roll against the archetype's `treeTypeWeights` weights to pick the vanilla texture family, then look up the corresponding tinted TreeDefinition. No special-case code for any archetype.

There's no clean Forge API to introspect which tree types a vanilla biome generates at runtime — the tree generators are hardcoded inside `genBigTreeChance()` with inline random rolls. We declare the weights ourselves matching vanilla's known behavior.

**TreeDefinitions** — programmatic generation:

Replace the 4 manually-defined tinted entries (BLUE_NORMAL, GREEN_NORMAL, ORANGE_NORMAL, RED_NORMAL) with a programmatically generated set:

```
3 non-oak vanilla types (birch, acacia, spruce)
× 7 cosmetic zone colors:
  - purple (0xAA00FF), white (0xEEEEFF), yellow (0xFFFF00)  — currently custom-textured for oak only
  - blue (0x4488FF), green (0x66CC00), orange (0xFF8800), red (0xCC3300)  — currently tinted oak only
= 21 TreeDefinition entries

Custom-textured blocks (tung_log, nether_log, glass_log, purple_log, white_log, yellow_log) serve as the OAK TYPE variant for their color — no new blocks needed for oak.

Existing tinted oak blocks (blue_log, green_log, orange_log, red_log) continue as the oak type for those 4 colors.

Total new blocks: 21 log + 21 leaf + 21 sapling = **63 new blocks**
Total tree blocks: 87 (63 new tinted + 4 existing tinted oak + 20 existing custom)

Saplings: `ParameterizedSaplingBlock` — extends BlockBush, uses `tintColor` + `vanillaTreeType` for rendering. On grow, spawns the corresponding tinted tree via ParameterizedTreeGenerator. Tinted rendering via IBlockColor/IItemColor same as logs/leaves. Dynamic model generation handles sapling models.

Note: vanilla saplings don't currently exist in our mod either (sapling blocks are unregistered — see review item #10). This is the opportunity to add them for all tree types simultaneously.
```

Each entry:
- id: `"bicbiome:{color}_{vanilla}_tree"` (e.g., `"bicbiome:blue_acacia_tree"`)
- logBlockId: `"bicbiome:{color}_{vanilla}_log"` (e.g., `"bicbiome:blue_acacia_log"`)
- leafBlockId: `"bicbiome:{color}_{vanilla}_leaf"`
- vanillaTreeType: `"acacia"`, `"birch"`, etc.
- tintColor: the zone's color hex
- shape: NORMAL (shape is determined by the archetype, not the tree definition — combineShapeAndColor handles this)

All 16 entries are NORMAL shape. The archetype's shape is applied via `combineShapeAndColor()` at generation time, same as today.

The existing `BLUE_NORMAL` etc. become `BLUE_OAK` etc. — same blocks, new names. The ALL array grows from 32 to 44 entries (28 custom + 16 tinted).

### Block Registration

16 new tree definitions with unique logBlockId/leafBlockId → 16 new log blocks + 16 new leaf blocks = **32 new blocks**.

ModBlocks registration loop handles this automatically — it iterates TreeDefinitions.ALL, registers NORMAL-shape entries with unique logBlockIds. No ModBlocks code changes needed.

### Impl Layer Changes

**ParameterizedLogBlock / ParameterizedLeafBlock:**
- Add `getVanillaTreeType()` method → returns `tree.vanillaTreeType()`. Used by the dynamic model loader to select textures.
- Override `getLocalizedName()` — constructs display name from parts rather than lang file lookup. E.g., "Blue Acacia Log", "Red Spruce Leaves". Derives color name from the zone color associated with `tintColor`, vanilla type from `vanillaTreeType`, suffix from block type. Works for any future combinations without adding lang entries.
- `ParameterizedLeafBlock`: override `getItemDropped()` to return the matching sapling instead of the leaf block itself. Fixes review bug #5 (leaves currently drop themselves, not saplings).
- No other changes — tinting via `getTintColor()` and IItemColor already works. Inventory items retain tint color.

**ParameterizedTreeGenerator:**
- Add `case ACACIA: return generateAcaciaTree(world, rand, x, y, z, log, leaf);`
- Add `case SPRUCE: return generateSpruceTree(world, rand, x, y, z, log, leaf);`
- `generateAcaciaTree()` — ~80 lines: 2-3 block angled trunk, flat leaf disc (radius 2-3) at top. Reference vanilla's WorldGenSavannaTree for the shape algorithm.
- `generateSpruceTree()` — ~60 lines: straight trunk, 3-4 separated conical leaf tiers narrowing upward. Reference vanilla's WorldGenTaiga2.

**ParameterizedBiome.getTreeDefinitionForPosition():**

Change the tinted zone path. Currently at line 604:
```java
if (!"tung".equals(family)) {
    TreeDefinition baseShape = getArchetypeBaseTree();
    TreeDefinition colorSource = getTreeDefForFamily(family);
    return combineShapeAndColor(baseShape, colorSource);
}
```

The `getTreeDefForFamily("blue")` currently returns `BLUE_NORMAL` (oak-textured). It needs to return the archetype-appropriate variant instead.

### Revised getTreeDefinitionForPosition() Flow

When `treeTypeWeights` is set on the archetype, tree selection becomes:
1. Check if zone is exotic AND `treeTypeWeights` does NOT contain exotic entries → existing single-type behavior (most biomes in exotic zones)
2. Otherwise, roll TYPE from `treeTypeWeights` → e.g., "spruce", "oak", "jungle", "nether"
3. Look up shape base definition for rolled type → `TUNG_SPRUCE`, `NETHER_NORMAL`, etc.
4. Determine COLOR blocks from zone + rolled type:
   - If rolled type is exotic (nether/glass/crystal/mushroom): use that type's own custom blocks → `NETHER_NORMAL` etc. Shape AND blocks come from the exotic family.
   - If rolled type is "oak" or mod shape (jungle/huge/pillar/triangle): use the zone's primary tree family (custom texture) → `getTreeDefForFamily(zone.treeFamily())`. Purple zone → purple_log. Nether zone → nether_log.
   - If rolled type is non-oak vanilla (birch/spruce/acacia): look up tinted variant → e.g., `PURPLE_SPRUCE` or `BLUE_ACACIA` (zone's color tinted onto vanilla texture). For exotic zones, use the exotic zone's custom blocks instead (nether_log in birch shape).
5. `combineShapeAndColor(shapeBase, colorSource)` → final tree

When `treeTypeWeights` is null (GEOMETRIC, DEATH), existing behavior unchanged.

**ALL_TREES weight table includes exotic types:**
```
ALL_TREES → [oak 0.12, birch 0.10, spruce 0.10, acacia 0.08, jungle 0.15, huge 0.12,
             pillar 0.08, triangle 0.08, nether 0.05, glass 0.05, crystal 0.04, mushroom 0.03]
```
Exotic entries only produce their specific trees when the matching zone is rolled. When zone doesn't match (e.g., nether type rolled in a purple zone), re-roll or substitute with oak.

**Other biomes have only non-exotic entries:**
```
SAVANNA → [acacia 1.0]
FOREST  → [oak 0.70, birch 0.30]
```
Exotic zones in these biomes skip the type roll entirely and use the exotic family's tree as before.

Helper method — `getTintedTreeDef(String tintFamily, BiomeType archetype, Random random)`:
```java
private static TreeDefinition getTintedTreeDef(String tintFamily, BiomeType archetype, Random random) {
    TreeTypeWeight[] weights = archetype.treeTypeWeights();
    if (weights == null || weights.length == 0) return getTreeDefForFamily(tintFamily);
    
    // Roll against weights to pick vanilla texture family
    String vanillaType;
    if (weights.length == 1) {
        vanillaType = weights[0].type();
    } else {
        double roll = random.nextDouble();
        double cumulative = 0.0;
        vanillaType = weights[weights.length - 1].type();
        for (TreeTypeWeight w : weights) {
            cumulative += w.weight();
            if (roll < cumulative) { vanillaType = w.type(); break; }
        }
    }
    
    String id = "bicbiome:" + tintFamily + "_" + vanillaType + "_tree";
    TreeDefinition def = TreeDefinitions.byId(id);
    return def != null ? def : getTreeDefForFamily(tintFamily);
}
```

Then the cosmetic zone path becomes:
```java
if (!"tung".equals(family)) {
    TreeDefinition baseShape = getArchetypeBaseTree();
    TreeDefinition colorSource;
    if (zone.isTintedZone()) {  // BLUE, GREEN, ORANGE, RED
        colorSource = getTintedTreeDef(family, archetype, random);
    } else {
        colorSource = getTreeDefForFamily(family);
    }
    return combineShapeAndColor(baseShape, colorSource);
}
```

Custom-textured zones (PURPLE, WHITE, YELLOW) continue using their existing blocks unchanged — a purple tree uses purple_log/purple_leaf regardless of archetype.

`ZoneType.isTintedZone()` — new convenience method returning true for BLUE/GREEN/ORANGE/RED (the zones that use vanilla textures with tint, not custom art).

### Tree Type vs Color — Two Independent Axes

`treeTypeWeights` controls tree SHAPE variety per-tree. Zone controls tree COLOR. They're independent:

```
Tree SHAPE: rolled per-tree from treeTypeWeights weights → oak, birch, spruce, acacia
Tree COLOR: determined by zone → tung, purple, white, yellow, blue, green, orange, red, nether, glass
```

Example — ALL_TREES biome, PURPLE zone:
- Tree 1: roll type → oak → purple oak (NORMAL shape + purple_log/purple_leaf — custom texture)
- Tree 2: roll type → spruce → purple spruce (SPRUCE shape + purple_spruce_log/purple_spruce_leaf — tinted)
- Tree 3: roll type → acacia → purple acacia (ACACIA shape + purple_acacia_log/purple_acacia_leaf — tinted)
- Tree 4: roll type → birch → purple birch (BIRCH shape + purple_birch_log/purple_birch_leaf — tinted)
All purple, different types with correct shapes and textures. Oak uses custom art, others use tinted vanilla textures.

Example — ALL_TREES biome, NETHER zone:
- Tree 1: roll type → oak → nether blocks in oak shape (nether_log/nether_leaf, NORMAL shape)
- Tree 2: roll type → spruce → nether blocks in spruce shape (nether_log/nether_leaf, SPRUCE shape)
- Tree 3: roll type → nether → nether custom tree (nether_log/nether_leaf, nether's own shape)
- Tree 4: roll type → acacia → nether blocks in acacia shape (nether_log/nether_leaf, ACACIA shape)
All nether-colored, different shapes. The "nether" type entry adds nether's own shape to the mix.

Example — SAVANNA biome, NETHER zone:
- No type roll (treeTypeWeights has no exotic entries) → existing behavior: nether trees only

Example — SAVANNA biome, PURPLE zone:
- All trees: acacia type (only entry) → purple acacia (ACACIA shape + purple_acacia_log/purple_acacia_leaf — tinted)

This gives ALL_TREES its V7.0 "8 different tree types" diversity through SHAPE variety, while every other biome gets archetype-appropriate shapes.

**Dynamic Model Generation (ICustomModelLoader):**

Create `TintedBlockModelLoader` implementing `ICustomModelLoader`. Register in ClientProxy during preInit.

The loader intercepts model requests for tinted blocks (identified by checking if the block is a ParameterizedLogBlock/LeafBlock with vanillaTreeType != null). It generates:
- For logs: a cube_column model with `tintindex:0`, side texture `minecraft:blocks/log_{vanillaType}`, top texture `minecraft:blocks/log_{vanillaType}_top`
- For leaves: a cube_all model with `tintindex:0`, texture `minecraft:blocks/leaves_{vanillaType}`

This replaces all tinted block JSON model files — no JSON shipped for tinted blocks. The existing JSON models for custom-textured blocks (tung, nether, glass, purple, white, yellow) remain as-is.

**Blockstate files** for tinted blocks can also be generated dynamically, or use a single template blockstate that delegates to the model loader.

### BiomeType.SAVANNA Update

- `treesPerChunk`: -999 → 2 (in BiomeDefinitions.TUNG_SAVANNA)
- `baseTreeId`: `"bicbiome:tung_sparse_tree"` stays (this is the shape template)
- `vanillaTreeTexture`: `"acacia"` (new field)

In a BLUE zone of SAVANNA:
1. zone.treeFamily() = "blue"
2. getTintedTreeDef("blue", SAVANNA) → looks up "bicbiome:blue_acacia_tree" → returns the blue-tinted acacia TreeDefinition
3. combineShapeAndColor(TUNG_SPARSE, BLUE_ACACIA) → sparse tree shape + blue acacia blocks
4. ParameterizedTreeGenerator generates the tree. Since TUNG_SPARSE is NORMAL shape, it generates a normal small tree with blue_acacia_log and blue_acacia_leaf blocks.

**Shape base definitions**: Add tree definitions for each new vanilla shape with tung blocks, used as the shape source in `combineShapeAndColor()`:
- `TUNG_ACACIA` — ACACIA shape, tung blocks (flat-top, diagonal trunk)
- `TUNG_SPRUCE` — SPRUCE shape, tung blocks (layered conical)
- `TUNG_BIRCH` — NORMAL shape with taller/thinner params, tung blocks

These serve as shape templates. `combineShapeAndColor(TUNG_ACACIA, PURPLE_NORMAL)` → acacia-shaped purple tree. `combineShapeAndColor(TUNG_SPRUCE, BLUE_SPRUCE)` → spruce-shaped blue-tinted spruce tree.

### Summary of All Changes

**Data layer (5 files + 1 new):**
- `TreeDefinition.java` — add `vanillaTreeType` field to canonical constructor
- `TreeShape.java` — add `ACACIA`, `SPRUCE`
- `BiomeType.java` — add `treeTypeWeights` field (`TreeTypeWeight[]`, 8th constructor param)
- `TreeTypeWeight.java` — NEW, simple `type` + `weight` pair
- `ZoneType.java` — add `isTintedZone()` convenience method
- `TreeDefinitions.java` — add TUNG_ACACIA, TUNG_SPRUCE shape defs; programmatically generate 16 tinted entries; update ALL array
- `BiomeDefinitions.java` — bump SAVANNA treesPerChunk from -999 to 2

**Impl layer (4 files):**
- `ParameterizedLogBlock.java` — add `getVanillaTreeType()` 
- `ParameterizedLeafBlock.java` — add `getVanillaTreeType()`
- `ParameterizedTreeGenerator.java` — add ACACIA (~80 lines) and SPRUCE (~60 lines) shape generators
- `ParameterizedBiome.java` — rewrite `getTreeDefinitionForPosition()`: roll shape from `treeTypeWeights`, apply zone color, `getTintedTreeDef()` for tinted zones

**Impl layer (2 new files):**
- `TintedBlockModelLoader.java` — ICustomModelLoader that generates tinted models dynamically (logs, leaves, saplings)
- `ParameterizedSaplingBlock.java` — extends BlockBush, tinted vanilla sapling textures, grows into corresponding tinted tree

**Impl layer (1 file modified):**
- `ClientProxy.java` — register TintedBlockModelLoader

### Verification

1. Build on 1.9.4 workspace
2. Launch, create new world with BicBiomeCraft world type
3. Find savanna biome — should have acacia-shaped trees with zone-appropriate tint
4. Find forest biome — tinted zones should have birch-textured trees
5. Find winter/glacier — tinted zones should have spruce-textured trees
6. Custom-textured zones (purple, white, yellow, nether, glass) should be unchanged everywhere
7. F3 block inspection: tinted tree blocks should show `bicbiomecraft:blue_acacia_leaf` etc., not vanilla blocks

## Post-Implementation: Refactor getTreeDefinitionForPosition()

After the tinted vanilla tree system is working and tested, refactor `getTreeDefinitionForPosition()` into a clean pipeline:
- `rollTreeType(archetype, zone, random)` — type selection from weights
- `getShapeForType(treeType)` — shape base definition lookup
- `getColorForType(treeType, zone, archetype, random)` — color/block selection (custom vs tinted)
- Main method becomes ~10 lines composing these.
This is a cleanup pass, not a feature — do it AFTER everything works.
