<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: undead variants (husks, strays, frostbites, bogged)

Part of the [Reworked Mobs: undead spec](README.md).

Owner's design:
- **Husks** (deserts) and **strays** (snow) are sleepers too, for crypts and camps. Husks lie buried in sand and burst out in a puff of sand that briefly blinds (particles plus a short effect). Strays lie frozen in ice or packed snow that cracks as a warning before they break free.
- **Frostbites** (Ice Caves) are sleepers too: frozen in clear ice on the cave floor, they shatter it when they wake.
- **Bogged are not sleepers** (owner): they act like the reworked drowned (`specs/drowned/README.md`): lurking in swamp water and mud, moving unseen, ambushing from the reeds.
- **Drowned sleepers** only in shipwrecks (see [shipwrecks](shipwrecks.md)). Sunken graveyards: no (owner).
- Resting dead in yard graves never wake (`specs/graveyards.md`).

## Husks and strays

- **Husk sleepers** ("Sleeping Husk") lie buried in sand. When woken, the sand over and round them bursts in a cloud of sand and dust; any survival player within 4 blocks is **blinded for 2 seconds**. Woken husks don't burn by day, and their bare-handed hits give Hunger (as vanilla husks).
- **Stray sleepers** ("Sleeping Stray") lie frozen in ice (clear ice in crypt niches, so players can see them inside). When something wakes one, the ice **cracks first** (a glassy crack sound and ice shards: the warning) and the stray breaks free **1.5 seconds later**, shattering the ice round it. Woken strays shoot Slowness arrows (as vanilla strays) and wear the stray's ragged clothes.
- **Desert and snowy graveyards:** crypt yards take their climate from the biome (`specs/graveyards.md` "Desert and snowy yards"):
  - Desert (desert, badlands): husks in the crypts (70 % husks, 30 % skeletons), buried under sand in the wall niches, and resting husks in the yard graves.
  - Snowy (base temperature under 0.15): strays in the crypts (70 % strays, 30 % zombies), frozen in clear ice in the niches, and resting strays in the graves.
  - Everywhere else: skeletons and zombies.
  - Grave plots are coarse or rooted dirt in every climate (owner: no sand, snow or mud on grave tops).

## Frostbites

