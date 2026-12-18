<!-- dte:A2 -->
# Docs index

Every live doc in the repo, and where to look before touching a piece of code. `CLAUDE.md` holds the standing orders; this maps everything else. `python3 tools/docs-check.py` fails on a dead link or anchor, a doc under `docs/` or `specs/` missing from this index, CLAUDE.md over budget, or a code comment in main or client sources that isn't a label (a date in it, or a block over 40 words: DTE B38, CLAUDE.md "Style"), and warns about docs over 40 KB (split them into a folder) and stale reports.

## Start here (a new agent, in this order)

1. `../CLAUDE.md`: standing orders, the verification ladder, commands. `../AGENTS.md` points other harnesses (Antigravity, Codex, Cursor) at it and at the skills.
2. `glossary.md`: the repo's coined words (sleeper, cairn, plateau, core vs milestone...). Read it before the specs or their words won't parse.
3. `../specs/STATUS.md`: every feature of every project and where it stands.
4. `dte.md`: the decision tree: what is a leaf (rarely) and what is a spec (nearly everything).
5. The spec for what you're touching (routing table below), and the floor specs that bind every file of a kind.

## Process: how we work

- `process/deciding.md`: decide in the moment; when and how to ask the owner; what the backlog may hold.
- `process/fixing.md`: fix the class, not the line; flaky tests are bugs.
- `process/tuning.md`: read the owner's words as numbers; print them next to vanilla's; sanity bounds.
- `process/parallel-agents.md`: worktrees, merging, who edits which spec.
- `process/porting.md`: moving to a new Minecraft release.
- `process/cloud.md`: the cloud container (JDK, Maven mirror, Xvfb and Vulkan).
- `../.claude/skills/`: tune-numbers, mob-behavior, look, fix-bug, build-feature, wrap-up.

## Floor specs: bind every file that does the thing

- `../specs/mob-behavior.md`: every mob mind in every mod (Phases, the player-action table, traces).
- `../specs/vanilla-subsystems.md`: vanilla's systems to use instead of hand-rolling.
- `../specs/quality.md`: which test, reports, test suites, speed, CI, flaky tests; its parts: [tick budget](../specs/quality/tick-budget.md) (the busy scene), [world audit](../specs/quality/world-audit.md) (every mod on a real server, a real source for everything), [test isolation](../specs/quality/test-isolation.md) (shared test code, test-writing rules), [flakes fixed](../specs/quality/flakes-fixed.md) (each flake found and its cause), [multiplayer test plan](../specs/quality/multiplayer.md) (what to try with two players, and which an agent can check in a server test).
- `../specs/build.md`: the Gradle build, shared code, scripts.
- `../specs/textures.md`: 16x and 32x textures, credits, `texcheck.py`, `texgen-check.py` (generators reproduce the committed art).
- `../specs/prior-art.md`, `../specs/knowledge-base.md`, `../specs/compat.md`, `../specs/settings.md`, `../specs/copy-strings.md`, `../specs/advancements.md`: repo-wide rules for prior art, the knowledge base, compatibility, settings, player-facing text and advancements (one page per mod in `../specs/advancements/`).
- `../specs/releasing.md`, `../specs/player-docs.md`, `../specs/pack-testing.md`, `../specs/reference-projects.md`, `../specs/posters.md`: releases, the player docs vault, pack tests, refmod/refpack, posters.

## Project specs

