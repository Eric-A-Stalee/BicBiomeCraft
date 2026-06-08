# Plan: Forward Propagation Session 4

## Source of Truth
**mc/1.15.2** is the clean working branch. All session 3 fixes have been applied and playtested here.
**mc/1.14.4** has the same data layer + terrain noise but version-specific impl differences.

## What Must Be Propagated

### From 1.14.4 (commits fd207b7 → cf5d96a → c1547b5 → e309b7b):
- BiomeProvider caching fix in ZoneStorage.get() fallback
- getDefinitionTreeFamily() for TUNG zone tree color
- Voronoi fallback in decorate() tree path
- Cloud data layer (ZoneType 4 fields), cloud Voronoi noise altitude/density
- Vegetation heightmap (flowers, dead bushes, reeds, cacti)
- Sparse tree 1/10 for treesPerChunk=0
- EntityEvilMob base class (TungMonster + SoulEater extend it)
- Terrain noise coremod (JS) — only for 1.14-1.16
- Boss fireball immunity + drops
- Projectile renderer (ParameterizedProjectile)
- Ocelot moved from MONSTER to CREATURE
- Huge sapling custom V7.0 textures (6 originals)
- 6 sapling blockstate JSONs, 10 huge sapling lang entries
- Glass log transparency, leaf notSolid/isSolid
- Dependency graph generator tool

### From 1.15.2 session 3 fixes (commit 59efd08, amended repeatedly):
- Foliage color override (no-arg getFoliageColor — 1.15.2 specific, other versions differ)
- Plant/moss blockstate + model JSONs + render layers
- Cloud block model JSONs
- Texture path fixes (block/ not blocks/)
- Huge tree height (baseHeight + rand.nextInt(baseHeight * 9))
- Pillar tree soil check after water descent
- BicTerrainNoise: trimodal shaping (pow(0.7)+pow(0.4) blend × 1.3)
- BicTerrainNoise: PEAKS tier 4.0/6.0, DRAMATIC 1.5/3.0
- BicTerrainNoise: intensity scales OUTPUT not input
- Entity rendering: BipedModel/HumanoidModel (not ZombieModel), flying suppression
- Debug code commented out (preserved) in TerrainNoiseHook + BicTerrainNoise

## Agent Execution Order

Sequential. Each agent reads the previous agent's summary + the source branches.

### Agent 1: mc/1.16.5
- Source: mc/1.15.2 for logic, adapt API (Biome is final, Mojang mappings)
- Terrain coremod: adapt JS target (NoiseChunkGenerator.fillNoiseColumn)
- Key: `notSolid()` exists, `RenderTypeLookup` exists, `BipedModel` → may need Mojang names
- Build: `cd ~/BicBiomeCraft-1.16.5-dev && ./build-dev.sh build`
- MUST verify build succeeds

### Agent 2: mc/1.18.2
- Source: mc/1.15.2 for logic, adapt for 1.18 APIs (SavedData, JDK 17)
- NO terrain coremod (density function system)
- NO biome generation fix (task #23 — separate, don't attempt)
- Key: `notSolid()` exists, `ItemBlockRenderTypes`, `HumanoidModel`, `PathType`
- Build: `cd ~/BicBiomeCraft-1.18.2-dev && JAVA_HOME="/usr/lib/jvm/java-26-openjdk" PATH="$JAVA_HOME/bin:$PATH" ./gradlew build --no-daemon`
- WARNING: Do NOT copy impl files from 1.15.2 directly — wrong imports. Read + adapt.

### Agent 3: mc/1.19.4
- Source: mc/1.18.2 result (minimal changes from 1.18.2)
- Key: `Material` still exists (NOT removed until 1.20), `LevelEvent` not `WorldEvent`
- Build: same as 1.18.2 with java-26-openjdk

### Agent 4: mc/1.20.1
- Source: mc/1.18.2 result (minimal changes)
- Key: `Material` REMOVED → `BlockBehaviour.Properties.of()`, `Entity.level()` accessor
- Build: same as 1.18.2 with java-26-openjdk

## Per-Agent Checklist

Each agent MUST verify ALL of these exist on the target branch before committing:

### Data Layer (IDENTICAL copy from 1.15.2):
- [ ] BiomeType.java — terrainIntensity field (9th constructor param)
- [ ] BiomeDefinitions.java — ocelot in CREATURE, grassPerChunk=3
- [ ] ZoneType.java — cloud attempt fields (tclAttempts etc), WHITE grassColor 0xBBCCEE

### BicTerrainNoise.java (IDENTICAL logic, no MC imports):
- [ ] 3-octave noise with trimodal shaping (pow(0.7)+pow(0.4) blend × 1.3)
- [ ] PEAKS tier: 4.0/6.0 baseHeight/heightVariation
- [ ] Intensity scales OUTPUT (not input noise)
- [ ] Debug code commented out (preserved)

### Terrain Coremod (1.14-1.16 ONLY):
- [ ] TerrainNoiseHook with terrainIntensity from biome
- [ ] terrain_noise_transformer.js targeting correct method
- [ ] coremods.json registered
- [ ] Debug code commented out in TerrainNoiseHook

### Entity:
- [ ] EntityEvilMob base class (accelerated despawn + dark pathfinding)
- [ ] EntityTungMonster + EntityTungSoulEater extend EntityEvilMob
- [ ] EntityTungBoss: attackEntityFrom override (fireball immunity) + dropSpecialItems
- [ ] Head tracking goals on Boss + SoulEater

### Rendering:
- [ ] BipedModel/HumanoidModel (NOT ZombieModel) for all hostile mobs
- [ ] Flying model suppression for SoulEater + Boss
- [ ] ParameterizedProjectile renderer registered
- [ ] Glass log TRANSLUCENT render layer
- [ ] Leaf notSolid (Properties or isSolid override)
- [ ] Plant + moss + huge sapling render layers

### Tree Generator:
- [ ] Huge tree height: baseHeight + rand.nextInt(baseHeight * 9)
- [ ] Pillar tree soil check after water descent (CloudBlock exclusion)
- [ ] CloudBlock in isSoilBlock (return false) and isReplaceableBlock (return true)

### Resources:
- [ ] 6 sapling blockstate JSONs (purple, white, yellow, tung, nether, glass)
- [ ] 10 huge sapling lang entries
- [ ] Plant blockstate + block model + item model JSONs (yamariki, hamuraika, sajamila, reyuki)
- [ ] Moss blockstate + block model JSONs + textures in correct directory
- [ ] Cloud block model JSONs (cloud.json, cloud_red.json, cloud_pendulum.json)
- [ ] Texture paths use `block/` not `blocks/` in model JSONs

### Vegetation:
- [ ] Flowers, dead bushes, reeds, cacti use heightmap (not random.nextInt(128))
- [ ] Mushrooms KEEP random Y (underground spawning)
- [ ] Water lilies KEEP descend-to-water logic
- [ ] Cloud config reads ZoneType.tclAttempts() etc (not hardcoded switches)

## CRITICAL RULES
- NEVER rsync across branches — read source, adapt for target version API
- Build MUST succeed before committing
- Write summary to docs/AGENT_SUMMARY_propagation_session4_1.XX.X.md
- Return to mc/1.14.4 when all agents complete
