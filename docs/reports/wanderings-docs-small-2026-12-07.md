# Wanderings docs report: the small site kinds (2026-12-07)

For the orchestrator to merge into `specs/wanderings/README.md` and `player-docs/Projects/Bubba's Wanderings/`, then delete. Governs: B15 fewNewBlocks (natural blocks only), B22 oneModSet (Wanderings now depends on Totems & Artifacts).

## Spec: rows for the kinds table ("How it works", Sites)

| Kind | What's there | Solved when | Retry |
|---|---|---|---|
| **Lily pad dive** | A ring of 12 lily pads (radius 2) on still water round a 3 by 3 of open water at least 2 deep, with a bank, cliff or tree top at least 4 blocks over the water within 7 blocks of the middle. Not in oceans or on beaches | a player (not a spectator) falls into the open middle having fallen at least 3 blocks (vanilla's fall distance, read as they enter the water, just before vanilla clears it) | climb out and jump again; a short drop, or landing outside the ring, does nothing |
| **Stepping stones** | A line of stones across still water 7 to 14 wide and up to 5 deep, a stone every other block from bank to bank (at least 3), each a column from the bed to the surface; one middle stone is sunk one block under the surface. The stone matches the shore: the bank's own stone in a cave or on rock, sandstone by sand, else stone, cobblestone or mossy cobblestone | the gap holds the same block as the line's stones | a wrong block comes out again |
| **Flower pots on a bench** | A bench 3 or 4 long on flat ground: upside-down stairs at the ends (legs out) and top slabs between, its wood by biome (spruce in taigas and snowy places, jungle, acacia in savannas, dark oak, birch, cherry, else oak). A pot on every seat, all one plant (a flower, a mushroom or an oak, spruce or birch sapling) but one: that one is empty or holds another plant. Not in oceans or beaches, nor in a chunk a village reaches | every pot holds the same plant (any plant, as long as they all match) | take plants out and put them back as often as you like |
| **Complete the pattern** | A 4 by 4 checker or stripes of two natural blocks laid into flat ground, one cell a hole or the other block. On grass or dirt: coarse dirt and gravel, packed mud and gravel, or coarse dirt and sand; on sand: gravel and coarse dirt, or red sand and gravel; on a cave floor: granite and calcite, tuff and calcite, or granite and tuff | the odd cell holds the block the pattern wants there (read from a cell two along in a checker, or beside it in its stripe) | a wrong block comes out again |
| **Rune pattern** | In caves only: a row of 4 to 6, or a grid of 2 or 3 rows of 3, of Totems & Artifacts chisel runes on a natural stone wall (stone, andesite, granite, diorite or calcite: carvings barely show on deepslate or tuff) beside a cave floor, each with open air in front. 2 or 3 different runes repeat along the row (grids: every row the same, or shifted one per row); one face is blank | the blank carries the rune of a cell the pattern repeats onto (the same Chisel carving, cycled or picked) | carve on: any wrong rune can be recarved. When it pays, every rune of the pattern lights up (glyphs fly to the Wanderite) for 2 seconds, then vanishes with a puff of end rod sparkles |

Changes to existing rows:

- **Lone block:** "One natural block that plainly doesn't belong": above ground mostly mossy cobblestone, sometimes sandstone (on grass, dirt, stone, leaves or in snowy places), or on warm sand packed ice or mossy cobblestone; in caves mossy cobblestone, sandstone or packed ice. Same spots and same solve.
- **Cold campfire:** in caves also on the floor of a roomy cave: nothing but air 4 blocks up over it, and 1 to 2 blocks above the floor out to 4 blocks in all 8 compass directions. (The survey found 0 cave campfires before; 2 to 4 now.)

### How it works (additions)

- **The dive check:** a mixin on `Entity.updateFluidInteraction`, at vanilla's `resetFallDistance` call when an entity enters water (the same moment it plays the splash), hands a server player and its fall distance to `Sites.playerSplashed`; one attachment lookup per water entry. Lily dives pay at the middle's water.
- **The carving check:** Totems & Artifacts' `RuneCarvings.CARVED` event (fired by the Chisel on the server) calls `Sites.runeCarved`, which checks rune patterns on that block's chunk. The site's `ref` is the cell it must match; its face is the side that cell carries a rune. It pays in front of the blank.
- **Where sites go:** lily dives (surface; open water: the middle is the surface block of a still-water column), stepping stones (surface and cave lakes: a still water surface with air two up; the line tries both axes; its stones stay inside the chunk, its banks may be just outside), flower pots (surface only, flat ground), complete the pattern (surface on flat grass, dirt or sand like the dig X; caves on a flat stone or dirt floor), rune patterns (caves only). **Surface only** gains lily dives and flower pots; **above and below** gains stepping stones and patterns; **caves only:** rune patterns.
- Mob/vanilla systems: no new hand-rolled searches (vanilla-lint clean); the solve tune, particles and payout are the existing ones.

### Numbers (WanderingsTuning)

New constants: `SURFACE_LILY_DIVE_WEIGHT` 2, `SURFACE_STEPPING_STONES_WEIGHT` 2, `SURFACE_FLOWER_POTS_WEIGHT` 2, `SURFACE_PATTERN_WEIGHT` 2, `CAVE_STEPPING_STONES_WEIGHT` 2, `CAVE_PATTERN_WEIGHT` 3, `CAVE_RUNE_PATTERN_WEIGHT` 2; `LILY_RING_RADIUS` 2, `LILY_MIN_DEPTH` 2, `LILY_JUMP_HEIGHT` 4, `LILY_JUMP_REACH` 7, `LILY_MIN_FALL` 3.0; `STEPPING_MIN_WIDTH` 7, `STEPPING_MAX_WIDTH` 14, `STEPPING_MAX_DEPTH` 5, `STEPPING_SPACING` 2; `BENCH_MIN_POTS` 3, `BENCH_MAX_POTS` 4, `BENCH_EMPTY_CHANCE` 0.5; `PATTERN_SIZE` 4, `PATTERN_HOLE_CHANCE` 0.5; `CAVE_ROOM_REACH` 4, `CAVE_ROOM_HEIGHT` 4; `RUNE_ROW_MIN` 4, `RUNE_ROW_MAX` 6, `RUNE_GRID_COLUMNS` 3, `RUNE_GRID_MAX_ROWS` 3, `RUNE_MIN_PERIOD` 2, `RUNE_MAX_PERIOD` 3, `RUNE_GRID_CHANCE` 0.5, `RUNE_GLOW_TICKS` 40, `RUNE_VANISH_PARTICLES` 3. Layer chances unchanged (1 in 25 chunks each); surface weights now total 24, cave 20.

Density report (`python3 tools/report.py bubbas_wanderings density`; paste over the spec's report block; I reverted the tool's own write to the shared spec). The first table is unchanged; the kind table and its lead-in now read:

```
How each layer's chance is shared: the kind a chunk rolls first, by weight. A kind that finds no spot (a ring
outside its biomes, stones on broken ground) falls back to another kind rolled by weight from those left, so the mix stays near the weights.

| Kind | Surface weight | Surface: 1 in N chunks | Cave weight | Cave: 1 in N chunks |
|---|---|---|---|---|
| Lone block | 3 | 200 | 4 | 125 |
| Dig pattern | 2 | 300 | 4 | 125 |
| Cold campfire | 2 | 300 | 2 | 250 |
| Mushroom ring | 2 | 300 | 3 | 167 |
| Flower ring | 2 | 300 | 0 | - |
| Standing stones | 2 | 300 | 0 | - |
| Trilithon | 1 | 600 | 0 | - |
| Twin boulders | 2 | 300 | 0 | - |
| Lily pad dive | 2 | 300 | 0 | - |
| Stepping stones | 2 | 300 | 2 | 250 |
| Flower pots on a bench | 2 | 300 | 0 | - |
| Complete the pattern | 2 | 300 | 3 | 167 |
| Rune pattern | 0 | - | 2 | 250 |
```

Also: the report's "Ours:" line now says "columns per kind before falling back to another kind, rolled by weight".

### Open: real-world mix (replace the survey line)

`sitesnatural` survey (seed 20261207, 1089 chunks), surface + cave: 64 sites. Lone block 11+8, dig 1+2, campfire 1+2 (cave rooms gave 2 to 4 across runs, 0 before), mushroom ring 3+2, flower ring 3+0, standing stones 8+0, trilithon 3+0, twin boulders 5+0, lily dive 2+0, stepping stones 1+0, flower pots 1+0, pattern 5+2, rune pattern 0+4.

### Kinds still to build

Remove: lily pad dive, flower pots on a bench, complete the pattern, lone block variants, cold campfires underground, stepping stones, rune pattern. (Wishing well, look-through and flagpole are the other builder's.) The rune pattern's "Generates only when Totems & Artifacts is installed" is superseded by B22: Wanderings depends on Totems & Artifacts (`fabric.mod.json` `depends`; build `compileOnly` plus its jar on the dev runtime; `gradle.properties` notes `modrinth_required` once it is on Modrinth).

### Not vanilla, and why (additions)

- **Lily dives ride vanilla's water entry** (mixin at `Entity.updateFluidInteraction`'s `resetFallDistance` call): the fall distance only exists until that call clears it, and there is no event for entering water.
- **Rune patterns listen to Totems & Artifacts' `RuneCarvings.CARVED`** (a Fabric event in its `api` package, added for this): carvings are chunk data, not block changes, so `sendBlockUpdated` never sees them.
- **The solved runes' vanish is a short list ticked per level** (like the solve tune), cleared at once if the server stops so no rune stays lit.

### Builder's choices (one line each)

- Lily dive counts a landing anywhere in the 3 by 3 middle, from a fall of 3 or more (a 4-block bank gives about 4).
- Stepping stones go every other block, so a missing one leaves a 3-block water gap; the gap's stone is sunk one block, visible under the water as a hint.
- Stepping stones in deepslate or stone need that stone (Silk Touch or smelting the cobbled kind), like twin boulders' stone.
- The bench is upside-down stairs (legs outward) with top slabs between, so pots sit flush; its wood follows the biome.
- Flower pots: any matching plant counts, not only the majority one (you can also swap every pot).
- Patterns are 4 by 4 so a checker or stripes reads at a glance; the pairs avoid silk-touch-only blocks and low-contrast pairs (no diorite or andesite on stone, no sandstone on sand).
- Rune patterns only on light natural stone (stone, andesite, granite, diorite, calcite): on deepslate the carvings were invisible in the survey shot.
- Rune pattern match is read from a twin cell (no stored rune): recarving that twin changes the answer, same as twin boulders.
- New lone blocks: sandstone (in green or snowy places and in caves) and packed ice (on warm sand and in caves); mossy cobblestone stays the most common.

### Milestone test objectives (additions)

Core (`BubbasWanderingsCoreGameTest`, bodies in `SitesGameTest`): `lilyDivePaysOnce` (a 1-block drop into the middle and a long dive outside the ring pay nothing; a long dive into the middle pays once; again pays nothing), `steppingStonesPayOnce`, `flowerPotsPayOnce` (pots filled and emptied the way a player does), `patternPaysOnce`, `campfireInCaveRoom` (worldgen in a built stone room), `runePatternPaysOnce` (worldgen on a room wall; the real Chisel cycles wrong runes first, the right one pays once, the runes glow, and are gone after the glow). Milestone (`BubbasWanderingsMilestoneGameTest`): `surfacePlacesWaterKinds` (stepping stones across a pond with one sunk; no lily dive without a high bank, then a full ring once there is one), `surfacePlacesBenchAndPattern`. The `every_site` advancement gains the five new criteria. Client part `sites` adds lily dive, stepping stones (surface and cave), benches (plains, taiga), patterns (grass, sand, cave), packed ice and sandstone lone blocks, a cave-room campfire and two rune patterns.

### Totems & Artifacts spec

Added to `specs/totems-artifacts/chisel.md` ("For other mods", in this branch): the `api/RuneCarvings` hook.

## Player docs

New pages (same infobox shape as the others), plus rows in `Puzzle Sites.md`'s Kinds and Rarity tables, and updates to `Lone Block.md` and `Cold Campfire.md`.

### Lily Pad Dive.md

> Infobox: Type puzzle site; Generates above ground, on still water; Built from lily pads; Solved by diving into the middle from 3 or more blocks up; Pays 1 Wanderite, once; Rarity 1 in 300 chunks.

A **lily pad dive** is a ring of lily pads floating round a patch of open water, with a high bank, cliff or tree close by.

- Generation: 12 lily pads in a ring round a 3 by 3 of open water at least 2 deep, in ponds, lakes, swamps and rivers (not the sea), with something at least 4 blocks above the water within 7 blocks.
- Solving: jump or fall into the open water inside the ring from at least 3 blocks up. The Wanderite pops up out of the water. A short hop, or landing outside the ring, does nothing: climb out and try again.

### Stepping Stones.md

> Infobox: Generates above ground and in caves, across ponds, streams and cave lakes; Built from stone, cobblestone, mossy cobblestone, sandstone or the cave's own stone; Solved by putting the missing stone back; Rarity 1 in 300 chunks above ground, 1 in 250 in caves.

A line of **stepping stones** crosses a pond or stream, a stone every other block, but one is missing: it has sunk just under the surface.

- Put a block of the same stone in the gap, level with the others. The Wanderite pops out on top. A wrong block can be mined out again.
- Plain stone or deepslate means smelting cobblestone (or Silk Touch).

### Flower Pots.md

> Infobox: Generates above ground, on flat ground, never inside villages; Built from wooden stairs, slabs and flower pots; Solved by making every pot hold the same plant; Rarity 1 in 300 chunks.

A little wooden **bench** with three or four flower pots on it: all hold the same plant except one, which is empty or holds something else.

- The bench's wood matches the trees about (spruce in taigas, birch in birch forests and so on).
- Make every pot hold the same plant: put the missing plant in, or take the odd one out first (use an empty hand on a pot). Any plant counts as long as all pots match. The Wanderite pops out above the bench.

### Complete the Pattern.md

> Infobox: Generates above ground and in caves, on flat ground; Built from two natural blocks (coarse dirt, gravel, packed mud, sand, red sand; granite, tuff, calcite in caves); Solved by putting the right block in the odd cell; Rarity 1 in 300 chunks above ground, 1 in 167 in caves.

A 4 by 4 **checker or stripes** of two blocks set into the ground, with one cell wrong: a hole, or the other block.

- Put the block the pattern needs in that cell. The Wanderite pops out on top. A wrong block can be dug out again.

### Rune Pattern.md

> Infobox: Generates in caves, on stone walls; Built from Totems & Artifacts chisel runes; Solved by carving the missing rune; Rarity 1 in 250 chunks (caves).

A short row or small grid of **chiselled runes** on a cave wall. The runes repeat in a pattern, and one face is blank.

- Carve the rune the pattern needs on the blank face with a [[Chisel]] (each use carves the next rune; sneak-use in the air to pick one). The runes light up, a Wanderite pops out in front of the wall, and a moment later the runes fade away.
- A wrong rune can simply be carved over.

### Lone Block.md (changes)

- Infobox **Built from:** "1 out-of-place natural block: mossy cobblestone, sandstone or packed ice".
- Lead: "a single natural block sitting where it plainly does not belong: mossy cobblestone or sandstone on a hilltop or tree top, packed ice on a desert hill, or one of them on a cave ledge".

### Cold Campfire.md (changes)

- Infobox **Generates:** "Above ground on hilltops; in caves at cave mouths and on the floors of roomy caves". Puzzle Sites table: Cold Campfire "In caves: Yes".

### Puzzle Sites.md (changes)

Kinds table rows: Lily Pad Dive (Yes / No / Diving into the middle), Stepping Stones (Yes / Yes / Putting the missing stone back), Flower Pots (Yes / No / Making the pots match), Complete the Pattern (Yes / Yes / Putting the right block in), Rune Pattern (No / Yes / Carving the missing rune). Rarity rows from the table above (existing kinds' numbers change too: surface ones now 1 in 200 / 300 / 600, cave lone and dig 125, campfire 250, mushroom ring 167). Requires Bubba's Totems & Artifacts installed alongside.
