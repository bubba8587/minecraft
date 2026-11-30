<!-- dte:A2,A1 -->

# Advancements, recipes, tags, data components

Part of [Data packs](README.md): scope, sources and the other parts are there.

## Advancements

Codec: `src: net/minecraft/advancements/{Advancement,DisplayInfo,AdvancementRewards}.java`.
```json
{
  "parent": "minecraft:adventure/root",
  "display": {
    "icon": { "id": "minecraft:diamond" },
    "title": { "text": "Shiny" },
    "description": "Get a diamond",
    "frame": "goal",
    "background": "minecraft:gui/advancements/backgrounds/stone",
    "show_toast": true, "announce_to_chat": true, "hidden": false
  },
  "criteria": {
    "got": { "trigger": "minecraft:inventory_changed", "conditions": { "items": [ { "items": "minecraft:diamond" } ] } }
  },
  "requirements": [["got"]],
  "rewards": { "experience": 10, "loot": "mypack:reward", "recipes": ["mypack:thing"], "function": "mypack:on_reward" },
  "sends_telemetry_event": false
}
```
- `icon` is an ItemStackTemplate (`{id,count?,components?}` or a bare ID string).
- `background` is a texture asset ID without `textures/` or `.png`.
- `rewards.loot` is a loot table holder set (ID, list or `#tag`).
- Root advancements (no parent) need a `background` to show a tab.
- The `player` condition (on all triggers but `impossible`) is a loot condition: `{"type":"minecraft:entity_properties","entity":"this","predicate":{...}}`, or a predicate ID. The bare entity-predicate shorthand and condition lists were removed in 26.3.
- Triggers (`src: net/minecraft/advancements/triggers/CriteriaTriggers.java`): `impossible player_killed_entity entity_killed_player enter_block inventory_changed recipe_unlocked player_hurt_entity entity_hurt_player enchanted_item filled_bucket brewed_potion construct_beacon used_ender_eye summoned_entity bred_animals location slept_in_bed cured_zombie_villager villager_trade item_durability_changed levitation changed_dimension tick tame_animal placed_block consume_item effects_changed used_totem nether_travel fishing_rod_hooked channeled_lightning shot_crossbow spear_mobs killed_by_arrow hero_of_the_village voluntary_exile slide_down_block bee_nest_destroyed target_hit item_used_on_block default_block_use any_block_use player_generates_container_loot thrown_item_picked_up_by_entity thrown_item_picked_up_by_player player_interacted_with_entity player_sheared_equipment started_riding lightning_strike using_item fall_from_height ride_entity_in_lava kill_mob_near_sculk_catalyst allay_drop_item_on_block avoid_vibration recipe_crafted crafter_recipe_crafted fall_after_explosion`.
- 26.3 field renames: `recipe_crafted`/`crafter_recipe_crafted`: `recipe_id`→`recipes`. `recipe_unlocked`: `recipe`→`recipes`. `enter_block`/`slide_down_block`/`bee_nest_destroyed`: `block`→`blocks` (+`state`). `player_generates_container_loot`: `loot_table`→`loot_tables`. `brewed_potion.potion` is now a `potion_contents` component predicate.
- Classic patterns:
  - Function on an event: trigger with `rewards.function`, then `advancement revoke @s only ns:adv` inside the function so it can fire again.
  - `minecraft:tick` + a player predicate as a cheap per-player tick filter.

## Recipes (`data/<ns>/recipe/*.json`)

Serializers (`src: net/minecraft/world/item/crafting/RecipeSerializers.java`): `crafting_shaped crafting_shapeless crafting_dye crafting_imbue crafting_transmute crafting_decorated_pot crafting_special_bookcloning crafting_special_mapextending crafting_special_firework_rocket crafting_special_firework_star crafting_special_firework_star_fade crafting_special_bannerduplicate crafting_special_shielddecoration crafting_special_repairitem smelting blasting smoking campfire_cooking stonecutting smithing_transform smithing_trim brewing`.
Removed since 1.21.x: `crafting_special_armordye` (→`crafting_dye`), `crafting_special_tippedarrow` (→`crafting_imbue`), `crafting_special_mapcloning` (→`crafting_transmute`), `crafting_special_suspiciousstew`. There are no other special serializers.

