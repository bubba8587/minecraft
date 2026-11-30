<!-- dte:A2,A1 -->

# Selectors, scoreboards, storage and text components

Part of [Data packs](README.md): scope, sources and the other parts are there.

## Selectors and argument syntax

- Selectors (`EntitySelectorParser`): `@p @a @r @s @e @n` (`@n` = nearest entity).
- Options (`EntitySelectorOptions`): `name distance level x y z dx dy dz x_rotation y_rotation limit sort gamemode team tag nbt scores advancements type predicate`. Negate with `!`, e.g. `type=!#minecraft:skeletons`, `predicate=!mypack:in_water`.
- Ranges: `1..5`, `..5`, `5..`, `-1.5..`.
- Coordinates: absolute, `~` relative, `^` local.
- Time arguments: `10`, `10t`, `2s`, `1d`.
- Block predicate: `#minecraft:logs[axis=y]{...}`.
- Block state: `minecraft:oak_log[axis=x]`.
- Resource-or-ID arguments (`ResourceOrIdArgument`) accept a registry ID **or** inline SNBT for: `loot_table`, `predicate` (`execute if predicate`), item modifier (`item modify`), dialog, feature (`place feature`), float/int providers (`compute`), and slot source. Example: `execute if predicate {type:"minecraft:random_chance",chance:0.5} run say lucky`.
- Item stack argument (`ItemParser`): `id[component=value, !component, ...]`, e.g.:
  - `give @s minecraft:diamond_sword[enchantments={"minecraft:sharpness":5},custom_name={text:"Edge",italic:false},!minecraft:tooltip_display] 1`
  - Component values are SNBT run through the component's codec. Enchantments are a bare map `{id:level}` with no `levels` wrapper. `custom_name`/`item_name`/`lore` take a text component directly (SNBT), not a JSON string. `!comp` removes a default component.
- Item predicate (`ItemPredicateArgument`, `ComponentPredicateParser`): `<id|#tag|*>[<test>,...]`. Tests:
  - `comp` (present), `comp=value` (exact)
  - `pred~value` (data-component predicate, e.g. `damage~{durability:{min:3}}`, `enchantments~[{enchantments:"#minecraft:mining"}]`, `custom_data~{key:1}`)
  - `count=5` or `count~{min:2}`
  - `!test` (negate), `a|b` (alternatives)
  - Example: `clear @s *[custom_data~{mypack:{token:1b}}]`.
  - `custom_data~` compares NBT **with types**: `{relic:1}` (int) does not match a stored `relic:1b`. JSON files that write custom data (`set_components`/`set_custom_data` in loot, item stacks in recipes) store a JSON number such as `1` as a **byte** (`1b`), so match it with `1b` (verified on the server: refpack `item_modifier/named_relic.json` + `function/loot_demo.mcfunction`).

## Scoreboards and storage

- Objectives: `scoreboard objectives add <name> <criterion> [<display>]`. Criteria include `dummy`, `trigger`, `deathCount`, `playerKillCount`, `totalKillCount`, `health`, `xp`, `level`, `food`, `air`, `armor`, `minecraft.<stat_type>:<ns>.<id>` (e.g. `minecraft.used:minecraft.carrot_on_a_stick`, `minecraft.custom:minecraft.jump`), and team kill criteria.
- Fake players (`#temp`, `$x`) are fine as score holders.
- Math: `scoreboard players operation <t> <o> (+=|-=|*=|/=|%=|=|<|>|><) <s> <o>`. Division floors.
- Command storage: `data modify storage <ns:id> <path> ...`. It persists per world in `world/data/<namespace>/command_storage.dat` (26.1 split per namespace; `DimensionStorageFileFix` migrates the old `command_storage_<ns>.dat`). Storage is fast compared to entity NBT and is the standard place for state, macro arguments and lists.
- `execute store result storage ns:x path int 1 run ...` is the bridge from command results to NBT. `execute store result score ... run data get storage ...` goes the other way.

## Text components: JSON files vs SNBT in commands

- **JSON files** (advancement title, `pack.description`, dialogs, chat_type, item components in loot/recipes) use the JSON codec: `{"text":"Hi","color":"gold","bold":true}`.
- **Commands** parse components as **SNBT** (`ComponentArgument` → `SnbtGrammar` → `ComponentSerialization.CODEC`). Examples (`ComponentArgument.EXAMPLES`): `"hello world"`, `'hello world'`, `{text:"hello world"}`, `[""]`.
  ```mcfunction
  tellraw @a {text:"Click",color:"aqua",underlined:true,click_event:{action:"run_command",command:"/trigger menu"},hover_event:{action:"show_text",value:"Opens menu"}}
  tellraw @a [{selector:"@s"},{text:" has "},{score:{name:"@s",objective:"points"}}]
  ```
- Style keys (`Style.java`): `color shadow_color bold italic underlined strikethrough obfuscated click_event hover_event insertion font`. They are **snake_case** (since 1.21.5): `click_event`/`hover_event`, not `clickEvent`.
- `click_event.action` (`ClickEvent.Action`):
  - `open_url{url}`, `open_file{path}`, `run_command{command}`, `suggest_command{command}`
  - `change_page{page:int}`, `copy_to_clipboard{value}`
  - `show_dialog{dialog: ID or inline}`, `custom{id, payload?}`
- `hover_event.action`: `show_text{value}`, `show_item{id,count?,components?}`, `show_entity{id,uuid,name?}`.
- Content types (`ComponentSerialization`): `text`, `translatable` (`translate`, `with`, `fallback`), `keybind`, `score{name,objective}`, `selector{selector,separator?}`, `nbt{nbt, block|entity|storage, interpret?, plain?, separator?}`, and `object` (atlas sprite / player head, with `fallback`, 26.1).
- 26.1: with `interpret:false`, `nbt` pretty-prints. `plain:true` strips styling. `plain` and `interpret` are mutually exclusive.
- `run_command` from **signs** needs block-entity `allow_op_features:true` since 26.3.
