<!-- dte:A3,B17 -->
# Advancements: Reworked Mobs

Part of [Advancements](../advancements.md): design principles, tab layout and counts are there.

## Reworked Mobs (`bubbas_reworked_mobs`)

### Tab 1: Restless Dead

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Restless Dead** | The dead sleep across the overworld—walk softly | task | — | `sleeping_skeleton` | *(root)* |
| **Here Lies Nobody** | Enter a crypt yard | task | — | `gravestone` | Restless Dead |
| **Pickpocket** | Take gear from a sleeping undead without waking it | task | — | `iron_sword` | Here Lies Nobody |
| **Clean Sweep** | Strip a sleeper's weapon and all four armor pieces without waking it | challenge | 50 | `golden_helmet` | Pickpocket |
| **Bodysnatcher** | Pick up a sleeping undead with Silk Touch | task | — | `diamond_pickaxe` | Pickpocket |
| **Rude Awakening** | Defeat a woken undead | task | — | `bone` | Here Lies Nobody |
| **Purged** | Destroy a woken undead in one hit with Smite | goal | — | `soul_torch` | Rude Awakening |
| **Old Money** | Open a chest inside a noble crypt | goal | — | `gold_ingot` | Here Lies Nobody |
| **Unhappy Campers** | Discover a monster camp | task | — | `skeleton_skull` | Restless Dead |
| **Cut Off the Head** | Defeat a camp's leader | task | — | `iron_axe` | Unhappy Campers |
| **Strike the Colors** | Break a camp's last banner to clear it permanently | goal | — | `black_banner` | Unhappy Campers |
| **Raise the Colors** | Place a matching banner back inside a cleared camp to re-arm it | task | — | `white_banner` | Strike the Colors |
| **Peacekeeping** | Quiet an armed camp by lighting a fire inside it | task | — | `campfire` | Unhappy Campers |
| **Hogwash** | Defeat a Boss Piglin on its Nether outpost | challenge | 100 | `gilded_blackstone` | Cut Off the Head |
| **Out of His Element** | Witness a Boss Piglin zombify outside the Nether | task, hidden | — | `rotten_flesh` | Hogwash |
| **Some Assembly Required** | Find an Ancient Fabricator beside an ancient city | task | — | `sculk_catalyst` | Restless Dead |
| **Express Elevator** | Ride a Fabricator's teleporter to the surface | task | — | `end_rod` | Some Assembly Required |
| **Factory Reset** | Break the hidden spawner to shut down a Fabricator | goal | — | `spawner` | Some Assembly Required |
| **Hostile Takeover** | Loot the Warden's office | challenge | 100 | `echo_shard` | Factory Reset |
| **Quality Control** | Find where the Fabricator's rejects end up | task, hidden | — | `cobweb` | Some Assembly Required |
| **Change of Heart** | Claim a Fabricator Heart *(cross-mod: Reworked Beacons)* | goal | — | `echo_shard` | Some Assembly Required |
| **Under New Management** | Power your own beacon with a Fabricator Heart *(cross-mod: Reworked Beacons)* | task, hidden | — | `beacon` | Change of Heart |
| **Chain of Command** | Defeat a Wither Captain in a Nether fortress | challenge | 100 | `captains_helm` | Restless Dead |
| **Look at Me, I'm the Captain Now** | Wear a Captain's Helm | task | — | `captains_helm` | Chain of Command |
| **Piece by Piece** | Craft a Nether Star from four Nether Star Shards | goal | — | `nether_star_shard` | Chain of Command |
| **Blue Flame** | Walk through soul fire wearing Soulguard | goal | — | `soul_blaze_rod` | Chain of Command |
| **Walk Through Walls** | Phase through solid blocks using an Eye of the Soul | goal | — | `eye_of_the_soul` | Blue Flame |
| **Soul Searching** | Fish a Soulguard, Soulflame or Soulfire Aspect book out of Soulfire Lava *(cross-mod: World Tweaks)* | goal | — | `enchanted_book` | Blue Flame |

<details><summary>Triggers (Restless Dead — 27 total: 15 V, 12 C; 3 cross-mod)</summary>

Source: `mods/bubbas_reworked_mobs/advancements.json` (`python3 tools/advancements.py bubbas_reworked_mobs`); C is the `bubbas_reworked_mobs:event` trigger.

