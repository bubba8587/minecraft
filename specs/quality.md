<!-- dte:A4 -->
# Quality

## Every mod has automated game tests that must pass before release

- Each mod ships with Fabric game tests covering its main behavior.
- The build that publishes a release runs all of them first (core and milestone, below).
- Packs get the equivalent: they are loaded on a headless server and must load clean.

## Which test: the fastest one that answers the question

Pick by the question, not by habit. Each step down the table costs more, and a client boot is the last resort, not the default.

| Question | Use | Time (cloud) |
|---|---|---|
| Is this maths right? Does this state machine end up where it should? | a JUnit unit test, `mods/<mod>/src/test/java` (`./gradlew :<mod>:test`). No server; mixins applied; call `Bootstrap.bootStrap()` only if it touches items or blocks | 4 s, 9 s with the bootstrap |
| What numbers does it come to, next to vanilla's? What did this mob do, tick by tick? | a report (below): `python3 tools/report.py <mod> [name]` | ~16 s |
| Does it work in a real world? | a server game test, alone: `./gradlew :<mod>:runGameTest -PgametestFilter=<selector>` | ~20 s |
| What does it look like? | one client test part (`-PclientTests=<part>`), then read the PNG | 25-60 s |
| What does the owner's world look like here? (a playtest report with a seed, F3 position and facing) | the playtest mirror: `python3 tools/probe.py --seed <seed> --pos <x y z> --rot <yaw pitch> [--mods slug[@version] ...]`. A normal world at that seed with every Bubba's mod (`-PallOurMods`) plus the named Modrinth mods, one screenshot from that spot (to `build/probe.png`, overwritten each run, or `--out`), every structure start reaching within `--radius` chunks (id, start chunk, piece centres), every Wanderings site record there, and our structure sets' placement as the game loaded it (catches a config freezing our spacing, like Cristel Lib's). Wanderings client part `probe`, run only with `-Pprobe=<json>` | ~3-5 min |
| Does the whole release work? | the release milestone below | minutes |

- **Run only the tests a change touches** (owner, 2026-11-30): the test files for the changed code, by name with `-PgametestFilter`. A whole mod's suite (`build -PmilestoneTests`) is for release milestones and for merging work nobody has run yet (an audit's compiled-only fixes, say); a shared helper's change runs the tests of the things that use it, not every suite.
- **Don't test the dice, or anything only long play shows** (owner, 2026-11-30): no checks of loot, spawn or other random rates, and no slow or many-trial tests of feel, pacing or how often things turn up across a world. Check that our entry is in the table, deterministically (`LootLook` in `gradle/shared-gametest/`: a loaded table's item entries and their chance, read from the table's codec JSON, no rolling); the owner judges the rest by playing (CLAUDE.md, `docs/process/deciding.md` 'Leave the long view to play'). A check of our own code's decision stays, as a fact that can't fail by chance ("with the mod some gear is gemmed", "never a diamond in a room chest").
- **A number never needs a client.** Densities, spawn rates, loot totals, eruption counts, break times, timings: a report or a unit test. Client parts that measure numbers are moved to reports when touched.
- **Logic goes where a unit test can reach it.** A rule that is pure maths or a state machine lives in a plain class the mixin or goal calls, so JUnit tests it without a level (`docs/knowledge/testing-debugging/README.md`, unit tests).

- **Build and test only what you touched:** `./gradlew :<mod>:build`, not `./gradlew build`.

## Client test parts

Run only the parts a change touches: `-PclientTests=talisman,gait`. Screenshots default to FOV 90 (the shared test mixin `ScreenshotFovMixin`; vanilla's default is 70), so a shot shows its surroundings; a test sets its own FOV only for a close-up. Things that sit in the world (structures, sites, mob camps) also get a shot in a normal-preset world at a fixed seed, as `campnatural` does, so they're judged where generation puts them. Teleports and summons write coordinates as doubles (`%.2f`, `Locale.ROOT`), never an int with `.5` pasted on: test worlds are superflat with the ground below 0, where that lands a block off (`vanilla-lint.py` rule `neg-coord`; old hits are in its baseline to fix as their parts are next re-shot). Each mod's `ClientTests` helper holds the names its tests answer to (`grep -rn "ClientTests.run(" mods/<mod>/src/gametest`). Today: Reworked Mobs: sleepers, displays, gait, creepers, endermen, drowned, boatlag (only when named: what a boat break costs, client and server), factories, graves, camps (campnatural alone: the natural camps and their trees), outposts, pillageroutposts, traderposts, prone, soulfire, phasing and more; Totems & Artifacts: talisman, warding, wardlinks, wardcastle (about 4 min), runes, totems, statues, crypts; Reworked Beacons: beacons; World Tweaks: lava, soullava, lavafishing, deepsea, vinesnatural (only when named: natural Swinging Vines per chunk round a jungle and a swamp, about 1 min), golem, golem-looks (only when named), scuttler, stoker; Reworked Mining: nodrop; Infused Gems: worn and more; Wanderings: sites, sitesnatural (every kind where generation put it, above ground and in caves, about 2 min), wanderiteblock, wanderers (the four traders side by side), wanderitetrades (each trader's trade screen at its Wanderite trades, the vanilla trader's at 16x and 32x), structures (each structure's pieces on sky islands and the Spyglass view through an arch, which solves it; about 2 min), structuresnatural (the three structures where generation put them at seed 20261207, `/locate` for each, the Spyglass view from a natural arch and realized counts; about 3 min), probe (the playtest mirror, only through `tools/probe.py`). The test world tour: `./gradlew :testworldshots:runClientGameTest -PclientTests=<stations>` (`specs/testworld/README.md`).

- **Render distance:** a client test that changes render distance calls `mc.options.broadcastOptions()` afterwards; otherwise the server keeps sending chunks for the old distance, far terrain never renders and `waitForChunksRender` times out. `vanilla-lint.py` rule `render-distance` refuses a `renderDistance().set(` with no `broadcastOptions()` after it in the same block. Fabric's `waitForChunksDownload` and `waitForChunksRender()` check a square of chunks, but the server sends a round area: at render distance 8 the four corner chunks never come and the wait times out (seen in the probe). Wait on the round area instead (`ChunkTrackingView.isInViewDistance`, as `ProbeClientGameTest.waitForView` does), then `waitForChunksRender(false, ticks)`.
- **Software rendering is slow at full size:** under xvfb every frame is drawn on the CPU, so a 1280x720 window crawls while hundreds of chunk sections upload; the probe waits for chunks at 320x180 and resizes for the shot.

## Reports

A report is a game test that writes text instead of asserting: a table of numbers next to vanilla's, a mob's state timeline, a density count. Agents read it in seconds; the owner reads it instead of playing to find a number.

- **Write:** a class `<Mod>Reports` in the mod's gametest source set, listed under `"bubba-report-gametest"` in `src/gametest/resources/fabric.mod.json`. Each `@GameTest` method builds a `Report` (`gradle/shared-gametest/.../Report.java`: `line`, `table`, `vs(ours, vanilla)`, `flag`) and calls `write()`. Model: `MiningReports.curve`.
- **Run:** `python3 tools/report.py <mod> [method]` (`--list` shows every report). It runs only the report tests (`-Preport=<name>`), prints what they wrote (`mods/<mod>/build/reports/bubba/`), and never counts as a passing test run.
- **One source for numbers in specs:** a spec shows a report by holding `<!-- report:<file> -->` and `<!-- /report:<file> -->`; `report.py` rewrites what's between them. Never type out a table the code can print.
- **Flags:** `report.flag(...)` lists numbers that look wrong under "Check these" (far from vanilla, outside their range). Read the flags and the "vs vanilla" column before showing the owner anything (`docs/process/tuning.md`).
- Every tuning class (`*Tuning`) gets a report the first time its numbers change.

