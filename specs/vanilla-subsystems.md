<!-- dte:B9 -->
<!-- covers: tools/vanilla-lint-baseline.txt -->
# Use vanilla subsystems (spec, owner)

**The rule (owner): when vanilla already has a system for a job, our mods use it rather than hand-rolling their own.** This covers finding entities, players, blocks and places; mob movement; and cooldowns, sounds, loot and tags. Vanilla's systems are tuned, well tested and handle edge cases we'd miss (creative and spectator players, unloaded chunks, throttling). They also behave the way players already expect.

- **Builders:** check these tables before writing any search, scan or timer.
- **Reviewers:** reject a hand-rolled version of anything listed here unless the project's spec says why vanilla's doesn't fit (B9 libsOverHandroll applies to vanilla too).
- Names are checked against the 26.3 source (`build/mcsrc/26.3/common`). Re-check them on a new release.

## Finding entities

| Need | Use | Not |
|---|---|---|
| Entities of a kind in an area | `level.getEntitiesOfClass(Cls.class, box, predicate)` | looping over all entities with distance checks |
| Common filters | `EntitySelector` constants: `NO_CREATIVE_OR_SPECTATOR`, `NO_SPECTATORS`, `ENTITY_STILL_ALIVE`, `LIVING_ENTITY_STILL_ALIVE`, `ENTITY_NOT_BEING_RIDDEN`, `CAN_BE_PICKED`; plus `withinDistance(x, y, z, d)` and `pushableBy(e)` | inline `e.isAlive() && !e.isSpectator()` |
| Nearest player for **hostile or ambush** behavior | `ServerLevel.getNearestPlayer(TargetingConditions.forCombat().range(r), mob)`, or `level.getNearestPlayer(x, y, z, r, true)` | `getNearestPlayer(entity, r)`, which **includes creative players** |
| Nearest player for **non-hostile** checks (is anyone near, did someone see it) | `TargetingConditions.forNonCombat()`, `hasNearbyAlivePlayer(x, y, z, r)` | `for (ServerPlayer p : level.players())` plus a distance check |
| Players in a box | `ServerLevel.getNearbyPlayers(conditions, source, box)` or `getEntitiesOfClass(ServerPlayer.class, box, EntitySelector.NO_SPECTATORS)` | a `level.players()` loop |
| What a mob notices over time | brain sensors and memories (`NearestLivingEntitySensor`, `PlayerSensor`, `NearestItemSensor`), or goal-based `TargetGoal`s | per-tick scans in a mixin |
| A tied entity (a boss, a summoner) that may be anywhere | its UUID, saved: `level.getEntity(uuid)` finds it loaded anywhere | an area search, which misses one that wandered off |

**Creative and spectator:** monsters ignore creative and spectator players, as vanilla mobs do. Anything that ambushes, wakes, startles or targets uses the combat conditions above.

### Remembered entities

A UUID that `getEntity` can't find is either gone for good or only unloaded with its chunk; never treat "not found" as "dead". Gone for good is known two ways: its removal reason (`ServerEntityEvents.ENTITY_UNLOAD` with `getRemovalReason().shouldDestroy()`: killed, discarded, despawned, exploded, converted; a null reason means it only stopped being tracked), or Reworked Mobs' `world/Absence.surelyGone`: not loaded while every chunk within one of its last known spot has its entities loaded (`ServerLevel.areEntitiesLoaded`). The last known spot must be refreshed when the entity unloads (`shouldSave()` reason), not only on a timer, or one that walked more than a chunk since the last refresh reads as gone. Users: the Boss Piglin's outpost (`CampSite.Boss`), Soulfire Blazes' captain, giant spider territories. Vanilla is looser: raids and trial spawners drop a tracked mob as soon as it isn't loaded (`Raid.updateRaiders`, `TrialSpawner.shouldMobBeUntracked`) and a lead whose holder hasn't loaded in 100 ticks drops (`Leashable.restoreLeashFromSave`); that suits short-lived links, not a boss or a territory that must stay one-of. Vanilla's one boss that must stay one-of, the Ender Dragon (`EnderDragonFight`), has the same shape as ours: its UUID is saved, death comes by a direct call (`setDragonKilled`), and only while its arena is loaded (a chunk ticket keeps it so while players fight) and it hasn't been seen for 1200 ticks does the fight look for any dragon to adopt, making a new one only if there's none. Likewise anything an entity carries is handed back on every destroying removal, not only on death (pillar creepers).

## Finding blocks and places

