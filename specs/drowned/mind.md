<!-- dte:C1,B17,B18,B19 -->
# Reworked Mobs: drowned — mind, actions, and numbers

Part of the [drowned spec](README.md).

## The mind

`DrownedMind`: one per drowned, server only, not saved, ticked from `Drowned.tick`. Its states are a `Phases` (`specs/mob-behavior.md`): each has a time limit and a fallback or is a resting state, some start with a beat, and the last transitions show in traces and in failure logs.

| State | What it does | Limit, then | Beat on entry | Re-checks every tick |
|---|---|---|---|---|
| IDLE | vanilla: wandering, daytime "go to water"; with a player near it looks for a lurk spot once a second (phase-spread) | none (resting) | - | - |
| TRAVEL | swims to its spot lying down, on vanilla's path navigation | 30s → IDLE, the spot skipped 1 min | 0.5s: stops, looks at the player | a player still near; the spot within 20 blocks of them and still water; the path (`Travel`, below) |
| LURK | upright at its spot; sinks while stared at; moves on unseen | none (standing guard) | - | its spot still water; not pushed more than 2.5 blocks off it (then TRAVEL back); a player near; every 4 ticks, who stares and whose back is turned |
| SURGE | the wind-up, then the lunge | 2s → RETREAT | 0.4s wind-up: comes up at its spot and turns to the victim; a stare sends it back under (LURK) | the victim still grabbable and within 7 blocks; itself within 4.5 of its spot |
| HUNT | swims after a victim that is in the water with it and grabs them; a player in a boat on the water: breaks the boat first | 30s → IDLE; no new hunt for 3-5s | 0.5s: rears upright, turns to the victim, gurgles | the victim alive, grabbable (or still in a boat on the water), within 40 blocks, and not out of the water for more than 2s |
| DRAG | holds the victim, backs toward the deepest water | 60s → RETREAT (lets go) | - | the victim alive, riding it and still holdable (a player who goes creative or spectator is let go) |
| JOIN | swims over to a victim another drowned drags | 10s → RETREAT | 0.25s: turns to the victim | the leader still drags that victim; within 24 blocks |
| HELP | holds the victim's other leg | 60s → RETREAT | - | as JOIN; pulled 3 blocks off its grip point, it swims back (JOIN) |
| RETREAT | after letting go, a failed lunge, or a hit: a pause, then away under the water (`DefaultRandomPos.getPosAway`, up to 8 blocks) | 3s → IDLE | 0.5s: stops, looks at what happened, gurgles (a hit or a recoil makes its own sound) | - |
| WARDED | warded off: lets go of its victim (and its helpers of theirs), gurgles, and steers nothing; the ward's flee or walk-out goal moves it | 10s → IDLE | 0.5s: its head to the holder | an avoid target in its brain or a goal above its own holding its legs (`sense/Warded`); neither → IDLE, its spot skipped |

Every state except IDLE also ends (to IDLE) when the drowned is riding something (a boat, a minecart), and goes to WARDED when the drowned is warded off (`specs/mob-behavior.md` rule 10): a Totem of Warding's pulse leaves the holder in its brain (a memory store, `DrownedMixin.makeBrain`, which the mind ticks) for 5s, and a ward's walk-out goal outranks `DrownedLurkGoal`. IDLE looks for no spot while it is warded off. Hits don't take it out of WARDED.

- **Can't get there (`shared/ai/Travel`, shared with the bogged):**
  - One path per try. A partial path is followed only while it ends at least 2 blocks closer.
  - A try fails when no path gets closer, when a full path ends short of the spot, or when it hasn't reached its next path point for 2s (pressed against a wall).
  - After a failed try it waits 1s; after 3 in a row it gives the spot up, skips it for 1 min (`Attempts`), and goes IDLE to pick another.
  - So a player standing still by a spot it can't reach doesn't keep it trying: it gives up within seconds (trace below), never later than the 30s limit.
