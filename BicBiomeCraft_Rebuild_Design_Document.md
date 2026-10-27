# BicBiomeCraft Rebuild: Design Document

> **Living document, updated 2026-09-17 (local save/reload validation).** Primary target: **NeoForge 1.21.1**. Read [Part 14: Current Architecture and Validation](#part-14-current-architecture-and-validation) for the current system and test results. Earlier version-specific implementations, examples, and dated checklists remain as historical design records, not claims about the modern runtime.
>
> **Source-state boundary:** the reviewed September implementation/tests/build scaffold are now locally committed as `ef0504c` on `mc/1.21.1-neoforge` (pre-fix baseline `cd982c9`). The tested Strix workspace is retained. Changes have **not been pushed or propagated to other versions**. Its verified jar starts `1d65375f7d88`. Dynamic Height's separate local.4 serializer repair now passes the tested desktop save/reload/promotion path (2026-09-17); the user accepted the available validation as sufficient on 2026-09-17, with no further performance gate.

## Project Vision

Revive and modernize BicBiomeCraft, an ambitious Minecraft biome expansion mod from the 1.4/1.7 era, bringing it forward through Forge, Fabric, and NeoForge versions with a systematic incremental migration strategy. Rather than a ground-up rewrite, we pursue a version-by-version update approach that builds understanding of Minecraft's evolution while creating reusable migration documentation.

The rebuild prioritizes:
- **Modular, maintainable architecture** over the original's copy-paste patterns
- **Data-driven definitions** where the original used hardcoded classes
- **Behavioral abstraction** that survives Minecraft version changes
- **Incremental migration** rather than monolithic rewrite

---

## Part 1: Analysis of the Original Mod

### Source Material

The original V7.0 BicBiomeCraft reference is compiled `.class` material from archived releases (github.com/tung362/BicBiomeCraft), supplemented by the older PoisenFox 1.7.10 source. Do not confuse reconstructed source with original V7.0 source or silently substitute modern values for extracted behavior. [CONTENT_CATALOG.md](docs/CONTENT_CATALOG.md) records content provenance; changes to original values require explicit approval.

### What We Found

**Scale of Content:**
- 326 total classes in the mod
- 54 biome classes (BiomeGen*): 41 active + 13 dead-code (never registered)
- 89 item classes (Item*)
- 54 block classes (Block*)
- 52 entity classes (Entity*)
- Multiple world generators (WorldGen*)
- Rendering classes (Render*)

**Biome ID Reality Check:**

V7.0 registered **165 unique biome IDs** by repeating each active biome class across M/MM/MS/D terrain-layer prefixes — the same class instance at multiple IDs with different height parameters. The "220+" marketing claim counted all array slots including these prefix duplicates. The actual number of unique visual biome types was ~41. The 13 dead-code BiomeGen classes (see "Completing the Dead Code" in Part 3) were compiled into the mod but never wired into the registration arrays.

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

Ten tree color families:
- Tung, Nether, Glass, Purple, White, Yellow — custom log/leaf textures with normal, huge, and shrub variants
- Blue, Green, Orange, Red — tinted vanilla oak textures via `colorMultiplier()` (NORMAL shape; huge/pillar/triangle derived at runtime via `combineShapeAndColor()`). BLUE_NORMAL uses tint 0x4488FF; GREEN_NORMAL uses tint 0x66CC00.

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
| 1.20.1 Forge / Fabric / NeoForge | Existing migrated branches/workspaces | Multi-noise biome injection and modern zone consensus |
| 1.21.1 NeoForge | Primary target; migration completed June 18 | Mojang mappings, Java 21, networking/API port; full RTF + DH + Iris/Sodium stack exercised |
| 1.21.2 | Not started; deliberately deferred June 19 | Broad renderer/model/item/recipe API changes without a then-needed stack benefit |

**Key Insight: Design for the Cliffs**

The architecture we build in 1.7.10 should anticipate the three cliffs:

1. **1.8 Rendering Cliff**: Separate rendering logic into its own layer that can be rewritten without touching gameplay code
2. **1.13 Flattening Cliff**: Use string-based IDs from the start (`"bicbiome:skinkium_ore"`) even though 1.7 uses numeric IDs internally; the translation happens in a registration layer
3. **1.18 World Gen Cliff**: Isolate biome behavior into factories that can be completely reimplemented without changing biome definitions

---

## Part 3: Architectural Decomposition

> **Version scope:** the June 1.7.10 implementation targeted its legacy Java/API constraints; that does not describe modern branches. NeoForge 1.21.1 compiles with a Java 21 toolchain, with Gradle launched on JDK 17 in the verified Strix build. Older snippets and class names below are version-specific examples. Part 14 identifies the current ownership and generation paths.

### The Core Insight: Three Axes of Variation

The implemented architecture separates three independent axes of variation, each handled by its own system:

**Axis 1 — Behavioral (BiomeType):** How a biome works — terrain shape, tree density, mob spawning. A Jungle behaves differently from a Grassland. This requires different code and a registered biome ID.

**Axis 2: Zone (ZoneType via persisted ownership):** Sub-biome behavior inside a registered biome. Modern branches use Voronoi seeding plus same-archetype neighbor consensus, not a shared global color-noise index. The September 1.21.1 candidate corrects ownership to `(chunk, archetype)` so different biomes sharing a chunk do not inherit the first column's zone. Surface, trees, runtime tint, and spawn consumers must request the appropriate archetype.

**Axis 3: Terrain (BicTerrainNoise):** Position-based terrain shaping, separate from zone identity. The historical 1.7.10 implementation uses `BicWorldType`/`BicChunkProvider`; modern 1.21.1 injects into the NoiseRouter's final density and has been tested with RTF.

Visual and behavioral coherence comes from agreeing on the zone assignment. Biome-prevalence simplex noise, terrain noise, and local surface/hybrid blend noise have different roles; they are not one shared authoritative zone field.

### Sub-Biome Zone System (IMPLEMENTED)

Within every registered biome ID, the `ZoneType` enum determines what actually exists at each position:

```java
public enum ZoneType {
    // Cosmetic zones — tung_grass surface with distinctive grass/foliage color
    TUNG,           // tung grass surface, standard mobs, Tung trees
    PURPLE,         // tung surface, Purple trees
    WHITE,          // tung surface, White trees
    YELLOW,         // tung surface, Yellow trees
    BLUE,           // tung surface, tinted blue trees (colorMultiplier)
    GREEN,          // tung surface, tinted green trees (colorMultiplier)
    ORANGE,         // tung surface, tinted orange trees (colorMultiplier)
    RED,            // tung surface, tinted red trees (colorMultiplier)
    // Exotic zones — non-tung surface
    NETHER,         // netherrack/soul_sand surface, nether mobs, fire, Nether trees
    GLASS,          // glass/bookshelf surface, Glass trees
    CRYSTAL,        // quartz surface, peaceful (no hostile mobs)
    MUSHROOM,       // mycelium surface, mooshrooms, peaceful
    // Hybrid zones — mixed tung + exotic surface
    NETHER_HYBRID,  // 65% tung, 35% netherrack; reduced fire; both mob types
    GLASS_HYBRID,   // 70% tung, 30% glass
    CRYSTAL_HYBRID, // 65% tung, 35% quartz; NOT peaceful (hybrids allow hostiles)
    MUSHROOM_HYBRID // 60% tung, 40% mycelium; mooshrooms but NOT peaceful
}
```

**Historical initial implementation:** chromatic palette indices from `ChromaticColorProvider` were mapped to zones and shared by the consumers below. This noise-selector design was later rejected (Part 12). Current `ZoneResolver` provides weighted Voronoi seed selection and local blend/hybrid helpers; persisted ownership is authoritative. The following legacy method names are retained for migration traceability:
- `ParameterizedBiome.getBiomeGrassColor()` — grass color
- `ParameterizedBiome.getBiomeFoliageColor()` — foliage color  
- `ParameterizedBiome.decorate()` — tree family selection (trees match surrounding color)
- `SubBiomeSpawnHandler` — mob spawn filtering (nether mobs only in NETHER zones)
- Terrain decorator — fire placement (only in NETHER zones)
- Surface builder — block type (netherrack in NETHER, glass in GLASS, etc.)

The original color × biome-type cross-product is represented by 36 registrations (19 base + 17 terrain variants) and 16 internal zone types, rather than separately registered color biomes.

### Custom World Type and Terrain (historical 1.7.10 implementation)

The next three paragraphs describe the legacy implementation and its then-future coremod goal. In NeoForge 1.21.1, biome injection is handled by BiomeInjectionFix and terrain injection by `TerrainNoiseInjector`; selecting a legacy `BicWorldType` is not the modern prerequisite.

`BicWorldType` is registered as "BicBiomeCraft" world type in the world creation GUI. When selected, it provides `BicChunkProvider`, which uses `BicTerrainNoise` to vary terrain height per-position rather than using static biome `rootHeight`/`heightVariation` fields. This gives smooth height transitions — flat valleys blending into rolling hills to dramatic peaks — all within a single biome registration.

Players using a Default or other world type still get BicBiomeCraft biomes (registered globally via BiomeManager) but terrain uses the static profile values from the biome instance.

> **Coremod Note (future priority):** The current approach requires the player to manually select the "BicBiomeCraft" world type, which breaks modpack compatibility (other mods or default generation may be selected). A future coremod could inject `BicTerrainNoise` into any world type's chunk provider without requiring explicit selection. This is a priority for cross-mod compatibility, particularly for MC Eternal 2 packs.

### Biome Registration: 19 + 17 = 36 Total IDs

Rather than the original 165 registered IDs, the rebuild registers:
- **19 base biome IDs** — one per behavioral archetype (SURFACE terrain profile)
- **17 hills variants** — one per archetype that supports hills (HILLS terrain profile)
- **Geometric biomes** (Pillar, Triangle) are intentionally flat — no hills variant
- Total: **36 biome IDs**, well under the 256-ID limit

The 19 archetypes are: Grassland, Jungle, Mega Jungle, Forest, Swamp, Hills, Mountain, Desert Mountain, Geometric Pillar, Geometric Triangle, Death, Island, Meadow, Savanna, Wasteland, Glacier, Rainforest, All Trees, Winter.

### TerrainProfile: The Terrain Axis

TerrainProfile captures the M/MM/MS/D prefix system from V7.0 as clean named profiles:

```java
public record TerrainProfile(
    String id,           // "surface", "hills"
    float baseHeight,
    float heightVariation,
    String displaySuffix
) {}
```

In the current implementation, each archetype registers:
- `TerrainProfile.SURFACE` (baseHeight 0.1, heightVariation 0.3) — base weight 10
- `TerrainProfile.HILLS` (baseHeight 0.2, heightVariation 1.7) — weight 5 (less common)
- `TerrainProfile.ISLAND` (baseHeight -0.8, heightVariation 0.3) — used by ISLAND archetype; generates below-sea-level terrain matching V7.0's `BiomeGenTungFIsland`

### F3 Debug Overlay (version-specific implementations)

The descriptions below record the legacy API and packet flow. The September 1.21.1 candidate uses read-only archetype-aware zone resolution, actual-position biome sampling rather than fixed Y=64, and protocol-2 revisioned sparse snapshots on a bounded server tick scan. Rendering and overlay reads never create ownership. See Part 14 for current sync behavior.

`SubBiomeOverlay` hooks the `RenderGameOverlayEvent.Text` event to append sub-biome zone info to the F3 debug screen left column:

```
Sub-biome: Nether Jungle [FIRE] [NETHER MOBS]
Terrain: h=0.20 v=1.70
```

The display name is built by replacing the "Tung" prefix in the archetype name with the current zone type name. For TUNG zones, the definition's `ColorScheme` display name is used instead of "Tung", so the label matches what the player actually sees (e.g., "Purple Forest" when the definition has ColorScheme.PURPLE). A zone tag like `[Tung]` or `[Nether]` is always appended after the sub-biome name. The terrain line shows live `BicTerrainNoise` values at the player's position.

Sky color also varies by zone — `getSkyColorByTemp()` resolves the player's current zone via `resolveZone()` and returns the zone-specific `BiomeDefinition`'s `skyColor()` via `forZone()` lookup, with an `FMLCommonHandler` side check to avoid touching `Minecraft.getMinecraft()` on the server. This recovers the original V7.0 behavior where each color variant had its own sky color.

`SubBiomeOverlay` reads `ZoneStorage.getOrAssignZone()` directly — it does not scan blocks or use grass-color tiebreaking. Zone assignments are pushed from server to client via a one-way packet system: `ZoneSyncEventHandler` listens for `ChunkWatchEvent.Watch` on the server and sends a `ZoneSyncMessage` to the watching player; `ZoneSyncHandler` on the client writes the received zone into the client's `ZoneStorage`. The F3 display therefore reflects the server's authoritative zone decision.

### Structure Spawning Integration (IMPLEMENTED)

Vanilla structures spawn in BicBiomeCraft biomes via biome list injection:

- **Jungle temples** spawn in JUNGLE, MEGA_JUNGLE, RAINFOREST, and ALL_TREES biomes. `BicScatteredFeature` extends `MapGenScatteredFeature` and overrides `getStructureStart()` to select the correct structure type (jungle pyramid, desert pyramid, or witch hut) based on `BiomeType` rather than vanilla biome instance checks.
- **Witch huts** spawn in SWAMP biomes.
- **Villages** spawn in GRASSLAND, MEADOW, SAVANNA, and HILLS biomes. Added to `MapGenVillage.villageSpawnBiomes` during registration.

Biomes excluded from structures: DEATH, GLACIER, WINTER, ISLAND, MOUNTAIN, FOREST, WASTELAND, GEOMETRIC_PILLAR, GEOMETRIC_TRIANGLE — these are either too exotic, too dense, or not flat enough for vanilla structures.

`BicScatteredFeature.addBiomesToList()` uses reflection to access `MapGenScatteredFeature`'s private `biomelist` field. `BicScatteredFeature.BicStart` is registered with `MapGenStructureIO.registerStructure()` for NBT serialization.

### BiomeDictionary and OreDictionary Integration (IMPLEMENTED)

All registered biomes are automatically tagged via `BiomeDictionary` in `ModBiomes.tagBiomes()`. Each `BiomeType` maps to appropriate `Type` values:

| BiomeType | BiomeDictionary Tags |
|-----------|---------------------|
| JUNGLE, MEGA_JUNGLE | JUNGLE, HOT, WET, DENSE |
| FOREST, ALL_TREES | FOREST, DENSE, LUSH |
| GLACIER, WINTER | COLD, SNOWY |
| DEATH | HOT, DRY, WASTELAND, SPOOKY |
| SWAMP | SWAMP, WET |
| etc. | ... |

OreDictionary registration is handled in `ModDictionaries`, tagging ore blocks and ingots with standard `ore:*` and `ingot:*` names for inter-mod compatibility.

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
    TUNG(0x99FFFF, "Tung"),
    NETHER(0xFF0000, "Nether"),
    GLASS(0x0033FF, "Glass"),
    PURPLE(0xCC33FF, "Purple"),
    WHITE(0xFFFFFF, "White"),
    YELLOW(0xFFFF00, "Yellow"),
    DEAD(0xFF0000, "Death"),
    CHROMATIC(-1, "Chromatic");  // isDynamic() == true; color from ChromaticColorProvider
    
    // baseColor: fixed hex color for this scheme (-1 = dynamic/position-based)
    // displayName: human-readable name for debug display
}
```

> **Historical plan.** This snippet lists the six wood-type colors (which have real log/leaf textures) and left the grass-tint colors (Blue, Green, Orange, Red) to CHROMATIC. The first data commit already shipped all 12 schemes, and the next day the grass-tint colors became their own zones with tinted-oak trees. CHROMATIC now colors only the rainbow `ALL_TREES` biome, which since October 2026 rolls a single TUNG zone so the palette is not duplicated by fixed-color zones. See `ColorScheme.java` and Part 12.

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

### Completing the Dead Code

The original mod had 13 BiomeGen classes that were compiled but never registered: BiomeGenBlueGrass, BiomeGenGreenGrass, BiomeGenOrangeGrass, BiomeGenPurpleGrass, BiomeGenRedGrass, BiomeGenYellowGrass, BiomeGenBlueJungle, BiomeGenGreenJungle, BiomeGenOrangeJungle, BiomeGenPurpleJungle, BiomeGenRedJungle, BiomeGenYellowJungle, and BiomeGenSwamp. These are clearly intended as color × biome-type cross products that were never wired up.

In the rebuild, these don't need to be separate classes at all — they're exactly what the ChromaticColorProvider handles automatically. By using position-derived color noise, we get not just these 13 variants but infinite smooth color variation across all biome types. The dead code becomes a design validation: the original author wanted this content, our architecture delivers it inherently.

BiomeGenSwamp is a special case: it exists as dead code alongside the active BiomeGenTungGSwamp, suggesting the author intended a generic swamp at some point. The rebuild captures this as `BiomeType.SWAMP` with a default color scheme, making the intent explicit.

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
| BLUE | 0x0000FF | 0x0000CC | Blue trees (tinted oak) | Cool blue tint; uses colorMultiplier |
| GREEN | 0x00FF00 | 0x00CC00 | Green trees (tinted oak) | Vibrant green; uses colorMultiplier |
| RED | 0xFF0000 | 0xCC0000 | Red trees (tinted oak) | Aggressive red; uses colorMultiplier |
| ORANGE | 0xFF8800 | 0xCC6600 | Orange trees (tinted oak) | Warm orange; uses colorMultiplier |

### Proposed Biome Registration

Each behavioral biome type gets registered with multiple terrain profiles. With 10-15 behavioral types and 4 standard terrain profiles, the total comes to approximately 40-60 biome IDs — compared to V7.0's 165 registered IDs (and the "220+" marketing claim that counted all array slots including prefix duplicates). Still well within the 256-ID limit.

Note: the dead-code color variants (Blue/Green/Orange/Purple/Red/Yellow Grass and Jungle) will be implemented through the ChromaticColorProvider system — completing content the original author planned but never finished (see "Completing the Dead Code" below).

```
// Each entry below is registered once per terrain profile (SURFACE, ELEVATED, HILLS, SHALLOW)
// e.g. bicbiome:chromatic_grassland, bicbiome:chromatic_grassland_elevated, etc.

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