Common fields (`Recipe.BookInfo`/`CommonInfo`): `category` (crafting: `building|redstone|equipment|misc`; cooking: `food|blocks|misc`), `group` (string), `show_notification` (bool, default true; now on most types).
- **Ingredient** (`Ingredient.CODEC`) = non-empty holder set of items: `"minecraft:stick"`, `["minecraft:a","minecraft:b"]` or `"#minecraft:planks"`. The pre-1.21.2 `{"item":..}`/`{"tag":..}` objects are gone, air is rejected, and there are no component-matching ingredients in vanilla.
- **Result** (`ItemStackTemplate`): `"minecraft:x"` or `{"id","count"(1..99),"components"}`.

```json
{ "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["##","##"], "key": {"#": "minecraft:oak_planks"}, "result": {"id":"minecraft:crafting_table"} }
{ "type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:melon_slice"], "result": "minecraft:melon_seeds" }
{ "type": "minecraft:smelting", "ingredient": "minecraft:clay_ball", "result": {"id":"minecraft:brick"}, "experience": 0.3, "cookingtime": 200 }
{ "type": "minecraft:stonecutting", "ingredient": "minecraft:tuff", "result": {"id":"minecraft:tuff_wall"} }
{ "type": "minecraft:smithing_transform", "template": "minecraft:netherite_upgrade_smithing_template", "base": "minecraft:diamond_axe", "addition": "#minecraft:netherite_tool_materials", "result": {"id":"minecraft:netherite_axe"} }
{ "type": "minecraft:smithing_trim", "template": "minecraft:eye_armor_trim_smithing_template", "base": "#minecraft:trimmable_armor", "addition": "#minecraft:trim_materials", "pattern": "minecraft:eye" }
{ "type": "minecraft:crafting_transmute", "group": "shulker_box_dye", "input": "#minecraft:shulker_boxes", "material": "minecraft:red_dye", "result": {"id":"minecraft:red_shulker_box"}, "material_count": [1,1], "add_material_count_to_result": false }
{ "type": "minecraft:crafting_dye", "target": "minecraft:wolf_armor", "dye": "#minecraft:dyes", "result": {"id":"minecraft:wolf_armor"} }
{ "type": "minecraft:crafting_imbue", "source": "minecraft:lingering_potion", "material": "minecraft:arrow", "result": {"id":"minecraft:tipped_arrow","count":8} }
{ "type": "minecraft:brewing",
  "input": { "item": "minecraft:potion", "potion_contents": { "potions": "minecraft:water" } },
  "reagent": { "item": "minecraft:stone" },
  "output": { "id": "minecraft:potion", "components": { "minecraft:potion_contents": { "potion": "minecraft:mundane" } } } }
```
- Cooking recipes: `ingredient`, `result`, `cookingtime` (**required**), `experience` (default 0). Blast furnace and smoker speed-ups come from `context_float_provider` `cooking/speed_default`, so a custom blasting recipe whose old time was 100 should now say 200.
- Brewing: `input`/`reagent` are `PotionIngredient` (`item` ingredient plus optional `potion_contents` **predicate**, which uses `potions`, plural). `output` is an ItemStackTemplate. Any items work in any slot.
- Other special recipes take configurable ingredients:
  - `crafting_special_bookcloning{source, material, allowed_generations, result}`
  - `crafting_special_mapextending{map, material, result}`
  - `crafting_special_firework_rocket{shell, fuel, star, result}`
  - `crafting_special_firework_star{dye, fuel, shapes{...}, trail, twinkle, result}`
  - `crafting_special_firework_star_fade{target, dye, result}`
  - `crafting_special_bannerduplicate{banner, result}`
  - `crafting_special_shielddecoration{target, banner, result}`
  - `crafting_decorated_pot{back,left,right,front,result}`
  - `crafting_special_repairitem{}`
