# Wanderings: wishing well, flagpole, look-through (docs to merge, 2026-12-07)

Builder report for the orchestrator to merge into `specs/wanderings/README.md`, `specs/quality.md` and the player docs, then delete. The governing leaves are the Wanderings puzzle-site leaves already in the spec, plus B22 oneModSet for the resting dead.

## How each kind works

All three are worldgen **structures** (`structure/`), not `SitePlacer` sites. When a piece is built, it records an ordinary `Site` in its chunk's `Sites` attachment, so solving, paying once and the "Seen It All" event (`solved_<kind>`) all go through `Sites.solve`. Every piece is built by one piece type, `bubbas_wanderings:site_piece` (`SitePiece`, with part WELL, FLAGPOLE, ARCH, SMALL_ARCH or PUMPKIN). Pieces are clipped to the chunk being generated. Every random choice is a hash of the piece's seed and the block, so a piece that spans chunks comes out the same in each.

- Step `surface_structures`, terrain adaptation none.
- Stone follows the biome: a stone mix (stone, cobblestone, mossy cobblestone, andesite); sandstone in deserts and on beaches; red sandstone in badlands.
- Well wood follows the biome: oak, spruce (taiga, snowy plains), birch (birch forest) or dark oak (dark forest).

### Wishing well (`WishingWellStructure`, `WishingWells`)

- **Ring:** a rounded 4x4 ring of mossy cobblestone, cobblestone and stone around a 2x2 shaft. Some rim blocks are doubled or capped with a slab.
- **Ground:** all 16 columns dry and within 1 block of each other, above sea level, in `#bubbas_wanderings:has_wishing_well`. That tag covers plains, meadow, forests, taigas, snowy plains and taiga, savannas, cherry grove and windswept forest. Deserts are left out, so vanilla's desert well keeps that biome.
- **Shaft:** `WELL_DEPTH` 10 deep, lined, with a gravel and mossy floor. Water fills only the bottom `WELL_WATER_DEPTH` 2 layers; the shaft is dry above.
- **Frame:** on `WELL_FRAME_CHANCE` 0.7 of wells, two fence posts and a log beam 3 above the rim.
- **Solving:** any item in `#bubbas_wanderings:wishing_well_offerings` (gold nugget) touching the well's water. A mixin on `WaterFluid.entityInside`, vanilla's own "entity is in this fluid block" call, checks the site's water box (`Site.wellWater`). Then:
  - One item is taken.
  - Splash particles and a bubble column rise up the shaft.
  - The Wanderite is thrown out of the mouth sideways, over the rim, with the site chime (`WELL_SPIT_SIDEWAYS` 0.18, `WELL_SPIT_UP` 0.42).
  - The rest of the stack comes back with it.
  - Other items do nothing. You can retry; the well pays once, and after that nuggets stay in the water.

### Flagpole (`FlagpoleStructure`)

- **Placement:** start from the start chunk's highest ground and climb uphill. Each step moves `FLAGPOLE_CLIMB_STEP` 4 blocks, for at most `FLAGPOLE_CLIMB_STEPS` 12 steps (48 blocks), then refines block by block to the local top. That top must:
  - be at or above `FLAGPOLE_MIN_Y` 100
  - have no water on it
  - be the highest point within `FLAGPOLE_SUMMIT_RADIUS` 24 (rings sampled every 2 blocks)
- **Biomes:** `#minecraft:is_overworld`; the height rule does the choosing.
- **Pole:** 3 to 5 (`FLAGPOLE_MIN_HEIGHT`/`MAX_HEIGHT`) cobblestone and mossy cobblestone walls, with a few foot stones. A lantern lies on the ground 2 blocks off, on the side away from the view when there is one.
- **Solving:** any block in `#bubbas_wanderings:flagpole_lights` (`#minecraft:lanterns`: lantern, soul lantern, copper lanterns) on top of the pole. It runs through the same `Site.solvedIn` path as the other placing sites, and pays on top of the pole.
- **Resting dead:** on `FLAGPOLE_RESTING_DEAD_CHANCE` 0.75, a Reworked Mobs skeleton sleeper lies 2 blocks aside, sometimes in a leather cap and boots. It is placed through a small new public hook, `Crypts.placeRestingSleeper`, in Reworked Mobs' `api` package. Reworked Mobs stays a `suggests`, as develop's fabric.mod.json already has it. `RestingDead` checks `isModLoaded` and builds no skeleton without the mod.
- **View:** `FLAGPOLE_VIEW_CHANCE` 0.5 of flagpoles try a look-through from the peak (below). In the survey, 2 to 4 of 32 got one, because steep summits can't host the frame.

### Look-through (`LookThroughStructure`, `Plans`, `Lookouts`)