- `dead/root`: **V** `tick` (on join)
- `dead/crypt_yard`: **V** `location` in structure `bubbas_reworked_mobs:crypt_yard`
- `dead/pickpocket`: **C** `rob_sleeper` (a theft that leaves no wake pending; resting sleepers don't count)
- `dead/clean_sweep`: **C** `rob_sleeper_all` (the sleeper remembers which slots were robbed without waking it; awarded when the weapon and all four armor slots have been; resting sleepers don't count)
- `dead/bodysnatcher`: **V** `inventory_changed`, any of the five sleeper items (no `sleepers` item tag exists)
- `dead/rude_awakening`: **V** `player_killed_entity` `#bubbas_reworked_mobs:woken_undead`
- `dead/purged`: **V** (was C) `player_killed_entity` `#bubbas_reworked_mobs:woken_undead` with `killing_blow` damage type `bubbas_reworked_mobs:purged` (Smite's outright kill)
- `dead/old_money`: **V** `player_generates_container_loot` `bubbas_reworked_mobs:chests/crypt_noble`
- `dead/camp`: **V** `location` in structure `bubbas_reworked_mobs:monster_camp`
- `dead/camp_leader`: **V** `player_killed_entity` with tag `bubbas_reworked_mobs.camp.leader`
- `dead/clear_camp`: **C** `camp_cleared` (a camp's or pillager outpost's banners stop standing; players within 8 blocks of its box)
- `dead/rearm_camp`: **C** `camp_rearmed` (a matching banner placed back inside a cleared camp or pillager outpost; players within 8 blocks of its box)
- `dead/quiet_camp`: **C** `camp_quieted` (a lit campfire first seen in an armed camp; players within 8 blocks of its box)
- `dead/boss_piglin`: **V** `player_killed_entity` `bubbas_reworked_mobs:boss_piglin`
- `dead/zombified_boss`: **C** `boss_piglin_zombified` (players within 32 blocks when the conversion fires)
- `dead/fabricator`: **V** (was C) `location` in structure `bubbas_reworked_mobs:ancient_fabricator`
- `dead/teleporter`: **C** `fabricator_teleport` (a player the pad sends up)
- `dead/factory_reset`: **C** `fabricator_stopped` (players within 16 blocks of the hidden spawner when it's found broken)
- `dead/hostile_takeover`: **C** (was V) `fabricator_office_looted`: a player unpacks `chests/fabricator_office` (seen through Fabric's loot drops event).
- `dead/quality_control`: **V** `player_generates_container_loot` `bubbas_reworked_mobs:chests/fabricator_rejects`
- `dead/change_of_heart` *(cross-mod: Reworked Beacons)*: **V** `inventory_changed` any item with `minecraft:custom_data` `{"bubbas_reworked_mobs:fabricator_heart":1b}` (the floor beacon's gem or fallback echo shard)
- `dead/new_management` *(cross-mod: Reworked Beacons)*: **C** `beacon_payload_heart` (players in range of a heart beacon's pulse, unless it's one of a Fabricator's own two beacons)
- `dead/wither_captain`: **V** `player_killed_entity` `bubbas_reworked_mobs:wither_captain`
- `dead/nether_star_shards`: **V** `recipe_crafted` `bubbas_reworked_mobs:nether_star_from_shards`
- `dead/blue_flame`: **C** `soulguard_blocked` (a player with Soulguard touches soul fire or a lit soul campfire). Was "Swim in Soulfire Lava": that lava is World Tweaks', which checks Soulguard itself and never reaches this mod, so the advancement uses the soul fire every world has.
- `dead/phase`: **C** `phasing_passed_block` (a Phasing player moves a footstep's stride inside a block it passes through)
- `dead/soul_searching` *(cross-mod: World Tweaks)*: **V** `fishing_rod_hooked`, three criteria (any one), each an `enchanted_book` with that enchantment in `stored_enchantments`. Soul books only come out of Soulfire Lava by fishing, and Nether chests aren't fishing.

</details>

### Tab 2: Wild Things

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Wild Things** | Something is watching from the treeline | task | — | `creeper_head` | *(root)* |
| **Peekaboo** | Catch a creeper ducking behind cover when you look at it | task | — | `moss_block` | Wild Things |
| **Deep Breaths** | Defuse a hissing creeper by crouching | goal | — | `leather_boots` | Peekaboo |
| **Red Light, Green Light** | Catch a creeper building its own cover pillar | task, hidden | — | `dirt` | Peekaboo |
| **Ankle Biter** | Get dragged toward deep water by a drowned | task | — | `seagrass` | Wild Things |
| **Not Today, Davy Jones** | Break free from a drowned's grip | task | — | `iron_axe` | Ankle Biter |
| **Undertow** | Break free while three drowned are holding on | challenge | 100 | `trident` | Not Today, Davy Jones |
| **Reeds Have Eyes** | Spring the ambush of a bogged lurking in hiding | task | — | `sugar_cane` | Wild Things |
| **Drop In Anytime** | Get snatched by a spider dropping from a cave nest | task | — | `string` | Wild Things |
| **That's a Wrap** | Cut yourself—or someone else—out of a silk cocoon | task | — | `shears` | Drop In Anytime |
| **Walk Into My Parlour** | Step into a giant spider's lair | task | — | `cobweb` | Wild Things |
| **Itsy Bitsy** | Defeat a giant spider | goal | — | `spider_eye` | Walk Into My Parlour |
| **Spring Cleaning** | Tear down every web in a giant spider's lair | goal | — | `shears` | Itsy Bitsy |
| **Purple Patch** | Find a finished enderman cairn | task | — | `purpur_pillar` | Wild Things |
| **No Refunds** | Trade an item at a cairn's trade pad | task | — | `ender_pearl` | Purple Patch |
| **Dirt Cheap** | Receive dirt back from a cairn trade | task, hidden | — | `dirt` | No Refunds |
| **Ooze There?** | Find a Slime Geode | task | — | `budding_slime` | Wild Things |
| **The Bigger They Are** | Defeat a Largest Slime | goal | — | `slime_block` | Ooze There? |
| **Open for Business** | Trade with a Wandering Trader or one of its fellow wanderers (Bubba's Wander) at a trader post | task | — | `emerald` | Wild Things |

<details><summary>Triggers (Wild Things — 19 total: 7 V, 12 C)</summary>

- `wild/root`: **V** `tick`
- `wild/peekaboo`: **C** `creeper_hid` (the player's look lands on a watching creeper at its peek spot, which slides to its hidden side)
- `wild/deep_breaths`: **C** `creeper_defused` (the hiss calms because whoever lit it sneaks)
- `wild/red_light`: **C** `creeper_froze` (a pillar-building creeper is caught looked at)
- `wild/ankle_biter`: **V** `started_riding` vehicle `minecraft:drowned`
- `wild/break_grip`: **C** `grip_broken` (the meter runs out or Riptide frees them: `DrownedMind.brokenFree`)
- `wild/undertow`: **C** `grip_broken_three` (the dragger and both helpers holding when the grip breaks, by the meter or Riptide)
- `wild/bogged_ambush`: **C** `bogged_ambush` (a bogged in LURK ambushes this player; awarded at the ambush, so the description says "spring", not "survive")
- `wild/drop_in`: **V** `started_riding` vehicle `bubbas_reworked_mobs:nest_spider`
- `wild/cocoon`: **C** `cocoon_cut` (the player whose hit or shears frees a `silk_cocoon`)
- `wild/spider_lair`: **V** `location` in structure `bubbas_reworked_mobs:spider_lair`
- `wild/giant_spider`: **V** `player_killed_entity` `bubbas_reworked_mobs:giant_spider`
- `wild/clear_lair`: **C** `lair_cleared` (the lair's last web comes down: players within 8 blocks of the lair, `SpiderLairs.cleared`)
- `wild/cairn`: **C** `cairn_found` (players within 24 blocks of a cairn found complete by the glow check)
- `wild/cairn_trade`: **C** `cairn_trade` (the item is taken; players within 64 blocks, since the pad trades only with nobody within 16)
- `wild/dirt_cheap`: **C** `cairn_trade_dirt` (the answer is dirt; same players)
- `wild/slime_geode`: **C** `slime_geode_found` (a player within 24 blocks who can see a Budding Slime, on its random tick: `SlimeGeodes.awardFinders`)
- `wild/largest_slime`: **V** `player_killed_entity` `minecraft:slime` of size 8 or more (`type_specific/cube_mob`)
- `wild/trader_post`: **V** `villager_trade` with a `wandering_trader`, player `location` inside `bubbas_reworked_mobs:trader_post`

</details>

## Events for the Field Guide

Fired on the same `bubbas_reworked_mobs:event` trigger with no advancement of ours; Bubba's Field Guide's criteria-only advancements listen for them ([the Field Guide spec](../field-guide-mod.md#unlocks)):
- `sleeper_stirred`: a sleeper's warning groan (`SleeperListener.stir`), to players within `UndeadTuning.STIR_WITNESS_RADIUS` (16, the groan's reach).
- `sleeper_woken`: a sleeper breaks out (`SleeperWaking.wake`), same radius.
- `boss_piglin_fled`: the Boss Piglin turns to flee for any reason (`BossPiglin.entered`), to players within `BossPiglinTuning.FLED_WITNESS_RADIUS` (32).
- `spider_nest_drop`: a nest sleeper lets go of the ceiling to drop on a player (`NestSpider.drop`: its nest felt them below, or they hit it), to that player.
- `wither_captain_seen`: a player in the Wither Captain's boss bar range (`CaptainTuning.BOSS_BAR_RANGE` 32, checked every 10 ticks with the bar) with a clear line to it (vanilla `LivingEntity.hasLineOfSight`, block colliders, from their eyes to its eyes).
- Tested in `BookEventGameTest` (milestone): each event grants a criteria-only advancement listening for it (the test mod's `event/*`, the Field Guide's shape) to the players it should reach and not past its radius.
