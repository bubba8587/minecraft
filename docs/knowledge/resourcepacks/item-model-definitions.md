<!-- dte:A2,A1 -->

# Item model definitions (`assets/<ns>/items/<id>.json`)

Part of [Resource packs](README.md): scope, sources and the other parts are there.

Which file is used comes from the item stack's `minecraft:item_model` component (`DataComponents.ITEM_MODEL`, an `Identifier`). It defaults to the item ID, so `items/diamond.json` -> `assets/minecraft/items/diamond.json`. Custom items in a pure resource+data pack: set `item_model` to `mypack:ruby` and ship `assets/mypack/items/ruby.json`.

## Root (src: client `renderer/item/ClientItem.java`)

| Field | Type | Default |
|---|---|---|
| `model` | item model (below) | required |
| `hand_animation_on_swap` | bool | `true` |
| `oversized_in_gui` | bool | `false`. When true, the GUI does not clip the model to the 16x16 slot. |
| `swap_animation_scale` | float | `1.0` |

## Model types (`BuiltInClientRegistries.ITEM_MODEL_TYPE`, src: client `renderer/item/ItemModels.java`)

Every type except `empty` and `bundle/selected_item` accepts an optional `transformation`. This is either a 16-float row matrix or `{"translation":[3], "left_rotation":quat, "scale":[3], "right_rotation":quat}` (src: common `com/mojang/math/Transformation.java#EXTENDED_CODEC`).
- A quaternion is `[x,y,z,w]` or `{"angle":rad,"axis":[x,y,z]}`.
- Parent transformations compose with children. They are applied **after** the model's `display` transform.

| `type` | Fields |
|---|---|
| `minecraft:model` | `model` (model ID, required); `tints` (list of tint sources; index = face `tintindex`) |
| `minecraft:composite` | `models` (list of item models) |
| `minecraft:condition` | `property` + its fields; `on_true`; `on_false` |
| `minecraft:select` | `property` + its fields; `cases`: [{`when`: value or [values], `model`}]; `fallback` (optional) |
| `minecraft:range_dispatch` | `property` + its fields; `scale` (float, default 1, multiplies the value); `entries`: [{`threshold`: float, `model`}]; `fallback`. Picks the highest threshold <= value. |
| `minecraft:special` | `base` (model ID, which supplies `display`, particle texture and transforms); `model` (special model, `item-model-definitions.md#special-models-type-inside-specialmodel-src-client-rendererspecialspecialmodelrenderersjava`) |
| `minecraft:bundle/selected_item` | none. Renders the selected bundle item. |
| `minecraft:empty` | none |

Real example, jar `items/bow.json`:
```json
{ "model": { "type": "minecraft:condition", "property": "minecraft:using_item",
  "on_false": { "type": "minecraft:model", "model": "minecraft:item/bow" },
  "on_true": { "type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.05,
    "entries": [ { "threshold": 0.65, "model": { "type": "minecraft:model", "model": "minecraft:item/bow_pulling_1" } },
                 { "threshold": 0.9,  "model": { "type": "minecraft:model", "model": "minecraft:item/bow_pulling_2" } } ],
    "fallback": { "type": "minecraft:model", "model": "minecraft:item/bow_pulling_0" } } } }
```
Select with `local_time`, from jar `items/chest.json`:
```json
{ "model": { "type": "minecraft:select", "property": "minecraft:local_time", "pattern": "MM-dd",
  "cases": [ { "when": ["12-24","12-25","12-26"], "model": { "type": "minecraft:special", "base": "minecraft:item/chest",
               "model": { "type": "minecraft:chest", "texture": "minecraft:christmas" } } } ],
  "fallback": { "type": "minecraft:special", "base": "minecraft:item/chest",
                "model": { "type": "minecraft:chest", "texture": "minecraft:normal" } } } }
```

## `condition` properties (src: client `renderer/item/properties/conditional/*`)

