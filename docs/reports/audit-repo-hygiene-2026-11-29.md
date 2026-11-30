# Audit: repo rules and housekeeping (2026-11-29)

Where the code and the repo drift from `CLAUDE.md`'s own rules. None of this changes what players see; nothing here was changed in the audit (each is a sweep with judgement calls, better done by whoever owns that mod's docs).

## 1. Comments are meant to be labels; many aren't (DTE B38)

The rule: a comment says WHAT a block is in a few words; WHY goes in a leaf or the spec, HOW in the spec; no dated owner notes.

- **Reworked Mobs** has 43 dated "(owner, 2026-...)" notes in its main code and many multi-paragraph class comments that explain design and history (examples: `mixin/EndermanMixin` "leaveByDay", `mixin/DrownedMixin` "climbLedges", `enderman/Ripples`, `enderman/EndermanHoles`, `spawn/MonsterCap`, `mixin/MobFinalizeSpawnMixin`).
- **Totems & Artifacts** has 3 dated notes and long explanatory class comments in `keeping/Keeping`, `growth/Growth`, `end/EndTeleport`, `compat/*BeaconPayload`, `registry/ModItems`.
- Infused Gems, World Tweaks, Reworked Beacons, Reworked Mining and Extra Recipes follow the rule.

Doing it properly means checking that each comment's content is in the spec before trimming it, mod by mod. Find them with: `grep -rn "(owner, 20" --include=*.java mods/*/src/main mods/*/src/client`.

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

`SleeperCalmGameTest` was not in the test list in Reworked Mobs' `src/gametest/resources/fabric.mod.json`, so its `bellsAreLoudToSleepers` test ran in neither suite (it seems to have fallen out when the core suite was trimmed on 2026-11-22; `specs/undead.md` still lists it). It is back in the milestone list. Not run by the audit, so it may fail on its first milestone run.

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
- **Player docs:** 82 pages, every wiki link resolves, no code detail in them. Six pages were compared with the code number by number (Trading at Cairns, Totem of the Beginning, Wither Captain, Drowned, Spiders, Boss Piglin) and matched, apart from the web slowing that is now fixed. One page is wrong: **Socketing Gems says "Gems are never lost"**, but combining in an anvil and repairing in the crafting grid destroy them (see the bugs report).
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

## Not audited

The game tests themselves (about 30,000 lines) were not read; only their registration was checked. The texture and world-builder Python tools (`gem-balance.py`, `build-testworld.py`, the texture scripts) and `tools/dte.py` were not read. Specs were not compared with code line by line; the places where they disagree that turned up while reading code are in the other two reports.
