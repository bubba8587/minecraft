# Wander Sites

*Part of [[Bubba's Wanderings|Bubba's Wander]].*

> [!infobox] Wander site
> | | |
> |---|---|
> | **Type** | Generated feature |
> | **Dimension** | Overworld, above ground and in caves |
> | **Built from** | Natural vanilla blocks only |
> | **Pays** | 1 [[Wanderite]], once per site |
> | **Retry** | Always: a wrong move never ruins a site |
> | **Rarity** | One try per 20 by 20 chunks on land, per 14 by 14 on water and per 17 by 17 in caves; two land sites above ground are never closer than about 160 blocks |

A **Wander site** is a small group of natural blocks, a few blocks across, that looks slightly out of place; putting it right pays one [[Wanderite]].

## Generation

- Sites generate in every Overworld biome as new chunks are made, above ground (water sites included) and in caves.
- The world is split into squares of 14 by 14 chunks above ground and 12 by 12 in caves, and one chunk in each square tries for a site. The chosen chunks are spread so that two sites above ground are never closer than about 110 blocks, and two cave sites never closer than about 100.
- A site above ground never comes within 48 blocks of a wishing well, flagpole, look-through or glide ring, and a cave site near the surface (in a cave mouth, or less than 12 blocks down) keeps the same distance from other sites above ground.
- Water sites (lily pad dives and stepping stones) have their own tries, one per 10 by 10 chunks, and need still water and the right banks, so most find nothing; they never crowd a land site, since one is on water and the other on land. A chunk that tries on land picks a kind of site by weight; if the kind finds no spot in the chunk (a ring outside its biomes, standing stones on broken ground), it tries another kind, so a land chunk that tries nearly always gets a site.
- Sites never generate inside other structures: not in a chunk a village reaches, and not within 8 blocks of any other structure (a monster camp, a mineshaft, a look-through and so on).
- Oceans and broken ground turn some tries away.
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

- How often a chunk tries for each kind first, next to vanilla (1 in N chunks; spacing is the typical distance between neighbours). Tries are spread out on a grid, so sites are never closer than the minimums above:

| What | 1 in N chunks | Spacing (blocks) |
|---|---|---|
| Any puzzle site (try) | 83 | 146 |
| Land site (try) | 196 | 224 |
| Water site (try; still water only) | 100 | 160 |
| Cave site (try) | 144 | 192 |
| Lone block (surface / cave) | 1,633 / 828 | 647 / 460 |
| Dig pattern (surface / cave) | 2,450 / 828 | 792 / 460 |
| Cold campfire (surface / cave) | 2,450 / 1,656 | 792 / 651 |
| Mushroom ring (surface / cave) | 2,450 / 1,104 | 792 / 532 |
| Flower ring | 2,450 | 792 |
| Standing stones | 2,450 | 792 |
| Trilithon | 4,900 | 1120 |
| Twin boulders | 2,450 | 792 |
| Lily pad dive (try) | 392 | 317 |
| Stepping stones (surface try / cave) | 392 / 1,656 | 317 / 651 |
| Flower pot bench | 2,450 | 792 |
| Complete the pattern (surface / cave) | 2,450 / 1,104 | 792 / 532 |
| Rune pattern (cave) | 1,656 | 651 |
| Offering pedestals (surface / cave) | 2,450 / 3,312 | 792 / 921 |
| Rune monolith | 2,450 | 792 |
| Hanging bell (surface / cave) | 4,900 / 1,656 | 1120 / 651 |
| Wishing well (try; built in about 2 in 5) | 576 | 384 |
| Flagpole (try; summits only, about 1 in 25 built) | 49 | 112 |
| Look-through (try; clear sightlines only, about half built on open plains, 1 in 10 overall) | 400 | 320 |
| Glide rings (found; about two in three are courses) | 2,300 | 767 |
| Amethyst geode (vanilla) | 24 | 78 |
| Desert well (vanilla) | 1,000 | 506 |
| Village (vanilla, at most) | 1,156 | 544 |

- Wishing wells, flagpoles and look-throughs are small structures with their own chances, on top of the surface sites: wells about 1 in 1,500 chunks, flagpoles 1 in 1,300, look-throughs about 1 in 900 on open plains (rarer elsewhere), gathered where their ground is (wells on lowland plains and forests, flagpoles on hill and mountain tops, look-throughs on open land and coasts; vanilla's desert well is 1 in 1,000). No two of them, and no glide rings, are ever within 64 blocks of each other, and no small site within 48 blocks of any of them.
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