The player experiences the same visual diversity (seeing blue, green, red, purple, etc. variants across varying terrain heights) but we use ~40-60 biome IDs instead of 165. The "220 biomes" marketing claim becomes "~12 biome types × 4 terrain profiles with infinite color variation."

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
    float branchChance,
    int tintColor       // 0 = no tint (custom texture); nonzero = vanilla oak texture + colorMultiplier()
) {}
```

**Tinted tree blocks (2026-06-04):** When `tintColor != 0`, `ParameterizedLogBlock` uses `log_oak`/`log_oak_top` textures and returns `tintColor` from `colorMultiplier()`. `ParameterizedLeafBlock` uses `leaves_oak` texture similarly. Both override `getRenderColor()` for inventory display. This allows new color families (BLUE, GREEN, ORANGE, RED) to reuse vanilla oak textures with a color overlay, reducing custom texture count. Huge/pillar/triangle variants are derived at runtime via `combineShapeAndColor(TUNG_HUGE, normalDef)` rather than requiring per-color shape definitions.

---

## Part 6: Implementation Phases

> **Historical roadmap and June phase records.** Dates, completion labels, source-level restrictions and example counts in this part apply to the original refactor and early migrations. Do not read the 1.8.9 phase below as the next current migration; NeoForge 1.21.1 is already the primary target. Current tested/pending status is in Part 14.

### Phase 0: Repository & Reference Setup

> **STATUS: COMPLETE**
>
> - Git repo initialized
> - Design doc frozen as original reference
> - PoisenFox 1.7.10 cloned as reference implementation
> - V7.0 decompiled with CFR decompiler

### Phase 1: Environment Setup & Original Analysis (Week 1-2)

> **STATUS: COMPLETE**
>
> - V7.0 fully decompiled — 327 .java files via CFR
> - Complete content catalog at `docs/CONTENT_CATALOG.md`
> - 220 biome mystery solved: 165 unique IDs from 41 classes via M/MM/MS/D terrain-layer prefix registration
> - All material stats, entity parameters, staff/projectile systems extracted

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

> **STATUS: COMPLETE**
>
> - 19 Java files in `com.bicbiomecraft.data`, zero Minecraft imports
> - 54 BiomeDefinitions (41 active + 13 dead code completed)
> - 8 MaterialDefinitions with exact extracted values
> - TreeDefinitions (10 color families; 6 custom-texture + 4 tinted-oak)
> - 12 TurretDefinitions, 12 StaffDefinitions, 14 ProjectileDefinitions, 6 EntityDefinitions
> - All records include `consolidatedFrom` provenance fields
> - Data layer compiles standalone with `javac` — no Minecraft dependency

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

> **STATUS: COMPLETE**
>
> - 8 interface files in `com.bicbiomecraft.api`
> - IColorProvider, IBiomeFactory, IBlockFactory, IItemFactory, IEntityFactory, ITreeGenerator, IBiomeBehavior, IModRegistry

**Goals:**
- Define factory interfaces (IBiomeFactory, IBlockFactory, IItemFactory, etc.)
- Define behavior interfaces (IBiomeBehavior, ITreeGenerator, etc.)
- Design registration abstraction

**Deliverables:**
- Complete `api/` package with all interfaces
- Interface documentation explaining version-boundary expectations
- Generic type design that allows version-specific return types

### Phase 4: 1.7.10 Implementation (Week 4-6)

> **STATUS: COMPLETE**
>
> **Key architectural additions since Phase 3:**
> - `ZoneType` enum (16 types in 3 logical groups: 8 cosmetic / 4 exotic / 4 hybrid) — sub-biome zone types; `colorScheme` is a constructor field
> - `ZoneResolver` — maps chromatic palette indices to ZoneType via shared noise
> - `BicWorldType` — custom "BicBiomeCraft" world type in world creation GUI
> - `BicChunkProvider` — per-position terrain height via `BicTerrainNoise` (instance initializer bug fixed — now in constructor)
> - `BicTerrainNoise` — noise-driven rootHeight and heightVariation blending (`>> 16` hash bug fixed)
> - `SubBiomeOverlay` — F3 debug overlay; reads `ZoneStorage` directly (server-synced via `ZoneSyncMessage`)
> - `ZoneSyncMessage` / `ZoneSyncHandler` / `ZoneSyncEventHandler` — one-way server→client zone packet system
> - `SubBiomeSpawnHandler` — filters mob spawns by zone; tiered nether spawns (ghasts in pure NETHER only, pigmen+magma cubes in NETHER_HYBRID, none elsewhere); peaceful zones suppress all hostiles
> - `BiomeDefinitions.forZone(BiomeType, ZoneType)` — zone-specific decoration rates (data layer lookup; explicit `ZONE_VARIANTS` table since October 2026)
> - `ModDictionaries` — BiomeDictionary and OreDictionary registration
> - `ModBiomes` — 19 base + 17 hills variants = 36 registered biome IDs; BiomeDictionary tagging
> - `BicScatteredFeature` — jungle temples, witch huts in our biomes; villages in open biomes via `MapGenVillage.villageSpawnBiomes` injection
> - Full parameterized item/tool/armor/projectile/staff suite
> - 6 entity classes (Ninja, TungBoss 5000 HP, TungMonster, TungSoulEater, TungTurret, Wonderer)
> - Turret model (`ModelTurret`) and renderers
>
> **Code review fixes (2026-06-04):**
> - `ParameterizedLeafBlock`: flame/smoke particles now nether-only (was all leaves); `IShearable` interface added for shear harvesting; duplicate metadata write in `beginLeavesDecay` removed
> - `ParameterizedArmor`: texture domain fixed (`bicbiome:` → `bicbiomecraft:`); `ArmorMaterial` cached to prevent duplicate enum creation per slot
> - `EntityTungTurret`: single entity registration (was 12× same class overwriting Forge classMap); definition restored from NBT via `TurretDefinitions.byId()` on world load
> - `EntityTungBoss`: `IBossDisplayData` implemented for health bar; `moveEntityWithHeading` overridden for proper gravity-free flying
> - `EntityTungSoulEater`: same `moveEntityWithHeading` gravity fix
> - `EntityWonderer`: disguise mechanic fixed — `followRange` reduced from 30 to 5 blocks, `EntityAIHurtByTarget` added for retaliation; now passive until player is within 5 blocks or attacks first
> - Dead code removed: `SubBiomeOverlay` block-scanning remnants, `BicTerrainNoise` unused interpolation variables, `ClientProxy` unregistered projectile renderer
>
> **Surface block corrections (2026-06-04):**
> Cracked V7.0 obfuscation mapping (`alf.X` → Block ID) via cross-reference of known blocks:
> - Wasteland surface: `alf.T` = sandstone (ID 24), not a custom block
> - Desert Mountain surface: `alf.H` = sand (ID 12), not a custom block
> - Glacier/Glass zone filler: `alf.aW` = ice (ID 79), not bookshelf (ID 47)
> Native surface substitution in `genTerrainBlocks` preserves biome-specific surfaces in tung-surface zones.
>
> **DESERT_MOUNTAIN promoted to own BiomeType (2026-06-04):**
> V7.0's BiomeGenTungDMountain was originally folded into MOUNTAIN but has distinct gameplay identity (sand surface, cacti, no rain, sparse trees). Now registered as its own biome in DESERT climate with CHROMATIC ColorScheme and warm-biased zone weights. 19 base + 17 hills = 36 IDs.
>
> **Data-driven biome config (2026-06-04):**
> `BiomeType` enum expanded to carry 7 configuration fields: `climateCategory`, `generationWeight`, `hugeTreeChance`, `baseTreeId`, `hillsProfile`, `zoneWeights`, `baseProfile`. Removed ~540 lines of switch statements from ZoneResolver, ModBiomes, ParameterizedBiome. Zone weight tables consolidated into `ZoneWeightTables.java`, `ZoneWeight` promoted to its own class. Adding a new BiomeType is now one constructor line.
>
> **Tree generation fixes (2026-06-04):**
> Pillar trees root through water to ocean floor. Triangle/shrub trees get soil check (no more floating trees). Ice removed from soil check (no trees on frozen rivers). Sand/sandstone added to soil check for desert biomes.
>
> **Bug fixes (2026-06-04, later session):**
> - `ZoneSyncHandler`: Removed `@SideOnly(Side.CLIENT)` annotation — caused dedicated server crash. Side restriction already handled by `registerMessage()`'s `Side.CLIENT` parameter.
> - Death biome fire generation: Non-zone biomes with netherrack surface now always place 24 fire attempts. Previously gated behind `zoneVariationEnabled` which is false for Death biomes.
> - Zone-specific tree count override: `savedTrees` in `decorate()` now gets overridden by `zoneDef.treesPerChunk()` so barren zones actually suppress trees.
> - Removed unused `blendColors()` method from `ParameterizedBiome`.
> - Death biome treesPerChunk reduced from 5 to 1 (V7.0 had 5, reduced for desolate feel). Flowers, grass, and clay also zeroed out to reinforce barren atmosphere.
>
> **Per-chunk tree density jitter (2026-06-04):**
> `decorate()` applies a +/-25% jitter to the base tree count each chunk (minimum +/-2), so vegetation density varies naturally per chunk instead of being uniform. For Death at base 1, this yields 0-3 trees per chunk. For Jungle at base 80, this yields roughly 60-100 trees. The jitter is applied after zone-specific overrides but before tree placement loops.
>
> **4 new cosmetic ZoneTypes added (2026-06-04): BLUE, GREEN, ORANGE, RED**
> - ZoneType enum reorganized into logical groups: cosmetic (8) / exotic (4) / hybrid (4) — ordinals not preserved (experimental, no saves to protect)
> - Each uses tung_grass surface with distinctive grass/foliage color
> - Tree families: blue/green/orange/red — each has a NORMAL TreeDefinition (BLUE_NORMAL tint 0x4488FF, GREEN_NORMAL tint 0x66CC00) using tinted vanilla oak textures via `colorMultiplier()`. ZoneType BLUE and GREEN tree families updated from "tung" to "blue"/"green" so they generate their own tinted trees instead of defaulting to Tung trees.
> - Blend families: BLUE→cold, GREEN→neutral, ORANGE+RED→warm
> - Total zone types: **16** (was 12)
>
> **Tinted tree block system (2026-06-04, new rendering approach):**
> - `TreeDefinition` gained `tintColor` field (int, 0 = no tint = custom texture)
> - `isTinted()` method — when true, blocks use vanilla oak textures with `colorMultiplier()` tint
> - `ParameterizedLogBlock`: if tinted, uses `log_oak`/`log_oak_top` textures + `colorMultiplier` returns `tintColor`
> - `ParameterizedLeafBlock`: if tinted, uses `leaves_oak` texture + `colorMultiplier` returns `tintColor`
> - Both override `getRenderColor()` for inventory display
> - Prototype for potentially migrating all tree colors to tinted vanilla textures later (texture pack compatibility)
> - Huge/pillar/triangle variants derived at runtime via `combineShapeAndColor()` — no per-color shape definitions needed
>
> **getHugeVariant() simplified (2026-06-04):**
> - No longer uses per-color HUGE lookup table (`getHugeVariantByLogId` removed)
> - Uses `combineShapeAndColor(TUNG_HUGE, normalDef)` — any color gets huge variant automatically
> - Shape eligibility: only NORMAL shape with `minHeight >= 5`
>
> **3 BiomeDefinition ColorScheme remaps (2026-06-04):**
> - TUNG_SLAND: TUNG→NETHER (barren grassland in nether zones, `trees=-999`)
> - TUNG_FHILLS: PURPLE→TUNG (default forest variant for tung zones)
> - SBIG_JUNGLE: TUNG→GREEN (vanilla-style jungle in green zones)
>
> **Weight table rebalancing (2026-06-04):**
> - All tables rebalanced with TUNG at ~50% for Tung-dominant archetypes (was 81-85%)
> - 4 new zone types added to all relevant weight tables
> - MEGA_JUNGLE TUNG dropped to 12% (designed for full diversity)
> - ALL_TREES: nearly even distribution across all 16 zone types
>
> **Totals (2026-06-04):**
> - Zone types: **16** (8 cosmetic + 4 exotic + 4 hybrid)
> - ColorSchemes mapped to zones: **10** (TUNG, NETHER, GLASS, PURPLE, WHITE, YELLOW, BLUE, GREEN, ORANGE, RED)
> - Unmapped ColorSchemes: DEAD, CHROMATIC (special-purpose, intentionally not zone types)
>
> **Code review + rebalancing (2026-06-04, later session):**
> - `treesPerChunk` save-restore bug fixed in `decorate()`: separated `savedTrees` (original for restore) from `zoneTrees` (zone-specific for tree loop) to prevent decorator field drift between chunks
> - `ZoneType.grassColor` field added (8th constructor parameter): grass rendering color distinct from `ColorScheme.baseColor()`, enabling simplified `getColorForZone()` — 5-line method replaces 14-case switch
> - Exotic zone weights halved across all weight tables: nether averages 5% (was ~12%), glass averages 3.4% (was ~10%). Glass consistently rarer than nether. DEATH and GLACIER unchanged (dedicated exotic biomes)
> - DEATH biome generation weight reduced from 6 to 1: now 2.8% of DESERT pool (was 11.5%). Hellscape is a rare discovery, not a common encounter
> - Snowlands snow fix: SWINTER temperature 0.8→0.0, enableSnow false→true (V7.0 bug — "Snowlands" in ICY category had no snow)
> - F3 overlay shows zone tag `[ZoneName]` after sub-biome name; TUNG zones show definition's ColorScheme name instead of "Tung" so label matches visual reality
> - Entity fixes: Ninja targets specific mob classes (not all EntityMob), Turret checks isDead + line-of-sight, Boss/SoulEater use ghast death sound, TungMonster no longer falsely documented as flying
> - Null-return warnings added to ModBlocks.get(), ModItems.get(), ModRecipes (6 sites), ModWorldGen (2 sites)
> - Stale comments fixed in ModBiomes.java (pool totals, DEATH weight, biome ID counts)
> - Part 13 added: Deferred Work Items (projectiles, zone decoration gaps, Penium Portal, staff effects)
>
> **Code review fixes (2026-06-04, second review session):**
> - `ZoneResolver.java`: Replaced `Math.floorDiv()` (Java 8 API) with manual floor division for Java 6 source compliance
> - `BiomeDefinitions.java`: 12 dead-code definitions (BLUE_GRASS through YELLOW_JUNGLE) referenced phantom surface blocks (`bicbiome:blue_grass`, etc.) that were never registered in ModBlocks. Changed to `"bicbiome:tung_grass"` — these are cosmetic zones that use tung grass surface anyway
> - `ParameterizedTreeGenerator.java`: Added `packed_ice` to `isReplaceable()` so trees grow through crystal zone surfaces. Removed `bookshelf` from `isSoilBlock()` (was a bug — bookshelf should not be plantable soil)
> - `ZoneWeight.java`: Fields changed from package-private non-final to `private final` for consistency with all other data layer classes
> - `ModWorldGen.java`: Biome-gated ores (Whlopmore, Crevbura, Penoium) checked `biomeName.startsWith("BiomeGenTNether")` which never matched rebuild biome names — these ores never spawned in overworld. Fixed to use `instanceof ParameterizedBiome` with `type == DEATH`
> - `BiomeDefinitions.TUNG_BASE`: Temperature raised from 0.0 to 0.9 — V7.0 had 6 climate variants (base=0.0, Desert=2.0, Hot=2.0, Cold=0.1, Forest=0.7, DaFuck=2.0); consolidation picked the coldest, causing all grassland water to freeze. 0.9 is representative for the merged definition
> - `BiomeDefinitions.TUNG_WLAND`: treesPerChunk reduced from 20 to 1, flowers zeroed, dead bushes bumped to 5 — V7.0's 20 trees made "Wasteland" look like a forest on sandstone
>
> **Code review + per-biome grass colors (2026-06-04, third review session):**
> - `BiomeDefinition.grassColor` field added: each definition now carries its V7.0 original foliage color as a dedicated int field (-1 = use ColorScheme fallback). Decouples visual identity from zone-type mapping.
> - `getColorForZone()` rewritten with 3-tier fallback: grassColor → ColorScheme.baseColor() → zone.grassColor(). Each archetype shows its original V7.0 color in TUNG zones (meadow=dark green 0x006600, jungle=blue-cyan 0x24ADDC, mountain=magenta 0xFF00FF, savanna=dark red 0x990000, etc.)
> - `ChromaticColorProvider.sampleNoise()` replaced with bilinear-interpolated grid noise for smooth color gradients instead of per-block speckle. Palette rebalanced: removed warm-heavy bias (Brown-Red, Deep Orange), added Teal and Copper for true rainbow distribution.
> - TUNG zone weight reduced ~8-10% across 5 weight tables (TUNG_DOMINANT 53%→43%, FOREST 48%→40%, SWAMP 52%→44%, WASTELAND 48%→40%, WINTER 40%→33%). Freed weight redistributed to cosmetic zones for more color diversity.
> - `resolveEntityClass()` refactored from hardcoded if-chain to static `Map<String, Class>` populated at class load
> - `shouldEnableZoneVariation()` simplified to one-line expression
> - `genTerrainBlocks` hot path: eliminated per-column Block[] allocation via instance `blockBuffer` field; `getBlocksForPosition`/`getBlocksForZone` → `fillBlocksForPosition`/`fillBlocksForZone`
> - `BiomeDefinitions.ensureZoneIndex()`: thread-safe lazy init via double-checked locking with volatile
> - `getDefinitionTreeFamily()`: added blue/green/orange/red prefix recognition
> - Biome name deduplication: hills variant no longer appends "Hills" suffix when displayName already ends with it ("Tung Hills Hills" → "Tung Hills")
> - TUNG_GHILLS treesPerChunk bumped 0→3 (scattered trees on hillsides; V7.0 "default" was non-zero)
> - Dead `wasStored` variable removed from genTerrainBlocks
> - Design doc Part 13: added Entity Class Resolution and Nether Ore Generation deferred items
>
> **Code review fixes (2026-06-04, fourth review session):**
> - `TerrainProfile.ISLAND` added (baseHeight -0.8, heightVariation 0.3) matching V7.0's `BiomeGenTungFIsland`. `BiomeType` gained a `baseProfile` field (7th constructor parameter) — all archetypes use `TerrainProfile.SURFACE` except ISLAND which uses `TerrainProfile.ISLAND`. `ModBiomes` reads `def.type().baseProfile()` instead of hardcoded `TerrainProfile.SURFACE`. Island biome now generates actual below-sea-level island terrain.
> - `ZoneStorage` zone data now serialized as zone names (semicolon-delimited string in `"zoneNames"` NBT key) instead of ordinal integers. `readFromNBT` reads names first, falls back to legacy ordinal `"zone"` array for pre-existing saves. Enum reordering no longer corrupts saved zone data.
> - `ZoneStorage.getOrAssignZone()` and `floodFillZone()` now use `ConcurrentHashMap.putIfAbsent()` instead of `containsKey()`+`put()`, closing the TOCTOU race condition gap. First writer wins if two threads race to assign the same chunk.
> - `TreeDefinitions` gained a static `BY_ID` HashMap and `byId(String)` method. `ParameterizedBiome.resolveTreeDefinition()` uses the map instead of linear scan of `TreeDefinitions.ALL` (called up to 100 times per chunk in dense biomes), making tree lookup O(1).
>
> **Code review fixes (2026-06-04, fifth review session — full codebase audit):**
> - **CRITICAL: ZoneStorage flood-fill was a no-op.** The seed chunk was pre-stored via `putIfAbsent` before `floodFillZone()`, so when the BFS dequeued it, the `containsKey` guard hit `continue` before reaching the neighbor-enqueuing code — the queue emptied immediately. Zone coherence relied entirely on Voronoi cells being large enough. Fixed: the BFS now recognizes `startKey` specially, skipping the containsKey guard for it so it propagates to cardinal neighbors, while all other pre-stored chunks are still treated as foreign region boundaries.
> - `ClientProxy`: Registered `RenderProjectile` for `EntityTungFireball` — boss fireballs were invisible (renderer class existed but was never registered).
> - `ParameterizedIngot`: Added `wakadewia` to the crystal texture suffix check — original `WawokiniumCrystal` was mapping to `wakadewiaingot` instead of `wakadewiacrystal`.
> - `BicTerrainNoise`: Added `getTerrainValues(seed, x, z, float[2])` — single noise sample returns both rootHeight and heightVariation. `BicChunkProvider`'s inner sampling loop (625 calls per chunk) and `SubBiomeOverlay` now use the combined call instead of two separate `getRootHeight`/`getHeightVariation` calls.
>
> **Result:** Mod compiles, loads, and runs in Minecraft 1.7.10 with Forge 10.13.4.1614. All biomes generate with correct surfaces; 16 zone types active with correct trees/decoration; F3 overlay shows server-authoritative zone; items craftable. Boss displays health bar. Turret variants persist across saves. Tiered nether mob spawns. Data-driven biome configuration. Tinted tree block system for new cosmetic zones. 252 unique biome x zone combinations from 36 registered IDs. Island biome generates below-sea-level terrain. Flood-fill zone coherence now actually propagates across contiguous biome regions. Mod is close to original V7.0 author's intent with targeted corrections.

**Goals:**
- Implement all factories for 1.7.10
- Create parameterized content classes (ParameterizedBiome, ParameterizedSword, etc.)
- Implement behavior classes for each BiomeType
- Implement tree generators
- Build registration system

**Deliverables:**
- Complete `impl/v1_7_10/` package ✓
- Working mod that loads in 1.7.10 ✓
- All biomes generating ✓
- All items/blocks functional ✓
- All trees spawning correctly ✓
- Sub-biome zone system (ZoneType + ZoneResolver) ✓
- Custom world type (BicWorldType + BicChunkProvider) ✓
- F3 debug overlay (SubBiomeOverlay) ✓
- BiomeDictionary and OreDictionary integration ✓
- ~70 total implementation files (vs 300+ in original) ✓

### Phase 5: Testing & Parity Verification (Week 6-7)

> **STATUS: NEXT**

**Goals:**
- Compare refactored mod against original
- Verify visual appearance matches original (zone colors, tree placement, surface blocks)
- Verify gameplay behavior (mob spawns in correct zones, fire in Nether zones, items craftable)
- Verify zone transitions feel natural (~100-block scale, smooth boundaries)
- Document any intentional deviations from V7.0

**Deliverables:**
- Test world comparisons (screenshots, behavior verification)
- Parity report documenting any differences
- Bug fixes for any discrepancies
- Verification that BiomeDictionary tags work correctly with other mods (e.g. Thaumcraft, Pam's)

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

### Subsequent Phases

Continue the pattern:
- **1.8.9 → 1.12.2**: Incremental, document each change
- **1.12.2 → 1.13+**: Major effort (The Flattening), likely several weeks
- **1.13 → 1.18**: Incremental until world gen cliff
- **1.18+**: Major world gen reimplementation

---

## Part 7: File Structure

> **Legacy reference layout.** Modern NeoForge implementation classes are under `com.bicbiomecraft.impl`, not the historical `impl/v1_7_10` example tree. Part 14 and the workspace handoff describe the current files; historical file counts are not a current inventory.

```
bicbiomecraft/
├── src/main/java/com/bicbiomecraft/
│   ├── data/                           # DATA LAYER - No MC imports (Phase 2 COMPLETE)
│   │   ├── BiomeDefinition.java
│   │   ├── BiomeDefinitions.java       # 54 biomes (41 active + 13 dead code)
│   │   ├── BiomeType.java
│   │   ├── ColorScheme.java
│   │   ├── ZoneType.java               # 16 zone types (8 cosmetic / 4 exotic / 4 hybrid) with colorScheme constructor field
│   │   ├── ZoneBlendResult.java        # Zone boundary blend compatibility result
│   │   ├── ZoneResolver.java           # Maps palette indices to ZoneType
│   │   ├── TreeShape.java
│   │   ├── SpecialEffect.java
│   │   ├── MaterialDefinition.java
│   │   ├── MaterialDefinitions.java    # 8 materials, exact extracted values
│   │   ├── TreeDefinition.java
│   │   ├── TreeDefinitions.java        # Trees (10 color families × shapes; 4 new colors use tinted vanilla oak)
│   │   ├── TerrainProfile.java
│   │   ├── EntityDefinition.java
│   │   ├── EntityDefinitions.java      # 6 entity definitions
│   │   ├── StaffDefinition.java
│   │   ├── StaffDefinitions.java       # 12 staff definitions
│   │   ├── TurretDefinition.java
│   │   ├── TurretDefinitions.java      # 12 turret definitions
│   │   ├── ProjectileDefinition.java
│   │   └── ProjectileDefinitions.java  # 14 projectile definitions
│   │
│   ├── api/                            # ABSTRACTION LAYER (Phase 3 COMPLETE)
│   │   ├── IColorProvider.java
│   │   ├── IBiomeFactory.java
│   │   ├── IBlockFactory.java
│   │   ├── IItemFactory.java
│   │   ├── IEntityFactory.java
│   │   ├── ITreeGenerator.java
│   │   ├── IBiomeBehavior.java
│   │   └── IModRegistry.java
│   │
│   ├── impl/                           # IMPLEMENTATION LAYER
│   │   ├── v1_7_10/                    # Key files (Phase 4 COMPLETE)
│   │   │   ├── ParameterizedBiome.java
│   │   │   ├── ModBiomes.java          # 19 base + 17 hills = 36 registered IDs
│   │   │   ├── ModBlocks.java
│   │   │   ├── ModItems.java
│   │   │   ├── ModEntities.java
│   │   │   ├── ModRecipes.java
│   │   │   ├── BicBiomeCraft.java      # Main mod class
│   │   │   ├── ZoneStorage.java        # WorldSavedData; chunk→zone persistence
│   │   │   ├── ZoneSyncMessage.java
│   │   │   ├── ZoneSyncHandler.java
│   │   │   ├── ZoneSyncEventHandler.java
│   │   │   ├── SubBiomeOverlay.java    # F3 debug overlay
│   │   │   ├── SubBiomeSpawnHandler.java
│   │   │   ├── BicChunkProvider.java
│   │   │   ├── BicTerrainNoise.java
│   │   │   └── BicWorldType.java
│   │   │
│   │   └── v1_8_9/ ... v1_18_2/       # Created during migration
│   │
│   └── color/                          # Color providers
│       ├── ChromaticColorProvider.java
│       ├── WarmColorProvider.java
│       ├── CoolColorProvider.java
│       └── FixedColorProvider.java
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
| Zone identity | Persisted ownership; Voronoi seeds + bounded consensus | Avoids separate color-biome registrations; candidate isolates archetypes within mixed chunks |
| Local blending | Bounded surface/hybrid noise, not zone authority | Preserve region identity without a global noise replacement |
| Item architecture | Parameterized by MaterialDefinition | One sword class handles all 8 materials; special effects driven by data |
| Block architecture | Separate registrations per tree type | Blocks need distinct textures; can't parameterize at render time |
| Tree generation | Parameterized generators + data definitions | Zone-aware families; candidate apportions mixed-chunk tree budgets by actual coverage |
| Data layer | No Minecraft imports | Ensures definitions survive any Minecraft version; pure portability |
| Factory interfaces | Generic return types | Allows version-specific types without changing interface |

