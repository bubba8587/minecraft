<!-- dte:A2,A1 -->

# Functions and commands

Part of [Data packs](README.md): scope, sources and the other parts are there.

## Functions (`data/<ns>/function/*.mcfunction`)

Parser: `src: net/minecraft/commands/functions/CommandFunction.java`, `MacroFunction.java`, `FunctionBuilder.java`.
- One command per line, with **no leading `/`**. A leading `/` is a hard error that tells you to drop it. `#` starts a comment. `//` is a hard error.
- A trailing `\` continues the line: the next line is trimmed and appended. Max line length is 2,000,000 chars.
- Any parse error means the **whole function fails to load**. The error is logged (`Failed to load function ...`), and `function` then reports an unknown function. Check `logs/latest.log` after `/reload`.
- Function IDs are `ns:path/to/file` with no extension.
- Function tags: `data/minecraft/tags/function/load.json` runs after every (re)load, `tick.json` runs every tick (`ServerFunctionManager.LOAD_FUNCTION_TAG/TICK_FUNCTION_TAG`).
```json
{ "values": ["mypack:load"] }
```

### Macros

- A line starting with `$` is a macro line and may contain `$(name)`. Values come from an NBT compound:
```mcfunction
# mypack:give_n
$give @s $(item) $(count)
```
```mcfunction
function mypack:give_n {item:"minecraft:diamond",count:3}
function mypack:give_n with storage mypack:args
function mypack:give_n with entity @s SelectedItem
function mypack:give_n with block ~ ~-1 ~ components."minecraft:custom_data"
```
- `function <name> [<compound>]` or `function <name> with (block <pos>|entity <target>|storage <id>) [<path>]` (`FunctionCommand`). The path must resolve to a compound.
- Value stringification (`MacroFunction.stringify`): floats/doubles use plain decimal notation (up to 15 digits, no suffix), byte/short/long print as numbers with no suffix, strings are inserted raw without quotes, and compounds/lists print as SNBT. **Inject quoted strings yourself:** `$say "$(text)"`.
- A missing key raises `commands.function.error.missing_argument`. Calling a macro function without arguments is an error.
- Each macro function caches its **8** most recent argument sets (`MAX_CACHE_ENTRIES`). Beyond that every call re-parses its macro lines, so keep hot-path macros' argument variety low.
- `function` on a tag (`#ns:tag`) runs every member.

### return

`return <int>`, `return fail`, `return run <command>` (`ReturnCommand`). `return` ends the current function. The value goes to `execute store result ... run function ...` and to `execute if function` (passes if the return is non-zero and not failed).

### schedule

`schedule function <fn|#tag> <time> [append|replace]`, `schedule clear <fn>`. Times: `20t`, `1s`, `1d`. A scheduled function runs as the server at world spawn, **not** as the original executor.

### Execution limits (gamerules, `src: GameRules.java`)

`max_command_sequence_length` (65536 commands per tick-run), `max_command_forks` (65536), `max_block_modifications` (32768 for fill/clone). The server.properties `function-permission-level` (default 2) is the permission functions run at.

## All commands in 26.3

Registered in `src: net/minecraft/commands/Commands.java` (constructor). Implementations are in `src: net/minecraft/server/commands/*.java`, except `test` (`net/minecraft/gametest/framework/TestCommand.java`).

**Always registered:** `advancement attribute execute bossbar clear clone compute damage data datapack debug defaultgamemode dialog difficulty effect me enchant experience/xp fill fillbiome forceload function gamemode gamerule give help item kick kill list locate loot msg/tell/w swing particle place playsound posteffect random reload recipe fetchprofile return ride rotate say schedule scoreboard seed version setblock spawnpoint setworldspawn spectate spreadplayers stopsound stopwatch summon tag team teammsg/tm teleport/tp tellraw test tick time title trigger waypoint weather worldborder`
**Dedicated server only:** `ban ban-ip banlist deop op pardon pardon-ip perf save-all save-off save-on setidletimeout stop transfer whitelist`
**Integrated (singleplayer/LAN host) only:** `publish unpublish`
**Conditional:** `jfr` (if the JVM profiler is available). Dev-only (`SharedConstants.DEBUG_DEV_COMMANDS` / IDE): `raid debugpath debugmobspawning warden_spawn_tracker spawn_armor_trims serverpack debugconfig chase`.
`seed` and `version` need permission level 2 on dedicated servers and 0 in singleplayer.

