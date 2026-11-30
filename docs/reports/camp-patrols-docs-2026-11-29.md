# Camp patrols: docs report (2026-11-29)

For merging into `specs/monster-camps.md` ("Camp patrols", "Builder's choices", "Open", "Milestone test objectives", "Tests"), `BACKLOG.md` and the Reworked Mobs player page. Project C1 reworkedMobs.

## 1. Patrol state is saved

- **Spec (Camp patrols, Code / Saved site fields):** a camp's last patrol is saved with the camp: `CampSite.Patrol` (its members' UUIDs and the game time it appeared), field `patrol` (`members`, `spawned_at`) in the nested `CampSite.Extras` map codec (the record codec's sixteen-field limit). `CampPatrols` reads and writes `site.patrol` (no more in-memory map) and marks the camps changed (`CampSites.save`) when a patrol spawns. Game time is saved with the world, so the 5-minute cooldown carries over a restart; a patrol whose members are still loaded and alive still holds the camp's next one back, as before.
- **Old saves:** a site with no `patrol` field reads as no patrol, cooldown over (so after the update each camp can send one patrol, then the saved cooldown applies).
- **Replace** in Builder's choices: "Patrol state (live patrol, cooldown) is kept in memory, not saved: after a restart every camp can patrol at once." with "Patrol state (the last patrol's members and when it appeared) is saved with the camp; the spread-grid cells already read for camps (`CampPatrols.registerAround`) are still a per-session cache."
- **Remove** from Open ("Patrols, playtest"): "Patrol state isn't saved (see Builder's choices)."
- **BACKLOG.md:** remove "Camp patrols aren't saved".
- New test hook: `CampSites.reloadFromSaved(level)` (drops the in-memory camps so the next lookup reads the saved attachment), like `SpiderTerritories.reloadFromSaved`.
- **Player docs:** restarting a server or reloading a world no longer lets every camp send a patrol at once; a camp that just sent one waits its usual few minutes.

## 2. Flaky `membersStayNearTheLeader`: a real behaviour bug, two causes

The test never had a wrong limit; members really did drift off. Traced with per-tick positions, then measured with a throwaway test that walked a patrol for 400 ticks (18 patrols per build, random seeds):

| | worst spread over 400 ticks | worst inside the test's window | over 16 |
|---|---|---|---|
| before | 6.0-18.8 (median ~12) | up to 14.1 | 2 of 18 |
| after | 2.0-7.4 (median ~4) | up to 6.4 (the spawn spread) | 0 of 18 |

