<!-- dte:A2,A1 -->
# Data-driven registries in Java 26.3: JSON shapes with vanilla examples

Scope: every registry a 26.3 data pack can add to or override (`data/<ns>/<registry path>/<id>.json`), with its codec fields, a minimal real vanilla example, and what the 26.x registries do. Commands, functions, loot/predicate/advancement/recipe syntax and tooling are in `../datapacks/README.md`.
Verified 2026-11-14 against 26.3 (data pack format 121.0): codecs in `src: = build/mcsrc/26.3/common/`, examples from `jar: = build/mcsrc/26.3/vanilla/data/minecraft/` (unpacked by `tools/mcsrc.py`), plus the minecraft.wiki 26.1/26.2/26.3 changelogs where noted.

The registry list comes from `src: net/minecraft/resources/RegistryDataLoader.java` (`WORLD_REGISTRIES`, `DIMENSION_REGISTRIES`, `RELOADABLE_REGISTRIES`, `SYNCHRONIZED_REGISTRIES`). Folder = `Registries.<KEY>` path (`src: net/minecraft/core/registries/Registries.java`).

## Parts

- [dimensions.md](dimensions.md): `dimension_type`, `dimension` (LevelStem), `world_clock`, `timeline`.
- [worldgen-biomes-features.md](worldgen-biomes-features.md): `worldgen/biome`, `feature` (was `configured_feature`), `placed_feature`, `block_state_provider` (new in 26.3), `carver`.
- [worldgen-noise-structures.md](worldgen-noise-structures.md): `noise_settings`, `material_rule`/`material_condition` (new in 26.3), `density_function`, `noise`, `structure`, `structure_set`, `template_pool`, `processor_list`, `world_preset`, flat presets, multi-noise parameter lists.
- [items-combat-enchanting.md](items-combat-enchanting.md): `enchantment`, `enchantment_provider`, `damage_type`, trims, banner and pot patterns, `instrument`, `jukebox_song`, `painting_variant`.
- [mob-variants.md](mob-variants.md): Mob variants and sound variants, `sulfur_cube_archetype` (26.2).
- [villager-trading.md](villager-trading.md): Villager trading (26.1): `villager_trade`, `trade_set`.
- [block-interactions-and-numbers.md](block-interactions-and-numbers.md): `block_transformer`, `context_int_provider`/`context_float_provider`, `slot_source` (26.3), and where predicate, item modifier, loot table, advancement and recipe shapes live.
- New in 26.4 (world registries, synced; not yet given their own page; src: `RegistryDataLoader.java:155-156`, jar `block_sound_set/`, `dispense_behavior/`): `block_sound_set` (`{"break_sound", "step_sound", "place_sound", "hit_sound", "fall_sound"}` sound ids, optional `volume`/`pitch`; blocks point at one by key, `amethyst` was renamed `amethyst_block`) and `dispense_behavior` (a list of behaviours, e.g. `[{"type": "minecraft:spawn_mob"}]` or `shoot_projectile` with `offset`/`power`/`scale`/`uncertainty`; items point at one through the `minecraft:dispense_behavior` component).
- [chat-ui-misc.md](chat-ui-misc.md): `chat_type`, `dialog`, `trial_spawner`, `test_environment`/`test_instance`.

## Conventions used by almost every codec

- **Holder / reference**: a field typed `Holder<X>` accepts a string ID (`"minecraft:foo"`, which resolves into the registry) **or** an inline object. A field typed `HolderSet<X>` accepts `"id"`, `["id", ...]` or `"#tag"`. In 26.3 a list may also mix inline values and IDs (`RegistryCodecs.holderSet`).
- **Block state** (`StateHolder.codec` / `BlockState.CODEC`): `"minecraft:stone"` (default state) or `{"id":"minecraft:oak_log","properties":{"axis":"y"}}`. The old `Name`/`Properties` keys are **gone** from JSON.
- **Colours**: `"#rrggbb"` / `"#aarrggbb"` strings (`ExtraCodecs.STRING_RGB_COLOR`/`STRING_ARGB_COLOR`) in biome effects and environment attributes.
- **Text components**: JSON form in these files.
- **Int/float providers** (worldgen, not loot): `constant uniform biased_to_bottom very_biased_to_bottom clamped weighted_list clamped_normal trapezoid` (int, `IntProviders`) and `constant uniform clamped_normal trapezoid` (float). A bare number means constant. Loot-style **context** providers are a separate system (see `context_int_provider` below).
- **Environment attribute maps** (dimension_type, biome): `{"minecraft:<attr>": value}` or `{"minecraft:<attr>": {"argument": value, "modifier": "<mod>"}}`. Modifiers (`src: net/minecraft/world/attribute/modifier/AttributeModifier.java`): `override alpha_blend add subtract multiply blend_to_gray minimum maximum and nand or nor xor xnor append overlay`. Each attribute type allows only some of them.
- **Environment attribute IDs** (`src: net/minecraft/world/attribute/EnvironmentAttributes.java`):
  - visual: `fog_color fog_start_distance fog_end_distance sky_fog_end_distance cloud_fog_end_distance water_fog_color water_fog_start_distance water_fog_end_distance sky_color sunrise_sunset_color cloud_color cloud_height sun_angle moon_angle star_angle moon_phase star_brightness block_light_tint sky_light_color sky_light_factor night_vision_color ambient_light_color default_dripstone_particle ambient_particles`
  - audio: `background_music music_volume ambient_sounds firefly_bush_sounds`
  - gameplay: `sky_light_level can_start_raid water_evaporates bed_rule straw_bed_rule respawn_anchor_works nether_portal_spawns_piglin fast_lava increased_fire_burnout eyeblossom_open turtle_egg_hatch_chance piglins_zombify snow_golem_melts creaking_active surface_slime_spawn_chance cat_waking_up_gift_chance bees_stay_in_hive monsters_burn can_pillager_patrol_spawn natural_mob_spawns creature_world_gen_spawn_probability villager_activity baby_villager_activity`
  - Each ID is prefixed `minecraft:` in files. Layering order is dimension → biome → timeline (`EnvironmentAttributeSystem`). Biomes only accept positional attributes (`CODEC_ONLY_POSITIONAL`).
- **Reload**: everything here except `loot_table predicate item_modifier slot_source context_*_provider advancement recipe` needs a **server restart**. Static registries are frozen at world load and synced to clients during configuration.

## Registries that are *not* data-driven (common surprises)

Built-in, code-only, cannot be added by a data pack: blocks, items, entity types, mob effects, potions, attributes, particle types, sound events (sounds are added via resource packs, and `sound_event` fields accept inline `{sound_id}`), villager professions/types, POI types (tags only), game rules, stats, menus, `test_function`, `trigger_type`, every `*_type` registry (feature_type, loot_function_type, ...), environment attributes, world clock *mechanics*, timeline attribute types, and default item components. Use Fabric or other mods for these. Tags on them are data-driven.

## Where to look

- Registry list and codecs: `src: net/minecraft/resources/RegistryDataLoader.java`. Each `DIRECT_CODEC`/`CODEC` field is the authoritative schema.
- Vanilla bootstrap code (shows intent and defaults): `*s.bootstrap(BootstrapContext)` classes, e.g. `ContextIntProviders`, `TradeSets`, `VillagerTrades`, `Timelines`, `WorldClocks`, `SulfurCubeArchetypes`, `BlockTransformers`.
- Real data: `jar:` (per-type examples above). Per-snapshot diffs: `github.com/misode/mcmeta` branches `<version>-diff`. Schemas: `SpyglassMC/vanilla-mcdoc/java/data/**` (`#[since="26.3"]` annotations).