| `property` | Extra fields |
|---|---|
| `minecraft:using_item` | none |
| `minecraft:broken` | none |
| `minecraft:damaged` | none |
| `minecraft:fishing_rod/cast` | none |
| `minecraft:bundle/has_selected_item` | none |
| `minecraft:selected` | none. True when the item is in the selected hotbar slot. |
| `minecraft:carried` | none. True when the item is on the cursor. |
| `minecraft:extended_view` | none. True while Shift shows the extended tooltip view. |
| `minecraft:view_entity` | none |
| `minecraft:keybind_down` | `keybind` (key mapping name, e.g. `"key.jump"`; invalid names fail to parse) |
| `minecraft:has_component` | `component` (component ID); `ignore_default` (bool, default false) |
| `minecraft:component` | `predicate` (data-component predicate type ID) + `value` (that predicate's body), from `DataComponentPredicate.singleCodec("predicate")` |
| `minecraft:custom_model_data` | `index` (int, default 0). Reads `flags[index]`. |

## `select` properties (src: client `renderer/item/properties/select/*`)

| `property` | Extra fields | `when` values |
|---|---|---|
| `minecraft:main_hand` | none | `left` / `right` |
| `minecraft:charge_type` | none | `none` / `rocket` / `arrow` |
| `minecraft:trim_material` | none | trim material ID |
| `minecraft:block_state` | `block_state_property` (string) | property value string, read from the `block_state` component |
| `minecraft:display_context` | none | `ItemDisplayContext` names (`gui`, `on_shelf`, ...) |
| `minecraft:local_time` | `pattern` (ICU date pattern, required); `locale` (default `""`); `time_zone` (optional) | formatted string |
| `minecraft:context_entity_type` | none | entity type ID |
| `minecraft:context_dimension` | none | dimension ID |
| `minecraft:component` | `component` (non-transient component ID) | values in that component's codec |
| `minecraft:custom_model_data` | `index` | `strings[index]` |

`when` accepts a single value or a list. Duplicate case values are rejected.

## `range_dispatch` properties (src: client `renderer/item/properties/numeric/*`)

| `property` | Extra fields |
|---|---|
| `minecraft:bundle/fullness` | none |
| `minecraft:damage` | `normalize` (bool, default true) |
| `minecraft:count` | `normalize` (default true) |
| `minecraft:cooldown` | none |
| `minecraft:time` | `source`: `daytime` / `moon_phase` / `random`; `wobble` (default true) |
| `minecraft:compass` | `target`: `none` / `lodestone` / `spawn` / `recovery`; `wobble` (default true) |
| `minecraft:crossbow/pull` | none |
| `minecraft:use_cycle` | `period` (positive float, default 1) |
| `minecraft:use_duration` | `remaining` (default false) |
| `minecraft:custom_model_data` | `index`. Reads `floats[index]`. |

## Special models (`type` inside `special.model`; src: client `renderer/special/SpecialModelRenderers.java`)

| `type` | Fields |
|---|---|
| `minecraft:banner` | `color` (dye); `attachment`: `ground` (default) / `wall` |
| `minecraft:bell` | none |
| `minecraft:book` | `open_angle`, `page1`, `page2` (floats; pages 0..1) |
| `minecraft:chest` | `texture` (ID under `textures/entity/chest/`, e.g. `minecraft:normal`, `christmas`, `ender`, `trapped`, `copper_*`); `openness` (0..1, default 0); `chest_type`: `single`/`left`/`right` |
| `minecraft:conduit` | none |
| `minecraft:copper_golem_statue` | `texture`; `pose`: `standing`/`sitting`/`running`/`star` |
| `minecraft:decorated_pot` | none. Reads `pot_decorations`. |
| `minecraft:end_cube` | `effect`: `portal` / `gateway` |
| `minecraft:head` | `kind`: `skeleton`/`wither_skeleton`/`player`/`zombie`/`creeper`/`piglin`/`dragon`; `texture` (optional override); `animation` (float, default 0) |
| `minecraft:player_head` | none. Reads `profile`. |
| `minecraft:shield` | none |
| `minecraft:shulker_box` | `texture` (e.g. `minecraft:shulker`); `openness` |
| `minecraft:trident` | none |

Removed in 26.2: `bed`, `standing_sign`, `hanging_sign`. Beds are now `composite` items of `block/<color>_bed_head` and `_foot` models; see jar `items/red_bed.json`.

## Tint sources (`tints[]`; src: client `color/item/ItemTintSources.java`)

| `type` | Fields |
|---|---|
| `minecraft:constant` | `value` (RGB int or [r,g,b] floats) |
| `minecraft:dye` | `default` (RGB). Reads `dyed_color`. |
| `minecraft:firework` | `default` |
| `minecraft:potion` | `default` |
| `minecraft:team` | `default` |
| `minecraft:grass` | `temperature`, `downfall` (0..1). Samples `colormap/grass.png`. |
| `minecraft:custom_model_data` | `index` (default 0), `default`. Reads `colors[index]`. |

(`minecraft:map_color` was removed in 26.3.)

Example, jar `items/grass_block.json`:
```json
{ "model": { "type": "minecraft:model", "model": "minecraft:block/grass_block",
  "tints": [ { "type": "minecraft:grass", "downfall": 1.0, "temperature": 0.5 } ] } }
```

## Mods adding new types

26.4 removed the `ID_MAPPER`s; each type has a client registry in `BuiltInClientRegistries` (src: client `core/registries/BuiltInClientRegistries.java`):
- `ITEM_MODEL_TYPE` (was `ItemModels.ID_MAPPER`)
- `ITEM_TINT_SOURCE_TYPE` (was `ItemTintSources.ID_MAPPER`)
- `CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE`
- `SELECT_ITEM_MODEL_PROPERTY_TYPE` (values are `SelectItemModelProperty.Type`)
- `RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE`
- `SPECIAL_MODEL_RENDERER_TYPE`

Register during client init: `Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, id, MyTint.MAP_CODEC)` (in-tree: `bubbas_infused_gems` `BubbasInfusedGemsClient`, `bubbas_totems_artifacts` `GraveTalismanGlow`).
