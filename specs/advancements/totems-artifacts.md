<!-- dte:A3,B17 -->
# Advancements: Totems & Artifacts

Part of [Advancements](../advancements.md): design principles, tab layout and counts are there.

## Totems & Artifacts (`bubbas_totems_artifacts`), own tab

Built: source `mods/bubbas_totems_artifacts/advancements.json` (`python3 tools/advancements.py`), custom moments on `bubbas_totems_artifacts:event` (`advancement/EventTrigger`). Background: deepslate tiles.

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Totems & Artifacts** | Find a totem or the Grave Talisman | task | — | `totem_of_warding` | *(root)* |
| **Dead Reckoning** | Carry a Grave Talisman, which glows when undead are near | task | — | `grave_talisman` | Totems & Artifacts |
| **Strike a Pose** | Sneak and use a totem on a block to set it down as a statue | task | — | `polished_deepslate` | Totems & Artifacts |
| **Idol Hands** | Set down a Totem of Undying as a statue. It does nothing at all | task, hidden | — | `totem_of_undying` | Strike a Pose |
| **Scrap Paper** | Find a relic map shred | task | — | `relic_map_shred` | Totems & Artifacts |
| **X Marks the Spot** | Piece together a whole relic map | goal | — | `filled_map` | Scrap Paper |
| **Dig Here** | Enter a relic vault | goal | — | `deepslate_tiles` | X Marks the Spot |
| **Fortune and Glory** | Loot a grand relic vault, the one a nine-piece map leads to | challenge | 100 | `diamond_block` | Dig Here |
| **Skeletons in the Closet** | Loot the hidden vault behind a noble crypt *(cross-mod: Reworked Mobs)* | goal, hidden | — | `chiseled_stone_bricks` | Dig Here |
| **Totem Pole** | Collect all twelve totems, including the Totem of Undying | challenge | 100 | `totem_of_the_end` | Dig Here |
| **Can't Take It With You** | Die carrying a Totem of Keeping and keep everything | goal | — | `totem_of_keeping` | Totems & Artifacts |
| **Seek and Ye Shall Find** | Reach the place a Totem of Seeking points to | task | — | `totem_of_seeking` | Totems & Artifacts |
| **Blink and You'll Miss It** | Teleport with a Totem of the End | task | — | `totem_of_the_end` | Totems & Artifacts |
| **Should Have Read the Tooltip** | Get hurt by water while holding a Totem of the End | task, hidden | — | `water_bucket` | Blink and You'll Miss It |
| **Second Wind** | Catch a gust from a Totem of the North Wind while gliding | task | — | `totem_of_north_wind` | Totems & Artifacts |
| **Rain, Rain, Go Away** | End a storm with a Totem of Clear Skies | task | — | `totem_of_clear_skies` | Totems & Artifacts |
| **Back to Square One** | Use a Totem of the Beginning to turn the ground around you back to how it was *(cross-mod: Reworked Mobs)* | goal | — | `totem_of_the_beginning` | Totems & Artifacts |
| **Gated Community** | Stand in the ward of a beacon holding a Totem of Warding *(cross-mod: Reworked Beacons)* | goal | — | `beacon` | Totems & Artifacts |
| **Orbit** | Watch a Totem of Gathering's ring, in a beacon or a statue, catch dropped items | goal | — | `totem_of_gathering` | Totems & Artifacts |
| **Auto-Mapped** | Slip a map into a Totem of Seeking statue to let it fill itself in | goal | — | `filled_map` | Seek and Ye Shall Find |
| **Green Thumb** | Let a Totem of Growth plant a dropped seed on its own | task | — | `totem_of_growth` | Totems & Artifacts |
| **Blast Proof** | Save blocks from an explosion with a Totem of Fortification | task | — | `totem_of_fortification` | Totems & Artifacts |
| **Pied Piper** | Lead livestock with a Totem of Herding | task | — | `totem_of_herding` | Totems & Artifacts |
| **Half the Story** | Find a Weathered Ruined Gate | task | — | `mossy_stone_bricks` | Totems & Artifacts |
| **The Space Before** | Carve all fourteen runes of a Beginning Gate and step into The Beginning | goal | — | `chisel` | Half the Story |
| **Across the Void** | Double back to the Nether or the End, carve its fourteen-rune gate, and link it to The Beginning | goal | — | `gilded_blackstone` | The Space Before |
| **And So It Begins** | Link every dimension, set every Totem Statue on its plinth, and crown the Heart Altar with the Totem of the Beginning | challenge | 200 | `totem_of_unending` | Across the Void |
| **The Far Shore** | Be pulled back to The Beginning by a Totem of Unending instead of dying | challenge | — | `totem_of_unending` | And So It Begins |
| **Mirror Match** | Defeat an Echo (event `echo_slain`, any Echo but the Finality Echo, which earns Face Yourself instead) | task | — | `echo_sword` | And So It Begins |
| **Face Yourself** | Defeat the Finality Echo that waits beside the Totem of Unending | goal | — | `echo_upgrade_smithing_template` | And So It Begins |
| **Laid to Rest** | Break every white banner in a haunted camp to clear it for good *(cross-mod: Reworked Mobs)* | goal | — | `white_banner` | And So It Begins |
| **Cool Kids** | Get a full set of Echo Armor. Now you're one of them | challenge | 100 | `echo_chestplate` | Face Yourself |

