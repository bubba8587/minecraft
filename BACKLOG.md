<!-- dte:A3 -->
# Backlog

**Open items only, kept terse**, one line each with a link to the spec that holds the detail. When an item lands, delete its line (git keeps history). What may go here: `docs/process/deciding.md` ("What goes in BACKLOG.md"). Never "owner to playtest" or builder's choices: everything gets playtested, and the specs say how things work. What is built: `specs/STATUS.md`. Open flaky tests: `specs/quality.md`, "Flaky tests".

## Needs the owner

- **Vault-unlock hitch under shaders** (playtest 2026-12-07): the server unlock and the loot pickups measure fine without shaders. The remaining suspect is the lit runes' energy-swirl render type, which shaders may compile the first time it draws (`specs/totems-artifacts/relics.md`, What an unlock costs). Default: if the hitch is still there with shaders, switch the rune glow to vanilla's common "eyes" glow (a slightly different look) and compare.

Each with the default that stands until the owner says otherwise.

- **North Wind refuses clicks while gliding, out of water** (owner playtest, 2026-11-25; not reproduced): waiting on the owner's `latest.log` from the next time it happens; `[north-wind-debug]` lines show each click (`specs/totems-artifacts/README.md`, Totem of the North Wind). Remove the diagnostics once fixed.
- **Ratify or rewrite the goal drafts A1-A4** (`python3 tools/dte.py unratified`). Default: they stand as drafted.
- **Bury-break system:** how buried loot comes out. Default: a shovel digs it out loudly; by hand it's slow, like packed dirt (`specs/undead/README.md`, Loot on display).
- **Reworked Mining, how mining progress shows the player.** Default: vanilla's crack overlay only (`specs/reworked-mining.md`).
- **A creeper warning before it's fully startled** (creeper audit idea): smoke at the head and a fizz at 75% of its meter. Built and taken back out on 2026-11-30 because the owner ruled "no visible tell below full" on 2026-11-29. Default: the owner's ruling stands.
- **Tipped arrow vs gem arrow of the same effect** (owner: come back to it). Default: the higher level wins, as now.
- **Runes on relic map shreds** (owner: "needs thought", 2026-12-06): whether each shred shows part of its vault's rune code. Options: each piece shows its own fixed rune; a shred's tooltip lists the runes revealed so far; or only the finished map shows them. Default: only the finished map shows the code, as now (`specs/totems-artifacts/relics.md`, The rune panel).

## Agent work

- **Gradle build cache restores Reworked Mobs' classes incomplete** (2026-12-07, two worktrees: 14 of 48 mixin classes, "BellBlockMixin not found" at test start; fix was `./gradlew :bubbas_reworked_mobs:compileJava --rerun --no-build-cache`). Find why the cached output is partial and fix the cache key or turn caching off for that task.

- **Cristel Lib freezes our structure spacing for players** (`specs/compat.md`, Cristel Lib): find a mod-side opt-out (its `data/cristellib/auto_config/` data) so updates' spacing changes reach players who have it.

- **Flaky tests left by B22 oneModSet** (2026-12-07): `CairnTradeGameTest.aWardEndsTheStare` and `hittingTheStaringEndermanCallsTheTradeOff` (Mobs); details in `specs/quality.md`, "Flaky tests". Fix with the `fix-bug` skill. `aWardEndsTheStare` ("endermen never ticked, age 0") looks like the wishing-well test's cause: a forced chunk far off only ticks entities once its neighbours are generated (`specs/quality.md`, Test isolation, far-off builds).

### Bubba's Reworked Mobs
- **Spiders:** a client screenshot of Stormie's wall and ceiling climbing (`specs/spiders/README.md`, Open).
- **Undead before release:** hybrid rendering of sleeper bodies and real 16x/32x body art (`specs/undead/README.md`).
- **Ancient Fabricators:** a test world station; check whether the ~45 "DUMMY block entity" warnings after `/ancient_fabricator place` also happen for a naturally generated one (load one in a fresh world and grep the log).

### Bubba's Reworked Beacons
- Player docs: a gem-in-beacon screen screenshot (client test) once the beacon screen is final.

