# BicBiomeCraft Fabric Port Notes

## Mixins Written

| Mixin | Target Class | Method/Field | Type | Purpose |
|-------|-------------|--------------|------|---------|
| `OverworldBiomeBuilderMixin` | `OverworldBiomeBuilder` | `addBiomes()` | `@Inject(TAIL)` | Injects 36 biomes into overworld biome builder. Replaces JS coremod. |
| `PackRepositoryMixin` | `PackRepository` | `getAvailablePacks()` | `@Inject(RETURN)` | Injects runtime data/resource packs. Replaces `AddPackFindersEvent`. |
| `NoiseBasedChunkGeneratorAccessor` | `NoiseBasedChunkGenerator` | `settings` field | `@Accessor` | Read/write access to settings Holder. Replaces reflection+Unsafe. |
| `MultiNoiseBiomeSourceAccessor` | `MultiNoiseBiomeSource` | `parameters()` method | `@Invoker` | Access to private parameter list. Replaces `ObfuscationReflectionHelper`. |
| `ChunkGeneratorAccessor` | `ChunkGenerator` | `biomeSource` field | `@Accessor` | Read/write access to biome source. Replaces reflection. |
| `ShovelItemMixin` | `ShovelItem` | `useOn()` | `@Inject(HEAD)` | Tinted grass flattening. Replaces `BlockToolModificationEvent`. |

## Fabric APIs Used

| API | Usage |
|-----|-------|
| `Registry.register(BuiltInRegistries.*)` | Block, item, entity type, feature, biome source registration |
| `FabricDefaultAttributeRegistry.register()` | Entity attribute registration |
| `ItemGroupEvents.modifyEntriesEvent()` | Creative tab population |
| `BiomeModifications.addFeature()` | Zone feature injection into biomes (replaces Forge biome modifier JSONs) |
| `BlockRenderLayerMap.INSTANCE.putBlock()` | Block render layer assignment (replaces deprecated `ItemBlockRenderTypes`) |
| `EntityRendererRegistry.register()` | Entity renderer registration (replaces private `EntityRenderers.register()`) |
| `EntityModelLayerRegistry.registerModelLayer()` | Model layer definitions (turret) |
| `HudRenderCallback.EVENT` | F3 debug overlay (SubBiomeOverlay) |
| `ServerPlayNetworking.send()` | Zone sync server->client packets |
| `ClientPlayNetworking.registerGlobalReceiver()` | Zone sync client receiver |
| `ServerWorldEvents.LOAD/UNLOAD` | World lifecycle (ZoneStorage, terrain noise, prevalence filter) |
| `ServerTickEvents.END_SERVER_TICK` | ZoneStorage persistence flush + zone sync polling |
| `ServerLifecycleEvents.SERVER_STOPPING` | Final ZoneStorage flush |
| `ServerLifecycleEvents.SERVER_STARTED` | Debug worldgen driver |
| `ServerEntityEvents.ENTITY_LOAD` | Spawn filtering (SubBiomeSpawnHandler) |
| `ColorProviderRegistry` | Available but color handlers use vanilla BlockColors/ItemColors directly |

## Behavioral Differences from Forge

1. **Spawn filtering**: Forge's `MobSpawnEvent.FinalizeSpawn` cancels before entity creation; Fabric's `ServerEntityEvents.ENTITY_LOAD` fires after creation, so the entity is discarded via `entity.discard()`. Minor performance difference (entity is briefly allocated).

2. **Armor textures**: Forge's `getArmorTexture()` override removed. Vanilla locates armor textures at `textures/models/armor/{material}_layer_1/2.png` based on `ArmorMaterial.getName()`. The `BicArmorMaterial.getName()` returns the correct path prefix.

3. **Staff weapon events**: Forge's `ArrowNockEvent`/`ArrowLooseEvent` (mod compatibility hooks) removed. No functional impact on BicBiomeCraft's own staffs.