### New since 1.21.x (26.1–26.3)

| Command | Syntax | Notes |
|---|---|---|
| `swing` (26.1, extended 26.3) | `swing [<targets>] [mainhand\|offhand [<animation> [<duration>]]]` | animation `whack` (default) or `stab`. Duration is a time with min 1 (default 6t). Returns the count of living entities swung |
| `fetchprofile` | `fetchprofile name <name>`, `id <uuid>`, `entity <entity>` | prints the game profile. The entity form works on players and mannequins |
| `time` (reworked 26.1) | `time [of <clock>] (set <time>\|set <timemarker>\|add <time>\|pause\|resume\|rate <0.00001..1000>\|query time\|query <timeline> [repetition])`, `time query gametime` | `set`/`add` return the clock's total ticks. Time markers come from timelines. Errors if the dimension has no `default_clock` and no `of` is given |
| `stopwatch` | `stopwatch create <id>`, `query <id> [<scale>]`, `restart <id>`, `remove <id>` | real-time stopwatch. `query` returns `(int)(elapsedSeconds*scale)`. Also `execute if stopwatch <id> <float range in seconds>` |
| `compute` (26.3) | `compute (default\|block <pos>\|entity <target>) (integer <int_provider>\|float <float_provider> [<scale>])` | evaluates a `context_int_provider`/`context_float_provider` (ID or inline SNBT). Float mode returns `floor(value*scale)`. Loot context sets: `command_compute_default` (origin, this), `command_compute_position` (+block_state, block_entity), `command_compute_entity` (+target_entity) (`LootContextSources`) |
| `posteffect` (26.3) | `posteffect add <players> <id>`, `remove <players> <id>`, `clear <players>`, `list <player>` | applies a resource-pack post effect (`assets/<ns>/post_effect/<id>.json`). The server cannot check that it exists |
| `unpublish` (26.2) | `unpublish` | integrated only. `publish` lost its gamemode argument in 26.3 |
| `datapack create` (1.21.9+) | `datapack create <id> <description>` | scaffolds `world/datapacks/<id>` with a pack.mcmeta |

### Changed recently

- **`execute`** (`ExecuteCommand`): subcommands `align anchored as at facing [entity] in on positioned [as|over] rotated [as] store summon if unless run`.
  - `if/unless`: `biome block blocks data dimension entity function items loaded predicate score slots stopwatch`.
  - `on`: `attacker controller leasher origin owner passengers target vehicle` (26.2: vexes count as owned by their evoker).
  - `store result|success`: `block <pos> <path> <type> <scale>`, `bossbar <id> value|max`, `entity <target> <path> <type> <scale>`, `score <holders> <obj>`, `storage <id> <path> <type> <scale>`, where type is `byte|short|int|long|float|double`.
  - **26.3**: `if items (block <pos>|entity <targets>) <slot_source> <item_predicate>` (returns the summed item **count**) and **new** `if slots (block|entity) <slot_source>` (returns the slot count). The slot source is a slot-range string (`container.*`, `weapon.mainhand`, `armor.chest`) or an inline/ID `slot_source`, evaluated in the `command_slot_source` loot context.
- **`item`** (`server/commands/item/ItemCommands.java`): `item (replace|fill|override) (block <pos>|entity <targets>) <slots> (with <item> [<count 1..99>] | from (block <pos>|entity <sources>) <source_slots> [<modifier>])` and `item modify (block|entity) <slots> <modifier>`.
  - `replace` pairs destination and source in order and ignores the extras. `fill` cycles the sources. `override` clears destination slots it has no source for.
  - `from entity` now takes multiple entities, and their slots are concatenated.
