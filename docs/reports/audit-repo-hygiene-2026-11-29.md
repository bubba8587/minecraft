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

## 6. Checked and clean

- Textures: every 16x texture has its 32x twin (`tools/texcheck.py`: OK for all seven mods).
- Packs: `tools/pack.py check` passes for both datapacks and both resource packs.
- Worktrees: only the main checkout and `deep_freeze`; no stale agent worktrees or unmerged agent branches.
- Mixin lists: every mixin class read is in its mod's mixin json.

## Not audited yet

CI (`.github/workflows/build.yml`), the Gradle build logic, the Python tools, the game tests themselves, the player docs vault, and whether each spec still matches its code were not gone through in this pass.