- **Cause 1, followers picked their own random steps.** Each follower ran the leader's step logic toward the leader's step: aim 40 % to the side, then `LandRandomPos.getPosTowards` (any land spot up to 10 blocks off, within 90 degrees of that aim). So a follower standing next to the leader's step went up to 10 blocks past or beside it, and two followers could go opposite ways. Fix (`CampPatrolGoal.tick`): only the leader picks steps; a follower walks to the step the leader handed it and, within `PATROL_FOLLOWER_ARRIVE` (3) of it, drops it and idles (vanilla idle goals) until the leader hands the next. The step is a `LandRandomPos` land spot, so followers still never aim at water.
- **Cause 2, a fresh patrol froze for 10 seconds.** On its first goal tick a just-spawned mob isn't on the ground yet, so both paths failed and it took the "stuck" branch: a random step and `PATROL_STUCK_COOLDOWN` (200 ticks) off the goal, while its followers strolled. Fix: the goal waits while the mob can't path (not on the ground, not in water, not riding: the same conditions as vanilla's `GroundPathNavigation.canUpdatePath`).
- **Also:** a step that `LandRandomPos` couldn't find aimed to the side now tries once straight at the target before the random step and wait. The spec already said "A failed step tries the target directly"; the code only did that for a failed path, not for no step found.
- **Spec (Moving together):** replace "handing each step to the members within 16 blocks, who walk at 1.0" with "handing each step to the members within 16 blocks, who walk straight to it at 1.0 and wait there (within 3) for the next one". Add: "A mob that can't path yet (a fresh spawn still in the air) waits instead of counting as stuck."
- **Numbers table:** `PATROL_FOLLOWER_ARRIVE` 3.0 (new).
- **Test unchanged** (limit 16 = `PATROL_COMPANION_RANGE`, the range that keeps a member in the patrol).
- **quality.md flake table, Reworked Mobs:** `CampPatrolsGameTest.membersStayNearTheLeader` ("worst 16.97") | Real bug: followers picked their own random 10-block land steps toward the leader's step (up to 10 off it), and a fresh patrol froze for 200 ticks when its first path failed in the air | Followers walk to the leader's step and wait; the goal waits until the mob can path. Loop count: 34 runs of the whole class after the fix, `membersStayNearTheLeader` passed all 34.
- **BACKLOG.md:** remove `CampPatrolsGameTest.membersStayNearTheLeader` from "Flaky tests, unfinished".
- **Player docs:** patrols keep together better: members follow the banner carrier in a tight group instead of straggling, and a patrol sets off as soon as it appears.

## 3. New milestone tests (`CampPatrolsGameTest`)

Replace the "Not covered" sentence in the patrol objective and the "Objectives, no test yet (owner playtest, 2026-11-25)" line under Tests with:

- `noPatrolSpawnsInAFireWard` (`camp_night`): lit fires buried a block under the ground (so no light reaches the spawn spots; the block-light rule can't stand in for the ward): a lit campfire and a lit soul campfire under two of the four spawn squares, 24 tries: no member within the ward (6 across, 3 up and down) of either fire, and patrols still come from the other side (at least 20 of 24); all four squares warded: 24 tries, no patrol. Checked that it fails with the ward check taken out.
- `aboutOneLeaderInFourDropsAMap` (`camp_night`): 400 patrol leaders killed (the real death event): 70-130 maps (100 expected, 3.5 sigma).
- `patrolBesideALakeStaysDry` (`patrol_walk`): a 9-wide land strip between two lakes 11 wide and 3 deep (wider than a step, so no land across the water is in reach); a zombie patrol walks along it for 300 ticks (the leader at least 5 blocks); no member is ever in the water.
- `skeletonLeaderBurnsInDaylight` (`camp_noon`): the leader holds its banner in its off-hand and has none on its head; with vanilla's random helmets taken off, the leader and every follower catch fire in the sun.
- `patrolStateSurvivesAReload` (own environment `patrol_save`, since the reload swaps every camp of the level for its saved copy): a patrol, then the camps saved, decoded and reloaded: the patrol's members and time are read back and the cooldown still blocks a second one; with the saved time moved past the cooldown, the live patrol still blocks it; with the patrol gone, the camp sends another; with the `patrol` field removed (an old save), the camp has no patrol and sends one.
- New test environment `test_environment/patrol_save.json` (night, 18000).

## Results

- `camp_patrols_game_test_*` (10 tests) looped 34 times after the goal fix: `membersStayNearTheLeader` 34/34. The new lake test failed twice in its first 24 runs (leader progress only, never wet) while it was 7 wide and asked for 8-14 blocks of walking; widened to 9 and time-boxed, the last 10 loops (plus 18 traced copies) passed.
- All 51 `camp*` milestone tests pass; core suite 22/22.

## Open (for the spec's Open list)

- **Patrol stalls on narrow land (playtest):** a leader whose step search finds no land spot (both the side-aimed and the direct try; likely on a strip a few blocks wide between waters) takes vanilla's stuck branch: a random 8-block step, then 200 ticks off the patrol goal. In the lake test this happened about once in 9 patrols in 300 ticks. Not changed (vanilla's rule); worth watching along rivers and coasts.

## Builder's choices

- **(builder)** A follower near the leader's step drops it and idles with vanilla's goals (looks around, a rare stroll) rather than standing frozen under the patrol goal; with no leader left, it is then just an ordinary mob, as "a member with no companions left stops patrolling" says.
- **(builder)** The fire ward test buries its fires to separate the ward rule from the light rule. Fires on the surface are also kept off by the light rule (light 15 near a campfire, patrols need 8 or less).
