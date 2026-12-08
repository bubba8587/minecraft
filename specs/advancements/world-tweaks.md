<!-- dte:A3,B17 -->
# Advancements: World Tweaks

Part of [Advancements](../advancements.md): design principles, tab layout and counts are there.

## World Tweaks (`bubbas_world_tweaks`), own tab

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **World Tweaks** | Lava that erupts, golems that work, ropes to swing on, fortresses under the sea | task | — | `magma_block` | *(root)* |
| **Hot Air** | Get lifted by an erupting lava geyser | task | — | `lava_bucket` | World Tweaks |
| **Riding the Thermals** | Ride a geyser's updraft from the lava past the top of its column | goal | — | `feather` | Hot Air |
| **Bamboo Balloon** | Ride a geyser while wearing a Glider *(cross-mod: Extra Recipes)* | task | — | `bubbas_extra_recipes:glider` | Hot Air |
| **Floor Plan** | Make deepslate, end stone, netherrack, blackstone, soul soil or crying obsidian with a lava generator | task | — | `cobbled_deepslate` | World Tweaks |
| **Sunken Stronghold** | Enter a Deep-Sea Fortress | goal | — | `prismarine_bricks` | World Tweaks |
| **Heart of the Courtyard** | Feel a conduit's power inside a Deep-Sea Fortress | goal | — | `conduit` | Sunken Stronghold |
| **Blood Price** | Let a Parasitic item mend itself from your health | task | — | `enchanted_book` | World Tweaks |
| **Bled Dry** | Die to your own Parasitic gear | task, hidden | — | `skeleton_skull` | Blood Price |
| **Play It Again** | Record a note block tune onto an Amethyst Golem | task | — | `amethyst_shard` | World Tweaks |
| **In Harmony** | Tune an Amethyst Golem's song with an amethyst shard | task | — | `note_block` | Play It Again |
| **Keep the Home Fires Burning** | Watch a Stoker Golem load a furnace | task | — | `chiseled_polished_blackstone` | World Tweaks |
| **Roll Out the Barrel** | Watch a Scuttler Golem deliver a barrel between two sculk pads | goal | — | `barrel` | World Tweaks |
| **Hot Catch** | Catch a lava fish | task | — | `bubbas_world_tweaks:magma_cod` | World Tweaks |
| **Bad to the Bone** | Catch a Bonefish from Soulfire Lava | task | — | `bubbas_world_tweaks:bonefish` | Hot Catch |
| **You Can't Eat That** | Eat a Bonefish anyway | task, hidden | — | `bubbas_world_tweaks:bonefish` | Bad to the Bone |
| **What Goes Up** | Get impaled by your own Trident | task, hidden | — | `trident` | vanilla's A Throwaway Joke (Adventure tab) |
| **Lifeline** | Place a carved pumpkin on a Lodestone to build a Tether Golem | task | — | `lodestone` | World Tweaks |
| **Connecting Flight** | Lead a Tether Golem to a second Lodestone and sneak-use it there to link the two | task | — | `recovery_compass` | Lifeline |
| **Cable Car** | Leash yourself to a Tether Golem and let it carry you to a Lodestone | task | — | `lead` | Lifeline |
| **Glow Up** | Use Glowstone Dust on an Allay while sneaking to turn it into a Glimmer | task | — | `glowstone_dust` | World Tweaks |
| **Leave a Light On** | Stand still somewhere dark until your Glimmer settles and lights it up | goal | — | `glowstone` | Glow Up |
| **Learning the Ropes** | Weave Rope from Wool, or a Swinging Vine from Vines, at a Loom | task | — | `bubbas_world_tweaks:rope` | World Tweaks |
| **Swing Time** | Grab a hanging Rope or Swinging Vine and swing on it | task | — | `lead` | Learning the Ropes |
| **Strung Along** | Tie a Rope between two Tripwire Hooks, or a Swinging Vine between leaves | task | — | `tripwire_hook` | Learning the Ropes |
| **Welcome to the Jungle** | Swing on a Swinging Vine found growing in the wild | task | — | `jungle_leaves` | Swing Time |
| **Fish Fry** | Catch every kind of lava fish | goal | — | `bubbas_world_tweaks:ember_salmon` | Bad to the Bone |
| **Ghosted** | Eat a Ghost Puffer | task, hidden | — | `bubbas_world_tweaks:ghost_puffer` | Hot Catch |
| **Wrong Bait** | Burn a fishing line in lava without Fire Fishing | task, hidden | — | `fishing_rod` | World Tweaks |
| **Wrong Flame** | Burn a fishing line in Soulfire Lava without Soulguard *(cross-mod: Reworked Mobs)* | task, hidden | — | `soul_lantern` | Hot Catch |

