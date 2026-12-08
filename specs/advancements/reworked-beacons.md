<!-- dte:A3,B17 -->
# Advancements: Reworked Beacons

Part of [Advancements](../advancements.md): design principles, tab layout and counts are there.

## Reworked Beacons (`bubbas_reworked_beacons`), Nether tab

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Slot Machine** | Power a beacon with an item in its slot | task | — | `amethyst_shard` | `minecraft:nether/create_beacon` |
| **Hang in There** | Hang a beacon upside down | task | — | `beacon` | Slot Machine |
| **Beam Me Down** | Pair a beacon with an upside-down beacon above it | goal | — | `ender_pearl` | Hang in There |
| **Underground Empire** | Power a beacon pair with two full 4-layer pyramids | challenge | 100 | `nether_star` | Beam Me Down |
| **Everyone's Invited** | Get hurt by a mob a beacon made stronger | task, hidden | — | `iron_sword` | Slot Machine |

<details><summary>Triggers (Reworked Beacons — 5 total: 2 V, 3 C)</summary>

- `nether/one_slot`: **C** `beacon_payload` (players inside a powered beacon's area on each pulse, spectators not counted, `BeaconLogic.awardAdvancements`)
- `nether/hang_in_there`: **V** `placed_block`, `match_block` beacon with state `upside_down=true`
- `nether/beam_me_down`: **C** `beacon_paired` (the same pulse, when the beacon is paired)
- `nether/underground_empire`: **C** `beacon_paired_full` (both pyramids level 4)
- `nether/everyones_invited`: **V** `entity_hurt_player` where the attacker has ambient Strength (any beacon's; whose beacon can't be told)

</details>
