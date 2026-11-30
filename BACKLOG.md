<!-- dte:A3 -->
# Backlog

**Open items only, kept terse**, one line each with a link to the spec that holds the detail. When an item lands, delete its line (git keeps history). What may go here: `docs/process/deciding.md` ("What goes in BACKLOG.md"). Never "owner to playtest" or builder's choices: everything gets playtested, and the specs say how things work. What is built: `specs/STATUS.md`. Open flaky tests: `specs/quality.md`, "Flaky tests".

## Needs the owner

Each with the default that stands until the owner says otherwise.

- **North Wind refuses clicks while gliding, out of water** (owner playtest, 2026-11-25; not reproduced): waiting on the owner's `latest.log` from the next time it happens; `[north-wind-debug]` lines show each click (`specs/totems-artifacts/README.md`, Totem of the North Wind). Remove the diagnostics once fixed.
- **Ratify or rewrite the goal drafts A1-A4** (`python3 tools/dte.py unratified`). Default: they stand as drafted.
- **Bury-break system:** how buried loot comes out. Default: a shovel digs it out loudly; by hand it's slow, like packed dirt (`specs/undead/README.md`, Loot on display).
- **Reworked Mining, how mining progress shows the player.** Default: vanilla's crack overlay only (`specs/reworked-mining.md`).
- **Scuttler Golem stations:** waiting on the owner's "sculk-specific named setups"; today's placeholder is a barrel on sculk (`specs/world-tweaks/README.md`, Scuttler Golem).
- **A creeper warning before it's fully startled** (creeper audit idea): smoke at the head and a fizz at 75 % of its meter. Built and taken back out on 2026-11-30, because you ruled "no visible tell below full" on 2026-11-29. Default: your ruling stands.
- **Tipped arrow vs gem arrow of the same effect** (owner: come back to it). Default: the higher level wins, as now.

## Agent work

### Bubba's Reworked Mobs
- **SmartBrainLib pilot on the nest and giant spiders** (`docs/knowledge/mob-ai/README.md`, recommendation b): our own `Spider` subclasses can be `SmartBrainOwner`s without touching vanilla spiders; build it beside their `Phases` mind and keep whichever reads better in traces and action tests (Jar-in-Jar, 518 KB, MPL-2.0; `depends` and the Modrinth list if kept). Boss Piglin and Wither Captain follow only if the pilot wins.
- **Spiders:** a client screenshot of Stormie's wall and ceiling climbing (`specs/spiders/README.md`, Open).
- **Warded spiders that hang where no walk starts** (`specs/mob-behavior.md` rule 10): a vanilla spider resting in its web (`WebSettleGoal` REST) ignores a Totem of Warding's pulse until its rest ends (no memory store, and the flee goal can't plan off the ground; a ward over its web already sends it down), and a nest spider's mind runs with no AI, so a pulse neither scares it nor makes a reeling one drop its victim. Give both a warded cell: a memory store on spiders (a `Spider` mixin, ticked every tick) read by REST; for the nest spider, letting go and climbing back to its nest rather than DANGLING (its thread snaps into a new vanilla spider that targets the player it held, the holder).
- **Undead before release:** hybrid rendering of sleeper bodies and real 16x/32x body art (`specs/undead/README.md`).
- **Ancient Fabricators:** a test world station; check whether the ~45 "DUMMY block entity" warnings after `/ancient_fabricator place` also happen for a naturally generated one (load one in a fresh world and grep the log).
- **Small fixes:** the gravestone edit screen's title still reads "Edit Sign Message"; F3+B shows a web's whole span box instead of its strands.

### Bubba's Totems & Artifacts
- **Totem icon borders** (owner, 2026-11-24: "some of the borders are still borked"): uneven outlines on the precious-material icons at 16x and 32x; compare each with vanilla's and Classic Faithful's Totem of Undying on one sheet (`tools/art-sheet.py`), fix in `tools/totems-textures.py`, `tools/warding-textures.py`, `tools/pixelart.py`. Evolve, don't redesign.

### Bubba's Infused Gems
- **Turtle Master's Slowness** (decided 2026-11-30): follows "stronger applies" like its Resistance part, instead of adding to other Slowness.

