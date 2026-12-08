<!-- dte:A3,B17 -->
# Advancements: Wander

Part of [Advancements](../advancements.md): design principles, tab layout and counts are there.

## Wander (`bubbas_wanderings`), Adventure tab

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Off the Beaten Path** | Solve a puzzle site and find a Wanderite | task | — | `wanderite` | `minecraft:adventure/root` |
| **Seen It All** | Solve every kind of puzzle site | challenge | 100 | `wanderite_block` | Off the Beaten Path |
| **I Spy** | Find the far pumpkin through a look-through's arch with a Spyglass | task | — | `spyglass` | Off the Beaten Path |
| **Well Wishes** | Drop an offering into a wishing well and get something back | task | — | `gold_nugget` | Off the Beaten Path |
| **Fellow Travelers** | Trade with a Wandering Explorer, a Wandering Apothecary and a Wandering Drover | goal | — | `filled_map` | `minecraft:adventure/trade` |

<details><summary>Triggers (Wander — 5 total: 2 V, 3 C)</summary>

Source: `mods/bubbas_wanderings/advancements.json`; C is the `bubbas_wanderings:event` trigger, sent to players within 16 blocks of a site when it pays.

- `first_wanderite`: **V** `inventory_changed` `bubbas_wanderings:wanderite`
- `every_site`: **C** one criterion per site kind, `solved_<kind>` (the core test `solvesCountTowardTheChecklist` keeps it naming every kind)
- `look_through`: **C** `solved_look_through` (only a Spyglass solves a look-through); also on the Seen It All checklist
- `wishing_well`: **C** `solved_wishing_well`; also on the Seen It All checklist
- `fellow_travelers`: **V** `villager_trade` with each of the three Visitors

</details>
