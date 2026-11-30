<!-- dte:A3 -->
# Backlog

**Open items only, kept terse**, one line each with a link to the spec that holds the detail. When an item lands, delete its line (git keeps history). What may go here: `docs/process/deciding.md` ("What goes in BACKLOG.md"). Never "owner to playtest" or builder's choices: everything gets playtested, and the specs say how things work. What is built: `specs/STATUS.md`. Open flaky tests: `specs/quality.md`, "Flaky tests".

## Needs the owner

Each with the default that stands until the owner says otherwise.

- **North Wind refuses clicks while gliding, out of water** (owner playtest, 2026-11-25; not reproduced): waiting on the owner's `latest.log` from the next time it happens; `[north-wind-debug]` lines show each click (`specs/totems-artifacts/README.md`, Totem of the North Wind). Remove the diagnostics once fixed.
- **Ratify or rewrite the goal drafts A1-A4** (`python3 tools/dte.py unratified`). Default: they stand as drafted.
- **Bury-break system:** how buried loot comes out. Default: a shovel digs it out loudly; by hand it's slow, like packed dirt (`specs/undead/README.md`, Loot on display).
- **Reworked Mining, how mining progress shows the player.** Default: vanilla's crack overlay only (`specs/reworked-mining.md`).
- **Gunpowder now that random creeper spawns are off** (creeper audit idea). Default: watcher and pillar creepers drop it as vanilla creepers do, and that's the only source (`specs/creepers/README.md`).
- **Extra Recipes: a deepslate recipe.** Default: none (deepslate is plentiful below y 0). Candidates noted: lapis, crying obsidian, gilded blackstone, end stone/netherrack. Quartz stays non-renewable without barters (any shard recipe change keeps 2+ shards per quartz).
- **Scuttler Golem stations:** waiting on the owner's "sculk-specific named setups"; today's placeholder is a barrel on sculk (`specs/world-tweaks/README.md`, Scuttler Golem).
- **Tipped arrow vs gem arrow of the same effect** (owner: come back to it). Default: the higher level wins, as now.

## Agent work

### Bubba's Reworked Mobs
- **Every mob mind onto `Phases`** (owner, 2026-11-30: all of them now): camps, drowned, bogged, spiders, creepers, endermen, golems; the list and progress are in `specs/mob-behavior.md`.
- **SmartBrainLib pilot on the nest and giant spiders** (`docs/knowledge/mob-ai/README.md`, recommendation b): our own `Spider` subclasses can be `SmartBrainOwner`s without touching vanilla spiders; build it beside their `Phases` mind and keep whichever reads better in traces and action tests (Jar-in-Jar, 518 KB, MPL-2.0; `depends` and the Modrinth list if kept). Boss Piglin and Wither Captain follow only if the pilot wins.
- **Boss Piglin probably ignores the Totem of Warding** (mob-ai survey): his brain registers `AVOID_TARGET` but is never ticked or read, and `TotemOfWardingItem.scare` (line ~87) writes the flee there. Prove it with a game test (`-PwithMobs` in Totems), then make warding work through whatever his mind reads; check every other mob warding scares the same way.
- **Creeper audit bugs** (2026-11-24, `specs/creepers/README.md`): (1) sneaking or shooting from 7+ blocks kills every creeper safely (the hit that starts the hiss doesn't count as "hit during the hiss"); (2) the hiss target can switch mid-hiss to an animal or mob; (4) a walking jump or Speed I counts as "fast" (cutoff 0.24); (5) a projectile hit counts twice; (6) blasts chain-startle other creepers; (7) spawner creepers with custom data come out reworked; (8) charged creepers path 32 blocks, not 16; (9) a switched-off Fabricator creeper wakes up hissing; tests fill the meter directly instead of hitting. Plus: keep vanilla's fear of cats (B17); a visible tell at about 75 % of the meter (`specs/mob-behavior.md` rule 6).
- **Pillar creepers** (decided 2026-11-30): dig on the far side of the pillar from the player, 2+ blocks out; caught mid-build, freeze for up to 3 s, then drop the block and back off; one pillar per 5 minutes stays; the carried block tilting with the head stays.
- **Giant spider pathing is erratic** (owner playtest, 2026-11-23): rapid turning on the spot, worst at a low web between a short and a tall tree. `GiantSpider.standingSpotIn` hand-rolls spots inside a vanilla stroll goal: use `LandRandomPos` with a home; measure turning per block moved before and after (giant ~50-290 degrees/block, vanilla spider ~54). Giants rest in their web by day, like vanilla spiders turning neutral in daylight. A prowling giant leaving its cocoon unguarded stays (it's the scarier spider).
- **Spider milestone tests** for the written objectives (`specs/spiders/README.md`, Open): giants only in old-growth taiga, spin cap, fire burns webs, grip break drops the animal, webs tear with age; a Stormie's wall/ceiling screenshot.
- **Undead before release:** hybrid rendering of sleeper bodies and real 16x/32x body art (`specs/undead/README.md`).
- **Camp pieces** (owner, `specs/monster-camps/README.md` "Big pieces"): two-chamber rooms, loot themed per camp kind, bridges to outcrops or skull tops, ramps up rock outcrops, nether fossil templates near skulls; level rough high ground (cut and fill or `terrain_adaptation`) instead of skipping slopes over 6 blocks; towers bunching on one side; check ramps and towers on rough ground; screenshots of 6+ seeds per kind; the `camps` client part's `camp-room` and ribcage cameras point at old spots.
- **Natural forest camps** sit among uncleared trees (leaves crowd the towers): clear trees in the footprint.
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
- **Multiplayer:** a client game test that starts a dedicated server with all our mods and joins it; check per-player features with two players (watcher creepers, Fabricator debuffs and the Warden, Keeping and Seeking totems, camp and nest triggers, a drowned or spider holding one player while another hits it, enderman trades); confirm every static per-mob map is touched only on the server thread; player docs say every mod is needed on client and server. Already checked: no client classes in common code, per-level or per-entity state, server-side loading.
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

## When we move to 26.4

- **Frostbites** as Sleeping Undead, frozen in ice in Ice Caves, and in cold-biome Monster Camps (promised on posters as [Coming in 26.4], `specs/copy-strings.md`).
- **Freezing gem** from 26.4's Freezing potion, brewed; worn, it lets the wearer walk on powder snow without freezing; on a weapon, hits slowly freeze the target (promised on posters).
- **Infinite jukebox:** the Ancient Fabricator office jukebox loops with it.
- **Bogged camp weeds:** 26.4 stops light from breaking mushrooms, so the brown mushroom weeds that can die in daylight on 26.3 stop doing so; nothing to change.
