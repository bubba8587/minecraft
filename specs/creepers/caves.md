<!-- dte:C1,B17,B18,B19,D2 -->
# Creepers: cave creepers and rough edges (owner, 2026-11-29)

Part of the [Reworked Mobs: creepers spec](README.md).


## Owner's decisions

1. **Cave creepers by day: yes.** "Cave creepers during the day, yes, and they should be Stone or a new deep slate variant."
2. **Open ground and pillars are for players only** (the owner's likely fix, taken): a creeper doesn't dig a field to hide from a cow.
3. **Rough edges: fix each simply, no new AI phase** (owner: "keep it simple, do not invent a new AI phase"): unreachable cover jitter, endless backing away from a sneaking player in the open, walking straight back after running off in the open.
4. **Archers: no change, the current behaviour is the design.** A projectile hit sends the creeper running for farther cover (the flee, which fills its chase meter), and a hiss lit from beyond 7 blocks still defuses, as in vanilla.

## Vanilla's definitions (owner, 2026-11-29: "vanilla will give you the definitions for underground")

Vanilla 26.3 has no single "in a cave" check; it decides per purpose. Sunburn and surface-only spawns (husks, strays) use `canSeeSky` (full sky light, 15: under leaves is shaded, under glass isn't); bats use "below the `WORLD_SURFACE` heightmap" (leaves count as cover); glow squids "33+ below sea level, pitch dark, in water"; cave biomes are placed by depth. Built with (owner's OK):
- **Daytime spawning and leaving:** `level.canSeeSky(pos)`, vanilla's sunburn rule. By day a watcher spawns only where it can't see the sky, and it leaves only while it can (`isBrightOutside()` and `canSeeSky`), so under a tree or underground it stays, as a zombie doesn't burn there.
- **Stone and deepslate skins:** in a cave = sky light 0 at its block (`WatcherSpawning.inCave`: no daylight path reaches it; 13-14 under a tree, 0 in a cave except a few blocks near an opening, 0 inside a sealed building). Forest creepers under trees keep their tree skins.
- Two open-ground tests run at night (`creeper_open_flee`, `creeper_sneak_open`), since a watcher in the open by day starts leaving.

## How it works

**Spawning** (why a daytime rule beyond vanilla's monster light rule):
- *Source check (26.3, `Monster.isDarkEnoughToSpawn`):* the rule rejects a spot when its raw sky light beats `random.nextInt(32)`, or its block light is over the dimension's limit (0 in the overworld), or its local brightness (sky light minus the time-of-day darkening, or block light) is over the dimension's `monster_spawn_light_test` sample (0-7 in the overworld). By day the open surface has brightness 15 and is always rejected; under an ordinary tree the ground sits at about 11-13 and is rejected too. But leaves dim sky light by 1 each and light falls 1 a block below them, so under a dense canopy (dark forest, big jungle trees) the ground can be 7 or less: vanilla does spawn monsters there by day (the known dark-forest daytime spawns). Our watchers would have appeared there and then left again at once, so the extra rule (by day: not under the sky, leaves aside) is the narrowest check that keeps daytime watchers to caves and cover, and it is the same test that decides leaving.

**Leaving by day:**
- `CreeperMind.tickLeaving` runs once a second for `watcher_for` creepers only while `Level.isBrightOutside()` **and** it can see the sky (`canSeeSky`) at its block position; otherwise the countdown resets and it isn't leaving (the same reset as nightfall). So underground (or under any roof) it stays like a cave monster. A leaving creeper that walks under cover stops leaving; it starts again once back under the sky.
- When it stops being due (night, or cover overhead), the mind's LEAVE goes back to WATCH.

**Skins** ([biome skins](biome-skins.md#how-its-built)):
- Picked once in `ENTITY_LOAD` (every spawn path). First rule: in a dimension with sky light (`dimensionType().hasSkyLight()`: the overworld, not the Nether or End), a creeper whose block position is in a cave (`WatcherSpawning.inCave`, sky light 0) gets an underground skin, unless its biome is in the biome tag `bubbas_reworked_mobs:creeper_skin_kept_underground` (dripstone_caves, sulfur_caves, ice_caves), which keep their own skin.
- Underground skin: `deepslate` when the ground block (0.2 below its feet) is in block tag `bubbas_reworked_mobs:creeper_deepslate_ground` (deepslate, cobbled/polished deepslate and their stairs, slabs and walls, deepslate bricks and tiles (plain, cracked, stairs, slabs, walls), chiseled, infested and reinforced deepslate, the 8 deepslate ores) or below y 0; else `stone`.
- Elsewhere the biome rule ([biome skins](biome-skins.md)) applies.
- Code: `CreeperSkins.pick`, `CreeperSkins.undergroundSkin`, `STONE`, `DEEPSLATE`, `DEEPSLATE_GROUND`, `KEPT_UNDERGROUND`.
- Art method: the script's `SKINS` has a `deepslate` entry (`block/deepslate.png`); the 32x uses Faithful 32x's own `deepslate.png`. Credits in `mods/bubbas_reworked_mobs/CREDITS.md` and `resourcepacks/bubbas_32x/CREDITS.md`; `docs/art-todo.md` has a row.

**Walking away:** a step away compares 5 of vanilla's random away-spots and walks to the most directly away one, kept until reached (`Travel`, 2 tries), so a flee in the open doesn't stop short near a drop or a wall and doesn't zig-zag.

**Open ground and pillars** ([watching](watching.md), [pillars](pillars.md)):
- Both only when the watched target is a player: after 3 empty cover searches in WATCH, the pillar try and the open-ground stance need `target instanceof Player`. A creeper watching an animal with no cover just stands and watches it (vanilla's strolling resumes once it stops watching, after 15 s).

**Rough edges** ([watching](watching.md)):
- *Unreachable cover:* a spot it couldn't reach in 2 path tries (`Travel`: a path that ends short, or none), or within its state's time limit, is skipped by every cover search (first spot, creeping closer, flee, hide, leave) for `FAILED_SPOT_TICKS` (200, 10 s; `CoverFinder.findAll(.., skip)`). Not saved.
- *Sneaking up with no cover (HIDE, no spot):* it steps away (walk speed, 8 blocks a step) only while closer than `FLEE_ESCAPE_DISTANCE` (16), then stops and holds there, watching, for as long as the player keeps sneaking (it still looks for farther cover every second; after 30 s HIDE ends and is re-decided).
- *Pause after a flee in the open:* the open-ground walk toward the target (CLOSE_IN: lost view for 1 s, or more than 13.5 off) waits until the flee pause is over: the same `APPROACH_AFTER_FLEE` (200 ticks, 10 s) that holds back creeping to closer cover. Stepping back still works during the pause.



## Builder's choices (owner to review)

2. (builder) Dripstone, sulfur and ice caves keep their own skins underground (ice caves take the snow skin) (tag `creeper_skin_kept_underground`, data only); lush caves and deep dark creepers take stone/deepslate. Add a biome to the tag to keep its skin underground.
3. (builder) The deepslate layer is "below y 0"; above it, deepslate-family ground still gives deepslate.
4. (builder) The underground rule applies only in dimensions with sky light (overworld); Nether and End creepers keep their biome rule (vanilla look).
5. (builder) A spot it fails to reach in 2 tries is skipped for 10 s (`FAILED_SPOT_TICKS` 200).
6. (builder) Sneaked up on in the open it holds at the flee escape distance (16) rather than the open-ground 12, matching how far a flee goes with no cover.
7. (builder) A creeper watching an animal with no cover stands and watches it (no open-ground distance keeping for animals at all).
8. (builder) The daytime spawn check sits in `trySpawnFor` (so commands and tests get it too), and the spawner's tick doesn't check the time.

## Tests

All milestone:
- `watcherSpawnsInCaveByDayAndStays`: by day, in a stone-roofed, walled field (a dark cave), a watcher spawns under the roof, wears `stone`, and with `leaveIn(0)` neither starts leaving nor vanishes in 80 ticks.
- `noSurfaceWatcherByDay`: by day, 60 ticks of `trySpawnFor` on the open field place nothing; under a leaf block the ground can't see the sky but isn't a cave (it waits for the light engine with `SettledLight`, [quality](../quality/test-isolation.md)).
- `undergroundCreepersWearStoneOrDeepslate`: under a stone roof (once the light engine has made it dark), stone on stone, deepslate on deepslate, dripstone in a dripstone-caves biome; under the sky in a birch forest, birch.
- `noOpenGroundOrPillarForAnimals`: mobGriefing on, open field, watching a cow for 200 ticks: never open ground, never carries a block, no pillar.
- `unreachableCoverIsNotRetried`: a wall whose whole shadow is fenced off with 2-high glass and reachable cover elsewhere: it tries a fenced-off spot, never re-picks a failed one within 10 s, and settles behind cover it can reach.
- `sneakedUpOnInTheOpenItHoldsAtADistance` (camp_field, 48 x 48): mobGriefing off, a player sneaks 2.6 blocks at it; it keeps watching, is 15-18.5 blocks off 200 ticks later and doesn't move over the next 60.
- `sneakedUpOnBehindATrunkItGetsAway` (camp_field): a creeper watching from behind a lone 1x1 trunk; a player appears 3.5 blocks behind it sneaking and creeps closer; every hiding spot it picks is at least 7 from the player, and 3 s later, with the player still sneaking after it, it is at least 5 off (it used to circle the trunk 3.5 off).
- `afterRunningOffInTheOpenItPauses` (camp_field): walked at in the open, it runs past 14 blocks and doesn't come back more than 1.5 blocks closer over the following 100 ticks (inside the 10 s pause).
- Sky access: game test structures get a barrier ceiling unless `skyAccess = true`, and barriers block the heightmap, so tests that need the open sky (`BiomeCreeperGameTest.birchAndDesertCreepersKeepTheirSkins`, `watcherLeavesOutOfSightByDay` and the skin and spawn tests above) set `skyAccess = true`. Worth a line in `docs/knowledge/` (game tests): anything that reads `canSeeSky` or a heightmap needs it.
- Not yet tested (objective): the spawner's tick runs by day (it skips on the game test server; `trySpawnFor` carries the day rule and is tested).
- Client part `biomecreepers`: the skin row has 21 skins (6 shots, `biome-creepers-0..5`), deepslate after stone; shot `biome-creepers-cave` (and `-32x`): a dim cave (light 9), deepslate half on the left with a deepslate creeper, stone half on the right with a stone creeper.