- Reworked Mobs (C1): `../specs/undead/` (sleepers, waking, variants, loot), `../specs/graveyards.md`, `../specs/monster-camps/`, `../specs/creepers/`, `../specs/endermen/`, `../specs/drowned/`, `../specs/spiders/`, `../specs/slimes.md`, `../specs/mob-factory/`, `../specs/soulfire.md`, `../specs/wither-captain.md`, `../specs/boss-piglin.md`.
- Totems & Artifacts (C6): `../specs/totems-artifacts/`.
- Infused Gems (C4): `../specs/effect-gems/`.
- Reworked Beacons (C5): `../specs/reworked-beacons.md`.
- Reworked Mining (C7): `../specs/reworked-mining.md`.
- World Tweaks (C8): `../specs/world-tweaks/`.
- Extra Recipes (C2, C3): `../specs/extra-recipes.md`, `../specs/extra-recipes-mod.md`.
- Wander (started, no leaf yet): `../specs/wanderings/`: [README](../specs/wanderings/README.md) (owner's rules, parts, compatibility, not vanilla and why), [sites](../specs/wanderings/sites.md), [structures](../specs/wanderings/structures.md), [Wanderite](../specs/wanderings/wanderite.md), [numbers](../specs/wanderings/numbers.md), [Visitors and trades](../specs/wanderings/visitors.md), [tests](../specs/wanderings/tests.md).
- The test world: `../specs/testworld/`.

## Knowledge: Minecraft 26.4, Fabric, packs

`knowledge/README.md` is the index (a "start here" table, then one folder per topic: toolchain, mixins, porting-26x, content, systems, client, testing-debugging, datapacks, datapack-registries, resourcepacks, libraries, reference-mods, no-new-blocks, item-keyed-block-drops, publishing). `knowledge/` holds every file under it.

## Queue and records

- `../BACKLOG.md`: open items only (needs the owner, agent work, owner-parked ideas, the next release).
- `handoff/plan-2026-12-18.md`: the paused work and its unfinished patches (Echo Sword, Echo Armour), for the next agent to pick up.
- `art-todo.md`: every agent-made asset, for the owner to redo; person-made art still needed.
- `research/`: point-in-time research (prior art, balance proposals, feasibility, golem ideas); read for background, not as current rules.
- `reports/`: docs reports from parallel builders and design write-ups waiting to be merged into specs; merged reports are deleted.
- `patches/`, `previews/`: a parked half-finished diff and preview images that specs link to.

## Code → spec routing (find your file here before editing)

| Code | Read first |
|---|---|
| any goal, mob mind or mob mixin, any mod | `../specs/mob-behavior.md`, `../specs/vanilla-subsystems.md`, the mob's spec below |
| `gradle/`, `build.gradle`, `settings.gradle`, `mods/*/build.gradle` | `../specs/build.md`, `../specs/quality.md` |
| any recipe, `advancement/recipes/`, `tools/recipe-unlocks.py`, `tools/recipe-unlocks.json` | `../specs/build.md` "Recipe book unlocks" (the gate table) |
| `gradle/shared-main/` (Phases, Attempts, Travel) | `../specs/mob-behavior.md`, `../specs/build.md` "Shared code" |
| `mods/worldaudit/`, `tools/world-audit.py` (every mod on a real server; a real source for everything) | `../specs/quality/world-audit.md` |
| `mods/onesuite/` (every published mod's server game tests on one server) | `../specs/quality.md` "One server for every mod" |
| `gradle/shared-gametest/` (Report, MobTrace, isolation, TestDiary, Explain, TickRecorder, NamesGameTest, PickBlockGameTest, multi-selector filters), `tools/bisect-flake.py`, `tools/flaky-messages.py` | `../specs/quality.md` "Reports", "Bisecting a flake", "Shared pick-block check"; `../specs/quality/test-isolation.md`, `../specs/quality/tick-budget.md` |
| `mods/*/src/gametest/`, `mods/*/src/test/` | `../specs/quality.md` |
| `mods/bubbas_reworked_mobs/.../undead/`, `sense/`, `meter/`, `display/`, `loot/`, `grip/` | `../specs/undead/`; `sense/Warded`: `../specs/mob-behavior.md` rule 10 |
| `.../grave/` | `../specs/graveyards.md` |
| `.../camp/`, `.../traderpost/` | `../specs/monster-camps/`; `camp/CampHaunting`, `HauntedCampRules`, `api/HauntedCamps`, `mixin/HauntedDropsMixin`: `../specs/monster-camps/haunted.md` |
| `.../creeper/` | `../specs/creepers/` |
| `.../enderman/` | `../specs/endermen/` |
| `.../drowned/`, `.../bogged/` | `../specs/drowned/`, `../specs/undead/` (bogged) |
| `.../spider/` | `../specs/spiders/` |
| `.../slime/` | `../specs/slimes.md` |
| `.../factory/` | `../specs/mob-factory/` |
| `.../api/Ghostly`, `client/ghostly/`, `GhostlyRenderMixin`, `GhostlyArmorMixin`, `GhostlyItemMixin` (the shared ghostly look) | `../specs/ghostly.md` |
| `.../soulfire/`, `.../captain/`, `.../bosspiglin/` | `../specs/soulfire.md`, `../specs/wither-captain.md`, `../specs/boss-piglin.md` |
| `.../spawn/`, `.../world/`, `.../worldgen/` | `../specs/undead/` (natural spawning, worldgen), the structure's spec |
| `mods/bubbas_totems_artifacts/` | `../specs/totems-artifacts/` (one file per totem); `thebeginning/Echo*`, `UnendingCharge`, `client/echo/`: `../specs/totems-artifacts/echoes.md` |
| `mods/bubbas_infused_gems/`, `tools/gem-balance.py`, `tools/gem-textures.py` | `../specs/effect-gems/` |
| `mods/bubbas_reworked_beacons/` | `../specs/reworked-beacons.md` |
| `mods/bubbas_wanderings/` (start here: `../specs/wanderings/README.md`), `site/` | `../specs/wanderings/sites.md`; numbers: `../specs/wanderings/numbers.md` (`python3 tools/report.py bubbas_wanderings`) |
| `mods/bubbas_wanderings/` `structure/` | `../specs/wanderings/structures.md` |
| `mods/bubbas_reworked_mining/` | `../specs/reworked-mining.md` (the curve's numbers: `python3 tools/report.py mining curve`) |
| `mods/bubbas_wanderings/` `wanderer/`, `trade/`, `tools/wanderer-textures.py` | `../specs/wanderings/visitors.md` |
| `mods/bubbas_wanderings/` `registry/` (Wanderite, its block), `advancements.json` | `../specs/wanderings/wanderite.md` |
| `mods/bubbas_field_guide/`, `tools/posters/book.py` `export-mod` | `../specs/field-guide-mod.md`; the book's design and unlocks table: `../specs/field-guide.md` |
| `mods/bubbas_world_tweaks/` | `../specs/world-tweaks/` (golems, ropes/vines, glimmer, lava, generators, fortress, parasitic, biome bands, inventory rows); `brewing/`, `client/brewing/`, `BrewingStandRecipeBookMixin`: `../specs/world-tweaks/brewing-book.md` |
| `mods/bubbas_extra_recipes/`, `datapacks/` | `../specs/extra-recipes-mod.md`, `../specs/extra-recipes.md`, `../specs/pack-testing.md` |
| `mods/testworldshots/`, `testworlds/`, `tools/build-testworld.py` | `../specs/testworld/` |
| `mods/postershots/`, `tools/posters/` | `../specs/posters.md`, `../specs/field-guide.md`, `../specs/copy-strings.md` |
| `mods/refmod/`, `datapacks/refpack/` | `../specs/reference-projects.md` |
| any texture, `tools/*-textures.py`, `tools/pixelart.py`, `tools/faithful32.py`, `tools/texgen-check.py`, `tools/vanilla_jar.py`, `resourcepacks/` | `../specs/textures.md`, `art-todo.md` |
| `decisions/`, `tools/dte.py`, `vendor/dte/` | `dte.md` |
| `gradle/bubbas-deps.gradle`, `tools/one-mod-set.py`, any `fabric.mod.json` `depends` | `../specs/build.md` "Our mods as dependencies" |
| `tools/probe.py` (playtest mirror), `tools/compat-test.py`, `tools/modrinth_fetch.py`, `.../bubbas_wanderings/test/ProbeClientGameTest` | `../specs/quality.md` "Which test", `../specs/compat.md` |
| `player-docs/` | `../specs/player-docs.md` |
| `.github/workflows/` | `../specs/quality.md` "CI on GitHub", `../specs/releasing.md` |
| `tools/mod-metadata.py`, `tools/new-mod.py`, any `MODRINTH.md`, `CHANGELOG.md`, `CREDITS.md`, `fabric.mod.json` metadata | `../specs/releasing.md` |