## Tick budget

How much server time the whole set costs when many of its systems work at once. Lag spikes so far (2026-12-07) were vanilla first-use costs (the first pickup) made worse by our code stacking work on the same tick; nothing measured the set's server time per tick until this.

- **The busy scene** (`BusyScene` in Wanderings' gametest source set: its test game loads 7 of the 8 mods, every one but Reworked Mining, which has no per-tick code). 128 x 128 blocks built 9000 blocks from the test areas on forced chunks (`TickingChunks`), on a stone stage 14 deep, in its own environment `busy_night` (midnight; mob griefing off so creepers don't crater it; natural spawning off so every run has the same cast). In it: a medium skeleton camp with its roster spawned; 8 sleepers and a note block played every 1.5 s; 3 creepers watching a survival player who stands still behind a wall; a nest spider in a closed room; a drowned lurking in a pool's shallows; a Stoker (chest of raw iron, coal and beef, a furnace and a smoker), a Scuttler carrying a full barrel between sculk patches, a Tether cycling two lodestones with a pig on its lead, an Amethyst recording a note block; a Glimmer bound to the walker; 4 Warding statues closing a 20-block ward; a one-layer beacon holding a speed gem and one holding a Totem of Growth with saplings; Soulfire Lava; Wanderings sites; and a survival player sprinting a loop through all of it (unhurtable through Resistance V, still targeted). 100 ticks of warm-up, then 600 recorded.
- **Measuring** (`gradle/shared-gametest/.../TickRecorder.java`, mixins `TickCostMixin`, `BlockEntityTickCostMixin`, `ServerTickCostMixin`, inert unless a recorder runs): each server tick's wall time (the server's own tick times), its server thread CPU time and the stop-the-world garbage collection in it; entity ticks by type and block entity ticks by type; and with sampling on, the server thread's stack about every half millisecond, summed by our outermost frame (a class of ours, or a mixin handler merged into a game class).
- **Report:** `python3 tools/report.py wanderings busyScene` writes `busy-scene` (below) and `busy-scene-slow-ticks` (the 3 slowest ticks by CPU, and where the server thread was in each).
- **The budget:** milestone `BusySceneGameTest.busySceneStaysInBudget` fails if the 95th-percentile tick is over **25 ms** or the worst tick after warm-up over **75 ms**, both server thread CPU time. About 3x what was measured (3 runs on 2026-12-07 without sampling: p95 7.2, 8.1, 7.5 ms; worst 16, 20, 25 ms), so a change that adds a few ms to every tick or one stacked spike shows, and the machine's noise doesn't. 25 ms is half of vanilla's 50 ms tick; 75 ms is a tick and a half, a visible stutter. CPU time, not wall time: on a shared machine (4 cores, another build running) wall time measured the machine (p95 13 to 19 ms over the same runs) and one garbage collection pause a run (33 to 68 ms in a single tick), neither of them our code. 3 of 3 runs passed (14 s each).
- **What it found** (2026-12-07): no steady hot spot. Our code is about 3 ms of a 4 to 7 ms mean tick, spread thin: woken zombies about 0.18 ms each a tick against a vanilla skeleton's 0.1, statue pulses 0.15 ms a tick (each pulse searches the statue POIs round every statue of its group), each golem about 0.1 to 0.2 ms. The worst tick each run (16 to 34 ms CPU, 20 to 33 ticks into recording) is a first use: the Scuttler's first trip underground saves it to NBT (`ScuttlerTransit.send`), and the JVM's first entity save loads and links classes; it happens once a game, like vanilla's first pickup.

<!-- report:busy-scene -->
Every mod but Reworked Mining (no per-tick code) loaded, at night, 128 x 128 blocks far from the test areas: a medium skeleton camp with its roster, 8 sleepers and a note block, 3 watcher creepers on a stood-still player, a nest spider, a lurking drowned, Stoker, Scuttler, Tether and Amethyst golems at work, a Glimmer, 4 Warding statues closing a ward, a gem beacon and a Totem of Growth beacon, Soulfire Lava, Wanderings sites, and a survival player sprinting a loop through it all. 100 ticks of warm-up, then 600 ticks recorded (server tick time, the whole tick; the game test server runs flat out, so this is work, not waiting).

| Tick | Server time (ms) | Share of vanilla's 50 ms tick | Server thread CPU (ms) |
|---|---|---|---|
| Median | 4.5 | 9.01% | 3.31 |
| 95th percentile | 13.14 | 26.28% | 6.94 |
| Worst | 46.79 | 93.58% | 16.81 |
| Mean | 5.74 | 11.49% | 3.76 |
| Entity ticks (mean) | 3.5 | 7.01% |  |
| Block entity ticks (mean) | 0.11 | 0.22% |  |