---

## Part 9: Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Decompiled code is unreadable | Can't extract original parameters | Use bytecode analysis for values; test empirically in original mod |
| Behavior differences are subtle | Refactored mod doesn't feel the same | Extensive side-by-side testing; document differences explicitly |
| Version boundary or loader incompatibility | Migration stalls | Stop at the working boundary, document and resolve the issue; do not silently skip versions |
| Modern biome placement changes | Registered biomes do not generate | Verify actual source injection via BIF; biome modifiers alone do not add placement entries |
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

## Part 11: Coremod Integration Philosophy

> **Historical proposal, followed by modern status below.** The GenLayer/ASM design here belongs to the legacy migration. Modern 1.21.1 uses the standalone BiomeInjectionFix Mixin API plus BBC's prevalence wrapper, not the proposed GenLayer interception or the old JavaScript coremod. [BIOME_INJECTION_PLAN.md](docs/BIOME_INJECTION_PLAN.md) retains the earlier implementation history.

### The Problem with Additive Biome Registration

The current approach uses `BiomeManager.addBiome()` to ADD our biomes alongside vanilla biomes. This creates weight management complexity:
- Our biomes compete with vanilla biomes for placement
- Adding jungle-type biomes effectively doubles jungle frequency unless weights are carefully tuned
- Weight ratios must be recalculated any time vanilla or other mods change their biome pools
- In a modpack with multiple biome mods, the weight math becomes untenable