- **Victims it can't reach:** a lunge or a hunt that runs out of time counts against that victim; after 2 it leaves them alone for 30s (it still lurks near them and still sinks when they stare).
- **Turning:** its body turns at most 20 degrees a tick (`Mth.approachDegrees`), its head through vanilla's look control: toward the nearest player while it lurks, toward the victim while it lunges or holds.
- **Who counts** (vanilla's `TargetingConditions`):
  - Noticing (waking, keeping a spot near someone): `forNonCombat()` with vanilla's visibility, so a sneaking player is noticed at 80% of the range (25.6 of 32 blocks), an invisible one only within about 2 blocks, a spectator never. Creative players count, so their stares can sink it.
  - Grabbing and holding: `forCombat()` (no creative or spectator players, nothing invulnerable).
- **Finding a lurk spot (`LurkSpots.find`):**
  - 40 random columns 3-14 blocks around the nearest player and within 32 of the drowned.
  - A column qualifies with water exactly 2 deep (owner: "a standing drowned's head just breaks the surface") over a solid floor and open air above.
  - It also needs land within 3 blocks (level with the water's surface or one block up) in one of 8 directions (straight ones win ties). That is the shore it faces.
  - Best spot: nearest to 6 blocks from the player, then nearest the drowned.
  - Skipped: the spot it just left and anything within 3 blocks of it, and spots it gave up on.
- **LURK:**
  - Upright, held by a spring at the spot's center, eyes 0.12 above the surface. Only its eyes and the top of its head show: the waterline is just under the drawn eyes, the scalp about 0.33 above it.
  - In 2-deep water it floats slightly off the floor.
  - Body faces the shore; head turns to the nearest player.
- **Stared at, it sinks (D2):**
  - Every 4 ticks, one 16-block box query.
  - Staring means: anyone it could grab, plus creative players, looking within 25 degrees (owner, 2026-11-25: was 40, which caught a drowned at the edge of the screen) of any of six points, with a clear line of sight to that point (`sense/Gaze`; owner: a cone, not a direct line). The six points are where its head shows at the spot center just above the surface, 0.4 higher, and 0.3 to each side.
  - Using the spot's points rather than its eyes means it doesn't bob in and out of a watcher's sight at the bank's edge.
  - Stared at, it sinks until its head is 0.1 below the surface or it stands on the floor, and crouches (vanilla's synced crouch pose; the model lowers its head about a quarter block). In 2-deep water its head ends just under the surface.
  - Looked away from, it rises again.
- **SURGE:** it lunges when all of these hold:
  - nobody is staring;
  - a grabbable thing is within 4.5 blocks (horizontal), standing between 1 block below and 2.5 above the surface, not under water, in its line of sight;
  - the drowned is more than 100 degrees from where the victim faces (its back is turned).

  First the wind-up (0.4s, upright, a swim splash). Then the lunge: 0.3 blocks a tick, lying, rising out of the water and climbing the bank. It grabs when within 0.8 blocks (box to box). It gives up if the victim gets 7 blocks away or it is 4.5 blocks from its spot (so it leaves the water at most about 3.5 blocks), and at the 2s limit (a fence, a bank too high).
- **Hunting swimmers (HUNT)** (owner, 2026-12-01: free-swimming drowned "don't feel like their vanilla equivalent"; they did nothing to a swimmer and swam off when hit):
  - **Who:** anything grabbable that is in the water with it: afloat or under water (`DrownedMind.afloat`: in water and not standing on the floor with its head out, so wading at the edge is still the lurker's game). Players from 32 blocks (vanilla drowned: 35, any player in water, day or night), passive mobs from 16, in its line of sight, by vanilla's combat rules (sneaking and invisibility shorten the range as for any monster).
  - **When:** once a second (per-drowned offset) while it is idle, traveling, or lurking, with a player within 32 blocks and not warded off. Day and night. A stare doesn't stop it.
  - **The tell:** 0.5s upright, turning to the victim, a gurgle (the drowned's water ambient, pitched up).
  - **The chase:** the victim becomes its vanilla target, so vanilla's own melee chase goal paths to them and raises its arms. In water the mind sets its speed: 0.16 blocks a tick, reached over a second, straight at a victim it can see and along vanilla's path otherwise. On land vanilla walks it (at the crawl's -40%).
  - **The grab:** within 1.0 block (box to box; vanilla's melee reach is 0.83, so it grabs before the chase goal can hit), then DRAG as from a lunge: the deepest water nearby, the grip, others joining. Drowned hunting the same victim take the other legs.
  - **Giving up:** the victim out of the water for 2s (then it rests and looks for a lurk spot near them, the usual way), 40 blocks away, no longer grabbable (creative, in a boat, held by another), or the 30s limit (that counts against the victim, as a timed-out lunge does). No new hunt for 3-5s after one ends.
  - **Hit by someone in the water with it** (idle, traveling, lurking, or winding up): it hunts them instead of backing off. Hit from dry land it still backs off.
- **Boats** (owner, 2026-12-05: "they fully ignore you on a boat"):
  - **Who:** a player it could hold, riding a boat or raft that is on the water, found by the same once-a-second look as swimmers (32 blocks, in its sight, day and night). Not passive mobs in boats, not empty boats, not a boat on land, and not at all with the `mobGriefing` rule off.
  - **The chase:** as for a swimmer (the tell, 0.16 blocks a tick), aimed at the hull. Out of the water, or with the rider out of sight, it follows vanilla's path to the hull, searched again on vanilla MeleeAttackGoal's interval (every 4-10 ticks, and only when the boat has moved a block or the last path ended; `BOAT_REPATH_TICKS`). A rowed boat does about 0.4, so a boat that keeps moving gets away; the hunt's 30s limit and "two failed hunts, then 30s alone" apply.
  - **The blows:** within reach of the hull (1.0 block, box to box) it waits 0.5s, then hits the hull every 1.25s: vanilla's "zombie pounding a wooden door" sound, its arm swing, and vanilla's own boat damage (`VehicleEntity.hurtServer`: the boat rocks, the rider's screen shows nothing). Each blow is 3 damage, a zombie's hit. A vanilla boat takes 10 x damage, breaks above 40 and mends 1 a tick, so the **fourth blow breaks it, 3.75s after the first** (`BoatBlowsTest`). Two drowned break it faster.
  - **The break:** vanilla's boat break (it drops its item, chest boats their contents), the "door breaks" sound, and the riders fall in. 0.75s later it may grab the player, as any swimmer: every drowned hunting that rider waits out the same beat, whoever broke the boat (the mind remembers the rider's boat and sees it gone). The beat is off vanilla's 0.5s item pickup delay, so the rider picking the boat's item back up and the grab are separate ticks (see "Cost of a boat break"). A player who steps out of the boat on their own is hunted as a swimmer at once, with no beat.
  - **It never hits the rider:** while its victim is in a boat it has no vanilla attack target.
  - **Getting away:** row off, kill it or hit it (hits don't stop a hunt), or get the boat onto land.
  - Trace: `python3 tools/report.py mobs boatHunt`.
  - **Cost of a boat break** (owner's playtest, 2026-12-07: "lagged for just a moment on drowned breaking boats"). Measured, server and client apart:
    - **Server, where the cost is.** Our mind is cheap at the break: a blow is 0.06 ms; no searches, re-paths or packet bursts. The cost is vanilla's, mostly the first time in a session (cold code): the killing blow with a rider aboard (the rider's dismount search, the item drop), the rider picking up the boat's item 10 ticks later (vanilla's `inventory_changed` criteria over every recipe advancement, recipe unlocks, the advancement tree's visibility pass and its update packets), and the grab (Ankle Biter granted). `python3 tools/report.py mobs boatDestroyParts` (table below).
    - **Spread over ticks, not stacked:** a beat equal to vanilla's 10-tick pickup delay puts the grab and the pickup on one tick (measured 67 ms, then 41 ms), and a beat only the breaker waits out lets another drowned grab on the break's own tick (break, grab and grant together: 61.5 ms). So every drowned waits 15 ticks: break, pickup and grab are three ticks, 42, 33 and 17 ms the first time in a cold test server, under 10 ms each once warm (`boatBreakCost`).
    - **Client:** frames stay at 2-20 ms through the break; one 42-56 ms frame the first time only (the recipe and advancement toasts and the first held-player pose), none after. The owner's shaders aren't in the test client, so that part is a floor.
    - Check: `boatBreakIsOneBeatForEveryDrownedAndCheap` (below); per-tick numbers: `python3 tools/report.py mobs boatBreakCost`; the client split: client part `boatlag`.

<!-- report:drowned-boat-destroy-parts -->
Oak boats on the pit, a fresh survival rider for each, 25 rounds; ms on the server thread (a tick has 50 ms).

| Part | First (cold) | Median after | Worst after |
|---|---|---|---|
| A blow that doesn't break it | 6.02 | 0.04 | 0.15 |
| Boat killed, rider aboard (the rider gets off) | 5.69 | 0.29 | 0.67 |
| Boat item dropped | 0.26 | 0.07 | 0.15 |
| Whole break (the killing blow: all three) | 0.95 | 0.44 | 1.14 |
| Rider picks up the boat's item (vanilla: inventory_changed criteria, recipe unlocks) | 33.33 | 4.46 | 51.15 |
| Rider grabbed: starts riding a drowned (Ankle Biter granted) | 3.04 | 0.38 | 0.58 |
<!-- /report:drowned-boat-destroy-parts -->

- **Grabbable (D4, B18):** players and passive mobs (animals, villagers) that can drown, by vanilla's combat rules (above). Nothing invisible, riding, or ridden.
- **DRAG:**
  - The victim rides the drowned ([grip-and-poses.md](grip-and-poses.md#why-the-victim-rides-the-drowned)), held by the ankles in front of it ([grip-and-poses.md](grip-and-poses.md#held-by-the-ankles)).
  - It moves backwards: faces away from the deepest water nearby and moves toward it (0.07 blocks a tick in water, 0.06 crawling on land), sinking to the floor.
  - Deepest water: columns every 2 blocks in a 21 x 21 square, depth measured to 24 blocks. Re-searched each time it arrives; when nothing is deeper it stays put and looks again after 10 ticks.
  - Upright in water, lying (crawling back) on land.
  - Its small hits and the grip: see [grip-and-poses.md](grip-and-poses.md#the-grip).
- **Breaking free (D3, B19):**
  - Hits from anyone with an attacker (the victim, a friend, an arrow: B18) loosen the grip.
  - At 0 it lets go and recoils (pushed 0.5 a tick away from the victim; the victim nudged up 0.3), backs off (RETREAT), then looks for a new spot (not the one it just used).
  - A Riptide trident released by its victim (charged, in water or rain) frees them outright and launches them the vanilla way (`TridentRiptideMixin`, both sides).
  - Respiration, Water Breathing, and Conduit Power only buy time (vanilla).
- **Hit with no victim** (idle, traveling, lurking, winding up): by someone in the water with it, it hunts them (above); otherwise, found out, it backs off (RETREAT) and then finds another spot, not this one. Mid-lunge or mid-hunt it carries on.
- **Ending a drag otherwise:** a drowned that dies lets go. A victim that leaves another way (ender pearl, commands, death, logging out) or goes creative or spectator ends the drag; the drowned backs off.

## Player actions

What each state does when the player does something (`specs/mob-behavior.md` "Before building"). "Backs off" is RETREAT, then IDLE and a new spot.

| State | Walks away 40 blocks | Stands still 60s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out |
|---|---|---|---|---|---|---|---|
| IDLE | vanilla wandering | finds a spot within a second → TRAVEL | noticed at 80% range sneaking, about 2 blocks invisible | noticing needs no sight → TRAVEL | backs off | backs off | nothing to notice; vanilla |
| TRAVEL | spot over 20 blocks from them → IDLE, searches around them | arrives → LURK; can't reach → gives the spot up within seconds (30s at most) → another | out of noticing range → IDLE | keeps swimming | backs off, avoids that spot | backs off | nobody near → IDLE |
| LURK | follows along the shore (moves on every ~4s unseen once they're 10 blocks off); past 32 → IDLE | keeps lurking, drifts, dips; moves on about every 40s while unseen; lunges if they turn their back at the edge | sneaking doesn't hide a turned back | no line of sight: no lunge; unseen, it occasionally moves on | backs off, avoids that spot | backs off | nobody near → IDLE |
| SURGE | 7 blocks off → backs off | grabbed (DRAG), or the 2s limit → backs off | no effect | can't get over a fence or a 2-high bank: 2s → backs off; 2 timed-out lunges at one player → leaves them alone 30s | winding up: backs off; lunging: carries on | as melee | victim gone → backs off |
| HUNT | (not in the water any more: gives up after 2s) | on land: gives up after 2s → IDLE, then a lurk spot near them | sneaking shortens the range it notices from; once hunting it keeps on | out of sight it follows vanilla's path; walled off: the 30s limit, twice → leaves them alone 30s | carries on | carries on | victim gone → IDLE |
| DRAG | (held: can't) | the grip tightens to full in 10s; drowns them ([Death times](grip-and-poses.md#death-times)); lets go at the 60s limit | sneaking can't get them off | - | every hit loosens the grip; at 0 lets go, recoils, backs off | arrows count too | lets go, backs off |
| JOIN / HELP | (held: can't) | holds on beside the first; lets go when it does | - | - | counts toward the shared grip | as melee | lets go, backs off |
| RETREAT | 3s, then IDLE | 3s, then IDLE and a new spot | - | - | carries on backing off | as melee | 3s, then IDLE |
| WARDED | backs off until the scare wears off, then IDLE (a new spot, not the one it left) | as walks away | as walks away | as walks away | keeps backing off: the scare wins, as for every warded monster | as melee | the holder's avoid target dropped: IDLE |

| State | Goes creative or spectator | Leashes, boats, or pushes it | Walls off its target | A second player arrives | Day/night turns | Looks at it | Turns their back at the edge | Wards it (a Totem of Warding's pulse within 8, or a ward over it) |
|---|---|---|---|---|---|---|---|---|
| IDLE | creative still wakes it (never grabbed); spectator doesn't | can't be leashed (vanilla monster); in a boat it stays vanilla | - | lurks near the nearest one | lurks day and night | - | - | vanilla: the ward's goal runs it off like any zombie; it looks for no spot while warded |
| TRAVEL | spectators don't count → IDLE if nobody else | boat → IDLE; pushed: the path tries again | spot filled in → IDLE; path walled off → gives up the spot | keeps its spot while its player is within 20 | no change | - | - | WARDED (gurgles, swims off from the holder); the spot skipped |
| LURK | creative stares still sink it; never lunges at them | boat → IDLE; pushed 2.5 blocks off → swims back | spot filled in → IDLE, avoids it | one watcher keeps everyone safe; lunges at the nearest back turned | no change | sinks under, crouched; rises when looked away from | → SURGE (within 4.5 blocks, in sight, nobody staring) | WARDED; the spot skipped |
| SURGE | not grabbable → backs off at once | boat → IDLE | as "hides behind a wall" | someone staring during the wind-up sends it back under (LURK) | burns in daylight on land (vanilla) | during the wind-up: back under (LURK) | - | WARDED: the lunge is called off |
| HUNT | not grabbable → IDLE at once | victim climbs into a boat on the water: it goes for the boat (4 blows, then the grab); a boat on land: not grabbable → IDLE; itself in a boat → IDLE | as "hides behind a wall" | keeps its victim; another swimmer is hunted after | no change: hunts day and night | no effect | no effect | WARDED: the hunt is called off |
| DRAG | lets go at once, backs off | Riptide frees the victim outright | it backs over it (bumps up) | their hits count too (B18); other drowned join | no change | - | - | lets go at once (its helpers too), WARDED |
| JOIN / HELP | lets go, backs off | boat → IDLE | - | - | no change | - | - | lets go, WARDED |
| RETREAT | - | boat → IDLE | - | - | - | - | - | WARDED |
| WARDED | - | boat → IDLE | - | - | no change | - | - | a new pulse renews the scare; the scare over (the ward's goal stopped, the avoid target expired): IDLE, at most 10s |

One more column, for swimmers:

| State | Swims or dives within 32 blocks, in its sight |
|---|---|
| IDLE, TRAVEL, LURK | within a second: the tell, then HUNT (the same for a player in a boat on the water) |
| SURGE | winding up or lunging: carries on with its victim at the edge |
| HUNT | closes at 0.16 blocks a tick (a player swims 0.11, sprint-swims 0.28) and grabs within a block → DRAG |
| DRAG, JOIN, HELP | busy with its victim; drowned hunting the held one join in |
| RETREAT | 3s, then IDLE, then hunts again |
| WARDED | no hunt while the scare lasts |

Trace of the swimmer column: `python3 tools/report.py mobs swimmerHunt` (a player under water in the pit: the tell within a second, the chase, "its victim left the water" 2s after they climb out and a lurk spot instead, the hunt again when they jump back in, grabbed and dragged to the floor).

Trace of the "stands still by spots it can't reach" cell: `python3 tools/report.py mobs unreachableSpot` (a drowned in the walled-off pit; it gives its first spot up 7-8s after setting off, mostly spent swimming to the wall, with "can't reach its spot", and picks another).

## Restless lurking

Owner: "you have them fully parked in one position forever".

- **Unseen, it moves.** While nobody looks within 70 degrees of it (about the screen's edge; same points and sight test as the stare), it moves to another lurk spot:
  - with a 1-in-800 chance a tick (about every 40s);
  - or 1 in 80 (about every 4s) once its nearest player is more than 10 blocks from its spot, so it keeps up with someone walking along the shore.
  - The new spot is the usual search around that player, not the one it leaves, at most 16 blocks away. It goes under and swims there lying down. You notice it has moved when you look back.
- **Never quite still:** lurking, it drifts up to 0.15 blocks around its spot's center on two slow waves, and with a 1-in-600 chance a tick (about every 30s) dips under for 1-3s.
- Pinned drowned (test station, client shots; `pinTo`) go back to their pinned spot after anything that takes them off it; ones set lurking by tests (`lurkAt`) hold still.

## Cost (per drowned)

- Idle: a players-list lookup once a second (phase-spread).
- Seeking: one spot search a second at most (40 columns x up to 10 block reads; shore check only on qualifying columns).
- Traveling: one path per try, at most one a second after a failed try (a players-list lookup per tick).
- Lurking: one 16-block entity box query every 4 ticks. Per entity found: a dot product, a block raycast only for those looking its way, and a line-of-sight check only for grabbable entities within 4.5 blocks.
- Hunting: looking for a swimmer, once a second while idle, traveling, or lurking with a player near: vanilla's nearby-players lookup (a sight line per player in range), and one 16-block entity query for passive mobs when no player is in the water. Chasing: one sight line a tick, vanilla's path every few ticks.
- Dragging: the deep-water search (121 columns x up to 24 block reads) once per grab and per arrival; no entity queries.

## Numbers (all in `DrownedTuning`; builder's starting values, owner to playtest)

| | Value |
|---|---|
| Health / armor / knockback resistance (vanilla 20 / 2 / 0) | 60 / 6 / 0.6 |
| Crawl speed on land | -40% |
| Natural spawns past the cut cap | while fewer than 5 drowned within 48 blocks |
| Wakes (looks for a spot) with a player within | 32 blocks |
| Lurk spot | water exactly 2 deep, land within 3, 3-14 blocks from the player (best ~6) |
| Lurking: eyes above the surface | 0.12 |
| Sunk: head below the surface | 0.1, or on the floor and crouched |
| Stare cone / sense range | 25 degrees around 6 points / 16 blocks, every 4 ticks |
| Restless: moves when unseen (70 degrees) / following | 1 in 800 a tick (~40s) / 1 in 80 (~4s) past 10 blocks; new spot within 16 |
| Sway / dip | 0.15 blocks / 1 in 600 a tick for 1-3s |
| Hunts swimmers from (vanilla 35) | players 32 blocks, passive mobs 16, in sight, afloat or under water |
| Hunt speed in water (vanilla drowned about 0.05 sideways; a player swims 0.11, sprint-swims 0.28) | 0.16 a tick, reached over 1s |
| Hunt grab reach / gives up | 1.0 / 40 blocks away, or the victim 2s out of the water |
| Blows on a boat (vanilla zombie hit: 3 damage every 1s; a boat breaks above 4 damage's worth, mending 0.1 a tick) | 3 damage every 1.25s, the first 0.5s after reaching it; the 4th breaks it (3.75s); 0.75s more before any drowned grabs (vanilla's item pickup delay: 0.5s) |
| Surge reach | 4.5 blocks; victim between 1 below and 2.5 above the surface |
| Back turned | drowned more than 100 degrees from the victim's facing |
| Lunge speed / grab reach / leaves the water up to | 0.3 a tick / 0.8 / ~3.5 blocks |
| Drag speed (water / land) | 0.07 / 0.06 a tick |
| Deep water search | 21 x 21 blocks every 2nd column, 24 deep |
| Small hits | 1/50 a tick, 2 damage, 45 air at grip 50 or less; up to 1/10, 4 damage, 90 air at grip 100 |
| Grip | starts 50, free at 0, rises 0.25 a tick (+50% per extra holder) |
| Per hit (loosens) | 6 + 3 x damage; axe x1.5; Impaling +12/level; Knockback +10/level; divided by 1 + 0.6 per extra holder; Riptide frees outright |
| Extra holders | up to 2 more, joining from 16 blocks; drag 35% faster per extra |
| Recoil / victim lift | 0.5 / 0.3 a tick |
| Buried treasure trident | 10% per chest |
| Limits: travel / lunge / hunt / drag and hold / join / back off / warded off | 30s / 2s / 30s (then none for 3-5s) / 60s / 10s / 3s / 10s |
| Beats: setting off / wind-up / hunt / joining / backing off / warded off | 0.5s / 0.4s / 0.5s / 0.25s / 0.5s / 0.5s |
| Can't get there | 3 failed paths 1s apart (or 2s without reaching the next path point); the spot skipped 1 min |
| Lunges or hunts at one victim that time out before it leaves them alone | 2, then 30s |
| Pushed off its spot (lurking) before it swims back | 2.5 blocks |
| Turning | 20 degrees a tick |
| Backing off | up to 8 blocks away |

Time to drown with nobody fighting: see [Death times](grip-and-poses.md#death-times) (about 8.5s unarmored with one drowned).

## Builder's choices (the owner may want to change these)

1. **The victim rides the drowned** ([grip-and-poses.md](grip-and-poses.md#why-the-victim-rides-the-drowned)), and sneaking can't get you off. The only ways out are the grip meter, Riptide, its death, or ender pearls/commands.
2. **When it leaves the water:** only to reach a victim at the edge (about 3.5 blocks from its spot at most), then it crawls back dragging them; a hunt follows a swimmer who climbs out for at most 2s. Otherwise it stays in the water while a player is near; vanilla's own behavior (daytime "back to water", swimming up) runs when nobody is.
3. **Someone staring keeps everyone safe:** while anything is staring at it, it won't surge at anyone (`WATCHED_BLOCKS_SURGE`). "Watch the water for your friend."
4. **Passive mobs count as watchers too** (B18): a cow looking at it makes it sink, a cow with its back turned gets grabbed. Creative players' stares count (so the owner can try the sinking); creative players are never grabbed (they can't drown).
5. **Sunk = on the floor and crouched** in 2-deep water: a standing drowned is 1.95 tall and 2-deep water's surface is 1.89 above the floor, so standing alone leaves its scalp at the surface. The crouch is the vanilla pose (its hitbox doesn't change).
6. **It lurks day and night** (vanilla drowned are only aggressive at night or when you're in water). In daylight a drowned that comes up the bank burns (vanilla).
7. **Tridents:** none at spawn; one it picks up is held, never thrown. Spawner drowned keep vanilla tridents.
8. **Hit with no victim from dry land, it backs off and moves to another spot** (no free hits on a sitting target), rather than charging; mid-lunge it carries on. Hit by someone in the water with it, it hunts them.
9. **Hits are a chance per tick, not a timer** (B19).
10. Spectators don't wake drowned, stare, or get grabbed.
11. The mind (spot, grip) isn't saved; a reloaded drowned looks for a spot again and lets go of anything riding it.
12. Lying uses vanilla's swimming flag, so a lying drowned is silent to sculk (no step vibrations) and its hitbox stays upright-sized while it crawls.
13. **The danger starts counting at grip 50**, not 0, so a fresh grab has the start values. Hitting it below 50 doesn't make its hits weaker than the start values, but brings it closer to letting go.
14. **Extra holders make it harder both ways:** the grip rises faster and your hits count for less, and the extras add their own hits. Fists can't beat two holders alone.
15. **Axes x1.5, not x2:** a fresh grab still needs two axe hits (with x2, one axe hit from 50 would free you at once).
16. **The extras hold the sides of the feet, not the vehicle slot:** the riding hold has room for one vehicle, so only the first drowned moves the victim; the extras follow it.
17. **Meters show for creative players and spectators too** (it's a debug and playtest view behind a rule that's off by default).
18. **The lunge has a 0.4s wind-up** (it comes up and turns, with a splash), and a stare during it sends it back under: a tell you can hear with your back turned, and the peekaboo still works at the last moment.
19. **Two lunges that can't reach a player** (behind a fence, up a high bank) and it leaves that player alone for 30s, instead of hopping at the fence until they leave.
20. **Sneaking players are noticed at 80% of the range, invisible ones only within about 2 blocks** (vanilla's visibility rule); sneaking doesn't hide a turned back at the edge.
21. **Every hold ends by 60s**, past every death time, so a victim it can't drown (Water Breathing and Resistance, say) is eventually let go.
22. **After letting go, missing, or being hit it backs off for 3s** under the water before it lurks again, instead of turning straight around.
23. **Boats: players only, the boat is broken (not tipped or dragged under), and the rider is never hit.** Passive mobs in boats are left alone so a parked villager boat isn't wrecked. It respects `mobGriefing`. A lurking drowned still doesn't lunge at someone in a boat; this is the hunt only.

## Not vanilla, and why

- **The hunt's speed in water** is set by the mind (velocity toward the victim, or toward the next node of vanilla's path when it can't see them): vanilla's drowned swim control pushes sideways by the distance to the next path node times 0.005, about 0.05 blocks a tick, which never catches a swimmer (vanilla drowned are a threat through tridents, which ours don't throw). Targeting, pathing, and the walk on land are vanilla's (`setTarget` and its melee chase goal).
- **Lurk spots (`LurkSpots.find`) are random columns around the player, not `DefaultRandomPos`/`LandRandomPos`:** vanilla's helpers sample around the mob, try 10 times and keep the best pathfinding value; a lurk spot is around the player, needs an exact water shape few columns have (40 tries) and is scored by distance to the player. Vanilla drowned's own water finder (`DrownedGoToWaterGoal.getWaterPos`) is the same kind of hand-rolled random offsets. None of them checks reachability; `Travel` (with `Attempts`) does. (lint `random-spot`)
- **Rising over a ledge** (`DrownedMixin`, `travelInWater` TAIL): the move control steers to the next path node's height, which at a pit's lip is exactly the ledge's top, so a drowned swimming into it eased up from below and hovered indefinitely with its feet a hair under the lip. Vanilla's fix (`LivingEntity#jumpOutOfFluid`) fires only with open air above, and vanilla drowned skip it while swimming. So: blocked sideways, heading level or up, room above: it drifts up slightly.
- **The deepest-water search** is a fixed grid of columns (`BlockPos.betweenClosed`) measuring depth: vanilla has no "deepest water nearby" search.
- **Steering by velocity** while lurking, lunging, dragging, and holding on (a spring at the spot, the lunge, backing away while facing the victim): vanilla's move control can't hold a float height or move backwards. Traveling and backing off use vanilla's path navigation; turning still goes through `Mth.approachDegrees` and the look control.
