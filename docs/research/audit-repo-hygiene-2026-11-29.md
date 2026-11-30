# Audit: repo rules and housekeeping (2026-11-29)

Where the code and the repo drift from `CLAUDE.md`'s own rules. None of this changes what players see; nothing here was changed in the audit (each is a sweep with judgement calls, better done by whoever owns that mod's docs).

## 1. Comments are meant to be labels; fixed (DTE B38)

The rule: a comment says WHAT a block is in a few words; WHY goes in a leaf or the spec, HOW in the spec; no dated owner notes.

**Fixed (2026-11-30).** Every comment block over 40 words and every dated comment in main and client sources (all mods and `gradle/shared-main`) was cut to a label pointing at its spec, about 270 blocks, nearly all in Reworked Mobs and Totems & Artifacts. Each one's substance was checked against the spec first; where the spec didn't have it, it moved there (refmod's no-new-blocks patterns, the boss piglin's flee plan and throne blocks, loot display poses and the deferred hand-grab, the meter sync rule, the drowned's ledge rise, the shared gaze cone and `Every`, spider nest brain, cocoon and web drawing, keeping's respawn effect, statue checklist, bogged camps' wet corners). `tools/docs-check.py` now fails on a dated comment or a comment block over 40 words in those sources (CI runs it), so the class can't come back.

## 2. Game code that asks "am I on the test server?"

Ten places in Reworked Mobs' main code check `instanceof GameTestServer` and switch a feature off there: `EndermanMixin` (leaving by day), `CampPatrols.tick`, `TargetWorld.target`, `CairnSites.naturalSites`, `EndermanHoles.tick`, `EndermanSpawning.tick`, `CairnGifts.tick`, `CairnTrades.tick`, `FabricatorSites.naturalSites` and `creeper/WatcherSpawning`. It works, but it means the tests never run those timers and spawners the way a real world does, and each new feature has to remember to add the check. A single switch per feature set from the test setup (as `Fabricators.force` and `TargetWorld.overrideTerrain` already do) would keep test knowledge out of game code.

Related test-only hooks living in main code: `Fabricators.destinationOverride` (a public static field), `TargetWorld.overrideTerrain`, `TerrainOracle.PROFILE`.

## 3. Leftover diagnostics (known)

`[north-wind-debug]` log lines at INFO on every right-click with the Totem of the North Wind (`client/mixin/NorthWindClickLogMixin`, `northwind/TotemOfNorthWindItem.use`). They belong to the open North Wind bug in `BACKLOG.md` and should go when it closes; they would be noise in a release.

## 4. English text written in code

These show English whatever the player's language, and can't be changed by a resource pack: the "Fabricator Heart" item name (`factory/FabricatorLink.heart`), the Fabricator's beacon description lines (`compat/FabricatorBeaconPayload.describe`), the two "this server runs ... install the same mod" disconnect messages (Extra Recipes, Reworked Beacons), and the op commands' replies (fine for op commands).

## 5. Decision tree

`dte validate` passes (26 leaves, 0 errors). Two advisory notes from `dte scope` worth a look some time:

- every leaf is still "ai, unratified": none has been ratified by the owner;
- B1 (Fabric loader) is cited by 27 % of all files, and C5 to C8 (Beacons, Totems, Mining, World Tweaks) hang straight off an A leaf with no B leaf between.

## 6. Build and test tooling

### 6.1 Cross-mod test runs can be skipped as "already passed" when only the other mod changed (worth fixing)

`gradle/fabric-mod.gradle` skips a mod's server game tests when its own compiled code and resources match the last passing run. For runs with a `-Pwith*` flag (`:bubbas_totems_artifacts:build -PwithMobs`, `-PwithBeacons`, `-PwithGems`), the fingerprint includes the flag's name but not the other mod's jar. So after a change to Reworked Mobs alone, the Totems tests that exist to prove the two work together are skipped and reported as up to date. `-PrerunGametests` forces them, but nobody is told to use it.

- Fix idea: add the other mods' jars that are on the test runtime (`mobsJar`, `beaconsJar`, `gemsJar`) to the fingerprinted files. Not done in the audit: it changes the build loop every session depends on, and the audit could not run a build to prove it.
- Until then: use `-PrerunGametests` with any `-Pwith*` run. This audit changed Reworked Mobs (`api/Sleepers` users, crypt yards), so the next `-PwithMobs` Totems run should be forced.

### 6.2 A game test that had stopped running (fixed)

`SleeperCalmGameTest` was not in the test list in Reworked Mobs' `src/gametest/resources/fabric.mod.json`, so its `bellsAreLoudToSleepers` test ran in neither suite (it seems to have fallen out when the core suite was trimmed on 2026-11-22; `specs/undead/README.md` still lists it). It is back in the milestone list. Not run by the audit, so it may fail on its first milestone run.

Every other test class in every mod is registered (checked mechanically: about 540 test methods across the mods).

### 6.3 Smaller things

- **Mod icons:** Reworked Mining, Reworked Mobs, Totems & Artifacts and World Tweaks name `assets/<mod>/icon.png` in `fabric.mod.json`, but only Infused Gems has the file (a scripted placeholder). The game shows a default icon and logs a warning. They are on `docs/art-todo.md` as "none yet", which is right (B14: a person makes them).
- **`tools/install-to-modrinth.ps1`:**
  - It checks whether the game is running only before editing `options.txt`, not before swapping the jars. With the game open the jar delete fails partway. A check at the top would make it safe to run blind.
  - It downloads Fabric API only when the profile has none, so a profile keeps an older Fabric API after `fabric_api_version` is bumped.
  - It does not add Stormie's Spiders, which Reworked Mobs requires (a fresh profile won't start until `add-modrinth-mod.ps1 stormies-spiders` is run).
