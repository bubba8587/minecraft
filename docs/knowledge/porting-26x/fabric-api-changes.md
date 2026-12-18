<!-- dte:A2,A1 -->

# Fabric API changes: modules (1.21.11 -> 26.3) and the 26.1 renames

Part of [Porting to 26.x](README.md): scope, sources and the other parts are there.

## Fabric API module changes (1.21.11 -> 26.3)

Diff of the `fabric-api` aggregate POM, `0.141.6+1.21.11` vs `0.166.2+26.3` (maven.fabricmc.net). Module ids changed because modules were renamed to Mojang vocabulary, so **`fabric.mod.json` `depends` on module ids and `fabricApi.module(...)` calls must be updated**.

| 1.21.11 module | 26.3 module | Main API package now |
|---|---|---|
| `fabric-key-binding-api-v1` | `fabric-key-mapping-api-v1` | `net.fabricmc.fabric.api.client.keymapping.v1` (`KeyMappingHelper.registerKeyMapping`) |
| `fabric-screen-handler-api-v1` | `fabric-menu-api-v1` | `net.fabricmc.fabric.api.menu.v1` (`ExtendedMenuType`, `ExtendedMenuProvider`, `FabricMenuProvider`) |
| `fabric-item-group-api-v1` | `fabric-creative-tab-api-v1` | `net.fabricmc.fabric.api.creativetab.v1` (`FabricCreativeModeTab`, `CreativeModeTabEvents`, `FabricCreativeModeTabOutput`); client: `...client.creativetab.v1.FabricCreativeModeInventoryScreen` |
| `fabric-block-view-api-v2` | `fabric-block-getter-api-v2` | `net.fabricmc.fabric.api.blockgetter.v2` (`FabricBlockGetter`, `RenderDataBlockEntity`) |
| - | `fabric-advancement-api-v1` (new) | `api.advancement.v1` (`AdvancementEvents`, `FabricAdvancementBuilder`, `AdvancementSource`) |
| - | `fabric-debug-api-v1` (new) | `api.debug.v1` (`EntityDebugSubscriptionRegistry`, `DebugValueFactory`); client `api.client.debug.v1` (`DebugRendererRegistry`, `ClientDebugSubscriptionRegistry`) |
| - | `fabric-permission-api-v1` (new) | `api.permission.v1` (`PermissionNode`, `PermissionContext`, `PermissionPredicates`, `PermissionEvents`) |
| `fabric-convention-tags-v1`, `fabric-loot-api-v2` (deprecated in 1.21.11) | **removed** in 26.1 [blog] | use `fabric-convention-tags-v2`, `fabric-loot-api-v3` |
| `fabric-resource-loader-v0` | still in `fabric-api-deprecated` (lifecycle `deprecated`) | use `fabric-resource-loader-v1` (`net.fabricmc.fabric.api.resource.v1.ResourceLoader`, `DataResourceLoader`) |

The `fabric` mod id (an alias for `fabric-api`) was removed in 26.1. Depend on `"fabric-api"` [blog 26.1].

The full 26.3 module list (47 POM entries): `fabric-advancement-api-v1, fabric-api-base, fabric-api-lookup-api-v1, fabric-biome-api-v1, fabric-block-api-v1, fabric-block-getter-api-v2, fabric-client-gametest-api-v1, fabric-command-api-v2, fabric-content-registries-v0, fabric-convention-tags-v2, fabric-crash-report-info-v1, fabric-creative-tab-api-v1, fabric-data-attachment-api-v1, fabric-data-generation-api-v1, fabric-debug-api-v1, fabric-dimensions-v1, fabric-entity-events-v1, fabric-events-interaction-v0, fabric-game-rule-api-v1, fabric-gametest-api-v1, fabric-item-api-v1, fabric-key-mapping-api-v1, fabric-lifecycle-events-v1, fabric-loot-api-v3, fabric-menu-api-v1, fabric-message-api-v1, fabric-model-loading-api-v1, fabric-networking-api-v1, fabric-object-builder-api-v1, fabric-particles-v1, fabric-permission-api-v1, fabric-recipe-api-v1, fabric-registry-sync-v0, fabric-renderer-api-v1, fabric-renderer-indigo, fabric-rendering-fluids-v1, fabric-rendering-v1, fabric-resource-conditions-api-v1, fabric-resource-loader-v1, fabric-screen-api-v1, fabric-serialization-api-v1, fabric-sound-api-v1, fabric-tag-api-v1, fabric-transfer-api-v1, fabric-transitive-access-wideners-v1` plus `fabric-api-deprecated` (`fabric-resource-loader-v0`).

