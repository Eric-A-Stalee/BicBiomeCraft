# Agent Summary: Session 4 Propagation to mc/1.16.5

## Status: COMPLETE (build passes)

## Commit: d24aede on mc/1.16.5

## Checklist Results

### Data Layer
- [x] BiomeType.java -- terrainIntensity field (9th param) already correct
- [x] BiomeDefinitions.java -- ocelot in CREATURE, grassPerChunk=3 already correct  
- [x] ZoneType.java -- cloud attempt fields added (tclAttempts, ptclAttempts, ttpclAttempts, trclAttempts)

### BicTerrainNoise.java (copied directly from 1.15.2)
- [x] 3-octave noise with trimodal shaping (pow(0.7)+pow(0.4) blend x 1.3)
- [x] PEAKS tier: 4.0/6.0 baseHeight/heightVariation
- [x] Intensity scales OUTPUT (not input noise)
- [x] Debug code commented out (preserved)

### Terrain Coremod
- [x] TerrainNoiseHook with terrainIntensity from biome (uses getByBiome() lookup)
- [x] terrain_noise_transformer.js targeting NoiseChunkGenerator.fillNoiseColumn
- [x] coremods.json registered
- [x] Debug code commented out in TerrainNoiseHook

### Entity
- [x] EntityEvilMob base class (accelerated despawn + dark pathfinding)
- [x] EntityTungMonster + EntityTungSoulEater extend EntityEvilMob
- [x] EntityTungBoss: hurt() override (fireball immunity) + dropCustomDeathLoot
- [x] Head tracking goals (LookAtGoal + LookRandomlyGoal) on Boss + SoulEater

### Rendering
- [x] BipedModel (NOT ZombieModel) for all hostile mobs
- [x] Flying model suppression for SoulEater + Boss (createFlyingBipedModel)
- [x] ParameterizedProjectile renderer registered (RenderProjectile)
- [x] Glass log TRANSLUCENT render layer (added)
- [x] Leaf noOcclusion (in Block.Properties)
- [x] Plant + moss + huge sapling render layers (cutout)

### Tree Generator
- [x] Huge tree height: baseHeight + rand.nextInt(baseHeight * 9)
- [x] Pillar tree soil check after water descent (CloudBlock exclusion)
- [x] CloudBlock in isSoilBlock (return false) and isReplaceableBlock (return true)

### Resources
- [x] 6 sapling blockstate JSONs (purple, white, yellow, tung, nether, glass)
- [x] 10 huge sapling lang entries (already existed)
- [x] Plant blockstate + block model + item model JSONs (yamariki, hamuraika, sajamila, reyuki)
- [x] Moss blockstate + block model JSONs + textures (moss, moss2)
- [x] Cloud block model JSONs (cloud.json, cloud_red.json, cloud_pendulum.json)
- [x] Texture paths use block/ not blocks/ in all model JSONs

### Vegetation (DEFERRED)
- [ ] Flowers, dead bushes, reeds, cacti heightmap -- decoration system not yet ported to 1.16.5
- [ ] Cloud config reads ZoneType.tclAttempts() -- decoration system not yet ported
- NOTE: In 1.16.5, Biome is final. The zone-driven decoration needs BiomeLoadingEvent or custom Feature.
  The data fields are present (ZoneType cloud fields), but the decoration code that reads them
  is part of the base architecture work, not session 3 fix propagation.

## Key 1.16.5 Adaptations
- Biome is FINAL: ParameterizedBiome uses getByBiome() lookup pattern
- TerrainNoiseHook: checks ParameterizedBiome.getByBiome(biome) instead of instanceof
- Entity methods: hurt() not attackEntityFrom(), dropCustomDeathLoot() not dropSpecialItems()
- DamageSource: isFire() not isFireDamage(), getDirectEntity() not getImmediateSource()
- Item drops: spawnAtLocation() not entityDropItem()
- RenderType: translucent() not getTranslucent()
