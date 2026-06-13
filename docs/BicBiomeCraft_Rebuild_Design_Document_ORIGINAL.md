# BicBiomeCraft Rebuild: Design Document

## Project Vision

Revive and modernize BicBiomeCraft, an ambitious Minecraft biome expansion mod from the 1.4/1.7 era, bringing it forward to current Forge versions through a systematic incremental migration strategy. Rather than a ground-up rewrite, we pursue a version-by-version update approach that builds understanding of Minecraft's evolution while creating reusable migration documentation.

The rebuild prioritizes:
- **Modular, maintainable architecture** over the original's copy-paste patterns
- **Data-driven definitions** where the original used hardcoded classes
- **Behavioral abstraction** that survives Minecraft version changes
- **Incremental migration** rather than monolithic rewrite

---

## Part 1: Analysis of the Original Mod

### Source Material

The original BicBiomeCraft exists as compiled `.class` files in archived releases on GitHub (github.com/tung362/BicBiomeCraft). No source code is available — only bytecode that can be decompiled and analyzed. The most recent version (V7.0) targets Minecraft 1.4.2 or early 1.7.

### What We Found

**Scale of Content:**
- 326 total classes in the mod
- 54 biome classes (BiomeGen*)
- 89 item classes (Item*)
- 54 block classes (Block*)
- 52 entity classes (Entity*)
- Multiple world generators (WorldGen*)
- Rendering classes (Render*)

**Architecture Pattern: Enumeration by Copy-Paste**

The original mod follows a pattern common in early Minecraft modding: every variant of every content type is its own class with duplicated logic.

Biome classes follow a clear combinatorial pattern:
```
BiomeGenBlueGrass, BiomeGenGreenGrass, BiomeGenRedGrass, BiomeGenYellowGrass...
BiomeGenBlueJungle, BiomeGenGreenJungle, BiomeGenRedJungle, BiomeGenYellowJungle...
BiomeGenTungPillar, BiomeGenNetherPillar, BiomeGenGlassPillar, BiomeGenPurplePillar...
```

This is Color × BiomeType as a cross product, with each combination being a separate class. The classes are small (1.5KB-2.5KB), suggesting they differ only in parameter values like grass color, not in behavior.

The main mod class (`mod_tung.class` at 42KB) contains hundreds of static final field declarations:
```java
public static final alf TungLog;
public static final alf NetherLog;
public static final alf GlassLog;
public static final alf PurpleLog;
public static final alf WhiteLog;
public static final alf YellowLog;
// ... repeated for every variant of every content type
```

**Material Progression System:**

The mod includes 8 custom ore/material tiers:
- Harmura
- Skinkium  
- Wakadewia (fire effect on weapons)
- Bicboinium
- Whlopmore
- Crevbura (wither effect on weapons)
- Penoium
- Tung (top tier)

Each material has: ore block, storage block, ingot, full tool set (sword, pickaxe, axe, spade, hoe), and full armor set (helmet, chestplate, leggings, boots). That's 8 materials × 14 items = 112 items just from materials, matching the ~89 item classes we found plus some special items.

**Tree Variants:**

