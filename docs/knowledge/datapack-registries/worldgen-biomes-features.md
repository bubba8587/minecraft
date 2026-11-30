<!-- dte:A2,A1 -->

# Worldgen registries: biomes, features, carvers

Part of [Data-driven registries](README.md): scope, sources and the other parts are there.

## `worldgen/biome` (`src: net/minecraft/world/level/biome/Biome.java`, `BiomeSpecialEffects.java`, `BiomeGenerationSettings.java`, `MobSpawnSettings.java`)

Fields:
- `has_precipitation`, `temperature`, `temperature_modifier?` (`none`/`frozen`), `downfall`
- `effects`: `water_color` (required), `foliage_color?`, `dry_foliage_color?`, `grass_color?`, `grass_color_modifier?` (`none|dark_forest|swamp`)
- `attributes?` (positional env attributes)
- `carvers` (carver holder set)
- `features`: a list of **11** placed-feature holder sets, one per `GenerationStep.Decoration` in order: raw_generation, lakes, local_modifications, underground_structures, surface_structures, strongholds, underground_ores, underground_decoration, fluid_springs, vegetal_decoration, top_layer_modification.

26.3: sky/fog/water-fog/music/particles moved into `attributes` (26.1 already moved most of `effects`). **Spawns moved** to `attributes."minecraft:gameplay/natural_mob_spawns"` with modifier `overlay` (per-category override plus a merge of spawn costs). `count` is an int provider (it was min/max). `creature_spawn_probability` became `gameplay/creature_world_gen_spawn_probability`.
```json
{
  "has_precipitation": true, "temperature": 0.8, "downfall": 0.4,
  "effects": { "water_color": "#3f76e4" },
  "attributes": {
    "minecraft:visual/sky_color": "#78a7ff",
    "minecraft:gameplay/natural_mob_spawns": {
      "modifier": "overlay",
      "argument": {
        "spawn_costs": {},
        "spawns_by_category": {
          "creature": [ { "type": "minecraft:sheep", "count": 4, "weight": 12 },
                        { "type": "minecraft:horse", "count": { "type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 6 }, "weight": 5 } ],
          "monster":  [ { "type": "minecraft:zombie", "count": 4, "weight": 90 } ]
        }
      }
    }
  },
  "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"],
  "features": [[], ["minecraft:lake_lava_underground"], [], [], [], [], ["minecraft:ore_iron_upper"], [], [], ["minecraft:patch_grass_plain"], ["minecraft:freeze_top_layer"]]
}
```
(trimmed `jar: worldgen/biome/plains.json`; swamp shows `grass_color_modifier: "swamp"` and `visual/water_fog_end_distance: {argument:0.85, modifier:"multiply"}`.)
- Spawn `spawn_costs` entry: `{"minecraft:enderman": {"energy_budget": 0.15, "charge": 0.7}}`.
- A biome is only used if a biome source places it, via `multi_noise` parameters, a `fixed` source, or a custom `dimension`.

## `worldgen/feature` (was `configured_feature`, `src: net/minecraft/world/level/levelgen/feature/Feature.java`, `FeatureTypes.java`)

`{"type": <feature type>, ...config fields inlined...}`. There is no `config` wrapper since 26.3.
Types (`FeatureTypes.bootstrap`): `bamboo block_blob block_column block_pile blue_ice bonus_chest chorus_plant coral_claw coral_tree delta_feature disk end_gateway end_island end_platform end_podium end_spike fallen_tree fill_layer fossil freeze_top_layer geode huge_brown_mushroom huge_fungus huge_red_mushroom iceberg lake large_dripstone monster_room multiface_growth netherrack_replace_blobs no_op ore overlay projected_random_patchy_square random_boolean_selector random_neighbor_spread random_selector replace_single_block root_system scattered_ore sculk_patch sequence simple_block simple_random_selector single_block_pillar speleothem speleothem_cluster spike spring_feature stepped_column_cluster template tree underwater_magma vegetation_patch vines void_start_platform waterlogged_vegetation_patch weighted_random_selector`.
- Removed in 26.x: `flower`, `no_bonemeal_flower`, `random_patch` (26.1: use `count` + `offset` placement), `coral_mushroom kelp nether_forest_vegetation seagrass sea_pickle twisting_vines weeping_vines desert_well` (26.3).
- Renamed: `forest_rock`→`block_blob`, `ice_spike`→`spike`, `pointed_dripstone`→`speleothem`, `dripstone_cluster`→`speleothem_cluster` (26.2); `glowstone_blob`→`random_neighbor_spread`, `basalt_pillar`→`single_block_pillar`, `basalt_columns`→`stepped_column_cluster` (26.3).
- Bone-meal spawnability is controlled by the tag `tags/worldgen/feature/can_spawn_from_bone_meal.json`.
```json
{ "type": "minecraft:ore", "size": 9, "discard_chance_on_air_exposure": 0.0,
  "targets": [ { "state": "minecraft:iron_ore",
    "target": { "predicate_type": "minecraft:all_of", "rules": [
      { "predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables" },
      { "predicate_type": "minecraft:height_match", "min_inclusive": 0, "max_inclusive": 2031 } ] } } ] }
```
(`jar: worldgen/feature/ore_iron.json`. Rule tests (`RuleTestType`): `always_true block_match blockstate_match tag_match random_block_match random_blockstate_match` plus 26.3 `all_of any_of not height_match`.)
- Tree sub-types: trunk placers `straight forking giant mega_jungle dark_oak fancy bending cherry poplar` (`*_trunk_placer`); foliage placers `blob spruce pine acacia bush fancy jungle mega_pine dark_oak cherry poplar` (`*_foliage_placer`); decorators `trunk_vine leave_vine pale_moss creaking_heart cocoa shelf_mushroom beehive alter_ground attached_to_leaves place_on_ground attached_to_logs`.
- `tree.below_trunk_provider` (rule_based provider) replaced `force_dirt`/`dirt_provider` (26.1), and from 26.2 it has no default.

