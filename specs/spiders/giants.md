<!-- dte:C1,B15,B17,B18 -->
# Spiders: giant spiders (owner, 2026-11-22)

Part of the [Reworked Mobs: spiders spec](README.md).

- **A large variant:** an **extra-large spider** (vanilla's `scale` attribute, so vanilla size properties), in **old-growth taiga** (owner: "the tall forest biome with the brown grass").
- **Webs between the trees:** cobweb spans strung between trunks in the canopy and between trees, marking their territory.
- Owner's reference: a giant spider lair in a dark forest (the classic fantasy giant-spider lair). Inspiration only, not a recreation of anything.
- **Size (owner): "not too giant."** Roughly 1.5-2x a vanilla spider (builder tunes; it must still fit between the trees).
- **It roams** the forest round its [lair](lairs.md) (owner, 2026-12-10: giants come only from lairs, which hold them to a 3x3-chunk territory centred on the lair).
- **It spins new webs** as it goes: cobweb spans between nearby trunks and in the canopy, so its territory fills in over time (capped, so a forest isn't buried).
- **Holding pose (owner):** hauling or holding a catch, a spider stays oriented to its surface: **upside down** under a branch, canopy or web anchor (preferred stopping spots), **sideways** on a trunk. It never flips upright while holding.
- **It snatches livestock** (passive mobs: sheep, pigs, cows, chickens, goats...) and hauls them up into its webs, where they're stuck and it feeds. This reuses the grab, pulling up into the web.
- **Livestock is a distraction (owner):** it goes for a nearby animal before a player, so players can bait or lure it with livestock.
- **In a fight it summons little spiders**: smaller and weaker than vanilla spiders (owner). Builder tunes how many and how often, with a cap.
- **Drops (default until the owner decides; owner: "idk"):** vanilla spider drops, more of them (string and spider eyes). Revisit if it wants a unique drop.

## Step 2 as built: giant spiders, spun webs, Stormie's, cocoons

### Player-facing behaviour

- **Giant spiders** come only from [lairs](lairs.md) (owner, 2026-12-10: no natural spawning), in jungles, bamboo jungles and old-growth pine and spruce taiga. About 1.75x a normal spider (vanilla's scale attribute); they still fit between the trees. They:
  - stay put (persistent) and hold the lair's 3x3 chunks as their territory;
  - roam the forest;
  - every 20-40 s while roaming, spin a web between two nearby tree trunks. They stop once 5 webs are within 12 blocks;
  - snatch livestock: any passive animal they reach (pig, sheep, cow, chicken, goat; not tamed pets) is grabbed and hauled up a trunk into a web. It's stuck there in a cobweb while the giant feeds;
  - go for nearby livestock before players, and turn from a player to an animal close by. Not if that player hurt them in the last 5 s;
  - call 2 little spiders when hurt: half size, 3 hearts, a weak bite. At most 4 alive, and a 10 s wait between calls. More players, more spiders: each call brings 2 per player fighting it (hurt it in the last minute and within 32 blocks, the shared kill credit list, plus the hitter; up to 3 players: 2, 4, 6) with the cap 2 higher per extra player (4, 6, 8), the first sent at the hitter and the rest shared round the others;
  - take no fall damage (they come down on silk);
  - **wander round their web (owner):** roaming, a giant strolls (`WanderGoal`, vanilla's `RandomStrollGoal`, every ~3 s) to vanilla land spots (`LandRandomPos`, 10 sideways, 7 up or down) inside its wander area: its home web's span plus 3 (`WEB_HOME_MARGIN`) once its territory has all 5 webs, the whole territory while it's still spinning there, round itself with no territory; prowling, within 10 of its cocoon (`PROWL_RADIUS`). Outside its area it strolls toward it (`LandRandomPos.getPosTowards`). Up a tree (more than 3 above the ground under it) it looks 16 down (`WANDER_DEPTH`), and spots more than 3 above it come last, so it comes down off a canopy (owner playtest: one placed on a treetop never came down; milestone `strandedInTheCanopyComesDown`) and doesn't ratchet up walls. It walks to each spot with `Travel`: one it can't reach (no path, or stuck 2 s) is dropped and skipped 30 s (`WANDER_SKIP_TICKS`). Stormie's Spiders walks it over trunks, walls and ceilings. With no web of its own it spins one first (checked once a second; trunks are searched from the ground under it, so it can from a treetop);
  - **turn steadily:** walking, its body turns at most 30° a tick (vanilla's move control: 90), so it doesn't spin on the spot where its path runs along a trunk or a ledge (owner playtest, 2026-11-23: "rapid turning on the spot and struggling to get round, worst at a low web between a short and a tall tree"). Report `giant-turning` below;
  - **rest in their web by day** (decided 2026-11-30, like vanilla spiders turning neutral in daylight): roaming with nothing to do, by day a giant walks under its home web (or its newest own web), climbs up and rests at the hub; at dusk it climbs down and roams. A target ends the rest at once: it drops (no fall damage) and fights or snatches. It still takes livestock by day, and goes for players only in the dark, so in deep shade a resting giant may drop on one;
  - notice players and livestock out to 32 blocks (`GIANT_FOLLOW_RANGE`; a vanilla spider: 16);
  - drop more string (3-6) and spider eyes (1-3) than a vanilla spider. This is the default until the owner decides on a unique drop.
- While a giant hauls an animal, hitting it loosens its grip (the drowned rules). At 0 it drops the animal.
### Numbers (SpiderTuning)

| What | Value |
|---|---|
| Giant | scale 1.75, health 40, attack 5, speed 0.3, step height 1; no natural spawns (lairs only) |
| Snatch and lure | sees animals 16 blocks off; lure radius 10; lure ignored for 100 ticks after a player hurt it |
| Haul and feed | larder search 14; web 4-7 above the trunk base; climb 0.15/tick; gives up hauling after 300 ticks or 5 failed paths; waits 600 ticks; feeds at most 1200 ticks, a 3-damage bite every 40 |
| Mind | beat 10 ticks (grab, coming down, a fight, heading back); fights near its cocoon at most 200 ticks, 60 unseen; climbs at most 240 ticks; gives the cocoon up after 3 failed returns in a row; turns 30°/tick walking, 15°/tick on its perch |
| Wander | stroll every ~60 ticks; 10 sideways, 7 up or down (16 down from a tree); an unreachable spot skipped 600 ticks; day rest at most 12000 ticks |
| Spinning | every 400-800 ticks; trunks 3-7 apart, at least 8 tall, within 8 blocks; cap 5 webs within 12 |
| Little spiders | 2 per call, cap 4, cooldown 200 ticks, scale 0.5, health 6, attack 1; per extra fighter (up to 3 fighters) +2 per call, +2 cap |
| Tree web | 22 rays, reach 7, up to 14 strands, 3 cobweb tie-offs |
| Nest web | 1 per nest; 26 rays (mostly up), reach 11, up to 16 strands, anchored in the cobweb core |
| Strands | at least 2.5 blocks long; slow like a vanilla cobweb (`WEB_STUCK`, Weaving case too); 3 hits cut; 2 string from shears; ragged up to 45% over 5 days; +25% torn per hit |

### Builder's choices

- **(builder) Larders:** with no web of its own in reach, a giant makes a cobweb by the nearest trunk, 4-7 blocks up. The catch sits in that cobweb block, stuck in it (vanilla behaviour).
- **(builder) Trunk finding** scans for log columns from the spider's level up, with no heightmaps, so overhangs and canopies don't fool it.
- **(builder) Little spiders** are vanilla spiders with smaller scale, health and attack attributes, tagged so the cap can count them. They despawn like normal mobs.
- **(builder) Webs are never cleared** except by players, fire or explosions. The area cap keeps them from piling up.

### Tests

- **Milestone:** `giantIsLargeAndSpinsBetweenTrees`.
- **Milestone (`GiantSpiderGameTest`):**
  - The snatch is checked in `CocoonGameTest.spiderComesBackToFeed`: a pig is hauled up into a cobweb larder and cocooned there, the giant waits, then feeds.
  - `livestockLuresItOffAPlayer`: hunting a player, it switches to a pig close by (or snatches it).
  - `hurtCallsLittleSpiders`: 2, then 0 during the cooldown; small and weak.
  - `websSlowAndCut`: touching a strand slows; 3 hits cut it; shears give 2 string at the player.
  - `letGoShoveReachesTheHeldPlayer`: letting go with a recoil shoves a held player up 0.3 with `syncVelocity` set (the player's own game moves them).
- **Client part `webs` (`-PclientTests=webs`):**
  - Checked: a survival player walking 18 blocks through a web strung across a lane between two stone posts takes at least 20 ticks longer than in the open lane beside it (85 ticks open, 130 through the web on 2026-11-30; the web slows on the player's own game; prints `[web-walk]`).
  - Scenes: a five-trunk spruce clearing with three giant webs (close, far, under the canopy, at an angle, torn) and a dark cave nest (torchlight, night vision, close), at 16x and 32x.
  - All screenshots looked at. The owner saw trees close, trees far and the torch-lit cave.
- **Milestone:** `spinningStopsAtTheAreaCap`, `fireBurnsAWeb`, `aBrokenGripDropsTheAnimal`, `websTearWithAge` (the objectives of this part, each a test now; [the giant's mind](#reports-and-tests) has the rest).

## Waiting by the cocoon (owner)

- During its short rest on the perch (`WAIT`, `WAIT_PERCH_TICKS` 120) a giant doesn't sit still. Every `WAIT_PACE_TICKS` (50) it creeps to a new spot up to `WAIT_PACE_RADIUS` (2 blocks) from where it backed off to: along the overhang when perched under one, up the trunk otherwise. It only moves where its body fits (`noCollision`). After the rest it prowls ("Prowling and own webs" below).

## Prowling and own webs (BACKLOG playtest fixes 5 and 6; built 2026-11-24)

- **Prowling:** a giant that has cocooned a catch rests on its perch a few seconds, then lets itself down on silk beside the perch (away from the trunk, clear of the cocoon) to the top of what's below there (`GiantSpider.groundTop`: the collision shape's top of the first solid block, past leaves and trunks, so half a block over a slab, 1.5 over a fence) and prowls the ground within about 10 blocks of its cocoon. After the wait (30 s, as before) it walks back to the foot of its perch, climbs up and feeds. While prowling it still fights players (in the dark or when hurt) but doesn't snatch more livestock. Leaving the cocoon unguarded stays (decided 2026-11-30: the scarier spider, and the cocoon can be cut free while it's away).
- **Own webs:** a giant remembers the webs it spun (up to 6, kept across save and load). With a catch it goes to the centre of its nearest own web within 24 blocks: walks under the hub, climbs straight up its thread and hangs upside down at the hub with the cocoon slung below. Webs other spiders spun are ignored. With no own web in reach it uses the old trunk perch.
- Own webs: an `EntityReference<SpunWeb>` list saved as `OwnWebs` (vanilla's entity-reference codec, as Fox's trusted list). `OWN_WEBS_MAX` 6, `OWN_WEB_SEARCH` 24. A web hub qualifies if the two blocks under it are air.
- Tasks aren't saved: a giant reloaded mid-prowl roams again; its cocoon stays (decided 2026-11-30: fine).

## The giant's mind

`GiantSpider.Task` on `Phases` (`giant spider`), ticked in `GiantSpider.tick`; its day rest is the `giant web rest` mind of `WebSettleGoal` ([territories](territories.md)). The rules: [mob behaviour](../mob-behavior.md). Numbers in `SpiderTuning`.

### Player-action table

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night turns | Brings livestock near | Cuts its cocoon open | Wards it (a Totem of Warding's pulse within 8, or a ward over it) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **ROAM** (night) | Chases while it sees them in its 32-block follow range (vanilla); past it, roams | In the dark it targets and bites them (vanilla) | Vanilla: needs sight to pick a target | Vanilla: paths round, or climbs over (Stormie's) | Vanilla hurt-by: fights; calls 2 little spiders | As melee | Its target is gone: roams | Vanilla drops the target | Can't be leashed (a monster); a boat carries it (vanilla); swims | Vanilla pathing, or climbs | Vanilla nearest target | By day with nothing to do: goes to rest in its web | Turns from a player to an animal within 10 (not one who hurt it in 5 s) and snatches it: HAUL | - | WARDED (hisses, backs off from the holder or walks out of the ward) |
| **ROAM, resting in its web** (by day) | Rests on | Rests on (in light it doesn't target players; in deep shade it may: it drops and fights) | Rests on | Rests on | Drops (no fall damage) and fights | As melee | Rests on | Rests on | - (up in the web) | - | Rests on | At dusk it climbs down and roams | Drops and snatches it | - | WARDED: lets go of its web and drops (no fall damage), then backs off or walks out |
| **HAUL** (to the foot of its perch, at most 15 s) | Hauls on | Hauls on | Hauls on | Hauls on | Grip loosens (meter); at 0 it drops the catch: ROAM, and fights | As melee | Hauls on | Hauls on (anyone's hit loosens the grip) | In a boat: gives up, drops the catch (ROAM); in water it swims on | Perch walled off: 5 tries (`Travel`), then drops the catch (ROAM); that perch is skipped 60 s | Hauls on | No change (takes livestock any time) | - | - | WARDED: drops the catch, backs off; afterwards it roams (no cocoon) |
| **CLIMB** (up to its perch with the catch, at most 12 s) | Climbs on | Climbs on | Climbs on | Climbs on | Grip loosens; at 0 drops the catch: ROAM | As melee | Climbs on | Climbs on | - | Its perch filled in: drops the catch (ROAM) | Climbs on | No change | - | - | WARDED: drops the catch, lets go of the bark and drops, backs off; afterwards it roams |
| **WAIT** (on its perch, 6 s) | Waits, then DESCEND | Waits | Waits | Waits | Comes down (DESCEND), then fights | As melee | Waits | Waits | - | - | Waits | No change | - | ROAM | WARDED: lets go of the bark and drops, backs off; afterwards RETURN to its cocoon |
| **DESCEND** (down on silk, at most 12 s) | Comes down | Comes down | Comes down | Comes down | Comes down, then fights (its hurt-by target) | As melee | Comes down | Comes down | - | Blocked: at its limit it drops the rest (no fall damage) | Comes down | No change | - | ROAM | WARDED: drops the rest of the way, backs off; afterwards RETURN |
| **PROWL** (near its cocoon, 24 s) | It fights a player it saw (FIGHT); else prowls on | In the dark: FIGHT; in light: prowls on | Vanilla sight | Vanilla | FIGHT | As melee | Prowls on | Not a target | Vanilla (can't be leashed; swims) | - | Vanilla nearest target | Prowls on | Takes none while it has a cocoon | ROAM | WARDED; afterwards RETURN |
| **FIGHT** (near its cocoon, at most 10 s) | Past its follow range (32): RETURN | Fights 10 s, then RETURN | 3 s unseen: RETURN | Paths round or climbs; 3 s unseen: RETURN | Keeps fighting (the latest hitter, vanilla hurt-by) | As melee | RETURN | RETURN | Fights from where it is until its limit | As hides | Keeps its foe; a hit from the other makes that one its foe | No change | - | ROAM (and fights on, vanilla) | WARDED: drops the fight; afterwards RETURN |
| **RETURN** (to the foot of its perch, at most 15 s) | Walks back (clears targets) | Walks back | Walks back | Walks back | FIGHT | As melee | Walks back | Walks back | In a boat: gives up (PROWL) | Perch walled off: 5 tries, then PROWL; 3 give-ups in a row: it gives the cocoon up (ROAM) | Walks back; whoever hits it: FIGHT | No change | - | ROAM | WARDED; afterwards RETURN again (a perch inside a ward: it can't path back in and gives up, PROWL) |
| **REMOUNT** (back up to its cocoon, at most 12 s) | Climbs on | Climbs on | Climbs on | Climbs on | Drops off the trunk and fights (FIGHT) | As melee | Climbs on | Climbs on | - | Perch filled in: PROWL (a give-up) | Climbs on | No change | - | ROAM | WARDED: lets go of the bark and drops; afterwards RETURN |
| **FEED** (biting its cocoon, at most 60 s) | Feeds | Feeds | Feeds | Feeds | Comes down (DESCEND), then fights | As melee | Feeds | Feeds | - | - | Feeds | No change | - | ROAM | WARDED: lets go of the bark and drops; afterwards RETURN |
| **WARDED** (warded off, at most 10 s) | Backs off until the scare wears off, then RETURN to its cocoon (or ROAM without one) | As walks away | As walks away | As walks away | Keeps backing off: the scare wins, as for every warded monster (it still calls its little spiders) | As melee | The holder's avoid target dropped: RETURN or ROAM | Keeps backing off (warding scares from any holder) | Can't be leashed; pushed or boated, the ward's goal still moves it | Backs off round it | Backs off from the holder only | No change | Takes nothing | Without its cocoon, ROAM afterwards | A new pulse renews the scare; still inside a ward, it walks out |

### States (the `Phases` builder in words)

- **ROAM:** open-ended (roaming: vanilla targets, melee and stroll; spinning; the day rest). Entering it drops any catch, forgets the perch and cocoon, and turns gravity back on.
- **HAUL:** limit `HAUL_GIVE_UP_TICKS` (300) → ROAM. Beat `GIANT_BEAT` (10): after the grab it stops, hisses and turns to its perch. Each tick: the catch is alive and still riding it; it isn't riding anything; then `Travel` to the ground under its perch (`PERCH_TRIES` 5 failed paths, `PERCH_PAUSE_TICKS` 20 apart; the perch then skipped `PERCH_SKIP_TICKS`, 1200, and `findLarder` picks another). At the foot: CLIMB.
- **CLIMB:** limit `CLIMB_TICKS` (240) → ROAM. Each tick: the catch, and its perch spot still open. Moves 0.08 sideways and `CLIMB_SPEED` (0.15) up a tick to its perch; turns to the trunk at `PERCH_TURN_SPEED` (15° a tick). At the top it cocoons the catch: WAIT.
- **WAIT:** planned `WAIT_PERCH_TICKS` (120) → DESCEND. Each tick: the cocoon and its victim; a fair foe's hit (vanilla's hurt-by test, `TargetingConditions.forCombat()` without sight) → DESCEND.
- **DESCEND:** limit `CLIMB_TICKS` → PROWL. Beat 10 (a hiss). Down to the ground beside its perch at `CLIMB_SPEED`.
- **PROWL:** planned `COCOON_WAIT_TICKS - WAIT_PERCH_TICKS` (480) → RETURN. Entering it starts a stroll at once; it wanders within `PROWL_RADIUS` (10) of its cocoon. A fair target → FIGHT.
- **FIGHT:** limit `GIANT_FIGHT_TICKS` (200) → RETURN. Beat 10: it stops, turns to its foe and hisses, then vanilla's melee goal fights. Each tick: the foe is alive, in the level, a fair foe, within its follow range, and seen in the last `GIANT_FIGHT_UNSEEN` (60) ticks; else RETURN with the reason.
- **RETURN:** limit `HAUL_GIVE_UP_TICKS` → PROWL. Beat 10 (stops, turns to its perch). Each tick: the cocoon; a fair foe's hit → FIGHT; targets cleared; `Travel` to the perch's foot as in HAUL. Giving up (its tries or its limit) → PROWL; `RETURN_GIVE_UPS` (3) in a row (`Attempts`) → ROAM, the cocoon left hanging.
- **REMOUNT:** limit `CLIMB_TICKS` → PROWL (a give-up). As CLIMB without a catch; a hit → FIGHT; at the cocoon: FEED.
- **FEED:** limit `GIANT_FEED_TICKS` (1200) → ROAM. A 3-damage bite every 40 ticks; a hit → DESCEND; the victim gone → ROAM.
- **WARDED:** limit `GIANT_WARDED_TICKS` (200) → RETURN. Beat `GIANT_BEAT` (10): it hisses and turns its head to the holder. Entered from every state when it is warded off (`specs/mob-behavior.md` rule 10, `sense/Warded`): an avoid target in its brain (a memory store it ticks itself; a Totem of Warding's pulse leaves the holder there for 5 s), a goal above its own holding its legs (a ward's walk-out outranks `BusyGoal`), or a ward over it while it holds itself up (a perch state or resting in its web: no walk can start up there). On entry it drops its catch, turns gravity on and lets go of the bark (no climbing until it lands; no fall damage; off a perch it drifts toward the column beside it, away from the trunk, at most `WARDED_DROP_SIDEWAYS` 0.15 a tick, so it lands clear of the bark it was clipping and a walk can start), clears its target and stops its own walking; `BusyGoal` holds its legs while the ward's goal doesn't. Each tick: no target. Landed, with no avoid target and no outside goal: RETURN to its cocoon, or ROAM when it has none or the cocoon hangs inside a ward. Hits don't take it out of WARDED.

### Not vanilla, and why

- **Climbing and silk:** the climb to its perch, the descent and the creeping on the perch are moved by hand (position writes): vanilla has no climbing or rope movement, and its body is wider than the gap beside a trunk, so it passes through the trunk's edge and leaves as it climbs. It climbs only from the foot of its perch (never from wherever it gave up), and gives up when the perch spot is filled in.
- **Turning while it walks:** in the AI step its move control turns it at most `GIANT_TURN_SPEED` (30°) a tick (`GiantSpider.setYRot`; vanilla's move control allows 90). Stormie's Spiders' move control flips a spider back and forth where its path runs along a trunk or a ledge; a vanilla spider does it too, and in a giant it read as rapid turning on the spot (owner playtest, 2026-11-23). Report `giant-turning` below.
- **Wander area:** a weight on vanilla's `LandRandomPos` keeps spots inside the area, rather than vanilla's home restriction, which would also make vanilla's target goals refuse anything outside the home (`TargetGoal.canAttack`).
- **Perch and larder search:** loops over its own remembered webs and the trunk beside it (no vanilla search covers entities this mob made).

### Reports and tests

<!-- report:giant-turning -->
A giant spider roams round its home web (a low web between a short spruce and a tall one, its territory full), then a vanilla spider from the same spot, its home the ground under that web, the same radius; 180 s each, night, a creative player 24 blocks up. Body turning summed tick by tick, over blocks moved sideways; walking leaves out turns standing still (vanilla's idle look-around); a flip is a turn of over 45 degrees in one tick.

| Spider | Moved (blocks) | Turned (degrees) | Turned standing still | Flips | Degrees per block | Degrees per block walking (vanilla spider) | Where it flipped most (test coords) |
|---|---|---|---|---|---|---|---|
| giant spider, round its home web | 185.46 | 11633.57 | 1312.35 | 6 | 62.73 | 55.65 (52.07, x1.07) | 6, 1, 12 x1, 7, 1, 12 x1, 10, 1, 13 x1 |
| vanilla spider, same spot and area | 70.44 | 5306.58 | 1638.65 | 29 | 75.33 | 52.07 (52.07, x1) | 12, 1, 13 x5, 13, 1, 9 x3, 9, 1, 13 x3 |
<!-- /report:giant-turning -->

<!-- report:giant-cocoon-trace -->
A giant spider by a lone spruce snatches a pig; a survival player stands in the nest room (open sides), in the dark. Prowling, the giant sees the player and fights; the player hits it, then goes creative. Night; every 20 ticks.

| Tick | Mind | Running goals | Where (test coords) | Target | To player | Path |
|---|---|---|---|---|---|---|
| 0 | giant web rest IDLE for 0 ticks<br>giant spider ROAM for 0 ticks |  | 4.5 1.0 2.5 | - | 5.83 | done |
| 1 | **giant snatches the pig** |  |  |  |  |  |
| 20 | giant web rest IDLE for 0 ticks<br>giant spider HAUL for 20 ticks / t0 ROAM->HAUL (snatched Pig) |  | 6.1 1.0 2.5 | player | 6.76 | moving |
| 40 | giant web rest IDLE for 0 ticks<br>giant spider CLIMB for 19 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) |  | 7.5 3.8 3.6 | player | 7.71 | done |
| 60 | giant web rest IDLE for 0 ticks<br>giant spider WAIT for 14 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) | BusyGoal | 7.5 5.7 3.6 | player | 8.58 | done |
| 80 | giant web rest IDLE for 0 ticks<br>giant spider WAIT for 34 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) | BusyGoal | 7.5 6.1 3.6 | player | 8.8 | done |
| 100 | giant web rest IDLE for 0 ticks<br>giant spider WAIT for 54 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) | BusyGoal | 7.5 6.1 3.6 | player | 8.8 | done |
| 120 | giant web rest IDLE for 0 ticks<br>giant spider WAIT for 74 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) | BusyGoal | 7.5 6.1 3.6 | player | 8.8 | done |
| 140 | giant web rest IDLE for 0 ticks<br>giant spider WAIT for 94 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) | BusyGoal | 7.5 6.1 3.6 | player | 8.8 | done |
| 160 | giant web rest IDLE for 0 ticks<br>giant spider WAIT for 114 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) | BusyGoal | 7.5 6.1 3.6 | player | 8.8 | done |
| 180 | giant web rest IDLE for 0 ticks<br>giant spider DESCEND for 14 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) | BusyGoal | 7.5 5.3 3.2 | player | 8.58 | done |
| 200 | giant web rest IDLE for 0 ticks<br>giant spider DESCEND for 34 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) | BusyGoal | 7.5 2.3 2.5 | player | 7.93 | done |
| 220 | giant web rest IDLE for 0 ticks<br>giant spider FIGHT for 9 ticks (settling) / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) |  | 7.5 1.0 2.5 | player | 7.81 | done |
| 240 | giant web rest IDLE for 0 ticks<br>giant spider FIGHT for 29 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) | MeleeAttackGoal | 6.4 1.0 3.9 | player | 6.12 | moving |
| 260 | giant web rest IDLE for 0 ticks<br>giant spider FIGHT for 49 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) | MeleeAttackGoal | 3.6 1.0 6.3 | player | 2.39 | moving |
| 280 | giant web rest IDLE for 0 ticks<br>giant spider FIGHT for 69 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) | MeleeAttackGoal | 1.6 1.0 6.8 | player | 0.7 | done |
| 300 | giant web rest IDLE for 0 ticks<br>giant spider FIGHT for 89 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) | MeleeAttackGoal | 1.4 1.0 6.8 | player | 0.75 | moving |
| 300 | **player hits it** |  |  |  |  |  |
| 320 | giant web rest IDLE for 0 ticks<br>giant spider FIGHT for 109 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) | MeleeAttackGoal | 0.5 1.0 7.2 | player | 1.07 | done |
| 340 | giant web rest IDLE for 0 ticks<br>giant spider FIGHT for 129 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) | MeleeAttackGoal | 0.5 1.0 8.3 | player | 1.26 | done |
| 340 | **player goes creative** |  |  |  |  |  |
| 360 | giant web rest IDLE for 0 ticks<br>giant spider RETURN for 19 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) / t341 FIGHT->RETURN (its foe is no foe now) | BusyGoal | 1.3 1.0 7.4 | - | 0.19 | moving |
| 380 | giant web rest IDLE for 0 ticks<br>giant spider RETURN for 39 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) / t341 FIGHT->RETURN (its foe is no foe now) | BusyGoal | 2.7 1.0 6.1 | - | 1.83 | moving |
| 400 | giant web rest IDLE for 0 ticks<br>giant spider RETURN for 59 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) / t341 FIGHT->RETURN (its foe is no foe now) | BusyGoal | 5.4 1.0 4.5 | - | 4.92 | moving |
| 420 | giant web rest IDLE for 0 ticks<br>giant spider REMOUNT for 16 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) / t341 FIGHT->RETURN (its foe is no foe now) / t404 RETURN->REMOUNT (at the foot of its perch) | BusyGoal | 7.5 3.4 3.6 | - | 7.56 | done |
| 440 | giant web rest IDLE for 0 ticks<br>giant spider FEED for 11 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) / t341 FIGHT->RETURN (its foe is no foe now) / t404 RETURN->REMOUNT (at the foot of its perch) / t429 REMOUNT->FEED (back at its cocoon) | BusyGoal | 7.5 4.6 3.6 | - | 8.02 | done |
| 460 | giant web rest IDLE for 0 ticks<br>giant spider FEED for 31 ticks / t0 ROAM->HAUL (snatched Pig) / t21 HAUL->CLIMB (at the foot of its perch) / t46 CLIMB->WAIT (cocooned its catch) / t166 WAIT->DESCEND (finished) / t210 DESCEND->PROWL (down by its perch) / t211 PROWL->FIGHT (a foe: test-player) / t341 FIGHT->RETURN (its foe is no foe now) / t404 RETURN->REMOUNT (at the foot of its perch) / t429 REMOUNT->FEED (back at its cocoon) | BusyGoal | 7.5 4.6 3.6 | - | 8.02 | done |
<!-- /report:giant-cocoon-trace -->

