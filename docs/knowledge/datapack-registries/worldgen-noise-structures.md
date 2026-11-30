<!-- dte:A2,A1 -->

# Worldgen registries: noise, terrain rules, structures, presets

Part of [Data-driven registries](README.md): scope, sources and the other parts are there.

## `worldgen/noise_settings` (`NoiseGeneratorSettings`)

Fields:
- `noise{min_y,height}` (26.3 removed `size_horizontal`/`size_vertical`; they now live in `interpolated`)
- `default_block`, `default_fluid` (block states)
- `noise_router{...}` (26.3: `barrier`/`fluid_*`/`lava` moved to `aquifers`, `vein_*` moved to ore-vein material rules, and `preliminary_surface_level` was renamed `chunk_surface_level`)
- `material_rule` (was `surface_rule`; ID or inline)
- `spawn_target` (list of `{density function ID: [min,max]}` hypercubes)
- `sea_level`, `disable_mob_generation`
- `aquifers?{barrier,fluid_level_floodedness,fluid_level_spread,lava,surface_level,exclusion}` (absent = no aquifers; replaces `aquifers_enabled`)
- `legacy_random_source`
- `debug_functions?[{label,function}]` (shown in the F3 `chunk_generation_stats` entry)

The beardifier is no longer added implicitly. Use the `beardifier` density function in `final_density`.
```json
{ "sea_level": 63, "disable_mob_generation": false, "legacy_random_source": false,
  "default_block": "minecraft:stone", "default_fluid": "minecraft:water",
  "noise": { "min_y": -64, "height": 384 },
  "material_rule": "minecraft:overworld",
  "noise_router": { "final_density": "minecraft:overworld/final_density", "continents": "minecraft:overworld/continents", "erosion": "minecraft:overworld/erosion", "...": "..." },
  "aquifers": { "barrier": { "type": "minecraft:noise", "noise": "minecraft:aquifer_barrier", "xz_scale": 1.0, "y_scale": 0.5 }, "...": "..." },
  "spawn_target": [ { "minecraft:overworld/continents": [-0.11, 1.0], "minecraft:overworld/erosion": [-1.0, 1.0] } ] }
```
(heavily trimmed `jar: worldgen/noise_settings/overworld.json`; read the real file before editing.)

## `worldgen/material_rule` and `worldgen/material_condition` (new registries, 26.3; `MaterialRules`)

These are the old surface rules, now referenceable by ID. Vanilla has 42 rules (`overworld`, `bedrock_floor`, `overworld/surface`, `overworld/iron_ore_vein`, ...) and 8 conditions (`on_floor`, `under_floor`, `on_ceiling`, ...).
- Rule types: `block{result_state}`, `sequence{sequence}`, `condition{if_true, then_run}`, `bandlands`, `ore_vein` (26.3; ore veins are now material rules), and `noise_gradient{noise, gradient:[{state?}]}` (26.2, per changelog).
- Condition types: `biome vertical_gradient y_above water temperature steep not hole above_preliminary_surface stone_depth noise_threshold{…, is_3d?}`.
- Both accept inline objects or IDs anywhere.
```json
{ "type": "minecraft:condition",
  "if_true": { "type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor", "true_at_and_below": { "above_bottom": 0 }, "false_at_and_above": { "above_bottom": 5 } },
  "then_run": { "type": "minecraft:block", "result_state": "minecraft:bedrock" } }
```
```json
{ "type": "minecraft:sequence", "sequence": [ "minecraft:bedrock_floor", "minecraft:overworld/copper_ore_vein", "minecraft:overworld/iron_ore_vein",
  { "type": "minecraft:condition", "if_true": { "type": "minecraft:above_preliminary_surface" }, "then_run": "minecraft:overworld/surface" },
  "minecraft:overworld/underground" ] }
```
(`jar: worldgen/material_rule/bedrock_floor.json`, `overworld.json`; condition example `jar: worldgen/material_condition/on_ceiling.json` = `{type:"stone_depth", offset:0, add_surface_depth:false, secondary_depth_range:0, surface_type:"ceiling"}`.)

