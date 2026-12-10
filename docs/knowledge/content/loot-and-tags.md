<!-- dte:A2,A1 -->

# Loot tables and tags

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Loot tables

- Block drops default to `data/<ns>/loot_table/blocks/<path>.json` (key from block id; `BlockBehaviour.Properties#noLootTable()`, `overrideLootTable(Optional<ResourceKey<LootTable>>)`). Entities: `entities/<path>`, `EntityType.Builder#noLootTable()`.
- Loot tables are a reloadable registry (since 26.3); references are `Holder<LootTable>`/`ResourceKey<LootTable>`; conditions/functions can be registered (`predicate`, `item_modifier`) and referenced by id; `NumberProvider` split into `ContextIntProvider`/`ContextFloatProvider` (helpers `ContextIntProviders.exactly(n)`). Custom loot condition/function types: `LOOT_CONDITION_TYPE`/`LOOT_FUNCTION_TYPE` with a `MapCodec`; `LootItemConditionalFunction` ctor now takes a single `Optional<Holder<LootItemCondition>>` (26.3 primer). 26.4: `LootItemConditionalFunction.validate` is final, override `validateCustom(ValidationContext)` (abstract; may be empty); a `LootItemCondition` implements `@Nullable Boolean constantValue(ConstantConditionEvaluationContext)` (null = depends on context), and one that reads context implements `LootItemCondition.ContextUser` with `requiredContextParams()` (was `getReferencedContextParams`).
- Modify vanilla/other-mod loot (fapi fabric-loot-api-v3 `LootTableEvents`; v2 removed in 26.1):
```java
// src: fapi fabric-loot-api-v3 testmod LootTest.java
LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
    if (source.isBuiltin() && Blocks.WOOL.white().getLootTable().orElse(null) == key) {
        tableBuilder.pool(LootPool.lootPool().add(LootItem.lootTableItem(Items.GOLD_INGOT))
            .when(ExplosionCondition.survivesExplosion()).build());
    }
    // add entries to existing pools:
    tableBuilder.modifyPools(pool -> pool.add(LootItem.lootTableItem(Items.EMERALD)));
    // nested table reference now takes a Holder:
    // NestedLootTable.lootTableReference(registries.getOrThrow(BuiltInLootTables.ARMADILLO_SHED))
});
LootTableEvents.REPLACE.register((key, original, source, registries) -> null /* or replacement LootTable */);
LootTableEvents.ALL_LOADED.register((resourceManager, lootRegistry) -> {});
LootTableEvents.MODIFY_DROPS.register((Holder<LootTable> table, LootContext ctx, List<ItemStack> drops) -> {});
```
  `LootTableSource`: `VANILLA`, `MOD`, `DATA_PACK`, `REPLACED` (check `isBuiltin()`; only modify builtin tables to respect datapack overrides). Entity loot keys: `EntityTypes.X.getDefaultLootTable()`.
  **Gotcha (verified 2026-11-15, bubbas_infused_gems):** tables from vanilla's own feature packs (e.g. the trade rebalance's `chests/abandoned_mineshaft`, `ancient_city`, `desert_pyramid`, `jungle_temple`, `pillager_outpost`, enabled in the game-test world) arrive as `DATA_PACK` (`LootUtil.determineSource` maps only `PackSource.BUILT_IN` to `VANILLA`), so an `isBuiltin()` check silently skips them. Skip only `REPLACED` and let datapacks opt out through your own referenced table. `registries.getOrThrow(key)` in `MODIFY` resolves loot tables *and* item modifiers (`Registries.ITEM_MODIFIER`); `tableBuilder.apply(Holder<LootItemFunction>)` adds a table-level modifier (applied to nested-table output too, `getRandomItemsRaw`).
- Datagen: `FabricBlockLootSubProvider` / `FabricEntityLootSubProvider` / `SimpleFabricLootTableSubProvider` (renamed from `*LootTableProvider`/`*Generator` in 26.1). Vanilla 26.3 loot providers take a `LootTableSubProvider.Context` instead of a `HolderLookup.Provider`.

## Tags

```java
public static final TagKey<Item> GEMS = TagKey.create(Registries.ITEM, ExampleMod.id("gems"));
stack.is(GEMS); state.is(BlockTags.MINEABLE_WITH_PICKAXE); entity.is(EntityTypeTags.UNDEAD); // Entity is a TypedInstance<EntityType<?>>; EntityType itself has no is(TagKey) in 26.3 (use type.builtInRegistryHolder().is(tag))
holder.is(tag); BuiltInRegistries.ITEM.getTagOrEmpty(tag)  // iterate
```
- JSON at `data/<ns>/tags/<registry path>/<name>.json` (`tags/item`, `tags/block`, `tags/entity_type`, `tags/enchantment`, `tags/villager_trade/<profession>/...`, ...).
- Convention tags `c:` (fapi fabric-convention-tags-v2): `ConventionalItemTags` (e.g. `TOOLS`, `MELEE_WEAPON_TOOLS`, `WRENCH_TOOLS`, ingots/gems/ores...), `ConventionalBlockTags`, `ConventionalEntityTypeTags`, `ConventionalBiomeTags`, `ConventionalFluidTags`, `ConventionalEnchantmentTags`, `ConventionalPotionTags`, `ConventionalStructureTags`, `ConventionalBlockItemTags`; `TagUtil.isIn(tag, entry)`, `TagUtil.C_TAG_NAMESPACE = "c"`. Convention-tags v1 removed in 26.1, deprecated tags slated for 1.22 removed.
- Tag entry removal (fapi fabric-tag-api-v1, since 0.150.1/26.2): `"fabric:remove": ["minecraft:brick"]` next to `"values"`.
- Datagen 26.2: tag providers take `ResourceKey`s/`TagKey`s only (no raw objects); `FabricTagsProvider.ItemTagsProvider` etc. (renamed from `FabricTagProvider.*`).
  - `builder(tag).addTag(otherTag)` fails the datagen run ("Couldn't define tag ... missing following references") when `otherTag` is a vanilla tag the provider doesn't itself build (e.g. `ItemTags.PICKAXES`, `EntityTypeTags.UNDEAD`, `GameEventTags.VIBRATIONS`): use `forceAddTag(otherTag)` (fapi `FabricTagAppender`). Adding your entries to a vanilla tag (`builder(EntityTypeTags.SKELETONS).add(key)`) is fine. Tags of registries without a built-in provider class: `new FabricTagsProvider<GameEvent>(output, Registries.GAME_EVENT, registries)`. (Verified in bubbas_reworked_mobs datagen.)
