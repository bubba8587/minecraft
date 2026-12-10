<!-- dte:A2,A1 -->

# Items: registering, creative tabs, special item types

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Registering items

```java
// Mirrors vanilla Items.registerItem (common world/item/Items.java ~2937) and docsref/item/ModItems.java
public static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties props) {
    Item item = factory.apply(props.setId(key));          // setId BEFORE construction (constructor reads it)
    return Registry.register(BuiltInRegistries.ITEM, key, item);
}
public static final Item RUBY = register(ModItemIds.RUBY, Item::new, new Item.Properties());
public static final Item LIGHTNING_STICK = register(ModItemIds.LIGHTNING_STICK, LightningStickItem::new, new Item.Properties().stacksTo(1));
```
What the `Item` constructor does (src: common world/item/Item.java:147): computes `descriptionId` (default `item.<ns>.<path>`), builds a `DataComponentInitializers.Initializer` from the properties and registers it in `BuiltInRegistries.DATA_COMPONENT_INITIALIZERS` under the item key; `ITEM_NAME` = translatable descriptionId and `ITEM_MODEL` = item id are added automatically. Consequences:
- The key passed to `setId` must equal the registration key.
- Components are bound to `item.builtInRegistryHolder()` during datapack load (`ReloadableServerResources`), re-bound on `/reload`. Before that, `item.components()`, `new ItemStack(item)`, `item.getDefaultInstance()` throw `Components not bound yet`. Never build ItemStacks in static initializers (creative tab `icon(() -> new ItemStack(X))` is a lazy Supplier: fine). Use `ItemStackTemplate` for immutable/static stacks (`new ItemStackTemplate(item[, count][, DataComponentPatch])`, `.create()`, `ItemStackTemplate.fromNonEmptyStack(stack)`). `ItemInstance` is the common read interface of both.
- In-IDE runs log `Item classes should end with Item and X doesn't.` (likewise `Block`); harmless but name classes `*Item`/`*Block`.

Fabric `FabricItem.Properties` extensions on `Item.Properties` (fapi fabric-item-api-v1 `FabricItem.java`): `modifyComponent(DataComponentType<T>, (original, registries, key) -> newValue)`, `modifyComponents(DataComponentInitializers.Initializer<Item>)`, `equipmentSlot(EquipmentSlotProvider)`, `customDamage(CustomDamageHandler)`, `modelId(Identifier)` (override `ITEM_MODEL`), `itemId()`. `FabricItem` (on `Item`): `getCraftingRemainder(ItemStack)` (stack-aware, returns `ItemStackTemplate`), `canBeEnchantedWith(...)`, `allowComponentsUpdateAnimation(...)`, `allowContinuingBlockBreaking(...)`, `getCreatorNamespace(ItemStack)`.

### `Item.Properties` methods (src: common world/item/Item.java:389-737)

`stacksTo(int)` (MAX_STACK_SIZE, max 99), `durability(int)` (MAX_DAMAGE + DAMAGE=0 + stack 1; durable+stackable throws at validation), `rarity(Rarity)`, `fireResistant()` (delayed `DAMAGE_RESISTANT` with `#is_fire`), `craftRemainder(Item|ItemStackTemplate)`, `usingConvertsTo(Item)` (USE_REMAINDER), `useCooldown(float seconds)`, `food(FoodProperties[, Consumable])`, `villagerFood(int)` (26.3), `enchantable(int)`, `repairable(Item|TagKey<Item>)`, `equippable(EquipmentSlot)`, `equippableUnswappable(slot)`, `tool(material, TagKey<Block> minesEfficiently, dmg, speed, disableBlockingSeconds)`, `pickaxe/axe/hoe/shovel(material, dmg, speed)`, `sword(material, dmg, speed)`, `spear(material, attackDuration, damageMultiplier, delay, dismountTime, dismountThreshold, knockbackTime, knockbackThreshold, damageTime, damageThreshold)`, `humanoidArmor(ArmorMaterial, ArmorType)`, `wolfArmor/horseArmor/nautilusArmor(ArmorMaterial)`, `spawnEgg(EntityType<?>)`, `jukeboxPlayable(ResourceKey<JukeboxSong>)`, `potPattern(ResourceKey<DecoratedPotPattern>)`, `trimMaterial(ResourceKey<TrimMaterial>)`, `signText()`, `cookingFuel(ResourceKey<ContextIntProvider>)` (26.3), `brewingFuel(ResourceKey<ContextIntProvider>)` (26.3), `compostable(ResourceKey<ContextIntProvider>)` (26.3), `loweredMobVisibility(ResourceKey<EntityType<?>>...)` (26.3, MOB_VISIBILITY 0.5, needs EQUIPPABLE), `attributes(ItemAttributeModifiers)`, `component(type, value)`, `delayedComponent(type, ctx -> value)`, `delayedHolderComponent(type, ResourceKey)`, `requiredFeatures(FeatureFlag...)`, `overrideDescription(String)`, `useBlockDescriptionPrefix()`, `useItemDescriptionPrefix()`, `setId(ResourceKey<Item>)`.

