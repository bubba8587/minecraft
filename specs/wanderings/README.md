<!-- dte:B15,B16 -->
# Bubba's Wanderings (spec)

**Status: started.** Mod id `bubbas_wanderings`; "Bubba's Wanderings" is a working name. Player pages: `player-docs/Projects/Bubba's Wanderings/` (an overview, Puzzle Sites, a page per site kind, Wanderite, Block of Wanderite). Small puzzles all over the world, above ground and in caves, in the spirit of Breath of the Wild's Koroks: notice something odd, put it right, and a **Wanderite** pops out. Wanderite is a currency for a top trade tier at the Wandering Trader and the three Wandering Visitors ([Wandering Visitors](../wanderers.md)). That tier is designed, not built ([Wanderite trades](#wanderite-trades)).

## Owner's rules

- **Dense, tiny, about noticing** (owner): many small sites, each a few blocks, above and below ground, rewarding a player who spots something out of place.
- **Natural vanilla blocks only** (owner; B15 fewNewBlocks): no polished stone in caves, no item frames, no target blocks, no new blocks. Flower pots on a little wooden bench are "pushing it" but allowed, since villagers use them.
- **Every puzzle can be retried** (owner): a site checks only the current state of its blocks, nothing gets used up, and any block of the right kind counts. Puzzles that a wrong move ruins for good (breaking flowers in order, say) are out.
- **No crazy systems** (owner): one small shared system for every kind.
- **Wanderite trade tier** at all four traders: the vanilla Wandering Trader, Explorer, Apothecary and Drover (see [Wanderite trades](#wanderite-trades)).

## How it works

### Sites

A **site** is one puzzle placed by worldgen. It is recorded on its chunk (a saved chunk attachment, `ModAttachments.SITES`) as its kind, the block whose state solves it, an optional second block it reads (the bottom of a rebuilt column, or a twin boulder's matching block), and whether it has paid.

- **The check:** every block change on the server (`ServerLevel.sendBlockUpdated`, which every `setBlock` that clients should see goes through) looks up the sites on that block's chunk. An unsolved site that watches that block (its own block, or any block of its column for standing stones and trilithons) and is now solved is marked solved and pays. Nothing scans or ticks. Hands, fire arrows, explosions and pistons all count, because only the result matters. Spectators never solve a ring.
- **The ring check:** fairy rings are solved by a player, not a block. Vanilla's once-a-second player location check (the advancement `location` trigger in `ServerPlayer.doTick`) also looks up the sites on the chunk under the player; a player (not a spectator) with their feet in a ring's middle block, or one above it mid-jump, solves it. One attachment lookup per player per second.
- **Paying:** one Wanderite pops up out of the site's block (above it, for a campfire and for anything put back: a pillar, a lintel, a boulder block), with a short rising tune of four note block chimes three ticks apart (the last doubled by a bell), and a burst of happy-villager (24), end rod (8, drifting) and wax (8) sparkles; the tune is note block volume, heard about 16 blocks out. A solved site never pays again.

| Kind | What's there | Solved when | Retry |
|---|---|---|---|
| **Lone block** | One mossy cobblestone where it doesn't belong: on a hilltop, a ledge or a tree top, or in a cave on a ledge or a stalagmite tip | its block is broken (anything replaceable there: air, water, a plant) | breaking a neighbour does nothing; it's still there to break |
| **Dig pattern** | An X of 9 ground blocks (arms of 2) on flat grass, dirt or sand: coarse dirt, podzol, packed mud or gravel (gravel or coarse dirt on sand). In caves: gravel, coarse dirt or packed mud on a flat floor of stone or dirt | the centre block is dug out | dig a wrong arm and nothing happens; fill it with anything and keep going |
| **Cold campfire** | An unlit campfire on a lonely hilltop, or in a cave mouth with open sky a few steps away | a campfire there is lit (flint and steel, fire charge, fire arrow, or placing a new lit one) | break it and any campfire put back there counts |
| **Mushroom ring** | A ring of 12 small mushrooms of one kind (brown or red) around a 3 by 3 middle, on flat ground. Above ground only in forests, taigas, swamps and mushroom fields (biome tag `has_mushroom_ring`: forest, birch, old growth birch, dark and dappled forests, `#is_taiga`, swamp, mushroom fields), each mushroom on podzol (left as it is on mycelium or another block that lets mushrooms grow in light) so it survives daylight, a dark ring in the grass. In caves on a flat floor | a player stands on the centre block of the middle | standing anywhere else does nothing; breaking or replanting mushrooms changes nothing |
| **Flower ring** | The same ring of one flower (dandelion, poppy, oxeye daisy, cornflower, azure bluet or allium) on flat grass in plains, sunflower plains, meadows and flower forests (`has_flower_ring`) | a player stands in the middle | the same |
| **Standing stones** | Eight pillars of stone, mossy cobblestone and cobblestone, all 2 or 3 tall, in a ring 3 out (cardinal points and the diagonals 2 out), each on its own ground within a block of the middle's. One cardinal pillar has fallen inwards: its blocks lie in a row from its gap | the gap's column is stone, cobblestone or mossy cobblestone (tag `standing_stones`) from the ground up to the ring's height | any wrong block in the column can come out again; the check reads the whole column after every change |
| **Trilithon** | Two pillars 3 tall a block apart on flat ground; their lintel lies on the ground 2 blocks to one side as three blocks or three slabs | a standing stone or a stone, cobblestone or mossy cobblestone slab (tag `lintel_stones`) bridges their tops: in the top row between them, or the block above it | a wrong block there comes out again |
| **Twin boulders** | Two identical boulders a block apart on flat ground, each a 2 by 2 of mossy cobblestone, cobblestone and stone with one block on top; one is missing a block its twin has | the gap holds the same block as its twin's | a wrong block comes out again; mining the twin's block doesn't count, nor does leaving both empty |

### Where sites go

Two worldgen features, in every Overworld biome: `surface_site` (step `top_layer_modification`, after trees and snow) and `cave_site` (`underground_decoration`). Each chunk rolls its chance, then rolls a kind by weight, tries a few random columns for it and falls back to the other kinds, each fallback rolled by weight from those left, so a chunk that rolled a site nearly always gets one. Columns stay far enough inside the chunk that the whole site stays in it (an X's arms, a ring's radius).

- **Hilltop:** the eight points 5 blocks out (no leaves) are all no higher, and the lowest is at least 2 below.
- **Ledge:** a neighbouring column drops at least 3. In caves: three blocks of air straight down beside the floor.
- **Cave floor:** two air blocks over a full block or a stalagmite (any `SpeleothemBlock`) tip, from 3 under the surface to the bottom of the world.
- **Cave mouth:** a covered floor with air in a straight line to a column open to the sky at the floor's height, within 5 blocks.
- **Flat ground** (rings, trilithons, boulders): every block of the site stands on natural ground (grass, dirt, sand or stone) at the middle's height, with nothing but air or plants above. Standing stones and fallen blocks may sit a block higher or lower. Grass and flowers where a block goes come off.
- **Surface only:** flower rings, standing stones, trilithons and twin boulders. **Above and below:** lone blocks, dig patterns, campfires and mushroom rings.

## Wanderite

An item (`bubbas_wanderings:wanderite`, uncommon rarity), in the Ingredients tab after the emerald. Its art is vanilla's emerald (16x) and Faithful 32x's emerald (32x) laid on its side (light still from the top left), one pixel shorter, and recoloured onto a red ramp by `tools-local/make_wanderite_textures.py` (`--ramp turquoise|jade|amber` makes the other candidate colours).

## Block of Wanderite

`bubbas_wanderings:wanderite_block`, the emerald block's twin, asked for by the owner: a copy of `Blocks.EMERALD_BLOCK`'s properties (strength 5 and 6, metal sound, bit instrument, needs the right tool) with a red map colour to match its texture. Mined with an iron pickaxe or better (`mineable/pickaxe`, `needs_iron_tool`), a beacon base (`beacon_base_blocks`), in `blocks_motion_no_leaves` like every full block, drops itself (blown up, with vanilla's explosion survival chance, as the emerald block). 9 Wanderite craft one (shaped, building category) and one crafts back into 9 (shapeless), each unlocked by holding the other, as vanilla's emerald recipes are. In the Building Blocks tab after the emerald block. Its art is vanilla's emerald block (16x) and Faithful 32x's (32x), transposed onto the Wanderite's red ramp by the same script.

## Advancements

From `advancements.json` (`tools/advancements.py`), in the vanilla Adventure tab: **Off the Beaten Path** (first Wanderite in the inventory) and its child **Seen It All** (challenge, 100 xp), one criterion per site kind on the mod's `bubbas_wanderings:event` trigger. Every payout sends `solved_<kind>` to the players within `SOLVE_CREDIT_RANGE` (16) blocks of the site, so co-op solves count for everyone there. A new kind needs its criterion in `advancements.json`: the core test `solvesCountTowardTheChecklist` fails until the checklist names every kind.

## Numbers

Every number lives in `WanderingsTuning`. Each chunk tries for a surface site 1 in 25 times and for a cave site 1 in 25 times: about one site every 80 blocks above ground and the same below. New kinds share those chances rather than adding to them: the kind weights below split each layer's 1 in 25. That is as common as an amethyst geode, and dozens of times as common as any vanilla structure.

<!-- report:bubbas_wanderings-density -->
How often a chunk tries for a site, next to vanilla structures and rare features (1 in N chunks).
Spacing: the typical distance between neighbours on a square grid, sqrt(N) chunks. A structure's row is its
most generous case, one attempt per region before biome checks; a site try can also fail to find a spot.
Ours: 12 columns per kind before falling back to another kind, rolled by weight.

| What | 1 in N chunks | Spacing (blocks) | Times as rare as a surface site |
|---|---|---|---|
| Surface site (ours) | 25 | 80 | x1.0 |
| Cave site (ours) | 25 | 80 | x1.0 |
| Any site (ours) | 13 | 57 | x0.5 |
| Villages (attempt, spacing 34) | 1156 | 544 | x46.2 |
| Pillager outposts (attempt, spacing 32) | 1024 | 512 | x41.0 |
| Ruined portals (attempt, spacing 40) | 1600 | 640 | x64.0 |
| Shipwrecks (attempt, spacing 24) | 576 | 384 | x23.0 |
| Trail ruins (attempt, spacing 34) | 1156 | 544 | x46.2 |
| Trial chambers (attempt, spacing 34) | 1156 | 544 | x46.2 |
| Ancient cities (attempt, spacing 24) | 576 | 384 | x23.0 |
| Amethyst geode (rarity filter) | 24 | 78 | x1.0 |
| Fossil upper (rarity filter) | 64 | 128 | x2.6 |
| Desert well (rarity filter) | 1000 | 506 | x40.0 |


How each layer's chance is shared: the kind a chunk rolls first, by weight. A kind that finds no spot (a ring
outside its biomes, stones on broken ground) falls back to another kind rolled by weight from those left, so the mix stays near the weights.

| Kind | Surface weight | Surface: 1 in N chunks | Cave weight | Cave: 1 in N chunks |
|---|---|---|---|---|
| Lone block | 3 | 133 | 4 | 81 |
| Dig pattern | 2 | 200 | 4 | 81 |
| Cold campfire | 2 | 200 | 2 | 163 |
| Mushroom ring | 2 | 200 | 3 | 108 |
| Flower ring | 2 | 200 | 0 | - |
| Standing stones | 2 | 200 | 0 | - |
| Trilithon | 1 | 400 | 0 | - |
| Twin boulders | 2 | 200 | 0 | - |
<!-- /report:bubbas_wanderings-density -->

## Compatibility

Optional links to Bubba's other mods, all planned with the kinds and trades that use them (none built; each adds the mod to `suggests` in `fabric.mod.json` when it lands). Wanderings needs none of them.

| Installed with | Adds |
|---|---|
| Totems & Artifacts | The rune pattern site, carved with its chisel runes ([Kinds still to build](#kinds-still-to-build)). |
| Reworked Mobs | An inert resting undead beside each flagpole ([Kinds still to build](#kinds-still-to-build)). |
| Infused Gems | An effect gem among the Apothecary's Wanderite trades ([Wanderite trades](#wanderite-trades)). |

## Wanderite trades

Agreed in shape by the owner (not built yet): each trader offers 3 Wanderite trades per visit, drawn without repeats from its rows (a disc row or trim row counts once per disc or trim, so a trader can show three different discs), a few uses each, on top of its normal emerald trades. The goods are things that are rare or impossible to get any other way, and nice rather than powerful: music discs suit it best. Nothing that's already common in chests (diamond horse armor, Heart of the Sea and pottery sherds are out). No finished Relic Maps. Wanderings adds the trades, and the Explorer, Apothecary and Drover move into Wanderings from Reworked Mobs (owner; being built), so all four traders come with Wanderings alone. One Wanderite is roughly 5 to 10 minutes of exploring on foot (a guess, judged in play).

| Trader | Sells for Wanderite | Price | Normal way to get it |
|---|---|---|---|
| Wandering Trader | A rare music disc: Pigstep, Otherside, Relic, 5, Precipice, Creator or Creator (Music Box) | 4 | Bastion chests, dungeons, trail ruin brushing, ancient city fragments, trial vaults |
| Explorer | A rare armor trim template: Silence, Ward, Eye, Vex, Wild, Coast, Spire or Wayfinder | 4 (Silence 6) | Silence is about 1 in 80 ancient city chests |
| Apothecary | Potion of Luck | 2 | Cannot be brewed in survival |
| Apothecary | Enchanted Golden Apple | 6 | Chests only; uncraftable |
| Apothecary | An effect gem (Infused Gems installed) | 3 | Gem loot |
| Drover | A blue axolotl in a bucket | 3 | 1 in 1,200 axolotl breeds |
| Drover | A screaming goat's horn: Admire, Call, Yearn or Dream | 2 | Only from screaming goats (2% of goats) ramming a tree or ore |
| Drover | A sniffer egg | 2 | Brushing warm ocean ruins |

## Kinds still to build

Agreed by the owner, not built yet:

- **Lily pad dive:** a ring of lily pads; jump into the middle from above.
- **Flower pots on a bench:** a small stair-and-slab bench with flower pots; make the pots match.
- **Complete the pattern** with natural blocks.
- **Lone block variants:** other natural blocks in other settings.
- **Cold campfires underground** too, not just at cave mouths.
- **Wishing well:** a rustic ring with a deep, dry shaft and water only in the bottom block or two. Toss in an item (by default a gold nugget) and the Wanderite is spat out at the top.
- **Look-through:** a natural-looking stone arch, built partly from slabs, with a carved pumpkin in the distance framed by it. It pays only while a player looks at the pumpkin through the arch with a Spyglass. The pumpkin stands well past normal sight, about 100 to 160 blocks away, so the site is a two-piece structure (arch and pumpkin) placed only where the line of sight between them is clear. The far end of that range is capped by the player's render distance. Variants: **from the peak** (scope down from a flagpole summit to a pumpkin in the valley) and **sea or cliff arch** (a natural sandstone or stone arch on a coast or cliff, pumpkin out on a tiny rock island or far below). Small arches and holes can be framed with stairs and upside-down stairs.
- **Stepping stones:** a line across a pond, stream or cave lake with one missing.
- **Rune pattern** (mostly underground): a short row or grid of chisel runes ([Totems & Artifacts](../totems-artifacts/chisel.md) chisel runes) on natural stone, forming a repeating pattern with one blank. Carve the right rune and the runes briefly light up, the Wanderite pays out, then the runes disappear. Generates only when Totems & Artifacts is installed (an optional dependency, as the flagpole's resting dead are).
- **Flagpole:** a few stone wall blocks standing as a pole, with its intended top block (a lantern, say) lying on the ground nearby. With Reworked Mobs installed, an inert resting undead ([graveyards](../graveyards.md) "resting dead") lies nearby. It generates only at the highest block in its area, above a minimum height.

Maybes (the owner's own, not yet agreed): a keyhole tunnel look-through (might be tough to place); glow lichen constellations on dark cave ceilings, only in very recognisable patterns such as a creeper face; undamming a stream (could work, but tricky); a flower trail (50/50). Any other idea the owner didn't take up is out.

Dropped by the owner: item frames, target blocks, polished stone in caves, counting or breaking flowers in order, a gap in a treeline, desert wells and abandoned camps (vanilla has both), a fairy ring around a giant mushroom, waterfall plunges (vanilla rivers make waterfalls hard to build), and anything in the Nether (Wanderite is an Overworld thing).

## Not vanilla, and why

- **Rings ride vanilla's player location check** (mixin on `ServerPlayer.doTick` at the `location` trigger) rather than a site-side search for players: sites don't tick, so the only cheap question is "is this player standing in a site?", asked where vanilla already asks it once a second for every player.
- **The solve tune is a short list of notes played from a level tick**, not scheduled block ticks: no block there owns it. It holds only notes still due (four per solve, gone within a second) and is dropped when the server stops.
- **The check hooks `ServerLevel.sendBlockUpdated`** (mixin), not Fabric's events. `PlayerBlockBreakEvents` misses everything that isn't a player's hand, and campfires lit by fire arrows send no game event (`CampfireBlock.onProjectileHit` sets the block silently). One hook on the change itself covers every cause, and costs one chunk-attachment lookup per change.
- **Chunk chance in Java, not a `rarity_filter`:** the number lives in `WanderingsTuning` with the rest (the spider-nest pattern).
- **Prior art:** `tools/prior-art.py "korok hidden puzzles exploration collectibles"` found nothing for 26.3.

## Builder's choices

- The lone block is always mossy cobblestone for now.
- Fairy rings are radius 2 (12 plants), one plant kind per ring; mushrooms above ground stand on podzol so daylight doesn't pop them, and since every mushroom in the ring sees more than 4 of its kind, vanilla's mushroom spreading leaves the ring alone.
- Standing on the middle's centre block is enough: a ring with mushrooms broken still pays, so nothing done to the ring can lock it.
- The standing stones' fallen pillar falls inwards (keeps the site inside its chunk); only a cardinal pillar falls, so its blocks lie in a straight row.
- Twin boulders must match exactly (mossy cobblestone for mossy cobblestone); stone in a boulder means smelting cobblestone, which is the puzzle's one bit of work.
- The Block of Wanderite's map colour is red, not the emerald's green.
- The tuning class is `WanderingsTuning`, not the scaffold's `BubbasWanderingsTuning`.

## Milestone test objectives

Core (`BubbasWanderingsCoreGameTest`, bodies in `SitesGameTest`): each kind pays once when solved, can be retried after a wrong move, and never pays twice. Worldgen builds a lone block and a campfire on a hilltop, refuses a campfire on flat ground, lays a full X on flat dirt, and builds standing stones (gap open), a trilithon (lintel down) and twin boulders (twin block present, gap empty) on flat grass, and a flower ring of one flower in plains but not in a desert. Rings are solved through the real player tick. The Block of Wanderite crafts both ways and shares the emerald block's tags, hardness and drop. Still to test: cave placement (ledge, tip, mouth, floor X) in a built cave.

## Open

- Real-world mix: in the `sitesnatural` survey (seed 20261207, 1089 chunks around spawn) 56 sites came up, about 1 in 19 chunks against the 1 in 12.5 planned (oceans and broken ground refuse most kinds). Surface: trilithon 10, lone block 9, standing stones 7, campfire 4, flower ring 4, twin boulders 4, dig 2, mushroom ring 1. Caves: lone block 9, dig 4, mushroom ring 2, campfire 0. Trilithons fit almost anywhere flat, so they beat their weight; if play shows too few of a kind, raise its weight or column tries.
- Density is a starting guess. Play will tell whether 1 in 25 chunks each, above and below, feels right.
- Mod icon: none yet (it must be made by a person, B14).