- **`tools/pack.py build`** puts a datapack's PackTest test functions (`data/<ns>/test/*.mcfunction`) and `packtest.commands` into the release zip. `bubbas_extra_recipes-1.1.0.zip` carries seven test functions. Vanilla ignores them; they are just not meant to ship.
- **CI:** read through; nothing wrong found. Tag and version checks, the milestone switch and the release jobs do what `specs/releasing.md` says.

## 7. Docs

- **`specs/STATUS.md` (fixed):** it was last checked on 2026-11-24 and was missing the Boss Piglin and its zombified form, Soulfire, Soulguard, Eye of the Soul, pillar, biome and cave creepers, camp patrols, stables, chest tiers, camp dungeons, Parasitic, deep-sea fortresses, the "won't drop" cue and the 26.4 port branch. Four of its links pointed at headings that had been renamed. All added or repaired; every link now resolves.
- **`BACKLOG.md` (fixed):** one line was stale (golem reports "still to merge" that are merged, part names already in `CLAUDE.md`). The multiplayer "Threads" to-do is answered there now: every static map was checked and is only touched from server-side code.
- **Player docs:** 82 pages, every wiki link resolves, no code detail in them. (All pages were compared with the code in the third pass: section 9.3.) Six pages were compared with the code number by number (Trading at Cairns, Totem of the Beginning, Wither Captain, Drowned, Spiders, Boss Piglin) and matched, apart from the web slowing that is now fixed. One page is wrong: **Socketing Gems says "Gems are never lost"**, but combining in an anvil and repairing in the crafting grid destroy them (see the bugs report).
- **Two design reports left in `docs/reports/`** for features that are built: `camp-dungeon-design-2026-11-29.md` and `mining-nodrop-design-2026-11-29.md`. Delete them once whoever owns those docs confirms the spec has everything.

## 8. Checked and clean

- Textures: every 16x texture has its 32x twin (`tools/texcheck.py`: OK for all seven mods).
- Packs: `tools/pack.py check` passes for both datapacks and both resource packs.
- Worktrees: only the main checkout and `deep_freeze`; no stale agent worktrees or unmerged agent branches.
- Mixin lists: every mixin class read is in its mod's mixin json.
- Names: every translation key written in code has an English name; every sound has its subtitle.
- Data: every tag, loot table, damage type and structure named in code has its data file; all JSON parses.
- Dependencies: each mod's `fabric.mod.json` `depends` matches what it needs (only Reworked Mobs has a hard outside dependency, Stormie's Spiders, and its Modrinth list names it).
- World generation code does not touch shared state or the server's random number source from worker threads.

## 9. Third pass: game tests, tools, player pages and specs

### 9.1 Game tests (all 511 read through a digest of every test's checks; Extra Recipes, Reworked Beacons and the shared tests read in full)

The tests are in good shape. Checked by script: no test without a check (103 hand off to a helper that has them), no swallowed errors, no unseeded randomness, no real-time sleeps. Every test body is reached from a registered class.