4. **Ore XP drops**: Forge's `getExpDrop()` method removed. XP drops should be configured via loot tables.

5. **Color resolver registration**: Forge's `RegisterColorHandlersEvent.ColorResolvers` had no direct Fabric equivalent at registration time. The `ZONE_GRASS_RESOLVER` is defined but may need additional wiring for full vanilla blend pipeline integration.

6. **TintedBlockModelLoader**: Forge's `IGeometryLoader` has no direct Fabric equivalent. Dynamic tinted block models are pending port via Fabric's `ModelLoadingPlugin` API.

7. **Runtime pack injection**: Forge's `AddPackFindersEvent` replaced by a Mixin on `PackRepository.getAvailablePacks()`. Both packs are injected as `required=true` with `PackSource.BUILT_IN`.

## Known Limitations

1. **TintedBlockModelLoader not ported**: Tinted log/leaf/sapling models that dynamically generate from vanilla textures are not yet implemented. Blocks will render without tinting until this is ported via Fabric's `ModelLoadingPlugin`.

2. **Color resolver registration**: The zone grass color resolver (`ZONE_GRASS_RESOLVER`) may not integrate into ClientLevel's native tint cache without the Forge-specific `RegisterColorHandlersEvent.ColorResolvers` event. Vanilla grass color blending across zone boundaries may not smooth correctly until a Fabric equivalent is found.

3. **Ore XP drops**: Custom ore XP (1-5 per block) not implemented. Needs loot table entries or a Mixin.

4. **Shovel flatten Mixin**: The `@Inject(HEAD)` approach intercepts before vanilla's own path creation. If a future vanilla update changes ShovelItem behavior, this may need updating.

## Build System

- **Fabric Loom**: 1.7.4
- **Fabric Loader**: 0.16.10
- **Fabric API**: 0.92.2+1.20.1
- **Mappings**: Official Mojang mappings (`loom.officialMojangMappings()`)
- **Minecraft**: 1.20.1
- **Java**: 17

Mojang mappings were chosen to preserve all existing import paths from the Forge codebase, avoiding a mass-rename of every MC class reference across 100+ files.

## File Disposition

### Deleted (Forge-only)
- `META-INF/coremods.json`
- `META-INF/biome_injection_transformer.js`
- `META-INF/mods.toml`
- `data/bicbiomecraft/forge/biome_modifier/*.json`
- `data/forge/tags/**`

### Added (Fabric-only)
- `fabric.mod.json`
- `bicbiomecraft.mixins.json`
- `com/bicbiomecraft/mixin/` (6 mixin classes)
- `BicBiomeCraftMod.java` (ModInitializer)
- `BicBiomeCraftClient.java` (ClientModInitializer)
- `BicTerrainDensityFunction.java` (extracted from TerrainNoiseInjector inner class)
- `ZoneSyncNetworking.java` (replaces ZoneSyncMessage + ZoneSyncEventHandler + ZoneSyncHandler + ClientZoneSync)

### Superseded (not ported)
- `BicBiomeCraft.java` -> `BicBiomeCraftMod.java`
- `RegistrationHandler.java` -> `ModBlocks/ModItems/ModEntities.java`
- `ClientRegistrationHandler.java` -> `BicBiomeCraftClient.java`
- `BiomeSourceInjector.java` -> `OverworldBiomeBuilderMixin`
- `TintedBlockModelLoader.java` -> pending Fabric ModelLoadingPlugin port

### Ported verbatim (zero or trivial changes)
All 26 data layer, 8 API layer, 4 color layer files. Plus:
BiomeInjectionHook, BiomeJsonGenerator, ClientResourceJsonGenerator, StructureTagGenerator,
ParameterizedBiome, ModBiomes, BicTerrainNoise, ZoneStorage, ZoneSurfaceFeature,
ZoneDecorationFeature, ParameterizedTreeGenerator, ModWorldGen, ModRecipes,
all entity classes, all block classes, all item classes, all render classes.
