<!-- dte:B15,B16 -->
# Bubba's Wanderings (spec)

**Status: started.** Mod id `bubbas_wanderings`. "Bubba's Wanderings" is a working name. Small puzzles all over the world, above ground and in caves, in the spirit of Breath of the Wild's Koroks: notice something odd, put it right, and a **Wanderite** pops out. Wanderite is a currency for a top trade tier at the Wandering Trader and the three Wandering Visitors ([Wandering Visitors](../wanderers.md)). That tier isn't built yet.

## Owner's rules

- **Dense, tiny, about noticing** (owner, 2026-12-07): many small sites, each a few blocks, above and below ground, rewarding a player who spots something out of place.
- **Natural vanilla blocks only** (owner; B15 fewNewBlocks): no polished stone in caves, no item frames, no target blocks, no new blocks. Flower pots on a little wooden bench are "pushing it" but allowed, since villagers use them.
- **Every puzzle can be retried** (owner): a site checks only the current state of its blocks, nothing gets used up, and any block of the right kind counts. Puzzles that a wrong move ruins for good (breaking flowers in order, say) are out.
- **No crazy systems** (owner): one small shared system for every kind.
- **Wanderite trade tier** at all four traders: the vanilla Wandering Trader, Explorer, Apothecary and Drover. What they sell is still to be decided with the owner.

## How it works

### Sites

A **site** is one puzzle placed by worldgen. It is recorded on its chunk (a saved chunk attachment, `ModAttachments.SITES`) as its kind, the one block whose state solves it, and whether it has paid.

- **The check:** every block change on the server (`ServerLevel.sendBlockUpdated`, which every `setBlock` that clients should see goes through) looks up the sites on that block's chunk. An unsolved site whose block now solves it is marked solved and pays. Nothing scans or ticks. Hands, fire arrows, explosions and pistons all count, because only the result matters.
- **Paying:** one Wanderite pops up out of the site's block (above it, for a campfire), with a level-up ding, an amethyst chime and a burst of happy-villager sparkles. A solved site never pays again.

| Kind | What's there | Solved when | Retry |
|---|---|---|---|
| **Lone block** | One mossy cobblestone where it doesn't belong: on a hilltop, a ledge or a tree top, or in a cave on a ledge or a stalagmite tip | its block is broken (anything replaceable there: air, water, a plant) | breaking a neighbour does nothing; it's still there to break |
| **Dig pattern** | An X of 9 ground blocks (arms of 2) on flat grass, dirt or sand: coarse dirt, podzol, packed mud or gravel (gravel or coarse dirt on sand). In caves: gravel, coarse dirt or packed mud on a flat stone floor | the centre block is dug out | dig a wrong arm and nothing happens; fill it with anything and keep going |
| **Cold campfire** | An unlit campfire on a lonely hilltop, or in a cave mouth with open sky a few steps away | a campfire there is lit (flint and steel, fire charge, fire arrow, or placing a new lit one) | break it and any campfire put back there counts |

### Where sites go

Two worldgen features, in every Overworld biome: `surface_site` (step `top_layer_modification`, after trees and snow) and `cave_site` (`underground_decoration`). Each chunk rolls its chance, then rolls a kind by weight, tries a few random columns for it and falls back to the other kinds, so a chunk that rolled a site nearly always gets one. Columns stay far enough inside the chunk that an X's arms never leave it.

- **Hilltop:** the eight points 5 blocks out (no leaves) are all no higher, and the lowest is at least 2 below.
- **Ledge:** a neighbouring column drops at least 3. In caves: three blocks of air straight down beside the floor.
- **Cave floor:** two air blocks over a full block or a stalagmite (any `SpeleothemBlock`) tip, from 3 under the surface to the bottom of the world.
- **Cave mouth:** a covered floor with air in a straight line to a column open to the sky at the floor's height, within 5 blocks.

### Wanderite

An item (`bubbas_wanderings:wanderite`, uncommon rarity), in the Ingredients tab after the emerald. Its art is vanilla's emerald (16x) and Faithful 32x's emerald (32x) recoloured onto a turquoise ramp by `tools-local/make_wanderite_textures.py` (`--ramp jade|amber` makes the other candidates).

### Numbers

Every number lives in `WanderingsTuning`. Each chunk tries for a surface site 1 in 25 times and for a cave site 1 in 25 times: about one site every 80 blocks above ground and the same below. That is as common as an amethyst geode, and dozens of times as common as any vanilla structure.

<!-- report:bubbas_wanderings-density -->
How often a chunk tries for a site, next to vanilla structures and rare features (1 in N chunks).
Spacing: the typical distance between neighbours on a square grid, sqrt(N) chunks. A structure's row is its
most generous case, one attempt per region before biome checks; a site try can also fail to find a spot.
Ours: 12 columns per kind before falling back to the next kind.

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
<!-- /report:bubbas_wanderings-density -->

