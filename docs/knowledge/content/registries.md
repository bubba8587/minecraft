<!-- dte:A2,A1 -->

# Registries

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Static (built-in) registries

`net.minecraft.core.registries.BuiltInRegistries` (fields verified, src: common core/registries/BuiltInRegistries.java): `BLOCK, ITEM, ENTITY_TYPE, BLOCK_ENTITY_TYPE, FLUID, SOUND_EVENT, PARTICLE_TYPE, MOB_EFFECT, POTION, ATTRIBUTE, DATA_COMPONENT_TYPE, CREATIVE_MODE_TAB, RECIPE_TYPE, RECIPE_SERIALIZER, RECIPE_BOOK_CATEGORY, RECIPE_DISPLAY, SLOT_DISPLAY, MENU, GAME_EVENT, GAME_RULE, CUSTOM_STAT, STAT_TYPE, VILLAGER_PROFESSION, VILLAGER_TYPE, POINT_OF_INTEREST_TYPE, MEMORY_MODULE_TYPE, SENSOR_TYPE, ACTIVITY, LOOT_POOL_ENTRY_TYPE, LOOT_FUNCTION_TYPE, LOOT_CONDITION_TYPE, CONTEXT_FLOAT_PROVIDER_TYPE, CONTEXT_INT_PROVIDER_TYPE, FLOAT_PROVIDER_TYPE, INT_PROVIDER_TYPE, BLOCK_PREDICATE_TYPE, BLOCK_STATE_PROVIDER_TYPE, FEATURE_TYPE, CARVER_TYPE, PLACEMENT_MODIFIER_TYPE, STRUCTURE_TYPE, ..., ENCHANTMENT_EFFECT_COMPONENT_TYPE, ENCHANTMENT_ENTITY_EFFECT_TYPE, ENCHANTMENT_LOCATION_BASED_EFFECT_TYPE, ENCHANTMENT_VALUE_EFFECT_TYPE, ENCHANTMENT_LEVEL_BASED_VALUE_TYPE, ENCHANTMENT_PROVIDER_TYPE, CONSUME_EFFECT_TYPE, DATA_COMPONENT_PREDICATE_TYPE, ENTITY_SUB_PREDICATE_TYPE, TRIGGER_TYPES, MAP_DECORATION_TYPE, DIALOG_TYPE, ENVIRONMENT_ATTRIBUTE, SLOT_SOURCE_TYPE, CONTEXT_KEY_SET, DATA_COMPONENT_INITIALIZERS, ...`. Gone: `BLOCK_TYPE` (26.3), `FEATURE` is now the dynamic configured-feature registry (`FEATURE_TYPE` holds feature codecs, 26.3).

Registry keys for `ResourceKey.create`: `net.minecraft.core.registries.Registries.ITEM`, `.BLOCK`, `.ENTITY_TYPE`, `.DAMAGE_TYPE`, `.ENCHANTMENT`, `.LOOT_TABLE`, `.RECIPE`, `.BLOCK_TRANSFORMER`, `.CONTEXT_INT_PROVIDER`, ...

```java
// src: common core/Registry.java
static <V, T extends V> T register(Registry<V> registry, ResourceKey<V> key, T value);
static <V, T extends V> T register(Registry<V> registry, Identifier id, T value);
static <T> T register(Registry<? super T> registry, String name, T value); // Identifier.parse(name)!
static <R, T extends R> Holder.Reference<T> registerForHolder(Registry<R> registry, ResourceKey<R> key, T value);
static <R, T extends R> Holder.Reference<T> registerForHolder(Registry<R> registry, Identifier id, T value);
```
Lookup: `registry.getValue(ResourceKey|Identifier)` (nullable), `getOptional(...)`, `getValueOrThrow(key)`, `get(Identifier)` -> `Optional<Holder.Reference<T>>`, `getKey(T)` -> Identifier, `getResourceKey(T)`, `containsKey(...)`, `wrapAsHolder(T)`. `HolderGetter#getOrThrow(ResourceKey)` / `getOrThrow(TagKey)` -> `HolderSet.Named`.

Canonical mod pattern (ids separate from objects, like vanilla since 26.2):
```java
public static final String MOD_ID = "example-mod";
public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MOD_ID, path); }

public final class ModItemIds {
    public static final ResourceKey<Item> RUBY = ResourceKey.create(Registries.ITEM, ExampleMod.id("ruby"));
}
public final class ModBlockItemIds { // net.minecraft.references.BlockItemId(ResourceKey<Block> block, ResourceKey<Item> item)
    public static final BlockItemId RUBY_BLOCK = new BlockItemId(
        ResourceKey.create(Registries.BLOCK, ExampleMod.id("ruby_block")),
        ResourceKey.create(Registries.ITEM, ExampleMod.id("ruby_block")));
}
```
(`BlockItemId.create(String)` exists but uses the `minecraft` namespace; build the record yourself. src: common references/BlockItemId.java.)

Class-loading: static-final registration fields only run when the class is loaded, so call an empty `ModItems.initialize()` from `ModInitializer#onInitialize`. Register everything during mod init; static registries are frozen after init and registering later throws.

## Dynamic (datapack) registries

