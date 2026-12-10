<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: how it's built (target world, jobs, commands, cost)

Part of the [Reworked Mobs: endermen spec](README.md).

**No new entity type, no new blocks (B15).**
- Every enderman created in the overworld becomes a caretaker through `mixin/EndermanMixin`: vanilla's `EndermanTakeBlockGoal` and `EndermanLeaveBlockGoal` are removed and `EndermanJobGoal` (priority 6) is added.
- Nether and End endermen (created in those levels) stay vanilla (*builder's choice*: the target world is overworld terrain). One that walks through a portal is a new entity there and vanilla; it becomes a caretaker again if it comes back.
- Water weakness, eye-contact anger, daylight teleporting, attacks and drops stay vanilla.
- Code: `enderman/` package; every number in `EndermanTuning`.

## The target world (`TargetWorld`, `TerrainOracle`, `TerrainKinds`)

What endermen think belongs at a block: a cairn's design where a cairn site covers it, else natural terrain as first generated. Never stored.
- **Natural terrain** is regenerated per chunk from the seed by running the world's own generator into a scratch `ProtoChunk`:
  - biomes (`chunk.fillBiomes(new CachedChunkBiomeResolver(...))` over a caching noise resolver, per block in 26.4), then `NoiseBasedChunkGenerator.buildTerrain` (noise fill with aquifers, surface rules, carvers);
  - structures' terrain adaptation (the "beard" around villages and the like) is reproduced: the structure starts referenced by the real chunk are handed to the generator. They're read on the main thread only from start chunks already loaded (`getChunk(..., STRUCTURE_STARTS, false)`, as `CampSites.register` does); a start chunk that isn't loaded is fetched with `getChunkFuture`, called from a background thread so the main thread never waits, and the chunk is regenerated once it arrives;
  - superflat worlds use their layer column; other generators have no target (endermen leave terrain alone).
- Runs on one low-priority worker thread (`brm-target-world`) and never blocks the server: a lookup in a chunk that isn't ready yet answers "no opinion" and queues it. Per-level LRU cache of 96 chunks (~50-100 KB each).
- **Not reproducible:** features (trees, ores, flowers, lakes, geodes...) and structures. So the rules (E1) only revert terrain materials, and every structure piece's box (+2 blocks) is left alone.
- **Kinds of block (E1):**
  - terrain **families** are freely reverted: soil (dirt, grass, podzol, mycelium, coarse/rooted dirt, dirt path); stone (stone, cobblestone, mossy cobblestone, andesite, diorite, granite, tuff, calcite, smooth stone); deepslate and cobbled deepslate; sand and sandstone; red sand and red sandstone; gravel; clay; mud; snow block; terracotta;
  - other **natural** blocks (logs, leaves, flowers, ores, ice, pumpkins, melons, mushrooms, moss, bedrock, obsidian...) are never touched unless a nearby cairn wants exactly that block;
  - everything else is **unnatural** (planks, glass, bricks, End blocks...).
- **Liftable at all** (repair pickups): in the block tag `#bubbas_reworked_mobs:caretaker_liftable` (vanilla's `#enderman_holdable`, dirt, sand, overworld and Nether base stones, terracotta, nylium, snow, gravel, clay, cobblestone kinds, sandstone and red sandstone); no block entity (chests, sleepers, loot displays are safe), no fluid, breakable, not wither/dragon-immune. So of the unnatural blocks only a few in the tag (TNT, carved pumpkins, Nether stone, nylium) can be taken, at 5 % each time an enderman finds one where it doesn't belong.

## Caretakers leave builds alone (owner)

- Terrain mending lifts only natural terrain: the `caretaker_liftable` tag above, never anything with a block entity.
- **No beacon exception (owner, 2026-11-24):** beacon bases get no extra protection from endermen. Don't build near a cairn or they may take your stuff.
- Clearing a cairn's footprint keeps the broader rule (`TerrainKinds.clearable`: holdable or a full cube, never a block entity), so trees and player blocks in the cairn's way still go.

## Jobs (`EndermanJobGoal`, `EndermanWork`)

What a caretaker does; its states, limits, player-action table and can't-get-there rules are in [the caretaker's mind](minds.md). Off while angry, riding, or when `mobGriefing` is off (vanilla's rule for enderman blocks).
- **Empty-handed (repair):** every 20-30 ticks it checks every column within 5 blocks, then 16 random columns within 12. Each column is read from its real top (the motion-blocking heightmap, ignoring leaves; at most 8 above the original ground) down to one below the original ground, so end rods and flowers lying on the ground are seen. It takes:
  - terrain-family blocks where the target is air (piles, pillars, a dirt house);
  - a block of a different family on the top layer (sand where grass was; not next to water);
  - anything in the way of a cairn's design (grass where its footing goes, a tree in its way);
  - blocks a nearby unfinished cairn wants (a stray poppy for a poppy offering, a player's end stone; see [builders set blocks down](spawning.md#builders-set-blocks-down) for when);
  - liftable unnatural blocks near or above the original ground, with an open face, at 5 %.
  - Farmland where the original block is soil: it walks onto it and jumps until it breaks back to dirt (vanilla trampling, the owner's example).
- **Carrying:** it looks for a spot that needs its block:
  - a missing block of its home cairn (from anywhere loaded: one knocked far off by a teleport still brings its block back) or a cairn within 48, nearest first (lowest placeable first);
  - else a remembered hole within 32 that its block fills ([fillers](spawning.md#fillers-bring-whats-missing-owner-more-endermen-to-spawn-naturally-already-having-missing-from-natural-generation-blocks-predetermined-by-whats-missing-not-just-for-cairns-but-for-more-of-the-surrounding-area));
  - else a hole within 5 (all columns) or 16 (16 random columns): air above a sturdy floor, at most 12 below the original surface, whose original block is in the carried block's family. It puts the original block back (cobblestone fills a stone hole with stone; dirt fills a grass hole with grass);
  - nothing needs it: a cairn block is set down by its cairn ([builders set blocks down](spawning.md#builders-set-blocks-down), "Leftover blocks"); with nowhere to set it down, or any other block, it holds it for 10 s and then leaves with it ("Leaving with a block", same section).
- **Getting there:** it walks, one path per try. Farther than 20 blocks, or stuck, it teleports to a free standing spot within reach (4 blocks from its eyes), searched up to 3 blocks to each side and 3 above the job (`STAND_SEARCH`), so it can stand on the cairn or a tree's canopy for high blocks. With no such spot it gives that spot up for 60 s rather than teleport blind (owner playtest, 2026-11-25), and its block goes elsewhere. A job not done in 30 s is dropped the same way (the block is kept). Details: [the caretaker's mind](minds.md#states-the-phases-builder-in-words). Objective, no test yet: a clearer reaches and removes leaves inside a canopy over the cairn.
- **Leaving by day (owner):** in daylight a caretaker under open sky vanishes in portal particles, on average after about 20 s (1 in 400 per tick, `DAY_LEAVE_ONE_IN`), carried block and all. Name-tagged, angry, ridden or leashed ones stay. Persistence alone does not keep one (`cairn builders` builders are persistent and still leave). Off on the game test server.
- **Despawning:** a caretaker carrying a block still despawns (vanilla keeps every block-carrying enderman forever), so a block it couldn't place vanishes with it.
- **Errands (owner: "should endermen occasionally pick up a new task? I think yes"):** an empty-handed caretaker with nothing to do near it (including one whose vigil just ended) has a 1-in-4 chance per look round to check round a random land spot (vanilla's `LandRandomPos`) at least 12 blocks off and at most 32 along each axis for something to take or farmland to trample, and goes there if it finds any. It never roams without a job.
- **Where they work (owner):** return to nature is relative to the enderman: it judges blocks around wherever it stands, so one pushed off its cairn onto farmland or a path restores that. Nothing guarantees it notices anything: every column within 5 blocks is checked each time, farther ones (to 12) only by a few random samples.

## Commands (ops)

- `/bubbas_reworked_mobs cairn locate`: the nearest site within 1024, its progress and pointer.
- `cairn build`: puts up the nearest site's whole design, within 128.
- `cairn here [seed]`: adds a site at the player's feet, saved with the world, and builds it (for previews).
- `cairn builders`: one persistent enderman per missing block of the nearest site within 64 (at most 12, in build order), each carrying its block. A carried block is only delivered to a spot that wants exactly that block and touches something already standing, so builders carrying later blocks set them down until the lower ones are in. Natural builders follow the same rule one at a time (`nextUnclaimed`).

## Cost (measured in the cloud container; the owner's PC is faster)

- **Target world:** one regenerated chunk takes ~50 ms on the worker thread (biomes ~5, terrain ~45), once per chunk while it stays in the 96-chunk cache. Nothing on the main thread except reading the chunk's loaded structure starts (never loading one). An enderman working one area keeps hitting the same few chunks.
- **Accuracy** against a real world (seed 20261116, 25 chunks around spawn, 24 blocks below to 2 above the surface): solid/air agree 94 % (the rest: trees and plants), same block 82 % (ores, granite/diorite blobs, grass plants, snow layers). **An untouched world gave endermen 0 blocks to take, 0 farmland and 0 holes in 6400 columns** (no false repairs).
- **Per enderman:** a job search every 20-30 ticks while idle: ~137 columns (all 121 within 5, 16 random), about 2 block reads each for untouched ground, plus a pass over nearby sites' designs (~40-110 reads each). Walking is vanilla pathfinding.
- **Per site:** every 5 s while a player is within 96: one entity box query (64 blocks), one pass over its design (~40-110 reads), and when it spawns up to 8 column probes of up to 13 reads.