`delayedComponent` is the only correct way to put dynamic-registry values (damage types, enchantments, jukebox songs, entity type tags, block transformers) into default components; the lambda gets a `HolderLookup.Provider` (`context.getOrThrow(key)`, `context.lookupOrThrow(Registries.X)`).

Removed/changed vs 1.21.x: `AxeItem`/`ShovelItem`/`HoeItem` (26.3), `SwordItem`/`DiggerItem`/`ArmorItem`/`TieredItem` (1.21.2+ already), `Item#getName()` reads `ITEM_NAME` component, `appendHoverText` is `@Deprecated` in favour of tooltip components, `EitherHolder` removed (26.1), `DyeItem` no longer takes a `DyeColor` (use `DataComponents.DYE`, 26.1), `SpawnEggItem.byId/getType/spawnEntity` now static (26.1).

## Creative tabs (fapi fabric-creative-tab-api-v1)

```java
// docsref/item/ModItems.java
public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ExampleMod.id("creative_tab"));
public static final CreativeModeTab TAB = FabricCreativeModeTab.builder()        // no Row/column needed (paginated)
    .icon(() -> new ItemStack(ModItems.GUIDITE_SWORD))                            // Supplier: lazy, fine
    .title(Component.translatable("itemGroup.example-mod"))
    .displayItems((params, output) -> { output.accept(ModItems.RUBY); output.accept(ModBlocks.RUBY_BLOCK); })
    .build();
Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, TAB);

// Add to vanilla tabs
CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(out -> out.accept(ModItems.RUBY));
CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(out -> out.accept(ModItems.MINI_GOLEM_SPAWN_EGG));
CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((tab, out) -> {});
// FabricCreativeModeTabOutput: accept, prepend, insertAfter(ItemLike|ItemStack|Predicate, ...), insertBefore(...), with TabVisibility
```
Vanilla tab keys: `BUILDING_BLOCKS, COLORED_BLOCKS, NATURAL_BLOCKS, FUNCTIONAL_BLOCKS, REDSTONE_BLOCKS, TOOLS_AND_UTILITIES, COMBAT, FOOD_AND_DRINKS, INGREDIENTS, SPAWN_EGGS, OP_BLOCKS` (src: common world/item/CreativeModeTabs.java). Renamed in 26.1 from `ItemGroupEvents`/`FabricItemGroup`/`FabricItemGroupEntries`.

## Spawn eggs, block items, buckets, misc item types

- Spawn egg: `register(ids.MINI_GOLEM_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntityTypes.MINI_GOLEM).dispensed(DispenseBehaviorIds.SPAWN_EGG))` (26.4; `spawnEgg(type)` is gone; `spawns` sets `ENTITY_DATA` + feature flags, `dispensed` gives dispenser support; vanilla `Items.registerSpawnEgg`). Check an egg's type with `SpawnEggItem.spawnsEntity(stack, type)` (was `getType`). The entity type must be initialized first (class-load order). Spawn egg colours are no longer item properties: give it an item model/texture like any item (client doc).
- Block item: `new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey))`. Without `useBlockDescriptionPrefix()` the name key is `item.<ns>.<path>` instead of `block.<ns>.<path>`. Vanilla `Items.registerItem` calls `blockItem.registerBlocks(Item.BY_BLOCK, item)`; Fabric's registry-sync `BlockItemTracker` does this for you on `Registry.register`, so `block.asItem()` works. Variants: `DoubleHighBlockItem`, `StandingAndWallBlockItem`, `PlaceOnWaterBlockItem`, `ScaffoldingBlockItem`, `HangingSignItem`, `GameMasterBlockItem`.
- Bucket for a custom fluid: `props -> new BucketItem(ModFluids.ACID_FLUID, props)` with `.craftRemainder(Items.BUCKET).stacksTo(1).dispensed(DispenseBehaviorIds.FILLED_BUCKET)` (vanilla `Items.LAVA_BUCKET`).
- Projectile items: implement `ProjectileItem#asProjectile(Level, Position, ItemStack, Direction)` and give the item `.dispensed(DispenseBehaviorIds.DEFAULT_PROJECTILE)` for dispenser support (26.4: dispensers are data-driven; `DispenserBlock.registerProjectileBehavior` is gone) (see entities doc).
- Dye: `.component(DataComponents.DYE, DyeColor.RED)` + tags `minecraft:dyes`, `wolf_collar_dyes`, `cat_collar_dyes`, `loom_dyes` (26.1).
- Music disc: `.jukeboxPlayable(ResourceKey<JukeboxSong>)` + `data/<ns>/jukebox_song/<id>.json` (data-driven only).

## Item model/texture link (pointers only)

`ITEM_MODEL` defaults to the item id -> `assets/<ns>/items/<path>.json` (item model definition, 1.21.4+) -> e.g. `{"model":{"type":"minecraft:model","model":"<ns>:item/<path>"}}` -> `assets/<ns>/models/item/<path>.json` -> `textures/item/<path>.png`. Lang: `assets/<ns>/lang/en_us.json` keys `item.<ns>.<path>`, `block.<ns>.<path>`. Override model id: `Item.Properties#modelId(Identifier)` (Fabric) or `.component(DataComponents.ITEM_MODEL, id)`. Datagen: `FabricModelProvider` (`../toolchain/datagen.md`).