Loaded per world from `data/<ns>/<registry path>/...json`. List (src: common resources/RegistryDataLoader.java):
- `WORLD_REGISTRIES`: dimension_type, worldgen/biome, chat_type, worldgen/configured_carver, worldgen/feature (26.3), worldgen/placed_feature, worldgen/structure, structure_set, processor_list, template_pool, noise_settings, noise, density_function, worldgen/material_rule (26.3), worldgen/material_condition (26.3), world_preset, flat_level_generator_preset, trim_pattern, trim_material, trial_spawner, wolf/pig/frog/cat/cow/chicken/zombie_nautilus `_variant`, wolf/pig/cat/cow/chicken `_sound_variant`, sulfur_cube_archetype (26.2), painting_variant, damage_type, multi_noise_biome_source_parameter_list, banner_pattern, enchantment, enchantment_provider, jukebox_song, instrument, test_environment, test_instance, dialog, world_clock, timeline, **villager_trade, trade_set** (26.1), **decorated_pot_pattern**, **block_transformer** (26.3), **worldgen/block_state_provider** (26.3).
- `DIMENSION_REGISTRIES`: dimension (level stems).
- `RELOADABLE_REGISTRIES` (26.3, reloaded by `/reload`, NOT synced to clients): loot_table, predicate, context_float_provider, context_int_provider, item_modifier, slot_source, advancement, recipe.
- `SYNCHRONIZED_REGISTRIES`: subset sent to clients (biome, chat_type, trims, variants, painting, damage_type, banner_pattern, enchantment, jukebox_song, instrument, dialog, ...).

Code never `Registry.register`s into these; you ship JSON (or datagen via `FabricDynamicRegistryProvider`) and reference by `ResourceKey`. Resolve at runtime: `level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key)`; in item/datagen code use the `HolderLookup.Provider` you are handed.

Custom dynamic registries (fapi fabric-registry-sync-v0 `DynamicRegistries`):
```java
public static final ResourceKey<Registry<MyData>> MY_DATA = ResourceKey.createRegistryKey(ExampleMod.id("my_data"));
DynamicRegistries.register(MY_DATA, MyData.CODEC);                  // not synced
DynamicRegistries.registerSynced(MY_DATA, MyData.CODEC);            // synced (same codec)
DynamicRegistries.registerSynced(MY_DATA, serverCodec, clientCodec, DynamicRegistries.SyncOption.SKIP_WHEN_EMPTY);
DynamicRegistries.registerReloadable(MY_DATA, MyData.CODEC);        // 26.3: reloadable, never synced
```
Files for a modded registry key `example-mod:my_data` live at `data/<entry ns>/example-mod/my_data/<entry>.json` and tags at `data/<ns>/tags/example-mod/my_data/`: Fabric's `RegistriesMixin` prefixes non-`minecraft` registry namespaces in `Registries.elementsDirPath`/`tagsDirPath` (vanilla registries keep the bare path, e.g. `item`, `tags/item`) (src: fapi fabric-registry-sync-v0 mixin/registry/sync/RegistriesMixin.java, test RegistryKeysTest asserts `registry-keys/test`). `DynamicRegistrySetupCallback.EVENT` lets you hook `registerEntryAdded` on dynamic registries. Example: `docsref/dynamic_registries/`.

## Custom static registries + registry sync

```java
// src: fapi fabric-registry-sync-v0 api/event/registry/FabricRegistryBuilder.java
public static final ResourceKey<Registry<Spell>> SPELL_KEY = ResourceKey.createRegistryKey(ExampleMod.id("spell"));
public static final MappedRegistry<Spell> SPELLS = FabricRegistryBuilder.create(SPELL_KEY)
        .attribute(RegistryAttribute.SYNCED)   // SYNCED | MODDED | OPTIONAL | SAVE_DATA_VALIDATED
        .buildAndRegister();
// createDefaulted(key, defaultId) -> DefaultedMappedRegistry
```
(Javadoc in that file says `createSimple`; the method is `create`.)

Registry sync: Fabric remaps numeric IDs of modded static registries (items, blocks, ...) between server and client on join. A client missing a registered entry from a synced registry is disconnected unless the registry is `OPTIONAL`. Events: `RegistryEntryAddedCallback.event(registry)`, `RegistryIdRemapCallback`. Don't persist raw int IDs; persist `Identifier`s/codecs.

## Content that is data-driven only (no code registration path)

Ship JSON (see the datapack doc) and reference by `ResourceKey`: painting variants (+ `tags/painting_variant/placeable`), jukebox songs (`Item.Properties#jukeboxPlayable(ResourceKey<JukeboxSong>)`), banner patterns, armor trim materials/patterns (`Item.Properties#trimMaterial(key)`), instruments (goat horns), decorated pot patterns (`Item.Properties#potPattern(key)`), enchantments, enchantment providers, damage types, all mob variants and sound variants, sulfur cube archetypes, chat types, dialogs, world clocks/timelines, trial spawner configs, villager trades/trade sets, block transformers, block state providers, number providers (`context_int_provider`/`context_float_provider`), predicates, item modifiers, loot tables, recipes (incl. brewing), advancements, biomes/worldgen, dimension types, test instances. Code can still register the **types/codecs** these use (e.g. a new enchantment effect type, a new block state provider type, a new loot function type).