### Bubba's Reworked Mining
- **Stronger Efficiency at every level** (owner's rule 7, `specs/reworked-mining.md`): at Efficiency V a diamond or netherite pickaxe is only level with vanilla today (`python3 tools/report.py mining curve`); make each level beat vanilla's for every tier, and check the table.

### Bubba's World Tweaks
- **Lava geysers seen from the air** (decided 2026-11-30, the proposal of 2026-11-23): vents erupt within about 64 blocks sideways and the full height from the player down to the lava sea (section skipping keeps it cheap); bubbles stay on vanilla's ambient range.
- **Amethyst Golem:** shift the whole song as one when tuning (keeps the melody) instead of wrapping each note; brighter front whites need an unshaded highlight layer (Java).

### Bubba's Reworked Beacons
- Player docs: a gem-in-beacon screen screenshot (client test) once the beacon screen is final.

### Test world
- **Backup copies float at y 198** (playtest item 11): the cairn yard and creeper grove copies. Use a small reset datapack left enabled (structure templates would need two 51-wide templates plus the world's `generated/` folder).
- Stations for features that have none (`specs/testworld/README.md`, "No station yet"); a client check that clicks every natural-world sign; a screenshot of a crypt niche with its sleeper.

### Repo
- **Multiplayer:** a client game test that starts a dedicated server with all our mods and joins it; check per-player features with two players (watcher creepers, Fabricator debuffs and the Warden, Keeping and Seeking totems, camp and nest triggers, a drowned or spider holding one player while another hits it, enderman trades); player docs say every mod is needed on client and server. Already checked: no client classes in common code, every static per-mob map only touched from server-side code (read through, 2026-11-29), per-level or per-entity state, server-side loading.
- **Compatibility tests before releases** (`docs/research/prior-art-all-projects-2026-11-16.md`): Reworked Beacons vs Beyond Basic Beacons / Potion Beacons (likely incompatible) and Underground Beacons / Extended Beacon Range; Warding pathing vs Lithium; Infused Gems' enchanting hooks vs Easy Magic; Glider turning vs Do a Barrel Roll; Totem of Keeping vs grave mods.
- **Before the Reworked Mobs release:** the Classic Faithful 32x Jappa credit and links on its Modrinth listing and player docs page (biome creeper skins use its colours).
- **Number-measuring client parts become reports** (camp density, patrol coverage, trader posts, Fabricator light, cairn pace): `specs/quality.md`, Speed.

## Parked by the owner

- **Slime merging** (decent idea, not now): slimes that bump into each other merge.
- **Not now (2026-11-24):** World Tweaks environment ideas (rain puddles, mudslides, sandstorms, mountain wind, avalanches); calming sleepers with a "lull" game event tag; the Grave Talisman as a rare find on sleepers; mob spawner tweaks.
- **Soulguard gem: keep or drop** ("leave it for now", 2026-11-25): no levels, so a perfect set adds nothing over one Soulguard enchantment. Options talked through: drop it, or scale it like Fire Resistance. Healing in Soulfire ruled out (`specs/effect-gems/README.md`).
- **An inventory screen for gems** (2026-11-25; `/gems` covers it for now): beside the 4 armour slots, 12 rows (3 per piece, one per socket) with blank outlines for empty sockets, plus a recessed summary panel of the combined effects.
- **Silence on a weapon** ("quiet kills", deafening players) and **Breeze on a weapon** (revisit after playtesting): `docs/research/effect-gems-strength-proposal.md` Q20/Q21.
- **Totem of Seeking in a beacon:** a new, unique beacon mechanic is welcome when one comes up.
- **More golems:** `docs/research/golem-ideas.md` ("not bad but I'm not convinced on any"; the Drainer "a possibility").
- **Mob Factories as farms:** crypts, war camps, bigger dungeons with spawners (2026-11-16).
- **Camp pieces** ("camps are fine as they are", 2026-11-30): two-chamber rooms, loot themed per camp kind, bridges to outcrops or skull tops, ramps up outcrops, nether fossil bones near skulls, levelling rough high ground (`specs/monster-camps/README.md`, "Big pieces").

## When we move to 26.4

- **Frostbites** as Sleeping Undead, frozen in ice in Ice Caves, and in cold-biome Monster Camps (promised on posters as [Coming in 26.4], `specs/copy-strings.md`).
- **Freezing gem** from 26.4's Freezing potion, brewed; worn, it lets the wearer walk on powder snow without freezing; on a weapon, hits slowly freeze the target (promised on posters).
- **Infinite jukebox:** the Ancient Fabricator office jukebox loops with it.
- **Bogged camp weeds:** 26.4 stops light from breaking mushrooms, so the brown mushroom weeds that can die in daylight on 26.3 stop doing so; nothing to change.

## Audit 2026-11-29

Reports: `docs/research/audit-bugs-2026-11-29.md`, `docs/research/audit-repo-hygiene-2026-11-29.md`, `docs/research/audit-balance-and-performance-2026-11-29.md`. The audit's compiled-only fixes were run on 2026-11-30 and pass every suite. Done since the reports: `recipe-unlocks.py --check` runs in CI (hygiene 9.2); relic shreds and the skull chest: the skull chest is a barrel on the skull's shelf now.

Owner calls:
- **Cartographer relic shreds:** really sold by 40-50 % of apprentice cartographers (about 30 % with Reworked Mobs), not 1 in 5. Keep and fix the page, or add a chance to the trade? (bugs report B9)
- **Relic shreds in camp dungeon chests:** hall, hoard, tower and skull chests hold none; should they, and at what chance?
- **Totem of the Beginning in a beacon** regrows ore by itself (balance report 1).
- **Gems lost** in anvil combines and crafting-grid repairs; the Socketing Gems page says never. Hand them back, or change the page?
- **"You" in player pages** (Totem of Seeking, Monster Camps, Creepers, Mining Curve) against the vault's "the player" rule: rewrite or leave?
- **Store text:** World Tweaks' `MODRINTH.md` needs owner wording for Parasitic, deep-sea fortresses and golems; Extra Recipes' still says stone blasts to Quartz.

Builder jobs:
- Open bugs B1 (cairn trades hand back one item), B2 (Growth beacon covers one side), B5, B6 and the B8 list, including woken strays turning vanilla in powder snow.
- Large Totem of the Beginning beacons mostly don't work (balance report 2).
- Test fingerprint misses the other mod's code on `-Pwith*` runs (hygiene 6.1).
- Trim the core suites (World Tweaks 18, Totems 19, Reworked Mobs 21) to one smoke test per mechanic.
- Tests for the audit's fixes (objectives in hygiene 9.1).
- Test world stations for the newer content (list in hygiene 9.2); `install-to-modrinth.ps1` items (hygiene 6.3).
- `CHANGELOG.md` and `MODRINTH.md` for Infused Gems, Reworked Mobs and Totems & Artifacts before their release.
- Comments that aren't labels (hygiene 1), mostly Reworked Mobs.
