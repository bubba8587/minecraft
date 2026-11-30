<!-- dte:A2,A1 -->
# Game content in code (Fabric, MC 26.3)

Scope: adding content (registries, sounds, particles, effects, potions, enchantments, recipes, loot, tags, game rules, stats, damage types, trades) in Java with Fabric API. Verified 2026-11-14 against decompiled MC 26.3 (Mojang names), fabric-api branch 26.3 (0.166.x), Fabric blog posts for 26.1/26.2/26.3 and NeoForge 26.1/26.2/26.3 primers.

Source path shorthand: `common/...` = `/tmp/claude-0/mcsrc/common/net/minecraft/...`, `client/...` = `/tmp/claude-0/mcsrc/client/net/minecraft/...`, `fapi/<module>` = `/tmp/claude-0/mcsrc/fabric-api/<module>`, `docsref/` = `/tmp/claude-0/mcsrc/fabric-docs/reference/latest/src/main/java/com/example/docs/` (NOTE: fabric-docs `reference/latest` targets **26.2**, not 26.3; several of its snippets are stale on 26.3, called out below).

## Parts

### Registries and cross-cutting content

- [registries.md](registries.md): Static (built-in) registries, dynamic (datapack) registries, custom static registries and sync, content that is data-driven only.
- [sounds-particles-effects-potions.md](sounds-particles-effects-potions.md): Sounds, particles, status effects (MobEffect), potions and brewing.
- [enchantments.md](enchantments.md): Enchantments from a mod.
- [recipes.md](recipes.md): Recipes: the 26.1+ model, a custom recipe type, recipe book categories, recipe datagen.
- [loot-and-tags.md](loot-and-tags.md): Loot tables and tags in code.
- [rules-stats-damage-trades.md](rules-stats-damage-trades.md): Game rules, statistics, damage types, villager trades and professions, quick pointers for other registrable things.

### Items and blocks

Scope: registering and implementing items and blocks in Java with Fabric API: Item.Properties, data components, tools/armor/food, use flow, creative tabs, blocks/states/shapes/ticks/redstone/waterlogging, block entities, block transformers, fuel/compost/flammability, fluids. Verified 2026-11-14 against decompiled MC 26.3 + fabric-api 26.3. Path shorthand as above (`common/...`, `fapi/<module>`, `docsref/` = fabric-docs reference, which targets 26.2: stale spots flagged).

- [items.md](items.md): Registering items and `Item.Properties`, creative tabs, spawn eggs, block items, buckets, the item model/texture link.
- [data-components.md](data-components.md): Data components: the vanilla list, custom component types, reading and writing on stacks, changing other items' defaults.
- [item-use-tools-armor.md](item-use-tools-armor.md): The use/interaction flow and `InteractionResult`, tools, weapons, shields, armor and equipment.
- [food-fuel-compost.md](food-fuel-compost.md): Food and consumables; fuel, compost and brewing fuel (26.3 components).
- [blocks.md](blocks.md): Registering blocks; block subclasses with states, shapes, interaction, ticks, redstone, waterlogging.
- [block-content-registries.md](block-content-registries.md): Fabric's block content registries (flammability, oxidation, path types, ...) and 26.3 block transformers (stripping, tilling, flattening, scraping).
- [block-entities.md](block-entities.md): Block entities: type, save/load, tickers, sync.
- [fluids.md](fluids.md): Fluids: a custom `FlowingFluid` with its source, flowing, block and bucket.

### Entities

Scope: entity types, attributes, mob classes, AI (goals and Brain), spawning (biome modifications, spawn placements), projectiles, synced data, saving, Fabric entity events, pointers to client rendering. Verified 2026-11-14 against decompiled MC 26.3 + fabric-api 26.3. Path shorthand as above.