- **Core suites have grown well past "small"** (`specs/quality.md` said World Tweaks 3, Reworked Mobs 14, Totems 17; the real counts are World Tweaks 18, Totems & Artifacts 19, Reworked Mobs 21; the spec line is corrected). World Tweaks' core also holds every golem test, some up to 2000 ticks long. These run on every build. Trimming each to one smoke test per mechanic and moving the rest to the milestone list is a small edit in each `fabric.mod.json` and core class; not done here because it can't be checked without running.
- **Tests check what the server knows, not what the player feels.** The web bug found earlier (webs didn't slow players) slipped through because `websSlowAndCut` only checks that a pig is "touching" a strand. The same shape of gap exists wherever an effect is applied to a player's movement.
- **No test yet for the bugs fixed in this audit.** Objectives, one line each, for whoever may write tests:
  - a player walking through a spun web moves slower than on open ground (client test, like the gem `weaving` part);
  - a held victim released by a drowned or spider has gravity again after a save and reload;
  - a relic vault or crypt cut by a chunk border has the same chest contents whichever chunk builds first;
  - items released from a Gathering ring despawn (their age counts again);
  - a Scuttler whose barrel can't be placed keeps it and waits;
  - Ender gems don't blink a creative or invulnerable wearer;
  - a woken stray standing in powder snow stays a woken stray.

### 9.2 Tools (every script read except the texture drawing scripts, the poster scripts and `tools/dte.py`; `testworld-grounds.py` read to about half)

- **`tools/gem-balance.py` gave different numbers on the owner's PC (fixed).** It added up a list of fractions with Python's plain `sum`, which changed its rounding in Python 3.12. On this PC (Python 3.10) the last digit of one number in `balance.json` came out different, so its own `--check` ("is the mod's copy stale?") failed and a regenerate would have flipped the file back and forth between machines. It now uses exact summing (`math.fsum`), which gives the committed value on every version. After the fix `--check` passes and a full regenerate changes nothing.
- **The models match the game:** `camp-loot.py`'s seven tables are identical to the committed loot files; `cairn-pace.py` and `drowned-danger.py` use the same numbers as `EndermanTuning` and `DrownedTuning`; the generated test world functions match `testworld-grounds.py` (19 of 19 files); recipe unlock files are current and none is orphaned.
- **`tools/recipe-unlocks.py --check` is not run in CI,** so a recipe added without rerunning it would ship without its recipe book unlock. It also never deletes the unlock file of a removed recipe. One line in the workflow's datapacks job would cover the first.
- **`tools/packtest.py`** downloads the Fabric server launcher without a checksum (Fabric API and PackTest are checked against Modrinth's). `packload.py`, `packtest.py` and `build-naturalworld.py` all use port 25599, so two of them can't run at once.
- **`tools/new-mod.py`** writes resource pack format 97 as a fixed number. The "New Minecraft release" steps in `CLAUDE.md` bump each `pack.mcmeta` but don't mention this script.
- **`tools/prior-art.py`:** the `--all-versions` flag does nothing (the branch is empty).
- **`tools/camp-loot.py`** leaves a temp folder behind on every run.
- **Small fixes made:** `tools/mcsrc.py` now says so when it skips the vanilla data (no client jar found) instead of silently leaving it out; `build-testworld.py`'s help text said "both mods".
- **The test world has no station for much of the newer content** (the owner steers by play, A3): Totem of the North Wind, totem statues, relic maps and vaults, the three golems, deep-sea fortresses, Parasitic, the Wither Captain, the Boss Piglin, Soulfire, Soulguard and the Eye of the Soul, quartz gear and True Unbreaking. The Gem Testing Grounds have no Soulguard gem sign. The natural world's signs cover Reworked Mobs' structures only (no relic vault, no deep-sea fortress). `specs/testworld/README.md` lists some of this under "Not in this world".

### 9.3 Player pages (all 82 compared with the code, apart from the long Bubba Test World page)

Nearly everything matched, number for number. Fixed in the pages:

- **Eye of the Soul:** the Reworked Mobs overview said 5 seconds of Phasing; it is 10.
- **Camp patrol maps:** Monster Camps said the patrol leader "always" drops a map; it is 1 in 4.
- **Explorer maps:** the graveyard and camp maps are sold by apprentice cartographers (level 2), not journeymen (the spec had the same slip).
- **Boss Piglin:** he keeps about 16 blocks from players, not 10.
- **Stoker Golem:** it works furnaces within 32 blocks of it, not "32 blocks across".
- **Totems & Artifacts overview:** ten more totems, not nine.
- **Giant spiders** also live in jungles (the overview only said old-growth taiga).
- **Home** now lists World Tweaks' golems and Reworked Mobs' Nether content, and no longer calls the mining curve "steep".
- **Creepers and Boss Piglin** had change-log wording ("no longer", "it used to", "New look", "now"), which `specs/player-docs.md` rules out; rewritten as plain current behaviour.

Left for the owner or a docs pass:

- **"You" instead of "the player":** the vault's style rule says third person. Totem of Seeking uses "you" 16 times, Monster Camps 4, Creepers 3, Mining Curve 2. Not changed here: it is a rewrite of whole pages, and the owner may prefer how they read.
- **Socketing Gems** says "Gems are never lost" (see the bugs report: two ways they are).
- **Relic Maps** says about 1 apprentice cartographer in 5 sells a shred (see B9 in the bugs report).

### 9.4 Store pages and release notes

- **Reworked Mining's `MODRINTH.md` (fixed):** it still described the old curve ("Wood can't mine deepslate at all; copper and iron are about normal on stone"). The two lines that were agent text now describe the current curve. The owner's own sentences were left alone.
- **World Tweaks' `MODRINTH.md` (partly fixed 2026-11-30):** its two false agent lines (the intro and "No new world generation") now say what's true. Lines for Parasitic, deep-sea fortresses, the golems and stone generators wait for the owner in `docs/research/store-text-drafts-2026-11-30.md`.
- **Extra Recipes' `MODRINTH.md`** says "Diorite & co. blast to Quartz"; in the mod they blast to a Quartz Shard, four to a quartz, and the datapack alone has no such recipe. It is the owner's sentence, so it was left; a replacement waits for the owner in `docs/research/store-text-drafts-2026-11-30.md`.
- **Infused Gems, Reworked Mobs and Totems & Artifacts (fixed 2026-11-30):** each now has a `CHANGELOG.md` and a draft `MODRINTH.md` led by the owner's strings; the agent-drafted lines wait for the owner in `docs/research/store-text-drafts-2026-11-30.md`. The first four mods' changelogs now list what 0.1.0 contains.

### 9.5 Specs

Checked by script across every spec: each class, method, constant, test name and file path written in a spec exists in the code or in vanilla (about 1,000 names), and each constant quoted with a number has that number. Read in full: prior-art, knowledge-base, build, extra-recipes, settings, player-docs, vanilla-subsystems, reference-projects, pack-testing, releasing, compat, quality, and every spec's "Open" list. Fixed:

- `specs/creepers/README.md` named a sky check (`WatcherSpawning.underSky`) that no longer exists; the code uses vanilla's `canSeeSky`.
- `specs/totems-artifacts/README.md` listed a `WardingLoot` class that is gone, and called the ripple test a core test (it is a milestone test with a different name).
- `specs/spiders/README.md` named a test that was renamed.
- `specs/monster-camps/README.md` still listed "patrol state isn't saved" as open; it is saved, and tested.
- `specs/extra-recipes.md` said 16 recipes; there are 15.
- `specs/settings.md` listed a mining rule for a feature that no longer exists, and its lists now note everything added since it was written.
- `specs/quality.md` core suite sizes (above).

Not fixed: `specs/quality.md`'s table of old flaky tests names two tests that no longer exist; it is history, so it was left.

## Not audited

- Nothing was run: no game, no game tests. The only Gradle use was compiling, and the only scripts run were static checkers and generators (`texcheck.py`, `pack.py check`, `recipe-unlocks.py --check`, `gem-balance.py`, `testworld-grounds.py` into a scratch folder).
- The long specs (totems-artifacts, monster-camps, effect-gems, world-tweaks, undead, endermen, creepers, spiders, mob-factory, graveyards, drowned, soulfire, boss-piglin, advancements, testworld, textures, posters, copy-strings) were checked by script and through the player pages that carry their numbers, and their "Open" lists were read, but their prose was not read line by line against the code in this pass.
- The texture drawing scripts, the poster scripts and `tools/dte.py` (vendored tool) were not read. The Bubba Test World player page was not compared with the builder station by station.
- Client model shapes and animation maths were skimmed only.