- **`data`** (`server/commands/data/DataCommands.java`): `data get|merge|remove|modify (block <pos>|entity <e>|storage <id>) ...`. Modify ops: `append insert <i> merge prepend set`. Sources: `from <src> [<path>]`, `string <src> [<path> [start [end]]]`, `value <nbt>`, and **26.3** `compute (default|block <pos>|entity <e>) (integer|float) <provider>`, which writes an IntTag/FloatTag. Example: `data modify storage mypack:s x set compute entity @n[type=pig] integer {type:"minecraft:score",target:{type:"minecraft:context",target:"target_entity"},score:"points"}`.
- **`attribute`**: `attribute <target> <attribute> get [<scale>] | base get [<scale>] | base set <value> | base reset | modifier add <id> <value> add_value|add_multiplied_base|add_multiplied_total | modifier remove <id> | modifier value get <id> [<scale>]`. Attribute IDs have no `generic.` prefix (`minecraft:max_health`, `minecraft:scale`, and 26.2's `air_drag_modifier`, `bounciness`, `friction_modifier`, `name_tag_distance`, `below_name_distance`).
- **`damage`**: `damage <target> <amount> [<damage_type> [at <pos> | by <entity> [from <cause>]]]`.
- **`ride`**: `ride <target> mount <vehicle>` / `ride <target> dismount`.
- **`rotate`**: `rotate <target> <rotation> | facing <pos> | facing entity <entity> [eyes|feet]`.
- **`random`**: `random (value|roll) <int range> [<sequence id>]`, `random reset (*|<sequence>) [<seed> [<includeWorldSeed> [<includeSequenceId>]]]`. `roll` broadcasts the result.
- **`tick`**: `tick query`, `rate <float>`, `step [<time>]`, `step stop`, `sprint <time>`, `sprint stop`, `freeze`, `unfreeze`. In 26.3, step/stop failures raise errors instead of returning 0.
- **`dialog`**: `dialog show <players> <dialog ID or inline SNBT>`, `dialog clear <players>`.
- **`waypoint`**: `waypoint list`, `waypoint modify <entity> color <team_color>|color hex <RRGGBB>|color reset|style set <style id>|style reset`. 26.2: team colours accept only lowercase snake_case (`dark_purple`).
- **`transfer`** (dedicated only): `transfer <host> [<port> [<players>]]`. The target server needs `accepts-transfers=true`.
- **`test`**: see `testing.md#game-tests-from-a-data-pack`.
- **`debug`**: `debug start`, `debug stop` (tick profiling), `debug function <name|#tag>` (writes a full command trace to `<server dir>/debug/debug-trace-<date>.txt`).
- **`place`**: `place feature <feature (ID or inline in 26.3)> [<pos>]`, `place jigsaw <pool> <target> <max_depth 1..20> [<pos>]`, `place structure <structure> [<pos>]`, `place template <id> [<pos> [<rotation> [<mirror> [<integrity> [<seed> [strict]]]]]]`.
- **`fill`**: `fill <from> <to> <block> [replace [<filter>]|keep|outline|hollow|destroy] [strict]`. **`clone`**: `clone [from <dim>] <begin> <end> [to <dim>] <dest> [strict] [replace|masked|filtered <filter>] [force|move|normal]`.
- **`gamerule`**: `gamerule <id> [<value>]`, where `id` is the snake_case name or the qualified `minecraft:<id>` (`GameRuleCommand` registers both). Full list in `GameRules.java`: `advance_time advance_weather allow_entering_nether_using_portals block_drops block_explosion_drop_decay command_blocks_work command_block_output drowning_damage elytra_movement_check ender_pearls_vanish_on_death entity_drops fall_damage fire_damage fire_spread_radius_around_player forgive_dead_players freeze_damage global_sound_events immediate_respawn keep_inventory lava_source_conversion limited_crafting locator_bar log_admin_commands max_block_modifications max_command_forks max_command_sequence_length max_entity_cramming max_minecart_speed max_snow_accumulation_height mob_drops mob_explosion_drop_decay mob_griefing natural_health_regeneration player_movement_check players_nether_portal_creative_delay players_nether_portal_default_delay players_sleeping_percentage projectiles_can_break_blocks pvp raids random_tick_speed reduced_debug_info respawn_radius send_command_feedback show_advancement_messages show_death_messages spawner_blocks_work spawn_mobs spawn_monsters spawn_patrols spawn_phantoms spawn_wandering_traders spawn_wardens spectators_generate_chunks spread_vines tnt_explodes tnt_explosion_drop_decay universal_anger water_source_conversion`.
- **`scoreboard`**: `objectives add|remove|list|setdisplay|modify <obj> displayname|rendertype|displayautoupdate|numberformat [blank|fixed <c>|styled <style>]`, `players add|remove|set|get|list|reset|enable|operation|display name|display numberformat`. 26.2: a player without a score no longer shows in the tab list.
- **`give`** (26.3): over-limit counts now raise an error. **`team join/leave`** (26.3) returns only the entities that changed. **`spreadplayers`** (26.3): safe blocks come from `#entities_can_teleport_to`. **`tellraw`** (26.3): `nbt` components resolve at most 64k times.