## Fabric API class and member renames (done in 26.1)

From fabric-docs `versions/26.1.2/develop/porting/fabric-api.md`; spot-checked against fapi 26.3. Most of these follow one rule: **Yarn vocabulary became Mojang vocabulary.** The word swaps are World to Level, ScreenHandler to Menu, ItemGroup to CreativeModeTab, KeyBinding to KeyMapping, C2S/S2C to Serverbound/Clientbound, PacketCodec to StreamCodec, Settings to Properties, RenderLayer to ChunkSectionLayer, and "Feature renderer" to RenderLayer.

### Events / lifecycle

| Old (1.21.x) | New (26.x) |
|---|---|
| `ServerWorldEvents` (`LOAD`/`UNLOAD`, `onWorldLoad`) | `ServerLevelEvents` (`onLevelLoad`, `onLevelUnload`) |
| `ServerTickEvents.START_WORLD_TICK/END_WORLD_TICK` | `START_LEVEL_TICK/END_LEVEL_TICK` (`StartLevelTick`, `EndLevelTick`) |
| `ClientTickEvents.START_WORLD_TICK/END_WORLD_TICK` | `START_LEVEL_TICK/END_LEVEL_TICK` |
| `ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE` | `ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE` (`afterLevelChange`) |
| `ServerEntityWorldChangeEvents` (`AFTER_PLAYER_CHANGE_WORLD`, ...) | `ServerEntityLevelChangeEvents` (`AFTER_PLAYER_CHANGE_LEVEL`, `afterChangeLevel`) |
| `ServerChunkEvents.CHUNK_LEVEL_TYPE_CHANGE` | `FULL_CHUNK_STATUS_CHANGE` (`FullChunkStatusChange#onFullChunkStatusChange`) |
| `ItemGroupEvents.modifyEntriesEvent(key)` / `MODIFY_ENTRIES_ALL` | `CreativeModeTabEvents.modifyOutputEvent(key)` / `MODIFY_OUTPUT_ALL`; `entries.addAfter/addBefore` becomes `output.insertAfter/insertBefore` |
| `FuelRegistryEvents` | `FuelValueEvents` (26.1). **Then removed in 26.3**, see `to-26-3.md` |

### Networking

| Old | New |
|---|---|
| `PayloadTypeRegistry.playC2S()/playS2C()/configurationC2S()/configurationS2C()` | `serverboundPlay()/clientboundPlay()/serverboundConfiguration()/clientboundConfiguration()` [src] |
| `PacketByteBufs` (`EMPTY_PACKET_BYTE_BUF`) | `FriendlyByteBufs` (`EMPTY_FRIENDLY_BYTE_BUF`) |
| `ServerPlayNetworking.createS2CPacket` / `ClientPlayNetworking.createC2SPacket` | `createClientboundPacket` / `createServerboundPacket` |
| `S2CPlayChannelEvents`, `S2CConfigurationChannelEvents` | `ClientboundPlayChannelEvents`, `ClientboundConfigurationChannelEvents` |
| `C2SPlayChannelEvents`, `C2SConfigurationChannelEvents` (client) | `ServerboundPlayChannelEvents`, `ServerboundConfigurationChannelEvents` |
| `*ConfigurationNetworking.Context#networkHandler` | `packetListener` |
| `FabricServerConfigurationNetworkHandler` | `FabricServerConfigurationPacketListenerImpl` |
| `PlayerLookup.world(...)` | `PlayerLookup.level(...)` |

### Registries, items, blocks, content

