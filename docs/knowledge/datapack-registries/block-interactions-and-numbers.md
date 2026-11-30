<!-- dte:A2,A1 -->

# Block interactions and numbers (26.3)

Part of [Data-driven registries](README.md): scope, sources and the other parts are there.

## `block_transformer` (`src: net/minecraft/core/component/BlockTransformer.java`)

A file is a **list** of rules, tried in order. This is how axes strip, shovels flatten and hoes till.
The item points at a transformer through the `minecraft:block_transformer` component (vanilla: `minecraft:axe`, `minecraft:shovel`, `minecraft:hoe`). A pack can override those three files to change every axe/shovel/hoe, or give a custom item the component (in `give`, loot `set_components`, etc.).
Rule fields:
- `block_state_provider` (required; returning nothing means try the next rule)
- `sound?`, `particle?` (`none|scrape|wax_on|wax_off`), `disallowed_faces?`
- `loot?` (loot table key, e.g. `minecraft:till/rooted_dirt`), `drop_strategy?` (`from_middle|clicked_face`)
- `update_from_neighbors?` (true), `transform_type?` (`single_block|copper_chest`)
- `consume_on_use?` (true; stackable items), `item_damage_per_use?` (0; non-stackable)
```json
[ { "block_state_provider": { "type": "minecraft:rule_based", "rules": [
      { "if_true": { "type": "minecraft:all_of", "predicates": [
          { "type": "minecraft:matching_block_tag", "tag": "minecraft:turns_into_dirt_path" },
          { "type": "minecraft:matching_block_tag", "tag": "minecraft:air", "offset": [0, 1, 0] } ] },
        "then": { "id": "minecraft:dirt_path" } } ] },
    "disallowed_faces": ["down"], "item_damage_per_use": 1, "sound": "minecraft:item.shovel.flatten" } ]
```
(`jar: block_transformer/shovel.json`. In `axe.json`, `copy_properties{source:{id:"minecraft:stripped_oak_log",properties:{axis:"y"}}}` keeps the axis.)

## `context_int_provider` / `context_float_provider` (26.3, reloadable; `src: net/minecraft/world/level/storage/loot/providers/number/{ints,floats}/`)

Named, reusable number providers evaluated against a loot context. A file holds one provider: a bare number = constant, or a typed object (type list in `../datapacks/predicates-loot-item-modifiers.md`). They are used by:
- `/compute`, `data modify ... compute`
- loot `rolls`/`set_count`/etc. by ID, and other **reloadable** files (predicates, item modifiers, recipes, the providers themselves). Static registries cannot refer to them by ID: `villager_trade` `max_uses`/`xp`/`wants.count`, `trade_set.amount` and the like must be inline numbers or objects, or the server stops with `Registry does not exist: minecraft:context_int_provider` (verified on the server)
- item components `cooking_fuel` (burn time and speed: `cooking/time_*`, `cooking/speed_default`), `brewing_fuel` (`brewing/uses_default`, `brewing/speed_default`) and `compostable` (`compostable/low|low_medium|medium|medium_high|always_add_one`)

Contexts: `container_process` for furnace/brewing fuel (container, block_entity, block_state, origin), and the composter context with block_state.
```json
1.0
```
(`jar: context_float_provider/cooking/normal_speed_multiplier.json`; a whole file can be a bare number.)
```json
{ "type": "minecraft:number_dispatcher",
  "cases": [ { "condition": { "type": "minecraft:match_block", "blocks": "minecraft:composter", "state": { "level": "0" } }, "value": 1 } ],
  "default": { "type": "minecraft:weighted_list", "distribution": [ { "data": 1, "weight": 65 }, { "data": 0, "weight": 35 } ] } }
```
(`jar: context_int_provider/compostable/medium.json`.)
- `cooking/speed_default` = `conditional{condition:"minecraft:block/fast_cooking", on_true:"minecraft:cooking/fast_speed_multiplier", on_false:"...normal_speed_multiplier"}` (`ContextFloatProviders.bootstrap`). This is why blast furnace and smoker recipes now use the same `cookingtime` as furnaces.
- Overriding `context_int_provider/cooking/time_coal.json` changes coal's burn time globally, with no mod required.

## `slot_source` (26.3, reloadable; `src: net/minecraft/world/item/slot/SlotSources.java`)

Named slot selections used by `/item`, `execute if items|slots` and the `slots` loot entry. Vanilla ships none.
Types:
- `slot_range{slots: "container.*", source?: container|this|attacker|...|block_entity}` (default source `container`)
- `group{terms}`, which is also the inline list form
- `filtered{slot_source, item_filter}`
- `limit_slots{slot_source, limit}`
- `contents{slot_source, component}` (e.g. bundle/container contents)
- `empty`
```json
{ "type": "minecraft:filtered", "slot_source": { "type": "minecraft:slot_range", "slots": "hotbar.*" }, "item_filter": { "items": "#minecraft:swords" } }
```
Usage: `execute if items entity @s mypack:hotbar_swords * run ...`, or inline `item replace entity @s {type:"minecraft:slot_range",slots:"armor.*"} with minecraft:air`.

## `predicate`, `item_modifier`, `loot_table`, `advancement`, `recipe`

These are reloadable. Shapes are in `../datapacks/predicates-loot-item-modifiers.md`, `../datapacks/advancements-recipes-tags.md#advancements` and `../datapacks/advancements-recipes-tags.md#recipes-datansrecipejson`.
