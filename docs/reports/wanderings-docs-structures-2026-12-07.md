# Wanderings: wishing well, flagpole, look-through (docs to merge, 2026-12-07)

Builder report for the orchestrator to merge into `specs/wanderings/README.md`, `specs/quality.md` and the player docs, then delete. Governing leaves: the Wanderings puzzle-site leaves already in the spec; B22 oneModSet for the resting dead.

## How each kind works

All three are worldgen **structures** (`structure/`), not `SitePlacer` sites: each piece records an ordinary `Site` into its chunk's `Sites` attachment when it is built, so solving, paying once and the "Seen It All" event (`solved_<kind>`) all go through `Sites.solve`. One piece type, `bubbas_wanderings:site_piece` (`SitePiece`, part WELL, FLAGPOLE, ARCH, SMALL_ARCH or PUMPKIN), builds every piece, clipped to the chunk being generated and deterministic per block, so a piece that spans chunks comes out the same. Step `surface_structures`, terrain adaptation none. Blocks follow the biome: stone mix (stone, cobblestone, mossy cobblestone, andesite), sandstone in deserts and on beaches, red sandstone in badlands; well wood is oak, spruce (taiga, snowy plains), birch (birch forest) or dark oak (dark forest).

### Wishing well (`WishingWellStructure`, `WishingWells`)

- Footprint: a rounded 4x4 ring of mossy cobblestone, cobblestone and stone around a 2x2 shaft, some rim blocks doubled or capped with a slab. Needs all 16 columns dry and within 1 block of each other, above sea level, in `#bubbas_wanderings:has_wishing_well` (plains, meadow, forests, taigas, snowy plains and taiga, savannas, cherry grove, windswept forest; no deserts, so vanilla's desert well keeps that biome).
- Shaft `WELL_DEPTH` 10 deep, lined, gravel and mossy floor, water only in the bottom `WELL_WATER_DEPTH` 2 layers; dry above.
- Frame on `WELL_FRAME_CHANCE` 0.7 of wells: two fence posts and a log beam 3 above the rim.
- Solving: any item in `#bubbas_wanderings:wishing_well_offerings` (gold nugget) touching the well's water. Detected by a mixin on `WaterFluid.entityInside` (vanilla's own "entity is in this fluid block" call), then the site's water box (`Site.wellWater`). One item is taken; splash particles and a bubble column rise up the shaft; the Wanderite is thrown out of the mouth sideways (`WELL_SPIT_SIDEWAYS` 0.18, `WELL_SPIT_UP` 0.42) over the rim with the site chime; the rest of the stack comes back with it. Other items do nothing. Retryable; pays once; after that nuggets stay in the water.

### Flagpole (`FlagpoleStructure`)

- Placement: the start chunk's highest ground (step-2 grid then refined) must be at or above `FLAGPOLE_MIN_Y` 100, have no water on it, and be the highest point within `FLAGPOLE_SUMMIT_RADIUS` 24 (rings sampled every 2 blocks). Biomes `#minecraft:is_overworld`; the height rule does the choosing.
- A pole of 3 to 5 (`FLAGPOLE_MIN_HEIGHT`/`MAX_HEIGHT`) cobblestone and mossy cobblestone walls, a few foot stones, a lantern on the ground 2 blocks off (on the side away from the view, when there is one).
- Solving: any block in `#bubbas_wanderings:flagpole_lights` (`#minecraft:lanterns`: lantern, soul lantern, copper lanterns) on top of the pole, through the same `Site.solvedIn` path as the other placing sites. Pays on top of the pole.
- Resting dead on `FLAGPOLE_RESTING_DEAD_CHANCE` 0.75: a Reworked Mobs skeleton sleeper lying 2 blocks aside, sometimes in a leather cap and boots, via a small new public hook `Crypts.placeRestingSleeper` in Reworked Mobs' `api` package.
- `FLAGPOLE_VIEW_CHANCE` 0.5 of flagpoles also carry a look-through from the peak (below).

