# Original Content Traceability Matrix

Living document: maps EVERY block/item from tung362's V7.0 original to our rebuild.
Source: `decompiled/v7.0/tungmod2/common/` (333 decompiled Java files)
Textures: `BicBiomesCraft7.0-Client&Server/Client&Server Classes/TTextures/Blocks.png`, `Blocks2.png`
Sprite mapping: `image_part_NNN.png` files = tiles extracted from Blocks.png/Blocks2.png by PoisenFox

**Status key:** DONE = implemented and working | PARTIAL = exists but incomplete | STUBBED = compiles but no-op | MISSING = not implemented | N/A = intentionally skipped

---

## BLOCKS

### Tree Logs
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockTungLog (ln.java?) | tunglog_side.png, tunglog_top.png | bicbiomecraft:tung_log | DONE | Custom texture, ParameterizedLogBlock |
| BlockTNetherLog | netherlog_side.png, netherlog_top.png | bicbiomecraft:nether_log | DONE | |
| BlockTGlassLog | glasslog_top.png | bicbiomecraft:glass_log | DONE | |
| BlockTPurpleLog | purplelog_side.png, purplelog_top.png | bicbiomecraft:purple_log | DONE | |
| BlockTWhiteLog | whitelog_side.png, whitelog_top.png | bicbiomecraft:white_log | DONE | |
| BlockTYellowLog | yellowlog_side.png, yellowlog_top.png | bicbiomecraft:yellow_log | DONE | |
| (tinted blue/green/orange/red) | vanilla oak + tint | bicbiomecraft:blue_log etc. | DONE | Dynamic TintedBlockModelLoader |

### Tree Leaves
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockTungLeaf | tungleaf.png | bicbiomecraft:tung_leaf | DONE | |
| BlockTNetherLeaf | netherleaf.png | bicbiomecraft:nether_leaf | DONE | |
| BlockTGlassLeaf | glassleaf.png | bicbiomecraft:glass_leaf | DONE | |
| BlockTPurpleLeaf | purpleleaf.png | bicbiomecraft:purple_leaf | DONE | |
| BlockTWhiteLeaf | whiteleaf.png / leafwhite.png | bicbiomecraft:white_leaf | DONE | Two texture files? |
| BlockTYellowLeaf | yellowleaf.png | bicbiomecraft:yellow_leaf | DONE | |
| (tinted blue/green/orange/red) | vanilla oak + tint | bicbiomecraft:blue_leaf etc. | DONE | Dynamic |

### Saplings — Per-Family (Original had individual classes)
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockTPurpleSapling | image_part_??? | bicbiomecraft:purple_sapling | PARTIAL | Exists but texture from image_part? |
| BlockTWhiteSapling | image_part_??? | bicbiomecraft:white_sapling | PARTIAL | |
| BlockTYellowSapling | image_part_??? | bicbiomecraft:yellow_sapling | PARTIAL | |
| BlockTGlassSapling | image_part_??? | bicbiomecraft:glass_sapling | PARTIAL | |
| BlockTNetherSapling | image_part_??? | bicbiomecraft:nether_sapling | PARTIAL | |

### Saplings — Huge Variants (Original had separate huge sapling blocks!)
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockHugeTungSapling | image_part_??? | — | MISSING | Grows into huge tung trees |
| BlockHugeWhiteSapling | image_part_??? | — | MISSING | |
| BlockHugeYellowSapling | hugeyellowsapling.png | — | MISSING | Has dedicated texture |
| BlockHugeGlassSapling | image_part_??? | — | MISSING | |
| BlockHugeNetherSapling | image_part_??? | — | MISSING | |
| BlockHugePurpleSapling | image_part_??? | — | MISSING | |
| BlockHugeTestSapling | image_part_??? | — | MISSING | Debug/test block |
| BlockHugeTestShrubSapling | image_part_??? | — | MISSING | Debug/test block |

