<!-- dte:A3,B17 -->
# Advancements (spec proposal)

**Status: draft for owner review. Nothing here is built yet.** Every advancement uses a feature already built in `develop` as of `2026-12-04`. No new mechanics.

## Design principles

- **Silent tutorial first, trophy second.** Because these mods stay vanilla-first with minimal HUD clutter, advancements do the job of hinting at hidden systems—robbing sleepers, crouching to defuse creepers, whole-song tuning on Amethyst Golems, inverted gems, floor-chosen stone generators, upside-down beacons, and Soulguard.
- **Vanilla tone.** Short, dry, concrete descriptions (no hype copy, no exclamation-mark spam). Titles mix straightforward milestones with dry Minecraft-style wordplay.
- **Real progression, no checklist bloat.** Every advancement marks a distinct moment or mechanic rather than grinding minor variations.
- **Frames & XP (vanilla convention):**
  - **Task** (square): discovery or first use, 0 XP.
  - **Goal** (rounded): mastery of a subsystem, 0 XP.
  - **Challenge** (spiky purple + fanfare): genuine late-game feat, 50–100 XP (matching vanilla's *"Monsters Hunted"* / *"How Did We Get Here?"*).
  - **Hidden**: stays out of the tree until earned, reserved for surprises, dark humor, and secret mechanics.
- **Triggers:**
  - **V** = vanilla `CriteriaTriggers` (data-only JSON, zero Java code).
  - **C** = one shared custom trigger per mod (`<modid>:event` with a string event key, e.g. `rob_sleeper`), fired at an existing hook.
- **Standalone safe.** Each mod ships only its own advancements. Cross-mod advancements live in the dependent mod behind Fabric's `fabric:all_mods_loaded` resource condition so players never see unearnable entries.
- **Icons:** Every advancement reuses an existing item or block icon (no new textures needed).

## Tab layout

| Mod | Tab | Rationale |
|---|---|---|
| **Reworked Mobs** | Two own tabs: **Restless Dead** (undead, crypts, camps, Fabricators, Nether bosses & Soulfire) and **Wild Things** (creepers, drowned, bogged, spiders, endermen, trader posts) | Covers 10+ mob families and structures; splitting into dungeon/combat vs. overworld ecology keeps both trees clean and readable. |
| **Totems & Artifacts** | Own tab (**Totems & Artifacts**) | Self-contained relic hunt, statues, and totem collection. |
| **Infused Gems** | Own tab (**Infused Gems**) | Multi-station crafting ladder (brew → enchant → socket → invert → Nether Star) would crowd vanilla's Nether tab. |
| **World Tweaks** | Own tab (**World Tweaks**) | Covers lava geysers, stone generators, Deep-Sea Fortresses, Parasitic, and three buildable golems—too broad for any single vanilla tab. |
| **Reworked Beacons** | Vanilla **Nether** tab (under *Bring Home the Beacon*) | Natural extension of vanilla's beacon branch. |
| **Reworked Mining** | Vanilla **Story** tab (curve, rare finds, True Unbreaking) + **Nether** tab (quartz gear) | Slots directly onto *Stone Age*, *Isn't It Iron Pick*, *Diamonds!*, and *We Need to Go Deeper*. |
| **Extra Recipes** | Vanilla **Story**, **Adventure**, and **Husbandry** tabs | Small set of recipes; each sits beside the vanilla advancement it complements. |

---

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
| **Strike the Colors** | Break a camp's last banner to clear it permanently | goal | — | `black_banner` | Cut Off the Head |
| **Peacekeeping** | Quiet an armed camp by lighting a fire inside it | task | — | `campfire` | Unhappy Campers |
| **Hogwash** | Defeat a Boss Piglin on its Nether outpost | challenge | 100 | `gilded_blackstone` | Cut Off the Head |
| **Out of His Element** | Witness a Boss Piglin zombify outside the Nether | task, hidden | — | `rotten_flesh` | Hogwash |
| **Some Assembly Required** | Find an Ancient Fabricator beside an ancient city | task | — | `sculk_catalyst` | Restless Dead |
| **Express Elevator** | Ride a Fabricator's teleporter to the surface | task | — | `end_rod` | Some Assembly Required |
| **Factory Reset** | Break the hidden spawner to shut down a Fabricator | goal | — | `spawner` | Some Assembly Required |
| **Hostile Takeover** | Loot the Warden's office | challenge | 100 | `echo_shard` | Factory Reset |
| **Quality Control** | Find where the Fabricator's rejects end up | task, hidden | — | `cobweb` | Some Assembly Required |
| **Change of Heart** | Claim a Fabricator Heart *(Needs Reworked Beacons)* | goal | — | `echo_shard` | Some Assembly Required |
| **Under New Management** | Power your own beacon with a Fabricator Heart *(Needs Reworked Beacons)* | task, hidden | — | `beacon` | Change of Heart |
| **Chain of Command** | Defeat a Wither Captain in a Nether fortress | challenge | 100 | `captains_helm` | Restless Dead |
| **Piece by Piece** | Craft a Nether Star from four Nether Star Shards | goal | — | `nether_star_shard` | Chain of Command |
| **Blue Flame** | Walk through soul fire wearing Soulguard | goal | — | `soul_blaze_rod` | Chain of Command |
| **Walk Through Walls** | Phase through solid blocks using an Eye of the Soul | goal | — | `eye_of_the_soul` | Blue Flame |
| **Soul Searching** | Fish a Soulguard, Soulflame or Soulfire Aspect book out of Soulfire Lava *(Needs World Tweaks)* | goal | — | `enchanted_book` | Blue Flame |

<details><summary>Triggers (Restless Dead — 26 total: 15 V, 11 C; 3 cross-mod)</summary>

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
- `dead/clear_camp`: **C** `camp_cleared` (a camp's banners stop standing; players within 8 blocks of the camp's box)
- `dead/quiet_camp`: **C** `camp_quieted` (a lit campfire first seen in an armed camp; players within 8 blocks of its box)
- `dead/boss_piglin`: **V** `player_killed_entity` `bubbas_reworked_mobs:boss_piglin`
- `dead/zombified_boss`: **C** `boss_piglin_zombified` (players within 32 blocks when the conversion fires)
- `dead/fabricator`: **V** (was C) `location` in structure `bubbas_reworked_mobs:ancient_fabricator`
- `dead/teleporter`: **C** `fabricator_teleport` (a player the pad sends up)
- `dead/factory_reset`: **C** `fabricator_stopped` (players within 16 blocks of the hidden spawner when it's found broken)
- `dead/hostile_takeover`: **C** (was V) `fabricator_office_looted`: a player unpacks `chests/fabricator_office` or `chests/fabricator_office_with_gems` (seen through Fabric's loot drops event). The with-gems table only loads with Infused Gems, so a vanilla criterion naming it would stop the advancement loading without it.
- `dead/quality_control`: **V** `player_generates_container_loot` `bubbas_reworked_mobs:chests/fabricator_rejects`
- `dead/change_of_heart` *(Needs Reworked Beacons)*: **V** `inventory_changed` `echo_shard` with `minecraft:custom_data` `{"bubbas_reworked_mobs:fabricator_heart":1b}`
- `dead/new_management` *(Needs Reworked Beacons)*: **C** `beacon_payload_heart` (players in range of a heart beacon's pulse, unless it's one of a Fabricator's own two beacons)
- `dead/wither_captain`: **V** `player_killed_entity` `bubbas_reworked_mobs:wither_captain`
- `dead/nether_star_shards`: **V** `recipe_crafted` `bubbas_reworked_mobs:nether_star_from_shards`
- `dead/blue_flame`: **C** `soulguard_blocked` (a player with Soulguard touches soul fire or a lit soul campfire). Was "Swim in Soulfire Lava": that lava is World Tweaks', which checks Soulguard itself and never reaches this mod, so the advancement uses the soul fire every world has.
- `dead/phase`: **C** `phasing_passed_block` (a Phasing player moves a footstep's stride inside a block it passes through)
- `dead/soul_searching` *(Needs World Tweaks)*: **V** `fishing_rod_hooked`, three criteria (any one), each an `enchanted_book` with that enchantment in `stored_enchantments`. Soul books only come out of Soulfire Lava by fishing, and Nether chests aren't fishing.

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
| **Itsy Bitsy** | Defeat a giant spider | goal | — | `spider_eye` | Wild Things |
| **Purple Patch** | Find a finished enderman cairn | task | — | `purpur_pillar` | Wild Things |
| **No Refunds** | Trade an item at a cairn's trade pad | task | — | `ender_pearl` | Purple Patch |
| **Dirt Cheap** | Receive dirt back from a cairn trade | task, hidden | — | `dirt` | No Refunds |
| **Open for Business** | Trade with a wandering trader at a trader post | task | — | `emerald` | Wild Things |

<details><summary>Triggers (Wild Things — 15 total: 6 V, 9 C)</summary>

- `wild/root`: **V** `tick`
- `wild/peekaboo`: **C** `creeper_hid` (the player's look lands on a watching creeper at its peek spot, which slides to its hidden side)
- `wild/deep_breaths`: **C** `creeper_defused` (the hiss calms because whoever lit it sneaks)
- `wild/red_light`: **C** `creeper_froze` (a pillar-building creeper is caught looked at)
- `wild/ankle_biter`: **V** `started_riding` vehicle `minecraft:drowned`
- `wild/break_grip`: **C** `grip_broken`
- `wild/undertow`: **C** `grip_broken_three` (the dragger and both helpers holding when the grip breaks)
- `wild/bogged_ambush`: **C** `bogged_ambush` (a bogged in LURK ambushes this player; awarded at the ambush, so the description says "spring", not "survive")
- `wild/drop_in`: **V** `started_riding` vehicle `bubbas_reworked_mobs:nest_spider`
- `wild/cocoon`: **C** `cocoon_cut` (the player whose hit or shears frees a `silk_cocoon`)
- `wild/giant_spider`: **V** `player_killed_entity` `bubbas_reworked_mobs:giant_spider`
- `wild/cairn`: **C** `cairn_found` (players within 24 blocks of a cairn found complete by the glow check)
- `wild/cairn_trade`: **C** `cairn_trade` (the item is taken; players within 64 blocks, since the pad trades only with nobody within 16)
- `wild/dirt_cheap`: **C** `cairn_trade_dirt` (the answer is dirt; same players)
- `wild/trader_post`: **V** `villager_trade` with a `wandering_trader`, player `location` inside `bubbas_reworked_mobs:trader_post`

</details>

---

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
| **Skeletons in the Closet** | Loot the hidden vault behind a noble crypt *(Needs Reworked Mobs)* | goal, hidden | — | `chiseled_stone_bricks` | Dig Here |
| **Totem Pole** | Collect all eleven totems | challenge | 100 | `totem_of_the_end` | Dig Here |
| **Can't Take It With You** | Die carrying a Totem of Keeping and keep everything | goal | — | `totem_of_keeping` | Totems & Artifacts |
| **Seek and Ye Shall Find** | Reach the place a Totem of Seeking points to | task | — | `totem_of_seeking` | Totems & Artifacts |
| **Blink and You'll Miss It** | Teleport with a Totem of the End | task | — | `totem_of_the_end` | Totems & Artifacts |
| **Should Have Read the Tooltip** | Get hurt by water while holding a Totem of the End | task, hidden | — | `water_bucket` | Blink and You'll Miss It |
| **Second Wind** | Catch a gust from a Totem of the North Wind while gliding | task | — | `totem_of_north_wind` | Totems & Artifacts |
| **Rain, Rain, Go Away** | End a storm with a Totem of Clear Skies | task | — | `totem_of_clear_skies` | Totems & Artifacts |
| **Back to Square One** | Use a Totem of the Beginning to turn the ground around you back to how it was *(Needs Reworked Mobs)* | goal | — | `totem_of_the_beginning` | Totems & Artifacts |
| **Gated Community** | Stand in the ward of a beacon holding a Totem of Warding *(Needs Reworked Beacons)* | goal | — | `beacon` | Totems & Artifacts |
| **Orbit** | Watch a Totem of Gathering's ring, in a beacon or a statue, catch dropped items | goal | — | `totem_of_gathering` | Totems & Artifacts |

<details><summary>Triggers (Totems & Artifacts — 19 total: 10 V, 9 C; 3 cross-mod)</summary>

- `root`: **V** `inventory_changed`, any of the Grave Talisman and the eleven totems
- `grave_talisman`: **V** `inventory_changed` `grave_talisman` (its glow is worked out on the client only, so the server can't see it light up)
- `statue`: **V** `placed_block`, block `totem_statue` (`TotemStatueBlock.placeFrom` fires vanilla's placed-block trigger)
- `undying_idol`: **V** `placed_block`, block `totem_statue` and tool `minecraft:totem_of_undying`
- `relic_shred`: **V** `inventory_changed` `relic_map_shred`
- `relic_map`: **V** `inventory_changed` `filled_map` carrying the `bubbas_totems_artifacts:relic_shred` component (item predicate `predicates`, any value)
- `relic_vault`: **V** `location` in structure `bubbas_totems_artifacts:relic_vault`
- `grand_vault`: **V** `player_generates_container_loot` `bubbas_totems_artifacts:chests/relic_vault_grand`
- `crypt_vault` *(Needs Reworked Mobs)*: **V** `player_generates_container_loot` `bubbas_totems_artifacts:chests/relic_vault_crypt`
- `all_totems`: **V** `inventory_changed` (one criterion per totem, all 11 required)
- `keeping`: **C** `keeping_saved` (`Keeping`, on the kept respawn)
- `seeking`: **C** `seeking_found` (`TotemOfSeekingItem.update`, on arrival)
- `end_teleport`: **C** `end_teleport` (`TotemOfTheEndItem.use`)
- `end_water`: **C** `end_water` (`EndWater.inWater`, when the water damage lands)
- `north_wind`: **C** `north_wind_gust` (`NorthWind.boost`: a used totem, or a beacon or statue area)
- `clear_skies`: **C** `clear_skies_used` (`TotemOfClearSkiesItem.use`)
- `beginning` *(Needs Reworked Mobs)*: **C** `beginning_ripple` (`TotemOfTheBeginningItem.use`, when the pulse starts)
- `warding_beacon` *(Needs Reworked Beacons)*: **C** `beacon_warding` (`WardingBeaconPayload.apply`: every player in the beacon's area on its pulse)
- `gathering_ring`: **C** `gathering_ring_active` (`GatheringRing.collect`: every player in the ring's area when it catches an item; beacon or statue, so no Reworked Beacons needed)

</details>

---

## Infused Gems (`bubbas_infused_gems`), own tab

Built: source `mods/bubbas_infused_gems/advancements.json` (`python3 tools/advancements.py`), custom moments on `bubbas_infused_gems:event` (`advancement/EventTrigger`, `advancement/GemAdvancements`). Background: amethyst block.

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Infused Gems** | Get an Infused Gem, brewed from a potion and a base gem | task | — | `infused_gem` | *(root)* |
| **Cut Above the Rest** | Enchant an Infused Gem into a finished Gem | task | — | `gem` | Infused Gems |
| **Set in Stone** | Socket a Gem into armor or a weapon at a smithing table | task | — | `smithing_table` | Cut Above the Rest |
| **Bedazzled** | Wear a piece of armor with all three sockets filled | goal | — | `diamond_chestplate` | Set in Stone |
| **Crown Jewels** | Wear twelve gems at once: every socket of a full set of armor | challenge | 100 | `netherite_chestplate` | Bedazzled |
| **Second Thoughts** | Get your gems back from gear at a grindstone | task | — | `grindstone` | Set in Stone |
| **Silver Lining** | Turn a gem's drawback into its main effect at a brewing stand | task | — | `fermented_spider_eye` | Cut Above the Rest |
| **All Downside** | Enchant a gem that rolls only a drawback | task, hidden | — | `poisonous_potato` | Cut Above the Rest |
| **Star Power** | Brew an Infused Gem with a Nether Star | goal | — | `nether_star` | Infused Gems |
| **Flawless** | Enchant a perfect 100% gem with no drawback | challenge | 100 | `gem` | Star Power |
| **Off the Menu** | Get a gem no brewing stand can make: Haste, Luck, Health Boost, Hero of the Village, Mining Fatigue or Resistance | goal | — | `emerald` | Infused Gems |
| **Now You See Me** | Wear a perfect Invisibility set, so even your armor disappears | challenge, hidden | 100 | `glass_bottle` | Crown Jewels |
| **Share the Wealth** | Stand in the light of a beacon holding a Gem *(Needs Reworked Beacons)* | goal | — | `beacon` | Set in Stone |

<details><summary>Triggers (Infused Gems — 13 total: 3 V, 10 C; 1 cross-mod)</summary>

- `root`: **V** `inventory_changed` `infused_gem` (brewed or found)
- `enchant`: **V** `enchanted_item`, item `gem` (`EnchantmentMenuMixin` fires vanilla's trigger with the finished gem)
- `socket`: **V** `recipe_crafted`, recipe `bubbas_infused_gems:socket` (vanilla's smithing table fires it for special recipes too)
- `full_piece`: **C** `armor_full_sockets` (`WornEffects.refresh`: a worn armor piece with every socket filled; crafting one alone doesn't count)
- `crown_jewels`: **C** `gems_worn_12` (`WornEffects.refresh`: all four worn pieces full)
- `grind`: **C** `gems_ground` (`GrindstoneResultSlotMixin`, when taking the result gives gems back)
- `invert`: **C** `gem_inverted` (`BrewingStandAdvancementMixin` on vanilla's `doBrew`: an inversion brew, to players within 16 blocks of the stand, `GemAdvancements.BREWING_WITNESS_RADIUS`; the stand has no owner)
- `all_downside`: **C** `gem_drawback_only` (`EnchantmentMenuMixin`: the rolled gem has no main)
- `star_power`: **C** `gem_brewed_nether_star` (`BrewingStandAdvancementMixin`: an Infused Gem brewed with a Nether Star reagent, players within 16 blocks)
- `flawless`: **C** `gem_enchanted_perfect` (`EnchantmentMenuMixin`: main strength 1.0 and no drawback; only Base Power VI reaches it)
- `found_only`: **C** `gem_found_only` (gem and Infused Gem `inventoryTick`: an effect whose balance `source` is `found`)
- `hidden_armor`: **C** `hidden_armor_active` (`WornEffects.refresh`, while `HiddenArmor.active`)
- `beacon_gem` *(Needs Reworked Beacons)*: **C** `beacon_gem` (`GemBeaconPayload.apply`: each player the pulse reaches)

</details>

---

## World Tweaks (`bubbas_world_tweaks`), own tab

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **World Tweaks** | Lava that erupts, golems that work, fortresses under the sea | task | — | `magma_block` | *(root)* |
| **Hot Air** | Get lifted by an erupting lava geyser | task | — | `lava_bucket` | World Tweaks |
| **Riding the Thermals** | Ride a geyser's updraft from the lava past the top of its column | goal | — | `feather` | Hot Air |
| **Bamboo Balloon** | Ride a geyser while wearing a Glider *(Needs Extra Recipes)* | task | — | `bubbas_extra_recipes:glider` | Hot Air |
| **Floor Plan** | Make deepslate, end stone, netherrack, blackstone or crying obsidian with a lava generator | task | — | `cobbled_deepslate` | World Tweaks |
| **Sunken Stronghold** | Enter a Deep-Sea Fortress | goal | — | `prismarine_bricks` | World Tweaks |
| **Heart of the Courtyard** | Feel a conduit's power inside a Deep-Sea Fortress | goal | — | `conduit` | Sunken Stronghold |
| **Blood Price** | Let a Parasitic item mend itself from your health | task | — | `enchanted_book` | World Tweaks |
| **Bled Dry** | Die to your own Parasitic gear | task, hidden | — | `skeleton_skull` | Blood Price |
| **Play It Again** | Record a note block tune onto an Amethyst Golem | task | — | `amethyst_shard` | World Tweaks |
| **In Harmony** | Tune an Amethyst Golem's song with an amethyst shard | task | — | `note_block` | Play It Again |
| **Keep the Home Fires Burning** | Watch a Stoker Golem load a furnace | task | — | `chiseled_polished_blackstone` | World Tweaks |
| **Underground Railroad** | Watch a Scuttler Golem deliver a barrel between two sculk pads | goal | — | `barrel` | World Tweaks |
| **Hot Catch** | Catch a lava fish | task | — | `bubbas_world_tweaks:magma_cod` | World Tweaks |
| **Bad to the Bone** | Catch a Bonefish from Soulfire Lava | task | — | `bubbas_world_tweaks:bonefish` | Hot Catch |
| **Fish Fry** | Catch every kind of lava fish | goal | — | `bubbas_world_tweaks:ember_salmon` | Bad to the Bone |
| **Ghosted** | Eat a Ghost Puffer | task, hidden | — | `bubbas_world_tweaks:ghost_puffer` | Hot Catch |

<details><summary>Triggers (World Tweaks — 17 total: 7 V, 10 C; 1 cross-mod)</summary>

- `root`: **V** `tick` (keeps the tab visible like vanilla's *Adventure*); background `minecraft:block/basalt_side`
- `hot_air`: **C** `geyser_lift` (any tick a geyser lifts the player, `lava/GeyserRides`)
- `thermals`: **C** `geyser_climb`: 15 blocks (`GEYSER_CLIMB_ADVANCEMENT`) above where the ride started, reset on touching ground or liquid. A column is 14 blocks (`GEYSER_HEIGHT`) and a rider coasts about 5 more, so the drafted 30 couldn't be reached
- `bamboo_balloon` *(Needs Extra Recipes)*: **C** `geyser_glider_lift` (lifted with `bubbas_extra_recipes:glider` in the chest slot)
- `floor_plan`: **C** `custom_stone_generated` (players within 16 blocks, `ADVANCEMENT_WITNESS_RADIUS`, when a generator makes a block other than vanilla's, or crying obsidian from lava meeting Soulfire Lava)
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
- `fish_fry`: **V** `fishing_rod_hooked`, six criteria (all), one per lava fish
- `ghosted`: **V** `consume_item`, item `bubbas_world_tweaks:ghost_puffer` (hidden: with Reworked Mobs it phases you through the floor)

</details>

---

## Reworked Beacons (`bubbas_reworked_beacons`), Nether tab

| Title | Description | Frame | XP | Icon | Parent |
|---|---|---|---|---|---|
| **Slot Machine** | Power a beacon with an item in its slot | task | — | `amethyst_shard` | `minecraft:nether/create_beacon` |
| **Hang in There** | Hang a beacon upside down | task | — | `beacon` | Slot Machine |
| **Beam Me Down** | Pair a beacon with an upside-down beacon above it | goal | — | `ender_pearl` | Hang in There |
| **Underground Empire** | Power a beacon pair with two full 4-layer pyramids | challenge | 100 | `nether_star` | Beam Me Down |
| **Everyone's Invited** | Get hurt by a mob a beacon made stronger | task, hidden | — | `iron_sword` | Slot Machine |

<details><summary>Triggers (Reworked Beacons — 5 total: 2 V, 3 C)</summary>

- `nether/one_slot`: **C** `beacon_payload` (players inside a powered beacon's area on each pulse, `BeaconLogic.awardAdvancements`)
- `nether/hang_in_there`: **V** `placed_block`, `match_block` beacon with state `upside_down=true`
- `nether/beam_me_down`: **C** `beacon_paired` (the same pulse, when the beacon is paired)
- `nether/underground_empire`: **C** `beacon_paired_full` (both pyramids level 4)
- `nether/everyones_invited`: **V** `entity_hurt_player` where the attacker has ambient Strength (any beacon's; whose beacon can't be told)

</details>

---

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

---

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

---

## Summary counts

| Mod | Standalone | Cross-mod | Vanilla triggers | Custom triggers |
|---|---:|---:|---:|---:|
| Reworked Mobs (2 tabs) | 38 | 2 | 20 | 20 |
| Totems & Artifacts | 15 | 4 | 8 | 11 |
| Infused Gems | 12 | 1 | 3 | 10 |
| World Tweaks | 12 | 1 | 2 | 11 |
| Reworked Beacons | 5 | 0 | 2 | 3 |
| Reworked Mining | 9 | 0 | 5 | 4 |
| Extra Recipes | 8 | 0 | 7 | 1 |
| **Total** | **99** | **8** | **47** | **60** |

## Open calls for the owner

1. **Tab count:** Reworked Mobs has 2 tabs, Totems/Gems/World Tweaks each get 1 own tab, and Beacons/Mining/Extra Recipes slot into vanilla tabs. Good as drafted, or prefer one shared **"Bubba's Mods"** tab for the smaller mods?
2. **Challenge XP:** Draft gives 50–100 XP on purple challenges (matching vanilla) and 0 XP on tasks/goals. Keep?
3. **Extra Recipes datapack:** Keep the 4 vanilla-trigger advancements (*Gross...*, *No Creepers Harmed*, *Pitch Fork*, *Lab-Grown*) in the standalone datapack too, or ship advancements only in the companion mod?
4. **Totem Pole:** Requires all 11 totems (including the rare Beginning and End totems). Keep as a true late-game challenge, or lower to any 8?