### The Better Approach: Biome Interception via Coremod

Instead of adding biomes to the pool, intercept vanilla biome placement and selectively REPLACE vanilla biomes with BicBiomeCraft variants:

- Vanilla controls ALL frequency/distribution — we don't add weight, we intercept
- When vanilla places a Jungle, we sometimes swap it for Tung Jungle (with full zone variation)
- When vanilla places a Forest, we sometimes swap it for Tung Forest
- The biome pool stays the same size — no doubling, no weight math
- A config controls the replacement probability (e.g., 30% of vanilla jungles become Tung Jungles)

This approach also enables:
- **Terrain height injection** — patch ChunkProviderGenerate to read our noise for ParameterizedBiome columns
- **Cross-mod compatibility** — works alongside BoP, Highlands, or any other biome mod's world type
- **Modpack-friendly** — one config value controls how much of the world is BicBiomeCraft vs vanilla

### Implementation Target

The coremod would patch two points:
1. **GenLayerBiome** — intercept biome ID selection and sometimes replace vanilla IDs with our IDs
2. **ChunkProviderGenerate.func_147423_a** — read terrain height from BicTerrainNoise for ParameterizedBiome columns

Both patches would be in a single coremod class, minimizing attack surface.

### Version Compatibility Note

Coremod/ASM approaches change significantly across MC versions:
- 1.7.10: Forge coremods via IFMLLoadingPlugin + ASM transformers
- 1.12.2: Similar but with different obfuscation mappings
- 1.13+: Mixins largely replace raw ASM (via MixinBootstrap or SpongeMixin)
- 1.16+: Mixins are standard; raw ASM is discouraged
- 1.18+: World gen is completely rewritten; biome placement uses a different system entirely