## `worldgen/density_function` (`src: net/minecraft/world/level/levelgen/densityfunction/`)

26.3 rewrote this registry and evaluation uses single precision.
- Types: `constant{value}` `noise{noise, xz_scale, y_scale, shift_x?, shift_z?}` (it absorbed `shifted_noise`) `shift`/`shift_a`/`shift_b{noise}` `gradient{axis, from_coordinate, from_value, to_coordinate, to_value}` (was `y_clamped_gradient`)
- `add sub mul div min max{left,right}` `abs square cube half_negative quarter_negative squeeze negate reciprocal sqrt log sign{input}` `floor round ceil truncate` `pow{base,exponent}` `lerp{alpha, ...}`
- `clamp` `range_choice` `interval_select{input, thresholds, functions}` (26.2, replaced `weird_scaled_sampler`) `interpolated{input, cell sizes}` `cache{input}` (was `cache_once`; `flat_cache`, `cache_2d` and `cache_all_in_cell` were removed) `slice` `blend_density` `old_blended_noise` `spline` `find_top_surface` `distance_to_point` `end_outer_islands` (was `end_islands`) `beardifier`
- 26.3 field renames: `argument`→`input`/`value`, `argument1/2`→`left/right`.
- Field names above are partly from the changelog. Check `densityfunction/op/*.java` and `jar: worldgen/density_function/**` before writing complex ones.
```json
{ "type": "minecraft:cache", "input": { "type": "minecraft:noise", "noise": "minecraft:continentalness", "shift_x": "minecraft:shift_x", "shift_z": "minecraft:shift_z", "xz_scale": 0.25, "y_scale": 0.0 } }
```
(`jar: worldgen/density_function/overworld/continents.json`; `y.json` = `{type:"gradient", axis:"y", from_coordinate:-4064, from_value:-4064.0, to_coordinate:4062, to_value:4062.0}`.)

## `worldgen/noise` (`NormalNoise`, reworked 26.3)

Fields: `base_octave` (was `firstOctave`), `octave_count` (1..32), `base_amplitude`, `amplitude_modifiers?` (was `amplitudes`), `normalize?` (bool or `"legacy"`).
```json
{ "base_amplitude": 0.9494731054427981, "base_octave": -7, "octave_count": 2 }
```
(`jar: worldgen/noise/pillar.json`)

## `worldgen/structure` (`Structure`, `StructureType`)

- Common fields: `type`, `biomes`, `step`, `spawn_overrides`, `terrain_adaptation?` (`none|bury|beard_thin|beard_box|encapsulate`).
- Types: `buried_treasure desert_pyramid end_city fortress igloo jigsaw jungle_temple mineshaft nether_fossil ocean_monument ocean_ruin ruined_portal shipwreck stronghold swamp_hut woodland_mansion`.
- `jigsaw` fields: `start_pool size start_height start_jigsaw_name? project_start_to_heightmap? max_distance_from_center use_expansion_hack pool_aliases? dimension_padding? liquid_settings?`.
```json
{ "type": "minecraft:jigsaw", "biomes": "#minecraft:has_structure/village_plains", "step": "surface_structures",
  "start_pool": "minecraft:village/plains/town_centers", "size": 6, "start_height": { "absolute": 0 },
  "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 80,
  "terrain_adaptation": "beard_thin", "use_expansion_hack": true, "spawn_overrides": {} }
```
`spawn_overrides` maps a category to `{bounding_box: "piece"|"full", spawns: [...]}`. Structures are placed only through a `structure_set`.

## `worldgen/structure_set`