### Colored Grass Blocks
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockBlueGrass (ID 197) | bluegrass_side.png, bluegrass_top.png | — | MISSING | Using vanilla grass + IBlockColor tint instead |
| BlockYellowGrass (ID 198) | yellowgrass_side.png, yellowgrass_top.png | — | MISSING | |
| BlockOrangeGrass (ID 199) | orangegrass_side.png, orangegrass_top.png | — | MISSING | |
| BlockPurpleGrass (ID 200) | purplegrass_side.png, purplegrass_top.png | — | MISSING | |
| BlockRedGrass (ID 201) | redgrass_side.png, redgrass_top.png | — | MISSING | |
| BlockGreenGrass (ID 202) | (no texture found) | — | MISSING | No greengrass texture exists |
| BlockPeniumGrass (ID 205) | image_part_??? | — | MISSING | Penium dimension grass |

### Cloud Blocks
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockCL | cloud.png | — | MISSING | Semi-transparent, cloth material |
| BlockRCL | cloudred.png | — | MISSING | Red variant |
| BlockPCL | cloudpendulum.png | — | MISSING | Bounces entities upward (motionY += 1.0) |
| CloudHuge | cloud.png (reused) | — | MISSING | 5x1x5 bounds |
| CloudRedHuge | cloudred.png (reused) | — | MISSING | 5x1x5 bounds, red |

### Moss Blocks
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockMoss | image_part_??? | — | MISSING | Decorative surface block |
| BlockMoss2 | image_part_??? | — | MISSING | Variant |

### Ore Blocks
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockTung | blocktung.png | bicbiomecraft:tung_ore | DONE | |
| BlockBicBoinium | blockbicboinium.png | bicbiomecraft:bicboinium_ore | DONE | |
| BlockCrevbura | blockcrevbura.png | bicbiomecraft:crevbura_ore | DONE | |
| BlockHarmura | blockharmura.png | bicbiomecraft:harmura_ore | DONE | |
| BlockPenoium | blockpenoium.png | bicbiomecraft:penoium_ore | DONE | |
| BlockSkinkium | blockskinkium.png | bicbiomecraft:skinkium_ore | DONE | |
| BlockWakadewia | blockwakadewia.png | bicbiomecraft:wakadewia_ore | DONE | |
| BlockWhlopmore | blockwhlopmore.png | bicbiomecraft:whlopmore_ore | DONE | |

### Penium Dimension Blocks
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| BlockPeniumFrame | image_part_??? | — | MISSING | Portal frame block |
| BlockPeniumPortal | image_part_??? | — | MISSING | Portal block (like nether portal) |
| BlockPeniumGrass | image_part_??? | — | MISSING | Dimension-specific grass |

### Decorative Plants
| Original Class | Texture | Registry Name | Status | Notes |
|---|---|---|---|---|
| Yamariki | yamariki.png | — | MISSING | BlockBush, can place on grass/dirt/colored grass |
| Hamuraika | hamuraika.png | — | MISSING | BlockBush |
| Sajamila | sajamila.png | — | MISSING | BlockBush |
| Reyuki | reyuki.png | — | MISSING | BlockBush, crafts into 5 dye colors |

---

## image_part TEXTURE MAPPING (COMPLETE)

Traced programmatically from `mod_tung.java` constructor parameters (2nd arg = sprite sheet tile index).
PoisenFox naming: image_part_{tile_index + 1}.png

