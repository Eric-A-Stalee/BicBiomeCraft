# Agent Summary: Terrain Noise Injection via Forge JS Coremod

## What Was Created

### Files Created

1. **`src/main/java/com/bicbiomecraft/impl/TerrainNoiseHook.java`**
   - Static hook methods called by the coremod
   - `setupForColumn(long seed, int noiseX, int noiseZ)` -- stores column context in ThreadLocal state
   - `hookGetDepth(Biome)` -- returns BicTerrainNoise rootHeight for ParameterizedBiome, vanilla getDepth() for others
   - `hookGetScale(Biome)` -- returns BicTerrainNoise heightVariation for ParameterizedBiome, vanilla getScale() for others
   - All state is ThreadLocal for thread safety

2. **`src/main/resources/META-INF/terrain_noise_transformer.js`**
   - Forge JS coremod (Nashorn JavaScript)
   - Targets `OverworldChunkGenerator.func_222549_a(int, int)` (the biome depth/scale noise sampling method)
   - Two surgical bytecode modifications:
     1. Injects `TerrainNoiseHook.setupForColumn(this.seed, noiseX, noiseZ)` at method HEAD
     2. Replaces all 3 `Biome.getDepth()` and 1 `Biome.getScale()` invocations with static hook calls
   - All vanilla logic preserved byte-for-byte (amplified boost, parabolic weights, depth noise offset)
   - Logs patch results and warns if unexpected call count (mod compatibility check)

3. **`src/main/resources/META-INF/coremods.json`**
   - Registers the JS transformer with Forge's coremod engine
   - No build.gradle changes needed -- coremods are native to Forge 1.14.4

## Why a Coremod Instead of a Mixin

Forge 1.14.4 (28.2.26) does NOT bundle SpongeMixin. The Mixin library exists (`mixin-0.8.2.jar` in gradle cache) but is not included in Forge's dependency list. Adding Mixin requires either:
- Shading the Mixin jar into the mod (complex build config, potential conflicts)
- Requiring the MixinBootstrap loader mod (external dependency)

Forge 1.14.4's built-in JS coremod system (`net.minecraftforge.coremod`) achieves the same bytecode transformation with zero extra dependencies. The transformation logic lives in Java (TerrainNoiseHook.java); the JS only does the bytecode plumbing.

## Target Method Analysis

### OverworldChunkGenerator.func_222549_a(int noiseX, int noiseZ) -> double[]

This is the biome depth/scale noise sampling method. For each noise column (at 4-block resolution), it:

1. Gets the center biome via `biomeProvider.func_222366_b(noiseX, noiseZ)`
2. Reads center biome depth (call #1 to `getDepth()`)
3. Iterates a 5x5 grid from (-2,-2) to (+2,+2):
   - Gets each sample biome via `biomeProvider.func_222366_b(noiseX+dx, noiseZ+dz)`
   - Reads sample depth (call #2 to `getDepth()`) and scale (call #1 to `getScale()`)
   - Applies AMPLIFIED boost if applicable
   - Computes parabolic weight from `field_222576_h[dx+2 + (dz+2)*5]`
   - Halves weight if sample depth > center depth (call #3 to `getDepth()`)
4. Normalizes accumulator and adds `func_222574_c(noiseX, noiseZ)` depth noise offset
5. Returns `double[2]` with processed depth/scale factors

### SRG Name Mappings (for future reference)

| MCP Name | SRG Name | Class |
|----------|----------|-------|
| `seed` | `field_222541_b` | `ChunkGenerator` |
| `getDepth()` | `func_185355_j()` | `Biome` |
| `getScale()` | `func_185360_m()` | `Biome` |
| func_222549_a | func_222549_a (unmapped) | `OverworldChunkGenerator` |
| `biomeProvider` | `field_222542_c` | `ChunkGenerator` |

## Migration Path for Future MC Versions

### 1.16+ (Forge bundles Mixin)
- Convert to `@Mixin(OverworldChunkGenerator.class)` or equivalent
- Use `@Redirect` on `getDepth()`/`getScale()` calls in the noise sampling method
- The ThreadLocal setup+hook pattern from TerrainNoiseHook still works
- Remove `coremods.json` and `terrain_noise_transformer.js`

### 1.17 (Caves & Cliffs Part 1)
- World height changes (y=-64 to y=320)
- NoiseChunkGenerator still uses similar biome sampling
- Update noise column coordinate scaling

### 1.18+ (Caves & Cliffs Part 2)
- **Major rewrite**: NoiseChunk + NoiseRouter + DensityFunction replaces the entire system
- Biome depth/scale concept is GONE; density functions control terrain shape
- This hook becomes irrelevant
- BicTerrainNoise must integrate with DensityFunction (custom density function that samples terrain profiles)

## How It Works at Runtime

```
1. Forge loads coremods.json at startup, before mod classes load
2. terrain_noise_transformer.js modifies OverworldChunkGenerator bytecode:
   - func_222549_a gains a setupForColumn() call at HEAD
   - All getDepth()/getScale() become hookGetDepth()/hookGetScale()
3. During chunk generation, the patched method runs on worker threads:
   a. setupForColumn() stores seed, noiseX, noiseZ in ThreadLocal
   b. Each hookGetDepth(biome) checks instanceof ParameterizedBiome
   c. For our biomes: BicTerrainNoise.getTerrainValues(seed, blockX, blockZ, buf)
      returns position-dependent rootHeight/heightVariation
   d. For vanilla biomes: original getDepth()/getScale() returned unchanged
```

## Verification Status

- [x] Compiles successfully (BUILD SUCCESSFUL)
- [x] All three files present in built jar
- [ ] Runtime verification pending (needs MC launch)
- [ ] In-game terrain variation verification pending