- Recipes are **not** auto-unlocked. Unlock them through `advancement` rewards, `recipe give`, or the `limited_crafting` gamerule semantics.
- Override a vanilla recipe by using the same path. To remove one, use the pack.mcmeta `filter` section. There is no empty-recipe type, and an invalid recipe is **not** skipped: in 26.3 recipes load through `RegistryDataLoader` like other registries, so one bad file (e.g. a shapeless recipe with `"ingredients": []`: `List is too short: 0, expected range [1-9]`) logs `Registry loading errors` and the server refuses to start (verified on the server).

## Tags

`TagFile` (`src: net/minecraft/tags/TagFile.java`, `TagEntry.java`):
```json
{ "replace": false, "values": [ "minecraft:stone", "#minecraft:logs", { "id": "#c:ores", "required": false } ] }
```
- `replace: true` discards lower-priority definitions. Otherwise all packs merge.
- An entry that cannot be resolved makes the **whole tag fail** unless it has `required:false`. Always mark optional cross-mod entries `required:false`.
- `#c:` **convention tags** are not vanilla. They ship with Fabric API (`fabric-convention-tags-v2`, e.g. `data/c/tags/item/ingots/iron.json`, ~109 item and ~60 block tag files) and NeoForge. On a pure vanilla server `#c:...` does not exist, so reference them only inside `required:false` entries or inside your own `c` namespace files. Fabric's `c:ingots` is a union of `#c:ingots/<material>` subtags.
- Function tags (`tags/function`) are reloadable. Tags of static world registries (`tags/worldgen/biome`, `tags/enchantment`, `tags/damage_type`, `tags/timeline`, `tags/villager_trade`, ...) need a restart.
- 26.x tag renames to watch:
  - block: `dry_vegetation_may_place_on`→`supports_dry_vegetation`, `bamboo_plantable_on`→`supports_bamboo`, `small_dripleaf_placeable`→`supports_small_dripleaf`, `big_dripleaf_placeable`→`supports_big_dripleaf`, `mushroom_grow_block`→`overrides_mushroom_light_requirement`, `snow_layer_can_survive_on`→`support_override_snow_layer`, `snow_layer_cannot_survive_on`→`cannot_support_snow_layer` (26.1); `concrete_powder`→`concrete_powders` (26.2); `convertable_to_mud`→`convertible_to_mud` (26.3).
  - Removed: `overworld_carver_replaceables`/`nether_carver_replaceables` (26.3; carvers replace anything), item `#dyeable` (26.1), item `#brewing_fuel` (26.3).
  - Structure: `on_*_explorer_maps`→`on_woodland_mansion_maps`, `on_ocean_monument_maps`, `on_jungle_pyramid_maps`, `on_swamp_hut_maps`, `on_buried_trial_chambers_map` (26.3).

## Data components inside data packs

- Item stacks in JSON (`ItemStackTemplate`): `{"id":"minecraft:x","count":1,"components":{"minecraft:custom_name":{"text":"A"},"!minecraft:food":{}}}`. A `!`-prefixed key removes a component.
- Component IDs in 26.3 (`src: net/minecraft/core/component/DataComponents.java`) include the new `additional_trade_cost`, `dye`, `block_transformer`, `villager_food`, `sulfur_cube_content`, `compostable`, `cooking_fuel`, `brewing_fuel`, `attack_animation`, `interact_animation`, `mob_visibility`, `sign_text_front`, `sign_text_back`, `waxed`, `cushion/color`. Removed: `swing_animation` and `map_color` (26.3). `pot_decorations` is now an object `{back,left,right,front}` of item stacks (26.3).
- See the item-components knowledge file for full component formats.
