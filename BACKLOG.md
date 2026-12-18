<!-- dte:A3 -->
# Backlog

**Open items only, kept terse**, one line each with a link to the spec that holds the detail. When an item lands, delete its line (git keeps history). What may go here: `docs/process/deciding.md` ("What goes in BACKLOG.md"). Never "owner to playtest" or builder's choices: everything gets playtested, and the specs say how things work. What is built: `specs/STATUS.md`. Open flaky tests: `specs/quality.md`, "Flaky tests".

## Needs the owner

Each with the default that stands until the owner says otherwise.

- **Ratify or rewrite the goal drafts A1-A4** (`python3 tools/dte.py unratified`). Default: they stand as drafted.
- **Bury-break system:** how buried loot comes out. Default: a shovel digs it out loudly; by hand it's slow, like packed dirt (`specs/undead/README.md`, Loot on display).
- **Reworked Mining, how mining progress shows the player.** Default: vanilla's crack overlay only (`specs/reworked-mining.md`).
- **A creeper warning before it's fully startled** (creeper audit idea): smoke at the head and a fizz at 75% of its meter. Built and taken back out on 2026-11-30 because the owner ruled "no visible tell below full" on 2026-11-29. Default: the owner's ruling stands.
- **Tipped arrow vs gem arrow of the same effect** (owner: come back to it). Default: the higher level wins, as now.
- **Runes on relic map shreds** (owner: "needs thought", 2026-12-06): whether each shred shows part of its vault's rune code. Options: each piece shows its own fixed rune; a shred's tooltip lists the runes revealed so far; or only the finished map shows them. Default: only the finished map shows the code, as now (`specs/totems-artifacts/relics.md`, The rune panel).

## Agent work

### Bubba's Reworked Mobs
- **Spiders:** a client screenshot of Stormie's wall and ceiling climbing (`specs/spiders/README.md`, Open).
- **Undead before release:** hybrid rendering of sleeper bodies and real 16x/32x body art (`specs/undead/README.md`).
- **Ancient Fabricators:** a test world station.

### Bubba's Reworked Beacons
- Player docs: a gem-in-beacon screen screenshot (client test) once the beacon screen is final.

### Bubba's World Tweaks

### Bubba's Wanderings