| Old | New |
|---|---|
| `FabricItemGroup.builder()` | `FabricCreativeModeTab.builder()` |
| `FabricItem.Settings` / `FabricItem#getRecipeRemainder` | `FabricItem.Properties` / `getCraftingRemainder` |
| `CustomDamageHandler#damage` | `hurtAndBreak` |
| `EquipmentSlotProvider#getPreferredEquipmentSlot` | `getEquipmentSlotForItem` |
| `ComponentTooltipAppenderRegistry` | `ItemComponentTooltipProviderRegistry` |
| `FabricBlockEntityType#addSupportedBlock` | `addValidBlock` |
| `FabricEntityTypeBuilder...spawnGroup/spawnRestriction` | `mobCategory/spawnPlacement` |
| `FabricTrackedDataRegistry` | `FabricEntityDataRegistry` |
| `PointOfInterestHelper` | `PoiHelper` |
| `FabricRegistryBuilder.createSimple` | `create` |
| `DynamicRegistryView#asDynamicRegistryManager` | `asRegistryAccess` |
| `FabricGameRuleVisitor` | `FabricGameRuleTypeVisitor` |
| `CompostingChanceRegistry` | `CompostableRegistry` (26.1), then **removed in 26.3** |
| `FabricBrewingRecipeRegistryBuilder` | `FabricPotionBrewingBuilder` (26.1), then **removed in 26.3** |
| `FlammableBlockRegistry.Entry#getBurnChance/getSpreadChance` | `getIgniteOdds/getBurnOdds` |
| `LandPathNodeTypesRegistry` | `LandPathTypeRegistry` (`getPathType`) |
| `OxidizableBlocksRegistry.registerOxidizableBlockPair/registerWaxableBlockPair/registerCopperBlockSet` | `registerNextStage/registerWaxable/registerWeatheringCopperBlocks` |
| `SculkSensorFrequencyRegistry` | `VibrationFrequencyRegistry` |
| `VillagerInteractionRegistries.registerCollectable` | `registerGatherableItem` |
| `TradeOfferHelper` | **gone**: villager trades are data-driven in 26.1 (`data/<ns>/villager_trade`, `trade_set`, tags `data/minecraft/tags/villager_trade/<profession>`) [blog] |
| `FabricRecipeManager` / `FabricServerRecipeManager` | `FabricRecipeAccess` / `FabricRecipeManager` (note the swap!) |
| `CustomIngredient#getMatchingItems/toDisplay`, `CustomIngredientSerializer#getPacketCodec` | `items/display`, `getStreamCodec` |
| `FabricLootPoolBuilder#with/conditionally` | `add/when` |
| `BiomeModificationContext.SpawnSettingsContext` | `MobSpawnSettingsContext` (`getMobs`, `addMobCharge`); `getSpawnSettings` becomes `getMobSpawnSettings` |
| `BiomeSelectionContext#getBiomeRegistryEntry` | `getBiomeHolder` |
| `FabricBlockStateParticleEffect` | `FabricBlockParticleOption` |
| Transfer: `InventoryStorage`; `*Variant#getRegistryEntry/withComponentChanges`; `StorageUtil.calculateComparatorOutput`; `SingleVariantStorage#readData/writeData` | `ContainerStorage`; `typeHolder/withComponents`; `getRedstoneSignal`; `readValue/writeValue` |
| Serialization `FabricReadView/FabricWriteView` (`api.serialization.v1.view`) | `FabricValueInput/FabricValueOutput` (`api.serialization.v1.value`); `keys` becomes `keySet` |
| `ExtendedScreenHandlerType`/`ExtendedScreenHandlerFactory`/`FabricScreenHandlerFactory` (`api.screenhandler.v1`) | `ExtendedMenuType`/`ExtendedMenuProvider`/`FabricMenuProvider` (`api.menu.v1`); `getPacketCodec` becomes `getStreamCodec` |
| `ResourceLoader#registerReloader/addReloaderOrdering`; `SimpleResourceReloader` | `registerReloadListener/addListenerOrdering`; `SimpleReloadListener` |
| `FabricEntitySelectorReader` | `FabricEntitySelectorParser` |
| `ClientCommandManager` | `ClientCommands`; `FabricClientCommandSource#getWorld` becomes `getLevel` |

### Datagen

