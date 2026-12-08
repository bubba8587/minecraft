# Puzzle Sites

*Part of [[Bubba's Wanderings]].*

> [!infobox] Puzzle site
> | | |
> |---|---|
> | **Type** | Generated feature |
> | **Dimension** | Overworld, above ground and in caves |
> | **Built from** | Natural vanilla blocks only |
> | **Pays** | 1 [[Wanderite]], once per site |
> | **Retry** | Always: a wrong move never ruins a site |
> | **Rarity** | About 1 in 150 chunks above ground, 1 in 100 on water, 1 in 150 in caves |

A **puzzle site** is a small group of natural blocks, a few blocks across, that looks slightly out of place; putting it right pays one [[Wanderite]].

## Generation

- Sites generate in every Overworld biome as new chunks are made, in three layers: above ground, on water (lily pad dives and stepping stones) and in caves.
- Each chunk has a 1 in 150 chance of trying for a surface site, a separate 1 in 100 chance of trying for a water site, and a separate 1 in 150 chance of trying for a cave site.
- A chunk that tries picks a kind of site by weight; if the kind finds no spot in the chunk (a ring outside its biomes, standing stones on broken ground), it tries another kind of the same layer, so a land chunk that tries nearly always gets a surface site. Water sites need still water and the right banks, so most water tries find nothing.
- Sites never generate inside other structures: not in a chunk a village reaches, and not within 8 blocks of any other structure (a monster camp, a mineshaft, a look-through and so on).
- Oceans and broken ground turn some tries away: in a sample world, about 1 in 17 chunks held a site at the old rate of 1 in 25 per layer, so about 1 in 100 at today's.
- A whole site always sits inside one chunk.
- Cave sites sit at least 3 blocks under the surface, down to the bottom of the world.

### Kinds

| Site | Above ground | In caves | Solved by |
|---|---|---|---|
| [[Lone Block]] | Yes | Yes | Breaking the block |
| [[Dig Pattern]] | Yes | Yes | Digging out the middle of the X |
| [[Cold Campfire]] | Yes | Yes | Lighting the campfire |
| [[Fairy Ring]] (mushrooms) | Yes | Yes | Standing in the middle |
| [[Fairy Ring]] (flowers) | Yes | No | Standing in the middle |
| [[Standing Stones]] | Yes | No | Rebuilding the fallen pillar |
| [[Trilithon]] | Yes | No | Putting the lintel back |
| [[Twin Boulders]] | Yes | No | Filling the gap to match the twin |
| [[Lily Pad Dive]] | Yes | No | Diving into the middle |
| [[Stepping Stones]] | Yes | Yes | Putting the missing stone back |
| [[Flower Pot Bench]] | Yes | No | Making the pots match |
| [[Complete the Pattern]] | Yes | Yes | Putting the right block in |
| [[Rune Pattern]] | No | Yes | Carving the missing rune |
| [[Wishing Well]] | Yes | No | Tossing a gold nugget into the water |
| [[Flagpole]] | Yes | No | Putting a lantern on top |
| [[Look-Through]] | Yes | No | Looking at the pumpkin through the arch with a Spyglass |
| [[Offering Pedestals]] | Yes | Yes | Putting the matching offering on the bare pedestal |
| [[Rune Monolith]] | Yes | No | Carving the matching rune on the blank face |
| [[Hanging Bell]] | Yes (rare) | Yes | Ringing the bell |
| [[Glide Rings]] | Yes | No | Flying through every ring with an Elytra without landing |

### Rarity

- How often a chunk rolls each kind first, next to vanilla (1 in N chunks; spacing is the typical distance between neighbours):

| What | 1 in N chunks | Spacing (blocks) |
|---|---|---|
| Any puzzle site | 43 | 105 |
| Surface site | 150 | 196 |
| Water site (try; still water only) | 100 | 160 |
| Cave site | 150 | 196 |
| Lone block (surface / cave) | 1250 / 862 | 566 / 470 |
| Dig pattern (surface / cave) | 1875 / 862 | 693 / 470 |
| Cold campfire (surface / cave) | 1875 / 1725 | 693 / 665 |
| Mushroom ring (surface / cave) | 1875 / 1150 | 693 / 543 |
| Flower ring | 1875 | 693 |
| Standing stones | 1875 | 693 |
| Trilithon | 3750 | 980 |
| Twin boulders | 1875 | 693 |
| Lily pad dive (try) | 200 | 226 |
| Stepping stones (surface try / cave) | 200 / 1725 | 226 / 665 |
| Flower pot bench | 1875 | 693 |
| Complete the pattern (surface / cave) | 1875 / 1150 | 693 / 543 |
| Rune pattern (cave) | 1725 | 665 |
| Offering pedestals (surface / cave) | 1875 / 3450 | 693 / 940 |
| Rune monolith | 1875 | 693 |
| Hanging bell (surface / cave) | 3750 / 1725 | 980 / 665 |
| Wishing well (try; built in about half) | 576 | 384 |
| Flagpole (try; summits only, about 1 in 25 built) | 49 | 112 |
| Look-through (try; clear sightlines only, about 1 in 8 built) | 144 | 192 |
| Glide rings (found; about two in three are courses) | 2,200 | 750 |
| Amethyst geode (vanilla) | 24 | 78 |
| Desert well (vanilla) | 1,000 | 506 |
| Village (vanilla, at most) | 1,156 | 544 |

- Wishing wells, flagpoles and look-throughs are small structures with their own chances, on top of the surface sites. Each is set to come out about 1 in 1,200 chunks overall (estimated from measured success rates; look-throughs re-surveyed at 1 in 1,189), denser where its ground is (vanilla's desert well is 1 in 1,000), and gathered where their ground is (wells on lowland plains and forests, flagpoles on hill and mountain tops, look-throughs on open land and coasts).
- [[Glide Rings]] have their own grid too and are counted as found, not tried: about half as common as the other structures, gathered in hills and mountains. Hanging bells roll often but need a big open space under a solid roof, so most rolls find nothing and they are among the rarest sites.
- A kind that finds no spot gives its chance to the others, so kinds that fit almost anywhere flat (trilithons, lone blocks) turn up more often than their row, and kinds tied to biomes or caves less.

## Solving

- Every site checks only how its blocks are now, whatever changed them: the player's hands, a fire arrow, an explosion or a piston all count.
- Any block of the right kind counts. Nothing at a site gets used up, except the offerings on [[Offering Pedestals]].
- A wrong move never ruins a site: a wrong block can come out again, a broken campfire can be put back, a wrong rune can be carved over, and a ring or a dive always pays to the next player who stands in it.
- Spectators do not solve sites.

## Payout

- A solved site pays one [[Wanderite]], which pops up out of the site: out of the gap that was opened, on top of whatever was put back or lit, out of the water at a dive, in front of a rune pattern's wall, over a wishing well's rim, or out of a look-through's arch. A [[Hanging Bell]] and [[Glide Rings]] put it straight into your inventory instead.
- A short rising tune plays: four note block chimes, the last doubled by a bell, heard about 16 blocks away.
- Green sparkles, white end rod sparkles and wax sparkles burst from the site.
- Each site pays once; solving it again does nothing.

## See also

- [[Wanderite]]
- [[Bubba's Wanderings]]