The coremod approach is most valuable for 1.7.10-1.12.2. For 1.18+, the data-pack driven world gen system may provide cleaner hooks without needing bytecode modification.

### Current Status

**Modern 1.21.1 status:** BiomeInjectionFix appends registered mod climate entries through a Mixin into `OverworldBiomeBuilder.addBiomes` and applies generic prevalence/family selection to `MultiNoiseBiomeSource` results. BBC supplies 36 entries and retains its own variant/shadow/reservation wrapper. The old `BiomeManager.addBiome()` list was not a working placement path on the affected modern Forge versions. Temperature/humidity/continentalness are data-driven; erosion/weirdness refactoring remains open. BBC's `TerrainNoiseInjector` changes final density separately. Runtime data/resource packs serve definitions; they are not the zone storage system.

June 18 simplex experiments affected biome prevalence and family allocation, not authoritative zone assignment. Do not use prevalence filtering as a blanket repair for missing section palettes: preserve already-generated biomes, or initialize genuinely missing biome data through the correct effective resolver/sampler. Dynamic Height's current fix may interact with that pipeline, but no BiomeInjectionFix dependency or source change has been selected or verified.

---

## Part 12: Zone System Architecture Evolution

The first four approaches below record the June 3–4 legacy design. They are followed by modern neighbor consensus and the September mixed-archetype correction. The principle of coherent biome regions remains, but neither bounded flood-fill nor modern local consensus proves global generation-order-independent ownership for every connected region.

### Attempt 1 — Per-Position Noise (REJECTED)

`ChromaticColorProvider` was sampled at every block position using noise scale 0.01. This created visible color variation but the resulting zones were a chaotic patchwork: nether, glass, and purple zones appeared within the same few blocks, often within a single biome region. No locality or identity emerged.

**Why rejected:** Biomes need coherent zone identity across their extent. A "Nether Jungle" should feel like a region, not a coin-flip at every block.

### Attempt 2 — Large-Scale Noise (REJECTED)

Noise scale was reduced progressively: 0.01 → 0.002 → 0.0003. This reduced the patchwork and created wider bands, but the gradient nature of noise meant zone boundaries were soft and continuous. A shallow gradient crossing the center of a biome region would still bisect it with a different zone on each half.

**Why rejected:** Noise gradients are inherently smooth, which means they can split any fixed-size region regardless of scale. You can tune it to be less likely, but you cannot eliminate it.

### Attempt 3 — Voronoi Cells (REJECTED)

Replaced noise with Voronoi cell assignment. With ~2000-block cells, each (x, z) point belonged to exactly one cell and got one discrete zone answer with no gradient. This was much better — no gradients, no ambiguous boundaries. However, biome regions could still straddle two Voronoi cell boundaries, giving different zones to different chunks in the same biome region. The probability was roughly 5–10% for typical region sizes.

**Why rejected:** Any coordinate-function approach assigns zone by location, not by region membership. No matter the method, a biome region large enough or positioned wrong relative to zone boundaries will straddle them.

### Attempt 4: Flood-Fill + WorldSavedData (legacy region-ownership implementation)

Zone is determined once per biome region, not per coordinate:

1. When a biome region is first encountered, query Voronoi to pick an initial zone seed
2. **Store the seed zone in `ZoneStorage` before starting the flood-fill** (critical — see race condition fix below)
3. Flood-fill that zone assignment to all connected chunks of the same biome type
4. **Skip chunks that already have an assignment** (critical — see race condition fix below)
5. Store the chunk→zone mapping in `ZoneStorage` (`WorldSavedData`) for persistence across sessions

The design aimed to keep connected same-biome chunks coherent, with Voronoi choosing the initial identity. The implementation used bounded traversal and required race/ordering fixes; the former claim of unconditional whole-region coherence was too strong. It is not the current 1.21.1 algorithm.

**Design goal:** the zone should behave as a property of the biome region rather than an unrelated coordinate field. Legacy flood-fill represented that goal explicitly and `ZoneStorage` persisted the result. Persistence stabilizes saved decisions across sessions; it does not prove independence from generation order, traversal limits or first-writer races.

### Race Condition Fixes (Implemented)

Three bugs were found and fixed in the legacy flood-fill implementation:

**Bug 1 — Late seed storage:** The Voronoi seed zone was being stored in `ZoneStorage` *after* the flood-fill loop started. Chunks processed in the first iteration of the fill read stale/empty storage and computed wrong zones by falling back to per-position logic. Fix: write the seed zone to `ZoneStorage` *before* calling the flood-fill method.

**Bug 2 — Unconditional overwrite:** When the flood-fill visited a chunk reachable by two paths (e.g. an L-shaped region where a chunk is adjacent to two already-filled chunks), it overwrote the existing correct assignment with a second write. In edge cases this could flip a chunk to a different zone mid-fill. Fix: check `ZoneStorage` before writing; if a zone is already assigned for that chunk, skip it.

**Bug 3 — Seed chunk blocks BFS propagation (2026-06-04):** `getOrAssignZone()` stored the seed chunk via `putIfAbsent()` *before* calling `floodFillZone()`. When the BFS dequeued the seed chunk, the `containsKey(current)` guard returned true and hit `continue`, skipping the neighbor-enqueuing code entirely. The BFS queue emptied after one iteration — flood-fill was a complete no-op. Zone coherence was accidentally upheld by Voronoi cells (~2000 blocks) being large enough that biome regions usually fell within a single cell. Fix: the BFS now recognizes `startKey` as a special case, skipping the containsKey guard for it while still applying it to all other chunks (which may belong to different flood-fill regions).

These fixes made the legacy flood-fill operate as intended within its traversal limits. They do not establish a modern cross-thread or unlimited-region guarantee.

### Zone Blend Compatibility Families (Implemented)

To prevent jarring visual transitions at zone boundaries, zones are grouped into blend-compatibility families. Zones from different families are not allowed to visually blend at their edges — the boundary is a hard cut. Zones within the same family can use smooth transition logic.

| Family | Members |
|--------|---------|
| Cold | GLASS, CRYSTAL, WHITE, BLUE |
| Warm | NETHER, YELLOW, ORANGE, RED |
| Neutral | TUNG, PURPLE, MUSHROOM, GREEN |

### Zone Weights Derived from V7.0 Class Inventory (Implemented)

Rather than assigning arbitrary weights to each zone type, the weights were derived from the original V7.0 BiomeGen class inventory. The number of BiomeGen classes per color/type combination implicitly encodes the original author's frequency intentions. This produced 11 weight tables — one per archetype cluster (e.g. grassland, jungle, forest, etc.) — with zone frequencies that match how often each color appeared in the original.

Vanilla biome weights were reduced 40% to achieve an approximate 50/50 split between BicBiomeCraft and vanilla biomes during world generation, replacing the earlier 33%/67% split.

**Jungle weight rebalance (2026-06-04):** JUNGLE and MEGA_JUNGLE weights reduced from 8 to 4; RAINFOREST from 5 to 2. This reduces the jungle family from ~49% to ~28% of WARM biome placements, preventing jungle-dominated worlds. SWAMP and ISLAND were also moved from the COOL pool to the WARM pool to better reflect their climate affinity.

**Weight table rebalancing for 16 zone types (2026-06-04):** All weight tables rebalanced with TUNG at ~50% for Tung-dominant archetypes (was 81-85%). 4 new zone types (BLUE, GREEN, ORANGE, RED) added to all relevant tables. MEGA_JUNGLE TUNG dropped to 12% (designed for full diversity). ALL_TREES uses nearly even distribution across all 16 zone types.

### F3 Debug Overlay Reads ZoneStorage via Server Sync (historical packet flow)

The paragraph below describes the legacy implementation. The 1.21.1 candidate uses read-only queries and bounded revisioned snapshots, described in Part 14.