- Milestone `GiantSpiderGameTest`: `haulsToItsOwnWebCentre`, `remembersItsWebsAcrossSaves`, `leavesItsPerchAndComesBackToFeed`; `walledOffFromItsPerchGivesUp` (glass cell across the room: gives up within its tries, stays in the cell, gives the cocoon up after its third give-up); `wandersAtItsWebWithoutSpinning` (a minute at the playtest spot: under `WANDER_TURN_LIMIT` degrees a block and `WANDER_FLIP_LIMIT` flips); `restsInItsWebByDay` (up at the hub by day, down at nightfall); `aBrokenGripDropsTheAnimal`; `spinningStopsAtTheAreaCap`; `fireBurnsAWeb`; `websTearWithAge`. `CocoonGameTest.spiderComesBackToFeed` skips the prowl too. Warded (Totems & Artifacts' `WardingGameTest`): `pulseBringsAPerchedGiantSpiderDown` (waiting on its perch, a pulse takes it to WARDED within 3 ticks; within the 5 s scare it is down and farther from the holder; then WARDED→RETURN), `wardOverAGiantSpiderWithACatchSendsItOut` (a ward put up over it hauling a pig: it drops the pig and walks out).
- Reports `MobsReports.giantTurning` and the trace `giantCocoon` (`python3 tools/report.py mobs giantTurning`, `giantCocoon`), above.
- Client part `webs`: shots `giant-cocoon-own-web-hub`, `giant-prowls-below-its-web`.
- Test scenes fill the 2-block gap under a test structure's floor (`GiantSpiderGameTest.fillGapUnder`): vanilla's spot pickers take the ground under a floating floor for walkable ground, and a stroll there can't be reached.
