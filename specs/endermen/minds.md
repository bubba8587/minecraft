<!-- dte:C1,A4 -->
# Endermen: the caretaker's mind

Part of the [Reworked Mobs: endermen spec](README.md). The rules every mind follows: [mob behaviour](../mob-behavior.md). What the jobs take and where blocks go: [how it's built](how-its-built.md#jobs-endermanjobgoal-endermanwork); cairn builders: [spawning](spawning.md#builders-set-blocks-down); the vigil: [vigil and hostility](vigil-and-hostility.md#vigil-owner); the trade's own table: [trading](trading.md#player-actions).

Every caretaker runs one mind, `enderman/EndermanMind` on `Phases` (`enderman`), ticked from `mixin/EndermanMixin` every server AI tick; `EndermanJobGoal` (priority 6, holding movement, jumping and gaze) finds its jobs and carries them out. The mind isn't saved: after a reload it starts IDLE and finds a job again (vanilla saves the carried block).

## Player actions

What each state does when the player does something (`specs/mob-behavior.md` "Before building"). Endermen work for the land and their cairn, not against the player, so most cells are "no change"; vanilla's enderman rules (eye contact, being hit, arrows, water, daylight) stay. "Angry" is vanilla's anger: it drops what it was doing (IDLE, keeping any block) and fights; near a cairn every caretaker within 24 turns too (E4, [hostility](vigil-and-hostility.md#hostility-e4)).

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out |
|---|---|---|---|---|---|---|---|
| IDLE | no change (vanilla wandering); far off it despawns as vanilla, a held block with it | finds a job within 1-1.5 s if one is near | no effect (endermen don't listen) | no effect | angry | vanilla: the arrow misses, it teleports away; no anger | no change |
| TAKE, TRAMPLE, DELIVER, SET_DOWN | no change: jobs don't depend on players; each ends in 30 s at most | no change | no effect | no effect | angry (the job is dropped, the block kept) | dodges by teleporting (vanilla); 20+ blocks off, it teleports back within reach | no change |
| HOLD (carrying, nowhere to put it) | keeps looking; after 10 s it leaves with the block | same | no effect | no effect | angry; afterwards it looks again for where its block goes | dodges, looks again from where it lands | no change |
| VIGIL | keeps vigil 60 s, then looks for work (most likely its place again) | same | no effect | no effect | angry | dodges, walks or teleports back to its place | no change |
| LEAVE | vanishes 3-8 s after teleporting away | same | no effect | no effect | angry: it stays, holding its block (IDLE) | dodges; still vanishes on time | no change |
| TRADE (staring at an offer) | takes the item when its stare is over, and vanishes | it came because nobody was near; keeps staring and takes the item on time (the player may watch) | no effect | no effect | the stare breaks off: angry; the item stays and the trade waits for quiet again | dodges; 4+ blocks from the pad the stare breaks off, the item stays | no change |

| State | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night turns | Looks at it | Stands where its block goes | Breaks a cairn block / wards the cairn |
|---|---|---|---|---|---|---|---|---|
| IDLE | no change; creative hits and stares don't anger it (vanilla) | can't be leashed (a monster); in a boat or cart it does no jobs; water hurts it and it teleports (vanilla) | - | no change | by day under open sky it leaves (about 20 s), any block with it; named, angry or riding ones stay | angry (vanilla) | - | breaking within 24: angry; inside a ward it judges nothing, so finds no job there |
| TAKE, TRAMPLE, DELIVER, SET_DOWN | no change | riding: IDLE; water: vanilla teleport (the job goes on from where it lands, or is dropped if it floats); pushed: its path tries again | its path gets no closer: it teleports to a standing spot within reach; none: it gives the spot up for 60 s (IDLE, its block goes elsewhere); can't step onto farmland for 2 s: a failed try | no change | by day it may leave mid-job | ignores it (busy, E4) | never places into anyone: tries 3 times 0.5 s apart beside them, then gives the spot up for 60 s; its block goes to another spot, is set down by its cairn, or is held | breaking: angry; a ward: its cairn wants nothing from it any more, so a builder holds its block (HOLD) |
| HOLD | no change | riding: IDLE (kept: holds its block) | - | no change | by day it may leave early | angry (not work) | - | breaking: angry; a ward is often why it holds: it leaves after 10 s |
| VIGIL | no change | riding: IDLE; pushed off its place: walks back | its place walled off: teleports near it; none: gives that place up for 60 s | no change | by day under open sky it leaves | angry (a vigil isn't work) | it stands as near its place as it gets | breaking: angry, and the vigil breaks within a second (the cairn isn't whole) |
| LEAVE | no change | riding: IDLE, holding its block | - | no change | - | ignores it (busy) | - | breaking: angry, stays holding its block |
| TRADE | no change (a creative hit only knocks it back; knocked 4 blocks off, the stare breaks) | riding: IDLE; pushed 4 blocks off: the stare breaks off | - | no change | by day under open sky it may leave mid-stare (the trade waits for quiet again) | ignores it (busy, E4) | - | breaking: angry, the stare breaks off; a ward over its pad: the stare breaks off at once (IDLE, it walks off), the item stays |

A name tag keeps an enderman (as do a lead and riding): it never holds-then-leaves; it keeps its block in IDLE until a spot turns up.

## States (the `Phases` builder in words)

Numbers in `EndermanTuning`; limits drawn from the enderman's own random.

| State | What it does | Limit, then | Beat on entry | Re-checks every tick |
|---|---|---|---|---|
| IDLE | vanilla wandering; a job search every 20-30 ticks (spread over endermen), and right after a job once its beat ends | none (resting; a kept enderman holds its block here) | 0.5 s: stands and looks back at the spot it left | - |
| TAKE | walks to a block that doesn't belong and takes it | 30 s → IDLE, the spot skipped 60 s | 0.5 s: stands and turns its head to the job | the block still doesn't belong (on arrival); the path (below) |
| TRAMPLE | walks onto farmland and jumps until it is dirt | 30 s → IDLE, skipped | 0.5 s | the farmland is still there; the path |
| DELIVER | carries its block to a spot that needs it and puts it in | 30 s → IDLE, skipped | 0.5 s | the spot still needs it; nobody stands in it; the path |
| SET_DOWN | sets a cairn block that can't go in yet down by its cairn | 30 s → IDLE, skipped | 0.5 s | the ground is still free; the path |
| HOLD | carrying with nowhere to put it: wanders, looks again each search | then after 10 s → LEAVE | - | (searches) |
| VIGIL | walks to its place in the ring round a complete cairn and stares at it | then after 60 s → IDLE | 0.5 s | its cairn still whole (every second); its place (the path) |
| LEAVE | teleports away from its cairn with its block, then waits | then after 3.5-8.5 s → GONE | 0.5 s: stands with its block | kept (named, leashed, riding): IDLE instead |
| GONE | vanishes in portal particles, its block with it | none (removed on entering) | - | - |
| TRADE | stands by a trade pad staring at the offered item; the trade takes the item when the stare is over ([trading](trading.md#how-its-built)) | 6 s → IDLE (the stare is off) | - | within 4 of the pad; its pad not warded |

Every state but IDLE and GONE also ends (to IDLE, keeping the block) when the enderman has a target (angry), rides something, or mob griefing is off (TRADE excepted); and a job the goal is pulled from (vanilla's float goal in water, an attack) ends in IDLE.

**Carrying a block, in order** (each spot an enderman gave up on is passed over):
1. a spot that needs it: the lowest placeable missing block of its home cairn or a cairn within 48, nearest first; else a remembered hole within 32; else a hole found by its search → DELIVER;
2. else a cairn that wants its block (its home first) or, for an End block, a cairn built of it: a set-down spot by that cairn → SET_DOWN;
3. else HOLD, then LEAVE. A kept enderman stays IDLE holding it.

**Empty-handed:** a block or farmland found by its search (a set-down cairn block counts only if it has a spot for it it hasn't given up on) → TAKE or TRAMPLE; else a 1-in-4 errand round a random land spot → TAKE or TRAMPLE; else a complete cairn (its home first, else the nearest within 64) → VIGIL.

**Can't get there (`shared/ai/Travel`, rule 4):**
- One path per try; a partial path is followed only while it ends at least 2 blocks closer. A try fails when no path gets closer, a full path ends short, or it hasn't reached its next path point for 2 s. In the air (after a jump or a teleport) it waits to land.
- A failed try, or a job 20+ blocks off, teleports it to a free standing spot within reach: up to 3 blocks to each side and above the job and 6 below, eyes within 4 of the block, on the cairn or a tree's canopy for high blocks, never in the job's own cell.
- No such spot: it gives the spot up now (skipped 60 s). 3 failed tries in a row (0.5 s apart when the spot itself is blocked) also give it up.
- So a walled-off spot is given up in about 2 s (trace below), never later than the 30 s limit.

**Turning:** through vanilla's look control only: toward the job during the beat and while it works, toward its cairn on vigil (slowly), toward the item while it stares.

## Not vanilla, and why

- **Set-down spots** (`EndermanJobGoal.setDownSpot`) are random angles on a ring round the cairn: vanilla's random spots (`LandRandomPos`) are round the mob, and the spot must be outside the design, off the trade pad and within 4 of the cairn's height. (lint `random-spot`)
- **Vigil places** sit at an angle fixed by the enderman's id (golden angle), so the ring spreads out and each keeps its place.
- **Standing spots within reach** check every cell of a 7 x 10 x 7 box (`BlockPos.betweenClosed`) and pick one at random: the reach test needs every candidate, and a random pick keeps endermen from piling onto the same spot.
- **Job searches** visit every column within 5 nearest first (`BlockPos.withinBoxByManhattanDistance`) plus 16 random columns (`BlockPos.randomBetweenClosed`), and read each column top down against the target world: vanilla's block searches match a block type or tag, not "differs from how it generated".
- **Job searches keep a next-due tick** rather than `Every`: the goal's `canUse` runs every other tick, so an exact-tick test misses every due tick with an odd offset; and right after a job the next search comes when its beat ends.
- **Trampling's last step** goes straight onto the farmland through the move control: vanilla's paths end beside their goal (within one block), and trampling needs standing on it.
- **The hole sweep** reads every column of one chunk a second (it needs them all); chunks go nearest first by `withinBoxByManhattanDistance`.
- **The ripple** sorts each chunk's columns, and the chunks by their nearest column, by true distance once per ripple (`betweenClosed`, then a sort), so it widens as a circle; vanilla's nearest-first orders are Manhattan (a diamond) or a square spiral. It works a bounded wave of chunks at a time (`ripple-and-pulse.md`, "Cost, any size"): vanilla has no budgeted area-edit system to use.

## Tests

- Milestone `EndermanMindsGameTest` (each in its own night environment, chunks round the field kept loaded):
  - `builderWithNowhereToPutItsBlockLeaves`: its cairn warded, a builder can neither put its block in nor set it down; it holds it, leaves, and is gone within its limits added up (about 21 s), never setting it down.
  - `builderWalledOffFromItsSpotGivesUp`: glass fills every open cell within 6 of the spot; it gives the spot up within 10 s (about 2 s), sets its block down by the cairn and doesn't take it back.
  - `playerStandingWhereTheBlockGoesIsSkipped`: a survival player stands on a half-built cairn where its block goes; it never puts it inside them, gives the spot up, and its block goes elsewhere.
- Milestone `CairnTradeGameTest`: `hittingTheStaringEndermanCallsTheTradeOff`, `answerForATakenPadLiesBesideIt` ([trading](trading.md#player-actions)).
- Trace `MobsReports.endermanWalledOff` (`python3 tools/report.py mobs endermanWalledOff`): the walled-off scene below.

<!-- report:enderman-walled-off -->
A caretaker carrying the purpur pillar for a cairn spot two above its base, with glass filling every open cell within 6 of the spot; it starts about 10 blocks off (test x 3.5, z 3.5). Night; every 20 ticks.

| Tick | Mind | Running goals | Where (test coords) | Target | To player | Path |
|---|---|---|---|---|---|---|
| 0 | enderman DELIVER for 0 ticks (settling) / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) |  | 3.5 1.0 3.5 | - | - | done |
| 20 | enderman DELIVER for 20 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) | EndermanJobGoal | 4.7 1.0 4.7 | - | - | moving |
| 40 | enderman DELIVER for 40 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) | EndermanJobGoal | 5.5 1.0 8.3 | - | - | done |
| 60 | enderman SET_DOWN for 10 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) | EndermanJobGoal | 5.5 1.0 8.5 | - | - | done |
| 80 | enderman SET_DOWN for 30 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) | EndermanJobGoal | 5.5 1.0 5.0 | - | - | moving |
| 100 | enderman SET_DOWN for 50 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) | EndermanJobGoal | 5.9 1.0 1.1 | - | - | moving |
| 120 | enderman SET_DOWN for 70 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) | EndermanJobGoal | 9.6 -2.0 -5.5 | - | - | done |
| 140 | enderman IDLE for 20 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) / t120 SET_DOWN->IDLE (set purpur_pillar down) |  | 9.6 -2.0 -5.5 | - | - | done |
| 160 | enderman IDLE for 40 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) / t120 SET_DOWN->IDLE (set purpur_pillar down) |  | 9.6 -2.0 -5.5 | - | - | done |
| 180 | enderman IDLE for 60 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) / t120 SET_DOWN->IDLE (set purpur_pillar down) |  | 9.6 -2.0 -5.5 | - | - | done |
| 200 | enderman IDLE for 80 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) / t120 SET_DOWN->IDLE (set purpur_pillar down) |  | 9.6 -2.0 -5.5 | - | - | done |
| 220 | enderman IDLE for 100 ticks / t0 IDLE->DELIVER (test: carries its block to the walled-off spot) / t40 DELIVER->IDLE (nowhere to stand within reach (stuck)) / t50 IDLE->SET_DOWN (sets purpur_pillar down by its cairn) / t120 SET_DOWN->IDLE (set purpur_pillar down) |  | 9.6 -2.0 -5.5 | - | - | done |
<!-- /report:enderman-walled-off -->