| Need | Use | Not |
|---|---|---|
| Nearest block of a type or tag | `level.findBlocksInBoxByManhattanDistance(pos, h, v).filterState(state -> state.is(TAG))` (how `HoglinSpecificSensor` finds repellents) (its `findFirst((pos, state) -> ...)` takes a position test too; 26.3 has no `BlockPos.findClosestMatch`) | nested dx/dy/dz loops |
| Visiting positions nearest-first | `BlockPos.withinBoxByManhattanDistance(pos, x, y, z)` (a box, nearest first by Manhattan distance), `BlockPos.withinManhattan(pos, r)` (a diamond of Manhattan radius r) or `BlockPos.spiralAround(...)` | building a list of positions and sorting it |
| Every position of a box, or a few random ones | `BlockPos.betweenClosed(...)`, `BlockPos.randomBetweenClosed(random, n, ...)` (both hand out one mutable position: `immutable()` to keep one) | nested dx/dy/dz loops |
| Points of interest (bells, beds, workstations, lodestones, nether portals) | `level.getPoiManager().findClosest(...)`, `findAll(...)`, `getInRange(...)` | block scans |
| "Repels mob X" blocks | a **block tag** (like `BlockTags.PIGLIN_REPELLENTS` and `HOGLIN_REPELLENTS`) plus the search above | hard-coded block lists |
| A mob walking to a kind of block | a `MoveToBlockGoal` subclass with `isValidTarget` (nearest-first search within its home, throttled, with arrival handling) | hand searches plus `createPath` loops |
| A mob seeking shade or shelter | `FleeSunGoal` / `RestrictSunGoal`, or the same idea (`canSeeSky` plus a pathfinding check) | custom sun logic |
| A random spot to wander, flee or approach | `LandRandomPos` / `DefaultRandomPos` / `AirRandomPos` (`getPos`, `getPosTowards`, `getPosAway`) | random offsets plus ground checks |
| Surface height | `level.getHeight(Heightmap.Types..., x, z)` | scanning down from the build limit |
| Structures | `level.findNearestMapStructure(tag, pos, r, false)` and structure tags (as dolphins and explorer maps do) | our own position lists, unless the structure is ours and registered (camps and cairns keep site registries) |

## Other systems

| Need | Use |
|---|---|
| A visible cooldown | `player.getCooldowns()` (`ItemCooldowns`) and cooldown groups. B19: no hidden cooldowns. |
| Randomness, seeded or not | `RandomSource` (`level.getRandom()`, `RandomSource.create(seed)`), `Util.shuffle(list, random)`; never `java.util.Random` (`vanilla-lint.py` rule `jdk-random`). |
| Running something every N ticks | `level.getGameTime() % N`, spread across sites so they don't all fire on the same tick. Use scheduled block ticks (`scheduleTick`) for blocks. |
| Sounds and game events | vanilla `SoundEvents` where one fits; `GameEvent` and vibrations for "this is loud" (sculk already listens). |
| Data that should be tweakable | data-driven loot tables, tags, recipes, advancements and structures before Java code. Loot changes use `LootTableEvents.MODIFY` keyed on table ids. |
| Item behavior | data components (`DataComponents`) before NBT-style custom storage. |
| Steady motion we give a non-living entity (items, XP orbs flying somewhere) | the XP orb's way: the motion runs in the entity's own tick on client and server from state the client has (a synced attachment), so the client draws it smoothly; never server-set velocity with `needsSync` every tick, which streams positions and stutters (Totem of Gathering, `GatherMotion`). One-off pushes keep `needsSync`, or `syncVelocity` for a player. |

## When vanilla doesn't fit

- Write the reason in the project's spec, never in a code comment. DTE puts the WHY in a leaf and the HOW in a spec; the code says only WHAT a section is (`vendor/dte/SPEC.md`, B38 commentsMigrate).
- Put it under a "Not vanilla, and why" list in that spec. Example, for `specs/reworked-beacons.md`: "Beacons: vanilla has no beacon POI, so beacons are tracked in `BeaconRegistry` when they load." The code then just labels the section ("beacon registry").
- When `tools/vanilla-lint.py` flags it, the bullet's first name in backticks is the code and it names the rule in backticks (`` `LurkSpots.find` ``, `` (lint `random-spot`) ``): the lint then skips that rule in that class or method, so the spec is the one place the exception lives.
- The builder's report names each exception, so the orchestrator can check it.

## Exceptions so far

A code audit adds them here, or fixes the code.

- **Stoker Golem** ([world-tweaks/README.md](world-tweaks/stoker-golem.md)): doesn't reuse `TransportItemsBetweenContainers` as a behavior (its target scan only takes chests and its pickup and drop rules are private, so it can't fill furnace slots); reuses its pieces instead. Goals rather than a Brain. Reads chest and furnace contents from where it stands rather than visiting chests blind.
- **Amethyst Golem jukebox POI** ([world-tweaks/README.md](world-tweaks/amethyst-golem.md)): vanilla has no jukebox POI, so the mod registers one; vanilla never rescans a valid POI section for a newly added type, so jukeboxes it doesn't list are added after vanilla's chunk-load check (`PoiManager.checkConsistencyWithBlocks`).