- **Frostbite sleepers** ("Sleeping Frostbite", block and item `frostbite_sleeper`) lie, sit or lie face down like zombie sleepers, with mud sounds and packed-ice particles. The woken mob is `woken_frostbite` ("Frostbite").
- **Waking:** as a stray does: the ice cracks first (the warning) and the Frostbite breaks free 1.5 seconds later, shattering the ice round it with the glass-break sound, ice shards and snowflakes (`UndeadVariant.frozen()`).
- **Fights like vanilla's Frostbite, in melee only:** a hit gives the target Freezing for 3 s, powder snow doesn't slow it, and it has the Frostbite's sounds. It doesn't throw Ice Balls (vanilla's throw needs its ranged AI). Otherwise it is a woken zombie: same stats, shamble and loot grabbing, and it burns by day.
- **Ice Caves:** in 12 % of Ice Caves chunks one Frostbite sleeper lies on the cave floor, frozen in clear ice (ice on top and in every open side, so it shows through). It tries 6 random columns of the chunk, each searched from y 40 down to -50 for an open spot (2 air over a sturdy floor) inside the Ice Caves biome. 30 % lie face down, the rest on their backs, facing a random way.
- **Woken zombies stay zombies in powder snow:** 26.4 turns a zombie that freezes into a vanilla Frostbite; a woken zombie (and so every woken zombie-kind mob) never converts, as it never converts in water.

## Bogged

A bogged lurks instead of sleeping:
- It notices a player within 32 blocks and slips to a hiding spot near them: water 1-2 deep over a floor (2 deep hides it fully), or mud beside reeds (sugar cane, tall grass, ferns). There it crouches, still, and holds its fire.
- While nobody looks toward it, it moves to a new spot now and then: about every 30 s, or every few seconds once the player has moved more than 12 blocks from its spot, so it follows.
- It **ambushes** when a player within 10 blocks turns their back on it (it's more than 100 degrees from where they look), when anyone comes within 4 blocks, or when it's hit (hiding or on its way). Then it fights normally (poison arrows) and goes back to hiding 10 s after losing its target.
- Bogged from trial spawners stay vanilla.

### The mind

`bogged/BoggedLurk`: one mind per bogged (a `WeakHashMap`), server only, not saved, ticked from `Mob.customServerAiStep`. Its states are a `Phases` (`specs/mob-behavior.md`), tracked for traces and failure logs.

| State | What it does | Limit, then | Beat on entry | Re-checks every tick |
|---|---|---|---|---|
| IDLE | vanilla AI; with a survival player near and no target, looks for a hiding spot once a second (phase-spread) | none (resting) | - | - |
| TRAVEL | walks to its spot on vanilla's path navigation, holding its fire | 30 s → IDLE, the spot skipped 1 min | 0.5 s: stops, looks at the player | hit → ambush; a survival player still near; the path (`Travel`, below) |
| LURK | crouched at its spot (a spring holds it), holding its fire | none (standing guard) | - | hit → ambush; not pushed more than 2.5 blocks off (then TRAVEL back); once a second, the spot is still a hiding place; every 4 ticks, who looks and whose back is turned |
| HUNT | vanilla's bow fight | 60 s → IDLE (vanilla keeps fighting while it has a target) | 0.5 s: stands and turns on its target (vanilla's bow draw follows) | no target for 10 s → IDLE |

Every state but IDLE also ends (to IDLE) when it is riding something, and when a ward's goal has its legs (`specs/mob-behavior.md` rule 10: a Totem of Warding's flee or walk-out goal outranks everything; IDLE is vanilla, so the ward's goal runs it off, and it looks for no spot until that goal lets go).

- **Can't get there:** the same `shared/ai/Travel` as the drowned (`specs/drowned/mind.md` "The mind"): one path per try, partial paths only while they get 2 blocks closer, a try fails on no progress or 2 s without reaching the next path point; after 3 failed tries 1 s apart the spot is skipped for 1 min and it goes IDLE.
- **Who counts:** survival and adventure players, by vanilla's `TargetingConditions.forCombat()` with vanilla's visibility: a sneaking player is noticed at 80 % of the range (25.6 of 32 blocks), an invisible one only within about 2 blocks.

### Bogged: player actions

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out |
|---|---|---|---|---|---|---|---|
| IDLE | vanilla | finds a spot within a second → TRAVEL | noticed at 80 % range sneaking, about 2 blocks invisible | noticing needs no sight → TRAVEL | vanilla: fights back, and hides again once its target is gone | as melee | vanilla |
| TRAVEL | nobody near → IDLE | arrives → LURK; can't reach → gives the spot up (30 s at most) | out of range → IDLE | keeps walking, holds its fire | ambush → HUNT | ambush → HUNT | nobody near → IDLE |
| LURK | follows: moves on every ~4 s unseen once they're 12 blocks from its spot | stays hidden while watched; moves on about every 30 s unseen; ambushes a turned back within 10 | sneaking up within 4 blocks still sets it off | no line of sight: no back-turned ambush; within 4 blocks still sets it off | ambush → HUNT | ambush → HUNT | stays hidden |
| HUNT | vanilla loses them; 10 s → IDLE | vanilla bow fight | vanilla | vanilla loses sight; 10 s → IDLE | vanilla | vanilla | 10 s → IDLE |

| State | Goes creative or spectator | Leashes, boats or pushes it | Walls off its target | A second player arrives | Day/night turns | Looks at it | Turns their back | Wards it (a Totem of Warding's pulse within 8, or a ward over it) |
|---|---|---|---|---|---|---|---|---|
| IDLE | not noticed | can't be leashed (vanilla monster); a boat keeps it vanilla | - | hides from the nearest | lurks day and night (vanilla's sun rules) | - | - | vanilla: the ward's goal runs it off; no spot search while it does |
| TRAVEL | not counted → IDLE if nobody else | boat → IDLE; pushed: the path tries again | path walled off → gives up the spot | hides from the nearest | no change | - | - | IDLE (the spot dropped), runs off |
| LURK | ignored; stays hidden | boat → IDLE; pushed 2.5 blocks off → walks back | spot filled in → IDLE | any of them turning their back within 10 sets it off | no change | stays hidden; unseen it moves on | within 10 blocks, in sight → ambush | IDLE (the spot dropped), runs off |
| HUNT | vanilla drops the target; 10 s → IDLE | boat → IDLE | vanilla | vanilla targeting | vanilla | vanilla | vanilla | IDLE, runs off |

### Bogged: not vanilla, and why

- **Hiding spots (`BoggedLurk.findSpot`) are random columns round the player**, not `LandRandomPos`/`DefaultRandomPos`: those sample around the mob (10 tries, best pathfinding value) and `LandRandomPos` refuses water; a hiding spot is around the player and needs an exact shape (1-2 deep water over a floor, or mud by reeds) that few columns have. Reachability is `Travel`. (lint `random-spot`)

## Numbers (starting values, owner to playtest)

| What | Value | Where |
|---|---|---|
| Husk burst blinds within | 4 blocks | `UndeadTuning.HUSK_BLIND_RADIUS` |
| Blindness | 40 ticks (2 s) | `UndeadTuning.HUSK_BLIND_TICKS` |
| Stray and Frostbite crack warning | 30 ticks (1.5 s) | `UndeadTuning.STRAY_CRACK_TICKS` |
| Desert crypt sleepers | 70 % husk, 30 % skeleton | `YardKinds.Climate.crypt` |
| Snowy crypt sleepers | 70 % stray, 30 % zombie | same |
| Frostbite hit | Freezing, 60 ticks (3 s) | `WokenFrostbite.doHurtTarget` |
| Ice Caves chunks with a Frostbite | 12 % | `UndeadTuning.FROZEN_FROSTBITE_CHUNK_CHANCE` |
| Ice Caves search | 6 columns, y 40 down to -50 | `UndeadTuning.FROZEN_FROSTBITE_COLUMN_TRIES`, `_MAX_Y`, `_MIN_Y` |
| Ice Caves Frostbites face down | 30 % | `FrozenFrostbiteFeature.place` |
| Bogged notice range | 32 blocks | `BoggedTuning.NOTICE_RANGE` |
| Hiding spot distance from player | 5-14 blocks (best 8), within 24 of the bogged, ±6 in height | `BoggedTuning.SPOT_*` |
| Ambush: back turned within / too close | 10 / 4 blocks; "back turned" = more than 100° off their view | `BoggedTuning.AMBUSH_RANGE`, `TOO_CLOSE`, `BACK_TURNED_HALF_ANGLE` |
| Moves while unseen (nobody within 70° looking) | 1 in 600 a tick (~30 s); 1 in 80 (~4 s) once the player is 12+ blocks from its spot | `BoggedTuning.MOVE_ONE_IN*` |
| Back to hiding after a fight | 10 s without a target | `BoggedTuning.HUNT_LINGER` |
| Limits: travel / fight | 30 s / 60 s | `BoggedTuning.TRAVEL_TIMEOUT`, `HUNT_LIMIT` |
| Beats: setting off / ambush | 0.5 s / 0.5 s | `BoggedTuning.TRAVEL_BEAT`, `AMBUSH_BEAT` |
| Can't get there | 3 failed paths 1 s apart; the spot skipped 1 min | `BoggedTuning.PATH_*`, `SPOT_FORGET_TICKS` |
| Arrives within / pushed off its spot at | 1 / 2.5 blocks | `BoggedTuning.ARRIVE_DISTANCE`, `PUSHED_OFF_DISTANCE` |

## Builder's choices

(The two the owner may want to flip are under Open in the [README](README.md#open).)

- Resting dead in desert/snowy yard graves are resting husks/strays (`YardKinds.Climate.resting()`).
- Snowy crypts mix in **zombies** and desert crypts mix in **skeletons**, so each crypt still has both melee and archers.
- Stray niches use **clear ice** (not packed ice) so players see the stray frozen inside. Ice can melt next to strong light, but crypts are candle-lit (owner: not too well lit), so it stays.
- The bogged hides fully underwater in 2-deep water (its shape is just visible).
- The bogged's lurk mind is not saved: after a reload it finds a spot again.
- Ice Caves Frostbites lie in clear ice, as stray niches do, so they show through.
- What a husk or stray breaks out of: the block over the sleeper (and two up), its four sides, and the four sides of the block over it (so a lying one's foot end is freed). Only sand-like blocks (sand, red sand, sandstone slab, suspicious sand) for husks and ice-like blocks (ice, packed/blue ice, snow block, powder snow) for strays and Frostbites.

## Code

- `UndeadVariant` has HUSK, STRAY, DROWNED and FROSTBITE (block, item, woken entity each). A new variant goes last. `isSkeleton()` = SKELETON or STRAY (bows, robbing weapon choice in crypt gear).
- `WokenFrostbite extends WokenZombie` (Frostbite sounds, Freezing on hit, `makeStuckInBlock` skips powder snow). `WokenZombie.convertsWhenFreezing` is false, as `convertsInWater`.
- `WokenHusk extends WokenZombie` (no sun sensitivity, husk sounds, Hunger on bare-handed hit); `WokenStray extends WokenSkeleton` (stray sounds, Slowness arrows). Built on the skeleton class, they would freeze into vanilla strays in powder snow: `mixin/SkeletonFreezeMixin` turns vanilla's freeze off for the woken stray and points a woken skeleton's freeze at the woken stray type (specs/undead/tuning.md).
- Client: `WokenZombieRenderer(context, texture)` and `WokenSkeletonRenderer.stray(context)` (stray body/armor layers + `SkeletonClothingLayer`); `SleeperRenderer` has HUSK/STRAY/FROSTBITE posed models. The Frostbite sleeper uses `ModelLayers.FROSTBITE` with its outer layer (`frostbite_outer_layer.png`); the woken Frostbite is `WokenZombieRenderer` with `frostbite.png` and no outer layer.
- Tags: woken husk/stray/frostbite are in `#woken_undead`, `#grabs_loot`, `#zombies`/`#skeletons`; the woken Frostbite is also in vanilla `#powder_snow_walkable_mobs` and `#does_not_break_brittle_ice`. `#burn_in_daylight` lists skeleton, zombie, stray, drowned, frostbite explicitly (not the whole woken tag), so husks don't burn.
- Ice Caves: `undead/FrozenFrostbiteFeature`, feature and placed feature `bubbas_reworked_mobs:frozen_frostbite`, added to `minecraft:ice_caves` at underground decoration (`UndeadCombat`).
- Breakout: `undead/sleeper/SleeperBreakout`. `breakOut` runs in `SleeperWaking.wake` before the mob is added; `crack` runs in `SleeperBlockEntity.scheduleWake` for frozen variants (`UndeadVariant.frozen()`: strays and Frostbites) and raises the delay to at least `STRAY_CRACK_TICKS`.
- Graveyards: `YardKinds.Climate` (TEMPERATE/DESERT/SNOWY) from the biome at the yard's centre in `CryptYardStructure`; saved in the piece tag as `Climate`; `CryptYardPiece.climate()`. `Build.encase` puts sand/ice over a husk/stray crypt niche; `Build.resting(…, variant, …)` places a yard grave's resting dead.
- Bogged:
  - `bogged/BoggedLurk`: the mind (above), one per bogged in a WeakHashMap. Numbers in `bogged/BoggedTuning`. Test hooks: `lurkAt`, `travelTo`, `isLurking`, `state`, `spot`.
  - `mixin/BoggedLurkMixin`: `Mob.customServerAiStep` HEAD, instanceof Bogged.
  - `MobFinalizeSpawnMixin` tags spawner bogged `bubbas_reworked_mobs.vanilla_bogged` so they stay vanilla.
  - `BoggedLurk.hideAt(level, x, z, aroundY)` scans down from 6 above the player's feet (not the heightmap, which mangrove canopies would stop).

## Tests

- `UndeadVariantsGameTest`: `huskBurstsOutOfSandAndBlinds`, `strayCracksItsIceBeforeBreakingFree` and `frostbiteCracksItsIceBeforeBreakingFree` (still frozen 20 ticks in, free by 40), `wokenStrayInPowderSnowStaysAWokenStray` (160 ticks in a powder snow shaft: still ours, not shaking, no vanilla stray), `wokenSkeletonFreezesIntoAWokenStray` (vanilla's conversion started early ends in a woken stray), `boggedLurksWhileWatchedAndAmbushesAnAvertedBack` (milestone), `boggedGivesUpASpotItCantReach` (milestone: sent to a pool walled in by glass with a survival player standing by, it gives the spot up within its travel limit for can't-get-there and doesn't go back to it).
- Objectives without a test yet: hit on its way to a spot, it ambushes; pushed off its spot, it walks back; a spot filled in, it finds another.
- The `GravesGameTest` yard core test expects the yard climate's resting kind.
- Client part `variants` (`VariantsClientGameTest`), screenshots: `variants-sleepers` (husk and stray sleepers sitting and lying), `variants-buried` (sand over a husk, clear ice over a stray), `variants-husk-burst` (sand cloud, husk rising out of its trench), `variants-stray-crack` (ice shards, still frozen), `variants-stray-free` (ice shattered, stray standing), `variants-woken` (woken husk and stray, the stray's ragged clothes showing), `variants-bogged` (one bogged crouched under a reedy pool's surface, one standing on the bank).
- Not shot: a naturally generated desert/snowy yard (covered by the server tests and the climate code; worth a look in the next test world tour).