- **Shape:** two pieces of one structure, an arch and a carved pumpkin `LOOK_MIN_DISTANCE` 100 to `LOOK_MAX_DISTANCE` 160 blocks apart. The pumpkin faces the arch.
- **Planning** (`Plans.look`): it works from noise heights, before anything is built. It tries `LOOK_TRIES` 12 headings, each within `LOOK_MAX_SKEW` 20 degrees of north, east, south or west (the ways an arch can face), big arch first, then small. A plan needs:
  - the arch on dry ground above sea level, in `#bubbas_wanderings:has_look_through`. That tag covers open land, beaches, stony shores, windswept hills, snowy slopes, rivers, and oceans for the far end.
  - the legs within `ARCH_GROUND_STEP` 2 of each other.
  - the ground `LOOK_BEHIND` 4 blocks behind the arch dry and within a block of the arch's, so a standing player's eye lines up with the opening.
  - the line from the opening to the pumpkin, sampled every `LOOK_LINE_STEP` 4 blocks, clearing the terrain by `LOOK_LINE_CLEARANCE` 1 and crossing only open biomes (no forest trees in the way).
  - a slope no steeper than `LOOK_MAX_SLOPE` 0.6.
  - no village start within 8 chunks: the structure_set's `exclusion_zone`, as vanilla keeps pillager outposts off villages. Villages reshape the ground the planner can't see.
- **Sea arch:** when the far end is water, the pumpkin stands on a tiny islet of stone (or sandstone) columns built up from the sea floor.
- **From the peak** (`Plans.fromPeak`): a small arch `PEAK_FRAME_MIN_OUT` 3 to `PEAK_FRAME_MAX_OUT` 6 blocks out from the flagpole summit. The pumpkin is 100 to `PEAK_LOOK_MAX_DISTANCE` 120 blocks away and at least `PEAK_LOOK_MIN_DROP` 15 lower, and stays within 7 chunks of the start chunk.
- **Arches:** big on `ARCH_BIG_CHANCE` 0.65, with an opening 3 wide and 3 tall, rounded with upside-down stairs. Small arches have a 1 wide, 2 tall opening with upside-down stair shoulders. Both have slabs on the crown and stairs at the feet, and are filled down to the ground.
- **Solving** (`Lookouts`, from the once-a-second location check in `ServerPlayer.doTick`). All of these must hold:
  - the player is scoping a Spyglass (`Player.isScoping`)
  - the eye is within `LOOK_REACH` 7 of the opening
  - the player looks within `LOOK_ANGLE` 2 degrees of the pumpkin
  - the eye-to-pumpkin line passes within `LOOK_OPENING_RADIUS` 1.5 of the opening's centre
  - the pumpkin's chunk is loaded
  - a block raycast misses or ends at the pumpkin

  It pays once, out of the opening. The pumpkin itself isn't checked, so its spot counts even if it's gone.
- **Site.REACH (develop 15f0c47e):** the flagpole watches its own block, and the well's water lies within 1 block sideways of its site. The look-through scans the 3x3 chunks around the player itself. No change to `REACH` is needed.

## Numbers next to vanilla