### Test world
- **Rope course station:** build a swing course in the test world. Owner's measured spacing (2026-12-04): a sprint-jump onto a 3-block rope carries to another 3-block rope with 11 blocks between them, so space the hooks from that and include one gap at that limit; also a long rope to climb and slide, a wall to swing into, a rope through water, and a hook over a drop for an Elytra leap.
- **Backup copies float at y 198** (playtest item 11): the cairn yard and creeper grove copies. Use a small reset datapack left enabled (structure templates would need two 51-wide templates plus the world's `generated/` folder).
- Stations for features that have none (`specs/testworld/README.md`, "No station yet", and newer content in `docs/research/audit-repo-hygiene-2026-11-29.md` 9.2); a client check that clicks every natural-world sign; a screenshot of a crypt niche with its sleeper.

### Repo
- **Render distance without `broadcastOptions()`** (`specs/quality.md` "Client test parts"): `WardCastleClientGameTest` (Totems & Artifacts), `GolemShowcaseClientGameTest` (World Tweaks) and `PosterShots` set render distance without calling `mc.options.broadcastOptions()`, so the server keeps the old chunk distance and far terrain may never render.
- **Multiplayer:** a client game test that starts a dedicated server with all our mods and joins it; check per-player features with two players (watcher creepers, Fabricator debuffs and the Warden, Keeping and Seeking totems, camp and nest triggers, a drowned or spider holding one player while another hits it, enderman trades); player docs say every mod is needed on client and server. Already checked: no client classes in common code, every static per-mob map only touched from server-side code (read through, 2026-11-29), per-level or per-entity state, server-side loading.
- **Visual/client compatibility tests before releases** (`specs/compat.md`): server-side matrix checked (2026-12-03: Lithium, FerriteCore, Terralith, Tectonic, Towns & Towers, Explorify, Easy Magic, Do a Barrel Roll, Universal Graves, Underground Beacons, Extended Beacon Range, Beyond Basic Beacons); client rendering mods (Sodium, Iris, ImmediatelyFast, Entity Culling, Distant Horizons) and recipe viewers (JEI/REI) still to check in a client run.
- **Is the Nether flat enough for outposts?** (owner question, 2026-12-04; `specs/monster-camps/nether-outposts.md`): outposts only try Nether Wastes and Crimson Forest, and a site is refused unless every column out to radius + 4 has a floor within 5 blocks with 5 air above, the floor spread is at most 5 (`MAX_SLOPE`), and it sits 10 above the lava sea; the last count was 5 outposts within 2000 blocks of 5 points on seed 20261116. To do: a report (`tools/report.py`) over several seeds giving outposts per 1000x1000 blocks next to vanilla's bastions and fortresses, and which rule refuses most candidates (slope, headroom, lava height, biome); then decide between loosening the rules, more levelling (terrain adaptation), a smaller footprint, or closer spacing.
- **Glow under shader packs** (owner idea, 2026-12-04; `specs/compat.md` Iris row; owner's pack: Complementary Unbound): packs ignore the full-bright lightmap (Complementary caps entity block light at 0.9), so the Glimmer (no glow layer; `GlimmerRenderer.getBlockLightLevel` only) shows unlit, and the Amethyst Golem's highlight (`entityTranslucentEmissive`) may too; the Stoker, Tether and Scuttler Golems draw a vanilla eyes-type glow layer, which packs draw as glowing with no setting. Read from Complementary's source (`gbuffers_entities`, `customEmission.glsl`): an emissive map (labPBR `_s` alpha) is ignored at its defaults (`IPBR_EMISSIVE_MODE` 1) and only read once the player switches that setting to labPBR, so the map is the less compatible route. Plan: a glow-mask layer per Glimmer light stage on the eyes render type, drawn only while a shader pack is in use (look without shaders unchanged), then the same audit for the Amethyst Golem, Will-o'-Wisps, Soulfire mobs and lit Chisel runes (`energySwirl`); optionally `_s` maps as well. Owner idea (2026-12-07): carved runes as depth in normal maps under packs; the runes are an overlay drawn with the font texture (`crumbling`, a pack's damagedblock pass), not part of the block's sprite, so a normal map would ride on our own rune texture and only show if the pack reads normals in that pass: check in the same session. Needs the owner's eye under the pack: no shader pack runs in the client tests.
- **A "failed" sound when Soulfire negates a Totem of Undying** (owner idea, 2026-12-04; `specs/soulfire.md` Totems): when a held Totem of Undying is skipped because the death was Soulfire (`mixin/TotemBypassMixin`, including Soulfire Lava), the totem is not used up and nothing triggers, but a sound says it failed. Default: a vanilla sound at the victim (a low-pitched totem use or a soul escape), only when a totem was actually held; the same for a Totem of Keeping that doesn't keep.
- **Rebuild the grandfathered upscaled 32x textures** (specs/textures.md "No scripted upscales"): from Faithful 32x or drawn at 32x, then take each script off `UPSCALE_GRANDFATHERED` in `tools/texcheck.py`: relics, talismans, statues and totem fallback icons (Totems and Artifacts). Off limits for now (owner, 2026-12-03): don't redesign Totems & Artifacts art until the owner says so; bug fixes are fine.
- **Before the Reworked Mobs release:** the Faithful 32x credit and links on its Modrinth listing and player docs page (biome creeper skins use its colors).

## Parked by the owner

- **Slime merging** (decent idea, not now): slimes that bump into each other merge.
- **Not now (2026-11-24):** World Tweaks environment ideas (rain puddles, mudslides, sandstorms, mountain wind, avalanches); calming sleepers with a "lull" game event tag; the Grave Talisman as a rare find on sleepers; mob spawner tweaks.
- **An inventory screen for gems** (2026-11-25; `/gems` covers it for now): beside the 4 armor slots, 12 rows (3 per piece, one per socket) with blank outlines for empty sockets, plus a recessed summary panel of the combined effects.
- **Silence on a weapon** ("quiet kills", deafening players) and **Breeze on a weapon** (revisit after playtesting): `docs/research/effect-gems-strength-proposal.md` Q20/Q21.
- **Totem of Seeking in a beacon:** a new, unique beacon mechanic is welcome when one comes up.
- **More golems:** `docs/research/golem-ideas.md` ("not bad but I'm not convinced on any"; the Drainer "a possibility").
- **Mob Factories as farms:** crypts, war camps, bigger dungeons with spawners (2026-11-16).
- **Camp pieces** ("camps are fine as they are", 2026-11-30): two-chamber rooms, loot themed per camp kind, bridges to outcrops or skull tops, ramps up outcrops, nether fossil bones near skulls, leveling rough high ground (`specs/monster-camps/README.md`, "Big pieces").

## When we move to 26.4

- **Frostbites** as Sleeping Undead, frozen in ice in Ice Caves, and in cold-biome Monster Camps (promised on posters as [Coming in 26.4], `specs/copy-strings.md`).
- **Freezing gem** from 26.4's Freezing potion, brewed; worn, it lets the wearer walk on powder snow without freezing; on a weapon, hits slowly freeze the target (promised on posters).
- **Infinite jukebox:** the Ancient Fabricator office jukebox loops with it.
- **Bogged camp weeds:** 26.4 stops light from breaking mushrooms, so the brown mushroom weeds that can die in daylight on 26.3 stop doing so; nothing to change.

- **Rope and Tether Golem on dedicated servers:** with `allow-flight=false`, vanilla's 80-tick floating check may kick a player hanging still on a rope or held up by a Tether Golem's lead; test on a dedicated server and exempt them the way vanilla exempts elytra flight.
- **Tether Golem's mind is hand-written flags, not `Phases`** (`TetherGolem`: following, reel pause, reeling, suppressed): it has its exits now (cargo wait 100 ticks, wedged 40 ticks, blocked destination), but no player-action table, no response to being hit (the other golems are STARTLED), and it snaps its facing to its velocity. Move it onto `Phases` with a table in `specs/world-tweaks/tether-golem.md` and add it to the minds table.

