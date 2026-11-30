<!-- dte:A2,A1 -->

# Predicates, loot tables, item modifiers (26.3 shapes)

Part of [Data packs](README.md): scope, sources and the other parts are there.

Codecs: `src: net/minecraft/world/level/storage/loot/{LootTable,LootPool}.java`, `entries/LootPoolEntries.java`, `functions/LootItemFunctions.java`, `predicates/LootItemConditionTypes.java`, `providers/number/**`, `parameters/LootContextParamSets.java`.

## The holder rule (applies everywhere in 26.3)

Every field typed as predicate, item modifier, loot table, number provider, slot source, recipe or advancement accepts the forms below. **Exception: files in static (world) registries** (`villager_trade`, `trade_set`, `enchantment`, worldgen, ...) load before the reloadable registries exist, so there only the inline form works. An ID there stops the server with `Registry does not exist: minecraft:context_int_provider` (or `minecraft:item_modifier`, ...), e.g. `villager_trade.max_uses: "mypack:rolls"` or `given_item_modifier: "mypack:mod"` (verified on the server). IDs do work in reloadable files (loot tables, predicates, item modifiers, recipes, advancements, the providers themselves) and in commands:
- an **inline object**, or
- a **string ID** (a reference into the registry folder).

List-typed fields (e.g. `all_of.terms`, `sequence.functions`, `slot_source group.terms`) accept a single ID, a list of IDs, a list of inline values, a **mix**, or a `#tag`. Inline lists are only allowed in top-level files. Because of this the old `reference` types were removed.

## Predicate file (`data/<ns>/predicate/*.json`)

```json
{ "type": "minecraft:match_tool", "predicate": { "items": "minecraft:shears" } }
```
- Condition types: `inverted{term}`, `any_of{terms}`, `all_of{terms}`, `random_chance{chance: float provider}`, `random_chance_with_enchanted_bonus`, `entity_properties{entity, predicate}`, `killed_by_player`, `entity_scores{entity, scores:{obj: int range}}`, `match_block`, `match_tool{predicate}`, `table_bonus`, `survives_explosion`, `damage_source_properties`, `location_check`, `weather_check`, `time_check{clock, value, period?}`, `int_value_check{value, test}`, `float_value_check{value, test}`, `enchantment_active_check`, `environment_attribute_check{attribute, value}`.
- Entity targets (`entity`): `this`, `attacker`, `direct_attacker`, `attacking_player`, `target_entity`, `interacting_entity`.
- Vanilla predicates now exist: `minecraft:tool/can_shear`, `minecraft:tool/can_silk_touch`, `minecraft:block/fast_cooking` (`jar: predicate/`).

## Entity predicate body (since 26.2: component-style map)

```json
{
  "minecraft:entity_type": "#minecraft:skeletons",
  "minecraft:flags": { "is_on_fire": true },
  "minecraft:equipment": { "mainhand": { "items": "minecraft:bow" } },
  "minecraft:type_specific/player": { "gamemode": ["survival"], "food": { "level": { "max": 6 } } },
  "minecraft:entity_tags": { "all_of": ["boss"], "none_of": ["dead"] }
}
```
- Keys (`EntitySubPredicates`) are identifiers, so the `minecraft:` prefix may be left out (`"equipment": {...}` loads; refpack `predicate/holding_flint.json`): `components distance effects entity_tags entity_type equipment flags location movement movement_affected_by nbt passenger periodic_tick predicates slots stepping_on targeted_entity team vehicle type_specific/cube_mob type_specific/fishing_hook type_specific/lightning type_specific/player type_specific/raider type_specific/sheep`.
- Mob variants are matched through `components`/`predicates`, e.g. `"minecraft:components": {"minecraft:villager/variant": "minecraft:desert"}`.

## Loot table