`python3 tools/report.py bubbas_wanderings structures` (tries, before each kind's ground rules):

| What | 1 in N chunks | Spacing (blocks) | x a surface site |
|---|---|---|---|
| Wishing wells (spacing 12, separation 4) | 144 | 192 | x5.8 |
| Flagpoles (spacing 8, separation 3) | 64 | 128 | x2.6 |
| Look-throughs (spacing 10, separation 4, villages excluded 8 chunks) | 100 | 160 | x4.0 |
| Surface site (ours) | 25 | 80 | x1.0 |
| Vanilla villages (spacing 34) | 1156 | 544 | x46 |
| Vanilla desert well (deserts only) | 1000 | 506 | x40 |

Realized, from the client part `structuresnatural` (seed 20261207, ±96 chunks, each try generated with the real biomes):

| Kind | Tries built | 1 in N chunks (all land and sea) |
|---|---|---|
| Wishing wells | 112 of 289 (39%) | 372 |
| Flagpoles | 32 of 625 (5%) | 1250 (2 with a peak look-through) |
| Look-throughs | 38 of 361 (11%) | 950 |

All three are well under a village's rarity per try and land near the desert well's rarity once realized. They gather where their ground is: wells on lowland plains and forests, flagpoles in hills and mountains (dense there, absent on flat land), look-throughs on open land and coasts.

**Heights** over the same 37,249 chunks: 10% at y 62, median 67, 90% at 106, 99% at 128, max 185. 12.4% of chunks have ground at y 100 or more. Vanilla's sea level is 63. `FLAGPOLE_MIN_Y` 100 therefore puts flagpoles in the top eighth of the land: hills and mountains, never rolling plains.

**Render distance and the 160-block reach:** vanilla's default render distance is 12 chunks, about 190 blocks, so every pumpkin (100 to 160 blocks off) is drawn. At 10 chunks (160 blocks) the farthest sit on the edge. Below that they aren't drawn, and the check needs the pumpkin's chunk loaded on the server; in single player, the integrated server follows the client's render distance. So those pumpkins can't be solved until the player turns render distance up. The client test takes the Spyglass shot at 11 chunks.

## Choices (owner-visible)

- Wishing wells skip deserts (vanilla's desert well lives there) and never sit on water.
- 7 in 10 wells keep a wooden frame, in the biome's wood.
- Any lantern solves a flagpole (the `#minecraft:lanterns` tag); the Wanderite appears on top of the pole.
- Flagpoles need height 100 or more and the highest point within 24 blocks. Half try a peak look-through, but few summits are flat enough for one.
- 3 in 4 flagpoles have a resting dead nearby, with Reworked Mobs installed.
- Look-through arches are 65% big (3x3 opening) and 35% small (1x2). The sightline never crosses forest biomes, never runs more than 20 degrees off the arch's facing, and no look-through generates within 8 chunks of a village.
- A look-through counts the pumpkin's spot, not the pumpkin, so breaking or taking the pumpkin never makes it unsolvable (no fail state).

## Not vanilla, and why

- **Well detection by a `WaterFluid.entityInside` mixin:** vanilla has no "item entered water" event. `entityInside` is vanilla's own per-block fluid contact call, so the check costs nothing when no item is in water and needs no scan or timer.
- **Look check on the location trigger:** vanilla's once-a-second `ServerPlayer` location check (already hooked for the rings) is the per-player periodic hook. A per-tick scoping check would cost 20 times as much for no gain. The raycast is vanilla's `ClipContext` block clip.
- **Start chunk at the sightline's midpoint:** `ChunkGenerator.createReferences` only links a structure start to chunks within 8 of it, so a 160-block structure must start in its middle. The peak variant keeps its pumpkin within 7 chunks of the start chunk for the same reason.
- **Summit climb in `Plans`:** vanilla has no "find the local top" search. Structures that care about ground (the desert well, jigsaw villages) sample `getBaseHeight` the same way. There is also no vanilla "line of sight over terrain" check; `Plans.sightline` samples noise heights and biomes along the line.
- **Spacing in the structure_set JSON, not `WanderingsTuning`:** vanilla's structure placement reads it from data. `report.py` reads the JSON, so the numbers stay in one place.

## Test objectives

- **Core** (`BubbasWanderingsCoreGameTest`):
  - `wishingWellPaysOnce`: a stick pays nothing; 3 nuggets pay 1 and 2 come back; another nugget pays nothing more.
  - `flagpolePaysOnce`: a torch does nothing, a lantern pays, a soul lantern pays nothing more.
  - `lookThroughPaysOnce`: nothing without a spyglass, at 10 degrees off, standing past the arch, or with dirt in the line; then it pays once.
- **Milestone** (`StructuresMilestoneGameTest`):
  - `lookThroughPlaced`: `/place structure` far out. Checks distance in range, pumpkin present, opening clear, clip clear, pumpkin facing the arch.
  - `wishingWellBuilt`: shaft dry above, water exactly 2 deep, rim, a dropped nugget pays.
  - `flagpoleBuilt`: placement is refused in the flat test world. The piece on a platform: walls, lantern, site; an islet pumpkin over water.
- **Unit** (`PlansTest`):
  - summit: found on a cone, climbed to the higher top nearby, found from a mountain's flank; none past the climb, none below min Y, none under water
  - look-through: on flat land (in range, facing the pumpkin, within the skew); none across a ridge; a sea islet on a coast; a peak view down a mountain with a flat top
- **Client parts:**
  - `structures`: sky islands with each piece, and the Spyglass view through an arch, which solves it (printed).
  - `structuresnatural`: the survey above, `/locate` for each kind, shots, and the Spyglass view from a natural arch, which solves it (printed with what the line hits).

## Spec moves

- **Out of "Kinds still to build":** Wishing well and Look-through, both built, with the peak and sea-arch variants. The flagpole wasn't in that list; add it to the kinds table.
- **Kinds table rows**, in the spec and in `player-docs/Projects/Bubba's Wanderings/Puzzle Sites.md`, each linking its new page:
  - Wishing Well: toss a gold nugget into the water.
  - Flagpole: put a lantern on top.
  - Look-Through: look at the pumpkin through the arch with a Spyglass.
- **Player docs:** new pages `Wishing Well.md`, `Flagpole.md` and `Look-Through.md` in `player-docs/Projects/Bubba's Wanderings/`.
- **`specs/quality.md` client parts, Wanderings:**
  - `structures`: each structure's pieces on sky islands, plus the Spyglass view through an arch; about 2 min.
  - `structuresnatural`: the three structures where generation put them at seed 20261207, the Spyglass view from a natural arch, and realized counts; about 3 min.
- **`specs/quality.md` lesson:** a client test that changes render distance must call `mc.options.broadcastOptions()`. Otherwise the server keeps sending chunks for the old distance, and far terrain never renders (`waitForChunksRender` then times out). The same sibling exists in `WardCastleClientGameTest` (totems), `GolemShowcaseClientGameTest` (world tweaks) and `PosterShots`; I left those to their owners to avoid merge conflicts.
- **"Seen It All":** criteria `wishing_well`, `flagpole` and `look_through` added to `mods/bubbas_wanderings/advancements.json`, with the generated file refreshed (`tools/advancements.py`).
