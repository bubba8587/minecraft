<!-- dte:A4 -->
<!-- covers: mods/onesuite/**, tools/bisect-flake.py, docs/patches/* -->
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
| What does the owner's world look like here? (a playtest report with a seed, F3 position and facing) | the playtest mirror: `python3 tools/probe.py --seed <seed> --pos <x y z> --rot <yaw pitch> [--mods slug[@version] ...]`. A normal world at that seed with every Bubba's mod (`-PallOurMods`) plus the named Modrinth mods, one screenshot from that spot (to `build/probe.png`, overwritten each run, or `--out`), every structure start reaching within `--radius` chunks (id, start chunk, piece centres), every Wander site record there, and our structure sets' placement as the game loaded it (catches a config freezing our spacing, like Cristel Lib's). Wander client part `probe`, run only with `-Pprobe=<json>` | ~3-5 min |
| Does the whole release work? | the release milestone below | minutes |

- **Run only the tests a change touches** (owner, 2026-11-30): the test files for the changed code, by name with `-PgametestFilter`. A whole mod's suite (`build -PmilestoneTests`) is for release milestones and for merging work nobody has run yet (an audit's compiled-only fixes, say); a shared helper's change runs the tests of the things that use it, not every suite.
- **Don't test the dice, or anything only long play shows** (owner, 2026-11-30): no checks of loot, spawn or other random rates, and no slow or many-trial tests of feel, pacing or how often things turn up across a world. Check that our entry is in the table, deterministically (`LootLook` in `gradle/shared-gametest/`: a loaded table's item entries and their chance, read from the table's codec JSON, no rolling); the owner judges the rest by playing (CLAUDE.md, `docs/process/deciding.md` 'Leave the long view to play'). A check of our own code's decision stays, as a fact that can't fail by chance ("with the mod some gear is gemmed", "never a diamond in a room chest").
- **A number never needs a client.** Densities, spawn rates, loot totals, eruption counts, break times, timings: a report or a unit test. Client parts that measure numbers are moved to reports when touched.
- **Logic goes where a unit test can reach it.** A rule that is pure maths or a state machine lives in a plain class the mixin or goal calls, so JUnit tests it without a level (`docs/knowledge/testing-debugging/README.md`, unit tests).

- **Build and test only what you touched:** `./gradlew :<mod>:build`, not `./gradlew build`.

## Client test parts

Run only the parts a change touches: `-PclientTests=talisman,gait`. Screenshots default to FOV 90 (the shared test mixin `ScreenshotFovMixin`; vanilla's default is 70), so a shot shows its surroundings; a test sets its own FOV only for a close-up. Toasts are never drawn (`HideToastsMixin`), so no test waits for one to fade or clears them. Things that sit in the world (structures, sites, mob camps) also get a shot in a normal-preset world at a fixed seed, as `campnatural` does, so they're judged where generation puts them. Teleports and summons write coordinates as doubles (`%.2f`, `Locale.ROOT`), never an int with `.5` pasted on: test worlds are superflat with the ground below 0, where that lands a block off (`vanilla-lint.py` rule `neg-coord`). Each mod's `ClientTests` helper holds the names its tests answer to (`grep -rn "ClientTests.run(" mods/<mod>/src/gametest`). Today: Reworked Mobs: sleepers, displays, gait, creepers, endermen, drowned, boatlag (only when named: what a boat break costs, client and server), factories, graves, camps (campnatural alone: the natural camps and their trees; camptowers alone: a large Frostbite camp's towers and a pike head, close up), hauntedcamps (a normal and a haunted camp side by side, the ghostly roster by a lit fire, the white banner, night), outposts, pillageroutposts, traderposts, prone, sleeperplace, soulfire, phasing, slime_geode, slime_geode_swamp (only when named: a geode as generated in a natural swamp and one underground, about 30 s), lairs (giant spider lairs: the natural one at seed 20261122 and one of each wood built) and more; Totems & Artifacts: talisman, warding, wardlinks, wardcastle (about 4 min), runes, totems, statues, crypts, scuttler_station (the Scuttler Golem's rune stations: patch and ceiling glow states), beginning, beginningsky (The Beginning's white sky, the fade at Finality and the galaxy, 16x and 32x; about 2 min), gatesnatural (the nearest Weathered Ruined Gate of each half at seed 20261218: near, far, behind, the night glow from 26, 16 and 6 blocks, and `/locate`; about 2 min), echo (Echoes and a ghostly zombie from four sides and at night, the charge bar and the Echo Sword, 16x and 32x); Reworked Beacons: beacons; World Tweaks: inventory, brewing_book (the Brewing Stand recipe book: search, ghost, fill, narrow window), lava, soullava, lavafishing, deepsea, vinesnatural (only when named: natural Swinging Vines per chunk round a jungle and a swamp, about 1 min), golem, golem-looks (only when named), scuttler, stoker; Reworked Mining: nodrop; Infused Gems: worn and more; Wander: sites, sitesnatural (every kind where generation put it, above ground and in caves, about 2 min), wanderiteblock, wanderers (the four traders side by side), wanderitetrades (each trader's trade screen at its Wanderite trades, the vanilla trader's at 16x and 32x), structures (each structure's pieces on sky islands, glide rings of every facing incl. tilted, overgrown rings in 14 biomes and the Spyglass view through an arch, which solves it; about 2 min), structuresnatural (the three structures where generation put them at seed 20261207, `/locate` for each, the Spyglass view from a natural arch and realized counts; about 3 min), probe (the playtest mirror, only through `tools/probe.py`); Extra Recipes: glider, glider-looks (only when named: the worn Glider close up on mannequins, standing and gliding, from five sides at 16x and 32x); Field Guide: fieldguide (the pause button at 16x and 32x, the book on its front spread, pp.12-13 with p.13 locked at 1280x720 and 1920x1080, and the key opening and closing it in play; run under `xvfb-run -s "-screen 0 1920x1080x24 ..."` so the window can grow). The test world tour: `./gradlew :testworldshots:runClientGameTest -PclientTests=<stations>` (`specs/testworld/README.md`).

- **Render distance:** a client test that changes render distance calls `mc.options.broadcastOptions()` afterwards; otherwise the server keeps sending chunks for the old distance, far terrain never renders and `waitForChunksRender` times out. `vanilla-lint.py` rule `render-distance` refuses a `renderDistance().set(` with no `broadcastOptions()` after it in the same block. Fabric's `waitForChunksDownload` and `waitForChunksRender()` check a square of chunks, but the server sends a round area: at render distance 8 the four corner chunks never come and the wait times out (seen in the probe). Wait on the round area instead (`ChunkTrackingView.isInViewDistance`, as `ProbeClientGameTest.waitForView` does), then `waitForChunksRender(false, ticks)`.
- **Software rendering needs the CPU device allowed:** since 26.4 the client's Vulkan backend skips CPU renderers such as llvmpipe unless `-Drenderpearl.vulkan.allowcpudevice=true` is set; `gradle/fabric-mod.gradle` passes it to every `runClientGameTest`.
- **Software rendering is slow at full size:** under xvfb every frame is drawn on the CPU, so a 1280x720 window crawls while hundreds of chunk sections upload; the probe waits for chunks at 320x180 and resizes for the shot.

## Reports

A report is a game test that writes text instead of asserting: a table of numbers next to vanilla's, a mob's state timeline, a density count. Agents read it in seconds; the owner reads it instead of playing to find a number.

- **Write:** a class `<Mod>Reports` in the mod's gametest source set, listed under `"bubba-report-gametest"` in `src/gametest/resources/fabric.mod.json`. Each `@GameTest` method builds a `Report` (`gradle/shared-gametest/.../Report.java`: `line`, `table`, `vs(ours, vanilla)`, `flag`) and calls `write()`. Model: `MiningReports.curve`.
- **Run:** `python3 tools/report.py <mod> [method]` (`--list` shows every report). It runs only the report tests (`-Preport=<name>`), prints what they wrote (`mods/<mod>/build/reports/bubba/`), and never counts as a passing test run.
- **One source for numbers in specs:** a spec shows a report by holding `<!-- report:<file> -->` and `<!-- /report:<file> -->`; `report.py` rewrites what's between them. Never type out a table the code can print.
- **Flags:** `report.flag(...)` lists numbers that look wrong under "Check these" (far from vanilla, outside their range). Read the flags and the "vs vanilla" column before showing the owner anything (`docs/process/tuning.md`).
- Every tuning class (`*Tuning`) gets a report the first time its numbers change.

## Tick budget

How much server time the whole set costs when many of its systems work at once: the busy scene, how it is measured, the budget its milestone test holds (`BusySceneGameTest.busySceneStaysInBudget`), its report and what it found: [quality/tick-budget.md](quality/tick-budget.md).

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

### One server for every mod (`mods/onesuite`)

Every published mod's core suite on ONE game test server, instead of a server boot per mod (B22 oneModSet: the mods are tested together, the way players run them).

- **When it runs:** a root `./gradlew build`, `check` or `runGameTest`, with or without `-PmilestoneTests` (what CI runs on every push and on release tags), runs `:onesuite:runGameTest`, and the published mods' own `runGameTest` stand aside. `./gradlew :<mod>:build` (one mod, the everyday loop) is unchanged: its own server, its own tests, the mods it requires. Naming any of a mod's tasks always runs that mod's own server.
- **How:** `mods/onesuite` (internal, never published) puts every `bubbas_*` mod's jar on its game, plus each mod's test mod as a jar of its gametest output (suites already picked by `-PmilestoneTests`). The shared code in `gradle/shared-gametest/` is compiled into every test mod; only the first keeps the shared core tests (they check every loaded mod) and the shared test mixin config (Fabric refuses one config named by two mods).
- **By hand:** `./gradlew :onesuite:runGameTest [-PmilestoneTests] [-PgametestFilter=<selector>]`; the selector needs a namespace (`*:*scuttler*`, `bubbas_reworked_beacons-test:*`). `tools/bisect-flake.py onesuite ...` works as for a mod.
- **Milestone suite:** 894 tests on one server in about 240 s, 6 of 6 full runs clean; a server per mod took 337-361 s and 1 of 2 runs had a flake (2026-12-17).
- **What it found** (tests that had never run with the whole set installed, or depended on where they landed): rows in [quality/flakes-fixed.md](quality/flakes-fixed.md#one-server-for-every-mod).

## Speed

The owner never runs builds or tests; agents keep this loop fast unprompted (CLAUDE.md). Timings with a warm Gradle daemon; "cloud" is the cloud container, "PC" the owner's PC.

- **Slowdown, 2026-12-18:** five or six builder agents shared one checkout in the same mod. Builds ran one at a time, one agent's half-written code broke the compile for the rest, and the shared screenshot folder was cleared mid-run. Every agent waited, and simple tasks took over 30 minutes. The rule in `docs/process/parallel-agents.md` exists for this: parallel builders get worktrees and there are at most three. Agents iterate on filtered tests and run the full milestone build once, at the end.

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
| Reading vanilla textures and models from the client jar (`tools/vanilla_jar.py`) | ~0.3 s a file (the jar's directory re-read each time; the Beginning's plan render took 3.5 min) | ~0 s | each jar opened once per process (cloud, 2026-12-18) |
| A unit test (maths, a state machine) | a server game test (~20 s) | 4 s (no bootstrap), 9 s with `Bootstrap.bootStrap()` | JUnit through fabric-loader-junit (cloud, 2026-11-30); the shared `Phases` tests run in 0.1 s |
| Full server suites with shared test isolation | - | Mining 13 in 26 s, Extra Recipes 16 in 19 s, Beacons 7 in 18 s, Gems 80 in 24 s, World Tweaks 38 in 24 s, Totems 70 in 27 s (40 s with Mobs and Beacons), Mobs 278 in 68 s | whole build, `-PmilestoneTests -PrerunGametests` (cloud, 2026-11-30) |
| Number-measuring Mobs checks (camp density, patrol coverage, trader posts, Fabricator light, cairn pace) | client parts (`campsurvey`, `traderposts`, `factories`, `cairnsim`: 60 s to hours) | server reports via `tools/report.py mobs <name>` (~45-55 s each, no client boot, auto-updates specs) | `MobsReports` evaluates normal-overworld `Structure.generate` in memory and live `EndermanTuning` (cloud, 2026-12-03) |
| `build -PmilestoneTests -PrerunGametests` per mod with every Bubba's mod it requires on the test game (B22 oneModSet) | each mod alone: Beacons 15, Recipes 16, Gems 20, Mining 20, World Tweaks 22, Wander 44, Totems 48, Mobs 128 s | Beacons 23, Recipes 24, Gems 24, Mining 27, World Tweaks 23-32, Wander 32, Totems 29-49, Mobs 121 s | the other mods' jars are built once and reused; Beacons has no Bubba's dependency and still went 15 to 23 s, so most of the rise is the machine (cloud, 2026-12-07) |
| Every server game test in the repo, warm (`./gradlew runGameTest -PrerunGametests`, what `./gradlew build` adds after compiling) | 193 s: 11 servers, one per mod and internal project | 77 s: one server for the 8 published mods (107 tests, about 38 s alone) plus refmod, packcheck and worldaudit | `mods/onesuite`, above (cloud, 4 cores, 2026-12-17); in CI the game tests took about 3.5 of the build step's 4 minutes |

**Next candidates:**
- a smaller or void test world for packload;
- reuse the packload world between runs;
- cache the client game test's world.

## CI on GitHub

`.github/workflows/build.yml`, test-lite:

- **Every push and pull request:**
  - mods: `texcheck.py`, `vanilla-lint.py --check`, `recipe-unlocks.py --check`, `advancements.py --check`, `docs-check.py` (links, the docs index, comments are labels), the decision tree's `validate` and `coverage --check` (every file cites a leaf, is in a spec's `covers:`, or is excluded with a reason in `.dtecoverage`), then `./gradlew build` (core server game tests, every published mod's on one server: `mods/onesuite`);
  - packs: `pack.py check`, `packload.py`, `packtest.py` (under a minute together).
  - `packtest.py` downloads PackTest from Modrinth for our Minecraft version; with no build for the release yet it takes the newest for that release's release candidates or pre-releases and says so (2026-12-10: PackTest 2.10.0-beta-1, made for 26.4-rc-1, runs all 20 pack tests on 26.4).
- **Release tags (`<project>/v*`) and manual runs (workflow_dispatch):** the mods job adds `-PmilestoneTests` (every server game test), and the client game test job runs every mod's client tests and the test world tour, on Xvfb with software Vulkan.
- Client game tests and CI's datagen check run one game client at a time (`--no-parallel`): clients started together crashed the JVM on GitHub runners (SIGBUS while loading native libraries; the datagen check hit it twice in December with Reworked Mobs' and refmod's client datagen side by side).
- Gradle's settings plugins are resolved first by `tools/ci-gradle-resolve.sh`, retried up to 4 times: the plugin portal sometimes drops a request (4 red runs on 2026-11-30, all `foojay-resolver-convention ... not found`). The Gradle cache (`~/.gradle/caches` and `wrapper`, through `actions/cache`, with `setup-gradle` on `cache-provider: external`) is keyed on every `*.gradle*`, `gradle.properties` and wrapper file, so a Minecraft or Fabric version bump starts a new entry from the closest old one; it is written only by the `mods` job on `main` and `develop`, so later runs don't download the wrapper and plugins again.
- Pushes to a branch don't cancel each other's runs (only pull requests do), so every commit gets a real result.
- Snapshot commits of unfinished agent work put the skip-CI marker in their message (CLAUDE.md, Style). Never put that marker text in any other commit message, even when describing it: GitHub skips CI for any commit whose message contains it.

## Test setups

Build test terrain directly (`setBlock` / fill in a small area), not by physics such as falling sand; check correctness in server game tests and keep client screenshot runs to the end.

**Players act, tests don't push them** (owner, 2026-12-10): a test player walking, sneaking, sprinting, jumping or walking while using an item holds keys through `PlayerInput` (`gradle/shared-gametest/`), which turns them into movement as a player's own client does (vanilla's sneaking-speed attribute, the item's use-speed factor, square movement) and runs vanilla's movement step, never a velocity or position the test picked. Behaviour is designed and tested only at speeds players really have: sneaking 1.295, walking 4.317, sprinting 5.612 blocks a second, walking while drawing a bow 0.863 (`PlayerInputGameTest.heldKeysMovePlayersAtVanillaSpeeds` checks all four against the wiki's numbers); slower closing comes from direction (walking past at an angle), not a made-up speed. Mobs and animals keep scripted movement; flight and swing set-ups (gliders, lava, ropes) set a starting velocity, as a launch does.

A structure piece built by a test or command (`CommandBuilds.buildNow`) writes its blocks as worldgen does, without neighbour shape updates (`CommandBuilds.PIECE_FLAGS`), so it comes out as in a real world whatever order its chunks go in; a piece's random draws and reach checks never depend on where its chunk edges fall. Camps are checked built in 2-wide slices in both orders (`CampsGameTest.campsBuildTheSameInAnyChunkOrder`, [quality/test-isolation.md](quality/test-isolation.md)).

## Test isolation

The vanilla game test server does not isolate tests; the shared code in `gradle/shared-gametest/` does (area wipes, the frozen clock, no despawns, `SettledLight`, `TestCleanup`, `TickingChunks`). That code and the rules for writing a test: [quality/test-isolation.md](quality/test-isolation.md); the flakes found and fixed, with their causes: [quality/flakes-fixed.md](quality/flakes-fixed.md).

## Flaky tests

Open, oldest first. Each was seen to fail and then pass on a rerun. Since 2026-11-30 the test isolation (frozen clock, area cleanup, failure context) is shared by every published mod, which may already cure some; a failure now logs each nearby mob's tracked minds. Investigate one at a time in short loops (`docs/process/fixing.md`); delete a line when its cause is fixed or it hasn't been seen in 50 runs. A builder's unverified half-finished diff from 2026-11-24 is in `docs/patches/flaky-tests-wip-2026-11-24.patch`.

- **A failure says why, not only what.** An assertion that can fail for more than one reason prints the evidence: a mind trace for a mob, the light dump for light. Every failure logs the test diary (what it waited on and since when, which mobs were removed near it and by what code, the players, the server's pace, ticking chunks, light; [test isolation](quality/test-isolation.md)); a message names its mobs through `Explain.entity`. `tools/flaky-messages.py` (in `ci-checks.sh`) fails when any test this section or the isolation table names has an assertion with a bare-sentence message. For placing a structure, `TestCommands.runSaying` keeps what `/place` said (a suppressed source hides it), and Wander's `structure/Refusals` counts why each plan said no while a test listens ("spacing: another Wander structure within 64", "look-through: exact: too steep or sightline blocked"). Read the reason before writing a cause down.

- Reworked Mobs, light engine standing still (`strongLightCalmsSleepersInWorld`; its failure message dumps the light engine and worker threads; possibly the same class as the Seeking statue's fill, fixed 2026-11-30: a tick limit on work that runs on another thread, which the test server spins through ticks waiting for, so its limit is 6000 since then; but the old dumps showed the light executor stalled, not slow, `docs/process/fixing.md`) and a drowned freezing mid-water at path node 2 (`swimsToALurkSpotNearThePlayer`, 2 in ~90 single runs): not seen since 2026-11-16.
- Reworked Mobs camps, "fence faults" (`ClippedBuild.tidyFences` at chunk edges): `outpost_portal_room_can_be_reached`, `outpost_ramp_can_be_climbed`; and `outpost_roster_and_penned_hoglins` (one leader found 1). 2026-11-23. On 2026-12-08 the outpost tests ran clean 3 of 3; the audit's proposed cause (the throne built after the fence tidy) is not it: the throne re-joins its own fences from their real neighbours, and a fault there would fail every run, not some. `campFencesEndCleanly` is fixed (stacked camps, [quality/test-isolation.md](quality/test-isolation.md)).
- Reworked Mobs: `GiantSpiderGameTest.wandersAtItsWebWithoutSpinning` ("turned 154.47 degrees a block walking", limit 150; once in a full `-PmilestoneTests` build, 2026-12-18). Alone it read 54-99 degrees a block in 11 runs (8 alone, 3 with its class), never near the limit; `tools/bisect-flake.py` failed it beside every class on the first run but passed 3 of 3 beside either half, so it takes classes from both halves or is rarer than 3 runs catch. Suspects for next time: another test's player or mob drawing the giant's head (the body follows it) while it barely walks, which swells degrees per block. Its failure message now prints the blocks moved, the degrees turned standing still, the flips and the giant's minds.
- Totems & Artifacts: `WardingGameTest.wardOverAGiantSpiderWithACatchSendsItOut` ("still inside the ward", its haul timed out after 300 ticks with the pig still held; once in 5 full Totems milestone runs on 2026-12-18, after the 2026-12-07 fix in [flakes fixed](quality/flakes-fixed.md)).
- Reworked Mobs: `SpiderTerritoryGameTest.aGiantInUnloadedLandKeepsItsClaim` ("not counted missing with the chunk it was last seen in loaded without it", tick 0; once in a four-mod parallel build, passed 6 of 6 alone). 2026-12-18.
- Totems & Artifacts: `WardingGameTest.pulseSendsFightingPiglinsAndHoglinsAway` ("hoglin did not run", its activity idle; once in a full `-PmilestoneTests` build, passed 3 of 3 alone). 2026-11-30. A second symptom, "piglin did not run" with the hoglin as its target (2026-12-18), was vanilla's piglin hunt rolling on the hoglin 8 blocks away; the piglin now starts with `HUNTED_RECENTLY`. The hoglin case stays open.
- Reworked Mobs, once in eight `*camp*` milestone batches on 2026-12-01 (passed alone 3 of 3): core `soulCampfireSetsSoulBurning` ("not soul-burning yet" at its 60-tick limit, twice). 8 of 8 alone on 2026-12-08. Not explained: the pig stands inside a lit soul campfire in an 8 x 8 x 8 empty area, and every runner-side way it could miss (unticked chunk, despawn, clock, weather) is covered by the shared isolation; the camp tests' field reset, which bled into neighbours' plots, no longer does. A recurrence logs its surroundings (failure context). `CampPatrolsGameTest.patrolBesideALakeStaysDry` ("the leader is still there: DISCARDED") is fixed (`resetField`, [quality/test-isolation.md](quality/test-isolation.md)).

- **What the 2026-11-30 investigation ruled out and found** (full Reworked Mobs milestone suite, 6 runs per setup):
  - Baseline: 2 of 6 runs failed, both enderman tests (`outOfOrderBuildersFinishHalfBuiltCairn`, `hittingTheStaringEndermanCallsTheTradeOff`). `outOfOrderBuildersFinishHalfBuiltCairn` failed once more in a full build on 2026-12-10 ("0 of 93 standing, 34 set down" at its 8000-tick limit; 2 of 2 alone).
  - Tests 128 blocks apart instead of vanilla's 5 (a grid-spacing mixin): 2 of 3 runs still failed (creeper sky check, camp shade, noble finery), and the suite took 2.6 min instead of ~1.2. Reverted.
  - The test server waiting each tick (up to 50 ms) for the light engine and the endermen's terrain worker: 3 of 6 runs failed (`leftoverBlockLeavesWithIt` twice, the half-built cairn, camp shade). No better than baseline. Reverted.
  - The enderman tests alone, together: 6 of 6 clean. Each has its own test environment, so vanilla runs it in its own batch with nothing else running at once; what breaks them is left behind by earlier batches, not run beside them. Area cleanup wipes only a test's own area: whatever a test builds, spawns or registers outside it (camps built past their area, mobs that wander off, shared registries like `CairnSites`) stays for later batches.
  - Tried and reverted: the endermen's terrain cache never evicting a chunk still being worked out (`TerrainOracle`). With it, `leftoverBlockLeavesWithIt` failed in 4 of 11 runs; without it, in 0 of 10. Why is not known; the eviction thrash it targeted (big Beginning beacons, audit balance report 2) still stands.
- Reworked Mobs, full `-PmilestoneTests` suite: one to three different tests fail in most runs and pass alone (3 of 3 each tried). Seen on `origin/develop` at 254b2084 (2 of 3 runs) and after merging the audit commits (4 of 4 runs): `CampsGameTest.campMobsChaseIntoTheSun` ("the shelter's light should settle"), `CreeperGameTest.afterRunningOffInTheOpenItPauses` (11.4 blocks); 2026-12-07: `CampMindsGameTest.staringItChasesAPlayerWhoComesBack` (passes alone; 0 in the 14 full runs that followed, no failure message recorded). Runs on 2026-12-07 after the despawn, ticking-chunk and cleanup fixes still saw, once or twice in 14, the creeper open-ground and light flakes fixed above, and `CreeperGameTest.runsToFartherCoverWhenShot` (a time-out with no failure context; 0 in the 21 full runs and 16 creeper runs after the `Travel` fix, whose steps its flee uses, then once in 14 full runs after the camp isolation fixes of 2026-12-07, and once more in a full all-mods build later that day, passing 3 of 3 alone; fixed 2026-12-08, unreachable cover, [quality/test-isolation.md](quality/test-isolation.md)). 2026-11-30.
- Reworked Mobs, once each in 21 full runs on 2026-12-07, not reproduced since: `CampDungeonGameTest.leaderLeavesAPlayerPastItsLeashAlone` ("19 ticks targeting or out of its hall", HOME->WALKING_HOME "outside its floor" at t110 with no target; 20/20 alone, 8/8 with its class, 0 in 25 full runs since the camp and reset leaks were fixed; no mechanism found that takes a leader out of its hall untargeted; seen again once in a full build on 2026-12-10, "29 ticks", HOME->WALKING_HOME "outside its floor" at t60, 5/5 alone) and `DrownedGameTest.swimsToALurkSpotNearThePlayer` (TRAVEL at 8.5 7.6 10.2, its spot given up once; seen only with an interim `Travel` that walked the last stretch straight, replaced since; 12/12 alone then, 8/8 with its class and 25 full runs now, 3 of 3 class runs on 2026-12-08). The audit's lead for it (`Travel`'s 40-tick stall cutting off a slow climb at `LEDGE_RISE_SPEED` 0.04) doesn't hold: a swim path has a node per block of height, and rising at least 0.04 a tick takes at most 25 ticks a block, inside the 40.
- Reworked Mobs, `CreeperMindsGameTest.backsOffInTheOpenWithoutZigZagging` (2026-12-10: twice in full builds, 19 and 21.7 off where it wants about 12, so it ran off (FLEE: escape to 16 in 10-block steps) though the scene's player closes at 1.8 a second, under the 2 that makes it run). Its distance message now carries the mind trace: read the next failure. Bisected on 2026-12-10 (`tools/bisect-flake.py`, 3 runs a half): failed beside every class on the first run, passed 3 of 3 beside each half, so no single class breaks it; most likely the load of a big suite, so low priority. Since then its player walks at it drawing a bow on held keys (0.86 a second, well under the 2 that makes it run) instead of a made-up 1.8, so a stretched measuring window can no longer tip it over.
- Reworked Mobs, `GiantSpiderGameTest.wandersAtItsWebWithoutSpinning` (once in 2 full milestone builds on 2026-12-16, 3 of 3 alone): "turned 174.58 degrees a block walking" where the limit is 150. Not explained.
- Reworked Mobs, `SpiderGameTest.hitsBreakTheGrip` (once in 9 full runs on 2026-12-10): the player still had a vehicle after the spider was gone. The message now names it ([quality/test-isolation.md](quality/test-isolation.md)).
- Reworked Mobs, `BossPiglinGameTest.claimsACushionThroneFacingAwayFromItsBackrest` (once in a full milestone run on one server, 2026-12-17; 4 of 4 runs of the boss tests alone): HOMING to the cushion throne from t40, then "no path to his throne" at t200, 3 blocks from the seat with nothing in the way the failure context shows; the navigation found no path at all (`BossPiglin.walkBack`). Lead, not proven: Warding statues link up to 40 blocks (`WardingTuning.LINK_MAX_DISTANCE`) and wards block monsters' path nodes (`WalkNodeEvaluatorMixin`), so statues from two plots of the default batch (Totems' `linkedStatuesWardTheirLoop`, Mobs' crypt yards) could ward his field. Next time: report whether his walk-back spot is warded. Not seen in 6 full runs since.
- Reworked Mobs, `SpiderTerritoryGameTest.deathReleasesTheTerritory` (once in 2 full milestone runs, a server per mod, 2026-12-17): "territory still held on tick 102". Not investigated.
- Reworked Mobs, `CreeperGameTest.sneakedUpOnBehindATrunkItGetsAway` (once in a full milestone build on 2026-12-11, 3 of 3 alone): "should be well away, at 4.6 (HIDE)" on tick 101. The diary: the creeper went WATCH, SEEK, WATCH, then HIDE at t43 ("sneaked up on") and was still walking its path 58 ticks later; server ticks 1 ms mean, every chunk ticking, no light work. So it fled too slowly (or the long way), not stuck or starved. Next: read its path in the trace.

## Bisecting a flake

- `python3 tools/bisect-flake.py <mod> <test id> [--runs 4] [--start-runs 6]`: runs the test alone, then beside every game test class of its mod, then beside halves, keeping the half it still fails beside, until one class is left; it prints each step. A step fails once the test fails in any of its runs. It stops early if the test fails alone (not an interaction), never fails beside everything (too rare at these counts), or fails beside neither half (it takes both, or it's rarer than the runs catch).
- It works because a game test filter can list several selectors separated by commas (`-PgametestFilter='mod-test:a_*,mod-test:b_*'`), any of which a test may match (the shared test mixin `TestSelectionListMixin`).
- Cost: about one suite run per step at its size, so roughly log2(classes) halvings of 4 runs each; for Reworked Mobs (45 classes) budget about an hour, in the background.
- Wanderings, `BubbasWanderingsMilestoneGameTest.standingStonesStayInTheirChunk` (once in a full build on 2026-12-10: "a column whose ring touches a chunk border with room to fall across it" at tick 0; 2 of 2 alone).

## Vanilla tag parity

- Every mob a published mod registers names its vanilla kin, or says it has none, in its mod's core test `ourMobsShareTheirKinsVanillaTags` (`gradle/shared-gametest/.../VanillaTagParity`). The test fails for an unlisted mob and for each vanilla entity type tag (undead, arthropod, fall damage immune, freeze hurts extra, ...) its kin is in and it isn't; a gap kept on purpose goes in the call's `skip` with its reason.
- Kin: Reworked Mobs' woken undead their vanilla mob, Wither Captain the wither skeleton, Soulfire Blaze the blaze, nest and giant spiders the spider, boss piglins the piglin brute and zombified piglin; World Tweaks' four golems the iron golem (the Glimmer none); Wanderings' wanderers the wandering trader.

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