### Look-through (`LookThroughStructure`, `Plans`, `Lookouts`)

- Two pieces of one structure: an arch and a carved pumpkin `LOOK_MIN_DISTANCE` 100 to `LOOK_MAX_DISTANCE` 160 blocks apart, the pumpkin facing the arch.
- Planning (`Plans.look`, from noise heights before anything is built; `LOOK_TRIES` 12 random headings, big arch first then small): arch on dry ground above sea level in `#bubbas_wanderings:has_look_through` (open land, beaches, stony shores, windswept hills, snowy slopes, rivers, oceans for the far end); legs within `ARCH_GROUND_STEP` 2 of each other; the line from the opening to the pumpkin sampled every `LOOK_LINE_STEP` 4 blocks must clear the terrain by `LOOK_LINE_CLEARANCE` 1 and cross only open biomes (no forest trees in the way), with a slope no steeper than `LOOK_MAX_SLOPE` 0.6.
- Sea arch: when the far end is water the pumpkin stands on a tiny islet of stone (or sandstone) columns built up from the sea floor.
- From the peak (`Plans.fromPeak`): a small arch `PEAK_FRAME_MIN_OUT` 3 to `PEAK_FRAME_MAX_OUT` 6 blocks out from the flagpole summit, pumpkin 100 to `PEAK_LOOK_MAX_DISTANCE` 120 away and at least `PEAK_LOOK_MIN_DROP` 15 lower.
- Arches: big (opening 3 wide, 3 tall, rounded with upside-down stairs; `ARCH_BIG_CHANCE` 0.65) or small (1 wide, 2 tall, upside-down stair shoulders); slabs on the crown, stairs at the feet, filled down to the ground.
- Solving (`Lookouts`, from the once-a-second location check in `ServerPlayer.doTick`): the player is scoping a Spyglass (`Player.isScoping`), eye within `LOOK_REACH` 7 of the opening, looking within `LOOK_ANGLE` 2 degrees of the pumpkin, the eye-to-pumpkin line passing within `LOOK_OPENING_RADIUS` 1.5 of the opening's centre, the pumpkin's chunk loaded, and a block raycast that misses or ends at the pumpkin. Pays once, out of the opening. The pumpkin itself isn't checked: its spot counts even if it's gone.

## Numbers next to vanilla

`python3 tools/report.py bubbas_wanderings structures`:

| Set | Spacing / separation (chunks) | Tried once per | Blocks apart | x a surface site |
|---|---|---|---|---|
| Wishing wells | 12 / 4 | 144 chunks | 192 | 5.8 |
| Flagpoles | 10 / 3 | 100 chunks | 160 | 4.0 |
| Look-throughs | 14 / 5 | 196 chunks | 224 | 7.8 |
| Surface site (ours, per-chunk roll) | | 25 chunks | 80 | 1 |
| Vanilla village | 34 / 8 | 1156 chunks | 544 | 46 |
| Vanilla desert well (feature, 1/1000 desert chunks) | | 1000 chunks | 506 | 40 |

Each try then has to pass its ground rules, so realized counts are lower (survey below).

SURVEY_PLACEHOLDER

Heights: vanilla sea level is 63; plains and forests sit at about 64 to 80, hills to about 100 to 130, windswept hills and peaks 120 to 250. `FLAGPOLE_MIN_Y` 100 keeps flagpoles off ordinary rolling land and on hills and mountains.

Render distance and the 160-block reach: vanilla's default render distance is 12 chunks, about 190 blocks, so every pumpkin (100 to 160 away) is drawn. At 10 chunks (160 blocks) the farthest ones sit on the edge; below that they aren't loaded or drawn, and since the check needs the pumpkin's chunk loaded on the server (simulation distance follows view distance on a single-player world) those can't be solved until the player turns render distance up. The client test takes the Spyglass shot at 11 chunks.

## Choices (owner-visible)

