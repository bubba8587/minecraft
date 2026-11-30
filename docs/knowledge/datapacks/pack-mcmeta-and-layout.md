<!-- dte:A2,A1 -->

# pack.mcmeta and folder layout

Part of [Data packs](README.md): scope, sources and the other parts are there.

## pack.mcmeta

Source: `src: net/minecraft/server/packs/metadata/pack/PackMetadataSection.java`, `PackFormat.java`, `OverlayMetadataSection.java`, `FeatureFlagsMetadataSection.java`, `resources/ResourceFilterSection.java`.

### Minimal 26.3-only pack (vanilla feature packs use exactly this shape)

```json
{
  "pack": {
    "description": "My pack",
    "min_format": 121,
    "max_format": 121
  }
}
```
- A format is `major` or `[major, minor]`. `min_format: 121` means `121.0`. `max_format: 121` means `121.*`, because the top codec fills in `Integer.MAX_VALUE` for the minor (`PackFormat.TOP_CODEC`). Write `[121, 0]` to pin the exact minor.
- `description` is a text component in JSON form (string, object or array).
- To cover every 26.x release: `"min_format": 101, "max_format": 121` (26.1 = 101.1, 26.2 = 107.1, 26.3 = 121.0; 26.4 snapshot 8 = 127.0). This only works if the content is compatible, and in practice 26.3 broke most loot/worldgen JSON, so use overlays.
- `lastPreMinorVersion(SERVER_DATA) = 81`. The validation rules in `IntermediaryFormat.validate`:
  - min_format > 81: `supported_formats` is an **error** ("deprecated starting from pack format 82"). `pack_format` is optional but must lie in range if present.
  - min_format ≤ 81 (supporting old clients too): you **must** also give `supported_formats: [min, ≥81]`, and `pack_format` must be in range. `supported_formats[0]` must equal the min_format major.
  - Only `pack_format` ≤ 81: the legacy single-version form still loads.
  - `min_format` without `max_format` (or the reverse) is an error.

### Multi-version pack with overlays

```json
{
  "pack": {
    "description": "1.21.5 .. 26.3",
    "pack_format": 71,
    "supported_formats": [71, 121],
    "min_format": 71,
    "max_format": 121
  },
  "overlays": {
    "entries": [
      { "min_format": 121, "max_format": 121, "directory": "ov_26_3" },
      { "formats": [71, 81], "min_format": 71, "max_format": 81, "directory": "ov_legacy" }
    ]
  }
}
```
- Overlay entry keys: `min_format`, `max_format`, `formats` (legacy int range) and `directory` (regex `[-_a-zA-Z0-9.]+`). If **any** overlay has an effective min ≤81, **every** overlay must carry `formats` (`validateHolderList` with `requireOldField`).
- An overlay directory mirrors the pack root (`ov_26_3/data/...`). Overlays listed later win over earlier ones and over the root.
- Fabric adds conditional overlays under the key `fabric:overlays` (`FabricOverlayMetadataSection`: `entries[{condition, directory}]`) and per-file `"fabric:load_conditions"` (`src: fabric-api/fabric-resource-conditions-api-v1/.../ResourceConditions.java`). These keys are only honoured with Fabric API loaded.

### Other sections

```json
{
  "features": { "enabled": ["minecraft:trade_rebalance"] },
  "filter": { "block": [ { "namespace": "minecraft", "path": "loot_table/chests/.*" } ] }
}
```
- `features.enabled`: the feature flags in 26.3 are `minecraft:vanilla`, `minecraft:trade_rebalance`, `minecraft:redstone_experiments` and `minecraft:minecart_improvements` (`src: net/minecraft/world/flag/FeatureFlags.java`). The built-in experimental packs live at `jar: datapacks/{trade_rebalance,redstone_experiments,minecart_improvements}/`.
- `filter.block`: a list of `{namespace?, path?}` regexes. Matching files from **lower-priority** packs are hidden, which is how you delete a vanilla file that has no "empty" form.

## Folder layout (singular names since 1.21)

```
<pack>/pack.mcmeta
<pack>/pack.png                          (optional)
<pack>/data/<ns>/function/**/*.mcfunction
<pack>/data/<ns>/structure/**/*.nbt      (structure templates; vanilla ships only .nbt)
<pack>/data/<ns>/tags/<registry path>/**/*.json   (e.g. tags/block, tags/item, tags/function, tags/worldgen/biome)
<pack>/data/<ns>/<registry path>/**/*.json
```
The registry path comes from `Registries.elementsDirPath(key)` = `key.identifier().getPath()`, and tags from `"tags/" + path` (`src: net/minecraft/core/registries/Registries.java`).