- [entities.md](entities.md): What changed since 1.21.x, registering an entity type, attributes, the class hierarchy and required overrides, Goals vs Brain, SynchedEntityData, saving.
- [spawning-projectiles-events.md](spawning-projectiles-events.md): Manual and natural spawning, spawn placement, spawn eggs; projectiles; Fabric entity events; client rendering pointers; data-driven entity content.

## The 10 things that bite people (1.21.x -> 26.3)

1. **No obfuscation, Mojang names only.** `ResourceLocation` is now `net.minecraft.resources.Identifier` (`Identifier.fromNamespaceAndPath(ns, path)`, `Identifier.withDefaultNamespace(path)`, `Identifier.parse("ns:path")`, `tryParse`, `tryBuild`). `ResourceKey#location()` is now `ResourceKey#identifier()`. Fabric API classes were renamed to Mojang terms in 26.1 (`ItemGroupEvents` -> `CreativeModeTabEvents`, `FabricItemGroup` -> `FabricCreativeModeTab`, `FabricItem.Settings` -> `FabricItem.Properties`, `FabricTrackedDataRegistry` -> `FabricEntityDataRegistry`, `PointOfInterestHelper` -> `PoiHelper`, `LandPathNodeTypesRegistry` -> `LandPathTypeRegistry`, `SculkSensorFrequencyRegistry` -> `VibrationFrequencyRegistry`, `ServerEntityWorldChangeEvents` -> `ServerEntityLevelChangeEvents`, `ComponentTooltipAppenderRegistry` -> `ItemComponentTooltipProviderRegistry`, `FabricBlockStateParticleEffect` -> `FabricBlockParticleOption`, `FabricRecipeManager` -> `FabricRecipeAccess`, `FabricServerRecipeManager` -> `FabricRecipeManager`). Full map: `/tmp/claude-0/mcsrc/fabric-docs/public/assets/develop/porting/fabric-api-26-1-migration-map.xml` (IntelliJ migration map).
2. **Every `Item.Properties` / `BlockBehaviour.Properties` must get `.setId(key)` before the constructor runs** (since 1.21.2; still true). Otherwise `NullPointerException: Item id not set` / `Block id not set` (src: common world/item/Item.java `itemIdOrThrow`, world/level/block/state/BlockBehaviour.java).
3. **Item components live on the registry `Holder`, bound at datapack load** (26.1 `DataComponentInitializers`). `new ItemStack(item)` / `item.getDefaultInstance()` / `item.components()` before a world/datapacks are loaded throws `Components not bound yet` (src: common core/Holder.java). Immutable stacks in static data use `ItemStackTemplate` (26.1). Use `Item.Properties#delayedComponent` for values needing dynamic registry entries.
4. **26.3 removed `AxeItem`, `ShovelItem`, `HoeItem`.** Use `new Item.Properties().axe(material, dmg, speed)` etc. with `Item::new`. Stripping/tilling/flattening is now the data-driven `block_transformer` registry + `DataComponents.BLOCK_TRANSFORMER`. Fabric `StrippableBlockRegistry`, `TillableBlockRegistry`, `FlattenableBlockRegistry` removed -> `BlockTransformerHelper` / `BlockTransformerEvents` (fapi fabric-item-api-v1).
5. **26.3 removed Fabric `FuelRegistry`/`FuelValueEvents`, `CompostingChanceRegistry`/`CompostableRegistry`, `FabricPotionBrewingBuilder`.** Fuel/compost/brewing-fuel are item components (`COOKING_FUEL`, `COMPOSTABLE`, `BREWING_FUEL`); brewing recipes are datapack recipes (`minecraft:brewing`). Modify other mods'/vanilla items with `DefaultItemComponentEvents.MODIFY`.
6. **26.3 removed `Block#codec()` and the `block_type` registry.** Delete `codec()` overrides / `simpleCodec` fields (they no longer compile; `BaseEntityBlock` has no abstract `codec()`).
7. **26.2 split IDs from objects**: vanilla keys live in `ItemIds`, `BlockIds`, `BlockItemIds` (`net.minecraft.references`), `EntityTypeIds`, `BlockEntityTypeIds`, `FluidIds`, `PotionIds`. `EntityType.*` constants moved to `EntityTypes`, `BlockEntityType.*` to `BlockEntityTypes`. Colored/copper variants are collections: `Blocks.WOOL.white()`, `Items.DYE`, `ColorCollection`, `WeatheringCopperCollection`.
8. **26.1 villager trades are data-driven** (`villager_trade`, `trade_set` registries + `tags/villager_trade/...`). Fabric `TradeOfferHelper` is gone.
9. **26.3 recipes, advancements, loot tables, predicates, item modifiers, number providers, slot sources are "reloadable" datapack registries** (`RegistryDataLoader.RELOADABLE_REGISTRIES`). Loot/recipe references are `Holder`s; datagen providers became registry bootstraps. `RecipeSerializer` is a record `(MapCodec, StreamCodec)` since 26.1.
10. **`Registry.register(registry, "name", v)` uses `Identifier.parse`**, so a bare `"name"` lands in `minecraft:`. Always pass a namespaced `Identifier` or `ResourceKey` (src: common core/Registry.java:106). The Fabric 26.1 blog's recipe-serializer snippet using `"mod_recipe"` would register `minecraft:mod_recipe`.