<details><summary>Triggers (World Tweaks; 2 cross-mod)</summary>

- `root`: **V** `tick` (keeps the tab visible like vanilla's *Adventure*); background `minecraft:block/basalt_side`
- `hot_air`: **C** `geyser_lift` (any tick a geyser lifts the player, `lava/GeyserRides`)
- `thermals`: **C** `geyser_climb`: 15 blocks (`GEYSER_CLIMB_ADVANCEMENT`) above where the ride started, reset on touching ground or liquid. A column is 14 blocks (`GEYSER_HEIGHT`) and a rider coasts about 5 more, so the drafted 30 couldn't be reached
- `bamboo_balloon` *(cross-mod: Extra Recipes)*: **C** `geyser_glider_lift` (lifted with `bubbas_extra_recipes:glider` in the chest slot)
- `floor_plan`: **C** `custom_stone_generated` (players within 16 blocks, `ADVANCEMENT_WITNESS_RADIUS`, when a generator makes a block other than vanilla's, crying obsidian from lava meeting Soulfire Lava, or soul sand or soil from Soulfire Lava meeting blue ice)
- `deepsea_fortress`: **V** `location` in structure `bubbas_world_tweaks:deepsea_fortress`
- `courtyard_conduit`: **V** `effects_changed` with Conduit Power while inside `bubbas_world_tweaks:deepsea_fortress`
- `blood_price`: **C** `parasitic_mend` (a bite that mends)
- `bled_dry`: **C** `parasitic_death` (a bite that kills)
- `amethyst_record`: **C** `amethyst_recorded` (players within 16 blocks when a take with notes is kept)
- `amethyst_tune`: **C** `amethyst_tuned` (the player who steps a recorded song with a shard)
- `stoker_load`: **C** `stoker_loaded` (players within 16 blocks when a Stoker Golem puts fuel or input in a furnace)
- `scuttler_deliver`: **C** `scuttler_delivered` (players within 16 blocks of the drop-off when a Scuttler sets the barrel down there)
- `hot_catch`: **V** `fishing_rod_hooked`, item in `#bubbas_world_tweaks:lava_fishes`. Needs Fire Fishing or Soulguard on the rod, so it marks having found one (`specs/world-tweaks/lava-fishing.md`)
- `bonefish`: **V** `fishing_rod_hooked`, item `bubbas_world_tweaks:bonefish`
- `cant_eat_that`: **V** `consume_item`, item `bubbas_world_tweaks:bonefish` (hidden: it feeds nothing and hurts)
- `own_trident`: **C** `own_trident` (a player takes damage from a thrown trident they own, `advancement/OwnTrident` on Fabric's `AFTER_DAMAGE`; vanilla's damage predicate cannot say "thrown by the player it hit", only "by a player"). In vanilla's Adventure tab under A Throwaway Joke.
- `tether_golem`: **V** `summoned_entity`, type `bubbas_world_tweaks:tether_golem` (the build already fires vanilla's trigger for players within 5 blocks).
- `tether_link`: **C** `tether_linked` (the player whose sneak + right-click adds or re-records a Lodestone, once the golem knows two).
- `tether_ride`: **C** `tether_carried` (each player on its lead when a trip ends at its Lodestone).
- `glimmer`: **C** `glimmer_made` (the player who turns the Allay). `glimmer_light`: **C** `glimmer_lit` (its owner, when its light reaches the third step, settled or told to stay).
- `rope_weave`: **V** `inventory_changed`, Rope or Swinging Vine (the Loom is the hidden part; picking one up counts too, as with vanilla's item advancements). `rope_swing`: **C** `rope_swung` (hanging on a taut rope or vine while moving faster than `ROPE_SWING_ADVANCEMENT_SPEED` 0.15 blocks a tick sideways, for `ROPE_SWING_ADVANCEMENT_TICKS` 15 ticks since taking hold; walking is 0.216, so hanging still or one grab at a run does not count). `vine_swing`: **C** `vine_swung`, the same on a world-generated vine. `rope_span`: **C** `rope_spanned` (the player whose held end is tied to a second anchor, once it is tied).
- `fish_fry`: **V** `fishing_rod_hooked`, six criteria (all), one per lava fish
- `ghosted`: **V** `consume_item`, item `bubbas_world_tweaks:ghost_puffer` (hidden: with Reworked Mobs it phases you through the floor)
- `burned_line`: **C** `lava_line_burned` (a rod without the needed enchantment burns up in lava, `FishingHookLavaMixin`)
- `soul_burned_line` *(cross-mod: Reworked Mobs)*: **C** `soul_line_burned` (a rod without Soulguard burns up in Soulfire Lava, `FishingHookLavaMixin`)

</details>
