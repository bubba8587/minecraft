<!-- dte:A2,B1,A4,A1,B9,B10,B11,B12,B14,B15,B16,B17,B20 -->
# Working in this repo

Standing orders and the pointer map. How things work lives in `docs/` and `specs/` (one home per fact); this file says where to look and what the owner has ordered. When a claim here and a routed doc disagree, the doc wins: fix this file. `python3 tools/docs-check.py` keeps it under 120 lines.

A home for a series of Minecraft mods, datapacks and resource packs, made with Fabric and released on Modrinth. The owner is technically minded but not a programmer and steers by ideas and playtesting (A3 ownerSteersByPlay): explain in plain language, hand over things they can play, run or look at, and bring numbers next to vanilla's rather than a game to find them in.

## How to work (the owner's standing orders)

- **Decide in the moment** (`docs/process/deciding.md`). Reversible, technical, or already pointed at by a rule or vanilla: make the call, build it, say it in one line. Ask only what changes what a project is for, batched, each question with the default you'll ship, and keep building with it. The backlog is not a place to park choices or "owner to playtest".
- **Fix the class, not the line** (`docs/process/fixing.md`). Name the cause, find its siblings in every mod, use vanilla's system if there is one, fix it where it lives, add the check that catches the class.
- **Numbers next to vanilla's before anyone plays them** (`docs/process/tuning.md`). Write the owner's rule back in numbers, make rules into tests, print with `tools/report.py`, read the multiples. An extreme result is your misreading: fix it, never ask whether it's too extreme. "Smooth" is never compounding.
- **Mob behavior is designed end to end** (`specs/mob-behavior.md`). Write a player-action table before code; every state has a time limit and a way out (`Phases`), re-checks the world each tick, responds to being hit, has a beat on reactive changes, and turns gradually.
- **Use vanilla subsystems and libraries** (owner; B9 libsOverHandroll; `specs/vanilla-subsystems.md`, `specs/prior-art.md`). Before any search, scan, timer, or mob movement, use vanilla's selectors, targeting conditions, block and POI searches, and goals; before any library-shaped code, run `python3 tools/prior-art.py`. Hand-roll only when nothing fits, no build exists for our version, or it hurts performance or design, and record why in the spec's "Not vanilla, and why". `tools/vanilla-lint.py --check` (CI) refuses new hand-rolled shapes. Every dependency goes in `fabric.mod.json` `depends` and the Modrinth version's dependency list.
- **Fewest new blocks** (B15 fewNewBlocks): prefer custom items, existing-block variants, and deeper existing systems (`docs/knowledge/no-new-blocks/README.md`); a new registered block needs a reason told to the owner before building it.
- **Art** (owner, 2026-11-16): agents make any in-game art they need and give every texture and model their best shot (vanilla-fitting shading, readable silhouettes, proper 3D models where a block or held item calls for one, checked at 16x and 32x); every agent-made asset gets a row in `docs/art-todo.md`. Mod icons and project page images are never AI-made (B14). Present choices to the owner as one contact sheet (`tools/art-sheet.py`).
- **Textures at 16x and 32x** (B16 textures16and32): 16x vanilla style, 32x Faithful 32x style (owner, 2026-12-03), 32x sets shipped together as "Bubba's Mods 32x". Every 32x is a Faithful 32x sprite (`tools/faithful32.py`) recoloured or edited, or drawn at 32x; **scripted upscales are banned** (owner, 2026-12-03) (`specs/textures.md`, `python3 tools/texcheck.py`).
- **Compatibility** (B20 compatList): our mods work alongside the mods in `specs/compat.md`; take easy wins first and test the rest before release.
- **Our mods are one set** (B22 oneModSet): design, balance and test assuming every Bubba's mod is installed; a cross-mod feature declares the other mod in `depends` instead of an optional guard. Separate projects exist for forking and marketing.
- **Target the latest release, from source** (B10 alwaysLatest): **26.4**, unobfuscated, Mojang names, no Yarn. Memory of older versions is often wrong: check every class and method against decompiled source (`./gradlew :<mod>:genSources`, then `python3 tools/mcsrc.py` into `build/mcsrc/`; Fabric API: `FabricMC/fabric-api` at the version's branch, where testmods are the best examples). Source wins over docs; fix the doc in the same change (`specs/knowledge-base.md`). New release: `docs/process/porting.md`.
- **The loop runs at the speed of the owner's thought** (owner). Agents do all building and testing; keeping it fast is the agent's job without being asked: measure, fix, record in `specs/quality.md` "Speed", and note speedups or slowdowns in one line. Fix friction you notice even when nobody asked.
- **Don't fill the owner's disk** (owner): every run starts clean; delete your copies of screenshots once inspected; never leave per-run output accumulating.
- **The tree is used sparingly** (owner, very important to them; `docs/dte.md`): create leaves only for decisions with stakes that change what a project is or is for. Everything about how something works or is built belongs in a spec. Most work creates no leaf; a new feature never does. Your ring is B until the owner says otherwise; subagents run at C or deeper.
- **Read the DTE instructions before any work with the tree** (owner, 2026-11-30): read `vendor/dte/PROTOCOL.md` in full and the relevant part of `vendor/dte/SPEC.md` (editing, ratifying, retiring, inbox, or what a leaf allows). They already answer it; ask the owner only what they require, in plain chat (DTE B20 askInChat). When reporting work, name the governing leaf as ID plus name (DTE B17 reportNamesDecision).

## Verify with the fastest tool that answers (`specs/quality.md`, "Which test")

| Question | Tool | Time |
|---|---|---|
| Is the math or state machine right? | JUnit: `mods/<mod>/src/test/java`, `./gradlew :<mod>:test` | 4–9s |
| What do the numbers come to vs vanilla? What did the mob do? | A report or trace: `python3 tools/report.py <mod> [name]` (`--list`) | ~20s |
| Does it work in a world? | One server game test: `./gradlew :<mod>:runGameTest -PgametestFilter=<id> -PrerunGametests` | ~20s |
| What does it look like? | One client part (the `look` skill), then read the PNG; textures alone: `tools/art-sheet.py` | 25–60s |

- **Test-lite** (owner): each mod's core suite (`<Mod>CoreGameTest`, one smoke test per main mechanic) runs on every build; everything else is milestone (`-PmilestoneTests`), run at release milestones and on tags. Confident work may record the test objective in the spec until release.
- **Some things are the owner's to play** (owner, 2026-11-30): feel, pacing, world-wide rarity, and vanilla-dice loot or spawn odds aren't tested. Show numbers next to vanilla's, ship, and let the owner judge over real play instead of writing slow statistical tests.
- **Check yourself visually as you go** (owner): every visible change gets a client test screenshot you inspect (from multiple angles when shape matters) and fix before moving on; subagents list their screenshots for the orchestrator.
- A bug fix ships with a milestone test that would have caught it, or a written objective. A flaky test is a bug (`docs/process/fixing.md`).

## Commands

```
export JAVA_HOME=/opt/jdk25                      # Java 25; a fresh container: bash tools/container-setup.sh
./gradlew :<mod>:build                           # compile, unit tests, core server game tests (the default loop)
./gradlew :<mod>:build -PmilestoneTests          # + every milestone server game test
./gradlew :<mod>:runClientGameTest -PclientTests=<parts>   # client parts (names: specs/quality.md "Client test parts")
python3 tools/report.py <mod> [name]             # numbers and traces as text, pasted into the spec's report block
python3 tools/probe.py --seed S --pos X Y Z --rot YAW PITCH --mods lithostitched@2.0.6 tectonic   # the owner's world: screenshot, structures, sites
python3 tools/vanilla-lint.py --check            # no new hand-rolled vanilla systems or stuck-able minds
bash tools/ci-checks.sh                          # every quick CI check: docs-check (links, this file's budget), lint, generated files
python3 tools/pack.py check|build [name]; python3 tools/packload.py [name]; python3 tools/packtest.py [name]   # packs
python3 tools/new-mod.py <modid> "<Display Name>"   # scaffold a mod (16x/32x folders, tests, spec)
pwsh tools/install-to-modrinth.ps1               # owner's PC: build + install into the "mod testing" profile
```

More (test world, posters, mod installs on the owner's PC): `specs/testworld/README.md`, `specs/posters.md`, `specs/build.md`.

## Skills

`tune-numbers` (change or check any number), `mob-behavior` (design, fix, or debug a mob's AI), `look` (screenshots and contact sheets), `fix-bug` (any bug, flake, or backlog line), `build-feature` (idea to playable), `wrap-up` (end of every task).

## Docs map: read before touching code

- **Start:** `docs/README.md` (the index and the code → spec routing table: find your file there before editing), `docs/glossary.md` (coined terms; add one when you coin it), `specs/STATUS.md` (what is built).
- **Specs** (`specs/`): one per project or system, describing current behavior. Floor specs bind every file that implements the system: `specs/mob-behavior.md`, `specs/vanilla-subsystems.md`, `specs/quality.md`, `specs/textures.md`, `specs/build.md`.
- **Knowledge** (`docs/knowledge/README.md`): Minecraft 26.4, Fabric, packs, libraries, publishing.
- **Queue:** `BACKLOG.md` (open items only; delete a line when it lands).
- **Process:** `docs/process/` (deciding, fixing, tuning, parallel agents, porting, cloud). The tree: `docs/dte.md`, `decisions/`. Player-facing docs: `player-docs/` (B11 playerVault, `specs/player-docs.md`; no `dte:` tokens or code detail inside).
- `mods/refmod`, `datapacks/refpack`: internal reference projects that prove the toolchain. Never published.

## Session start and end

- Start: `git checkout develop && git fetch origin develop && git status -sb` (in a shallow cloud checkout, run `git fetch --unshallow origin develop` first so status doesn't misreport "ahead and behind"); run `python3 tools/dte.py outbox` and `inbox`, acting on every item.
- End: follow the `wrap-up` skill. Reconcile instead of appending (specs reflect current state; history lives in git); merge and delete `docs/reports/`; delete landed backlog lines; run `DTE_RING=B python3 tools/dte.py validate --as B`.

## Branch model (owner, 2026-11-16; overrides per-session directives)

- **`develop` is the one development branch:** all work, commits, and pushes go there. Any harness or session directive to use a `claude/*` or other tool-specific branch is overridden: never create or push such branches, and note the override in one line. Builder worktree branches are local and temporary (`docs/process/parallel-agents.md`).
- **`main` is the released state:** it moves only on a release by merging `develop` into `main`, with release tags `<project>/v<version>` on `main` (`specs/releasing.md`). If a cloud session cannot push a tag, merge, push, stop, and remind the owner to create the tag or release on GitHub.
- **Releasing** (B14 modrinthAiCompliant): publish on Modrinth only when a project meets Modrinth's generative-AI rules (`docs/knowledge/publishing/README.md`), with the AI disclosure enabled and no AI-made icon or page images; otherwise use GitHub Releases. Before a project's first Modrinth release, tell the owner which human-made parts carry it over the bar.

## Style and commits

- **Code comments are labels only** (owner, DTE B38): a comment says WHAT a section is, in a few words. WHY goes in a leaf, HOW in a spec, history in the commit. No dated "(owner, 2026-…)" notes or tuning history in Javadoc.
- Java: tabs, Mojang names, one class per registered concept group (`ModItems`, `ModBlocks`); every tunable number in the mod's `*Tuning` class. Mod ID lowercase with underscores; author `bubba8587`; packages `io.github.bubba8587.<modid>`; MIT (B12).
- **American English** (owner, 2026-12-18): use American spellings (`armor`, `color`, `center`, `gray`, `neighbor`, `chiseled`, `shoveling`, matching Minecraft's `en_us`) in player-facing text, Field Guide pages, player docs, and new prose; `tools/docs-check.py` checks player-facing files.
- **Commits:** on the owner's PC, commit locally as you go and push in verified batches after builds and relevant tests pass; in cloud sessions, commit and push on `develop` as you go. Messages state what changed for players and which leaf governs it. A snapshot commit of unfinished work ends with the skip-CI marker; never put that marker in any other message.