### Every data-driven registry folder in 26.3

From `src: net/minecraft/resources/RegistryDataLoader.java` (60 registries).

**Static world registries (`WORLD_REGISTRIES`).** These load once when the world/server starts. **`/reload` does NOT reload them**, so restart the server after edits. Most are synced to clients.
`advancement`† `banner_pattern` `block_transformer` `cat_sound_variant` `cat_variant` `chat_type` `chicken_sound_variant` `chicken_variant` `cow_sound_variant` `cow_variant` `damage_type` `decorated_pot_pattern` `dialog` `dimension_type` `enchantment` `enchantment_provider` `frog_variant` `instrument` `jukebox_song` `painting_variant` `pig_sound_variant` `pig_variant` `sulfur_cube_archetype` `test_environment` `test_instance` `timeline` `trade_set` `trial_spawner` `trim_material` `trim_pattern` `villager_trade` `wolf_sound_variant` `wolf_variant` `world_clock` `zombie_nautilus_variant`
`worldgen/biome` `worldgen/block_state_provider` `worldgen/carver` `worldgen/density_function` `worldgen/feature` `worldgen/flat_level_generator_preset` `worldgen/material_condition` `worldgen/material_rule` `worldgen/multi_noise_biome_source_parameter_list` `worldgen/noise` `worldgen/noise_settings` `worldgen/placed_feature` `worldgen/processor_list` `worldgen/structure` `worldgen/structure_set` `worldgen/template_pool` `worldgen/world_preset`
(† `advancement` is actually in the reloadable list below.)

**Dimension registry (`DIMENSION_REGISTRIES`):** `dimension` (LevelStem: `{type, generator}`). Read at world load.

**Reloadable (`RELOADABLE_REGISTRIES`, picked up by `/reload`):** `loot_table` `predicate` `item_modifier` `slot_source` `context_float_provider` `context_int_provider` `advancement` `recipe`. Also reloaded: `function`, and tags of the built-in registries (block, item, entity_type, fluid, game_event, function, potion, point_of_interest_type, ...) via `TagLoader.loadTagsForExistingRegistries`.

**Diff against `jar:`**
- In the source but absent from the vanilla jar (valid, just empty in vanilla): `dimension` (vanilla dimensions come from `worldgen/world_preset`), `item_modifier`, `slot_source`, `tags/function`.
- In the jar but not registries: `datapacks/` (built-in feature packs), `structure/` (NBT templates), `tags/`.
- Vanilla tag folders in 26.3: `tags/{banner_pattern,block,damage_type,dialog,enchantment,entity_type,fluid,game_event,instrument,item,painting_variant,point_of_interest_type,potion,timeline,villager_trade}` and `tags/worldgen/{biome,feature,flat_level_generator_preset,structure,world_preset}`. Any registry can have tags, e.g. `tags/predicate`, `tags/item_modifier`, `tags/context_int_provider`, `tags/trade_set`, `tags/zombie_nautilus_variant`, and **`tags/recipe`** (reloadable registries get tags too: `ResourceManagerRegistryLoadTask` calls `TagLoader.loadTagsForRegistry` for every registry it loads). A recipe tag works wherever a recipe holder set is taken, e.g. `recipe_crafted.recipes: "#mypack:cooking"` (verified on the server: refpack `tags/recipe/ref_cooking.json`, `advancement/cook_anything.json`).
- Brand-new folders since 1.21.11: `block_transformer`, `context_float_provider`, `context_int_provider`, `slot_source`, `sulfur_cube_archetype`, `trade_set`, `villager_trade`, `world_clock`, `*_sound_variant` (cat/pig/cow/chicken; wolf already existed), `worldgen/block_state_provider`, `worldgen/material_rule`, `worldgen/material_condition`, `decorated_pot_pattern` (now data-driven and synced), and `recipe/brewing/*` (a vanilla subfolder only; any recipe path works).
- Renamed: `worldgen/configured_feature`→`worldgen/feature`, `worldgen/configured_carver`→`worldgen/carver`, plus `tags/worldgen/configured_feature`→`tags/worldgen/feature`.

**Gotcha:** the old plural folders (`functions/`, `loot_tables/`, `tags/blocks/`, `advancements/`, ...) were removed in 1.21 and are silently ignored. A file in a wrong folder raises no error.