## Kinds still to build

Agreed by the owner (2026-12-07), not built yet:

- **Fairy ring:** a ring of small mushrooms; stand in the middle. Above ground and in caves. Variant: a ring of one flower in a meadow.
- **Lily pad dive:** a ring of lily pads; jump into the middle from above.
- **Flower pots on a bench:** a small stair-and-slab bench with flower pots; make the pots match.
- **Complete the pattern** with natural blocks.
- **Lone block variants:** other natural blocks in other settings.
- **Cold campfires underground** too, not just at cave mouths.
- **Wishing well:** a rustic ring with a deep, dry shaft and water only in the bottom block or two. Toss in an item (by default a gold nugget) and the Wanderite is spat out at the top.
- **Look-through:** a natural-looking stone arch, built partly from slabs, with a carved pumpkin in the distance framed by it. It pays only while a player looks at the pumpkin through the arch with a Spyglass. The pumpkin stands well past normal sight, about 100 to 160 blocks away, so the site is a two-piece structure (arch and pumpkin) placed only where the line of sight between them is clear. The far end of that range is capped by the player's render distance. Variants: **from the peak** (scope down from a flagpole summit to a pumpkin in the valley) and **sea or cliff arch** (a natural sandstone or stone arch on a coast or cliff, pumpkin out on a tiny rock island or far below). Small arches and holes can be framed with stairs and upside-down stairs.
- **Standing stones:** a ring of pillars 2 to 3 tall, with one knocked over beside its gap. Rebuild it. Variant: **trilithon**, two pillars whose stone lintel has fallen; lift it back on top.
- **Twin boulders:** two identical mossy boulders, one missing a block. Make them match.
- **Stepping stones:** a line across a pond, stream or cave lake with one missing.
- **Flagpole:** a few stone wall blocks standing as a pole, with its intended top block (a lantern, say) lying on the ground nearby. With Reworked Mobs installed, an inert resting undead ([graveyards](../graveyards.md) "resting dead") lies nearby. It generates only at the highest block in its area, above a minimum height.

Candidates (not agreed): a dripstone cave pit as a wishing well; a cold campfire at the bottom of a sinkhole; a lily pad ring below a natural stone bridge; a lily pad bridge with one pad missing; stepping stones over a cave lava pool; the deepest point (a chain hanging in a deep cave's lowest chamber, its lantern on the floor); a sea flagpole on a lone ocean rock; a lone block on an ocean rock or a ravine ledge; a broken fence line in a meadow; a keyhole tunnel look-through (hard to place well); glow lichen constellations on dark cave ceilings, only in very recognisable patterns such as a creeper face; undamming a stream (could work, but tricky); a flower trail (50/50); signal fires; a snowman; a dry spring.

Dropped by the owner: item frames, target blocks, polished stone in caves, counting or breaking flowers in order, a gap in a treeline, desert wells and abandoned camps (vanilla has both), a fairy ring around a giant mushroom, waterfall plunges (vanilla rivers make waterfalls hard to build), and anything in the Nether (Wanderite is an Overworld thing).

## Not vanilla, and why

- **The check hooks `ServerLevel.sendBlockUpdated`** (mixin), not Fabric's events. `PlayerBlockBreakEvents` misses everything that isn't a player's hand, and campfires lit by fire arrows send no game event (`CampfireBlock.onProjectileHit` sets the block silently). One hook on the change itself covers every cause, and costs one chunk-attachment lookup per change.
- **Chunk chance in Java, not a `rarity_filter`:** the number lives in `WanderingsTuning` with the rest (the spider-nest pattern).
- **Prior art:** `tools/prior-art.py "korok hidden puzzles exploration collectibles"` found nothing for 26.3.

## Builder's choices

- The lone block is always mossy cobblestone for now.
- Wanderite art is a turquoise recolour of the emerald, so it reads as a currency at a glance. Jade and amber candidates are on the contact sheet (`docs/art-todo.md`).
- The tuning class is `WanderingsTuning`, not the scaffold's `BubbasWanderingsTuning`.

## Milestone test objectives

Core (`BubbasWanderingsCoreGameTest`, bodies in `SitesGameTest`): each kind pays once when solved, can be retried after a wrong move, and never pays twice. Worldgen builds a lone block and a campfire on a hilltop, refuses a campfire on flat ground, and lays a full X on flat dirt. Still to test: cave placement (ledge, tip, mouth, floor X) in a built cave.

## Open

- The Wanderite trade tier: what each trader sells, and for how many.
- Density is a starting guess. Play will tell whether 1 in 25 chunks each, above and below, feels right.
- Mod icon: none yet (it must be made by a person, B14).