Garbage collection (the JVM's stop-the-world pauses, counted in the tick they fell in): 47 ms over 2 ticks. Server time is wall time: it also counts collections and the machine's other work; CPU time is the server thread's own work.
Entities in the scene at the end: 32 (skeleton 8, bubbas_reworked_mobs:woken_skeleton 4, bubbas_reworked_mobs:woken_zombie 4, creeper 3, player 2, bubbas_reworked_mobs:nest_spider 1, bubbas_reworked_mobs:spider_nest 1, bubbas_world_tweaks:amethyst_golem 1, bubbas_world_tweaks:glimmer 1, bubbas_world_tweaks:scuttler_golem 1, bubbas_world_tweaks:stoker_golem 1, bubbas_world_tweaks:tether_golem 1, drowned 1, horse 1, leash_knot 1, pig 1).
Packets sent to the two players: 5.4 a tick.
Scene: camp roster 8; 3 of 5 Wanderings sites placed.

**Entity ticks by type** (mean ms a tick; our minds and mixins run inside these):

| Type | ms a tick | Ticks of it a tick |
|---|---|---|
| skeleton | 0.73 | 8.01 |
| bubbas_reworked_mobs:woken_zombie | 0.56 | 4.01 |
| creeper | 0.43 | 3.01 |
| bubbas_reworked_mobs:woken_skeleton | 0.34 | 4 |
| drowned | 0.23 | 1 |
| horse | 0.21 | 1 |
| bubbas_reworked_mobs:nest_spider | 0.18 | 1 |
| bubbas_world_tweaks:glimmer | 0.18 | 1 |
| pig | 0.17 | 1 |
| bubbas_world_tweaks:stoker_golem | 0.16 | 1 |

**Block entity ticks by type:**

| Type | ms a tick | Ticks of it a tick |
|---|---|---|
| beacon | 0.05 | 2 |
| furnace | 0.04 | 1 |
| campfire | 0.01 | 1 |
| smoker | 0.01 | 1 |

**Our code** (the outermost frame of one of our mods in 2710 stack samples of the server thread, about one each half millisecond; ms a tick is the share of samples times the mean tick):

| Entry point | Share of samples | ms a tick |
|---|---|---|
| bubbas_reworked_mobs: WokenZombie.tick | 10.63% | 0.61 |
| bubbas_reworked_mobs: WokenSkeleton.tick | 5.54% | 0.32 |
| bubbas_reworked_mobs: NestSpider.tick | 3.25% | 0.19 |
| bubbas_reworked_mobs: CreeperWatchGoal.tick | 2.62% | 0.15 |
| bubbas_world_tweaks: GlimmerEntity.tick | 2.51% | 0.14 |
| bubbas_totems_artifacts: TotemStatueBlock.tick | 2.36% | 0.14 |
| bubbas_world_tweaks: StokerGolem.tick | 2.25% | 0.13 |
| bubbas_world_tweaks: ScuttlerGolem.tick | 1.51% | 0.09 |
| bubbas_reworked_mobs: Creeper.handler$zje000$bubbas_reworked_mobs$brm$senses | 1.37% | 0.08 |
| bubbas_totems_artifacts: Growth.lambda$initialize$0 | 1.33% | 0.08 |
| bubbas_world_tweaks: TetherGolem.tick | 1.25% | 0.07 |
| bubbas_world_tweaks: AmethystGolem.tick | 1.22% | 0.07 |
| All our code | 43.06% | 2.47 |

The slowest ticks' stacks: build/reports/bubba/busy-scene-slow-ticks.md (printed by the same run).
<!-- /report:busy-scene -->

## Test suites: core and milestone (test-lite, owner's standing instruction)

The owner, for speed: "For things that you are confident in, write down the test objectives and what they SHOULD achieve, but separate out those tests and do not run them except upon major release milestones. This should be an ongoing policy as part of speedy development." Every commit stays in history, so a test that isn't run every day is still there to run (or write) later.

- **Core suite (every build, every push).** A small smoke set per mod: the mod loads, and each main mechanic works at least once.
  - **Exactly one smoke test per main mechanic** (owner, 2026-11-30): a main mechanic is a system in `specs/STATUS.md` (Reworked Mobs: undead, graveyards, camps, spiders, creepers, drowned, endermen, Fabricators, Wither Captain, Boss Piglin, Soulfire) or a `built:` line of a smaller mod (one per artifact, golem, station). The kept test is the one that proves the mechanic's core behaviour at all, the fastest of those; a second check of the same mechanic is milestone. Prefer tests in the default environment: each other test environment is its own batch, run one after another.
  - Current sizes (2026-11-30, the shared name check not included): Extra Recipes 3, Reworked Beacons 3, Reworked Mining 5, Infused Gems 7, World Tweaks 7, Totems & Artifacts 13, Reworked Mobs 11 (refmod 4). Each mod's tests spec lists its core tests.
  - One class per mod, `<Mod>CoreGameTest`, listed under `"fabric-gametest"` in `src/gametest/resources/fabric.mod.json`.
  - A core test usually just calls a test method that lives in a milestone class next to its helpers. That method has no `@GameTest` of its own (the core class carries the annotation: environment, structure, ticks), so the full suite runs each test once.
- **Milestone suite (release milestones only).** Every other server game test class, plus every client game test and the test world screenshot tour.
  - Milestone classes are listed under `"bubba-milestone-gametest"` in the same `fabric.mod.json`. Fabric ignores that key; with `-PmilestoneTests` the build appends it to `"fabric-gametest"`.
  - Each mod's spec has a "Milestone test objectives" section: one line per milestone class saying what it proves.
- **Confident new work:** write the objective (one line in the spec's "Milestone test objectives") instead of a test. Writing the milestone test code is optional until the release.
- **Not confident** (a new kind of mechanic, fiddly maths, an area with past bugs): write the test. It is a milestone test, unless it is the mechanic's first smoke test, which goes in core.
- **Bug fixes** ship with a milestone test that would have caught the bug, or at least a written objective for one.
- **Visual checks stay** (CLAUDE.md, Quality bar): when something visible changes, run only that client test part (`-PclientTests=<names>`) and look at the screenshots. Full client runs and the tour are milestone.
- **A release milestone** (before tagging `<project>/v<version>`):
  1. run everything: `./gradlew :<mod>:build :<mod>:runClientGameTest -PmilestoneTests`, plus the tour and the pack checks;
  2. write the tests for any objective that has none yet, where it matters for the release;
  3. fix whatever fails before tagging. CI runs the full suite again on the tag.

### How the build does it (`gradle/fabric-mod.gradle`)

- `processGametestResources` merges the milestone list into `"fabric-gametest"` when `-PmilestoneTests` is set.
- **Skipping unchanged runs:** server game tests skip themselves when the mod's compiled code and resources match the fingerprint of the last passing run. `-PrerunGametests` forces a run.
  - The fingerprint records which suite passed: a full pass also covers core; a core pass never counts as a full one.
  - It also includes the jars of the Bubba's mods on the test runtime (every mod this one requires, and theirs: `gradle/bubbas-deps.gradle`), so a change in a required mod reruns this one's tests.
  - A filtered run (`-PgametestFilter`) never records a pass.
- `-PgametestFilter=<selector>` runs only the matching tests (vanilla's selector, one pattern, a wildcard only at the end: `*outpost*` finds nothing, `…:camps_game_test_outpost*` works; ids are `<modid>-test:<class_in_snake_case>_<method_in_snake_case>`, e.g. `bubbas_world_tweaks-test:*golem_game_test_*`). Add `-PrerunGametests` when nothing changed since a passing run, or the filtered run is skipped as unchanged.
- `runClientGameTest` is skipped unless `-PclientTests=<names>` or `-PmilestoneTests` is given.
- The configuration cache and the skip-unchanged fingerprint are measured speedups: don't undo either without measuring.

## Speed

The owner never runs builds or tests; agents keep this loop fast unprompted (CLAUDE.md). Timings with a warm Gradle daemon; "cloud" is the cloud container, "PC" the owner's PC.

| Step | Before | Now | How (where measured) |
|---|---|---|---|
| No-op compile of one mod | 14 s | 2 s | configuration cache on (`gradle.properties`) (cloud) |
| `:<mod>:build`, nothing changed | 17 s | 1 s | game tests skip when code and resources match the last passing run (cloud) |
| `:<mod>:build` after a code change | 16-22 s | 16-22 s | game test server boot dominates, about 10 s (cloud) |
| `:packcheck:build` after a datapack edit | 23 s | 23 s | same (cloud) |
| Client game test (one mod) | 25-60 s | same | client boot on software Vulkan (cloud) |
| One targeted client test (`-PclientTests=talisman`) | 56 s (all of Reworked Mobs') | 25-27 s | named filter: a skipped test doesn't even create its world (PC) |
| `tools/packload.py` | 60-90 s | same | vanilla server start and world generation (cloud) |
| Infused Gems: all client tests (5 parts, 13 screenshots, one world) | - | 25-37 s | one part (`-PclientTests=worn`) 22-29 s |
| Test world screenshot tour (`:testworldshots:runClientGameTest`, all mods) | - | ~50 s | spectator plus `tp` per shot, waits only for chunk render and 5 ticks (PC) |
| Extra Recipes: server tests after a change (`-PrerunGametests`) | 11-13 s full (12 tests) | ~10 s core | test-lite core suite; server boot (~9 s) is the floor (PC) |
| Infused Gems: server tests after a change | 12-15 s full (about 80 tests) | ~10 s core (8) | same (PC) |
| Infused Gems: full suite (`-PmilestoneTests`) | - | 23.8 s whole build (76 tests); core 15.3 s (8) | the core loot check is 8 rolls a table, not 16,000 (PC) |
| Reworked Mobs: server tests after a change | 28.6 s core (34 tests) | 19.7 s core (12 tests at the time); full suite ~23-38 s (125) | core trimmed to one smoke test per mechanic (PC) |
| Reworked Beacons: server tests after a change | not measured yet | core (4) | |
| Core suites trimmed to one smoke test per main mechanic: whole `:<mod>:build -PrerunGametests` (game test phase in brackets) | World Tweaks 20.3 s (3.3 s, 19 tests); Totems 20.0 s (4.7 s, 18, 4 batches); Mobs 25.3 s (9.3 s, 20, 10 batches); Gems 17.7 s (2.4 s, 8); Mining 22.6 s (2.2 s, 6); Beacons 16.0 s (1.8 s, 4) | World Tweaks 16.9 s (2.6 s, 7); Totems 17.4 s (3.7 s, 13, 3 batches); Mobs 23.5 s (8.2 s, 11, 7 batches); Gems 15.9 s (2.6 s, 7); Mining 16.6 s (2.4 s, 5); Beacons 15.4 s (1.5 s, 3) | server boot (~12 s) is the floor; what's left to save is test environments, each a batch run in turn (Mobs keeps 7). Extra Recipes unchanged as the noise check: 16.4 s then 15.8 s; the first "before" builds also paid a configuration cache miss (cloud, 2026-11-30) |
| refmod: server tests on every build | 22 tests | 3 core | test-lite |
| Client tests on the default loop (per mod) | 32 s (Extra Recipes), 40 s+ (Infused Gems), 59 s (Reworked Mobs), 72 s (tour) | 0 s (skipped); one part 25 s | client tests and the tour are milestone; agents run only the parts they changed (PC) |
| Switching suites (`-PmilestoneTests` on or off) | - | +2-3 s once | one configuration cache entry per property set; gametest resources reprocessed |
| `pack.py check` / `packload.py` / `packtest.py` | - | 0.4 s / 15 s / 14 s | fast enough to stay on every push (PC) |
| A question that needs a number (mining break times for 9 tools on 17 blocks, vs vanilla) | client part or hand-typed table (25-60 s, or a recompute by hand) | 16 s | `tools/report.py mining curve`: a report game test, no client (cloud, 2026-11-30) |
| A unit test (maths, a state machine) | a server game test (~20 s) | 4 s (no bootstrap), 9 s with `Bootstrap.bootStrap()` | JUnit through fabric-loader-junit (cloud, 2026-11-30); the shared `Phases` tests run in 0.1 s |
| Full server suites with shared test isolation | - | Mining 13 in 26 s, Extra Recipes 16 in 19 s, Beacons 7 in 18 s, Gems 80 in 24 s, World Tweaks 38 in 24 s, Totems 70 in 27 s (40 s with Mobs and Beacons), Mobs 278 in 68 s | whole build, `-PmilestoneTests -PrerunGametests` (cloud, 2026-11-30) |
| Number-measuring Mobs checks (camp density, patrol coverage, trader posts, Fabricator light, cairn pace) | client parts (`campsurvey`, `traderposts`, `factories`, `cairnsim`: 60 s to hours) | server reports via `tools/report.py mobs <name>` (~45-55 s each, no client boot, auto-updates specs) | `MobsReports` evaluates normal-overworld `Structure.generate` in memory and live `EndermanTuning` (cloud, 2026-12-03) |
| `build -PmilestoneTests -PrerunGametests` per mod with every Bubba's mod it requires on the test game (B22 oneModSet) | each mod alone: Beacons 15, Recipes 16, Gems 20, Mining 20, World Tweaks 22, Wanderings 44, Totems 48, Mobs 128 s | Beacons 23, Recipes 24, Gems 24, Mining 27, World Tweaks 23-32, Wanderings 32, Totems 29-49, Mobs 121 s | the other mods' jars are built once and reused; Beacons has no Bubba's dependency and still went 15 to 23 s, so most of the rise is the machine (cloud, 2026-12-07) |

**Next candidates:**
- run the game tests of several mods in one server boot;
- a smaller or void test world for packload;
- reuse the packload world between runs;
- cache the client game test's world.

## CI on GitHub

`.github/workflows/build.yml`, test-lite:

- **Every push and pull request:**
  - mods: `texcheck.py`, `vanilla-lint.py --check`, `recipe-unlocks.py --check`, `advancements.py --check`, `docs-check.py` (links, the docs index, comments are labels), then `./gradlew build` (core server game tests);
  - packs: `pack.py check`, `packload.py`, `packtest.py` (under a minute together).
- **Release tags (`<project>/v*`) and manual runs (workflow_dispatch):** the mods job adds `-PmilestoneTests` (every server game test), and the client game test job runs every mod's client tests and the test world tour, on Xvfb with software Vulkan.
- Client game tests run one game client at a time (`--no-parallel`): clients started together crashed the JVM on GitHub runners (SIGBUS while loading native libraries).
- Gradle's settings plugins are resolved first by `tools/ci-gradle-resolve.sh`, retried up to 4 times: the plugin portal sometimes drops a request (4 red runs on 2026-11-30, all `foojay-resolver-convention ... not found`). The Gradle cache (`~/.gradle/caches` and `wrapper`, through `actions/cache`, with `setup-gradle` on `cache-provider: external`) is keyed on every `*.gradle*`, `gradle.properties` and wrapper file, so a Minecraft or Fabric version bump starts a new entry from the closest old one; it is written only by the `mods` job on `main` and `develop`, so later runs don't download the wrapper and plugins again.
- Pushes to a branch don't cancel each other's runs (only pull requests do), so every commit gets a real result.
- Snapshot commits of unfinished agent work put the skip-CI marker in their message (CLAUDE.md, Style). Never put that marker text in any other commit message, even when describing it: GitHub skips CI for any commit whose message contains it.

## Test setups

Build test terrain directly (`setBlock` / fill in a small area), not by physics such as falling sand; check correctness in server game tests and keep client screenshot runs to the end.

## Test isolation

The vanilla game test server does not isolate tests:
- batches run one after another on a grid 5 blocks apart;
- nothing is cleared after a test (on a pass it only removes entities inside the area, not players or blocks; on a fail nothing);
- the clock keeps running while a test waits for its chunks.

Every published mod's test mod fixes that with shared code in `gradle/shared-gametest/` (classes in `shared/test/` and `shared/test/mixin/`, config `bubbas_shared_test.mixins.json`), which `gradle/fabric-mod.gradle` adds to its gametest source set and `"mixins"` list. A test that needs a time of day or weather sets it (a `clock_time` environment, `clockManager().setTotalTicks`); the clock never moves on its own:
- `TestAreaCleanupMixin`: when a test finishes (pass or fail), its area is wiped (blocks, scheduled ticks, entities) and the mock players in it are logged out.
- `FrozenClockMixin`: clock and weather stand still (`advance_time` and `advance_weather` off). The time is the test environment's, else the world start (morning); the weather is always clear.
- `FailureContextMixin`: a failure logs its surroundings ("FAILURE CONTEXT").
- `TestDespawnMixin`: no distance despawns (`Mob.checkDespawn` skipped on the game test server, peaceful aside). Vanilla discards a non-persistent monster on its first tick when the nearest player is over 128 blocks off; with no player in the level it never does. So a mob a test made through game code (a cairn's staring enderman, a camp roster) vanished whenever another test of the batch had a mock player across the grid, and lived when none did.
- `TestCleanup.onAreaWipe`: a mod's wipe for state a block wipe misses (chunk attachments, level registries), run on every finished test's area; Wanderings forgets the puzzle sites recorded there (`Sites.forgetIn`), Reworked Mobs the camps and outposts centred there (`CampSites.forgetIn`, registered by `ReworkedMobsCoreGameTest`; checked by `CampsGameTest.aWipedTestAreaForgetsItsCamps`). A registered camp outlived its blocks, and later tests near it found it: a patrol from it (`campFor` looks 320 blocks out), its roster spawned for their survival players (48 blocks).
- `SettledLight.now(helper)`: the server thread waits (up to 20 s, wall clock) until the light engine has run every update queued for the chunks round the test (`ThreadedLevelLightEngine.waitForPendingTasks`), so a check of sky or block light right after it sees the blocks the test placed. Light runs on its own thread and the test server doesn't wait between ticks, so the light thread can fall hundreds of ticks behind late in a long run: a wait counted in ticks ("40 ticks for the light to settle", or polling until tick 200) is never safe.
- `TestCleanup`: cleanup a test registers for whatever it put outside its own area (the Fabricator tests' far-off sites, forced chunks and players, the enderman tests' terrain stand-ins and hand-placed cairns, camps registered off the field). It runs as the test is decided (`GameTestInfo.finish`), pass or fail, before the runner's listeners: those start the next batch, and a cleanup run after them once un-forced the chunks the next batch had just forced, so its test waited for its chunks for ever. Fabricator test sites also have fixed origins (x 30000 + n·256) and count their forced chunks, so one test can't overlap another's site or un-force its chunks.

Rules:
- `maxAttempts` does nothing on the test server (only a test's first attempt counts). Don't use it to paper over a flake.
- Chase one test with `-PgametestFilter=<selector>`.
- Unforce only a chunk your test forced: `setChunkForced(x, z, true)` returns false when it was forced already, which for a neighbouring test's area means the test runner forced it, and unforcing that stops every entity in that test from ticking (seen 2026-11-30: `BossPiglinGameTest.oneBossWhenHeWanderedFar` unforced a chunk 60 blocks off, and the bosses and rosters of the next test froze at age 41). `MobFactoryGameTest` and the boss test now keep only their own.
- A test that needs entities or blocks to tick outside its own area (a far-off build, or a margin round its area as the enderman tests keep) uses the shared `TickingChunks`: `force` generates the chunks 2 out round each and forces them (unforcing only its own), and `thenStart` runs the test body once they all tick entities (`areEntitiesActuallyLoadedAndTicking`, what the runner waits for on a test's own area). A forced chunk alone waits on worldgen for a wall-clock time the fast-ticking test server doesn't wait. Check every spot an entity will be put or pass through, not one block of the build: a far build lands at random coordinates, so a 2-block-wide shaft can straddle a chunk border (the well test once dropped its nugget into the next, unforced chunk, where it hung in mid-air).
- Clean up only what your test made: remove mobs by who they belong to (an enderman homed on the test's cairn, `EndermanGameTest.site`; a kept list), never every mob of a kind within some radius. Tests of a batch stand 5 blocks apart, so a 40-block sweep at the end of one test removed a neighbour's mobs mid-test. A helper that resets a field and what spilled round it (`CampsGameTest.resetField`, `CampDungeonGameTest.resetDeep`) stays inside that 5-block gap, blocks and entities alike.
- A test that reads light (`canSeeSky`, `getBrightness`, a cave or shade rule, vanilla's sun goals) after placing blocks calls `SettledLight.now` first; `vanilla-lint.py` rule `light-wait` refuses a new server test file that reads light without it.
- Open flakes are listed under "Flaky tests" below; a flake is a bug (`docs/process/fixing.md`).

Still unexplained, and not seen since the fixes below: the light engine standing still (`strongLightCalmsSleepersInWorld`), and a drowned freezing mid-water at path node 2 (`swimsToALurkSpotNearThePlayer`).

### Flakes found and fixed: Reworked Mobs

| Test | Cause | Fix |
|---|---|---|
| `GrabLootGameTest.idleSkeletonTakesADisplayedSword` ("holds air on tick 402") | **Sunrise.** The `clock_time` environment sets 18000 only when the batch starts; the test then waits for its chunks while the server ticks as fast as it can. Once, 12000 ticks went by first (clock 30009 at test tick 0): the skeleton burned, `RestrictSunGoal` and `FleeSunGoal` ran, and it never grabbed. | Frozen clock and weather (`FrozenClockMixin`). |
| `GrabLootGameTest.idleZombieWalksToADisplayAndTakesIt` (empty hand at tick 402) | Same as the skeleton above. | Frozen clock; not seen since. |
| `UndeadCombatGameTest.idleZombiesDriftTogether` ("16.8 apart") | Never reproduced alone. Clock drift and leftovers from earlier tests (below) are the likely causes. | Isolation and frozen clock; never failed again. |
| `BubbasWanderingsCoreGameTest.lilyDivePaysOnce`, `flowerPotsPayOnce` ("0 Wanderite, expected 1", CI 2026-12-07) | **Real bug, chunk borders.** A site is recorded on its own block's chunk, but a bench's pots and a dive's landing spot reach up to 3 blocks from it; the checks only read the chunk of the changed block or the player, so a site laid across a chunk border never paid. Test areas land at random coordinates, so it flaked; in a world it hit real sites. | Checks read every loaded chunk within `Site.REACH` and solve every match (`Sites.solveWhere`); `benchAcrossAChunkBorderPays` lays a bench across a border every run (failed with the CI message before the fix). Finished test areas also forget their sites (`onAreaWipe`). |
| `StructuresMilestoneGameTest.wishingWellBuilt` ("a Wanderite from the well on tick 202", every run on 2026-12-07) | **The nugget never ticked.** The test builds the well 4000 blocks off its area and forces the mouth's chunk, but a forced chunk ticks entities only once its neighbours 2 chunks out are generated, and generating them far out took about 380 test ticks (the test server spins through ticks while worldgen runs on other threads), past the 200-tick limit. It passed earlier only on luck with the machine's load; nothing in the code between had changed it. | The test generates the 5 x 5 chunks round the mouth itself before forcing it (cleanup through `TestCleanup`) and drops the nugget once the chunk is entity-ticking: ticking from tick 1. Rule below. |
| `BubbasReworkedMobsGameTest.sneakingNearbyDoesNotWakeSleeper`, `woolWallBlocksHearing` (sleeper became air) | **Leftovers from earlier tests.** Sleepers, displays, items, mobs and mock players of earlier tests sat right next to later ones (failure dumps showed leftover sleepers and woken mobs within 15 blocks). | `TestAreaCleanupMixin`. Both tests also record what woke the sleeper (`watchWake`: noise source and maker) and put it in the message. |
| `CreeperGameTest.watcherSpawnsBehindCoverOutOfViewAndSpacedOut` | Daylight from the same clock drift. | Frozen clock (`forceNight` kept, harmless). |
| `SleeperNoiseGameTest.strongLightCalmsSleepersInWorld` (block light 0 for 600 ticks) | (1) `maxAttempts = 3` never worked: the tracker counts only a test's first attempt (the retry runs, but its pass never clears the failure, and the server may stop before the retry ends). (2) The level's whole light engine stood still: an update was scheduled (`ThreadedLevelLightEngine.scheduled` stuck true, 1 task queued, dispatcher idle). 5 times in ~45 runs before the clock freeze; 0 in ~60 full runs since. Root cause in vanilla not found. | `maxAttempts` removed. On timeout the message reports the light engine's state and dumps worker threads to the log (`LIGHT ENGINE THREADS`), so a recurrence shows what holds the light executor. |
| `DrownedGameTest.swimsToALurkSpotNearThePlayer` ("state TRAVEL on tick 402") | **Real bug.** Swimming up the pit wall, the drowned's move control aims at the next node's height, which at the pit's lip is exactly the top of the shallows' floor; it eased up to 6.99 and hovered there for good, pressed against the lip. Vanilla's ledge hop (`LivingEntity#jumpOutOfFluid`) needs open air above, and vanilla drowned skip it while swimming. About 1 in 20-30 runs. | `DrownedMixin#brm$climbLedges`: while our mind steers a swim, blocked sideways, heading level or up, with room above, the drowned rises at `DrownedTuning.LEDGE_RISE_SPEED` (0.04 a tick, about 0.4 block with drag). 45/45 single runs after. A second, rarer mode (frozen mid-water at path node 2, no move target; 2 in ~90 single runs, before the fix) has not been seen again and is not explained. |
| `CreeperGameTest.noSurfaceWatcherByDay` ("under leaves it can't see the sky", 3 of 3 runs once 15 more creeper tests ran before it) and `undergroundCreepersWearStoneOrDeepslate` ("want stone, got sand", 1 full run) | **Light lag.** `canSeeSky` and the cave rule read sky light; the tests checked it 15-20 ticks after placing blocks, and late in a long run the light engine hadn't caught up. | `SettledLight.now` (below). |
| `CampsGameTest.campMobsChaseIntoTheSun` ("the shelter's light should settle" at its tick-200 limit), `exposedCampMobsSeekShade` ("the burning zombie should take cover", time-out), `CreeperGameTest.watcherSpawnsInCaveByDayAndStays` (time-out with no creeper: the roofed field never read as a cave); once or twice each in 14 full runs on 2026-12-07 | **Light lag past any tick budget.** The game test server doesn't wait between ticks (`GameTestServer.waitUntilNextTick` only runs queued tasks) and light runs on its own thread, so with the 4 cores busy (another build alongside) the light thread fell 200-300 ticks behind. The tests waited a fixed 20-40 ticks, or polled until a tick limit, before reading sky light (directly, through the cave rule, or through vanilla's flee-the-sun goal, which looks for a spot that can't see the sky). | Shared `SettledLight.now`: the server thread waits, wall clock, until the light engine has run every update queued for the chunks round the test. Siblings: `campsHaveShadeAndARoom`, `noSurfaceWatcherByDay`, `undergroundCreepersWearStoneOrDeepslate`, the `fabricatorLight` report. `vanilla-lint.py` rule `light-wait` refuses a new server test file that reads light without it. 0 failures of the three in 21 full milestone runs after. |
| `CreeperGameTest.afterRunningOffInTheOpenItPauses` ("run past the open-ground distance, at 11.8", 13.3; 2 of 14 full runs) and `CreeperMindsGameTest.backsOffInTheOpenWithoutZigZagging` ("keeps about 12.0 off, at 20.1"; its mind flipped BACK_OFF/OPEN "can't step back") | **Real bug: a path's end counted as a failure.** `Travel` took a full path that finished short of its target as a failed try. Vanilla's path search stops at the first node within the path's accuracy (1 block for a creeper's step) and the navigation calls a node reached within 0.45 blocks, so a step often ended 1.2-1.6 blocks off while the creeper counts it reached within 1.2: two such ends and it dropped the step. In the open it gave up its step back and picked another ("can't step back", every run of the `creeperInTheOpen` trace); running off with no cover it ended the flee early (back to WATCH) a few blocks out. | `Travel` follows a full path that ends within a block of the target past its accuracy with one into the target's own block (accuracy 0), straight away and without counting a failed try, for every mind on it (creeper steps and close-in, bogged spots with a 1.0 arrival, giant spider strolls and perch, drowned spots, enderman jobs and vigil). The mind now says which way a step failed: "nowhere to step back" / "nowhere to run" (no away spot: cornered, as at the test field's edge) or "can't reach its step back" / "can't reach its step away" (the walk gave up). `backsOffInTheOpenWithoutZigZagging` fails on a step it couldn't reach on flat open ground (3 of 3 runs failed with the old `Travel`), the open-flee test likewise. After: 0 failures of either in 21 full milestone runs (the last 12 with the final checks) and 16 runs of every creeper test. |
| `GiantSpiderGameTest.leavesItsPerchAndComesBackToFeed` ("only wandered 1.0") | **Real bug, and a test scene.** Prowling, the giant's stroll dropped random points from a box 10 blocks round its perch to the first sturdy top face: in the 9-wide nest room most fell beside or under the room's floating floor, out of reach, so it stood at its landing spot until it went back. | Vanilla `LandRandomPos` spots inside its prowl area, each walked with `Travel` (an unreachable one skipped 30 s), and a stroll on landing; the test fills the gap under the room (`GiantSpiderGameTest.fillGapUnder`). 20/20 alone. |
| `EndermanGameTest.outOfOrderBuildersFinishHalfBuiltCairn` (92 of 93 standing) | **No exit for a builder knocked away from its cairn.** Not reproduced; the one way the code allowed the cairn to stop a block short with no builder idle: a builder hurt by something that isn't a mob (a fall off the cairn or the field's roof, a block put in its face) takes vanilla's random teleport (up to 32 along each axis); landing more than 48 from the cairn, no cairn "wanted" its block, so it left with it, and with cairn spawning off in the test nobody brought another. | A builder's own (home) cairn is searched for its block from anywhere loaded, before cairns near where it stands; the test's builders are homed as `cairn builders` builders are, and the test fails at once, naming the builder, if one ever leaves with a block the cairn needs. An enderman no longer puts a block into its own cell. 5/5 single runs, farthest carrier 16-18 blocks out. |
| `EndermanTotemsGameTest.rippleRestoresGroundButNotBuilds` ("the ripple is still running on tick 30") | **The test asked about every ripple in the level.** `Ripples.running(level)` was true while another test of the same batch ran its pulses (`pulseOddsTerrainOverOre` every 30 ticks, `pulseRepeatsAndBuilds` at 0 and 20), whenever the tests' start ticks lined one up with tick 30. | `Ripples.running(level, centre)`: the test asks about its own ripple. 5/5 runs of the class. |
| `EndermanTotemsGameTest.pulseRepeatsAndBuilds` (grass missing on tick 20; seen once while fixing the ripple) | **A failed test's terrain stand-in leaked.** Enderman tests undid `TargetWorld.overrideTerrain` only when they passed; a failed `trampleFarmlandBackToDirt` left its stand-in (32 blocks round its field, "as it is" outside the field) over a later batch's pulse field, so the pulse found nothing to restore. | Every enderman test's stand-in and hand-placed cairn is undone through `TestCleanup` (`EndermanGameTest.overrideTerrain`, `site`); Totems' `BeginningAreaGameTest` too. |
| `EndermanGameTest.leftoverBlockLeavesWithIt` ("it should teleport well away first, went -1.0", 2 of 8 runs alone) | **Real bug.** A leaving enderman tried its jump away once: when `LandRandomPos.getPosAway` found no spot, or `Enderman.teleport` refused the one it found, it stood with its block until its leave ran out and vanished where it stood. | `EndermanJobGoal.leave` retries every tick until a jump lands (the leave's time limit still ends it). 10/10 alone, and with its batch. |
| `EndermanGameTest.siteSpawnsBuildersUpToItsCap` ("spawned 8.06 blocks out") | **Real bug.** `EndermanSpawning.trySpawnAt` measured the spawn ring from the origin block's corner, not its centre, so spawns sat half a block toward -x/-z and could land 8+ blocks out (the bound is 4-7). | The ring is measured from the block centre: every roll lands within 3.3-7.7 blocks, so the test checks the rule, not a roll. |
| `CairnTradeGameTest.aWardEndsTheStare`, `hittingTheStaringEndermanCallsTheTradeOff` ("still staring", TRADE for 0 ticks; most full runs on 2026-12-07, never alone) | **Three ways the staring enderman never got to act.** (1) **Despawned:** game code makes it non-persistent, and vanilla discards a monster on its first tick when the nearest player is over 128 blocks off; another test's mock player across the batch's grid was that player (failure context: no enderman anywhere). (2) **Frozen:** it can stand outside the test area, in a chunk the test only forced, which ticks entities only once worldgen 2 chunks out is done ("age 0"). (3) **Removed by the neighbour:** both tests (and the cairn tests of the default batch) discarded every enderman within 40 blocks when done, reaching into the test 5 blocks away. | (1) `TestDespawnMixin`: no distance despawns on the test server. (2) `EndermanGameTest.keepLoaded` uses `TickingChunks.thenStart`: the margin's chunks are generated, forced, and the test starts once they tick (all five tests keeping a margin; the relay test's 32-block margin and the well test use `TickingChunks.force`). (3) A test's cairn cleanup removes only endermen homed on its own cairn (`EndermanGameTest.site`). The checks now fail with "the enderman never ticked" if one is frozen again. 7 of 7 full milestone runs clean with all three (before the despawn fix, 2 of 6 still failed). |
| `BossPiglinGameTest.claimsACushionThroneFacingAwayFromItsBackrest` ("faces away from the backrest (north): yaw 206.8"; twice in full runs on 2026-12-07) | **Real bug.** Sitting down, the boss stopped his path, but his move control still held the walk's last step. It runs after his own AI in the same tick (`Mob.serverAiStep`: goals, navigation, `customServerAiStep`, then the controls) and turned him up to 90 degrees toward that step, so for one tick he sat skewed (a twitch on screen), the tick the test checked. | `BossPiglin.holdSeat` also sets the move control waiting. 8/8 runs of the class and 25 full runs after. |
| `CampPatrolsGameTest.patrolStateSurvivesAReload` ("a first patrol" on tick 0; once in 21 full runs, and once more in 16 after the area-wipe fix) | **Camps of earlier tests stayed registered** after those tests ended, and `campFor` takes the nearest armed camp within 320 blocks. The second failure named the patrol's camp: one chunk over, inside this test's field, registered by an earlier test off its own field (`farCamp` 90-110 blocks out, `mountedPatrolHasRiders` 600-2600 out), which no area wipe reaches. Also, a patrol spot reads the chunks 10 blocks round it (`hasChunksAt`), past the field's end, which the runner hasn't necessarily loaded at tick 0. | Every finished test's area wipe forgets the camps centred in it (`CampSites.forgetIn`, "Test isolation"); a camp registered off the field goes through `CampPatrolsGameTest.registerOff`, forgotten when the test is done; the patrol tests load the chunks round their player (`TickingChunks.force`). 6/6 runs of the class and 6 full runs after. |
| `CampsGameTest.everyCampBlockIsSupported` ("camps are dark, but these give off light: brown_mushroom"; 2026-12-01 and 2026-12-07) | **Light lag.** A bogged camp's edge weeds are brown mushrooms only where `canSurvive` passes, and a mushroom's reads the light (below 13). The test built straight onto its freshly placed field; late in a long run the light thread hadn't lit it yet, so spots in full sky read dark and got a mushroom (light 1). The `canSurvive` check after it read the same stale light. | It waits for the light (`SettledLight`) before each build, and `CampsGameTest.unsupported(helper, box)` waits before every check; the other builds checked that way (`everyDungeonBlockIsSupported`, `everyYardBlockIsSupported`, trader posts, the big-piece walks) wait before building too. 16/16 runs of the class and 25 full runs after. |
| `CampsGameTest.stablesHoldTetheredMounts` (tether post "found air over gravel", the post at 15 15 in its chunk; 1 in 4 runs on 2026-11-29, 2 in 14 full runs and 1 in 8 class runs on 2026-12-07) | **Real bug.** The fence tidy also fixes fences just over its chunk's edge that the previous chunk built, and there it removed any fence with no sides and open air above: a stable's lone tether post on the ground at a chunk's +x or +z edge went when the next chunk was built, in worldgen as with the command. The owner's rule (a lone post next to any block is fine) held only inside the chunk. | The edge pass removes a fence only by the same rule: joining nothing and touching no block. `fenceTidyKeepsALonePostOverTheChunkEdge` puts a post on the ground and a floating fence over each of a chunk's four sides (the old rule removed all four posts). 8/8 runs of the class and 17 full runs after. |
| `CampDungeonGameTest.leaderLeavesAPlayerPastItsLeashAlone` ("it should chase a player within its leash: 0 ticks", HOME all along; 1 in 6 full runs on 2026-12-07) | **A test scene.** In its first 6 s the leader strolls its hall; once it had stopped in a corner from which the 3-wide corridor, and the player 4 blocks down it, was out of sight, and vanilla's targeting needs sight. | The dig out of the hall is as wide as the hall for its first 6 blocks, then 3 wide, so the leader sees in from anywhere in its hall. 10/10 alone, 5/5 runs of the class and 11 full runs after. |

### Flakes found and fixed: Totems & Artifacts core

| Test | Cause | Fix |
|---|---|---|
| `heldTotemPulsesAndScaresMonsters` (zombie only 4.0 -> 4.9 blocks away) | The flee goal took any vanilla `getPosAway` position not closer to the holder, often one at right angles, so the zombie sidestepped instead of running. | `WardFleeGoal` tries `FLEE_TRIES` (6) positions and runs to the farthest. Distance after 40 ticks: 6.5-8.6 with misses before, 7.2-8.9 after. |
| `wardStopsSpawnsAndSendsMonstersOut` (zombie "stuck" inside; about 2 in 10) | One null `getPosTowards` roll marked the zombie trapped for `TRAPPED_RECHECK_TICKS` (200), longer than the rest of the test. | Leaving a ward tries up to 6 positions and counts as trapped only if none gives a path out. |
| `WardingGameTest.pulseSendsARestingWebSpiderDownAndAway` ("spider should be resting in its web before pulse") | `TestSupport.restingWebSpider` spawned a `SpunWeb` without claiming a `SpiderTerritories` territory (`WebSettleGoal.currentWeb` returned null on tick 1), and ran at night so the spider immediately targeted the nearby survival player. | Claim and clean up a territory in `TestSupport.restingWebSpider`, and run the test in daytime. |
| `CryptWardsGameTest.wardStatueKeepsNearSleepersAsleep` ("a sleeper 7 blocks from a warding statue didn't wake") | Shared `minecraft:default` batch placed `cryptStatuesStandInEveryWing` right next to it, so the Noble Crypt's Warding statues formed 40-block `WardLinks` across test plots. | Isolated `wardStatueKeepsNearSleepersAsleep` in its own `crypt_wards` test environment. |
| `WardingGameTest.wardOverTheBossPiglinsThroneSendsHimOut` ("the boss still inside the ward", 3 in 7 full runs) and `wardOverAGiantSpiderWithACatchSendsItOut` ("still inside the ward", 1 in 10) | **Real bug.** A mob inside a ward found its way out only through 6 random `getPosTowards` spots toward the nearest side; in the 10 x 16 ward over a 24 x 16 field most fall back inside it, so often all 6 missed and the mob counted as trapped for 200 ticks (no reaction until tick 207), or, mid-walk, re-planned, found nothing, and its mind let it go and it sat back down inside the ward. | `WardFleeGoal.wayOut` first plans straight out through each side, nearest first, then the random spots. 10 of 10 full Totems runs clean. |

The first two (core tests) verified with `-PrerunGametests`: 10/10 each alone and 10/10 of the whole core suite. The spider and crypt ward rows are milestone tests fixed 2026-12-07: 20 of 20 full `-PmilestoneTests` Totems runs clean since.

## Flaky tests

Open, oldest first. Each was seen to fail and then pass on a rerun. Since 2026-11-30 the test isolation (frozen clock, area cleanup, failure context) is shared by every published mod, which may already cure some; a failure now logs each nearby mob's tracked minds. Investigate one at a time in short loops (`docs/process/fixing.md`); delete a line when its cause is fixed or it hasn't been seen in 50 runs. A builder's unverified half-finished diff from 2026-11-24 is in `docs/patches/flaky-tests-wip-2026-11-24.patch`.

- Reworked Mobs, light engine standing still (`strongLightCalmsSleepersInWorld`; its failure message dumps the light engine and worker threads; possibly the same class as the Seeking statue's fill, fixed 2026-11-30: a tick limit on work that runs on another thread, which the test server spins through ticks waiting for, so its limit is 6000 since then; but the old dumps showed the light executor stalled, not slow, `docs/process/fixing.md`) and a drowned freezing mid-water at path node 2 (`swimsToALurkSpotNearThePlayer`, 2 in ~90 single runs): not seen since 2026-11-16.
- Reworked Mobs camps, "fence faults" (`ClippedBuild.tidyFences` at chunk edges): `outpost_portal_room_can_be_reached`, `camp_fences_end_cleanly`, `outpost_ramp_can_be_climbed`; and `outpost_roster_and_penned_hoglins` (one leader found 1). 2026-11-23.
- Totems & Artifacts: `WardingGameTest.pulseSendsFightingPiglinsAndHoglinsAway` ("hoglin did not run", its activity idle; once in a full `-PmilestoneTests` build, passed 3 of 3 alone). 2026-11-30.
- Totems & Artifacts: `CryptWardsGameTest.cryptStatuesStandInEveryWing` ("PAUPER: the statues split the crypt floor into 2 walkable areas", in builders' worktrees; passed 3 of 3 alone on 2026-11-30 with shared isolation).
- Reworked Mobs, each once in eight `*camp*` milestone batches on 2026-12-01 (passed alone 3 of 3): `CampPatrolsGameTest.patrolBesideALakeStaysDry` ("the leader is still there: DISCARDED"), core `soulCampfireSetsSoulBurning` ("not soul-burning yet" at its 60-tick limit, twice). `patrolBesideALakeStaysDry`'s discarded leader: likely `CampsGameTest.resetField`, which removed every entity within 14 blocks of its field (a neighbour's too) and now stays in the 5-block gap; left listed until 50 runs.
- Reworked Mobs: `CampsGameTest.zombieCanClimbOutOfTheRoom` (1 fault in 138 walks, 1 in 15 runs: a leader-sized husk-camp path ending at the first step). 2026-11-29.

- **What the 2026-11-30 investigation ruled out and found** (full Reworked Mobs milestone suite, 6 runs per setup):
  - Baseline: 2 of 6 runs failed, both enderman tests (`outOfOrderBuildersFinishHalfBuiltCairn`, `hittingTheStaringEndermanCallsTheTradeOff`).
  - Tests 128 blocks apart instead of vanilla's 5 (a grid-spacing mixin): 2 of 3 runs still failed (creeper sky check, camp shade, noble finery), and the suite took 2.6 min instead of ~1.2. Reverted.
  - The test server waiting each tick (up to 50 ms) for the light engine and the endermen's terrain worker: 3 of 6 runs failed (`leftoverBlockLeavesWithIt` twice, the half-built cairn, camp shade). No better than baseline. Reverted.
  - The enderman tests alone, together: 6 of 6 clean. Each has its own test environment, so vanilla runs it in its own batch with nothing else running at once; what breaks them is left behind by earlier batches, not run beside them. Area cleanup wipes only a test's own area: whatever a test builds, spawns or registers outside it (camps built past their area, mobs that wander off, shared registries like `CairnSites`) stays for later batches.
  - Tried and reverted: the endermen's terrain cache never evicting a chunk still being worked out (`TerrainOracle`). With it, `leftoverBlockLeavesWithIt` failed in 4 of 11 runs; without it, in 0 of 10. Why is not known; the eviction thrash it targeted (big Beginning beacons, audit balance report 2) still stands.
- Reworked Mobs, full `-PmilestoneTests` suite: one to three different tests fail in most runs and pass alone (3 of 3 each tried). Seen on `origin/develop` at 254b2084 (2 of 3 runs) and after merging the audit commits (4 of 4 runs): `GiantSpiderGameTest.spinningStopsAtTheAreaCap` ("one under the cap, it should spin"), `CampsGameTest.campMobsChaseIntoTheSun` ("the shelter's light should settle"), `CreeperGameTest.afterRunningOffInTheOpenItPauses` (11.4 blocks); 2026-12-07: `CampMindsGameTest.staringItChasesAPlayerWhoComesBack` (passes alone; 0 in the 14 full runs that followed, no failure message recorded). Runs on 2026-12-07 after the despawn, ticking-chunk and cleanup fixes still saw, once or twice in 14, the creeper open-ground and light flakes fixed above, and `CreeperGameTest.runsToFartherCoverWhenShot` (a time-out with no failure context; 0 in the 21 full runs and 16 creeper runs after the `Travel` fix, whose steps its flee uses, then once in 14 full runs after the camp isolation fixes of 2026-12-07, and once more in a full all-mods build later that day, passing 3 of 3 alone). 2026-11-30.
- Reworked Mobs: `BossPiglinGameTest.seatedWhileTheRosterLivesThenFlees` ("moves away from the player: 3.5 from 2.2", FLEEING with `FleeGoal` running and a path, his penned hoglins targeting the player; once in 25 full runs on 2026-12-07, not investigated). 2026-12-07.
- Reworked Mobs, once each in 21 full runs on 2026-12-07, not reproduced since: `CampDungeonGameTest.leaderLeavesAPlayerPastItsLeashAlone` ("19 ticks targeting or out of its hall", HOME->WALKING_HOME "outside its floor" at t110 with no target; 20/20 alone, 8/8 with its class, 0 in 25 full runs since the camp and reset leaks were fixed; no mechanism found that takes a leader out of its hall untargeted) and `DrownedGameTest.swimsToALurkSpotNearThePlayer` (TRAVEL at 8.5 7.6 10.2, its spot given up once; seen only with an interim `Travel` that walked the last stretch straight, replaced since; 12/12 alone then, 8/8 with its class and 25 full runs now).

## Shared name check (B20)

- **Shared core test `NamesGameTest`** (`gradle/shared-gametest/java/io/github/bubba8587/shared/test/NamesGameTest.java`).
  - `gradle/fabric-mod.gradle` adds it to the gametest source set and core `fabric-gametest` entrypoints of every published mod (no `internal=true`), so it runs in every mod's core suite with no per-mod setup.
  - It fails when an item, block, entity type, mob effect, creative tab, enchantment, structure (`structure.<ns>.<path>`) or item tag (`tag.item.<ns>.<path>`, the Fabric convention that EMI and others use) in a loaded `bubbas_*` namespace has no en_us entry. It reads the server's language table, which Fabric fills with every mod's `en_us.json`.
  - Its first run found 11 missing names (structures and item tags, listed above); all are fixed now.
## Shared pick-block check

- **Shared core test `PickBlockGameTest`** (`gradle/shared-gametest/java/io/github/bubba8587/shared/test/PickBlockGameTest.java`), added to every published mod's core suite like `NamesGameTest`.
  - Every state of every block in a loaded `bubbas_*` namespace must give an item from `BlockState.getCloneItemStack` (with and without data), the call vanilla's pick-block handler makes; every non-mob, non-projectile entity must give one from `Entity.getPickResult`. Mobs pick their spawn egg through vanilla's `Mob.getPickResult`.
  - Nothing by design: liquids (as vanilla's), an empty loot display, and entities with no item (spider nests, spun webs, silk cocoons, lava geysers), listed in the test.
  - A block with no `BlockItem` picks nothing unless it overrides `getCloneItemStack` (the totem statue gives its totem) or is aliased in `Item.BY_BLOCK` the way vanilla aliases its filled cauldrons (Soulfire Lava cauldron gives a cauldron).

- Mobs' lang is generated: add names in `ModDataGenerator.EnglishLang` and run `./gradlew :bubbas_reworked_mobs:runDatagen`. Datagen rewrites every generated file with LF line endings, so commit only the files whose content changed.
