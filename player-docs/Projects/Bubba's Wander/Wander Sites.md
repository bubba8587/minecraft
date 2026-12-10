# Wander Sites

*Part of [[Bubba's Wander]].*

> [!infobox] Wander site
> | | |
> |---|---|
> | **Type** | Generated feature |
> | **Dimension** | Overworld, above ground and in caves |
> | **Built from** | Natural vanilla blocks only |
> | **Pays** | 1 [[Wanderite]]: once per site, or once per player for rings, dives, wells, look-throughs, bells and glide rings |
> | **Retry** | Always: a wrong move never ruins a site |
> | **Rarity** | One try per 20 by 20 chunks on land, per 14 by 14 on water and per 17 by 17 in caves; two land sites above ground are never closer than about 160 blocks |

A **Wander site** is a small group of natural blocks, a few blocks across, that looks slightly out of place; putting it right pays one [[Wanderite]].

## Generation

- Sites generate in every Overworld biome as new chunks are made, above ground (water sites included) and in caves.
- The world is split into squares of 20 by 20 chunks above ground and 17 by 17 in caves, and one chunk in each square tries for a site. The chosen chunks are spread so that two sites above ground are never closer than about 160 blocks, and two cave sites never closer than about 130.
- A site above ground never comes within 48 blocks of a wishing well, flagpole, look-through or glide ring, and a cave site near the surface (in a cave mouth, or less than 12 blocks down) keeps the same distance from other sites above ground.
- Water sites (lily pad dives and stepping stones) have their own tries, one per 14 by 14 chunks, and need still water and the right banks, so most find nothing; they never crowd a land site, since one is on water and the other on land. A chunk that tries on land picks a kind of site by weight (harder footprints try first); if the kind finds no spot in the chunk (a ring outside its biomes, standing stones on broken ground), it tries another kind, so a land chunk that tries nearly always gets a site.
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
| Any Wander site (try) | 90 | 152 |
| Land site (try) | 400 | 320 |
| Water site (try; still water only) | 196 | 224 |
| Cave site (try) | 289 | 272 |
| Lone block (surface / cave) | 12,000 / 1,662 | 1,753 / 652 |
| Dig pattern (surface / cave) | 6,000 / 1,662 | 1,239 / 652 |
| Cold campfire (surface / cave) | 4,000 / 3,323 | 1,012 / 922 |
| Mushroom ring (surface / cave) | 3,000 / 2,216 | 876 / 753 |
| Flower ring | 3,000 | 876 |
| Standing stones | 3,000 | 876 |
| Trilithon | 6,000 | 1,239 |
| Twin boulders | 4,000 | 1,012 |
| Lily pad dive (try) | 392 | 317 |
| Stepping stones (surface try / cave) | 392 / 3,323 | 317 / 922 |
| Flower pot bench | 12,000 | 1,753 |
| Complete the pattern (surface / cave) | 6,000 / 2,216 | 1,239 / 753 |
| Rune pattern (cave) | 3,323 | 922 |
| Offering pedestals (surface / cave) | 6,000 / 6,647 | 1,239 / 1,304 |
| Rune monolith | 12,000 | 1,753 |
| Hanging bell (surface / cave) | 12,000 / 3,323 | 1,753 / 922 |
| Wishing well (try; built in about 2 in 5) | 1,156 | 544 |
| Flagpole (try; summits only, about 1 in 25 built) | 100 | 160 |
| Look-through (try; clear sightlines only, more than half built on open plains, about 1 in 7 overall) | 784 | 448 |
| Glide rings (found; more than half are courses) | 6,000 | 1,239 |
| Amethyst geode (vanilla) | 24 | 78 |
| Desert well (vanilla) | 1,000 | 506 |
| Village (vanilla, at most) | 1,156 | 544 |

- Wishing wells, flagpoles and look-throughs are small structures with their own chances, on top of the surface sites: wells about 1 in 3,100 chunks, flagpoles 1 in 2,600, look-throughs about 1 in 1,300 on open plains (1 in 5,300 over the whole world), gathered where their ground is (wells on lowland plains and forests, flagpoles on hill and mountain tops, look-throughs on open land and coasts; vanilla's desert well is 1 in 1,000). No two of them, and no glide rings, are ever within 64 blocks of each other, and no small site within 48 blocks of any of them.
- [[Glide Rings]] have their own grid too and are counted as found, not tried: gathered in hills and mountains. Hanging bells need a big open space under a solid roof, so most rolls find nothing and they are among the rarest sites.
- A kind that finds no spot gives its chance to the others, so easy-to-place kinds (flower pot benches, rune monoliths, lone blocks) turn up more often than their first-roll row, while strict or biome-tied kinds turn up closer to theirs.

## Solving

- Every site checks only how its blocks are now, whatever changed them: the player's hands, a fire arrow, an explosion or a piston all count.
- Any block of the right kind counts. Nothing at a site gets used up, except the offerings on [[Offering Pedestals]].
- A wrong move never ruins a site: a wrong block can come out again, a broken campfire can be put back, a wrong rune can be carved over, and a ring or a dive always pays to the next player who stands in it.
- Spectators do not solve sites.

## Payout

- A solved site pays one [[Wanderite]], which pops up out of the site: out of the gap that was opened, on top of whatever was put back or lit, out of the water at a dive, in front of a rune pattern's wall, over a wishing well's rim, or out of a look-through's arch. A [[Hanging Bell]] and [[Glide Rings]] put it straight into the player's inventory instead.
- A short rising tune plays: four note block chimes, the last doubled by a bell, heard about 16 blocks away.
- Green sparkles, white end rod sparkles and wax sparkles burst from the site.
- A site you fix (break, dig, light, rebuild, fill, carve or place) pays once; solving it again does nothing.
- Sites that nothing gets used up in pay **each player once**: fairy rings, [[Lily Pad Dive|lily pad dives]], [[Wishing Well|wishing wells]], [[Look-Through|look-throughs]], [[Hanging Bell|hanging bells]] and [[Glide Rings]]. A friend can do one you've already done and get their own Wanderite, and only they can pick it up.

## See also

- [[Wanderite]]
- [[Bubba's Wander]]