## Gotchas checklist: items and blocks

- Forgot `setId` -> NPE at construction. Key mismatch between `setId` and `Registry.register` -> components bound under the wrong key.
- `new ItemStack(...)` in static init or during mod init -> `Components not bound yet`.
- Ported `AxeItem`/`HoeItem`/`ShovelItem`, `FuelRegistry`, `CompostingChanceRegistry`, `StrippableBlockRegistry`, `codec()` overrides, `TradeOfferHelper`, `FabricPotionBrewingBuilder` won't compile on 26.3.
- Client-only code (`isClientSide()` branches that touch `Minecraft`) must live in the client source set.
- Block items without `useBlockDescriptionPrefix()` get the wrong translation key.
- No loot table JSON -> block drops nothing. No `requiresCorrectToolForDrops` -> drops with bare hands.
- Blockstate JSON must cover every property combination or the block renders as missing model.

## Gotchas: entities

- No `FabricDefaultAttributeRegistry.register` for a `LivingEntity` type -> crash when the entity is created.
- Logic that changes state must run server-side (`!level().isClientSide()` or `level() instanceof ServerLevel`); `hurtServer` needs a `ServerLevel`.
- Spawn eggs/`addSpawn` referencing an entity type before its class is loaded -> NPE / "Unregistered entity type".
- `MobCategory.MISC` mobs cannot be added to biome spawns; `MISC` also ignores mob caps.
- Entity `sized(...)` also sets the client hitbox; `eyeHeight` defaults to 0.85*height.
- Custom `EntityDataSerializer` without `FabricEntityDataRegistry.register` desyncs when registration order differs between client and server.

## Where to look

- Vanilla registration patterns: common world/item/Items.java (`registerItem`, `registerBlock`, `registerSpawnEgg` at bottom), world/level/block/Blocks.java (`register` ~line 5648), world/entity/EntityTypes.java (`register` ~1155), world/level/block/entity/BlockEntityTypes.java.
- Fabric testmods: `fapi/<module>/src/testmod/java/...` (item: `CustomBlockTransformsTest`, `DefaultItemComponentTest`, `ModifyComponentsInPropertiesTestSetup`; loot: `LootTest`; object-builder: `BlockEntityTypeBuilderTest`, `EntityDataAccessorTest`; content-registries: `ContentRegistryTest`; biome: `WorldgenProvider`).
- Porting notes: NeoForge primers https://docs.neoforged.net/primer/docs/26.1/ , /26.2/ , /26.3/ ; Fabric blog https://fabricmc.net/2026/03/14/261.html , /2026/06/15/262.html , /2026/09/15/263.html .