`{structures:[{structure, weight}], placement}`.
- Placement types: `random_spread{spacing, separation, spread_type?, salt, ...}`, `concentric_rings{distance, spread, count, preferred_biomes}`, `dimension_origin` (26.3; a single structure at the dimension's spawn_target / chunk 0,0).
- Shared placement fields: `salt`, `frequency?`, `frequency_reduction_method?`, `exclusion_zone?`, `locate_offset?`.
```json
{ "placement": { "type": "minecraft:random_spread", "salt": 14357618, "separation": 8, "spacing": 32 },
  "structures": [ { "structure": "minecraft:igloo", "weight": 1 } ] }
```

## `worldgen/template_pool`

`{fallback, elements:[{element, weight}]}`.
- Element types: `single_pool_element{location, processors, projection, override_liquid_settings?}`, `legacy_single_pool_element`, `list_pool_element{elements}`, `feature_pool_element{feature, projection}` (26.3: connects to any jigsaw name), `empty_pool_element`.
```json
{ "fallback": "minecraft:empty",
  "elements": [ { "weight": 1, "element": { "element_type": "minecraft:feature_pool_element", "feature": "minecraft:jungle_tree", "projection": "rigid" } } ] }
```

## `worldgen/processor_list`

`{processors:[{processor_type, ...}]}`.
- Processor types: `blackstone_replace block_age block_ignore block_rot capped gravity jigsaw_replacement lava_submerged_block nop protected_blocks rule`.
- `rule.rules[]`: `{input_predicate, location_predicate, position_predicate?, output_state, block_entity_modifier?}`.
- Pos rule tests: `always_true linear_pos axis_aligned_linear_pos`.
- 26.2: `block_rot` sees the output of earlier processors, and `protected_blocks.value` accepts an ID/list.
```json
{ "processors": [ { "processor_type": "minecraft:rule", "rules": [
  { "input_predicate": { "predicate_type": "minecraft:random_block_match", "block": "minecraft:cobblestone", "probability": 0.8 },
    "location_predicate": { "predicate_type": "minecraft:always_true" }, "output_state": "minecraft:mossy_cobblestone" } ] } ] }
```

## `worldgen/world_preset`

`{dimensions: {"minecraft:overworld": LevelStem, ...}}`. A preset shows in the create-world screen if it is tagged in `tags/worldgen/world_preset/normal.json`, and it can be used by the server's `level-type`. 26.2 added a hidden `flat_all_dimensions` preset.
```json
{ "dimensions": {
  "minecraft:overworld": { "type": "minecraft:overworld", "generator": { "type": "minecraft:noise", "settings": "minecraft:overworld", "biome_source": { "type": "minecraft:multi_noise", "preset": "minecraft:overworld" } } },
  "minecraft:the_nether": { "type": "minecraft:the_nether", "generator": { "type": "minecraft:noise", "settings": "minecraft:nether", "biome_source": { "type": "minecraft:multi_noise", "preset": "minecraft:nether" } } },
  "minecraft:the_end": { "type": "minecraft:the_end", "generator": { "type": "minecraft:noise", "settings": "minecraft:end", "biome_source": { "type": "minecraft:the_end" } } } } }
```

## `worldgen/flat_level_generator_preset`

`{display: item, settings: {layers:[{block,height}], biome, features, lakes, structure_overrides?}}`.
```json
{ "display": "minecraft:water_bucket",
  "settings": { "biome": "minecraft:deep_ocean", "features": false, "lakes": false,
    "layers": [ { "block": "minecraft:bedrock", "height": 1 }, { "block": "minecraft:water", "height": 90 } ],
    "structure_overrides": ["minecraft:ocean_ruins", "minecraft:shipwrecks"] } }
```

## `worldgen/multi_noise_biome_source_parameter_list`

`{preset: "minecraft:overworld"|"minecraft:nether"}`. Vanilla files are just preset pointers (the parameter tables are in code). For custom tables put `biomes:[{biome, parameters:{temperature,humidity,continentalness,erosion,weirdness,depth,offset}}]` inline in the dimension's `multi_noise` biome source.