```json
{
  "type": "minecraft:block",
  "random_sequence": "mypack:blocks/thing",
  "modifier": { "type": "minecraft:explosion_decay" },
  "pools": [
    {
      "rolls": 1,
      "bonus_rolls": 0.0,
      "condition": "minecraft:tool/can_silk_touch",
      "modifier": [ { "type": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 1, "max": 3 } } ],
      "entries": [
        { "type": "minecraft:item", "name": "minecraft:diamond", "weight": 1,
          "condition": { "type": "minecraft:match_block", "blocks": "minecraft:wheat", "state": { "age": "7" } } }
      ]
    }
  ]
}
```
- `rolls` is a context_int_provider, `bonus_rolls` a context_float_provider. An int constant can be written as a bare number (`ConstantValue.INLINE_CODEC`).
- `type` = loot context param set: `empty generic chest command command_slot_source command_compute_default command_compute_position command_compute_entity selector villager_trade fishing entity equipment archaeology gift barter vault advancement_reward advancement_entity advancement_location block_use block shearing entity_interact block_interact container_process enchanted_damage enchanted_item enchanted_location enchanted_entity hit_block`.
- Entry types: `empty item loot_table dynamic tag slots alternatives sequence group`. Every entry has `condition?` and `modifier?`.
  - `tag` uses `items` + `expand`.
  - `loot_table` uses `value` (ID/list/inline/tag) + `expand`.
  - `slots` (new) uses `slot_source`.
- Loot function types (`LootItemFunctions.bootstrap`): `set_count set_item enchant_with_levels enchant_randomly set_enchantments set_custom_data set_components furnace_smelt enchanted_count_increase set_damage set_attributes set_name exploration_map set_stew_effect copy_name set_contents modify_contents filtered limit_count apply_bonus set_loot_table explosion_decay set_lore fill_player_head copy_custom_data copy_state set_banner_pattern set_potion set_random_dyes set_random_potion set_instrument sequence copy_components set_fireworks set_firework_explosion set_book_cover set_written_book_pages set_writable_book_pages toggle_tooltips set_ominous_bottle_amplifier set_custom_model_data discard`. Every function takes `condition?`.
- Item modifier file (`data/<ns>/item_modifier/*.json`): exactly **one typed function object**. The registry loads files with `LootItemFunctions.TYPED_CODEC`, so a bare top-level list fails with `Not a JSON object` and stops the server; wrap several functions in `{"type":"minecraft:sequence","functions":[...]}` (`functions` is a holder set: inline objects, IDs or a `#tag`). The bare-list shorthand only works in *fields* typed as a modifier (`modifier`, `given_item_modifier`, inline SNBT in `item modify`), which use `DIRECT_CODEC` (src: `RegistryDataLoader.RELOADABLE_REGISTRIES`, `LootItemFunctions.java`; verified on the 26.3 server). Use it with `item modify entity @s weapon.mainhand mypack:upgrade`.

## Number providers (`context_int_provider` / `context_float_provider`)

- Int types: `abs avg binomial{n,p} conditional{condition,on_true,on_false?} constant{value} sub{left,right} environment_attribute{attribute} from_float{input} max/min/add/mul/avg{inputs} floor_mod floor_div mod div{left,right} negate{input} number_dispatcher{cases:[{condition,value}],default?} pow{base,exponent} score{target,score} storage{storage,path} uniform{min,max} weighted_list{distribution:[{data,weight}]}`.
- Float types: `abs avg ceil conditional constant cos sub enchantment_level{amount} environment_attribute floor from_int length{inputs} max min mod negate number_dispatcher pow mul div round sin sqrt storage add truncate uniform weighted_list`.
- Field names are verified from codecs (`AggregateProvider`→`inputs`, `BinaryProvider`→`left/right`, `UnaryProvider`→`input`, `RangeProvider`→`min/max`, `PowerProvider`→`base/exponent`, `StoredNumberAccess`→`storage/path`, `ScoreboardValue`→`target/score`). The wiki's older snapshot text (`summands`, `operands`, `number_provider`) is **outdated**.
- Score target forms: `{type:"minecraft:fixed",name:"#x"}` or `{type:"minecraft:context",target:"this"}`.