<details><summary>Triggers (Totems & Artifacts — 32 total: 13 V, 19 C; 4 cross-mod)</summary>

- `root`: **V** `inventory_changed`, any of the Grave Talisman and the eleven totems
- `grave_talisman`: **V** `inventory_changed` `grave_talisman` (its glow is worked out on the client only, so the server can't see it light up)
- `statue`: **V** `placed_block`, block `totem_statue` (`TotemStatueBlock.placeFrom` fires vanilla's placed-block trigger)
- `undying_idol`: **V** `placed_block`, block `totem_statue` and tool `minecraft:totem_of_undying`
- `relic_shred`: **V** `inventory_changed` `relic_map_shred`
- `relic_map`: **V** `inventory_changed` `filled_map` carrying the `bubbas_totems_artifacts:relic_shred` component (item predicate `predicates`, any value)
- `relic_vault`: **V** `location` with player condition `bubbas_totems_artifacts:in_relic_vault` (in any relic vault's room, crypt vaults included; `specs/totems-artifacts/relics.md`)
- `grand_vault`: **V** `player_generates_container_loot` `bubbas_totems_artifacts:chests/relic_vault_grand`
- `crypt_vault` *(cross-mod: Reworked Mobs)*: **V** `player_generates_container_loot` `bubbas_totems_artifacts:chests/relic_vault_crypt`
- `all_totems`: **V** `inventory_changed` (one criterion per totem, all 12 required: the 11 player-filled sanctuary plinth totems including `minecraft:totem_of_undying` plus `totem_of_the_beginning`; excludes `totem_of_unending` and `totem_of_sifting`)
- `weathered_gate`: **V** `location` in structure `bubbas_totems_artifacts:weathered_gate`
- `echo_slain`: **V** `player_killed_entity` `bubbas_totems_artifacts:echo`
- `cool_kids`: **V** `inventory_changed` (`echo_helmet`, `echo_chestplate`, `echo_leggings`, `echo_boots`, all 4 required)
- `keeping`: **C** `keeping_saved` (`Keeping`, on the kept respawn)
- `seeking`: **C** `seeking_found` (`TotemOfSeekingItem.update`, on arrival)
- `seeking_map`: **C** `seeking_map_started` (`SeekingMap.insert`, when a map is slipped into a Seeking statue)
- `end_teleport`: **C** `end_teleport` (`TotemOfTheEndItem.use`)
- `end_water`: **C** `end_water` (`EndWater.inWater`, when the water damage lands)
- `north_wind`: **C** `north_wind_gust` (`NorthWind.boost`: a used totem, or a beacon or statue area)
- `clear_skies`: **C** `clear_skies_used` (`TotemOfClearSkiesItem.use`)
- `beginning` *(cross-mod: Reworked Mobs)*: **C** `beginning_ripple` (`TotemOfTheBeginningItem.use`, when the pulse starts)
- `warding_beacon` *(cross-mod: Reworked Beacons)*: **C** `beacon_warding` (`WardingBeaconPayload.apply`: every player in the beacon's area on its pulse)
- `gathering_ring`: **C** `gathering_ring_active` (`GatheringRing.collect`: every player in the ring's area when it catches an item; beacon or statue, so no Reworked Beacons needed)
- `growth_plant`: **C** `growth_planted` (`Growth.plant`: players near when a dropped seed is auto-planted)
- `fortification_save`: **C** `fortification_saved` (`Fortification.protect`: players within 24 blocks when an explosion's blocks are saved)
- `herding_lead`: **C** `herding_led` (`TemptGoalMixin` for goal-driven livestock, `TemptingSensorMixin` for brain-driven ones such as goats, camels and armadillos: when livestock follow a player holding a Totem of Herding)
- `enter_the_beginning`: **C** `enter_the_beginning` (`BeginningPortalBlock.enterBeginning`, when stepping into The Beginning)
- `link_another_dimension`: **C** `link_another_dimension` (`BeginningPortalBlock.enterBeginning`, when stepping through a non-Overworld Beginning Gate)
- `the_beginning_finality`: **C** `the_beginning_finality` (`BeginningSanctuary.awardFinalityIfReached`: every online player when the Heart Altar is crowned after all 11 other statues and all available dimension gates; afterwards any player on joining or entering The Beginning)
- `unending_saved`: **C** `unending_saved` (`TotemOfUnendingItem.trySaveFromDeath`, when rescued from fatal damage into The Beginning)
- `finality_echo`: **C** `finality_echo_slain` (`EchoEntity.die`, when a player kills the Finality Echo)
- `haunted_camp_cleared` *(cross-mod: Reworked Mobs)*: **C** `haunted_camp_cleared` (`HauntedCamps.onCleared`, when a haunted camp's last white banner comes down; players within 8 blocks of its box)

</details>
