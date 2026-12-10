<!-- dte:A2,A1 -->
# Vanilla data packs for Minecraft Java 26.4 (data pack format 129.0)

Scope: how to write, load, test and debug vanilla data packs (pack.mcmeta, folder layout, functions/macros, every command, selectors, components-in-commands, loot/predicates/item modifiers, advancements, recipes, tags, game tests, tooling, headless server testing). Per-registry JSON shapes are in `../datapack-registries/README.md`.
Verified 2026-11-14 against the 26.3 release (`version.json`: `world_version` 5023, `data_major` 121, `data_minor` 0, `resource_major` 97, `resource_minor` 1), decompiled source in `build/mcsrc/26.3/common`, vanilla data in `build/mcsrc/26.3/vanilla/data/minecraft` (both unpacked by `tools/mcsrc.py`; first written against a temporary copy in `/tmp/claude-0/mcsrc`), and the minecraft.wiki changelogs for 26.1/26.2/26.3.

26.4 (format 129.0, `world_version` 5136) changes are listed in [../porting-26x/to-26-4.md](../porting-26x/to-26-4.md) (new `block_sound_set` and `dispense_behavior` registries, `/effect` with mob effect tags, block-accurate `/fillbiome`, the `pattern` argument type); `build/mcsrc/26.4` holds the current source and data.

Path shorthand: `src:` = `build/mcsrc/26.3/common/`, `jar:` = `build/mcsrc/26.3/vanilla/data/minecraft/` (run `python3 tools/mcsrc.py` to create them).
Packed shapes in this file were load-tested on the vanilla 26.3 server by `datapacks/refpack` (`tools/packload.py`) on 2026-11-14 where marked "verified on the server".

## Parts

- [pack-mcmeta-and-layout.md](pack-mcmeta-and-layout.md): pack.mcmeta (26.3-only and multi-version overlay shapes, other sections) and the folder layout with every data-driven registry folder.
- [functions-and-commands.md](functions-and-commands.md): Functions, macros, `return`, `schedule`, execution limits; every command in 26.3, what is new since 1.21.x and what changed.
- [selectors-scores-text.md](selectors-scores-text.md): Selector and argument syntax, scoreboards and storage, text components in JSON files vs SNBT in commands.
- [predicates-loot-item-modifiers.md](predicates-loot-item-modifiers.md): Predicates, loot tables and item modifiers in their 26.3 shapes: the holder rule, entity predicate bodies, number providers.
- [advancements-recipes-tags.md](advancements-recipes-tags.md): Advancements, recipe JSON, tags, and data components inside data packs.
- [testing.md](testing.md): Game tests from a data pack (incl. PackTest) and testing a pack on a headless dedicated server.
- [performance-debugging-tooling.md](performance-debugging-tooling.md): Performance practices, debugging a pack, and the tooling landscape (status checked 2026-11-14).

## What breaks packs written for 1.21.x (read this first)

Most of these changed in 26.3. If a pack was written for 1.21.11 or earlier, expect all of them to apply.