### Test world
- **Rope course station:** build a swing course in the test world. Owner's measured spacing (2026-12-04): a sprint-jump onto a 3-block rope carries to another 3-block rope with 11 blocks between them, so space the hooks from that and include one gap at that limit; also a long rope to climb and slide, a wall to swing into, a rope through water, and a hook over a drop for an Elytra leap.
- **Backup copies float at y 198** (playtest item 11): the cairn yard and creeper grove copies. Use a small reset datapack left enabled (structure templates would need two 51-wide templates plus the world's `generated/` folder).
- Stations for features that have none (`specs/testworld/README.md`, "No station yet", and newer content in `docs/research/audit-repo-hygiene-2026-11-29.md` 9.2); a client check that clicks every natural-world sign; a screenshot of a crypt niche with its sleeper.

### Repo
- **Multiplayer:** the plan is `specs/quality/multiplayer.md`. Next: a `<Mod>MultiplayerGameTest` milestone suite per mod for its S lines (two or three connected test players); then the owner's real two-client session for the C lines. Player docs say every mod is needed on client and server.
- **Visual/client compatibility tests before releases** (`specs/compat.md`): server-side matrix checked (2026-12-03: Lithium, FerriteCore, Terralith, Tectonic, Towns & Towers, Explorify, Easy Magic, Do a Barrel Roll, Universal Graves, Underground Beacons, Extended Beacon Range, Beyond Basic Beacons); client rendering mods (Sodium, Iris, ImmediatelyFast, Entity Culling, Distant Horizons) and recipe viewers (JEI/REI) still to check in a client run.
- **Is the Nether flat enough for outposts?** (owner question, 2026-12-04; `specs/monster-camps/nether-outposts.md`): outposts only try Nether Wastes and Crimson Forest, and a site is refused unless every column out to radius + 4 has a floor within 5 blocks with 5 air above, the floor spread is at most 5 (`MAX_SLOPE`), and it sits 10 above the lava sea; the last count was 5 outposts within 2000 blocks of 5 points on seed 20261116. To do: a report (`tools/report.py`) over several seeds giving outposts per 1000x1000 blocks next to vanilla's bastions and fortresses, and which rule refuses most candidates (slope, headroom, lava height, biome); then decide between loosening the rules, more levelling (terrain adaptation), a smaller footprint, or closer spacing.
- **Structures that feel placed on purpose** (owner idea, 2026-12-08; view-scoring rejected): structures that adapt to their spot (slope and high-ground pieces, `beard_thin`), anchor to biomes and vanilla places, announce themselves (tall banners, night light) and come in story groups. Starting point: `docs/research/cinematic-placement.md`.
- **Glow under shader packs** (owner idea, 2026-12-04; `specs/compat.md` Iris row; owner's pack: Complementary Unbound): packs ignore the full-bright lightmap (Complementary caps entity block light at 0.9), so the Glimmer (no glow layer; `GlimmerRenderer.getBlockLightLevel` only) shows unlit, and the Amethyst Golem's highlight (`entityTranslucentEmissive`) may too; the Stoker, Tether and Scuttler Golems draw a vanilla eyes-type glow layer, which packs draw as glowing with no setting. Read from Complementary's source (`gbuffers_entities`, `customEmission.glsl`): an emissive map (labPBR `_s` alpha) is ignored at its defaults (`IPBR_EMISSIVE_MODE` 1) and only read once the player switches that setting to labPBR, so the map is the less compatible route. Plan: a glow-mask layer per Glimmer light stage on the eyes render type, drawn only while a shader pack is in use (look without shaders unchanged), then the same audit for the Amethyst Golem, Will-o'-Wisps, Soulfire mobs and lit Chisel runes (`eyes`); optionally `_s` maps as well. Owner idea (2026-12-07): carved runes as depth in normal maps under packs; the runes are an overlay drawn with the font texture (`crumbling`, a pack's damagedblock pass), not part of the block's sprite, so a normal map would ride on our own rune texture and only show if the pack reads normals in that pass: check in the same session. Needs the owner's eye under the pack: no shader pack runs in the client tests.
- **A "failed" sound when Soulfire negates a Totem of Undying** (owner idea, 2026-12-04; `specs/soulfire.md` Totems): when a held Totem of Undying is skipped because the death was Soulfire (`mixin/TotemBypassMixin`, including Soulfire Lava), the totem is not used up and nothing triggers, but a sound says it failed. Default: a vanilla sound at the victim (a low-pitched totem use or a soul escape), only when a totem was actually held; the same for a Totem of Keeping that doesn't keep.
- **Rebuild the grandfathered upscaled 32x textures** (specs/textures.md "No scripted upscales"): from Faithful 32x or drawn at 32x, then take each script off `UPSCALE_GRANDFATHERED` in `tools/texcheck.py`: relics, talismans, statues and totem fallback icons (Totems and Artifacts). Off limits for now (owner, 2026-12-03): don't redesign Totems & Artifacts art until the owner says so; bug fixes are fine.
- **Before each release with Faithful-derived 32x art:** the Faithful 32x credit and links (Faithful License, https://faithfulpack.net) on the Modrinth listing (`MODRINTH.md`) and player docs page of Extra Recipes, Reworked Mining, Reworked Mobs, Totems & Artifacts, Wanderings and World Tweaks, and on the Bubba's Mods 32x release; the per-texture list is `resourcepacks/bubbas_32x/CREDITS.md`.

- Field guide, the Beginning's fragments on earlier pages (specs/field-guide.md "The Beginning"): a weathered gate on Wander, the ring in miniature on Totems, a rune face "×14" on Relic Vaults, small dark gate frames on the Nether and End pages; register each link as both halves exist (ring_plinths, undying_plinth, gate_runes, apparition_gems, weathered_gates, heart_offering, grand_pedestal_plinth).
- Field guide p.3: the engraved sanctuary reads as a flat plan; redo it as a true bird's-eye engraving where "one door open" shows.
- The Beginning: runes on the sanctuary's gates look dark in the client screenshot, though the spec says every rune glows inside the Beginning; check RuneRenderer's always-lit path there.

## Parked by the owner

- **Not now (2026-11-24):** World Tweaks environment ideas (rain puddles, mudslides, sandstorms, mountain wind, avalanches); calming sleepers with a "lull" game event tag; the Grave Talisman as a rare find on sleepers; mob spawner tweaks.
- **An inventory screen for gems** (2026-11-25; `/gems` covers it for now): beside the 4 armor slots, 12 rows (3 per piece, one per socket) with blank outlines for empty sockets, plus a recessed summary panel of the combined effects.
- **Silence on a weapon** ("quiet kills", deafening players) and **Breeze on a weapon** (revisit after playtesting): `docs/research/effect-gems-strength-proposal.md` Q20/Q21.
- **Totem of Seeking in a beacon:** a new, unique beacon mechanic is welcome when one comes up.
- **The Gust** (2026-12-04, "write down for later": hard to balance): a wind-spirit idea for World Tweaks.
- **Infused Gems base gems** (2026-12-17, "don't worry about them now"; `specs/effect-gems/design.md` "One item, Base Power levels"): quartz is plentiful from day one (Extra Recipes blasts andesite, diorite and granite into Quartz Shards), so it isn't a "first Nether trip" II; prismarine shards are farmable by the thousand from guardians, so they aren't harder than diamond (V). Owner floated emerald and Wanderite; echo shard is out (never renewable, while Wither Captains make nether stars renewable, so it can't sit below VI). Candidate ladder: amethyst, emerald, ender pearl, diamond, Wanderite, nether star.
- **More golems:** `docs/research/golem-ideas.md` ("not bad but I'm not convinced on any"; the Drainer "a possibility").
- **Mob Factories as farms:** crypts, war camps, bigger dungeons with spawners (2026-11-16).
- **Camp pieces** ("camps are fine as they are", 2026-11-30): two-chamber rooms, loot themed per camp kind, bridges to outcrops or skull tops, ramps up outcrops, nether fossil bones near skulls, leveling rough high ground (`specs/monster-camps/README.md`, "Big pieces").
