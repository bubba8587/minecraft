# Cinematic structure placement: a starting point (unreviewed idea)

Written 2026-12-08 at the owner's request as a scaffold for a future agent. **Not current rules and not a design yet.** Nothing here is built. Before building anything, check every vanilla class and method named below against `build/mcsrc/26.3/` (they are from memory), turn the parts you keep into a spec, and delete or trim this file.

The owner's question: how do we get structures placed "cinematically", the way level designers in real games place landmarks, instead of wherever the noise happens to put them?

## The problem in one paragraph

Vanilla picks a structure's chunk from a spacing grid (`RandomSpreadStructurePlacement`: spacing, separation, salt) and then drops the structure at that chunk with almost no thought about what the player sees on the way there. The result reads as random: a camp at the bottom of a ravine nobody looks into, a ruin half hidden behind a hill, three things bunched in one valley. Game designers do the opposite. They pick a spot because of how it will be **seen and approached**. The goal is to keep vanilla's grid for *where roughly* (cheap, seeded, compatible) and add a **local scoring step** for *exactly where inside that area*, scored on what a player sees.

## Patterns from real game design

Each line is the pattern, the game it's known from, and what it would mean in Minecraft terms.

| Pattern | Where it's from | Minecraft meaning |
|---|---|---|
| **Weenie / landmark pull**: a tall, readable thing visible from far away that you want to walk to | Disneyland (Walt Disney's "weenie"), Breath of the Wild towers, Elden Ring's Erdtree | Put the tall part of a structure on high ground with open sky behind it, so it breaks the skyline |
| **Silhouette on the skyline** | Shadow of the Colossus, BotW shrines (orange glow) | Score how much of the structure sticks above the terrain behind it from typical viewing points |
| **Triangle rule**: big terrain shapes block the view so that things appear one at a time as you crest them | BotW (Nintendo's GDC 2017 talk on level design) | Prefer spots just behind a ridge or rise from the likely approach: hidden, then revealed |
| **Reveal / establishing shot**: you come over a lip and the whole thing is laid out below | Elden Ring's Limgrave first view, Skyrim's Bleak Falls Barrow | A vantage point 30 to 120 blocks away, higher than the site, with a clear sightline (our look-through already does this) |
| **Framing**: the view goes through a gap: an arch, trees, two cliffs | Film composition; Journey | Score sightlines that pass between two high things; or build the frame (our look-through arches) |
| **Prospect and refuge**: people like spots where they can see out without being exposed (cliff edges, overhangs, tree lines) | Jay Appleton's landscape theory, used in many level design talks | Camps on ledges and valley sides, not valley floors; the player's vantage gets cover |
| **Leading lines**: rivers, roads, ridgelines and walls point the eye at the goal | Painting and photography; Ghost of Tsushima wind | Prefer sites where a river, ravine or ridge runs toward them; or lay a short path or broken wall that leads in |
| **Breadcrumbs**: small things leading to a big thing | Zelda Korok seeds, Dark Souls item glints | Small satellites (a cart, a campfire, a gravestone) on the approach, getting denser near the site |
| **Pinch point / gate**: the approach narrows before the payoff | Almost every dungeon; Half-Life | Prefer sites reached through a pass, a bridge, a cave mouth |
| **Negative space**: empty land between landmarks so each one stands alone | Open-world density rules (Ubisoft's "one thing per view" critique is the counter-example) | A "one landmark per view" spacing rule: no two big structures visible from the same vantage |
| **Height = importance** | Castles, temples, BotW shrines on peaks | Rank: bosses and rare structures on summits or prominent ridges, small sites low |
| **Approach direction**: the "front" faces where the player arrives from | Theme park and level design alike | Rotate the structure so its entrance faces the most open, most likely approach (downhill, along a river, toward the nearest village) |

## What we already have to build on

- **Bubba's Wander, `Plans.java`** (`mods/bubbas_wanderings/.../structure/Plans.java`, `specs/wanderings/structures.md`) already does a small version of this:
  - `summit`: finds a dry local high point;
  - `sightline`: checks that a line stays above ground over open biomes, on noise heights before features;
  - `look` / `fromPeak`: place a frame and a target 100 to 120 blocks apart with a clear sightline.
  - The `Plans.Terrain` interface (first free height over the top, over solid ground, whether a biome suits a sightline) is the obvious seed for a shared terrain-reading layer.
- **`Landmarks.java`**: spacing between Wander structures and small sites, ranked by kind. That is a "negative space" rule already, just in one mod.
- **Camps** (`CampStructure.findGenerationPoint`) sample `WORLD_SURFACE_WG` and `OCEAN_FLOOR_WG` heights at a few points to pick flat ground. They score for buildability, not for view.
- **`tools/probe.py`**: screenshots of the owner's real world at a seed and position, with structures listed. This is how you check "does it look good" on real terrain instead of a flat test field.
- **The `look` skill and client test parts**: a screenshot from a chosen eye position, which is exactly the check a cinematic rule needs ("seen from 80 blocks downhill, does it break the skyline?").

## How it could work (a sketch, not a decision)

1. **Keep vanilla's grid for the coarse pick.** `RandomSpreadStructurePlacement` still picks the region, so frequency, seeds and `/locate` keep working.
2. **Score candidates inside the region.** In `findGenerationPoint`, try N candidate spots (say 16 to 32) within the start chunk's neighbourhood. Read heights with `ChunkGenerator.getFirstOccupiedHeight` / `getBaseColumn` (noise only: no trees, no features yet) and biomes with the generator's `BiomeSource` and `RandomState.sampler()`.
3. **Score each candidate** on a few cheap, numeric metrics, each written in the spec with a vanilla-relative number:
   - *prominence*: height above the lowest point within R blocks (a summit metric; `Plans.summit` is close);
   - *skyline*: from K vantage points on a ring 40 to 120 blocks out, how much of the structure's top would show above the terrain behind it (one sightline per vantage, like `Plans.sightline`);
   - *reveal*: is there a vantage that is hidden from the site until within D blocks (the triangle rule), measured as the distance where the line first clears;
   - *buildability*: slope under the footprint (what camps already do);
   - *approach*: which side is most open and lowest, which sets the structure's rotation.
4. **Pick the best, or refuse.** If no candidate clears a minimum score, place nothing in that region (vanilla does this for biome checks already). Refusing is what makes the ones that do generate feel picked.
5. **Cross-structure spacing as negative space.** Grow `Landmarks` into a shared "one big thing per view" rule across all our mods (B22 oneModSet says assume every mod is installed).

### Cost

`findGenerationPoint` runs on worldgen threads for every candidate chunk, so it has to stay cheap. Rules of thumb to measure, not trust:
- each `getBaseColumn` / height read is a noise evaluation: budget a few hundred per region, not thousands;
- sample sightlines every 4 to 8 blocks, not every block;
- quit early once a candidate can't beat the current best.

Measure with a worldgen timing report before and after, and record it in `specs/quality.md` "Speed".

### Things vanilla already gives you (check in 26.3 source)

- `terrain_adaptation` on a structure (`TerrainAdjustment`: `none`, `bury`, `beard_thin`, `beard_box`, `encapsulate`) blends ground around a structure. All our structures use `none` today; `beard_thin` might help sites look settled into a hill instead of plonked on it.
- Jigsaw structures: `start_height`, `project_start_to_heightmap`, `max_distance_from_center`.
- Placement: `exclusion_zone` (keep away from another structure set), `frequency_reduction_method`, `locate_offset`; `ConcentricRingsStructurePlacement` (strongholds) for "a fixed number at set distances".

## How to know it worked

- **Numbers next to vanilla's** (`docs/process/tuning.md`): a report that, for M seeds, places the structure the old way and the new way and prints mean prominence, skyline-visible fraction and reveal distance. Vanilla structures (a pillager outpost, a ruined portal) are the baseline row.
- **Screenshots from the approach**: a client part or `probe.py` run that stands at the best-scoring vantage and at a random one, so the owner sees the difference on one contact sheet.
- Rarity and feel stay the owner's to play (CLAUDE.md "Some things are the owner's to play").

## Good first targets

1. **Boss Piglin's Nether outposts and Wither Captain camps**: a boss should be on high ground with a reveal. Highest payoff, and the bosses are the "weenie" of their area.
2. **Flagpole Wander sites**: already on summits; add the skyline score so the pole actually breaks the sky.
3. **Graveyards / crypt yards**: prospect-refuge (valley sides, not valley floors), with gravestones as breadcrumbs.
4. A shared `Terrain` reader and scorer in one mod that the others depend on (Reworked Mobs sits under most of them already).

## Open questions (each with the default a builder would ship)

- **Shared code home:** which mod owns the scorer? Default: Reworked Mobs, since most structure mods already depend on it.
- **Refuse or fall back?** If no spot scores well, skip the region or place at the best bad spot? Default: skip, and tune spacing so rarity stays about where it is now (check with the report).
- **Build helpers (paths, frames, breadcrumbs) or only choose spots?** Default: choose spots first; add satellites per structure later, each in its own spec.
- **Nether and End:** there's no sky to break in the Nether. Default: use lava lakes and cavern openness for the reveal instead of the skyline, and leave the End alone.

## Prior art to look at before coding (`python3 tools/prior-art.py`)

- Structure mods that already do terrain-aware placement (Lithostitched, which the owner runs, and Tectonic for terrain shape) may have placement modifiers to reuse.
- Talks: "Breaking Conventions with The Legend of Zelda: Breath of the Wild" (GDC 2017, the triangle rule and gravity of landmarks); level design writing on prospect-refuge and weenies.
