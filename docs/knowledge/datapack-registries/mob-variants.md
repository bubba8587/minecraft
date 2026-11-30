<!-- dte:A2,A1 -->

# Mob variants and sound variants

Part of [Data-driven registries](README.md): scope, sources and the other parts are there.

Variants are synced registries, and each one is validated `RegistryValidator.nonEmpty()`, so **never empty a variant registry**.
- Selection uses `spawn_conditions: [{priority, condition?}]`, and the highest-priority matching entry wins.
- Condition types (`SpawnConditions`): `biome{biomes}`, `structure{structures}`, `moon_brightness{range}`.
- Entities store the variant as the component `minecraft:<mob>/variant` (and `<mob>/sound_variant`), which you can use in `summon`/`data`/predicates.

| Registry | Fields (source codec) | Vanilla example |
|---|---|---|
| `wolf_variant` | `assets{wild,tame,angry}`, `baby_assets{...}`, `spawn_conditions` | `pale.json` |
| `wolf_sound_variant` | `adult_sounds`, `baby_sounds` (each `ambient_sound death_sound growl_sound hurt_sound pant_sound whine_sound step_sound`) | `classic.json` (7 vanilla) |
| `cat_variant` | `asset_id`, `baby_asset_id`, `spawn_conditions` | `tabby.json` |
| `cat_sound_variant` (26.1) | `adult_sounds`/`baby_sounds`: `ambient_sound stray_ambient_sound hiss_sound hurt_sound death_sound eat_sound beg_for_food_sound purr_sound purreow_sound` | `classic`, `royal` |
| `pig_variant` | `asset_id`, `baby_asset_id`, `model?` (`normal`/`cold`), `spawn_conditions` | `temperate.json` |
| `pig_sound_variant` (26.1) | `adult_sounds`/`baby_sounds`: `ambient_sound hurt_sound death_sound step_sound eat_sound` | `classic`, `mini`, `big` |
| `cow_variant` | `asset_id`, `baby_asset_id`, `model?` (`normal|cold|warm`), `spawn_conditions` | `cold.json` |
| `cow_sound_variant` (26.1) | **flat** (no adult/baby split): `ambient_sound hurt_sound death_sound step_sound` | `classic`, `moody` |
| `chicken_variant` | `asset_id`, `baby_asset_id`, `model?`, `spawn_conditions` | `warm.json` |
| `chicken_sound_variant` (26.1) | `adult_sounds`/`baby_sounds`: `ambient_sound hurt_sound death_sound step_sound` | `classic`, `picky` |
| `frog_variant` | `asset_id`, `spawn_conditions` | `warm.json` |
| `zombie_nautilus_variant` (1.21.11) | `asset_id`, `model?` (`warm`), `spawn_conditions` | `temperate`, `warm` |

```json
{ "asset_id": "minecraft:entity/cow/cow_cold", "baby_asset_id": "minecraft:entity/cow/cow_cold_baby", "model": "cold",
  "spawn_conditions": [ { "priority": 1, "condition": { "type": "minecraft:biome", "biomes": "#minecraft:spawns_cold_variant_farm_animals" } } ] }
{ "ambient_sound": "minecraft:entity.cow_moody.ambient", "death_sound": "minecraft:entity.cow_moody.death", "hurt_sound": "minecraft:entity.cow_moody.hurt", "step_sound": "minecraft:entity.cow_moody.step" }
```
- `asset_id` is a texture path under `assets/<ns>/textures/` without `.png`, so the texture has to come from a **resource pack**.
- 26.1 added the `baby_*` assets/sounds. The wolf sound fields moved under `adult_sounds`.
- Sound variants are picked at random among all entries (no spawn conditions; UNVERIFIED exact selection logic).

## `sulfur_cube_archetype` (26.2, `src: net/minecraft/world/entity/SulfurCubeArchetype.java`)

The Sulfur Cube mob takes behaviour from the item it has absorbed: the item's tag membership picks the archetype.
Fields:
- `items` (item holder set, typically `#minecraft:sulfur_cube_archetype/<name>`), `buoyant`
- `explosion?{fuse>0, power≥0, causes_fire}`
- `contact_damage?{amount (float provider), damage_type, attribute_to_source}`
- `knockback_modifiers{horizontal_power, vertical_power}`
- `attribute_modifiers:[{attribute, id, amount, operation}]`
- `sound_settings{hit_sound, push_sound, push_sound_impulse_threshold, push_sound_cooldown}`

Vanilla has 12: `regular bouncy slow_bouncy fast_flat slow_flat light fast_sliding slow_sliding high_resistance sticky explosive hot`.
```json
{ "items": "#minecraft:sulfur_cube_archetype/explosive", "buoyant": true,
  "explosion": { "causes_fire": false, "fuse": 120, "power": 3 },
  "knockback_modifiers": { "horizontal_power": 0.4125, "vertical_power": 0.09 },
  "attribute_modifiers": [ { "attribute": "minecraft:bounciness", "id": "minecraft:explosive_add_bounciness", "amount": 0.5, "operation": "add_value" } ],
  "sound_settings": { "hit_sound": "minecraft:entity.sulfur_cube.explosive.hit", "push_sound": "minecraft:entity.sulfur_cube.explosive.push", "push_sound_cooldown": 0.7, "push_sound_impulse_threshold": 0.1 } }
```
The absorbed item is the `minecraft:sulfur_cube_content` component on the entity/bucket.