Six distinct tree color schemes, each with normal, huge, and shrub variants:
- Tung (the mod's signature tree)
- Nether
- Glass
- Purple
- White
- Yellow

**Special Features:**
- Turrets (defensive entities that can be placed)
- Custom mobs (Ninja, Wanderer, etc.)
- Portal system (Penium Portal to custom dimension)
- Staffs with special effects (Teleporium, Bongika, Firerar, etc.)

### Problems with Original Architecture

1. **Massive Code Duplication**: ~50 biome classes that differ only in color values
2. **No Abstraction**: Changes require editing dozens of files
3. **Unmaintainable for Migration**: Updating to a new Minecraft version means touching 300+ files
4. **Biome ID Pressure**: 1.7.10 has a hard limit of 256 biome IDs (stored as byte in chunk format). Vanilla uses 80, leaving ~176 for mods. If BicBiomeCraft registers 54+ biomes, it's consuming a third of available IDs for what's mostly cosmetic variation.

---

## Part 2: Migration Strategy

### Rejected Approach: Clean-Room Rewrite

Initially considered: jump directly from 1.4/1.7 to modern Minecraft (1.20+), treating the original as a design document and rewriting everything from scratch.

**Why rejected:**
- Loses the opportunity to understand Minecraft's evolution
- Higher risk of missing subtle behaviors from the original
- No incremental validation — you don't know if it works until everything is done
- Doesn't create reusable knowledge for future migrations

### Chosen Approach: Incremental Version Migration

Update the mod version by version, documenting what changes at each step. Start by refactoring the 1.7.10 codebase into a clean modular architecture, then migrate forward through each major version.

**Version Waypoints:**

| Version | Status | Key Changes |
|---------|--------|-------------|
| 1.7.10 | Starting point | Refactor original into modular architecture |
| 1.8.9 | First cliff | Rendering overhaul — JSON block models replace code-based rendering |
| 1.9.4 → 1.12.2 | Incremental | Combat changes, recipe system, minor API shifts |
| 1.12.2 | Stable waypoint | Last version before The Flattening; many mods maintain 1.12 branches |
| 1.13+ | Second cliff | The Flattening — numeric IDs removed, blockstates replace metadata |
| 1.16.5 | Post-Flattening stable | Good target for "modern but stable" |
| 1.18.2 | Third cliff | World generation completely rewritten, world height changes |
| 1.20+ | Current target | Modern Minecraft with stable APIs |

**Key Insight: Design for the Cliffs**

The architecture we build in 1.7.10 should anticipate the three cliffs:

1. **1.8 Rendering Cliff**: Separate rendering logic into its own layer that can be rewritten without touching gameplay code
2. **1.13 Flattening Cliff**: Use string-based IDs from the start (`"bicbiome:skinkium_ore"`) even though 1.7 uses numeric IDs internally; the translation happens in a registration layer
3. **1.18 World Gen Cliff**: Isolate biome behavior into factories that can be completely reimplemented without changing biome definitions

---

## Part 3: Architectural Decomposition

### The Core Insight: Separate Axes of Variation

The original mod conflates two different kinds of variation:

**Behavioral Variation**: How a biome actually works — terrain shape, tree density, mob spawning, weather patterns. A Jungle behaves differently from a Grassland. This is real, meaningful difference that requires different code.

**Cosmetic Variation**: How a biome looks — grass color, foliage tint, which tree texture variant spawns. A Blue Jungle and a Green Jungle behave identically; they just have different color values.

The original mod treats both as the same kind of variation (separate classes), but they should be handled completely differently:
- Behavioral variation → Different code (BiomeType implementations)
- Cosmetic variation → Different data (parameters, potentially runtime-derived)

### The Three-Layer Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         DATA LAYER                               │
│                                                                   │
│   Pure definitions — no Minecraft imports, no version-specific   │
│   code. Describes WHAT things are, not HOW they're implemented.  │
│                                                                   │
│   - BiomeDefinition: type, parameters, spawning rules            │
│   - MaterialDefinition: harvest level, durability, effects       │
│   - TreePalette: which tree variants exist, selection method     │
│                                                                   │
│   NEVER changes between Minecraft versions.                      │
├─────────────────────────────────────────────────────────────────┤
│                      ABSTRACTION LAYER                           │
│                                                                   │
│   Interfaces defining WHAT OPERATIONS we can perform.            │
│   Uses generics so return types can be version-specific.         │
│                                                                   │
│   - IBiomeFactory<T>: createBiome(), registerBiome()            │
│   - IBlockFactory<T>: createOreBlock(), createLogBlock()        │
│   - ITreeGenerator<T>: createTreeGenerator()                     │
│                                                                   │
│   Changes rarely — only when we add new capabilities.            │
├─────────────────────────────────────────────────────────────────┤
│                     IMPLEMENTATION LAYER                         │
│                                                                   │
│   Version-specific code that DOES THE THING.                     │
│   Implements the abstraction interfaces for each MC version.     │
│                                                                   │
│   - BiomeFactory_1_7_10, BiomeFactory_1_12_2, BiomeFactory_1_18  │
│   - BlockFactory_1_7_10, BlockFactory_1_8_9, etc.                │
│   - ParameterizedBiome (the actual biome class, per-version)     │
│                                                                   │
│   This is what gets rewritten at version cliffs.                 │
└─────────────────────────────────────────────────────────────────┘
```

### BiomeType: Behavioral Enum with Code References

Instead of 54 biome classes, we identify the actual behavioral archetypes:

```java
public enum BiomeType {
    GRASSLAND(GrasslandBehavior::new),
    JUNGLE(JungleBehavior::new),
    JUNGLE_HUGE(JungleBehavior::new, TreeScale.HUGE),
    FOREST(ForestBehavior::new),
    SWAMP(SwampBehavior::new),
    HILLS(HillsBehavior::new),
    MOUNTAINS(MountainsBehavior::new),
    GEOMETRIC_PILLAR(GeometricBehavior::new, Shape.PILLAR),
    GEOMETRIC_TRIANGLE(GeometricBehavior::new, Shape.TRIANGLE),
    SPECIAL_DEATH(DeathBiomeBehavior::new);
    
    private final Supplier<IBiomeBehavior> behaviorFactory;
    private final Object[] params;
    
    // Constructor stores factory + optional params
    // getBehavior() instantiates with params
}
```

**Key design choice**: The enum points to behavior code, but common behaviors are shared. `GEOMETRIC_PILLAR` and `GEOMETRIC_TRIANGLE` both use `GeometricBehavior` with different shape parameters. During the analysis phase, we identify which original biome classes share behavior and collapse them.

The behavior classes contain the actual gameplay logic:
- Terrain generation algorithms
- Tree placement density and patterns
- Creature spawning rules
- Weather/climate effects
- Special features

### ColorScheme: The Cosmetic Collapse

**Critical insight**: Instead of registering "Blue Jungle" and "Green Jungle" as separate biomes (consuming 2 biome IDs and requiring 2 classes), we register one "Chromatic Jungle" and derive the color from position.

```java
public enum ColorScheme {
    // Fixed single color
    TUNG(0x88AA44, 0x669933),      // Single fixed grass/foliage color
    NETHER(0xFF4400, 0xCC3300),
    
    // Dynamic multi-color (derived from position)
    CHROMATIC(ChromaticColorProvider::new),  // Full rainbow palette
    WARM(WarmColorProvider::new),            // Reds, oranges, yellows
    COOL(CoolColorProvider::new),            // Blues, greens, purples
    
    // Special
    DEAD(0x555555, 0x444444);      // Grayscale for death biome
}
```

For dynamic schemes, the color provider uses a noise function:

```java
public class ChromaticColorProvider implements IColorProvider {
    private static final int[] PALETTE = {
        0x0000FF, // Blue
        0x00FF00, // Green  
        0xFF0000, // Red
        0xFFFF00, // Yellow
        0xFF8800, // Orange
        0xAA00FF  // Purple
    };
    
    @Override
    public int getGrassColor(long worldSeed, int x, int z) {
        // Deterministic noise based on world seed and position
        double noise = sampleNoise(worldSeed, x * 0.01, z * 0.01);
        int index = (int)(noise * PALETTE.length) % PALETTE.length;
        
        // Optional: blend between adjacent colors for smooth transitions
        return blendColors(PALETTE[index], PALETTE[(index + 1) % PALETTE.length], 
                          fractionalPart(noise * PALETTE.length));
    }
}
```

**Benefits:**
- One biome ID instead of 6+ for each behavioral type
- Smooth color transitions instead of hard biome boundaries
- More organic, less "painted zones" appearance
- Drastically reduced registration overhead

**Naming**: Biomes get evocative names that don't specify color:
- "Chromatic Jungle" / "Prismatic Jungle" / "Iridescent Jungle"
- "Vibrant Grasslands" / "Verdant Plains"
- "Kaleidoscope Forest"

### TreePalette: Connecting Cosmetics to Blocks

Trees present a unique challenge: the color variation isn't just a tint — it's different block types (Tung Log vs Nether Log vs Glass Log). These blocks need to be registered.

**Solution**: Register the block variants, but select which variant to place based on the color noise at generation time.

```java
public class TreePalette {
    private final String id;
    private final Map<ColorVariant, TreeBlocks> variants;
    private final SelectionMethod selectionMethod;
    
    public enum SelectionMethod {
        FIXED,           // Always use same variant
        POSITION_NOISE,  // Derive from world position
        RANDOM,          // Pure random per tree
        BIOME_PARAMETER  // Specified in biome definition
    }
    
    public TreeBlocks selectVariant(long worldSeed, int x, int z) {
        if (selectionMethod == SelectionMethod.POSITION_NOISE) {
            double noise = sampleNoise(worldSeed, x * 0.02, z * 0.02);
            ColorVariant[] options = variants.keySet().toArray(new ColorVariant[0]);
            int index = (int)(noise * options.length) % options.length;
            return variants.get(options[index]);
        }
        // ... other selection methods
    }
}

public record TreeBlocks(
    Block log,
    Block leaves,
    Block sapling,
    Block hugeLog,    // If different from normal
    Block hugeLeaves
) {}
```

During world generation, when the jungle behavior places a tree:

```java
public class JungleBehavior implements IBiomeBehavior {
    
    @Override
    public void decorateChunk(World world, Random rand, int chunkX, int chunkZ,
                              BiomeDefinition definition) {
        TreePalette palette = definition.treePalette();
        
        for (int i = 0; i < definition.treeCount(); i++) {
            int x = chunkX * 16 + rand.nextInt(16);
            int z = chunkZ * 16 + rand.nextInt(16);
            int y = world.getHeightValue(x, z);
            
            // Select tree variant based on position
            TreeBlocks blocks = palette.selectVariant(world.getSeed(), x, z);
            
            // Place tree using selected blocks
            treeGenerator.generate(world, rand, x, y, z, blocks);
        }
    }
}
```

**Result**: The grass color blends smoothly based on position noise. The trees are discretely colored (you can't blend block textures), but they follow the same noise pattern, so "blue zones" have blue-ish trees and "green zones" have green-ish trees. The visual effect is coherent variation without hard biome boundaries.

### Material System: Parameterized Items

For materials, the behavioral axis is the item category (sword, pickaxe, helmet, etc.) and the parametric axis is the material (Harmura, Skinkium, etc.).

```java
public record MaterialDefinition(
    String id,                    // "bicbiome:skinkium"
    String displayName,           // "Skinkium"
    int harvestLevel,             // Mining level (2 = iron, 3 = diamond)
    int durability,               // Base durability
    float efficiency,             // Mining speed multiplier
    float attackDamage,           // Base weapon damage
    int enchantability,           // Enchanting effectiveness
    ArmorStats armorStats,        // Protection values per slot
    int color,                    // For texture tinting/generation
    OreGeneration oreGen,         // Where/how ore spawns
    SpecialEffect weaponEffect,   // Fire, wither, etc.
    SpecialEffect armorEffect     // Special armor abilities
) {}

public record ArmorStats(
    int helmet,       // Protection points
    int chestplate,
    int leggings,
    int boots,
    float toughness,  // Damage reduction at high damage
    int durabilityMultiplier
) {}

public record OreGeneration(
    boolean spawnsInOverworld,
    boolean spawnsInNether,
    int minY,
    int maxY,
    int veinSize,
    int veinsPerChunk
) {}

public enum SpecialEffect {
    NONE,
    FIRE,        // Sets target on fire
    WITHER,      // Applies wither effect
    TELEPORT,    // Teleportation ability
    EXPLOSIVE    // Explosive projectiles
}
```

Item creation becomes factory-driven:

```java
public class ItemFactory_1_7_10 implements IItemFactory<Item> {
    
    @Override
    public Item createSword(MaterialDefinition mat) {
        return new ParameterizedSword(mat);
    }
    
    @Override
    public Item createPickaxe(MaterialDefinition mat) {
        return new ParameterizedPickaxe(mat);
    }
    
    // One class handles all sword variants
    public class ParameterizedSword extends ItemSword {
        private final MaterialDefinition material;
        
        @Override
        public boolean hitEntity(ItemStack stack, EntityLivingBase target, 
                                 EntityLivingBase attacker) {
            boolean result = super.hitEntity(stack, target, attacker);
            
            // Apply special effect from material definition
            switch (material.weaponEffect()) {
                case FIRE -> target.setFire(5);
                case WITHER -> target.addPotionEffect(
                    new PotionEffect(Potion.wither.id, 100, 1));
                // etc.
            }
            return result;
        }
    }
}
```

**8 materials × 1 sword class = 8 swords**, instead of 8 separate sword classes.

---

## Part 4: Biome Decomposition Analysis

Based on the original mod's class files, here's the proposed decomposition:

### Identified BiomeTypes (Behavioral)

| BiomeType | Original Classes | Behavior Description |
|-----------|------------------|----------------------|
| GRASSLAND | BiomeGen*Grass (6 colors) | Flat terrain, sparse vegetation, standard mob spawns |
| JUNGLE | BiomeGen*Jungle, BiomeGenT*Jungle | Dense layered trees, vines, jungle mobs |
| FOREST | BiomeGenTungSForest, BiomeGenTungBTForest, etc. | Moderate tree density, forest mobs |
| SWAMP | BiomeGenSwamp, BiomeGenTungGSwamp | Low terrain, water features, swamp vegetation |
| HILLS | BiomeGenTungFHills, BiomeGenTungGHills | Rolling terrain, sparse trees |
| MOUNTAINS | BiomeGenTungDMountain, BiomeGenTungTMountain | High elevation, rocky, minimal vegetation |
| GEOMETRIC_STRUCTURE | BiomeGen*Pillar, BiomeGen*Triangle | Custom geometric tree/structure shapes |
| ISLAND | BiomeGenTungFIsland | Ocean surroundings, beach edges |
| RAINFOREST | BiomeGenTungRainforest | Very dense vegetation, high humidity |
| SPECIAL | BiomeGenTungDeath, BiomeGenTung (base) | Unique one-off biomes |

### Color Variants (Cosmetic)

| ColorVariant | Grass Color | Foliage | Tree Type | Notes |
|--------------|-------------|---------|-----------|-------|
| TUNG | 0x88AA44 | 0x669933 | Tung trees | Mod's signature palette |
| NETHER | 0xFF4400 | 0xCC3300 | Nether trees | Hellish red/orange |
| GLASS | 0xCCFFFF | 0xAADDDD | Glass trees | Crystalline appearance |
| PURPLE | 0xAA00FF | 0x8800CC | Purple trees | Mystical purple |
| WHITE | 0xFFFFFF | 0xDDDDDD | White trees | Ethereal/ghostly |
| YELLOW | 0xFFFF00 | 0xCCCC00 | Yellow trees | Bright/golden |
| BLUE | 0x0000FF | 0x0000CC | (tinted) | Cool blue tint |
| GREEN | 0x00FF00 | 0x00CC00 | (tinted) | Vibrant green |
| RED | 0xFF0000 | 0xCC0000 | (tinted) | Aggressive red |
| ORANGE | 0xFF8800 | 0xCC6600 | (tinted) | Warm orange |

### Proposed Biome Registration

Instead of 54 biomes, we register ~15-20:

```
bicbiome:chromatic_grassland     (BiomeType.GRASSLAND, ColorScheme.CHROMATIC)
bicbiome:chromatic_jungle        (BiomeType.JUNGLE, ColorScheme.CHROMATIC)
bicbiome:chromatic_jungle_huge   (BiomeType.JUNGLE_HUGE, ColorScheme.CHROMATIC)
bicbiome:chromatic_forest        (BiomeType.FOREST, ColorScheme.CHROMATIC)
bicbiome:tung_swamp              (BiomeType.SWAMP, ColorScheme.TUNG)
bicbiome:tung_hills              (BiomeType.HILLS, ColorScheme.TUNG)
bicbiome:tung_mountains          (BiomeType.MOUNTAINS, ColorScheme.TUNG)
bicbiome:geometric_pillars       (BiomeType.GEOMETRIC, Shape.PILLAR, ColorScheme.CHROMATIC)
bicbiome:geometric_triangles     (BiomeType.GEOMETRIC, Shape.TRIANGLE, ColorScheme.CHROMATIC)
bicbiome:tung_rainforest         (BiomeType.RAINFOREST, ColorScheme.TUNG)
bicbiome:tung_island             (BiomeType.ISLAND, ColorScheme.TUNG)
bicbiome:death_lands             (BiomeType.SPECIAL_DEATH, ColorScheme.DEAD)
// etc.
```

The player experiences the same visual diversity (seeing blue, green, red, purple, etc. variants) but we use ~15 biome IDs instead of 54. The "220 biomes" marketing claim becomes "15 biomes with infinite color variation."

---

## Part 5: Block and Tree Consolidation

### Block Registration Strategy

**Ore Blocks**: One block class, parameterized by MaterialDefinition
- Register 8 ore blocks (one per material)
- Could potentially use metadata for variants, but cleaner to have separate registrations

**Log Blocks**: One block class per tree variant
- 6 tree variants = 6 log blocks
- This is necessary because textures are fundamentally different
- Could explore metadata (1.7) or blockstates (1.13+) if we need to reduce block IDs

**Leaf Blocks**: Same as logs — 6 variants
- Leaves need different colors that can't just be tinted (the texture patterns differ)

**Grass Blocks**: Consider using vanilla grass with biome tinting
- The color variation can be applied via `getBiomeGrassColor()` without new blocks
- Only register special grass if it has unique behavior (e.g., spreads differently)

### Tree Generator Consolidation

Instead of separate WorldGen classes for each tree color:
```
WorldGenTungTree, WorldGenNetherTree, WorldGenGlassTree, 
WorldGenPurpleTree, WorldGenWhiteTree, WorldGenYellowTree
```

We have parameterized generators:
```java
public class ParameterizedTreeGenerator extends WorldGenerator {
    private final TreeDefinition definition;
    
    public ParameterizedTreeGenerator(TreeDefinition def) {
        this.definition = def;
    }
    
    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        // Use definition.logBlock(), definition.leavesBlock()
        // Use definition.shape() parameters
        // Same algorithm, different blocks
    }
}
```

The TreeDefinition is pure data:
```java
public record TreeDefinition(
    String id,
    Block logBlock,
    Block leavesBlock,
    int minHeight,
    int maxHeight,
    int leafRadius,
    TreeShape shape,
    boolean hasVines,
    float branchChance
) {}
```

---

## Part 6: Implementation Phases

### Phase 1: Environment Setup & Original Analysis (Week 1-2)

**Goals:**
- Set up Forge 1.7.10 development environment
- Decompile original mod classes thoroughly
- Document exact parameters from each original biome/item/block
- Identify shared behaviors (which classes are copy-paste with different values)

**Deliverables:**
- Working Forge 1.7.10 dev environment
- Spreadsheet/database of all original content with parameters extracted
- Behavior grouping analysis (which BiomeType each original biome maps to)
- Color extraction (exact hex values from each color variant)

**Tools:**
- CFR or Fernflower for decompilation
- Forge MDK 1.7.10
- Version control from day one

### Phase 2: Data Layer Construction (Week 2-3)

**Goals:**
- Build all definition records/classes (BiomeDefinition, MaterialDefinition, etc.)
- Populate definitions from extracted original data
- Build enum types (BiomeType, ColorScheme, SpecialEffect, etc.)
- Create palette and behavior registry structures

**Deliverables:**
- Complete `data/` package with all definitions
- All 8 MaterialDefinitions populated
- All TreeDefinitions populated  
- BiomeType enum with behavior references
- ColorScheme enum with color providers

**Key principle:** This code should have ZERO Minecraft imports. Pure Java data structures that describe the mod's content.

### Phase 3: Abstraction Layer (Week 3-4)

**Goals:**
- Define factory interfaces (IBiomeFactory, IBlockFactory, IItemFactory, etc.)
- Define behavior interfaces (IBiomeBehavior, ITreeGenerator, etc.)
- Design registration abstraction

**Deliverables:**
- Complete `api/` package with all interfaces
- Interface documentation explaining version-boundary expectations
- Generic type design that allows version-specific return types

### Phase 4: 1.7.10 Implementation (Week 4-6)

**Goals:**
- Implement all factories for 1.7.10
- Create parameterized content classes (ParameterizedBiome, ParameterizedSword, etc.)
- Implement behavior classes for each BiomeType
- Implement tree generators
- Build registration system

**Deliverables:**
- Complete `impl/v1_7_10/` package
- Working mod that loads in 1.7.10
- All biomes generating
- All items/blocks functional
- All trees spawning correctly

### Phase 5: Testing & Parity Verification (Week 6-7)

**Goals:**
- Compare refactored mod against original
- Verify visual appearance matches
- Verify gameplay behavior matches
- Document any intentional deviations

**Deliverables:**
- Test world comparisons (screenshots, behavior verification)
- Parity report documenting any differences
- Bug fixes for any discrepancies

### Phase 6: First Migration - 1.8.9 (Week 7-9)

**Goals:**
- Document all breaking changes from 1.7.10 → 1.8.9
- Implement new factories for 1.8.9
- Handle rendering changes (JSON models)
- Create model generator from definitions

**Deliverables:**
- Migration documentation for 1.7→1.8 cliff
- Complete `impl/v1_8_9/` package
- JSON model generation system
- Working mod on 1.8.9

### Phase 6b: 1.18.2 World Generation Overhaul (COMPLETE as of 2026-06-08)

**Status: Implemented. Pending in-game production verification.**

The 1.18.2 worldgen cliff was navigated without TerraBlender:

**Biome Injection (JS Coremod)**
- `BiomeInjectionHook.java` — static hook for all 19 archetypes with Climate.ParameterPoint assignments
- `biome_injection_transformer.js` — JS coremod patching `OverworldBiomeBuilder.addBiomes()` at method tail
- `coremods.json` — coremod registration
- Approach: TerraBlender rejected (incompatible with TerraForged). Direct coremod patch works with any BiomeSource.

**Terrain Noise (NoiseRouter Wrapping)**
- `TerrainNoiseInjector.java` — wraps `NoiseRouter.finalDensity` via reflection + Unsafe
- `BicTerrainDensityFunction` — tanh surface shaping, trimodal distribution (22% flat / 41% rolling / 36% mountainous)
- `BicTerrainNoise.java` — updated thresholds and abs(noise) mapping

**Zone System (Per-Position Decoration)**
- `ZoneSurfaceFeature.java` — per-column surface replacement using heightmap probes
- `ZoneDecorationFeature.java` — per-position biome check for trees; chunk-level for vegetation
- Biome check at surface height (not hardcoded y=64) — fixes multi-threaded worldgen race
- `ZoneWorldGenHandler.java` — BiomeLoadingEvent feature + structure injection

**Tinted Grass Blocks (DH Compatibility)**
- `ParameterizedGrassBlock.java` — extends GrassBlock with zone tint + MaterialColor
- Surface feature places zone-specific grass block instead of vanilla `grass_block`
- Blockstate JSONs and loot tables (silk touch → self; otherwise → dirt)
- Motivation: Distant Horizons renders far chunks from biome data only; zone-colored grass ensures
  DH colors match in-game appearance without requiring chunk data.

**Structures**
- 12 structure tag JSON files in `data/minecraft/tags/worldgen/biome/has_structure/`
- `StructureAffinity.java` data enum; `StructureTagGenerator.java`
- Structure backport also complete on 1.14.4 and 1.15.2 (addStructure call); 1.16.5 (BiomeLoadingEvent)

**Fixes applied in 1.18.2**
- Ore generation: 10 veins/chunk, size 5, Y -64 to 72 (down from original's 30/chunk bug)
- Leaf loot tables: `any_of` → `alternative` (31 files)
- Far-chunk decoration offset bug: removed erroneous +8 offset from all decoration positions
- Cloud height raised to y=192–232, density reduced to 0.2–0.5 (original was sky-obscuring)

**Production Testing Environment**
- Prism Launcher (1.18.2 instance) + Distant Horizons mod
- Verification checklist: biome injection log "injected 36 biomes", terrain noise log, F3 biome names,
  zone surfaces, grass color, entity rendering, clouds at high altitude, structure spawning

### Phase 7a: Forward Port to 1.19.4 + Biome Distribution System (COMPLETE 2026-06-12)

Full diff-based port of all 1.18.2 work, verified end-to-end in production (Prism + DH + Rubidium).
Major architecture additions beyond the port itself (full evidence: docs/archive/AGENT_SUMMARY_port_1.19.4.md):

- **Runtime-generated data & resources**: biomes are datapack JSON on 1.19.3+ (code registration is dead);
  RuntimeDataPack serves 36 biome JSONs + zone tag (SERVER_DATA, format 12) and 16 grass blockstate/model
  JSONs (CLIENT_RESOURCES, format 13) generated in-memory from the data layer at every launch — zero drift,
  data layer is the runtime source of truth. BiomeJsonGenerator stays pure Java (file + map modes).
- **BiomeLoadingEvent removed in 1.19** → zone features attach via forge:add_features biome modifier JSONs
  + #bicbiomecraft:has_zone_features tag; configured/placed feature JSONs static.
- **Biome distribution mechanics** (the melding system, core IP): vanilla multi-noise tiles ALL of climate
  space at fitness 0; injected biomes only exist by winning exact ties, resolved by an RTree bucketing
  artifact. Three loss mechanisms killed 14/36 biomes: gated archetypes, duplicate points, containment
  shadowing. Fixed by BiomePrevalenceFilter (registered biome-source filter, census-verified): reserved
  cells (RESERVE_RATIO=0.04), partition-where-isolated / per-cell rotation-where-contested
  (VARIANT_SPLIT=0.5), SHADOW_ROTATION gated by real climate-box containment, plain-TUNG thinning
  (KEEP_RATIO=0.35). KEY LESSON: reshaping climate boxes rebuilds the RTree and flips unrelated ties —
  never reshape crowded bands; adjudicate post-resolution. Census tooling: DebugWorldGenDriver +
  BBC_BIOMEDIAG probe. ALL 36 BIOMES GENERATE (14 were dead at ~0%).
- **Dist-split for dedicated server** (ClientRegistrationHandler, ClientZoneSync) — headless server runs
  are now the standard worldgen verification harness.
- **Dual-name reflection** (dev mojmap + production SRG) — production Forge ships SRG members; dev-only
  names fail silently in production. TerrainNoiseInjector fixed; all reflection sites audited.
- **Zone grass identity**: 8 registered variants placed per zone; TUNG zones inherit the biome's
  ColorScheme variant (user decision: registered variant color wins over custom grassColor ints);
  per-column surface gating preserves vanilla blend rings; V7.0 sapling art restored (6 saplings).
- Dead-lookup bug class (unnamespaced ModBlocks.get ids) fixed across trees/vegetation/soil checks —
  likely also present on 1.18.2 (backport task #39).

Private backup remote: https://github.com/Eric-A-Stalee/BicBiomeCraft (all branches).

### Phase 7b: Forward Port to 1.20.1 + Zone System Fixes (COMPLETE 2026-06-13)

Full diff-based port from 1.19.4, all SRG ids unchanged, census byte-identical to 1.19.4.
Zone system fixes discovered and resolved during production playtesting:

- **Zone persistence**: flushDirty() had NO caller since the 1.14.4 consensus port — zones never
  saved to disk. Fixed: ServerTickEvent + ServerStoppingEvent + LevelEvent.Save flush chain.
- **Archetype-bounded consensus**: neighbor adoption gated by BiomeType — zones respect biome regions
  instead of flooding winner-takes-all across archetype boundaries.
- **NBT ListTag format**: semicolon-delimited string overflowed at ~5k chunks; per-entry ListTag
  with 4-format legacy loading.
- **Exotic seed-through**: weight-scaled override (EXOTIC_AMPLIFIER=2.0, EXOTIC_SEED_CAP=0.10) seeds
  exotic zones into consensus-dominated terrain without flooding.
- **Zone border blending**: ZONE_BLEND_WIDTH=3 vanilla grass buffer ring at zone transitions.
- **Generation weights**: death 1→4, geometric 2→7 for census visibility.
- Long census (4,088 chunks, 33 areas, ±30k): 21 biomes, 12 zones, DEATH confirmed at 289 chunks.

### Phase 8: Fabric Port (COMPLETE 2026-06-13)

Branch mc/1.20.1-fabric. The DRIVING GOAL of the project: Distant Horizons + Iris shaders at
distance, which only works on Fabric 1.20.1 (Forge gets Oculus with no DH shader integration).

**6 clean Mixins replace all Forge hacks:**
- `OverworldBiomeBuilderMixin` — biome injection (replaces JS coremod, 6 lines vs bytecode patching)
- `NoiseBasedChunkGeneratorAccessor` — terrain noise (replaces reflection + sun.misc.Unsafe)
- `MultiNoiseBiomeSourceAccessor` — prevalence filter (replaces ObfuscationReflectionHelper)
- `ChunkGeneratorAccessor` — biome source access
- `PackRepositoryMixin` — runtime data/resource pack injection (replaces AddPackFindersEvent)
- `ShovelItemMixin` — tinted grass shovel-flatten (replaces BlockToolModificationEvent)

**Key architectural wins:**
- No SRG names anywhere (Fabric resolves at compile time via intermediary mappings)
- No dual-name reflection needed — the entire production-SRG failure class eliminated
- Zero conflict with Sodium/Iris/DH (no Mixin targets overlap)
- Data layer (26 files, 2500 lines) compiled identically — zero changes for Fabric
- 60% of mod logic ported without modification

**Runtime fixes (9 commits):**
- @Mutable on final field accessors (Java 17 enforcement)
- Holder.Reference Unsafe write (codec serialization crash)
- ColorProviderRegistry instead of vanilla BlockColors (null during init)
- PackRepository ImmutableMap → mutable copy + selected list injection
- Double registration guard on ZoneWorldGenHandler
- Runtime tinted tree model generation via ClientResourceJsonGenerator
- Sapling blockstate fix (BushBlock has no stage property)
- Climate box widening for rare archetypes (census-measured)

**Production-verified with the full stack:**
- Sodium 0.5.13 + Iris 1.7.6 + DH 2.2.1-a/3.0.3-b + Indium 1.0.36
- FerriteCore + EntityCulling
- ReTerraForged 0.0.6 (confirmed compatible — no compat code needed)
- LBPR Reload 128x + Complementary Reimagined shaders
- Census: 7,543 chunks, 13 zone types, 12 archetypes, exotic+hybrid 15.1%

**ReTerraForged composability:** RTF modifies HOW terrain is shaped (mixins on RandomState,
NoiseChunk, SurfaceSystem); BicBiomeCraft modifies WHAT biomes exist and what surfaces/zones
they get (mixin on OverworldBiomeBuilder + biome source wrapper). They operate at different
abstraction levels on the same vanilla contracts and compose without any compatibility code.

### Subsequent Phases (all bonus rounds)

- **#45 Frozen Death biome** — nether-through-cold, bidirectional hell (new content design)
- **#36 Standalone library** — extract biome injection + distribution system for community use
- **#37 Dye extractor** — crafting chain (tinted leaves → dye)
- **#39/#43 Backports** — zone fixes + bug-class fixes to older branches
- **NeoForge port** — nearly free from Forge 1.20.1 when needed

---

## Part 7: File Structure

```
bicbiomecraft/
├── src/main/java/com/bicbiomecraft/
│   ├── data/                           # DATA LAYER - No MC imports
│   │   ├── BiomeDefinition.java
│   │   ├── BiomeDefinitions.java       # All biome data populated
│   │   ├── MaterialDefinition.java
│   │   ├── MaterialDefinitions.java    # All material data populated
│   │   ├── TreeDefinition.java
│   │   ├── TreeDefinitions.java
│   │   ├── ColorScheme.java
│   │   ├── BiomeType.java
│   │   ├── SpecialEffect.java
│   │   └── TreePalette.java
│   │
│   ├── api/                            # ABSTRACTION LAYER
│   │   ├── IBiomeFactory.java
│   │   ├── IBlockFactory.java
│   │   ├── IItemFactory.java
│   │   ├── ITreeGenerator.java
│   │   ├── IBiomeBehavior.java
│   │   ├── IColorProvider.java
│   │   └── IModRegistry.java
│   │
│   ├── impl/                           # IMPLEMENTATION LAYER
│   │   ├── v1_7_10/
│   │   │   ├── BiomeFactory_1_7_10.java
│   │   │   ├── BlockFactory_1_7_10.java
│   │   │   ├── ItemFactory_1_7_10.java
│   │   │   ├── TreeGenerator_1_7_10.java
│   │   │   ├── ParameterizedBiome.java
│   │   │   ├── ParameterizedSword.java
│   │   │   ├── ParameterizedPickaxe.java
│   │   │   ├── ParameterizedArmor.java
│   │   │   ├── ModBlocks.java
│   │   │   ├── ModItems.java
│   │   │   └── RegistryHandler.java
│   │   │
│   │   ├── v1_8_9/                     # Created during migration
│   │   ├── v1_12_2/
│   │   └── v1_18_2/
│   │
│   ├── behavior/                       # Biome behaviors (shared across versions if possible)
│   │   ├── GrasslandBehavior.java
│   │   ├── JungleBehavior.java
│   │   ├── ForestBehavior.java
│   │   ├── SwampBehavior.java
│   │   ├── GeometricBehavior.java
│   │   └── DeathBiomeBehavior.java
│   │
│   ├── color/                          # Color providers
│   │   ├── ChromaticColorProvider.java
│   │   ├── WarmColorProvider.java
│   │   ├── CoolColorProvider.java
│   │   └── FixedColorProvider.java
│   │
│   └── BicBiomeCraft.java             # Main mod class
│
├── src/main/resources/
│   ├── assets/bicbiomecraft/
│   │   ├── textures/
│   │   │   ├── blocks/
│   │   │   └── items/
│   │   ├── models/                     # Generated for 1.8+
│   │   │   ├── block/
│   │   │   └── item/
│   │   └── lang/
│   └── mcmod.info
│
├── docs/
│   ├── MIGRATION_1_7_to_1_8.md
│   ├── MIGRATION_1_12_to_1_13.md
│   ├── MIGRATION_1_17_to_1_18.md
│   ├── ORIGINAL_ANALYSIS.md
│   └── PARITY_REPORT.md
│
└── build.gradle
```

---

## Part 8: Key Design Decisions Summary

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Migration strategy | Incremental version-by-version | Builds understanding, creates reusable documentation, allows validation at each step |
| Biome architecture | BiomeType enum + ColorScheme | Separates behavioral variation (needs code) from cosmetic variation (just data) |
| Color implementation | Position-derived noise | Eliminates need for separate biome registrations per color; creates smooth transitions |
| Item architecture | Parameterized by MaterialDefinition | One sword class handles all 8 materials; special effects driven by data |
| Block architecture | Separate registrations per tree type | Blocks need distinct textures; can't parameterize at render time |
| Tree generation | Parameterized generator + TreePalette | Same algorithm places different blocks based on position noise |
| Data layer | No Minecraft imports | Ensures definitions survive any Minecraft version; pure portability |
| Factory interfaces | Generic return types | Allows version-specific types without changing interface |

---

## Part 9: Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Decompiled code is unreadable | Can't extract original parameters | Use bytecode analysis for values; test empirically in original mod |
| Behavior differences are subtle | Refactored mod doesn't feel the same | Extensive side-by-side testing; document differences explicitly |
| Some versions have poor Forge support | Migration gets stuck | Identify these early; may need to skip problematic versions |
| 1.18 world gen is too different | Color noise approach doesn't work | Design backup approach using biome modifiers |
| Project scope creep | Never reaches modern versions | Define MVP for each version; resist adding features until migration complete |
| Biome ID exhaustion in 1.7.10 | Can't register all content | The color collapse specifically addresses this; should be fine with ~20 biomes |

---

## Part 10: Success Criteria

### For 1.7.10 Refactor
- [ ] Mod loads without errors
- [ ] All biome types generate and are visually correct
- [ ] Color variation works (different colors appear at different positions)
- [ ] All materials craftable and functional
- [ ] All tool/armor effects work correctly
- [ ] Trees generate with correct block types
- [ ] Codebase is under 50 files (vs 300+ original)
- [ ] Adding a new color variant requires only adding to an enum/list

### For Each Migration
- [ ] Mod loads on target version
- [ ] Visual parity with previous version
- [ ] Gameplay parity with previous version
- [ ] Migration documentation is complete
- [ ] Data layer unchanged
- [ ] Only implementation layer modified

### For Project Completion
- [ ] Mod runs on current Forge version (1.20+)
- [ ] Complete migration documentation exists for entire path
- [ ] Architecture supports continued updates
- [ ] Optional: Published migration guide for community

---

## Appendix A: Commands for Claude Code

When working with Claude Code on this project, here are useful task framings:

**Initial setup:**
```
Set up a Forge 1.7.10 mod development environment. Create the basic mod structure 
following the file layout in the design document. Initialize with empty packages for 
data/, api/, impl/v1_7_10/, behavior/, and color/.
```

**Data layer construction:**
```
Looking at the original mod analysis, create the MaterialDefinition record and 
MaterialDefinitions class with all 8 materials populated. Use the stats we identified:
Harmura (tier 1), Skinkium (tier 2), Wakadewia (tier 3, fire effect), etc.
```

**Behavior implementation:**
```
Implement GrasslandBehavior that implements IBiomeBehavior. It should handle flat terrain 
with sparse vegetation. Refer to the original BiomeGenGrass classes for parameter values.
```

**Testing:**
```
Create a test world in 1.7.10 and verify that chromatic_grassland biome generates correctly.
Check that grass color varies by position and that the variation looks smooth.
```

**Migration:**
```
We're moving from 1.7.10 to 1.8.9. Document all breaking changes you encounter. 
Create the impl/v1_8_9/ package and implement BiomeFactory_1_8_9. The data layer 
should not change.
```

---

## Appendix B: Original Content Catalog

(To be populated during Phase 1 with exact values extracted from decompiled classes)

### Biomes
| Original Class | BiomeType | Colors | Notes |
|----------------|-----------|--------|-------|
| BiomeGenBlueGrass | GRASSLAND | grass: ?, foliage: ? | Extract values |
| BiomeGenBlueJungle | JUNGLE | grass: ?, foliage: ? | Extract values |
| ... | ... | ... | ... |

### Materials
| Original Classes | Material ID | Harvest | Durability | Damage | Effect |
|------------------|-------------|---------|------------|--------|--------|
| ItemHarmura* | harmura | ? | ? | ? | none |
| ItemSkinkium* | skinkium | ? | ? | ? | none |
| ItemWakadewia* | wakadewia | ? | ? | ? | fire |
| ... | ... | ... | ... | ... | ... |

### Trees
| Original Generator | Tree Type | Log Block | Leaf Block | Shape |
|--------------------|-----------|-----------|------------|-------|
| WorldGenTungTree | tung_normal | TungLog | TungLeaf | standard |
| WorldGenTungHugeTrees | tung_huge | TungLog | TungLeaf | huge |
| ... | ... | ... | ... | ... |

---

*Document Version: 1.0*
*Created: Design conversation with Claude*
*For use with: Claude Code implementation*