- Wishing wells skip deserts (vanilla's desert well lives there) and never sit on water.
- 7 in 10 wells keep a wooden frame; the wood follows the biome.
- Any lantern solves a flagpole (the `#minecraft:lanterns` tag); the Wanderite appears on top of the pole.
- Flagpoles need height 100+ and the highest point within 24 blocks; half have a look-through from the peak.
- 3 in 4 flagpoles have a resting dead nearby; Reworked Mobs stays a `suggests` with a cheap `isModLoaded` guard (see B22 note below).
- Look-through arches are 65% big (3x3 opening), 35% small (1x2); the sightline must not cross forest biomes.
- A look-through counts the pumpkin's spot, not the pumpkin, so breaking or taking the pumpkin never makes it unsolvable (no fail state).

## Not vanilla, and why

- **Well detection by a `WaterFluid.entityInside` mixin:** vanilla has no "item entered water" event; `entityInside` is vanilla's own per-block fluid contact call, so the check costs nothing when no item is in water and needs no scan or timer.
- **Look check on the location trigger:** vanilla's once-a-second `ServerPlayer` location check (already hooked for other sites) is the only per-player periodic hook; a scoping check per tick would be 20x the cost for no gain.
- **Raycast with `ClipContext`:** vanilla's own block clip, used as is.
- **Start chunk at the sightline's midpoint:** `ChunkGenerator.createReferences` only links a structure start to chunks within 8 of it, so a 160-block structure must start in the middle; the peak variant caps at 120 blocks with the summit in the start chunk for the same reason.
- **Spacing in the structure_set JSON, not `WanderingsTuning`:** vanilla's structure placement reads it from data; the numbers are mirrored in the report.
- **Hand-written ground checks in `Plans`:** vanilla structures that care about ground (desert well, villages via jigsaw) sample `getBaseHeight` the same way; there is no vanilla "line of sight over terrain" check.

## Test objectives

- Core (`BubbasWanderingsCoreGameTest`): `wishingWellPaysOnce` (a stick pays nothing; 3 nuggets pay 1 and 2 come back; another nugget pays nothing more), `flagpolePaysOnce` (torch nothing, lantern pays, soul lantern nothing more), `lookThroughPaysOnce` (no spyglass, 10 degrees off, standing past the arch, dirt in the line: nothing; then pays once).
- Milestone (`StructuresMilestoneGameTest`): `lookThroughPlaced` (`/place structure` far out: distance in range, pumpkin present, opening clear, clear clip, pumpkin faces the arch), `wishingWellBuilt` (shaft dry above, water exactly 2 deep, rim, a dropped nugget pays), `flagpoleBuilt` (refused in the flat test world; the piece on a platform: walls, lantern, site; an islet pumpkin over water).
- Unit (`PlansTest`): summit found on a cone, none below min Y, none with higher ground near, none under water; a look-through on flat land, none across a ridge, a sea islet on a coast, a peak view down a mountain.

## Spec moves

- Out of "Kinds still to build": **Wishing well** and **Look-through** (both built, with the peak and sea-arch variants). The flagpole was not in that list; add it to the kinds table.
- Kinds table rows (spec and `player-docs/Projects/Bubba's Wanderings/Puzzle Sites.md`): Wishing Well (toss a gold nugget into the water), Flagpole (put a lantern on top), Look-Through (look at the pumpkin through the arch with a Spyglass), each linking its new page.
- Player docs: new pages `Wishing Well.md`, `Flagpole.md`, `Look-Through.md` in `player-docs/Projects/Bubba's Wanderings/`.
- `specs/quality.md` client parts, Wanderings: `structures` (each structure's pieces on sky islands, the Spyglass view through an arch; about 2 min) and `structuresnatural` (the three structures where generation put them at seed 20261207, the Spyglass view from a natural arch, and realized counts; about 3 min).
- "Seen It All": criteria `wishing_well`, `flagpole`, `look_through` added to `mods/bubbas_wanderings/advancements.json`.