`SubBiomeOverlay` (the F3 debug overlay) reads `ZoneStorage.getOrAssignZone()` directly. Zone assignments are pushed from the server to the client via a one-way packet system (`ZoneSyncMessage`, `ZoneSyncHandler`, `ZoneSyncEventHandler`) triggered on `ChunkWatchEvent.Watch`. The F3 display shows the server's authoritative decision, not an inference from rendered blocks. `SubBiomeOverlay` itself contains no block-scanning logic.

### Attempt 5: Pull consensus for multithreaded worldgen (modern committed baseline)

From the modern worldgen ports, generation workers assign only their current chunk instead of flood-filling neighboring chunks. Existing assignments are reused; a nearby same-archetype assignment is adopted or a fresh weighted Voronoi seed is chosen. Persistence flushing, archetype-bounded consensus, scalable NBT lists, exotic seed-through, and a grass buffer were added during June testing. The active 1.20.1/1.21.1 baseline radius is six chunks after earlier 16→4→6 tuning.

One `(zone, archetype)` per chunk was still insufficient: a first column from a minority biome could label the entire mixed chunk, affecting surface and tree budgets. Reducing the radius could not fix this representation error. Unknown legacy archetypes also required care to avoid wildcard bridges.

### Attempt 6: Sparse per-archetype chunk ownership (September 1.21.1 candidate)

New chunks retain separate entries for each encountered `(chunk, BiomeType)`. A savanna border strip can keep its GREEN zone without forcing neighboring mega-jungle columns in the same chunk to use it. Old saved entries retain explicit legacy behavior; no automatic terrain repaint occurs. New generation uses bounded consensus and unchanged weights. Runtime readers do not assign zones. Mixed tree budgets use actual coverage; uniform budgets/root RNG retain their original path. See Part 14 for sync, tests, and remaining limits.

The old task #51 proposal to replace chunk consensus with global simplex was not implemented. The June 3 coordinate-noise selector was genuinely tried and rejected; June 18 simplex work belongs to biome prevalence. This patch repairs ownership rather than reviving that global selector.

### Summary Table

| Approach | Zone Boundary | Region Coherence | Persistent | Verdict |
|----------|--------------|-----------------|------------|---------|
| Per-position noise (scale 0.01) | Chaotic patchwork | No | Yes (seed-based) | Rejected — no identity |
| Large-scale noise (scale 0.0003) | Smooth gradient | No (gradients bisect) | Yes | Rejected — gradients inherently split |
| Voronoi cells (~2000 block) | Discrete cell edges | ~90-95% | Yes | Rejected — still coordinate-based |
| Flood-fill + ZoneStorage | Bounded connected traversal | Intended coherence within traversal | Yes | Legacy; push writes unsuitable for modern parallel worldgen |
| Chunk-only pull consensus | Chunk assignment + local neighbors | Approximate; minority-column bug | Yes | Committed modern baseline |
| Sparse `(chunk, archetype)` consensus | Per-biome column consumption of owned zones | Fixes mixed-archetype ownership; not global order independence | Yes, versioned | Tested 1.21.1 workspace candidate, not propagated |

### Zone System Refinements (Implemented — 2026-06-04)

Several improvements were made after the initial flood-fill implementation reached stability:

**Zone-aware sky color.** `getSkyColorByTemp()` resolves the player's current zone via `resolveZone()` and returns the zone-specific `BiomeDefinition`'s `skyColor()` via `forZone()` lookup, with an `FMLCommonHandler` side check to avoid touching `Minecraft.getMinecraft()` on the server. This recovers the original V7.0 behavior where each color variant had its own sky color.

**Zone-specific decoration rates.** `BiomeDefinitions.forZone(BiomeType, ZoneType)` is a data-layer lookup that returns a `BiomeDefinition` tailored to a specific zone within a biome. `ParameterizedBiome.decorate()` reads the current zone, fetches the zone-specific definition, saves the current definition fields, applies the zone values for vegetation density, runs decoration, then restores the original values. Example: Nether Mega Jungle uses grass=1, reeds=0; Tung Mega Jungle uses grass=20, reeds=70. The lookup is entirely in the data layer and requires no version-specific changes.

**ZoneType.colorScheme constructor field.** `ColorScheme` is now a constructor parameter on each `ZoneType` enum entry rather than derived from a switch statement. This makes zone→color mapping explicit and co-located with the zone definition.

**Tree improvements.** Trees can plant on any zone surface block (netherrack, soul_sand, mycelium, glass, bookshelf, quartz, ice, packed_ice) and can grow through transparent surfaces (glass, bookshelf, ice, packed_ice) via an `isReplaceable` override. TUNG zones derive their tree color family from `definition.treeGeneratorId` via a `getDefinitionTreeFamily()` helper — Forest(WHITE) gets white trees, Wasteland(YELLOW) gets yellow trees, Death(DEAD) gets nether trees. Geometric archetypes (GEOMETRIC_PILLAR, GEOMETRIC_TRIANGLE) return TUNG_PILLAR and TUNG_TRIANGLE shapes from `getArchetypeBaseTree()`.

**Historical flood-fill measurement.** The June legacy profiling record reported sub-0.5ms calls on its tested server-thread path. This result must not be generalized to modern parallel worldgen, arbitrary region sizes, or the September candidate. `ConcurrentHashMap` alone does not make cross-chunk generation access safe.

**Bug fixes.** `BicTerrainNoise` had a `>> 16` shift bug causing terrain noise to be near-zero everywhere (fixed). `BicChunkProvider` had a bare instance initializer `{}` block calling `TerrainGen.getModdedMapGen()`, which caused `NoClassDefFoundError` at classload time (moved into constructor). Death biome surface was not applying zone-disabled definitions' `surfaceBlockA/B` values (fixed via `Block.getBlockFromName()`). GLASS, GEOMETRIC_PILLAR, and GEOMETRIC_TRIANGLE zones were excluded from `shouldEnableZoneVariation()` (exclusions removed). TUNG zones used a hardcoded `0x99FFFF` fallback instead of `definition.colorScheme().baseColor()` (fixed).

### Zone-Specific Decoration Rate Coverage (Extension Point)

`BiomeDefinitions.forZone(BiomeType, ZoneType, seed, x, z)` returns the zone-specific definition listed for that slot in the explicit `ZONE_VARIANTS` table. When one exists, its vegetation rates override the archetype's base rates during decoration. When none exists (`forZone()` returns null), the archetype's base rates apply.

**October 2026:** slots were originally found by matching `(BiomeType, ColorScheme)`, first match wins. Colors were remapped to dodge collisions, and SSNOW_BIG_JUNGLE, GREEN_JUNGLE, PURPLE_JUNGLE and YELLOW_JUNGLE could never be reached. Slots are now listed explicitly, with unchanged primaries. Those four join their mega-jungle slots as alternates, and one candidate is picked per Voronoi zone cell (`ZoneResolver.regionVariant`). The two-argument `forZone()` still returns the primary for branches that have not adopted the pick. To give a zone its own decoration profile, add the definition and list it in `ZONE_VARIANTS`; a definition's ColorScheme no longer decides its slot.

**Historical June 4 coverage audit:** this six-color-family table is not a current inventory of all 16 zones. Keep it as extraction history; verify current coverage against the data definitions and CONTENT_CATALOG before authoring changes.

| Archetype | Zone Coverage | Notes |
|-----------|--------------|-------|
| MEGA_JUNGLE | **Full** (6/6) | Tung, Nether, Glass, Purple, White, Yellow — all from V7.0 active classes |
| GEOMETRIC_PILLAR | **Full** (6/6) | All 6 from V7.0 active classes |
| GEOMETRIC_TRIANGLE | **Full** (6/6) | All 6 from V7.0 active classes |
| GRASSLAND | Partial (3/6) | Has Tung, Purple, Yellow. Missing: Nether, Glass, White |
| FOREST | Partial (3/6) | Has Purple, White, Yellow. Missing: Tung(!), Nether, Glass |
| MOUNTAIN | Partial (2/6) | Has Tung, Purple. Missing: Nether, Glass, White, Yellow |
| JUNGLE | Base only | Only Tung. No V7.0 color variants existed |
| SWAMP | Base only | Only Tung (+ dead-code Swamp). No color variants |
| HILLS | Base only | Only Orange (no ZoneType maps to Orange) |
| ISLAND | Base only | Only Green (no ZoneType maps to Green) |
| MEADOW | Base only | Only Tung |
| SAVANNA | Base only | Only Tung |
| WASTELAND | Base only | Only Yellow |
| GLACIER | Base only | Only Glass |
| RAINFOREST | Base only | Only Purple |
| ALL_TREES | Base only | Only Chromatic |
| WINTER | Base only | Only White |
| DEATH | N/A | Zone variation disabled (fixed nether surface); treesPerChunk=1, flowers/grass/clay zeroed |

**Effect of missing coverage:** In a JUNGLE biome with a NETHER zone, the surface is netherrack and trees are nether-colored, but vegetation density (80 trees, 20 grass, 70 reeds) matches the lush Tung Jungle — because no `(JUNGLE, NETHER)` definition exists to provide sparse rates. Contrast with MEGA_JUNGLE, where the Nether variant has grass=1, reeds=0.

**Extension plan:** Future definitions can be added to `BiomeDefinitions` and listed in `ZONE_VARIANTS` for any gap above. Priority targets are archetypes where the visual mismatch is most noticeable — e.g., JUNGLE/NETHER (lush reeds on netherrack) and FOREST/NETHER (flowers on netherrack). These definitions need only specify vegetation rates; surface blocks and tree colors are already handled by the zone system.

Note: HILLS and SWAMP have ColorSchemes that don't correspond to any ZoneType's `colorScheme()` field, so their base definitions are never matched by `forZone()`. This is correct — their base rates are set directly in the constructor, and `forZone()` is purely additive for zone-specific overrides.

**3 BiomeDefinition ColorScheme remaps (2026-06-04):** TUNG_SLAND remapped TUNG→NETHER (barren grassland in nether zones, `trees=-999`); TUNG_FHILLS remapped PURPLE→TUNG (default forest variant for tung zones); SBIG_JUNGLE remapped TUNG→GREEN (vanilla-style jungle in green zones). These corrections recover lost V7.0 data mappings.

---

## Part 13: Deferred Work Items (as of 2026-06-04)

These items were identified during the June 4 Phase 4 review. They are retained as a dated backlog, not re-audited completion claims for every later branch. The September boundary patch did not change content definitions, textures, or datapacks. Current priorities and verification gates are in Part 14.

### Projectile System (14 types)

V7.0 had 14 projectile types (fireballs, ice shards, explosive rounds, etc.) used by turrets and staves. Currently only `EntityTungFireball` is implemented; all turret types fire `EntityArrow` as a placeholder.

**Why deferred:** The projectile system touches entities, rendering, and item interactions across multiple systems. It's self-contained enough to implement as a focused sprint but not blocking any other feature. Turrets work mechanically — they target, aim, and fire. The projectile variety is cosmetic/gameplay polish, not structural. Better to ship correct turret targeting (line-of-sight, dead-entity checks — done) before diversifying ammunition.

**When to do it:** Before Phase 5 parity testing. The turret experience is incomplete without it.

### Zone-Specific Decoration Coverage Gaps

