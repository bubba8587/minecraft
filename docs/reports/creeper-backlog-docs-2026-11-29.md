<!-- dte:C1 -->
# Creeper backlog: docs report (2026-11-29)

Builder's report for merging into `specs/creepers.md` and the Reworked Mobs player docs page. Covers the BACKLOG entry "Creeper audit, open questions (2026-11-27)" with the owner's decisions of 2026-11-29. Delete once merged.

## Owner's decisions (2026-11-29)

1. **Cave creepers by day: yes.** "Cave creepers during the day, yes, and they should be Stone or a new deep slate variant."
2. **Open ground and pillars are for players only** (the owner's likely fix, taken): a creeper no longer digs a field to hide from a cow.
3. **Rough edges: fix each simply, no new AI phase** (owner: "keep it simple, do not invent a new AI phase"): unreachable cover jitter, endless backing away from a sneaking player in the open, walking straight back after running off in the open.
4. **Archers: no change, the current behaviour is the design.** A projectile hit sends the creeper running for farther cover (the flee, which fills its chase meter), and a hiss lit from beyond 7 blocks still defuses, as in vanilla.

## Player-facing changes (player docs page)

- Creepers now turn up by day too, but only where daylight doesn't reach: caves, under overhangs, under a roof. On the open surface (including under trees) they still only appear at night.
- A creeper underground doesn't leave when the sun comes up; it stays like any cave monster. Surface watchers still slip away out of sight by day.
- Creepers that first appear underground are camouflaged as rock: **stone** creepers, or **deepslate** creepers on deepslate or deep down (below y 0). Dripstone caves and sulfur caves keep their own dripstone and sulfur creepers. On the surface the biome skin is unchanged.
- New look: the deepslate creeper (16x and in the 32x pack).
- A creeper watching an animal no longer builds pillars or edges around it in the open; only players get that treatment.
- Sneaking up on a creeper in the open: it backs off to about 16 blocks and then holds there, watching you (it used to back away until it lost you).
- Chase a creeper off in the open and it stays off for about 10 seconds before creeping back.
- Shooting a creeper sends it running for farther cover (unchanged, now recorded as the design); a hiss lit from more than 7 blocks away still fizzles out.

## Spec facts and numbers (`specs/creepers.md`)

**Spawning** (replace "every 10 s at night (`isDarkOutside`)"):
- Every 10 s, a try for each player, day or night. At night as before. By day a spot must also be out from under the sky (`WatcherSpawning.underSky` false: a block other than leaves, or a fluid, above it), so by day watchers only appear in caves and under cover. Everything else unchanged: 15-21 blocks out, outside 70 degrees of view, a peek spot whose hidden place is out of sight, no other watcher within 48 (`WATCHER_SPACING`), vanilla's monster rules at the spot (`NaturalSpawns.allowed`).
- *Source check (26.3, `Monster.isDarkEnoughToSpawn`):* the rule rejects a spot when its raw sky light beats `random.nextInt(32)`, or its block light is over the dimension's limit (0 in the overworld), or its local brightness (sky light minus the time-of-day darkening, or block light) is over the dimension's `monster_spawn_light_test` sample (0-7 in the overworld). By day the open surface has brightness 15 and is always rejected; under an ordinary tree the ground sits at about 11-13 and is rejected too. But leaves dim sky light by 1 each and light falls 1 a block below them, so under a dense canopy (dark forest, big jungle trees) the ground can be 7 or less: vanilla does spawn monsters there by day (the known dark-forest daytime spawns). Our watchers would have appeared there and then left again at once, so the extra rule (by day: not under the sky, leaves aside) is the narrowest check that keeps daytime watchers to caves and cover, and it is the same test that decides leaving.
- `underSky(level, pos)`: `pos.y >= heightmap MOTION_BLOCKING_NO_LEAVES` at that column. Leaves don't count as cover from the sky; any other motion-blocking block or a fluid does (a branch log, a roof, glass, an overhang, water).

**Leaving by day** (replace "only while `Level.isBrightOutside()`"):
- `CreeperMind.tickLeaving` runs once a second for `watcher_for` creepers only while `Level.isBrightOutside()` **and** `underSky` at its block position; otherwise the countdown resets and it isn't leaving (the same reset as nightfall). So underground (or under any roof) it stays like a cave monster. A leaving creeper that walks under cover stops leaving; it starts again once back under the sky.
- `CreeperWatchGoal`: when the mind stops leaving, a LEAVE plan goes back to WATCH (before, a creeper still in LEAVE at nightfall stayed in LEAVE).

**Skins** (Biome skins, "How it's built"):
- Picked once in `ENTITY_LOAD` as before (every spawn path). New first rule: in a dimension with sky light (`dimensionType().hasSkyLight()`: the overworld, not the Nether or End), a creeper whose block position is not under the sky gets an underground skin, unless its biome is in the biome tag `bubbas_reworked_mobs:creeper_skin_kept_underground` (dripstone_caves, sulfur_caves), which keep their own skin.
- Underground skin: `deepslate` when the ground block (0.2 below its feet) is in block tag `bubbas_reworked_mobs:creeper_deepslate_ground` (deepslate, cobbled/polished deepslate and their stairs, slabs and walls, deepslate bricks and tiles (plain, cracked, stairs, slabs, walls), chiseled, infested and reinforced deepslate, the 8 deepslate ores) or below y 0; else `stone`.
- Under the sky the biome rule is exactly as before.
- Code: `CreeperSkins.pick`, `CreeperSkins.undergroundSkin`, `STONE`, `DEEPSLATE`, `DEEPSLATE_GROUND`, `KEPT_UNDERGROUND`.
- Skins table: add `deepslate | deepslate | underground on deepslate-family ground or below y 0`, and note `stone` is also the underground skin. Everywhere-else line: lush caves and deep dark creepers now get stone/deepslate when underground (they were vanilla).
- Art method: the script's `SKINS` has a `deepslate` entry (`block/deepslate.png`); the 32x uses CF32J's own `deepslate.png`. Credits updated in `mods/bubbas_reworked_mobs/CREDITS.md` and `resourcepacks/bubbas_32x/CREDITS.md`; `docs/art-todo.md` has a row.

**Open ground and pillars** (Watching, "Open ground" and "Pillars: Trigger"):
- Both only when the watched target is a player: after 3 empty cover searches in WATCH, the pillar try and the open-ground stance need `target instanceof Player`. A creeper watching an animal with no cover just stands and watches it (vanilla's strolling resumes once it stops watching, after 15 s).

**Rough edges** (Watching):
- *Unreachable cover:* a spot it walked toward but couldn't reach (the walk ended short), or couldn't start a path to, goes on a per-creeper list for `FAILED_SPOT_TICKS` (200, 10 s); every cover search (first spot, flee, hide, leave) skips those cells (`CoverFinder.findAll(.., skip)`). Not saved.
- *Sneaking up with no cover (HIDE, no spot):* it backs away (walk speed, 8 blocks at a time) only while closer than `FLEE_ESCAPE_DISTANCE` (16), then stops and holds there, watching, for as long as the player keeps sneaking (it still looks for farther cover every second). Before, it kept backing away until it lost the player.
- *Pause after a flee in the open:* the open-ground "walk toward the target" step (lost view for 1 s, or more than 13.5 off) waits until the flee pause is over: the same `APPROACH_AFTER_FLEE` (200 ticks, 10 s) that already held back creeping to closer cover. Edging away and backing off still work during the pause.

**Archers** (Watching, "Shot"): add "Owner's decision (2026-11-29): this is the design; a hiss lit from beyond 7 blocks still defuses, as in vanilla."

**Numbers table:**
- Watcher spawning: "every 10 s per player; at night anywhere vanilla allows, by day only out from under the sky (caves, cover); 15-21 blocks, outside 70 degrees of view, never within 48 blocks of another watcher".
- Leaving: "day and under the sky only; ...".
- New row: "Unreachable spot skipped | 200 ticks (10 s), `FAILED_SPOT_TICKS`".
- Sneak notice row: add "with no cover, backs off to 16 and holds".

**Builder's choice 10** (spawning) is replaced by the owner's decision above.

## Builder's choices (owner to review)

1. (builder) "Under the sky" means no block other than leaves (and no fluid) above the creeper's block, from vanilla's `MOTION_BLOCKING_NO_LEAVES` heightmap. Under a tree is surface (biome skin, leaves by day, no daytime spawn); under a branch log, a roof, glass or water counts as underground. One test decides daytime spawning, leaving and the skin.
2. (builder) Dripstone caves and sulfur caves keep their own skins underground (tag `creeper_skin_kept_underground`, data only); lush caves and deep dark creepers take stone/deepslate. Add a biome to the tag to keep its skin underground.
3. (builder) The deepslate layer is "below y 0"; above it, deepslate-family ground still gives deepslate.
4. (builder) The underground rule applies only in dimensions with sky light (overworld); Nether and End creepers keep their biome rule (vanilla look).
5. (builder) A failed spot is skipped for 10 s (`FAILED_SPOT_TICKS` 200).
6. (builder) Sneaked up on in the open it holds at the flee escape distance (16) rather than the open-ground 12, matching how far a flee goes with no cover.
7. (builder) A creeper watching an animal with no cover stands and watches it (no open-ground distance keeping for animals at all).
8. (builder) The daytime spawn check sits in `trySpawnFor` (so commands and tests get it too), and the spawner's tick no longer checks the time.

## Test objectives (Milestone test objectives, `CreeperGameTest`)

All milestone, each checked to fail with its fix reverted:
- `watcherSpawnsInCaveByDayAndStays`: by day, in a stone-roofed, walled field (a dark cave), a watcher spawns under the roof, wears `stone`, and with `leaveIn(0)` neither starts leaving nor vanishes in 80 ticks.
- `noSurfaceWatcherByDay`: by day, 60 ticks of `trySpawnFor` on the open field place nothing; `underSky` is true under a leaf block and false under stone.
- `undergroundCreepersWearStoneOrDeepslate`: under a stone roof, stone on stone, deepslate on deepslate, dripstone in a dripstone-caves biome; under the sky in a birch forest, birch.
- `noOpenGroundOrPillarForAnimals`: mobGriefing on, open field, watching a cow for 200 ticks: never open ground, never carries a block, no pillar.
- `unreachableCoverIsNotRetried`: a wall whose whole shadow is fenced off with 2-high glass and reachable cover elsewhere: it tries a fenced-off spot, never re-picks a failed one within 10 s, and settles behind cover it can reach.
- `sneakedUpOnInTheOpenItHoldsAtADistance` (camp_field, 32 x 48): mobGriefing off, a player sneaks 2.6 blocks at it; it keeps watching, is 15-18.5 blocks off 200 ticks later and doesn't move over the next 60.
- `afterRunningOffInTheOpenItPauses` (camp_field): walked at in the open, it runs past 14 blocks and doesn't come back more than 1.5 blocks closer over the following 100 ticks (inside the 10 s pause).
- Sky access: game test structures get a barrier ceiling unless `skyAccess = true`, and barriers block the heightmap, so tests that need the open sky (`biomeCreepersKeepTheirSkins` in core, `watcherLeavesOutOfSightByDay` and the new skin and spawn tests) now set `skyAccess = true`. Worth a line in `docs/knowledge/` (game tests): anything that reads `canSeeSky` or a heightmap needs it.
- Not yet tested (objective): the spawner's tick runs by day (it skips on the game test server; `trySpawnFor` carries the day rule and is tested).
- Client part `biomecreepers`: the skin row now has 21 skins (6 shots, `biome-creepers-0..5`), deepslate after stone; new shot `biome-creepers-cave` (and `-32x`): a dim cave (light 9), deepslate half on the left with a deepslate creeper, stone half on the right with a stone creeper.

## Screenshots checked (16x and 32x)

`build/creeper-backlog-shots/` in the builder worktree: `0011_biome-creepers-4.png`, `0021_biome-creepers-4-32x.png` (snow, stone, deepslate, mushroom stem: deepslate reads clearly darker than stone, face visible), `0016_biome-creepers-cave.png`, `0026_biome-creepers-cave-32x.png` (both creepers blend into their rock; faces readable in the dim light), plus the unchanged `creepers` part shots (peek, window).

## Open

- Pre-existing, not changed: with no cover, a flee ends the first time `DefaultRandomPos.getPosAway` finds no spot (near a drop or a wall it can stop short of 16 blocks). It made the open-flee test flaky on the small 24 x 16 field; the test now runs on the 32 x 48 camp field. Owner may want a flee that tries again before giving up.
- `tools/creeper-biome-textures.py` calls `Image.get_flattened_data` (Pillow 12+); the owner's PC has Pillow 9.2, so the run used a small shim (`get_flattened_data = getdata`). Regenerating also changed the 32x `sulfur.png` slightly; that change was discarded (only `deepslate.png` is new).
