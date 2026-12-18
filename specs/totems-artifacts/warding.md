<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Warding

Part of the [Bubba's Totems & Artifacts spec](README.md).

Owner's goal: mob-free zones without spamming torches. Owner decisions: `docs/research/area-gems-and-warding.md` ("Owner decisions"); the beacon side: `specs/reworked-beacons.md`. Numbers in `warding/WardingTuning`. *(agent's choice)* marks the builder's picks. Follows B17 (vanilla flee behaviour, the cooldown sweep, the spawner light rule), B18 (mobs holding a totem pulse too) and B19 (the pulse rhythm shows as the cooldown sweep).

**The item** (`bubbas_totems_artifacts:totem_of_warding`, `warding/TotemOfWardingItem`): an artifact like the Totem of Undying (uncommon, stacks to 1), found only (owner: a mix of places, more common than the Totem of Undying), never a gem. Placeholder art from `tools/warding-textures.py` (16x and 32x).

## Held

- **Rhythm (owner):** in either hand (`Item.inventoryTick`, MAINHAND or OFFHAND) it pulses every 10 s (`PULSE_INTERVAL_TICKS` 200), the first as soon as it is held off cooldown. Players get vanilla's cooldown sweep (`ItemCooldowns.addCooldown`); other holders use a weak map of next pulse times. Held, it doesn't stop spawns (owner).
- **The cooldown doesn't block setting a statue down:** `StatuePlaceCooldownMixin` (server `ServerPlayerGameMode.useItemOn`) and `ClientStatuePlaceCooldownMixin` (client `MultiPlayerGameMode.performUseItemOn`) skip the vanilla cooldown check for any `StatueTotemItem` used on a block; right-click in the air still respects it.
- **Visuals:** soul-fire ring at shin height (below a player's eyes), rising souls, low amethyst chime *(agent's choice)*.
- **Pulse:** every `Enemy` within 8 blocks (`PULSE_RADIUS`) flees the holder for 100 ticks (`FLEE_TICKS`), keeping away while within 12 (`FLEE_KEEP_AWAY`), speeds 1.0 / 1.2 within 7, like a creeper from a cat *(keep-away: agent's choice)*.
  - **Each monster is told through what moves it** (`TotemOfWardingItem.scare`), never both ways. A mob whose Brain has behaviours (`WardFleeGoal.isBrainDriven`: vanilla ticks it and its behaviours walk the mob) is brain-driven; a `PathfinderMob` with goals and no brain behaviours is goal-driven (`isGoalDriven`), whatever memories its brain keeps. Whether a brain merely has a memory slot says nothing about who reads it: the Boss Piglin's brain is a memory store his goals never read.
  - Goal-driven mobs get `WardFleeGoal` (priority -1, `WardFleeGoal.PRIORITY`, above every goal a mob registers, so it also takes the legs from a mind's own priority-0 goal; MOVE flag; added on first scare). Vanilla's `AvoidEntityGoal` can't be reused: it only flees entities a monster could target, which leaves out creative players and monsters holding a totem; its picks are copied. The goal tries `FLEE_TRIES` (6) vanilla `getPosAway` positions and runs to the one farthest from the holder, so it runs straight away instead of sidestepping.
  - Brain-driven mobs get vanilla's own retreat (`PiglinAi`/`HoglinAi.setAvoidTarget`, `BecomePassiveIfMemoryPresent`): their attack and walk targets are dropped (a brain's FIGHT activity outranks AVOID), and for 100 ticks `PACIFIED` where the brain has it (adult hoglins drop any avoid target but a piglin at once; pacified, they don't pick a new target). Piglins flee by the avoid target, hoglins by the one step away the avoid activity sets plus staying pacified.
  - Every scared monster whose brain keeps `AVOID_TARGET` gets the holder there for 100 ticks: the brain-driven ones flee by it, and minds of our own that keep a memory store read it and yield to the flee goal (Reworked Mobs' WARDED states: the Boss Piglin, the drowned, the giant spider and the Wither Captain; `specs/mob-behavior.md` rule 10).
  - Not affected (limitation): ghasts, phantoms and the ender dragon (no goals that path); the warden, breezes, creakings, piglin brutes and zoglins (their brains have no way to flee); slimes and vexes get the flee goal but don't follow paths. `WardingGameTest.everyMonsterHearsThePulseThroughWhatMovesIt` checks the rule over every monster type (Reworked Mobs' too) and pins the first two groups.
  - Sleepers within 8 blocks lose 40 points (`PULSE_CALM_POINTS`, via `Sleepers.calm`) *(agent's choice)*.
- **Mob holders:** a mob holding a totem pulses on the same rhythm (B18), and a woken undead can pick one up *(agent's choice; open question)*.

## Wards (a totem in a Reworked Beacons beacon; owner)

`compat/WardingBeaconPayload` accepts the totem, power 1, 1 layer. `apply` = `Wards.put(level, pos, area, levels >= 4, 100)` (4: `WardingTuning.BEACON_SLEEP_LEVELS`). Screen lines: "Blocks monsters from spawning or entering", and "Keeps sleeping undead asleep" (4 layers) or, greyed, "4 layers: keeps sleeping undead asleep".

- **Any pyramid: no natural monster spawns** inside (`WardSpawnStateMixin`; `PhantomSpawnerMixin` wraps `isValidEmptySpawnBlock`, so phantoms count *(agent's choice)*). Spawners, trial spawners, raids, bosses and commands spawn as normal (owner).
- **Any pyramid: monsters don't walk in.** `WalkNodeEvaluatorMixin` / `SwimNodeEvaluatorMixin` (HEAD of `getPathTypeOfMob`) return BLOCKED for a kept-out mob's node inside a ward it isn't in. Every 20 ticks (`WARD_SWEEP_TICKS`) goal-driven monsters inside (as for the pulse) walk out through the nearest side; brain-driven ones get only the barrier's push below, so no walk-out goal fights their brain; no despawn or damage *(agent's choice)*. A seated Boss Piglin stands and walks out too (`specs/boss-piglin.md`, WARDED); Reworked Mobs' other minds yield to the walk-out the same way (their WARDED states), and a giant spider up its tree or in its web over which a ward stands lets go and drops first, since no walk can start up there (`specs/spiders/giants.md`). Ranged monsters outside can still shoot in (limitation).
- **Any pyramid: an invisible wall for every kept-out mob** (owner: every monster, including ones that don't path, and happy ghasts, wild or ridden).
  - "Kept out" = `Enemy` or a happy ghast (`WardBarrier.keptOut`), except mobs in the entity tag `#bubbas_totems_artifacts:ignores_wards` (the Echo, [echoes](echoes.md)) and deactivated Fabricator mobs. The ward sweep and the held totem's pulse skip what `keptOut` skips, and `Wards.blocksNaturalSpawn` skips the tag.
  - `WardBarrier` runs at the TAIL of each such mob's `LivingEntity.tick` (`MobTickMixin`, server) within 3 blocks of a ward. `Wards.blocksEntry` checks "any wards in this level?" first, so it costs one map check per mob tick when no ward exists. No damage; mobs slide along the edge.
  - At the edge moving in: inward motion dropped (no-gravity mobs also at a ward's top and bottom: just above or below a column, the normal points up or down, away from the ward). Crossed in since last tick: put back where it last stood outside, if that is within 4 blocks (`WardBarrier.putBack`; the barrier keeps its own "last seen outside" per mob and ward in a weak map, because the mob's old-position fields weren't reliable). A mob with gravity that fell in through a ward's top is put out through the nearest side instead, so it falls on past the ward rather than being held on its roof; elsewhere, out through the nearest side.
  - Already inside: pushed 0.06 blocks/tick (`WardingTuning.BARRIER_NUDGE`) outward through the nearest side (top or bottom for no-gravity mobs); walkers also walk out. The nearest-face exit is computed once (`WardBarrier.exitNormal`).
  - Steered vehicle (a ridden happy ghast): moved out by min(depth + 0.6, 1) blocks a tick, with `ClientboundMoveVehiclePacket` to the rider; a small rubber-band on lag (limitation). Passengers are skipped.
- **4 layers: sleepers inside stay asleep** (`Sleepers.keepAsleep` for the ward's area).
- **Lifetime:** `Wards.put(level, key, AABB, keepsSleepersAsleep, lifetimeTicks)` lapses unless refreshed. Each 80-tick beacon pulse refreshes it for 100 ticks (`WARD_DEFAULT_LIFETIME_TICKS`), so a ward ends about 5 s after its beacon stops. One map lookup when no ward exists.
- **Trapped inside a ward** (owner reported a skeleton in an enclosed ward "stuck running/jittering"): a monster inside plans its walk out (`WardFleeGoal.wayOut`): first straight out through each side, nearest first (a point 3 blocks past it), then up to 6 vanilla `getPosTowards` tries toward the nearest side. The random tries alone missed an open side often enough to call a mob in an open field trapped (the boss piglin and giant spider ward tests, 1 in 3 and 1 in 10 runs). When none gives a walk that ends outside (an enclosed room), it counts as trapped for 10 s (`TRAPPED_RECHECK_TICKS` 200), but only if it could plan from where it stands: a walking or climbing mob plans only from the ground, a liquid or a ride, so one in mid-air, on a wall or with its body in a block (a giant spider clipping its trunk) tries again next time instead: it stops trying to leave, the outward push skips it, and it behaves normally (fights), then looks for a way out again. *Builder's choice the owner may change: trapped monsters fight as normal rather than cower.*

## Statue links (owner, 2026-12-06)

Owner's goal: Warding statues are stronger set at the right spacing; about 4 statues can surround a medium monster camp someone has taken over and ward all of it. Numbers in `WardingTuning` ("Warding statue links"); code `warding/WardLinks`, `warding/ColumnShape`.

- **Links:** two Warding statues link when they stand **12 to 40 blocks apart**, measured flat (`LINK_MIN_DISTANCE`, `LINK_MAX_DISTANCE`), and no more than **12 apart in height** (`LINK_MAX_RISE`). No line of sight needed. A square's diagonal (40 x 1.41 = 57) doesn't link, so four statues make a square, not a cross.
- **A link is a wall:** the columns a link passes over (stepped one axis at a time, so no diagonal gaps) are a ward: monsters can't walk or be pushed across, no natural monster spawns on it, the same barrier as any ward.
- **A closed loop wards its inside:** every column the links surround (not reachable from outside without crossing one) is warded too: no spawns, no walking in, sleepers stay asleep, and **monster projectiles from outside stop at the edge** (arrows, fireballs, shulker bullets, anything a kept-out mob owns; a puff of soul flames). Concave loops work (an L-shaped base keeps its notch outside).
- **Height follows the statues:** every column reaches 24 below and 24 above its own height (`LINK_DEPTH_BELOW`, `LINK_HEIGHT_ABOVE`), so a camp's dungeon (down to 22) and towers (up to 22) are inside. A column's height (`WardLinks.groundAt`): on a link, the height along it between its two statues; elsewhere the links' heights blended, nearer links counting more (inverse square distance to each link). So the ward tilts with a slope, and a chain up a hillside stays 48 tall at every point instead of becoming one slab from the bottom statue's depth to the top statue's height. Hills or valleys inside a loop that the statues don't sit on aren't followed (limitation: the ward tilts with the statues, not the ground).
- **Groups:** every statue linked to another, directly or through others, up to 16 (`LINK_MAX_GROUP`), is one group with one ward keyed by its statues (`WardLinks.Group`). Each statue's own 11-block box ward stays as before. Statues in unloaded chunks don't count.
- **Breaking a statue** ends its group's ward at once; the rest re-link at their next pulse (within 1 s).

| Medium camp, 4 statues at the corners of a 40 square | Covered | Camp needs |
|---|---|---|
| Across | 41 x 41 columns | dungeon reach 19 each way from the fire (39 across), surface 27 across |
| Down / up from the statues (each column) | 24 / 24 | dungeon floors to 22 down, towers and box 22 up |
| Compare: a 1-layer beacon ward | 41 x 41, beacon range 20 | |
| Compare: a 4-layer beacon ward | 101 x 101 | |

(`WardLinksTest.fourStatuesWardAMediumCampWholeDungeonIncluded`.)

### Showing links (right-click a Warding statue)

- Right-click (any hand, not sneaking) shows the statue's links and a spacing guide to that player for 6 s, redrawn every 10 ticks (`LINK_SHOW_TICKS`, `LINK_SHOW_EVERY`), with an amethyst resonance; visible from far off (particles sent with the long-distance flag).
- **Links:** a line of soul flames to every linked statue, 1 block apart, 1 block up.
- **Spacing guide:** 8 spokes (every 45 degrees), skipping any within about 20 degrees of a link, each following the ground (from the statue's feet, up out of anything solid or down to the floor, up to 8 blocks each step; a spoke stops at an unloaded chunk). Each spoke's **ends** sit at 12 and 40 blocks (a column of 5 particles), and the stretch **between** them is marked every 2 blocks: a statue set down there links.
- **Styles** (`WardLinks.Style`, `LINK_STYLE`; owner to pick; client part `wardlinks` shoots each): FLAME (default) end rod columns, cyan dust between; GLOW glow columns, electric sparks between; OMEN the ominous trial spawner's blue flames, fireflies between. In daylight FLAME reads best; GLOW's sparks and OMEN's fireflies barely show.

### How it's built

- Warding statues are a point of interest (`WardLinks.STATUE_POI`, the Warding states of the statue block), so linked statues are found with `PoiManager.getInRange` and no block scan. A statue placed before this existed indexes itself on its next pulse.
- A group's shape (`ColumnShape`) is a grid of block columns, each with its own height range (`ColumnShape.Span`): the links drawn as walls, then a flood fill from the grid's border; whatever the fill can't reach is inside. The barrier treats a neighbouring column whose range doesn't cover the mob's height as outside. Built once per group (a 64-group cache) and looked up in O(1).
- Wards take any `WardShape` (`Wards.put(..., WardShape, keepsSleepersAsleep, stopsProjectiles, ...)`): a box (beacons, statue boxes) or columns. The barrier, the walk-out and the trapped check work through the shape's `contains`, `exitNormal` and `depth`. Reworked Mobs' keep-asleep and endermen hooks get the shape's bounding box (for a loop, a little more than the loop: limitation).
- Projectiles: each tick, for each loop ward, projectiles near it whose owner is kept out and whose next move crosses in are removed (`WardLinks.stopProjectiles`, `entering`).

### Not vanilla, and why

- The column shape and its flood fill: vanilla has no area type but boxes; nothing in the libraries does polygon areas for our version.
- Stopping projectiles at a ward's edge: vanilla has no projectile barrier.

Tests: `WardLinksTest` (unit: link spacing, the camp, open chains, concave loops, the wall push, shots crossing in, a square on a slope, a chain up a hill); core `linkedStatuesWardTheirLoop` (three statues 13 apart ward their triangle's inside, and not past it; breaking one ends it); client part `wardlinks` (with a stepped hill and a dip under the spokes). Client part `wardcastle`: an octagonal stone-brick wall (sides 16, 8 high, 3 x 3 corner towers 10 high) with a Warding statue on each tower, 300 blocks from the world spawn (vanilla never spawns within 24 of it), watched from 95 straight up over 3 minutes of midnight; every monster glows, and the counts inside and around are logged (`Ward castle`); it fails if one stands inside. Last run: 0 inside after 1, 2 and 3 minutes, against 52, 57 and 61 within 64 blocks around it (about 70 monsters loaded in the world). Render distance 12 so the ground shows from 95 up. (The test world starts with mob spawning off; vanilla only refreshes the server's monster flag when `spawn_monsters` or the difficulty changes, so the test toggles `spawn_monsters` after turning `spawn_mobs` on.)
