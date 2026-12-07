<!-- dte:B15,B16,B22 -->
# Bubba's Wanderings (spec)

**Status: started.** Mod id `bubbas_wanderings`; "Bubba's Wanderings" is a working name. Player pages: `player-docs/Projects/Bubba's Wanderings/` (an overview, Puzzle Sites, a page per site kind, Wanderite, Block of Wanderite, Wandering Visitors, Wanderite Trades). Small puzzles all over the world, above ground and in caves, in the spirit of Breath of the Wild's Koroks: notice something odd, put it right, and a **Wanderite** pops out. Wanderite buys a top trade tier ([Wanderite trades](#wanderite-trades)) at the Wandering Trader and the three Wandering Visitors, who live in this mod ([Wandering Visitors](#wandering-visitors)).

## Owner's rules

- **Dense, tiny, about noticing** (owner): many small sites, each a few blocks, above and below ground, rewarding a player who spots something out of place.
- **Natural vanilla blocks only** (owner; B15 fewNewBlocks): no polished stone in caves, no item frames, no target blocks, no new blocks. Flower pots on a little wooden bench are "pushing it" but allowed, since villagers use them.
- **Every puzzle can be retried** (owner): a site checks only the current state of its blocks, nothing gets used up, and any block of the right kind counts. Puzzles that a wrong move ruins for good (breaking flowers in order, say) are out.
- **No crazy systems** (owner): one small shared system for every kind.
- **Wanderite trade tier** at all four traders: the vanilla Wandering Trader, Explorer, Apothecary and Drover (see [Wanderite trades](#wanderite-trades)).
- **The Wandering Visitors live here** (owner): the Wandering Explorer, Apothecary and Drover belong to Wanderings, so all four traders and their Wanderite trades are one mod. Reworked Mobs keeps trader posts and never depends on Wanderings.

## How it works

### Sites

A **site** is one puzzle placed by worldgen. It is recorded on its chunk (a saved chunk attachment, `ModAttachments.SITES`) as its kind, the block whose state solves it, an optional second block it reads (the bottom of a rebuilt column, or a twin boulder's matching block), whether it has paid, an optional rune wall face, and any fallen block positions that must be cleared before a rebuild pays. The attachment is registered at startup (`registry/ModAttachments`, checked by vanilla-lint's `late-attachment` rule), so a solved site stays solved across a world reload; the core test `solvedSiteSurvivesAChunkSaveAndLoad` runs a solved site through the game's own chunk save and load.

- **Where the checks look:** a site's blocks and solving spots can reach up to `Site.REACH` (3) blocks sideways from its own block (a bench of 4 pots, a dive one block off the middle, fallen stones), so across a chunk border. Every check below reads the sites of each loaded chunk within that reach of the block or player (one chunk, up to four near a corner), and solves every site that matches, not just the first.
- **The check:** every block change on the server (`ServerLevel.sendBlockUpdated`, which every `setBlock` that clients should see goes through) looks up the sites near that block. An unsolved site that watches that block (its own block, any block of its column for standing stones and trilithons, or any of its fallen blocks) and is now solved is marked solved and pays. Nothing scans or ticks. Hands, fire arrows, explosions and pistons all count, because only the result matters. Spectators never solve a ring.
- **The ring check:** fairy rings are solved by a player, not a block. Vanilla's once-a-second player location check (the advancement `location` trigger in `ServerPlayer.doTick`) also looks up the sites near the player; a player (not a spectator) with their feet in a ring's middle block, or one above it mid-jump, solves it. One attachment lookup per player per second.
- **The dive check:** a mixin on `Entity.updateFluidInteraction`, at vanilla's `resetFallDistance` call when an entity enters water (the same moment it plays the splash), hands a server player and its fall distance to `Sites.playerSplashed`; one attachment lookup per water entry. Lily dives pay at the middle's water.
- **The carving check:** Totems & Artifacts' `RuneCarvings.CARVED` event (fired by the Chisel on the server) calls `Sites.runeCarved`, which checks rune patterns and surface rune monoliths near that block. The site's `ref` is the cell it must match, and the site stores the wall face its runes were carved on (`Site.face`, and for rotated/flipped monoliths `Site.refFace` from `fallen`); only that face counts, so the same rune on another face solves nothing. It pays in front of the blank on that face (`site/RuneLink`). A site saved before the face was stored reads it as the side its ref cell carries a rune.
- **The bell check:** a mixin on `BellBlock.attemptToRing` (`mixin/BellBlockMixin`) calls `Sites.bellRung`, which resolves the ringing player (direct click or projectile owner, falling back to the nearest non-spectator player within `BELL_PLAYER_SEARCH` 32 blocks) and spawns the Wanderite **on the player**, not at the bell; with no player found the bell does not pay.
- **The glide check:** `structure/GlideRings.tick`, hooked in `ServerPlayerMixin` only while the player is fall-flying or carrying active aerial course progress, checks nearby `GLIDE_ARCH` rings: the player's move since the last check must pass through a cylinder along the ring's axis (`GLIDE_RING_RADIUS` 2.6 blocks wide, `GLIDE_RING_DEPTH` 2 blocks in front of and behind the ring; moves longer than `GLIDE_MAX_SWEEP` 8 count as teleports). Single rings pay at once on the player; aerial courses chime on each ring, reset if the player touches ground or water, and pay on the player once every ring in the course is cleared.
- **Paying:** one Wanderite pops up out of the site's block (above it, for a campfire and for anything put back: a pillar, a lintel, a boulder block; or on the player for hanging bells and glide arches), with a short rising tune of four note block chimes three ticks apart (the last doubled by a bell), and a burst of happy-villager (24), end rod (8, drifting) and wax (8) sparkles; the tune is note block volume, heard about 16 blocks out. A solved site never pays again.

| Kind | What's there | Solved when | Retry |
|---|---|---|---|
| **Lone block** | One natural block that plainly doesn't belong, on a hilltop, a ledge or a tree top, or in a cave on a ledge or a stalagmite tip. Above ground mostly mossy cobblestone, sometimes sandstone (on grass, dirt, stone, leaves or in snowy places); on warm sand packed ice or mossy cobblestone. In caves mossy cobblestone, sandstone or packed ice | its block is broken (anything replaceable there: air, water, a plant) | breaking a neighbour does nothing; it's still there to break |
| **Dig pattern** | An X of 9 ground blocks (arms of 2) on flat grass, dirt or sand: coarse dirt, podzol, packed mud or gravel (gravel or coarse dirt on sand). In caves: gravel, coarse dirt or packed mud on a flat floor of stone or dirt | the centre block is dug out | dig a wrong arm and nothing happens; fill it with anything and keep going |
| **Cold campfire** | An unlit campfire on a lonely hilltop; in caves in a cave mouth with open sky a few steps away, or on the floor of a roomy cave (air 4 up over it, and 1 and 2 above the floor out to 4 blocks in all 8 compass directions) | a campfire there is lit (flint and steel, fire charge, fire arrow, or placing a new lit one) | break it and any campfire put back there counts |
| **Mushroom ring** | A ring of 12 small mushrooms of one kind (brown or red) around a 3 by 3 middle, on flat ground. Above ground only in forests, taigas, swamps and mushroom fields (biome tag `has_mushroom_ring`: forest, birch, old growth birch, dark and dappled forests, `#is_taiga`, swamp, mushroom fields), each mushroom on podzol (left as it is on mycelium or another block that lets mushrooms grow in light) so it survives daylight, a dark ring in the grass. In caves on a flat floor | a player stands on the centre block of the middle | standing anywhere else does nothing; breaking or replanting mushrooms changes nothing |
| **Flower ring** | The same ring of one flower, the one bone meal grows in that biome (`SitePlacer.ringFlower` reads the biome's bone meal flower features; pink petals in cherry groves, closed eyeblossoms in pale gardens, blue orchids in swamps), on flat grass in `has_flower_ring` (plains, sunflower plains, meadows, flower, plain and birch forests, savannas, cherry groves, pale gardens, swamps) | a player stands in the middle | the same |
| **Standing stones** | Eight pillars of biome-matched stone (`site/Stones`: sandstone, smooth, cut and chiseled sandstone in deserts and on beaches; red sandstone variants in badlands; calcite, diorite, stone and cobblestone in snowy biomes; stone, mossy cobblestone and cobblestone elsewhere), all 2 or 3 tall, in a ring 3 out (cardinal points and the diagonals 2 out), each on its own ground within a block of the middle's. One cardinal pillar has fallen inwards: its blocks lie in a row from its gap | the gap's column is built from `#bubbas_wanderings:standing_stones` from the ground up to the ring's height, **and** every fallen pillar block on the ground is cleared (air/replaceable) | any wrong block in the column can come out again; rebuilding before clearing the fallen stones works once the fallen stones are cleared |
| **Trilithon** | Two pillars 3 tall a block apart on flat ground in biome-matched stone (`site/Stones`); their lintel lies on the ground 2 blocks to one side as three blocks or three slabs | a block or slab in `#bubbas_wanderings:lintel_stones` bridges their tops (in the top row between them, or the block above it), **and** all three fallen lintel blocks on the ground are cleared (air/replaceable) | a wrong block there comes out again; clearing the fallen lintel after placing the top lintel also pays |
| **Twin boulders** | Two identical boulders a block apart on flat ground, each a 2 by 2 of biome-matched stone (`site/Stones`) with one block on top; one is missing a block its twin has | the gap holds the same block as its twin's | a wrong block comes out again; mining the twin's block doesn't count, nor does leaving both empty |
| **Lily pad dive** | A ring of lily pads (radius 2, 12 spots, each with a pad on `LILY_PAD_CHANCE` 0.75, never fewer than `LILY_MIN_PADS` 8) on still water round a 3 by 3 of open water 2 to 8 deep, with **natural ground at least 4 blocks over the water within a sprint-jump (4 blocks across) of a ring spot**: a hill or cliff always overlooks the ring. Never by flat banks, sand bars or gentle river-mouth shores, never off a tree or anything built, never where the ocean or a beach is within 6 blocks | a player (not a spectator) falls into the open middle having fallen at least 3 blocks (vanilla's fall distance, read as they enter the water, just before vanilla clears it) | climb out and jump again; a short drop, or landing outside the ring, does nothing |
| **Stepping stones** | A line of stones across still water 7 to 14 wide and up to 5 deep, a stone every other block from bank to bank (at least 3), each a column from the bed to the surface; one middle stone is sunk one block under the surface. The stone matches the shore: the bank's own stone in a cave or on rock, red sandstone by red sand or terracotta, sandstone by sand, else stone, cobblestone or mossy cobblestone | the gap holds the same block as the line's stones | a wrong block comes out again |
| **Flower pots on a bench** | A bench 3 or 4 long on flat ground: upside-down stairs at the ends (legs out) and top slabs between, its wood by biome (`site/Woods`, shared with the well frame). A pot on every seat, all one plant (a flower, a mushroom or an oak, spruce or birch sapling) but one: that one is empty or holds another plant. Not in oceans or beaches | every pot holds the same plant (any plant, as long as they all match) | take plants out and put them back as often as you like |
| **Complete the pattern** | A sparse shape of one ground block laid into flat ground, in a 5 by 5: a diamond of 8 cells or a plus of 9, one cell left as plain ground. The block is the dig pattern's: coarse dirt, podzol, packed mud or gravel on grass or dirt; gravel or coarse dirt on sand; gravel, coarse dirt or packed mud on a cave floor | the gap holds the shape's block (read from the next cell of the shape) | a wrong block comes out again |
| **Rune pattern** | In caves only: a row of 4 to 6, or a grid of 2 or 3 rows of 3, of Totems & Artifacts chisel runes on a natural stone wall (stone, andesite, granite, diorite or calcite: carvings barely show on deepslate or tuff) beside a cave floor, each with open air in front. 2 or 3 different runes repeat along the row (grids: every row the same, or shifted one per row); one face is blank | the blank carries the rune of a cell the pattern repeats onto (the same Chisel carving, cycled or picked) | carve on: any wrong rune can be recarved. When it pays, every rune of the pattern lights up (glyphs fly to the Wanderite) for 2 seconds, then vanishes with a puff of end rod sparkles |
| **Wishing well** | A worldgen structure: a rounded 4 by 4 ring of mossy cobblestone, cobblestone and stone round a 2 by 2 shaft 10 deep, dry but for its bottom 2 layers of water; 7 in 10 keep a fence-and-log frame in the biome's wood | an item in `#wishing_well_offerings` (a gold nugget) touches the well's water: one is taken, the Wanderite and the rest of the stack are thrown out over the rim | other items do nothing; nuggets keep working until it pays |
| **Flagpole** | A worldgen structure on a summit at y 100 or more: a pole of 3 to 5 biome-matched walls (sandstone in deserts, red sandstone in badlands, cobblestone and mossy cobblestone elsewhere), its lantern lying 2 blocks off | a block in `#flagpole_lights` (`#minecraft:lanterns`) stands on top of the pole, **and** the fallen lantern spot on the ground is cleared (air/replaceable) | anything else on top comes off again |
| **Look-through** | A worldgen structure of two pieces: a stone arch and a carved pumpkin 100 to 120 blocks away facing it, with a clear sightline between; a variant from a flagpole's peak; the pumpkin always stands on dry land | a player scoping a Spyglass, eye within 7 blocks of the opening, looks within 2 degrees of the pumpkin's spot through the opening, with nothing in the line | look again; the pumpkin's spot counts even if the pumpkin is gone |
| **Offering pedestals** | 3 or 4 biome-stone pedestals spaced out with gaps (in a line or triangle/diamond), above ground or in caves. Placeable offerings (melon, pumpkin, mushroom, hay) sit as normal blocks; non-placeables (apple, sweet berries, honeycomb, melon slice, glow berries) sit as Reworked Mobs `GROUND` loot displays. One pedestal is bare | every pedestal holds the same offering (placed block or laid display); solving consumes all offered items in a flash of particles before granting the Wanderite | wrong items can be picked back up or broken; any matching set of offerings counts |
| **Surface rune monolith** | Two ~6-block-tall biome-stone pillars above ground, 3 to 4 blocks apart, carved on 2 or 3 sides with matching Totems & Artifacts Chisel runes — direct, rotated 90°, or vertically flipped — with one face left blank | the blank face carries the matching rune from its twin (accounting for rotation or vertical flip); all runes on both pillars glow and vanish | carve on: any wrong rune can be recarved |
| **Hanging bell** | A ceiling bell on a cave roof underground (never in a cave mouth), or rarely above ground under a high-Y overhang open to the sky on one side (surface y >= 90), a hilltop perch, or beside a single flower or wooden chair | the bell is rung by hand or projectile (arrow, snowball, etc.); the Wanderite spawns **on the player**, not at the bell | ring again until it pays |
| **Glide-through arch** | A worldgen structure (`glide_arch`): a large 7 by 7 circular biome-stone ring on a cliff rim, canyon edge or sea stack (distinct from look-through arches), or rarely (15%) an aerial course of 3 to 5 floating stone rings along a sky path | a fall-flying player (Elytra) glides through the ring (or through every ring of an aerial course without touching ground or water); the Wanderite spawns on the player | land and try again; touching ground resets course progress |

### Where sites go

Three worldgen features (layers), in every Overworld biome: `surface_site` (step `top_layer_modification`, after trees and snow), `water_site` (the same step: lily pad dives and surface stepping stones, apart so they don't crowd out the other surface kinds) and `cave_site` (`underground_decoration`, cave stepping stones included: they need a cave lake, not surface water). Each chunk rolls each layer's chance, then rolls a kind by weight, tries a few random columns for it and falls back to the layer's other kinds, each fallback rolled by weight from those left, so a land chunk that rolled a surface site nearly always gets one; the water layer falls back only between its two kinds, and most of its rolls find no still water. Columns stay far enough inside the chunk that the whole site stays in it (an X's arms, a ring's radius).

- **Hilltop:** the eight points 5 blocks out (no leaves) are all no higher, and the lowest is at least 2 below.
- **Ledge:** a neighbouring column drops at least 3. In caves: three blocks of air straight down beside the floor.
- **Cave floor:** two air blocks over a full block or a stalagmite (any `SpeleothemBlock`) tip, from 3 under the surface to the bottom of the world.
- **Cave mouth:** a covered floor with air in a straight line to a column open to the sky at the floor's height, within 5 blocks.
- **Flat ground** (rings, trilithons, boulders): every block of the site stands on natural ground (grass, dirt, sand or stone) at the middle's height, with nothing but air or plants above. Standing stones and fallen blocks may sit a block higher or lower. Grass and flowers where a block goes come off.
- **Cave room** (campfires): nothing but air 4 blocks up over the floor, and air 1 and 2 blocks above the floor out to 4 blocks in all 8 compass directions.
- **Out of other structures & Enderman Cairns** (every small site, surface, water and cave; `SitePlacer.clearOfStructures`): never in a chunk a village reaches, never within `STRUCTURE_MARGIN` 8 blocks of any piece of any other structure (vanilla's or ours) at the site's height, and never within `CAIRN_MARGIN` 48 blocks of a Reworked Mobs Enderman Cairn candidate (`Endermen.nearCairnCandidate`, pure seed math at worldgen).
- **Open water** (lily dives): the middle is the surface block of a still-water column 2 to `LILY_MAX_DEPTH` 8 deep, every block of the 5 by 5 a water source no deeper than that with air or a lily pad over it, and no ocean or beach biome at the middle or at the corners `LILY_RING_RADIUS` + `LILY_JUMP_REACH` (6) out.
- **A drop to dive from** (lily dives, `SitePlacer.diveSpot`): some column within `LILY_JUMP_REACH` 4 blocks (vanilla's sprint-jump clears a 4-block gap) of a ring spot, outside the ring, whose top block (no leaves; under a snow layer) is natural terrain (soil, sand, gravel, stone, terracotta, clay, snow, ice) at least `LILY_DIVE_HEIGHT` 4 over the water's surface block (`LILY_MIN_FALL` 3 rounded up plus `LILY_JUMP_MARGIN` 1), with two blocks of air over it to stand in. Logs, leaves and built blocks don't count; a gentle shore only reaches that height too far back.
- **Water crossing** (stepping stones, surface and cave lakes): a still water surface with air two up; the line tries both axes; its stones stay inside the chunk, its banks may be just outside.
- **Rune wall:** a light natural stone face beside a cave floor, with air in front of every cell.
- **Surface only:** flower rings, standing stones, trilithons, twin boulders, flower pot benches, surface rune monoliths and the four structures ([Structures](#structures)). **Water layer:** lily dives and surface stepping stones. **Above and below:** lone blocks, dig patterns, campfires, mushroom rings, stepping stones (cave lakes in the cave layer), patterns, offering pedestals and hanging bells. **Caves only:** rune patterns.

### Structures

Wishing wells, flagpoles and look-throughs are worldgen structures (`structure/`), not `SitePlacer` sites. Each built piece records an ordinary `Site` in its chunk's `Sites` attachment, so solving, paying once and the Seen It All event (`solved_<kind>`) all go through `Sites.solve`. One piece type, `bubbas_wanderings:site_piece` (`SitePiece`: WELL, FLAGPOLE, ARCH, SMALL_ARCH or PUMPKIN), builds every piece, clipped to the chunk being generated; every random choice is a hash of the piece's seed and the block, so a piece spanning chunks comes out the same in each. Step `surface_structures`, no terrain adaptation. Stone follows the biome: a mix of stone, cobblestone, mossy cobblestone and andesite; sandstone in deserts and on beaches; red sandstone in badlands. Wood follows the local trees (`site/Woods`, shared with benches): spruce in taigas, groves and snow, birch, dark oak, jungle, acacia in savannas, cherry, pale oak in pale gardens, mangrove, poplar in dappled forests, else oak.

- **Wishing well** (`WishingWellStructure`, `WishingWells`): all 16 columns dry, within `WELL_GROUND_STEP` 1 of each other, above sea level, in `#bubbas_wanderings:has_wishing_well` (plains, meadows, every forest including dappled forests and pale gardens, taigas, groves, snowy plains, ice spikes, savannas, sparse jungles, wooded badlands, cherry groves, windswept forests; deserts are left to vanilla's desert well; what is left out and why is in `BiomeCoverageGameTest`). Shaft `WELL_DEPTH` 10, lined, gravel and moss floor, water in the bottom `WELL_WATER_DEPTH` 2 layers only; a frame (two fence posts, a log beam 3 above the rim) on `WELL_FRAME_CHANCE` 0.7. The check: a mixin on `WaterFluid.entityInside` tests the site's water box (`Site.wellWater`); an offering takes one item, sends `WELL_SPLASH_PARTICLES` splashes and a bubble column up the shaft and throws the Wanderite and the rest of the stack out of the mouth over the rim (`WELL_SPIT_SIDEWAYS` 0.18, `WELL_SPIT_UP` 0.42) with the chime.
- **Flagpole** (`FlagpoleStructure`): from the start chunk's highest ground it climbs uphill `FLAGPOLE_CLIMB_STEP` 4 blocks at a time for at most `FLAGPOLE_CLIMB_STEPS` 12, then block by block to the local top, which must be at or above `FLAGPOLE_MIN_Y` 100, dry, and the highest point within `FLAGPOLE_SUMMIT_RADIUS` 24 (rings sampled every 2 blocks). Biomes `#minecraft:is_overworld`: the height rule chooses. Pole of `FLAGPOLE_MIN_HEIGHT` 3 to `MAX_HEIGHT` 5 walls with a few foot stones; the lantern lies 2 blocks off, away from the view when there is one. Solved through `Site.solvedIn` like the other placing sites; pays on top of the pole. On `FLAGPOLE_RESTING_DEAD_CHANCE` 0.75 a Reworked Mobs skeleton sleeper lies 2 blocks aside, sometimes in a leather cap and boots, through Reworked Mobs' `api` hook `Crypts.placeRestingSleeper` (`RestingDead`, which builds none without the mod). `FLAGPOLE_VIEW_CHANCE` 0.5 try a look-through from the peak.
- **Look-through** (`LookThroughStructure`, `Plans`, `Lookouts`): an arch and a carved pumpkin `LOOK_MIN_DISTANCE` 100 to `LOOK_MAX_DISTANCE` 120 apart, the pumpkin facing the arch. The pumpkin stands in the structure's start chunk (columns 2 to 13, the structure's position), so two pumpkins are always at least the set's separation (5 chunks) apart, typically about the spacing; only the arch goes out, at most 7 chunks from the start chunk (a try past that is skipped), so arches can still sit close to each other. `Plans.look` plans from noise heights before anything is built: `LOOK_TRIES` 12 headings, each within `LOOK_MAX_SKEW` 20 degrees of a cardinal direction, big arch first, then small. A plan needs the arch on dry ground above sea level in `#bubbas_wanderings:has_look_through` (open land, beaches, stony shores, windswept hills, stony peaks, snowy slopes, rivers, mushroom fields, frozen and jagged peaks; oceans for the far end), its legs within `ARCH_GROUND_STEP` 2, the ground `LOOK_BEHIND` 4 behind it dry and within a block of the arch's (so a standing player's eye meets the opening), the sightline sampled every `LOOK_LINE_STEP` 4 blocks clearing the terrain by `LOOK_LINE_CLEARANCE` 1 and crossing only open biomes, a slope at most `LOOK_MAX_SLOPE` 0.6, and no village start within 8 chunks (the structure_set's `exclusion_zone`, as vanilla keeps outposts off villages). On land the pumpkin sits on the front edge of a lopsided boulder (`SitePiece.leaningBoulder`): its bulk leans behind or beside the pumpkin (away from the arch on 4 in 10, else to one side), up to 2 blocks out and stepping down, and nothing rises above the pumpkin's floor, so the sightline stays clear. The pumpkin's spot must be dry land (a plan whose far end is water is refused); the sightline may still cross water. **From the peak** (`Plans.fromPeak`): a small arch `PEAK_FRAME_MIN_OUT` 3 to `PEAK_FRAME_MAX_OUT` 6 out from the flagpole summit, the pumpkin 100 to `PEAK_LOOK_MAX_DISTANCE` 120 away, at least `PEAK_LOOK_MIN_DROP` 15 lower and within 7 chunks of the start chunk. Arches: big on `ARCH_BIG_CHANCE` 0.65 (opening 3 wide, 3 tall, rounded with upside-down stairs), else small (1 wide, 2 tall, upside-down stair shoulders); slabs on the crown, stairs at the feet, filled down to the ground. The check (`Lookouts`, on the once-a-second location check): the player is scoping (`Player.isScoping`), the eye within `LOOK_REACH` 7 of the opening, looking within `LOOK_ANGLE` 2 degrees of the pumpkin, the eye-to-pumpkin line passing within `LOOK_OPENING_RADIUS` 1.5 of the opening's centre, every chunk along the eye-to-pumpkin line already loaded (the check never loads one), and a block clip that misses or ends at the pumpkin; it pays out of the opening. The look-through scans the 3 by 3 chunks round the player itself; the well's water and the flagpole sit within `Site.REACH`.
- **Glide-through arch & aerial ring course** (`GlideArchStructure`, `GlideRingPiece`, `GlideRings`): a large 7 by 7 circular biome-stone ring (inner 5 by 5 opening) on cliff rims, canyon edges, or sea stacks (spacing 18, separation 7, kept 8 chunks from villages; needs a drop of at least `GLIDE_MIN_DROP` 8 blocks off one side). On `GLIDE_COURSE_CHANCE` 0.15 it generates an aerial course of `GLIDE_COURSE_MIN_RINGS` 3 to `GLIDE_COURSE_MAX_RINGS` 5 floating stone rings along a sky path (`GLIDE_COURSE_STEP_MIN` 24 to `GLIDE_COURSE_STEP_MAX` 32 blocks apart, each `GLIDE_COURSE_DROP_MIN` 4 to `GLIDE_COURSE_DROP_MAX` 7 lower and up to `GLIDE_COURSE_DRIFT` 6 to the side, raised to keep `GLIDE_COURSE_CLEARANCE` 6 blocks over the ground across the ring's width; a path that leaves the search area before 3 rings becomes a single ring); every ring records the full course list so gliding through all of them without touching ground or water pays once on the player.
- **Hidden from structure locators:** all four Wanderings structures (`wishing_well`, `flagpole`, `look_through`, `glide_arch`) are tagged `#c:hidden_from_locator_selection` so Totem of Seeking never targets them.
- **Render distance:** pumpkins sit at most 120 blocks off, so vanilla's default 12 chunks (about 190 blocks) draws every one with room to spare; at 8 (128) the farthest sit on the edge, and below that they are neither drawn nor loaded (in single player the integrated server follows the client's render distance), so they can't be solved until the player turns it up.

## Wanderite

An item (`bubbas_wanderings:wanderite`, uncommon rarity), in the Ingredients tab after the emerald. Its art is vanilla's emerald (16x) and Faithful 32x's emerald (32x) laid on its side (light still from the top left), two pixels shorter and centred, and recoloured onto a red ramp by `tools-local/make_wanderite_textures.py` (`--ramp turquoise|jade|amber` makes the other candidate colours).

## Block of Wanderite

`bubbas_wanderings:wanderite_block`, the emerald block's twin, asked for by the owner: a copy of `Blocks.EMERALD_BLOCK`'s properties (strength 5 and 6, metal sound, bit instrument, needs the right tool) with a red map colour to match its texture. Mined with an iron pickaxe or better (`mineable/pickaxe`, `needs_iron_tool`), a beacon base (`beacon_base_blocks`), in `blocks_motion_no_leaves` like every full block, drops itself (blown up, with vanilla's explosion survival chance, as the emerald block). 9 Wanderite craft one (shaped, building category) and one crafts back into 9 (shapeless), each unlocked by holding the other, as vanilla's emerald recipes are. In the Building Blocks tab after the emerald block. Its art is vanilla's emerald block (16x) and Faithful 32x's (32x), transposed onto the Wanderite's red ramp by the same script.

## Advancements

From `advancements.json` (`tools/advancements.py`), in the vanilla Adventure tab: **Off the Beaten Path** (first Wanderite in the inventory) and its child **Seen It All** (challenge, 100 xp), one criterion per site kind on the mod's `bubbas_wanderings:event` trigger. Two kinds also have their own task under Off the Beaten Path, on the same events: **I Spy** (`look_through`, `solved_look_through`: a look-through solved with the Spyglass) and **Well Wishes** (`wishing_well`, `solved_wishing_well`); they still count toward Seen It All. Every payout sends `solved_<kind>` to the players within `SOLVE_CREDIT_RANGE` (16) blocks of the site, so co-op solves count for everyone there. A new kind needs its criterion in `advancements.json`: the core test `solvesCountTowardTheChecklist` fails until the checklist names every kind. **Fellow Travelers** (goal, `bubbas_wanderings:fellow_travelers`, under vanilla's "What a Deal!"): trade with an Explorer, an Apothecary and a Drover. Reworked Mobs' "Open for Business" (trade at a trader post) counts any entity in `#bubbas_reworked_mobs:trader_post_traders`; Wanderings adds its three Visitors to that tag from its own jar.

## Numbers

Every number lives in `WanderingsTuning` (the new kinds' shapes too: `LILY_*`, `STEPPING_*`, `BENCH_*`, `PATTERN_*`, `CAVE_ROOM_*`, `RUNE_*`; surface weights total 20, water 2, cave 20). Each chunk tries for a surface site 1 in 150 times, for a water site 1 in 100 times (owner: water sites "can be a bit more often", since their placement is strict) and for a cave site 1 in 150 times: about one site every 200 blocks above ground and the same below, plus a water try every 160 blocks that builds only where still water and a high bank meet. New kinds share their layer's chance rather than adding to it: the kind weights below split each layer's chance. Moving the water kinds out made each other surface kind 1 in 1,500 chunks (was 1 in 1,800); lily dives and surface stepping stones went from 1 in 1,800 tries each to 1 in 200. That is about twice as rare as an upper fossil (1 in 64) and about 8 times as common as a village try.

<!-- report:bubbas_wanderings-density -->
How often a chunk tries for a site, next to vanilla structures and rare features (1 in N chunks).
Spacing: the typical distance between neighbours on a square grid, sqrt(N) chunks. A structure's row is its
most generous case, one attempt per region before biome checks; a site try can also fail to find a spot.
Ours: 12 columns per kind before falling back to another kind, rolled by weight.

| What | 1 in N chunks | Spacing (blocks) | Times as rare as a surface site |
|---|---|---|---|
| Surface site (ours) | 150 | 196 | x1.0 |
| Water site (ours, needs still water) | 100 | 160 | x0.7 |
| Cave site (ours) | 150 | 196 | x1.0 |
| Any site (ours) | 43 | 105 | x0.3 |
| Villages (attempt, spacing 34) | 1156 | 544 | x7.7 |
| Pillager outposts (attempt, spacing 32) | 1024 | 512 | x6.8 |
| Ruined portals (attempt, spacing 40) | 1600 | 640 | x10.7 |
| Shipwrecks (attempt, spacing 24) | 576 | 384 | x3.8 |
| Trail ruins (attempt, spacing 34) | 1156 | 544 | x7.7 |
| Trial chambers (attempt, spacing 34) | 1156 | 544 | x7.7 |
| Ancient cities (attempt, spacing 24) | 576 | 384 | x3.8 |
| Amethyst geode (rarity filter) | 24 | 78 | x0.2 |
| Fossil upper (rarity filter) | 64 | 128 | x0.4 |
| Desert well (rarity filter) | 1000 | 506 | x6.7 |


How each layer's chance is shared: the kind a chunk rolls first, by weight. A kind that finds no spot (a ring
outside its biomes, stones on broken ground) falls back to another kind of the same layer rolled by weight from those
left, so the mix stays near the weights. The water layer's kinds fall back only to each other, and most of its tries
find no still water, so it places far fewer sites than it tries.

| Kind | Surface weight | Surface: 1 in N chunks | Water weight | Water: 1 in N chunks | Cave weight | Cave: 1 in N chunks |
|---|---|---|---|---|---|---|
| Lone block | 3 | 1000 | - | - | 4 | 750 |
| Dig pattern | 2 | 1500 | - | - | 4 | 750 |
| Cold campfire | 2 | 1500 | - | - | 2 | 1500 |
| Mushroom ring | 2 | 1500 | - | - | 3 | 1000 |
| Flower ring | 2 | 1500 | - | - | - | - |
| Standing stones | 2 | 1500 | - | - | - | - |
| Trilithon | 1 | 3000 | - | - | - | - |
| Twin boulders | 2 | 1500 | - | - | - | - |
| Lily pad dive | - | - | 1 | 200 | - | - |
| Stepping stones | - | - | 1 | 200 | 2 | 1500 |
| Flower pots on a bench | 2 | 1500 | - | - | - | - |
| Complete the pattern | 2 | 1500 | - | - | 3 | 1000 |
| Rune pattern | - | - | - | - | 2 | 1500 |
<!-- /report:bubbas_wanderings-density -->

Structures (`python3 tools/report.py bubbas_wanderings structures`; spacing lives in each `structure_set` JSON, read by the report): one try per region, before each kind's ground rules.

| What | 1 in N chunks | Spacing (blocks) | x a surface site |
|---|---|---|---|
| Wishing wells (spacing 24, separation 8) | 576 | 384 | x3.8 |
| Flagpoles (spacing 7, separation 2) | 49 | 112 | x0.3 |
| Look-throughs (spacing 12, separation 5, villages excluded 8 chunks) | 144 | 192 | x1.0 |
| Surface site (ours) | 150 | 196 | x1.0 |
| Vanilla villages (spacing 34) | 1156 | 544 | x7.7 |
| Vanilla desert well (deserts only) | 1000 | 506 | x6.7 |

Last realized survey, before the 1-in-1,200 targets (seed 20261207, ±96 chunks, real biomes; it also prints each kind's success and density per biome): wishing wells 221 of 441 tries (50%, 1 in 162 chunks of land and sea; 1 in 81 to 130 in plains, meadows, forests and savannas), flagpoles 32 of 729 (4%, 1 in 1116), look-throughs 35 of 289 (12%, 1 in 1,189 at spacing 12; pumpkin in the start chunk, dry land only). Spacing is set by where a kind is densest, not by its world average: where the ground suits them most tries build (look-throughs 40 to 63% in plains), so a tight spacing packs open flat land. They gather where their ground is: wells on lowland plains and forests, flagpoles in hills and mountains, look-throughs on open land and coasts. A flagpole claims a summit only inside its own placement cell (`FlagpoleStructure.sameCell`, reading the set's spacing), so two tries never pole one peak. Ground height over those 37,249 chunks: 10% at y 62, median 67, 90% at 106, 99% at 128, max 185 (sea level 63); 12.4% of chunks reach y 100, so `FLAGPOLE_MIN_Y` puts flagpoles in the top eighth of the land.

## Compatibility

Bubba's mods are built and tested as one set (B22 oneModSet). Wanderings requires Totems & Artifacts, Reworked Mobs and Infused Gems (`fabric.mod.json` `depends`); the build compiles against Totems & Artifacts and Reworked Mobs, and every mod it requires (and theirs) is on the dev and test runtime (`specs/build.md`, "Our mods as dependencies").

| Mod | Adds | Status |
|---|---|---|
| Totems & Artifacts | Cave rune patterns and surface rune monoliths, carved and checked through its Chisel (with middle-click pick-block rune copy) and `api/RuneCarvings.CARVED`. Wanderings structures excluded from `Totem of Seeking` via `#c:hidden_from_locator_selection`. A Relic Map Shred among the Explorer's emerald sales. | built |
| Reworked Mobs | Its trader posts draw arrivals from the Visitors' pool (`api/TraderPostArrivals.CHOOSE_TYPE`); the Visitors count for "Open for Business". Inert resting undead beside flagpoles. Non-placeable offerings on Offering Pedestals use `Crypts` `GROUND` loot displays. Worldgen sites keep `CAIRN_MARGIN` (48 blocks) clear of Enderman Cairn candidates (`Endermen.nearCairnCandidate`). | built |
| Infused Gems | Four gem rows (effect, traveler's, fortune, volatile) among the Apothecary's Wanderite trades ([Wanderite trades](#wanderite-trades)). | built |

## Wandering Visitors

Three roaming specialists that share the vanilla Wandering Trader's spawn pool and visit Reworked Mobs' trader posts.

- **Shared spawn pool:** whenever a Wandering Trader spawns naturally (`mixin/WanderingTraderSpawnerMixin`, a `@WrapOperation` on the `EntityType.spawn` call in `WanderingTraderSpawner.spawn`), the pool rolls **40%** vanilla Wandering Trader, **20% Wandering Explorer**, **20% Wandering Apothecary**, **20% Wandering Drover** (`WanderingsTuning.POOL_*_WEIGHT`, out of 10). Vanilla then spawns its two llamas for whichever came. Trader post arrivals ask the same pool ([Compatibility](#compatibility)).
- **Wandering Explorer** (forest-green and gold): buys 2 of empty maps, filled maps, banners (white, black, red, blue) and compasses; sells one vanilla explorer map (monument, mansion, trial chambers or buried treasure: the first kind, in random order, with a structure in reach) and 3 of spyglass, compass, clock, bundle, lead, name tag, recovery compass and a Relic Map Shred (Totems & Artifacts).
- **Wandering Apothecary** (plum and brass): buys 2 kinds of reagent; sells 2 rare brewing ingredients (dragon's breath, glistering melon, magma cream, turtle scute, pufferfish, honeycomb, a brewing stand) and 2 ready-made splash or lingering potions.
- **Wandering Drover** (ochre and cream): buys 2 kinds of farm goods; sells 3 of lead, saddle, name tag, shears, axolotl and tadpole buckets, armadillo scutes, sniffer egg and sweet berries.
- **Prices (owner):** a Wanderer never pays more or charges less than a villager or the vanilla Wandering Trader does for the same thing, and rarer goods cost more.

| Trade | Wanderer | Vanilla |
|---|---|---|
| Buys wool | 18 for 1 emerald | Shepherd 18 for 1 |
| Buys leather | 6 for 1 | Leatherworker 6 for 1 |
| Buys feathers | 24 for 1 | Fletcher 24 for 1 |
| Buys rabbit's foot | 2 for 1 | Cleric 2 for 1 |
| Buys compass | 1 for 1 | Cartographer 1 for 1 |
| Buys a banner | 1 for 1 (6 wool and a stick) | Shepherd, 6 wool: a third of an emerald |
| Buys a filled map | 1 for 3 | none |
| Sells lead | 6 emeralds | Wandering Trader 6 |
| Sells name tag | 20 | Librarian 20 |
| Sells clock | 5 | Librarian 5 |
| Sells saddle | 8 | Leatherworker 6 |
| Sells shears | 3 | Shepherd 2 |
| Sells explorer map | 12 to 16 and a compass | Cartographer 12 to 14 and a compass |
| Sells Relic Map Shred | 9 | Cartographer (Totems) 4 to 6 |

Goods no villager trades (honeycomb 4 for 1, hay bales 3 for 1, eggs 16 for 1, spider eyes 12 for 1, glow ink 6 for 1, slime 6 for 1, blaze powder 4 for 1, fermented spider eyes 3 for 1, phantom membranes 2 for 1, ghast tear 1 for 2) each pay 1 emerald a trade, the ghast tear 2.

- **Code:** `wanderer/`: `Wanderers` (registration, spawn eggs after the Wandering Trader's, the pool), `WandererNpc` (base: its own `updateTrades`), `WanderingExplorer`, `WanderingApothecary`, `WanderingDrover`. Client: `client/wanderer/WandererRenderer` (vanilla's renderer, reskinned). Skins and eggs: `tools/wanderer-textures.py` recolours the vanilla Wandering Trader (16x) and Faithful 32x's (32x).
- **Ids:** `bubbas_wanderings:wandering_explorer`, `wandering_apothecary`, `wandering_drover` and their `_spawn_egg`s.

## Wanderite trades

Each trader shows **3 Wanderite trades per visit** (`WANDERITE_TRADES_PER_VISIT`), drawn without repeats from its rows (each disc, trim or horn is its own row, so a trader can show three different discs), after its normal emerald trades, which are untouched. The goods are rare or impossible to get any other way, and nice rather than powerful. Nothing already common in chests (diamond horse armor, Heart of the Sea, pottery sherds) and no finished Relic Maps.

<!-- numbers: WanderingsTuning PRICE_*, USES_*, WANDERITE_TRADES_PER_VISIT -->
| Trader | Sells for Wanderite | Price | Uses | Normal way to get it |
|---|---|---|---|---|
| Wandering Trader | A rare music disc: Pigstep, Otherside, Relic, 5, Precipice, Creator or Creator (Music Box) (7 rows) | 4 | 1 | Bastion chests, dungeons, trail ruin brushing, ancient city fragments, trial vaults |
| Explorer | A rare armor trim template: Silence, Ward, Eye, Vex, Wild, Coast, Spire or Wayfinder (8 rows) | 4 (Silence 6) | 1 | Silence is about 1 in 80 ancient city chests |
| Apothecary | Potion of Luck | 2 | 2 | Cannot be brewed in survival |
| Apothecary | Enchanted Golden Apple | 6 | 1 | Chests only; uncraftable |
| Apothecary | A rare effect gem (Infused Gems) | 3 | 1 | Gem loot |
| Apothecary | A traveler's, fortune, or volatile gem (3 rows, Infused Gems) | 4 | 1 | Gem loot |
| Drover | A blue axolotl in a bucket | 3 | 1 | 1 in 1,200 axolotl breeds |
| Drover | A screaming goat's horn: Admire, Call, Yearn or Dream (4 rows) | 2 | 1 | Only from screaming goats (2% of goats) ramming a tree or ore |
| Drover | A sniffer egg | 2 | 2 | Brushing warm ocean ruins |

Next to vanilla: the vanilla Wandering Trader's own sets are 2 buying, 2 uncommon and 5 common trades (9), 1 to 5 uses each; ours add 3, so a vanilla trader shows 12. One Wanderite is roughly 5 to 10 minutes of exploring on foot (a guess, judged in play), so a disc is about 20 to 40 minutes and Silence 30 to 60. The same goods for emeralds elsewhere: the Drover's sniffer egg costs 28 emeralds and its plain axolotl bucket 9; the tier keeps the rule that rarer costs more (Silence and the golden apple cost the most).

- **Vanilla's trade data.** Every row is a vanilla `villager_trade` (`data/bubbas_wanderings/villager_trade/wanderite/<row>.json`), each trader's rows a `villager_trade` tag (`tags/villager_trade/wanderite/<trader>.json`), and each trader a vanilla `trade_set` (`trade_set/wanderite/<entity namespace>/<entity path>.json`: amount 3, no duplicates, its own random sequence), the shape of vanilla's `trade_set/wandering_trader/*`. A datapack can change any row, price or count.
- **One hook for all four traders:** `mixin/AbstractVillagerMixin`, right after `AbstractVillager.getOffers` first fills a trader's offers (`updateTrades`), adds the trade set named after the trader's entity type, through vanilla's own `addOffersFromTradeSet`. It runs for any `WanderingTrader` (the Visitors fill their emerald trades in their own `updateTrades`, so a hook in `WanderingTrader.updateTrades` would miss them); a type with no set gets nothing (vanilla logs a debug line). Any modded wandering trader gets a tier by adding `trade_set/wanderite/<its namespace>/<its path>.json`.
- **Numbers from one place:** the JSON is written by datagen (`trade/WanderiteTradeData`, `./gradlew :bubbas_wanderings:runDatagen`, about 40 s) from `trade/WanderiteTrades` and `WanderingsTuning` into `src/main/generated` (committed). Change a number in `WanderingsTuning`, run datagen, commit both.
- **Components:** the Luck potion is `minecraft:potion` with `potion_contents` `minecraft:luck`; the axolotl bucket carries `minecraft:axolotl/variant` `blue` (vanilla applies it when the bucket is emptied); goat horns carry `minecraft:instrument` `minecraft:admire_goat_horn` and so on (26.3's sound variants 4 to 7, the screaming ones).
- **The effect gems:** `effect_gem.json` (3 Wanderite, rare roll), `traveler_gem.json` (4 Wanderite, Speed/Jump/Feather Falling/Swift Sneak), `fortune_gem.json` (4 Wanderite, Looting/Fortune/Luck of the Sea), and `volatile_gem.json` (4 Wanderite, volatile variant) give `bubbas_infused_gems:gem` through its `random_gem` modifier. Datagen writes them as plain JSON (Infused Gems isn't on this mod's compile classpath), price and uses still from `WanderingsTuning`. The Apothecary's tag lists them with `required: false` only because datagen's own registry check can't see trades written as plain JSON; in play the files are always there.

## Kinds still to build

Parked / backlogged by the owner: blocked spring / dry basin (backlogged), ocean Wanderite / sunken reef (backlogged, pending ocean progression review), wayside shelter (possible idea, not as proposed), canopy vine-swing perch (possible idea, tricky placement), glow lichen ceiling constellations (super large, may not fit great).

Dropped by the owner: item frames, target blocks, polished stone in caves, counting or breaking flowers in order, a gap in a treeline, desert wells and abandoned camps (vanilla has both), a fairy ring around a giant mushroom, waterfall plunges (vanilla rivers make waterfalls hard to build), anything in the Nether (Wanderite is an Overworld thing), keyhole tunnel look-through, flower trail, and any finding helpers for Wanderite.

## Not vanilla, and why

- **Rings ride vanilla's player location check** (mixin on `ServerPlayer.doTick` at the `location` trigger) rather than a site-side search for players: sites don't tick, so the only cheap question is "is this player standing in a site?", asked where vanilla already asks it once a second for every player.
- **The solve tune is a short list of notes played from a level tick**, not scheduled block ticks: no block there owns it. It holds only notes still due (four per solve, gone within a second) and is dropped when the server stops.
- **The check hooks `ServerLevel.sendBlockUpdated`** (mixin), not Fabric's events. `PlayerBlockBreakEvents` misses everything that isn't a player's hand, and campfires lit by fire arrows send no game event (`CampfireBlock.onProjectileHit` sets the block silently). One hook on the change itself covers every cause, and costs one chunk-attachment lookup per change.
- **Chunk chance in Java, not a `rarity_filter`:** the number lives in `WanderingsTuning` with the rest (the spider-nest pattern).
- **`AbstractVillagerMixin` on `getOffers`:** vanilla offers no hook between a wandering trader's offers being filled and shown, and Fabric's `TradeOfferHelper` only covers villager professions and the vanilla trader's own sets, not the Visitors (subclasses with their own `updateTrades`). The trades themselves are vanilla's data types, loaded and rolled by vanilla code.
- **The spawn pool's `WanderingTraderSpawnerMixin`** (a `@WrapOperation`, so other mods can wrap the same call): vanilla's spawner spawns one hard-coded type.
- **Lily dives ride vanilla's water entry** (mixin at `Entity.updateFluidInteraction`'s `resetFallDistance` call): the fall distance only exists until that call clears it, and there is no event for entering water.
- **Rune patterns listen to Totems & Artifacts' `RuneCarvings.CARVED`** (a Fabric event in its `api` package): carvings are chunk data, not block changes, so `sendBlockUpdated` never sees them.
- **The solved runes' vanish is a short list ticked per level** (like the solve tune), cleared at once if the server stops so no rune stays lit.
- **Well detection by a `WaterFluid.entityInside` mixin:** vanilla has no "item entered water" event; `entityInside` is vanilla's own per-block fluid contact call, so the check costs nothing when no item is in water and needs no scan or timer. A companion `Biome.shouldFreeze` mixin (`BiomeFreezeMixin`) keeps well shaft water liquid during worldgen and snowfall in snowy biomes.
- **Look check on the location trigger** (already hooked for the rings): a per-tick scoping check would cost 20 times as much for no gain. The raycast is vanilla's `ClipContext` block clip.
- **Look-through starts at its pumpkin:** `ChunkGenerator.createReferences` links a structure start only to chunks within 8 of it, so the arch stays within 7 chunks of the pumpkin's start chunk, capping the distance at 120; starting at the pumpkin lets vanilla's `random_spread` separation space pumpkins out. The peak variant keeps its pumpkin within 7 chunks of the start for the same reason.
- **Summit climb and sightline in `Plans`:** vanilla has no "find the local top" or "line of sight over terrain" search; structures that care about ground (the desert well, jigsaw villages) sample `getBaseHeight` the same way, and `Plans.sightline` samples noise heights and biomes along the line.
- **Prior art:** `tools/prior-art.py "korok hidden puzzles exploration collectibles"` found nothing for 26.3.

## Builder's choices

- Lone blocks: sandstone in green or snowy places and in caves, packed ice on warm sand and in caves; mossy cobblestone stays the most common.
- Lily dive counts a landing anywhere in the 3 by 3 middle, from a fall of 3 or more (a 4-block bank gives about 4).
- Stepping stones go every other block, so a missing one leaves a 3-block water gap; the gap's stone is sunk one block, visible under the water as a hint. In deepslate or stone they need that stone (Silk Touch or smelting the cobbled kind), like twin boulders' stone.
- The bench is upside-down stairs (legs outward) with top slabs between, so pots sit flush; its wood follows the biome. Any matching plant counts, not only the majority one.
- Patterns are as subtle as the dig X (owner): one ground block in a sparse diamond or plus, never a two-block checker.
- Rune patterns only on light natural stone: on deepslate the carvings were invisible in the survey shot. The match is read from a twin cell (no stored rune), so recarving that twin changes the answer, as with twin boulders.
- Fairy rings are radius 2 (12 plants), one plant kind per ring; mushrooms above ground stand on podzol so daylight doesn't pop them, and since every mushroom in the ring sees more than 4 of its kind, vanilla's mushroom spreading leaves the ring alone.
- Standing on the middle's centre block is enough: a ring with mushrooms broken still pays, so nothing done to the ring can lock it.
- The standing stones' fallen pillar falls inwards (keeps the site inside its chunk); only a cardinal pillar falls, so its blocks lie in a straight row.
- Twin boulders must match exactly (mossy cobblestone for mossy cobblestone); stone in a boulder means smelting cobblestone, which is the puzzle's one bit of work.
- The Block of Wanderite's map colour is red, not the emerald's green.
- The tuning class is `WanderingsTuning`, not the scaffold's `BubbasWanderingsTuning`.
- Wishing wells skip deserts (vanilla's desert well lives there) and never sit on water; 7 in 10 keep a frame in the biome's wood.
- Any lantern solves a flagpole (`#minecraft:lanterns`); the Wanderite appears on top of the pole. Half try a peak look-through, but few summits are flat enough (2 to 4 of 32 in the survey).
- Look-through arches are 65% big (3 by 3 opening) and 35% small (1 by 2). The sightline never crosses forest biomes or runs more than 20 degrees off the arch's facing. The pumpkin's spot counts, not the pumpkin, so taking it never makes the site unsolvable.
- Wanderite trade uses: 1 for one-of-a-kind goods (a disc, a trim, which smithing duplicates, a horn, the golden apple, a gem, the blue axolotl, which breeds true half the time); 2 for the sniffer egg (two make a breeding pair) and for Luck (one bottle is 5 minutes). Wandering traders never restock, so this is per visit.
- The Wanderite tier comes last in the list, after the emerald trades, as higher villager levels do.
- The effect gem is a rare-loot gem (Infused Gems' `loot_table/gems/rare` roll), not hard or ominous: 3 Wanderite shouldn't beat ancient city loot.
- Wanderite trades give vanilla's default trade XP and no reputation discount (wandering traders have no gossip).

## Milestone test objectives

Core (`BubbasWanderingsCoreGameTest`, bodies in `SitesGameTest`): each kind pays once when solved, can be retried after a wrong move, and never pays twice. Worldgen builds a lone block and a campfire on a hilltop, refuses a campfire on flat ground, lays a full X on flat dirt, and builds standing stones (gap open), a trilithon (lintel down) and twin boulders (twin block present, gap empty) on flat grass, and a flower ring of one flower in plains but not in a desert. Rings are solved through the real player tick. The Block of Wanderite crafts both ways and shares the emerald block's tags, hardness and drop. Also `lilyDivePaysOnce` (a 1-block drop into the middle and a long dive outside the ring pay nothing; a long dive into the middle pays once; again pays nothing), `steppingStonesPayOnce`, `flowerPotsPayOnce` (pots filled and emptied the way a player does), `patternPaysOnce`, `campfireInCaveRoom` (worldgen in a built stone room), `runePatternPaysOnce` (worldgen on a room wall; the real Chisel cycles wrong runes first, clearing the blank with None pays nothing, the right one (picked) pays once, the runes glow, and are gone after the glow). Milestone (`BubbasWanderingsMilestoneGameTest`): `everyBiomeConsidered` (each biome-tagged site's list plus its left-out list, each with a reason, names every Overworld biome: a new biome in a port fails it), `woodAndFlowersFollowTheBiome`, `surfacePlacesWaterKinds` (stepping stones across a pond with one sunk; no lily dive by flat banks, by a sand bar and gentle river-mouth shore that reaches dive height only 7 blocks out, by a tree or a plank tower, by a cliff a block too far back or a bank a block too low, or with the cliff in place but the area made ocean; then a ring under a cliff 4 high a sprint-jump away, and over 20 rolls every ring keeps at least 8 pads and some miss pads), `sitesKeepOutOfStructures` (a monster camp started in the chunk: no campfire or lone block on the hilltop inside it, clear high above it; with the camp gone the hilltop takes the campfire), `surfacePlacesBenchAndPattern`. Client part `sites`: every kind, including lily dive, stepping stones (surface and cave), benches (plains, taiga), patterns (grass, sand, cave), packed ice and sandstone lone blocks, a cave-room campfire and two rune patterns. Still to test: cave placement (ledge, tip, mouth, floor X) in a built cave.

Structures:

- Core: `wishingWellPaysOnce` (a stick pays nothing; 3 nuggets pay 1 and 2 come back; another pays nothing more), `flagpolePaysOnce` (a torch does nothing, a lantern pays, a soul lantern pays nothing more), `lookThroughPaysOnce` (nothing without a spyglass, at 10 degrees off, standing past the arch or with dirt in the line; then it pays once).
- Milestone (`StructuresMilestoneGameTest`): `lookThroughPlaced` (`/place structure` far out: distance in range, pumpkin present, opening clear, clip clear, pumpkin facing the arch), `wishingWellBuilt` (shaft dry above, water exactly 2 deep, rim, a dropped nugget pays), `flagpoleBuilt` (placement refused in the flat test world; the piece on a platform: walls, lantern, site).
- Unit (`PlansTest`): summits found on a cone, climbed to the higher top nearby, found from a mountain's flank, none past the climb, below min Y or under water; look-throughs on flat land (in range, facing the pumpkin, within the skew), the pumpkin always in its start chunk and the arch within 7 chunks over 400 starts, neighbouring cells' pumpkins at least the separation apart, none across a ridge, never a pumpkin out over the sea on a coast (a start chunk at sea plans none), a peak view down a mountain with a flat top.
- Client parts `structures` and `structuresnatural` (`specs/quality.md`).

The whole set's tick budget lives here because Wanderings' test game loads the most of the set: milestone `BusySceneGameTest.busySceneStaysInBudget` and report `BusySceneReports.busyScene` (`specs/quality.md` "Tick budget").

Trades and Visitors:

- Core (`BubbasWanderingsCoreGameTest.vanillaTraderShowsThreeWanderiteTrades`, body in `TradesGameTest`): a vanilla Wandering Trader gets exactly 3 Wanderite offers, all different discs from its rows at the tuned price and uses; its 9 emerald offers are all there; emeralds don't buy a Wanderite trade, Wanderite does (64 becomes 60), and the trade is then out of stock.
- Milestone (`WanderersMilestoneGameTest`): the Explorer shows 3 different trims, the Drover 3 different rows (a blue axolotl bucket, screaming horns only), the Apothecary 3, each with its emerald trades intact; Reworked Mobs' `TraderPostArrivals.chooseType` draws all four traders. `WandererGameTest`: the pool draws all four, the vanilla trader near 40%, and each Visitor has its emerald trades.
- Client parts: `wanderers` (the four side by side), `wanderitetrades` (each trader's trade screen scrolled to its Wanderite trades, the last one hovered; the vanilla trader's at 16x and 32x).

## Open

- Real-world mix (before the water layer; not re-surveyed): in the `sitesnatural` survey (seed 20261207, 1089 chunks around spawn, surface + cave) 64 sites came up, about 1 in 17 chunks against the 1 in 12.5 planned (oceans and broken ground refuse many kinds). Lone block 11+8, dig 1+2, campfire 1+2, mushroom ring 3+2, flower ring 3+0, standing stones 8+0, trilithon 3+0, twin boulders 5+0, lily dive 2+0, stepping stones 1+0, flower pots 1+0, pattern 5+2, rune pattern 0+4. Water kinds are rare because few chunks hold the right water; if play shows too few of a kind, raise its weight or column tries.
- Density (owner, 2026-12-07): small sites 1 in 150 chunks on the surface and in caves, water sites 1 in 100; wishing wells, flagpoles and look-throughs each about 1 in 1,200 chunks realized (spacing set from measured success rates: wells 50% of tries, flagpoles 4%, look-throughs 12%; re-survey with `structuresnatural`).
- Mod icon: none yet (it must be made by a person, B14).