| Texture | Sprite Idx | Block Class | Block Name | Status |
|---|---|---|---|---|
| image_part_001.png | 0 | BlockHugeGlassSapling | Huge Glass Sapling | MISSING |
| image_part_002.png | 1 | BlockHugeNetherSapling | Huge Nether Sapling | MISSING |
| image_part_003.png | 2 | BlockHugeTungSapling | Huge Tung Sapling | MISSING |
| image_part_004.png | 3 | BlockHugePurpleSapling | Huge Purple Sapling | MISSING |
| image_part_005.png | 4 | BlockHugeWhiteSapling | Huge White Sapling | MISSING |
| image_part_033.png | 32 | BlockTGlassSapling | Glass Sapling | PARTIAL (tinted, should use this sprite) |
| image_part_034.png | 33 | BlockTNetherSapling | Nether Sapling | PARTIAL (tinted, should use this sprite) |
| image_part_035.png | 34 | BlockTPurpleSapling | Purple Sapling | PARTIAL (tinted, should use this sprite) |
| image_part_036.png | 35 | BlockTungSapling | Tung Sapling | PARTIAL (tinted, should use this sprite) |
| image_part_037.png | 36 | BlockTYellowSapling | Yellow Sapling | PARTIAL (tinted, should use this sprite) |
| image_part_038.png | 37 | BlockTWhiteSapling | White Sapling | PARTIAL (tinted, should use this sprite) |
| image_part_067.png | 66 | BlockBlueGrass | Blue Grass top | N/A (using tint) |
| image_part_073.png | 72 | BlockOrangeGrass | Orange Grass top | N/A (using tint) |
| image_part_076.png | 75 | BlockPurpleGrass | Purple Grass top | N/A (using tint) |
| image_part_079.png | 78 | BlockRedGrass | Red Grass top | N/A (using tint) |
| image_part_082.png | 81 | BlockGreenGrass | Green Grass face | N/A (using tint) |
| image_part_083.png | 82 | BlockGreenGrass | Green Grass face | N/A (using tint) |
| image_part_097.png | 96 | BlockTGlassLog | Glass Log side | DONE (duplicate of glasslog_top.png) |
| image_part_098.png | 97 | BlockTNetherLog | Nether Log side | DONE (duplicate of netherlog_side.png) |
| image_part_131.png | 131 | BlockTungLog | Tung Log top | DONE (duplicate of tunglog_top.png) |
| image_part_177.png | 176 | BlockMoss | Moss Plant | MISSING |
| image_part_178.png | 177 | BlockMoss2 | Moss2 Plant | MISSING |
| image_part_254.png | 253 | BlockPeniumGrass | Penium Grass side | MISSING |
| image_part_255.png | 254 | BlockPeniumGrass | Penium Grass top | MISSING |
| image_part_253.png | 255 | BlockPeniumFrame | Penium Frame | MISSING |

### Additional texture indices found in block classes (not in image_part files)
| Sprite Idx | Block | Face | Named Texture |
|---|---|---|---|
| 65 | BlockBlueGrass | side | bluegrass_side.png |
| 71 | BlockOrangeGrass | side | orangegrass_side.png |
| 74 | BlockPurpleGrass | side | purplegrass_side.png |
| 77 | BlockRedGrass | side | redgrass_side.png |
| 98 | BlockTPurpleLog | side faces | purplelog_side.png |
| 116 | shared | log bark | (shared across log types) |
| 128-130 | Glass/Nether/Purple Log | top faces | named *log_top.png |
| 160-163 | Plants | sprite | named yamariki/hamuraika/sajamila/reyuki.png |
| 192-197 | Leaf blocks | drop sapling ID | (not textures — sapling drop IDs) |
| 224 | BlockTungMatter | all faces | blocktung.png |
| 225-231 | Ore blocks | all faces | named block*.png |
| 240 | BlockTungConverter | all faces | (no texture found — may reuse ore?) |
| 244-246 | Cloud blocks | all faces | named cloud*.png |

---

## WORLD GENERATION

| Original Class | Purpose | Status | Notes |
|---|---|---|---|
| WorldGenTung | Tung tree generation | DONE | ParameterizedTreeGenerator |
| WorldGenTungTree | Standard tung tree | DONE | |
| WorldGenTTungHugeTrees | Huge tung trees | DONE | |
| WorldGenTungPillarTrees | Pillar shape | DONE | |
| WorldGenTungTriangleTree | Triangle shape | DONE | |
| WorldGenTungShrub | Shrub shape | DONE | |
| WorldGenTWhiteTree | White tree | DONE | |
| WorldGenTWhiteHugeTrees | Huge white | DONE | |
| WorldGenWhitePillarTrees | White pillar | DONE | |
| WorldGenWhiteTriangleTree | White triangle | DONE | |
| WorldGenWhiteShrub | White shrub | DONE | |
| WorldGenTYellowTree | Yellow tree | DONE | |
| WorldGenTYellowHugeTrees | Huge yellow | DONE | |
| WorldGenYellowPillarTrees | Yellow pillar | DONE | |
| WorldGenYellowTriangleTree | Yellow triangle | DONE | |
| WorldGenYellowShrub | Yellow shrub | DONE | |
| WorldGenTTPCL | Cloud generation (geometric) | MISSING | Places cloud blocks in world |
| WorldGenTRCL | Red cloud generation | MISSING | |
| WorldGenTungMetadata | Plant/flower scatter | MISSING | Places yamariki, hamuraika, etc. |
| WorldGenTungMoss | Moss generation | MISSING | |
| WorldGenTungMoss2 | Moss variant | MISSING | |
| BiomeDecoratorBicBiome | Custom biome decorator | PARTIAL | Zone decoration restored but missing clouds, plants, moss |