Only MEGA_JUNGLE and GEOMETRIC archetypes have full zone-specific decoration rates via `BiomeDefinitions.forZone()`. Most archetypes (JUNGLE, FOREST, GRASSLAND, etc.) use their base archetype rates for all zones. This means a NETHER zone in a JUNGLE biome has netherrack surface and nether trees, but still places 80 trees, 20 grass, and 70 reeds — lush vegetation on hellscape terrain.

**Why deferred:** The zone system and `forZone()` lookup are the correct architecture — adding coverage is purely a data authoring task. Each missing `(BiomeType, ColorScheme)` pair needs a `BiomeDefinition` with appropriate vegetation rates. The rates should be informed by playtesting (how sparse should a Nether Jungle feel?) rather than guessed upfront. The infrastructure is done; the tuning is not.

**Priority targets:** JUNGLE/NETHER (lush reeds on netherrack), FOREST/NETHER (flowers on netherrack), WASTELAND/NETHER (the contrast is less jarring since wasteland is already sparse). See the Zone-Specific Decoration Rate Coverage table in Part 12 for the full gap matrix.

**When to do it:** During Phase 5 playtesting, iteratively. Play each archetype, observe which zone combinations look wrong, author definitions to fix them.

### Penium Portal / Custom Dimension

V7.0 included a Penium Portal that transported players to a custom dimension. The portal blocks, dimension registration, and world provider are not implemented in the rebuild.

