<!-- dte:A2,A1 -->

# Items, combat, enchanting

Part of [Data-driven registries](README.md): scope, sources and the other parts are there.

## `enchantment` (`src: net/minecraft/world/item/enchantment/Enchantment.java`)

Fields:
- `description`, `exclusive_set?`, `supported_items`, `primary_items?`, `weight`, `max_level`
- `min_cost{base,per_level_above_first}`, `max_cost{...}`, `anvil_cost`
- `slots` (`any|mainhand|offhand|hand|feet|legs|chest|head|armor|body|saddle`)
- `effects` (map of effect component → list)
```json
{ "description": { "translate": "enchantment.minecraft.sharpness" },
  "supported_items": "#minecraft:enchantable/sharp_weapon", "primary_items": "#minecraft:enchantable/melee_weapon",
  "exclusive_set": "#minecraft:exclusive_set/damage", "weight": 10, "max_level": 5,
  "min_cost": { "base": 1, "per_level_above_first": 11 }, "max_cost": { "base": 21, "per_level_above_first": 11 },
  "anvil_cost": 1, "slots": ["mainhand"],
  "effects": { "minecraft:damage": [ { "effect": { "type": "minecraft:add", "value": { "type": "minecraft:linear", "base": 1.0, "per_level_above_first": 0.5 } } } ] } }
```
- Effect components (`EnchantmentEffectComponents`): `damage_protection damage_immunity damage smash_damage_per_fallen_block knockback armor_effectiveness post_attack post_piercing_attack hit_block item_damage equipment_drops location_changed tick ammo_use projectile_piercing projectile_spawned projectile_spread projectile_count trident_return_acceleration fishing_time_reduction fishing_luck_bonus block_experience mob_experience repair_with_xp attributes crossbow_charge_time crossbow_charging_sounds trident_sound prevent_equipment_drop prevent_armor_change trident_spin_attack_strength`.
- Value effects: `add all_of multiply remove_binomial exponential set`.
- Entity effects: `all_of apply_mob_effect change_item_damage damage_entity explode ignite apply_impulse apply_exhaustion play_sound replace_block replace_disk run_function set_block_properties spawn_particles summon_entity`. Location effects add `attribute`.
- Level-based values: `clamped fraction levels_squared linear exponent lookup`.
- Enchantability (which items can be enchanted) comes from item tags under `tags/item/enchantable/*`. Enchanting-table availability comes from `tags/enchantment/in_enchanting_table` etc.

## `enchantment_provider` (`EnchantmentProvider` types `by_cost`, `by_cost_with_difficulty`, `single`)

Used by mob spawn equipment, raids and enderman drops via loot/spawn code.
```json
{ "type": "minecraft:by_cost_with_difficulty", "enchantments": "#minecraft:on_mob_spawn_equipment", "min_cost": 5, "max_cost_span": 17 }
{ "type": "minecraft:single", "enchantment": "minecraft:piercing", "level": 1 }
```

## `damage_type`

Fields: `message_id`, `scaling` (`never|when_caused_by_living_non_player|always`), `exhaustion`, `effects?` (`hurt|thorns|drowning|burning|poking|freezing`), `death_message_type?` (`default|fall_variants|intentional_game_design`). Behaviour flags live in `tags/damage_type/*` (`bypasses_armor`, `is_fire`, `no_knockback`, ...). 26.2 added `minecraft:sulfur_cube_hot`.
```json
{ "exhaustion": 0.1, "message_id": "arrow", "scaling": "when_caused_by_living_non_player" }
```

## `trim_material` / `trim_pattern`

- 26.3 trim_material: `{description, palette_id}`. `asset_name` was replaced by `palette_id`, and `override_armor_assets` was removed (overrides now live in the resource pack's equipment asset).
- trim_pattern: `{asset_id, description, decal}`.
- Trim materials are tied to items through the `provides_trim_material` component. Patterns are referenced by smithing_trim recipes (`pattern`).
```json
{ "description": { "color": "#ECECEC", "translate": "trim_material.minecraft.iron" }, "palette_id": "minecraft:trim/iron" }
{ "asset_id": "minecraft:coast", "decal": false, "description": { "translate": "trim_pattern.minecraft.coast" } }
```

## `banner_pattern`, `decorated_pot_pattern`

- banner_pattern: `{asset_id, translation_key}`. Loom placement is via `tags/banner_pattern/*` and items with the `provides_banner_patterns` component.
- decorated_pot_pattern (synced, data-driven): `{asset_id}`. The sherd item → pattern link is the `provides_pottery_pattern` component.
```json
{ "asset_id": "minecraft:creeper", "translation_key": "block.minecraft.banner.creeper" }
{ "asset_id": "minecraft:blade_pottery_pattern" }
```

## `instrument`, `jukebox_song`, `painting_variant`

```json
{ "description": { "translate": "instrument.minecraft.ponder_goat_horn" }, "range": 256.0, "sound_event": "minecraft:item.goat_horn.sound.0", "use_duration": 7.0 }
{ "comparator_output": 1, "description": { "translate": "jukebox_song.minecraft.13" }, "length_in_seconds": 178.0, "sound_event": "minecraft:music_disc.13" }
{ "asset_id": "minecraft:kebab", "width": 1, "height": 1, "title": { "translate": "painting.minecraft.kebab.title", "color": "yellow" }, "author": { "translate": "painting.minecraft.kebab.author", "color": "gray" } }
```
- instrument (26.3): optional `durability_damage`, and `use_duration` may be 0.
- painting placeability: `tags/painting_variant/placeable`.
- `sound_event` accepts an ID or an inline `{sound_id, range?}`.
