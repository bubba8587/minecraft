<!-- dte:A2,A1 -->

# Villager trading (26.1)

Part of [Data-driven registries](README.md): scope, sources and the other parts are there.

## `villager_trade` (`src: net/minecraft/world/item/trading/VillagerTrade.java`, `TradeCost.java`)

Fields:
- `wants{id, count? (int provider, default 1), components? (exact component map)}`, `additional_wants?`
- `gives` (ItemStackTemplate)
- `max_uses?` (default 4), `xp?` (default 1), `reputation_discount?` (float, default 0)
- `merchant_predicate?` (loot condition; context `villager_trade`: `this` = trader, `origin`)
- `given_item_modifier?` (item modifier, renamed from `given_item_modifiers` in 26.3; one that yields an empty stack discards the trade)
- `double_trade_price_enchantments?` (enchantment holder set)
```json
{ "wants": { "id": "minecraft:emerald" },
  "gives": { "id": "minecraft:iron_pickaxe" }, "max_uses": 1, "reputation_discount": 0.2,
  "given_item_modifier": [
    { "type": "minecraft:enchant_with_levels", "include_additional_cost_component": true, "levels": { "type": "minecraft:uniform", "min": 5, "max": 19 }, "options": "#minecraft:on_traded_equipment" },
    { "type": "minecraft:filtered", "item_filter": { "items": "minecraft:iron_pickaxe", "predicates": { "minecraft:enchantments": [{}] } }, "on_fail": { "type": "minecraft:discard" } } ] }
```
- `include_additional_cost_component` puts the transient `additional_trade_cost` component on the result, which raises the emerald cost.
- The wiki is right that this field does not accept item modifier IDs. The codec (`LootItemFunctions.CODEC`) would, but `villager_trade` is a static registry that loads before `item_modifier` exists, so `"given_item_modifier": "mypack:mod"` stops the server with `Registry does not exist: minecraft:item_modifier` (verified on the server). The same applies to `merchant_predicate` and the int/float provider fields: write them inline.

## `trade_set` (`TradeSet.java`)

`{trades: villager_trade holder set (usually a tag), amount: int provider, allow_duplicates?: false, random_sequence?}`.
- Vanilla file keys: `<profession>/level_<1..5>` and `wandering_trader/{buying,common,uncommon}`.
- The profession → trade-set mapping is **hardcoded** in `VillagerProfession.tradeSetsByLevel` (built-in registry). Data packs change trades by overriding those trade_set files or the villager_trade tags (`tags/villager_trade/<profession>/level_N`, `common_smith/level_N`). They cannot add new professions.
```json
{ "amount": 2, "random_sequence": "minecraft:trade_set/armorer/level_1", "trades": "#minecraft:armorer/level_1" }
```
`tags/villager_trade/armorer/level_1.json` = `{"values":["#minecraft:common_smith/level_1","minecraft:armorer/1/emerald_iron_leggings", ...]}`. The `trade_rebalance` experimental pack (`jar: datapacks/trade_rebalance/data/minecraft/...`) is a complete worked example of overriding them.
