<!-- dte:C1,B17,B21 -->
# Monster camps: camp member minds

Part of the [Reworked Mobs: monster camps spec](README.md). The rules every mind follows: [mob behaviour](../mob-behavior.md). The patrol mind is in [patrols](patrols.md#the-patrol-mind).

Every camp member (`CAMP_TAG`, with a home) runs one mind, `camp/CampMemberMind` on `Phases`, ticked from `mixin/CampMemberMixin`. A **surface member** (no post, or floor 0: the clearing, single-room camps, Nether outposts) is leashed to the camp (owner: past 32 blocks it walks home). A **floor guard** (floor 1 and below) and the leader keep to their floor (owner: they follow the player down, never up; [dungeons](dungeons.md)).

## Player-action table: surface member

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night turns | Wards it (a Totem of Warding's pulse within 8, or a ward over it) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **HOME** (at its post) | Chases while it sees the player in its follow range (vanilla); 32 blocks from home it lets go: WALKING_HOME | Attacks once it sees the player in its follow range (vanilla) | Vanilla: needs sight to pick a target, drops one unseen 3 s | Vanilla: paths round, or drops the target unseen 3 s | Attacker inside its home: vanilla's hurt-by, it fights. From outside its home, with no target: FIGHTING_BACK | As melee (the shooter) | Its target is gone: idles | Vanilla drops the target | Vanilla (monsters can't be leashed; it rides a boat, swims); taken past 32 from home: WALKING_HOME | Vanilla attack goal | Vanilla nearest target | By day, no target: shelters; with one it chases into the sun and burns (owner) | The ward's goal runs it off (vanilla goals outranked); the mind waits while it does; then, past 32 from home: WALKING_HOME |
| **WALKING_HOME** | Ignores, walks on; inside its home: HOME | Ignores; home: HOME | Ignores | Ignores | FIGHTING_BACK | FIGHTING_BACK (a shooter past its follow range: the beat, then it lets go) | No change | No change (a creative player's hit doesn't count, as vanilla) | In a boat: STRANDED (monsters can't be leashed); water: swims home, or STRANDED once no closer | Home walled off: no closer for 5 s: STRANDED | Ignores both; whoever hits it: FIGHTING_BACK | By day in shade its paths stop at the sun: STRANDED in the shade; in the open it walks home, burning | Its walk home pauses while the ward's goal has its legs (its limit still runs); then it walks on |
| **FIGHTING_BACK** | Chases until past its follow range (zombie 35, skeleton 16): WALKING_HOME | Fights for up to 10 s: WALKING_HOME | 3 s unseen: WALKING_HOME | Paths round; 3 s unseen: WALKING_HOME | Keeps fighting (the latest hitter is its foe) | As melee | WALKING_HOME | WALKING_HOME | Fights from where it is (vanilla attack goal) until its limit | As hides | Keeps its foe; a hit from the other makes that one its foe | Chases into the sun (it has a target) and burns | Runs off (the ward's goal outranks its attack goal); the mind waits; its limit still runs |
| **STRANDED** (gave up on home for 30 s) | No leash: vanilla targeting; after 30 s HOME, and still past 32: WALKING_HOME | Attacks once it sees the player in its follow range | Vanilla | Vanilla | FIGHTING_BACK (outside its home vanilla's hurt-by won't answer) | As melee | Idles | Ignores (vanilla) | Still held: each retry after 30 s ends in STRANDED again | Stays; retries after 30 s | Vanilla | By day it shelters where it is; retries home at the next try | Runs off; then as before |

## Player-action table: floor guard and leader

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night turns | Wards it (a Totem of Warding's pulse within 8, or a ward over it) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **HOME** | Chases up to 10 blocks past its floor (down to lower floors always): past that it lets go once, walks back and holds 10 s; a player it can see past its leash is never its target, however long they stand there; outside its walk area with no target: WALKING_HOME | Attacks a player in its sight area (vanilla) | Vanilla | Vanilla | In its sight area: vanilla's hurt-by, it fights. From past its leash: looks at the attacker for 1 s and holds its post; during the 10 s hold, a hit from within its leash starts the chase again | As melee | Idles | Vanilla drops the target | Vanilla; knocked out of its walk area: WALKING_HOME | Vanilla: paths round within its leash, or gives up | Vanilla, inside its sight area | Underground: no change | Runs off or walks out of the ward; the mind waits while it does; then, outside its walk area: WALKING_HOME |
| **WALKING_HOME** (to its room's spot) | Ignores players past its leash, and during the hold anyone off its floor; back in reach: HOME | A player in its sight area becomes its target: HOME | Vanilla | Vanilla | In its sight area: it fights (HOME); beyond: looks, walks on | As melee | No change | No change | In a boat: STRANDED | Its room walled off: no closer for 5 s: STRANDED | As HOME | No change | Its walk pauses while the ward's goal has its legs; then it walks on (a room inside a ward can't be walked into: STRANDED) |
| **STRANDED** | As HOME, but no walking back for 30 s; then HOME | As HOME | Vanilla | Vanilla | As HOME | As melee | Idles | Vanilla | Still held: STRANDED again at the next try | Stays; retries after 30 s | As HOME | No change | Runs off; then as before |

Only players count as attackers: a campmate's stray arrow never starts a fight back (vanilla's hurt-by still answers inside the home).

Warded (`specs/mob-behavior.md` rule 10): camp members are vanilla zombies, skeletons and the like, which a Totem of Warding moves with its flee or walk-out goal; while that goal has their legs (`sense/Warded.mover`) the mind skips its whole tick (no walk home, no leash or floor check, no fight back), so it never takes the path back from the ward. Hits taken meanwhile are answered once the goal lets go.

## States (the `Phases` builder in words)

Numbers in `CampTuning`.

- **HOME:** open-ended (at its post: its vanilla goals guard, stroll, take shade and fight). Leaves for WALKING_HOME when, checked every 10 ticks, a surface member is more than `LEASH_RANGE` (32) from its home spot (unless it gave up on home in the last 30 s, `Attempts`), or a floor guard has no target and stands outside its walk area. A floor guard whose target, or itself, is past `CHASE_LEASH` (10) blocks from its walk area drops the target and, outside its walk area, goes to WALKING_HOME and holds for `LET_GO_HOLD_TICKS` (200): no new chase unless hit from within its leash. Checked every tick; the target is refused through vanilla's own test ("Whom it may target", below), so vanilla doesn't pick the same player again. A player's hit that vanilla's hurt-by won't answer (the attacker outside the mob's home, the mob with no target) sends a surface member to FIGHTING_BACK; a guard looks at the attacker for `GLARE_TICKS` (20).
- **WALKING_HOME:** limit `WALK_HOME_TICKS` (1200, 60 s) → STRANDED. Beat `LET_GO_BEAT` (10): it stops (navigation stopped, move control waiting) and turns toward home, looking level (not down at a room below it). Each tick: inside its home (guard: its walk area) → HOME; hit by a fair foe → FIGHTING_BACK (surface); a target in its sight area → HOME (guard); riding (a boat), or on a lead from a command, → STRANDED; a surface member clears any target. Every `WALK_HOME_REPATH` (20) ticks it renews its path to home (surface 1.1 speed, guards 1.0); a renewal at least `WALK_HOME_PROGRESS` (1 block) closer is progress, and `WALK_HOME_TRIES` (5) renewals in a row without progress or without a path (5 s) give up through `Attempts` → STRANDED.
- **FIGHTING_BACK** (surface members): limit `FIGHT_BACK_TICKS` (200, 10 s) → WALKING_HOME. Beat `FIGHT_BACK_BEAT` (10): it stops, turns to the attacker and groans (its ambient sound), then targets the attacker and its vanilla attack goal takes over (for brain mobs, piglin brutes, through the attack-target memory). Each tick: the foe (its target, else its attacker) is alive and in the level; a fair foe (`TargetingConditions.forCombat()` without sight, vanilla's hurt-by test: no creative or spectator players, no allies, not in peaceful); within its follow range; seen in the last `FIGHT_BACK_UNSEEN` (60) ticks. A failed check → WALKING_HOME with the reason. A new hit makes the latest hitter its foe; it doesn't restart the limit.
- **STRANDED:** limit `STRANDED_TICKS` (600, 30 s) → HOME, which sends it home again if it's still past the leash. No leash meanwhile: its vanilla goals run where it stands. A hit as in HOME.

The mind is not saved: a reload starts every member in HOME, as the old leash did.

## Whom it may target

One rule, asked through vanilla's own target test (`Mob.canAttack`, which every target goal, the nearest-player search and brain sensors go through; `CampMemberMind.mayTarget` from `mixin/CampMemberMixin`):

- **A floor guard or the leader** takes a target only inside its sight area (its floor and 10 blocks past it), and during the 10 s hold only inside its walk area.
- **A surface member** takes no target while WALKING_HOME (it ignores players until it is back); its fight back sets its attacker itself.
- The mind's own "is this a fair foe" test for a hit skips the rule, so a guard hit from past its leash still looks at the attacker and a surface member still fights back.

Owner playtest, 2026-12-01 ("it follows for 3 steps, stops and looks at the ground, follows again"): the mind used to clear such a target every 10 ticks while vanilla's nearest-player goal, which has no home check, picked the player again within half a second. After a chase, with the player back past the leash but in sight, the leader flipped between HOME and WALKING_HOME for as long as they stood there and never got back to its hall. Trace: `python3 tools/report.py mobs leaderLeash`.

## Not vanilla, and why

- Vanilla's `HurtByTargetGoal` refuses an attacker outside the mob's home (`TargetGoal.canAttack` checks `isWithinHome`), so a camp mob hit from beyond its camp would never answer; the mind answers those hits itself (rule 3 of [mob behaviour](../mob-behavior.md)). Vanilla's nearest-target goal has no home check, so the area is applied one level down, in `Mob.canAttack` ("Whom it may target").
- Goal-based mobs have no walk-home goal with a give-up (vanilla's `MoveTowardsRestrictionGoal` has no limit, and zombies don't carry it), so the walk home is the mind's, on the navigation, with `Attempts` for can't-get-there.

## Builder's choices

- **(builder)** A surface member hit from outside its home (shot from beyond the clearing) now fights back, where before it ignored the hit; tower lookouts too, so one shot from far off may climb down and chase for up to 10 s.
- **(builder)** A fight back lasts at most 10 s; a player who keeps hitting gets a fresh one, with its beat, after each.
- **(builder)** A mob that gives up on home acts as an ordinary mob where it stands for 30 s, then tries again; by day in shade outside its home that repeats until night.
- **(builder)** Floor guards hit from beyond their floor only look at the attacker (the owner's never-up rule).

## Tests

- Milestone `CampMindsGameTest` (camp field, `camp_night`): `hitWhileWalkingHomeFightsBack` (lured 37 blocks, it walks home with no target; hit, it targets the player within a second and lands a blow; the player goes creative, it walks home again within a second); `walledOffFromHomeGivesUp` (glass all round: STRANDED within the beat plus 5 renewals plus 2 s, then WALKING_HOME again after its 600 stranded ticks); `aLonePatrolMemberPatrolsAgainLater` ([patrols](patrols.md#the-patrol-mind)). `CampDungeonGameTest.leaderLeavesAPlayerPastItsLeashAlone` (deep field, a corridor dug out of the hall): a player in the leader's sight 12 blocks past its hall is never targeted in 6 s; at 4 blocks it chases; back at 12 it lets go, changes state at most twice, never targets them again in 10 s and is back in its hall.
- Objective, no test yet: a surface member walking home with a survival player in sight walks without stopping (no target taken on the way).
- Trace `MobsReports.walkingHome` (`python3 tools/report.py mobs walkingHome`): the walking-home case below, as text.

<!-- report:walking-home-trace -->
A camp zombie 37 blocks from its home (radius 4, leash 32), a survival player beside it. The player hits it while it walks home, then goes creative. Camp field, night; every 40 ticks.

| Tick | Mind | Running goals | Where (test coords) | Target | To player | Path |
|---|---|---|---|---|---|---|
| 0 | (no tracked mind) |  | 16.5 8.0 40.5 | - | 2 | done |
| 40 | camp member WALKING_HOME for 30 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) |  | 16.5 8.0 40.7 | - | 1.77 | moving |
| 60 | **player hits it** |  |  |  |  |  |
| 80 | camp member FIGHTING_BACK for 19 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) | LookAtPlayerGoal | 16.5 8.0 35.7 | player | 6.78 | done |
| 120 | camp member FIGHTING_BACK for 59 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) | ZombieAttackGoal | 16.5 8.0 40.1 | player | 2.37 | moving |
| 160 | camp member FIGHTING_BACK for 99 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) | ZombieAttackGoal | 16.5 8.0 41.9 | player | 0.57 | moving |
| 200 | camp member FIGHTING_BACK for 139 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) | ZombieAttackGoal | 16.5 8.0 41.9 | player | 0.56 | moving |
| 200 | **player goes creative** |  |  |  |  |  |
| 240 | camp member WALKING_HOME for 39 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) / t201 FIGHTING_BACK->WALKING_HOME (its attacker is no foe now) |  | 16.5 8.0 38.0 | - | 4.48 | moving |
| 280 | camp member WALKING_HOME for 79 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) / t201 FIGHTING_BACK->WALKING_HOME (its attacker is no foe now) |  | 16.5 8.0 32.4 | - | 10.12 | moving |
| 320 | camp member WALKING_HOME for 119 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) / t201 FIGHTING_BACK->WALKING_HOME (its attacker is no foe now) |  | 16.5 8.0 26.7 | - | 15.76 | moving |
| 360 | camp member WALKING_HOME for 159 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) / t201 FIGHTING_BACK->WALKING_HOME (its attacker is no foe now) | WaterAvoidingRandomStrollGoal | 15.4 8.0 25.6 | - | 16.92 | moving |
| 400 | camp member WALKING_HOME for 199 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) / t201 FIGHTING_BACK->WALKING_HOME (its attacker is no foe now) | WaterAvoidingRandomStrollGoal | 15.5 8.0 20.0 | - | 22.54 | moving |
| 440 | camp member WALKING_HOME for 239 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) / t201 FIGHTING_BACK->WALKING_HOME (its attacker is no foe now) | WaterAvoidingRandomStrollGoal | 15.5 8.0 14.3 | - | 28.17 | moving |
| 480 | camp member WALKING_HOME for 279 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) / t201 FIGHTING_BACK->WALKING_HOME (its attacker is no foe now) | WaterAvoidingRandomStrollGoal | 15.5 8.0 8.7 | - | 33.81 | moving |
| 520 | camp member HOME for 26 ticks / t10 HOME->WALKING_HOME (lured 37 blocks from home) / t61 WALKING_HOME->FIGHTING_BACK (hit by test-player while walking home) / t201 FIGHTING_BACK->WALKING_HOME (its attacker is no foe now) / t494 WALKING_HOME->HOME (back home) |  | 16.3 8.0 4.7 | - | 37.76 | done |
<!-- /report:walking-home-trace -->