## `worldgen/placed_feature` (`PlacedFeature`)

`{feature: feature holder (ID or inline), placement: [modifiers]}`.
Placement modifier types (`PlacementModifierTypes`): `block_predicate_filter rarity_filter random_chance surface_relative_threshold_filter surface_water_depth_filter biome count noise_based_count noise_threshold_count count_on_every_layer cuboid environment_scan heightmap height_range in_square offset randomly_selected fixed_placement`. 26.3 renamed `random_offset`→`offset` and added `cuboid`, `random_chance` and `randomly_selected`.
```json
{ "feature": "minecraft:ore_iron",
  "placement": [ { "type": "minecraft:count", "count": 90 }, { "type": "minecraft:in_square" },
    { "type": "minecraft:height_range", "height": { "type": "minecraft:trapezoid", "min_inclusive": { "absolute": 80 }, "max_inclusive": { "absolute": 384 } } },
    { "type": "minecraft:biome" } ] }
```
- Height providers: `constant uniform biased_to_bottom very_biased_to_bottom trapezoid weighted_list`.
- Vertical anchors: `{absolute}`, `{above_bottom}`, `{below_top}`, and `{relative_to_sea_level}` (new in 26.3).
- Block predicates (`BlockPredicateType`): `matching_blocks matching_block_tag matching_fluids matching_biomes has_sturdy_face solid replaceable would_survive inside_world_bounds any_of all_of not true unobstructed height_range volume_match`. Each takes an `offset: [x,y,z]`.

## `worldgen/block_state_provider` (new registry, 26.3; `src: net/minecraft/world/level/levelgen/feature/stateproviders/`)

A named, reusable block state provider. Any feature or tree field typed as a provider, and `block_transformer`, can reference one by ID.
- Types: `simple{state}` `weighted{entries}` `noise` `noise_threshold` `dual_noise` `rotated` `randomized_int` `rule_based{rules:[{if_true: block predicate, then: provider}], fallback?}` `copy_properties{source}` `random_block`. 26.3 dropped the `_state_provider`/`_provider` suffixes.
- A bare block state object is shorthand for `simple`.
- `rule_based` falls through to the next rule. If nothing matches and there is no fallback it yields **nothing**, and the feature or transformer places nothing.
```json
{ "type": "minecraft:rule_based",
  "rules": [ { "if_true": { "type": "minecraft:not", "predicate": { "type": "minecraft:matching_block_tag", "tag": "minecraft:cannot_replace_below_tree_trunk" } },
               "then": { "id": "minecraft:dirt" } } ] }
```
(`jar: worldgen/block_state_provider/soil_beneath_tree.json`; others: `podzol_beneath_tree`, `flower_plain`, `flower_meadow`, `flower_flower_forest`, `cave_vines_body/head`, `mangrove_propagule`.)

## `worldgen/carver` (was `configured_carver`; `WorldCarverTypes`: `cave`, `canyon`)

Fields are inlined (26.3).
- `cave`: `probability y count floor_level horizontal_radius_multiplier vertical_radius_multiplier room_vertical_radius_multiplier start_vertical_radius_multiplier? thickness weird_thickness_bias?`.
- Removed: `replaceable` (carvers replace anything except features), `lava_level` (fluid comes from aquifer/sea level), `debug_settings`. `nether_cave` was removed; the `cave` type now covers the Nether.
```json
{ "type": "minecraft:cave", "probability": 0.15,
  "count": { "type": "minecraft:very_biased_to_bottom", "min_inclusive": 0, "max_inclusive": 14 },
  "y": { "type": "minecraft:uniform", "min_inclusive": { "above_bottom": 8 }, "max_inclusive": { "absolute": 180 } },
  "floor_level": { "type": "minecraft:uniform", "min_inclusive": -1.0, "max_exclusive": -0.4 },
  "horizontal_radius_multiplier": { "type": "minecraft:uniform", "min_inclusive": 0.7, "max_exclusive": 1.4 },
  "vertical_radius_multiplier": { "type": "minecraft:uniform", "min_inclusive": 0.8, "max_exclusive": 1.3 },
  "room_vertical_radius_multiplier": { "type": "minecraft:uniform", "min_inclusive": 0.1, "max_exclusive": 0.9 },
  "thickness": { "type": "minecraft:trapezoid", "min": 0.0, "max": 3.0, "plateau": 1.0 },
  "weird_thickness_bias": true }
```
