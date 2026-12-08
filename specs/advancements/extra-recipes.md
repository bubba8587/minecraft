<!-- dte:A3,B17 -->
# Advancements: Extra Recipes

Part of [Advancements](../advancements.md): design principles, tab layout and counts are there.

## Extra Recipes (`bubbas_extra_recipes`), Story, Adventure & Husbandry tabs

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Gross...** | Smoke rotten flesh into leather | task | — | `leather` | `minecraft:husbandry/root` |
| **No Creepers Harmed** | Craft gunpowder from calcite, coal, and sulfur spikes | task | — | `gunpowder` | `minecraft:adventure/root` |
| **Pitch Fork** | Craft a trident from prismarine | task | — | `trident` | `minecraft:adventure/root` |
| **Shard Work** | Craft a Nether Quartz from four Quartz Shards *(mod only)* | task | — | `quartz_shard` | `minecraft:story/mine_stone` |
| **Lab-Grown** | Blast a coal block into Synthetic Diamond Ore | task | — | `deepslate_diamond_ore` | `minecraft:story/mine_diamond` |
| **Lab-Grown Disappointment** | Mine Synthetic Diamond Ore and get nothing *(mod only)* | task, hidden | — | `coal_block` | Lab-Grown |
| **Homemade Wings** | Craft a Glider *(mod only)* | task | — | `glider` | `minecraft:adventure/root` |
| **Don't Look Down** | Glide with a Glider *(mod only)* | task | — | `phantom_membrane` | Homemade Wings |

<details><summary>Triggers (Extra Recipes — 8 total: 7 V, 1 C)</summary>

- `husbandry/gross`: **V** `inventory_changed` `leather` with the recipe's exact `minecraft:lore` (datapack + mod)
- `adventure/gunpowder`: **V** `recipe_crafted` `bubbas_extra_recipes:calcite2gunpowder` (works in datapack + mod)
- `adventure/pitch_fork`: **V** `recipe_crafted` `bubbas_extra_recipes:trident` (works in datapack + mod)
- The four datapack ones live in `datapacks/bubbas_extra_recipes` (the mod ships that datapack built in). Datapacks can't carry lang files, so their titles carry English `fallback` text; the mod's lang file has the same lines.
- `story/quartz_shards`: **V** `recipe_crafted` `bubbas_extra_recipes:quartz_from_shards` (mod only)
- `story/lab_grown`: **V** `inventory_changed` `deepslate_diamond_ore` with `minecraft:block_state {synthetic:"true"}` (datapack + mod)
- `story/lab_dud`: **C** `synthetic_dud` (mod only; `MODIFY_DROPS`: synthetic ore broken by a player dropped nothing)
- `adventure/homemade_wings`: **V** `inventory_changed` `bubbas_extra_recipes:glider` (mod only)
- `adventure/dont_look_down`: **V** `tick` player `is_fall_flying` wearing `bubbas_extra_recipes:glider` (mod only)

</details>
