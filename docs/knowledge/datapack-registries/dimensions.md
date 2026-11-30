<!-- dte:A2,A1 -->

# Dimensions

Part of [Data-driven registries](README.md): scope, sources and the other parts are there.

## `dimension_type` (`src: net/minecraft/world/level/dimension/DimensionType.java`)

Fields:
- Required: `has_skylight` `has_ceiling` `has_ender_dragon_fight` (26.1) `coordinate_scale` `min_y` (multiple of 16) `height` (multiple of 16) `logical_height` `infiniburn` (block holder set; ID/list since 26.2) `ambient_light` `monster_spawn_light_level` (int provider 0..15) `monster_spawn_block_light_limit`.
- Optional: `has_fixed_time` (false) `skybox` (`overworld`, etc.) `cardinal_light` (`default`/`nether`) `attributes` (env attribute map) `timelines` (timeline holder set) `default_clock` (world_clock ID; without it `/time` needs `of <clock>`, and sleep/siege markers never apply).
- Removed vs 1.21.x (moved into attributes/timelines): `fixed_time`, `ultrawarm`, `natural`, `piglin_safe`, `bed_works`, `respawn_anchor_works`, `has_raids`, `effects`.
```json
{
  "ambient_light": 0.0, "coordinate_scale": 1.0, "default_clock": "minecraft:overworld",
  "has_ceiling": false, "has_ender_dragon_fight": false, "has_skylight": true,
  "height": 384, "logical_height": 384, "min_y": -64,
  "infiniburn": "#minecraft:infiniburn_overworld",
  "monster_spawn_block_light_limit": 0,
  "monster_spawn_light_level": { "type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7 },
  "timelines": "#minecraft:in_overworld",
  "attributes": {
    "minecraft:gameplay/bed_rule": { "can_set_spawn": "always", "can_sleep": "when_dark", "error_message": { "translate": "block.minecraft.bed.no_sleep" } },
    "minecraft:visual/sky_color": "#78a7ff",
    "minecraft:visual/cloud_height": 192.33
  }
}
```
(trimmed from `jar: dimension_type/overworld.json`. The Nether example sets `cardinal_light: "nether"`, `gameplay/fast_lava`, `gameplay/water_evaporates`, `visual/fog_*`.)

## `dimension` (LevelStem, `src: net/minecraft/world/level/dimension/LevelStem.java`)

`{type: dimension_type holder, generator: ChunkGenerator}`. Vanilla ships none: its dimensions are defined inside `worldgen/world_preset`. A pack file `data/mypack/dimension/mining.json` adds a dimension when the world loads (it cannot be added by `/reload`).
- Generator types (`ChunkGenerators`): `noise{biome_source, settings}`, `flat{settings}`, `debug`.
- Biome source types (`BiomeSources`): `fixed{biome}`, `multi_noise{preset | biomes:[{biome, parameters}]}`, `checkerboard{biomes, scale}`, `the_end`.
```json
{ "type": "minecraft:overworld",
  "generator": { "type": "minecraft:noise", "settings": "minecraft:overworld",
    "biome_source": { "type": "minecraft:multi_noise", "preset": "minecraft:overworld" } } }
```

## `world_clock` (26.1, `src: net/minecraft/world/clock/WorldClock.java`)

An empty object: `MapCodec.unitCodec`. Vanilla has `overworld.json` and `the_end.json`, both `{}`. A clock is a named tick counter that can be paused, resumed, set and rate-scaled (`/time of <clock> ...`). It is persisted in `world/data/minecraft/world_clocks.dat`. Timelines and the `time_check` predicate refer to clocks.

## `timeline` (`src: net/minecraft/world/timeline/Timeline.java`, `AttributeTrack.java`, `net/minecraft/util/KeyframeTrack.java`)

Fields:
- `clock` (required, 26.1)
- `period_ticks?` (makes the timeline repeat)
- `tracks?`: map env-attribute → `{keyframes:[{ticks,value}], ease?, modifier?}`
- `time_markers?`: map ID → `ticks` or `{ticks, show_in_commands?}`
- `ease`: `constant linear in_*/out_*/in_out_* (quad cubic quart quint sine expo circ back elastic bounce) cubic_bezier`. Default `linear`.

A dimension type picks its timelines through `timelines` (vanilla tags `#minecraft:in_overworld`, `in_nether`, `in_end`, `universal`).
```json
{
  "clock": "minecraft:overworld", "period_ticks": 24000,
  "time_markers": { "minecraft:day": { "ticks": 1000, "show_in_commands": true }, "minecraft:wake_up_from_sleep": 0 },
  "tracks": {
    "minecraft:gameplay/monsters_burn": { "keyframes": [ { "ticks": 12542, "value": false }, { "ticks": 23460, "value": true } ], "modifier": "or" },
    "minecraft:gameplay/cat_waking_up_gift_chance": { "ease": "constant", "keyframes": [ { "ticks": 362, "value": 0.0 }, { "ticks": 23667, "value": 0.7 } ], "modifier": "maximum" }
  }
}
```
(trimmed `jar: timeline/day.json`. Others: `moon.json`, `early_game.json` (no period: `can_pillager_patrol_spawn` becomes true after 120000 ticks), and `villager_schedule.json` (villager activities by tick).)
Built-in markers: `minecraft:wake_up_from_sleep` and `minecraft:roll_village_siege`, both on the dimension's `default_clock`. Within one clock a marker ID must be unique (`Timeline::validateRegistry`).
