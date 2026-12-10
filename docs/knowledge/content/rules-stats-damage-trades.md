<!-- dte:A2,A1 -->

# Game rules, statistics, damage types, villager trades, other registrables

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Game rules (fapi fabric-game-rule-api-v1)

```java
// docsref/gamerule/ExampleModGameRules.java
public static final GameRule<Boolean> BAD_VISION = GameRuleBuilder.forBoolean(false)
        .category(GameRuleCategory.MISC).buildAndRegister(ExampleMod.id("bad_vision"));      // registers to BuiltInRegistries.GAME_RULE
public static final GameRule<Integer> MY_INT = GameRuleBuilder.forInteger(1).range(0, 10).buildAndRegister(ExampleMod.id("my_int"));
// forDouble(...), forEnum(E default); .codec(...), .argumentType(...), .requiredFeatures(...)
boolean v = serverLevel.getGameRules().get(BAD_VISION);     // GameRules#get(GameRule<T>) -> T
GameRuleEvents.changeCallback(BAD_VISION).register(...);    // ValueUpdate<T>
```
Game rules are registry entries keyed by `Identifier` (vanilla ids are snake_case, e.g. `minecraft:mob_griefing`, `GameRules.MOB_GRIEFING`), package `net.minecraft.world.level.gamerules`.

## Statistics

```java
// docsref/stats/ModStats.java, mirrors common stats/Stats.java makeCustomStat
public static final Identifier FRIENDSHIPS_MADE = register("friendships_made", StatFormatter.DEFAULT);
private static Identifier register(String name, StatFormatter f) {
    Identifier id = ExampleMod.id(name);
    Registry.register(BuiltInRegistries.CUSTOM_STAT, id, id);
    Stats.CUSTOM.get(id, f);       // creates the Stat
    return id;
}
player.awardStat(FRIENDSHIPS_MADE);  player.awardStat(Stats.ITEM_USED.get(item));
```
Lang: `stat.<ns>.<path>`.

## Damage types

Data-driven (`data/<ns>/damage_type/<path>.json`: `message_id`, `scaling`, `exhaustion`, optional `effects`, `death_message_type`) + tags (`tags/damage_type/...`, e.g. `minecraft:bypasses_armor`, `is_fire`). Code:
```java
public static final ResourceKey<DamageType> TATER = ResourceKey.create(Registries.DAMAGE_TYPE, ExampleMod.id("tater"));
DamageSource src = level.damageSources().source(TATER);            // also source(key, cause) / source(key, direct, causing)
entity.hurtServer(serverLevel, src, 5.0f);                          // hurt() is gone; hurtServer is server-only
```
(src: common world/damagesource/DamageSources.java:84; docsref/damage/TaterBlock.java.) Datagen: `FabricDynamicRegistryProvider` (docsref client `datagen/ExampleModDamageTypesProvider.java`). Lang: `death.attack.<message_id>`.

## Villager trades and professions (26.1+, data-driven)

- Trade: `data/<ns>/villager_trade/<path>.json`:
```json
{ "wants": { "id": "minecraft:emerald", "count": 3 }, "gives": { "id": "minecraft:kelp" }, "max_uses": 12, "reputation_discount": 0.05 }
```
- Trade set per level: `data/minecraft/trade_set/<profession>/level_1.json` = `{ "amount": 2, "random_sequence": "...", "trades": "#minecraft:<profession>/level_1" }`.
- Add a trade to a vanilla profession: add your trade id to tag `data/minecraft/tags/villager_trade/<profession>/level_N.json` (`"replace": false`). Wandering trader trades live under `villager_trade/wandering_trader/`.
- Fabric `TradeOfferHelper` removed. Remaining code hooks (fapi fabric-content-registries-v0 `VillagerInteractionRegistries`): `registerGatherableItem(ItemLike)`, `registerCompostable(ItemLike)` (farmer composts it), `registerGiftLootTable(ResourceKey<VillagerProfession>, ResourceKey<LootTable>)` (hero of the village). Villager food value is `DataComponents.VILLAGER_FOOD` / `Item.Properties#villagerFood(int nutrition)` (26.3). Extra trade cost: `DataComponents.ADDITIONAL_TRADE_COST`.
- New profession: register a POI with vanilla `PoiTypes.register(ResourceKey<PoiType> key, Set<BlockState> states, int maxTickets, int validRange)` (26.4: no registry argument; Fabric's `PoiHelper` is gone from fabric-object-builder-api-v1 in 26.4), then a `VillagerProfession` in `BuiltInRegistries.VILLAGER_PROFESSION`. It is a record `(Component name, Predicate<Holder<PoiType>> heldJobSite, Predicate<Holder<PoiType>> acquirableJobSite, ImmutableSet<Item> requestedItems, ImmutableSet<Block> secondaryPoi, @Nullable SoundEvent workSound, Int2ObjectMap<ResourceKey<TradeSet>> tradeSetsByLevel)` (src: common world/entity/npc/villager/VillagerProfession.java). Trade sets are referenced per level, so ship `trade_set` JSON for your keys. UNVERIFIED end-to-end (no testmod).

## Other registrable things (quick pointers)

- **Attributes**: `Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, id, new RangedAttribute(id.toLanguageKey(), default, min, max).setSyncable(true))` (docsref/entity/attribute/ModAttributes.java). See entities doc.
- **Game events**: `BuiltInRegistries.GAME_EVENT`; vibration frequency via `VibrationFrequencyRegistry.register(ResourceKey<GameEvent>, int)`.
- **Criteria/advancement triggers**: `BuiltInRegistries.TRIGGER_TYPES`; 26.3 `ContextAwarePredicate` removed, instances take `Optional<Holder<LootItemCondition>>` (docsref/advancement/).
- **Menus**: `BuiltInRegistries.MENU` (fapi fabric-menu-api-v1; menu doc).
- **Saved data / attachments**: fabric-data-attachment-api-v1 to attach data to vanilla entities, block entities, chunks, levels (docsref/attachment/).
- **Number providers / block state providers / block predicates**: register `MapCodec`s to `CONTEXT_INT_PROVIDER_TYPE`, `CONTEXT_FLOAT_PROVIDER_TYPE`, `BLOCK_STATE_PROVIDER_TYPE` (26.3: registries hold the `MapCodec` directly; `BlockStateProviderType`, `PlacementModifierType`, `StructurePlacementType` removed; method `type()` renamed `codec()`), `BLOCK_PREDICATE_TYPE`.