| Area | Old (≤1.21.11 / early 26.x) | 26.3 | Source |
|---|---|---|---|
| pack.mcmeta | `pack_format: 48` | `min_format`/`max_format` are required for formats >81. `supported_formats` gives an error if min >81 | `src: net/minecraft/server/packs/metadata/pack/PackFormat.java` |
| Loot functions | `"function": "minecraft:set_count"` | `"type": "minecraft:set_count"` | `LootItemFunctions.TYPED_CODEC` dispatches on `type` |
| Loot conditions / predicates | `"condition": "minecraft:..."` | `"type": "minecraft:..."` (required, no default) | `LootItemCondition.DIRECT_CODEC` |
| Function and condition lists | `"functions": [...]`, `"conditions": [...]` | `"modifier"` takes one object, an ID, or a list (a list is shorthand for `sequence`). `"condition"` takes one object or a predicate ID. A list is **not** allowed, so use `all_of` | `LootPool`, `LootPoolEntryContainer`, `LootItemConditionalFunction` |
| Inverted / composite conditions | `inverted.term`, `all_of.terms` | same keys. `terms` also accepts IDs, `#tags` and mixed lists | `InvertedLootItemCondition`, `CompositeLootItemCondition` |
| `reference` condition/function | `{"condition":"reference","name":...}` | removed. Use the bare string ID, e.g. `"condition": "mypack:is_night"` | 26.3 changelog |
| `block_state_property` | condition | removed. Use `match_block` (`blocks`, `state`, `nbt`, `components`, `predicates`) | `LootItemConditionTypes` |
| `value_check` | one type | split into `int_value_check` and `float_value_check` (`value` + `test` range) | `IntValueCheck`, `FloatValueCheck` |
| Number providers | `{"type":"uniform","min":..}` or untyped `{min,max}` | Typed **context_int_provider** / **context_float_provider**. `type` is mandatory. Renames: `sum`→`add`, `product`→`mul`, `minimum`→`min`, `maximum`→`max`, `average`→`avg`. `score` and `binomial` are int-only, `enchantment_level` is float-only | `src: net/minecraft/world/level/storage/loot/providers/number/{ints,floats}` |
| Entity predicates (26.2) | `{"type":"minecraft:zombie","effects":{..},"type_specific":{"type":"player",..}}` | map of sub-predicates: `{"minecraft:entity_type":"minecraft:zombie","minecraft:effects":{..},"minecraft:type_specific/player":{..}}`. Unknown keys are rejected | `src: net/minecraft/advancements/predicates/entity/EntitySubPredicates.java` |
| Block states in JSON | `{"Name":"minecraft:x","Properties":{..}}` | `{"id":"minecraft:x","properties":{..}}`, or just `"minecraft:x"` for the default state. Structure NBT palettes are also written as `id`/`properties` | `StateHolder.codec`, `NbtUtils.writeBlockState` |
| Configured features | `worldgen/configured_feature/x.json` = `{"type":..,"config":{..}}` | `worldgen/feature/x.json` with the config fields inlined at the root | `Registries.FEATURE = "worldgen/feature"` |
| Carvers | `worldgen/configured_carver` with a `config` object | `worldgen/carver` with fields inlined | `Registries.CARVER` |
| Surface rules | `noise_settings.surface_rule` | `noise_settings.material_rule`, inline or an ID into the new `worldgen/material_rule` registry | jar `worldgen/noise_settings/overworld.json` |
| Biome mob spawns | `spawners`, `spawn_costs`, `creature_spawn_probability` | `attributes."minecraft:gameplay/natural_mob_spawns"` and `gameplay/creature_world_gen_spawn_probability` | jar `worldgen/biome/plains.json` |
| `/time set day` | named constants | time markers defined on timelines (`day`, `noon`, `night`, `midnight` on the overworld clock). `/time query daytime/day` are gone, so use `time query time` or `time query <timeline>` | `src: net/minecraft/server/commands/TimeCommand.java` |
| `/item`, `execute if items` | `<slot>` | `<slot source>`: a slot range string like before, or an inline SNBT / ID of a `slot_source` | `SlotSourceArgument` |
| Cooking recipes | `cookingtime` optional (default 200, blasting/smoking 100) | `cookingtime` **required**. Smoker and blast furnace speed now comes from fuel/context providers, so vanilla blasting recipes also say 200 | `AbstractCookingRecipe` |
| Brewing | hardcoded | `recipe` files of type `minecraft:brewing` (279 vanilla files in `jar: recipe/brewing/`) | `BrewingRecipe` |
| Villager trades (26.1) | hardcoded | `villager_trade` + `trade_set` registries | `VillagerTrade`, `TradeSet` |
| Fuel / compostables (26.3) | hardcoded / `#brewing_fuel` tag | item components `cooking_fuel`, `brewing_fuel`, `compostable` that reference `context_int_provider`s. Datapacks cannot change default item components, so these need a mod or a per-stack component | `AbstractFurnaceBlockEntity`, `ComposterBlock` |
| Advancement triggers | `recipe_id`, `block`, `loot_table` fields | renamed to `recipes`, `blocks`, `loot_tables` (ID/list/tag). `player` and entity fields take an inline loot condition or a predicate ID, not a list | 26.3 changelog, `jar: advancement/**` |
| `set_loot_table` | `name` | `loot_table_id` | 26.3 changelog |
| `tag` loot entry | `name` | `items` | 26.3 changelog |
| `exploration_map` | turned `map` into `filled_map` | only adds map data, so the entry item must already be `filled_map` | 26.3 changelog |
| `limit_count.limit` | number or range | object only (`min`/`max` int providers) | 26.3 changelog |
| Sign click commands | always ran | ignored unless block entity `allow_op_features:true` | 26.3 changelog |
| Gamerules (1.21.11) | `doDaylightCycle` | snake_case registry IDs: `advance_time`, `keep_inventory`, ... | `src: net/minecraft/world/level/gamerules/GameRules.java` |
| Text components in commands (1.21.5+) | JSON strings | SNBT (`{text:"hi",color:"red"}`). JSON *files* stay JSON | `ComponentArgument` uses `SnbtGrammar` |
| World folder (26.1) | `DIM-1`, `region/` at root | `dimensions/minecraft/{overworld,the_nether,the_end}/...`. `world/datapacks/` is unchanged | 26.1 changelog |
| Server default (26.3) | `white-list=false` | `white-list=true` by default | `DedicatedServerProperties` |