`FabricDataOutput` became `FabricPackOutput`. `FabricTagProvider<T>` became `FabricTagsProvider<T>`, with inner classes `BlockTagsProvider`, `ItemTagsProvider`, `FluidTagsProvider`, `EntityTypeTagsProvider` and `BlockEntityTypeTagsProvider` [src]. `FabricTagProvider.FabricValueLookupTagProvider` (later `FabricIntrinsicHolderTagsProvider`) is **gone** in 26.2, because `valueLookupBuilder` was removed when tags moved to `ResourceKey`s [blog 26.2]. `FabricProvidedTagBuilder` became `FabricTagAppender`. `FabricBlockLootTableProvider` became `FabricBlockLootSubProvider`, `FabricEntityLootTableProvider` became `FabricEntityLootSubProvider`, `FabricLootTableProvider` became `FabricLootTableSubProvider`, and `SimpleFabricLootTableProvider` became `SimpleFabricLootTableSubProvider`. `FabricRecipeExporter` became `FabricRecipeOutput`. `FabricLanguageProvider#dataOutput` became `packOutput`. `FabricCodecDataProvider/FabricAdvancementProvider#pathResolver` became `pathProvider`. The 26.3 providers directory [src] contains `FabricAdvancementProvider, FabricBlockLootSubProvider, FabricBrewingProvider, FabricCodecDataProvider, FabricDynamicRegistryProvider, FabricEntityLootSubProvider, FabricLanguageProvider, FabricLootTableSubProvider, FabricRecipeProvider, FabricTagAppender, FabricTagBuilder, FabricTagsProvider, SimpleFabricLootTableSubProvider`. `DataGeneratorEntrypoint` gained `buildReloadableRegistry(RegistrySetBuilder)` in 26.3 [src].

### Client / rendering

| Old | New |
|---|---|
| `KeyBindingHelper.registerKeyBinding` | `KeyMappingHelper.registerKeyMapping` [src]. Default keys: 26.4 key codes are USB HID style (A=4 ... Z=29, L=15, `Options.java`), not GLFW's, so always name them with `InputConstants.KEY_*` |
| `BlockRenderLayerMap.putBlock(...)` | `ChunkSectionLayerMap`. Usually unnecessary: since 26.1 the layer is **computed from sprite transparency** [blog 26.1] |
| `ColorProviderRegistry.BLOCK.register(...)` | `BlockColorRegistry.register(List<BlockTintSource>, Block...)` or `register(BlockTintsFactory, Block...)` [src] |
| `HudRenderCallback` | **removed** in 26.1. Use `HudElementRegistry` [blog] |
| `VanillaHudElements.STATUS_EFFECTS` | `MOB_EFFECTS` |
| `WorldRenderEvents`, `WorldRenderContext` (`api.client.rendering.v1.world`) | `LevelRenderEvents`, `LevelRenderContext` (`...v1.level`); `matrices` becomes `poseStack`, `consumers` becomes `bufferSource`, `commandQueue` becomes `submitNodeCollector` |
| `EntityModelLayerRegistry` (+ `TexturedModelDataProvider`) | `ModelLayerRegistry` (`TexturedLayerDefinitionProvider#createLayerDefinition`) |
| `LivingEntityFeatureRendererRegistrationCallback` | `LivingEntityRenderLayerRegistrationCallback` (`registerLayers`) |
| `SpecialGuiElementRegistry` | `PictureInPictureRendererRegistry` |
| `TooltipComponentCallback` | `ClientTooltipComponentCallback` |
| `DrawItemStackOverlayCallback` | `RenderItemDecorationsCallback` |
| `ParticleFactoryRegistry`, `FabricSpriteProvider`, `ParticleRendererRegistry` | `ParticleProviderRegistry`, `FabricSpriteSet`, `ParticleGroupRegistry` |
| `AtlasSourceRegistry` | `SpriteSourceRegistry` |
| `Screens.getButtons/getTextRenderer/getClient` | `getWidgets/getFont/getMinecraft` |
| `FabricBakedModelManager` | `FabricModelManager` |
| Renderer API: `QuadView#renderLayer/glint`; `FabricBlockModels`; `MeshBakedGeometry`; `FabricBlockRenderManager`; `FabricRenderCommandQueue` | `chunkLayer/foilType`; `FabricBlockModelShaper`; `MeshQuadCollection`; `FabricBlockRenderDispatcher`; `FabricOrderedSubmitNodeCollector` |
| `FluidRenderHandler` (most uses) | vanilla `FluidModel.Unbaked` registered with `FluidRenderingRegistry.register` [blog 26.1] |

Since `MultiBufferSource` itself is gone from vanilla in 26.2+ (see `to-26-2.md`), the FAPI members still named `bufferSource` hand you whatever the 26.3 equivalent is. Check the fapi source of the specific context class (`fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderContext.java`) before using them.
