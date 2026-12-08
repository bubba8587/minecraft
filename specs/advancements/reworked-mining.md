<!-- dte:A3,B17 -->
# Advancements: Reworked Mining

Part of [Advancements](../advancements.md): design principles, tab layout and counts are there.

## Reworked Mining (`bubbas_reworked_mining`), Story & Nether tabs

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Wrong Tool for the Job** | Break deepslate with a pickaxe weaker than diamond | task | — | `stone_pickaxe` | `minecraft:story/mine_stone` |
| **Bare Knuckle** | Break stone with your bare hands | task, hidden | — | `cobblestone` | `minecraft:story/mine_stone` |
| **Lucky Strike** | Uncover a rare find in plain stone or deepslate | task | — | `iron_nugget` | `minecraft:story/mine_stone` |
| **Diamond in the Rough** | Find a diamond inside plain deepslate | challenge | 50 | `diamond` | Lucky Strike |
| **Efficiency Expert** | Get an iron pickaxe with Efficiency V | goal | — | `iron_pickaxe` | `minecraft:story/iron_tools` |
| **Built to Last** | Find an enchanted book of True Unbreaking | goal | — | `enchanted_book` | `minecraft:story/enchant_item` |
| **Forever Tool** | Put True Unbreaking on a netherite tool or weapon | challenge | 100 | `netherite_pickaxe` | Built to Last |
| **Quartz Is the New Iron** | Get a quartz pickaxe | task | — | `quartz_pickaxe` | `minecraft:nether/root` |
| **Cover Me in Quartz** | Get a full set of quartz armor | goal | — | `quartz_chestplate` | Quartz Is the New Iron |

<details><summary>Triggers (Reworked Mining — 9 total: 5 V, 4 C)</summary>

- `story/wrong_tool`: **C** `deepslate_weak_pick` (after-break: deepslate broken with any `#minecraft:pickaxes` but diamond and netherite, `advancement/MiningAdvancements`)
- `story/bare_knuckle`: **C** `stone_bare_hand` (after-break: `#minecraft:base_stone_overworld` with an empty main hand)
- `story/lucky_strike`: **C** `rare_find` (Fabric `MODIFY_DROPS` on the find blocks' tables: a drop that isn't the block, cobblestone or cobbled deepslate)
- `story/diamond_rough`: **C** `rare_find_diamond` (the same, a diamond from deepslate)
- `story/efficiency_expert`: **V** `inventory_changed` `iron_pickaxe` with Efficiency 5
- `story/built_to_last`: **V** `inventory_changed` `enchanted_book` storing `bubbas_reworked_mining:true_unbreaking`
- `story/forever_tool`: **V** `inventory_changed` a netherite sword, axe, pickaxe, shovel, hoe or spear with `bubbas_reworked_mining:true_unbreaking`
- `nether/quartz_pickaxe`: **V** `inventory_changed` `quartz_pickaxe`
- `nether/quartz_armor`: **V** `inventory_changed` all four quartz armor items

</details>