**Why deferred:** Custom dimensions in 1.7.10 require a `WorldProvider`, dimension ID registration, portal block mechanics, and teleportation handling — a significant subsystem that is completely independent of the biome/zone work. The dimension was also the least-documented part of the original mod (no decompiled source for the dimension's world gen was recovered). Implementing it without clear reference material risks inventing behavior rather than consolidating it.

**When to do it:** After Phase 5 parity verification confirms the overworld experience is correct. May require additional decompilation work on the original V7.0 dimension classes.

### Staff Special Effects

`StaffDefinitions` (12 staff definitions) exist in the data layer with effect types (Teleporium, Bongika, Firerar, etc.), but the implementation-layer `ParameterizedStaff` class's actual effect logic has not been verified for completeness. Recipes are registered and staves are craftable.

**Why deferred:** Staves are usable items, not world-gen features. They don't interact with the biome/zone system and can be polished independently. The data layer captures the original mod's staff hierarchy (each staff crafts from the previous tier), so the structure is preserved even if individual effects need work.

**When to do it:** Phase 5, alongside projectile system (some staves fire projectiles).

### Entity Class Resolution

`ParameterizedBiome.resolveEntityClass()` maps string entity IDs (e.g. `"bicbiome:tung_monster"`) to Java classes via a hardcoded if-chain. Adding a new entity requires editing this method. A `Map<String, Class>` populated during entity registration would be more sustainable and consistent with how `ModBlocks.get()` works.

**Why deferred:** The current 9-entry if-chain works and is fast. The mod has a fixed set of entities with no plans to add more during Phase 4-5. Refactoring to a map would be part of a broader entity registration cleanup.

**When to do it:** When adding new entities, or during migration prep (later versions may need dynamic entity resolution anyway).

### Nether Ore Generation (Dead Code)

`ModWorldGen.generateNether()` exists but no material has `spawnsInNether=true`, so the method runs and skips everything. Additionally, it uses `new WorldGenMinable(oreBlock, veinSize)` which only replaces stone — not netherrack. If nether ore gen is ever enabled, the generator must use the 3-arg constructor with `Blocks.netherrack` as the target block.

**Why deferred:** No materials are configured for nether spawning. The code is harmless dead code.

**When to do it:** If/when the Penium Portal dimension or nether ore spawning is implemented.

---

## Part 14: Current Architecture and Validation

### Target and source-of-truth boundaries

**NeoForge 1.21.1 remains the primary target.** The June 18 migration completed the Java 21/Mojang-mapping/API/networking port; June 19 brought together RTF, DH, Iris/Sodium and shaders. Stopping at 1.21.1 was deliberate: 1.21.2 imposed another large renderer/model/item/recipe migration without a required stack benefit. It was not a failed 1.21.2 port.

Keep three states distinct:

| State | Location / identity | Meaning |
|---|---|---|
| Historical BBC baseline | `cd982c9` | Prior single-zone-per-chunk design; preserved for comparison |
| Accepted boundary implementation | `mc/1.21.1-neoforge`, local commit `ef0504c`; matching Strix dev workspace | Implementation/tests/build scaffold committed; no push/backport/release |
| Accepted Dynamic Height repair | Strix `~/DynamicHeight-biome-fix-dev/`, local commit `f2132f8e` | Local.4 reproducible build, regression and save/reload/promotion verified; validation accepted; no push/submission |

Candidate BBC jar SHA-256: `1d65375f7d88de648cde5688587ee4f7928ccd684cc257271685b553eb75468c`.
Original BBC jar SHA-256: `c7ec9ae9277524bdde099d8359a49b614a70024586b932b79a7a89d38c7ac2ea`.
Pinned BIF 2.0.0 jar SHA-256: `3142561216f8025fd74b9da25962848ee1df1c002ba427d751082301ecff9a4d`.

These are local verification identities, not released versions. Detailed implementation notes and commands are in the Strix workspace `AGENT_SUMMARY.md`; `boundary-baseline/` preserves original source/jars, and `boundary-validation/` holds logs and comparison results. See [CURRENT_STATE.md](docs/CURRENT_STATE.md) for operational paths and test-instance selection.

### Optional vanilla surface freezing through BIF (2.1.0 candidate)

Implemented on Strix, 2026-09-17, with desktop visual and reload/save smoke checks passed for the same-seed test world. The user subsequently authorized committing/pushing the tested BBC and BIF 1.21.1 source branches from Strix; no binary release or backport is implied. BIF owns the generic opt-in API and NeoForge modifier; BBC registers a true default for each of its existing 36 biome keys. Unspecified consumers stay false. Only actually injected keys qualify. Dedicated SERVER config `biomeinjectionfix-surface-freezing.toml` provides `enabled_biomes` and `disabled_biomes` lists, with disabled > enabled > mod default. Immutable config policy is captured at load and cleared at unload; changes require reopening the world/server. Prevalence configuration and original biome/content values are unchanged.

The modifier runs in ADD and adds the existing `minecraft:freeze_top_layer` holder at TOP_LAYER_MODIFICATION only when absent. Existing off-stage entries warn and remain unchanged. It never removes another author's feature, adds a custom snow pass, or modifies generation hot paths. Vanilla deduplicates shared placed features but applies its biome filter at the feature origin before scanning 256 columns; missing BBC membership can gate that entire pass. Opt-out means no BIF addition, not a strict per-column snow/weather veto.

In the exact accepted RTF preset, the separate `decorate_snow` feature smooths/erodes existing snow and is appended in AFTER_EVERYTHING. The BIF ADD phase places vanilla freezing before that processing. NeoForge loads SERVER config before applying modifiers and refreshes feature indexes afterward. No late server-about-to-start mutation is used. The authorized fresh same-seed desktop run loaded the full stack, and the user reported snow "massively improved if not fixed outright." On reopening the same save they confirmed it "still looks alright." Logs restore 4,205 assignments and record the later clean all-dimensions save with 25,707 assignments. This confirms observed visual improvement and reload/save behavior, not an instrumented proof of every feature invocation.

Validation: 70 BIF CPU-only regression checks, all 36 BBC registration/modifier results, 103 existing ownership checks and the mixed-tree-budget suite pass. Jar comparison preserves all original BBC data-layer classes, assets and datapack resources; existing BIF prevalence/filter/mixin classes also remain unchanged. Candidate hashes and deployment caution are in CURRENT_STATE. BBC now requires/pins BIF 2.1.0. The accepted boundary/Dynamic Height artifacts and closed performance decision remain separate. The candidate pair was deployed only to the separate `bbc-snow-freezing` desktop instance; two game sessions completed with clean saves and no crash reports. Config opt-out retains CPU-test coverage, not a separate gameplay comparison. No new benchmark gate is open. This source candidate is included in the authorized BBC/BIF publication scope recorded in CURRENT_STATE. The Dynamic Height repository, patch and binary remain private.

### Ownership, consumers, and persistence

New assignments use sparse immutable per-chunk snapshots containing actual `BiomeType -> ZoneType` entries and a revision. The assignment path checks exact archetype hits and race winners, adopts an eligible same-archetype neighbor, or uses the existing Voronoi/exotic seed logic. Radius six and original weights remain unchanged. No recursive world/chunk loading or push flood-fill was introduced.

The critical distinction is **assignment versus lookup**:
- Surface/decor generation assigns once per encountered archetype and caches it for the invocation.
- Tint, foliage, F3 and runtime spawn readers use read-only resolution. A miss may use deterministic fallback, but cannot seed a new persisted assignment.
- Neighbor eligibility is separate from legacy consumption. A known matching legacy archetype may preserve continuity; unknown or foreign legacy entries cannot bridge new assignments.

Historical formats load as explicit legacy whole-chunk records, preserving existing appearance/ownership. New sparse records save in a versioned layout. Old blocks and trees are not regenerated. Rolling back a jar does not reverse a world-format upgrade; use separate worlds/backups.

### Boundary behavior and performance limits

The per-column surface traversal already existed. It now caches ownership by encountered archetype and reads at most four neighboring chunk snapshots per invocation. Tree preparation performs one bounded 16×16 classification, groups valid roots by definition and zone, and apportions original density by actual group coverage. Homogeneous chunks retain the original density/jitter and two-draw x/z RNG sequence. Placement height is re-read so earlier trees cannot leave stale root heights.

Non-tree decoration still uses a dominant-group chunk policy. This is not a complete per-column ecological simulation. Same-archetype chunk edges, generation-order effects of consensus, and canopy spill remain separate questions. The user prioritizes generation performance over exhaustive spatial accuracy; no global biome recomputation, per-tree whole-chunk scan, or unbounded per-position cache is acceptable.

Protocol **2** carries sparse chunk snapshots and revisions, not column tables. Late second-archetype additions are sent; unchanged revisions are skipped. Server work stays within a 21×21 player window, 32 packets/tick and a conservative byte budget. Client invalidation targets changed populated loaded sections and respects actual dimension height. Briefly stale neighboring blended tint is known and accepted; do not introduce broad redraws solely to eliminate it.

### Verification of the boundary candidate

Completed:
- Clean build and both dependency-free regression mains passed. Ownership suite: **103 checks**, including reverse-order/multi-thread assignment, immutable cache reads, old/new persistence and codec/sync behavior.
- Tree-budget fixtures: 11/245 and 14/242 coverage, all coverages 0..256, and uniform RNG parity.
- Package inspection: no test harnesses shipped; data-layer classes, assets and datapack entries are byte-identical to baseline.
- Desktop candidate entered a fresh same-seed world and saved multiple archetypes in a single chunk. At the first photographed seam, chunks `(-484,-264)` and `(-482,-264)` retain both SAVANNA/GREEN and MEGA_JUNGLE/NETHER.
- Generation logs at those chunks show jungle-appropriate tree attempts (90 and 87) instead of the former savanna budgets (1 and 0); uniform neighbor remains 97. This is intended workload restoration, not by itself a speed result.
- User screenshots/feedback indicate more natural borders. This is local playtest evidence, not a guarantee that every boundary defect is gone.

Storage-only CPU probe, baseline first, five-trial medians:

| Operation | Baseline | Candidate |
|---|---:|---:|
| Cached assignment lookup | 28.5 ns | 30.2 ns |
| Isolated assignment | 1.226 microseconds | 1.247 microseconds |
| Allocations around cached loop | 79.1 B/op | 79.1 B/op |
| Allocations around isolated assignment | 4971 B/op | 5019 B/op |

These probes do **not** measure full chunk generation, renderer/network costs, or memory under the complete stack. Full performance sign-off, replay/reload coverage, and systematic visual comparison remain pending. Compare matched inputs and separate restored tree workload from algorithm overhead; investigate repeatable throughput regressions rather than accepting them for extra accuracy.

### Separate defect: Dynamic Height biome-section loss

A rectangular Plains strip is not the zone ownership defect. Read-only server Anvil inspection found completed chunks whose lowest sections `-4,-3` retained correct biomes but all higher stored sections defaulted to Plains. The pattern occurred in **94 pre-patch** and **142 candidate** completed chunks; these counts have different exploration coverage and are not a regression rate. One edge spans 59 chunks and crosses region files, so it is not a 512-block region-file boundary. Raw server palettes rule out a merely stale map/tint explanation.

Installed Dynamic Height: `0.3.5+neoforge-1.21.1`, SHA-256 `21dab944f7e36735a1479e74f823d95c7cbbb7746912d873c58105ed0e756fbe`. The concrete loss path is now isolated in `ChunkSerializerMixin.dynamicheight$desiredMaxLightSectionExclusive`: the save loop's vertical extent was bounded by `getHighestFilledSectionIndex()`. A BIOMES-stage chunk can have valid biome palettes but only air blocks, giving index -1 and a save bound of `minSection + 2`. Upper biome-only sections are then omitted, matching the two-section saved signature.

The agent exercised the actual private helper from the original and transformed jars against a 67-section all-air `ChunkAccess` fixture at BIOMES status. Original returns exclusive -2; the candidate returns 64, retaining sections -4..62 plus the upper light boundary. The strengthened test installs test-registered Taiga holder entries in upper air-only palettes and centrally passes under `-Xverify:all`, including pre-BIOMES parity, BIOMES/NOISE/FULL ranges, no section/block mutation, and legitimate Plains retention. It is **not** a complete NBT save/load round trip or applied-Mixin game test. Main independently verified that the jar changes only `ChunkSerializerMixin.class` and identifying metadata. The original `GenerationBounds` class and Mixin configuration are unchanged.

The candidate retains the existing allocated section range for BIOMES-and-later saves. It adds no block sections and does not rerun biome selection; save size/time remain to be measured. The earlier generator-depth-32 theory and its accessor-only compile-proof test were rejected as insufficient and are not part of this candidate. Do not use the old sidecar jar. The final hash-guarded runner `build-and-test-biomefix.sh` now passes centrally and produces byte-identical repeat transforms. The authoritative replacement candidate is `biomefix-local.4`, SHA256 `98706dd23a385d9df5d4a95717caf66c93ecc458f2acffcabad5d09b27913998`; filename and metadata agree. See CURRENT_STATE and the Dynamic Height workspace summary for the exact path. With explicit authorization it was installed only into a new isolated desktop instance for the verified test below; original installed jars/worlds remain unchanged.

A fresh single-variable comparison omitted **only Dynamic Height**, retaining BBC candidate, seed `503584864489552398`, RTF datapack, Java/heap, other mods and Distant Horizons FEATURES mode. It entered, saved and shut down normally. **4,248 completed chunks all retained 67 biome sections (-4..62); zero matched the specific biome-loss signature.** Three formerly affected coordinates regained taiga/snow. This strongly implicates Dynamic Height or its stack interaction, not an independently proven universal cause.

Both the dimension and noise settings specify `min_y=-64`, `height=1072`: valid blocks are Y=-64..1007. The datapack supports that height without Dynamic Height. Sparse allocation may still offer important memory/performance benefits; the no-mod run is a diagnostic control, **not the chosen final solution**.

**User decision:** retain Dynamic Height and fix the defect. One agent is authorized to obtain matching source from [AndyOfcourse/Dynamic-Height-Mod](https://github.com/AndyOfcourse/Dynamic-Height-Mod), implement and build/test a local Strix fix, and return a candidate without altering installed jars/worlds. Source metadata/license discrepancies require care before any distribution; no publication is authorized. A successful patch or benchmark must not be recorded until the agent's result is verified.

**BiomeInjectionFix boundary:** if biomes were already calculated, preserve them instead of selecting replacements. If new sections truly need initialization, use the correct effective biome resolver/sampler so RTF/BIF/BBC integration participates naturally. Do not hide absent data by assigning arbitrary BBC biomes or copying a biome from below. No BIF source change or new hard dependency has been decided.

### Repaired Dynamic Height: actual save/reload validation

On 2026-09-17 local logs, authorized desktop instance `bbc-boundary-heightfix` loaded the repaired local.4 jar with the same BBC candidate, seed, 1072-height RTF preset and DH FEATURES settings. First save: **5,319 FULL and 338 BIOMES-stage chunks**, all retaining 67 sections, no old corruption signature. After exiting and reopening the same world: **6,465 FULL and 387 BIOMES-stage chunks**, all 67 sections, still zero corruption signatures.

All **5,319 previously completed chunks retained identical full biome-palette hashes**. Of the previously saved BIOMES-stage chunks, **132 became FULL after reload, and all 132 retained identical full biome-palette hashes**. This is actual partial-save/reload/promotion evidence in the applied modded stack, not just the helper test. All four old strip locations remained taiga. Both sessions ended with normal all-dimensions saves; game stopped after the second session. Evidence is in `/home/eas/DynamicHeight-biome-fix-dev/validation/save-reload-20260917/`.

The patch preserves allocation/window code and avoids recomputation, but serializes biome-only sections that were incorrectly omitted before. Save-size/time and whole-stack memory/performance therefore still require measurement. Reload logged one 2.885-second tick delay. This verifies the observed failure path for the tested world, not every seed, height, or mod combination. Existing damaged worlds were not repaired.

### Bounded backend performance, 2026-09-17

After three small pilots, nine dedicated desktop trials compared original BBC/original Dynamic Height, corrected BBC/original Dynamic Height, and both fixes. Three measured runs each, rotated order, same Java21/G1/heap, seed, exported RTF datapack, prevalence config, and two9×9 target areas. All runs reached the same biome/area centers and saved identical status counts (211 FULL plus the same generation-neighbor stages). Tests were loopback-only, sequential and bounded. No interactive renderer, client mods or DH LOD work was included, so this is not a total FPS/full-stack claim.

Median generation: **23.309s baseline,22.953s BBC-only fix,23.017s both fixes**, with overlapping trial ranges. No material slowdown observed in this workload. Dynamic Height preservation adds approximately **1.28% region-file size /4.41% compressed live chunk payload** against corrected BBC alone. Shutdown-to-save completion (including drain) is15.203s versus15.237s, not an isolated serializer CPU measurement. Corrected BBC does about7.5% more tree attempts as intended; it is not merely comparing equal output trees. RSS peaks vary2.6–6.2GiB and do not prove memory parity. Long-session GC, interactive DH/rendering concurrency, broader terrain and per-chunk tail latency were not isolated by these measurements. These are limits of the evidence, not open acceptance gates: the user explicitly accepted the result as sufficient.

Detailed evidence: BBC workspace `boundary-validation/performance-20260917/`. All test servers exited normally. Each inherited the same nonfatal fresh-template DragonFight default warning; no crash/timeout. Original user worlds remain unchanged.

The repaired-height Prism instance `bbc-boundary-heightfix` is now the working local test target; comparison/reference instances are retained. Pulling BBC/BIF requires explicit target selection and defaults to dry-run, with hash verification/rollback on `--apply`; Dynamic Height/worlds/configs are excluded. Both BBC and Dynamic Height patches are preserved in separate small `local-patch/` bundles with hashes and rebuild instructions. BBC implementation/tests/build scaffold are locally committed as `ef0504c`; no push, release, upstream submission or version backport.

### Acceptance and next work

**User acceptance (2026-09-17):** current validation is good enough. Performance is accepted, not an indefinitely open gate. Preserve the measurements and their scope without claiming unperformed tests or scheduling more benchmarks by default.

1. Dynamic Height helper/save-reload validation and bounded dedicated-server performance pass their stated scopes and are accepted. Keep its artifact separate from BBC's boundary patch.
2. Require explicit approval and machine-availability checks for any further launch/deployment; the completed test does not authorize replacing other instances or repairing original worlds.
3. Do not reopen performance testing absent a new issue/request. Existing affected worlds require a separate repair decision; no automatic deletion, reseeding or repainting.
4. Preserve accepted changes as reviewed local commits when explicitly authorized; keep upstream publication and version backports separate. No backport or release completion is implied by this documentation update.
5. Retain the earlier non-blocking backlog: RTF preset/peak tuning, prevalence config tuning, erosion/weirdness data refactor and audited content gaps. No version migration beyond 1.21.1 is currently planned.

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

---

## Appendix C: Recent Git History (as of 2026-06-04)

```
(latest) Code review + per-biome grass colors + bilinear chromatic noise + TUNG weight reduction
d4ddfd9 Code review fixes: Java 6 compliance, phantom blocks, ore spawning, wasteland density
72712e3 Code review fixes + exotic zone rebalancing + entity cleanup
d62419b Expand zone system to 16 types + tinted tree blocks + bug fixes
7445b93 Update design doc: 36 IDs, data-driven config, surface corrections, tiered spawns
39dcc01 Tiered nether mob spawns: ghasts in pure NETHER, pigmen+magma in hybrid
6b8a989 Update all docs and memory for session state preservation
8daf54c Fix zone storage race conditions + F3 reads actual blocks
3d6440d Add zone blend compatibility — no more nether in glass zones
cbdf352 Derive zone weights from original V7.0 biome class inventory
a2d8e20 Fix tree color matching zones + mooshroom spawn bypass
524fc3b Route all zone lookups through ZoneStorage — fix phantom boundaries
52b27a3 Audit all archetype definitions against original extraction data
09febd9 Flood-fill zone persistence — zone as region property, not coordinate function
eb16670 Replace noise-based zones with Voronoi cells + vanilla weight reduction
9cf8a16 Critical: zone scale 10x larger + colors follow zone type
4369dde Add coremod philosophy to design doc + coremod evolution research
333d5ca Rebalance biome weights against vanilla pool — 33% ours / 67% vanilla
0bd5d72 Fix missing tree textures + reduce jungle frequency
3515974 Fix tree shapes per archetype, terrain profiles, biome sizes
d6758cb Fix critical zone distribution bug + mooshrooms + tree visuals
367cae3 Add zone boundary bleed transitions
02ba436 Rework zone system: coherent regions with hybrids, archetype gating
5642e66 Add Crystal and Mushroom zone types + zone expansion ideas doc
a791bfa Update docs, README, and memory — Phase 4 complete
b6b1cfd Sub-biome variation system, custom terrain, dictionaries, name fixes
0ddb902 Fix crashes, textures, and biome registration philosophy
```

Note: All listed commits are on the master branch. The "(latest)" entry above represents the third review session (per-biome grass colors, bilinear chromatic noise, TUNG weight reduction) and will receive a hash once committed.

*Document Version: 1.7 (updated 2026-09-17; Dynamic Height serializer fix and actual save/reload/promotion validation recorded)*
*Created: Design conversation with Claude*
*For use with: Claude Code implementation*