---

## BIOMES (Geometric variants — verify behavior matches original)

| Original Class | Our BiomeType | Status | Notes |
|---|---|---|---|
| BiomeGenGlassPillar | GEOMETRIC_PILLAR + GLASS zone | PARTIAL | Biome exists, cloud gen missing |
| BiomeGenGlassTriangle | GEOMETRIC_TRIANGLE + GLASS zone | PARTIAL | |
| BiomeGenNetherPillar | GEOMETRIC_PILLAR + NETHER zone | PARTIAL | |
| BiomeGenNetherTriangle | GEOMETRIC_TRIANGLE + NETHER zone | PARTIAL | |
| BiomeGenPurplePillar | GEOMETRIC_PILLAR + PURPLE zone | PARTIAL | |
| BiomeGenPurpleTriangle | GEOMETRIC_TRIANGLE + PURPLE zone | PARTIAL | |

---

## BASE VEGETATION (from BiomeDecoratorBicBiome analysis)

Our decorate() only handles zone-specific decoration. The original's base decorator also generated ALL of these — we're missing them:

| Feature | V7.0 Default Rate | Our Status | Priority |
|---|---|---|---|
| Flowers (yellow + 25% red) | flowersPerChunk (2) | MISSING | HIGH |
| Grass | grassPerChunk (1) | MISSING | HIGH |
| Reeds | reedsPerChunk + FIXED 10 bonus | MISSING | MEDIUM |
| Waterlilies | waterlilyPerChunk (0) | MISSING | MEDIUM |
| Clay | clayPerChunk (1) | MISSING | LOW |
| Sand | sandPerChunk (1) + sandPerChunk2 (3) | MISSING | LOW |
| Dead Bush | deadBushPerChunk (0) | MISSING | LOW |
| Cacti | cactiPerChunk (0) | MISSING | LOW |
| Big Mushrooms | bigMushroomsPerChunk (0) | MISSING | MEDIUM |
| Magma Blocks | 1/32 chance per chunk | MISSING | LOW |
| Water Lakes | 50 attempts if generateLakes | MISSING | LOW |
| Lava Lakes | 20 attempts if generateLakes | MISSING | LOW |
| Vines (jungle) | 50 placements at Y=64 | MISSING | MEDIUM |

NOTE: Many of these should be handled by Minecraft's own biome decoration in 1.14.4+.
The question is whether our `decorate()` override is SUPPRESSING vanilla decoration or running AFTER it.
If vanilla decoration runs first (via super.decorate()), we only need the zone-specific parts.
If our override replaces it entirely, we need to re-add all of the above.

See: `docs/BIOME_DECORATOR_ANALYSIS.md` for full analysis.

---

## ENTITIES (verify all behaviors match)

TODO: Cross-reference entity classes from V7.0 with our impl

---

## ITEMS (verify all recipes, behaviors)

TODO: Cross-reference staff, tool, armor, ingot classes from V7.0

---

## NOTES

- V7.0 is from tung362 (original author), for MC 1.4.2
- PoisenFox ported to 1.7.10, extracted sprite sheets into individual PNGs
- image_part naming = PoisenFox's extraction, tile position on Blocks.png/Blocks2.png grid
- This document should be checked after every major implementation pass
- The sprite sheets at `TTextures/Blocks.png` and `Blocks2.png` are the definitive mapping source
