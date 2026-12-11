<!-- dte:B15,B16,B22 -->
# Bubba's Wander: numbers

Part of the [Bubba's Wander spec](README.md).

Every number lives in `WanderingsTuning` (the new kinds' shapes too: `LILY_*`, `STEPPING_*`, `BENCH_*`, `PATTERN_*`, `CAVE_ROOM_*`, `RUNE_*`). Kind weights: surface 30 in all, weighted by geometric difficulty so strict footprints try first and easy 1x1 and 1x3 sites act as fallback; water 2; cave 23. New kinds share their layer's tries rather than adding to them: the weights split them. A surface try whose chunk is in a fairy ring's biome puts that ring first half the time (`RING_IN_ITS_BIOME_FIRST` 0.5, owner 2026-12-11: no flower ring ever found in play), so rings show where they belong without more sites overall: a real survey (`tools/world-audit.py --sites=flower_forest:30`, seed 20261122) went from 0 flower rings in 3,721 chunks round a flower forest to 3.

- **Small sites:** one land try per 20 by 20 chunk square (1 in 400 chunks), one water try per 14 by 14 (1 in 196) and one cave try per 17 by 17 (1 in 289), each at least 11, 8 or 9 chunks from its own neighbours ([Spacing](sites.md#spacing)). The three grids are independent, so together about 1 in 90 chunks is a site's try (1 in 45 before the halving; the report then printed 83, leaving the water grid out). A surface try is about 6 times as rare as an upper fossil (1 in 64) and about 3 times as common as a village try (1 in 1,156).
- **Every rate halved by the owner (2026-12-07, late):** each grid square and each structure set's spacing squared doubled (land 14 to 20, water 10 to 14, cave 12 to 17; wells 24/8 to 34/11, flagpoles 7/2 to 10/3, look-throughs 20/10 to 28/14, glide arches 14/5 to 20/7). The tables below are the report's, current; the realized survey after them is from before the halving where it says so.
- **History:** before spacing was enforced (2026-12-07) surface tries were a 1 in 150 chance per chunk and water tries a separate 1 in 100 (owner: water sites "can be a bit more often", since their placement is strict, and they keep their own placement because they never conflict with land sites). On the owner's 33333 world (seed -172898609, Tectonic and Lithostitched, 41 by 41 chunks of snowy plains round -174, -444) the same area held 21 sites before spacing and 11 after: 7 above ground (2 look-throughs, a wishing well, 4 small sites), the closest two about 65 blocks apart, and 4 deep in caves.

<!-- report:bubbas_wanderings-density -->
How often a chunk tries for a site, next to vanilla structures and rare features (1 in N chunks). Small sites use vanilla's
random spread like a structure set: one try per square, neighbouring tries at least separation + 1 chunks apart.
Spacing: the typical distance between neighbours on a square grid, sqrt(N) chunks. A structure's row is its
most generous case, one attempt per region before biome checks; a site try can also fail to find a spot.
Ours: 20 columns per kind before falling back to another kind, rolled by weight.

| What | 1 in N chunks | Spacing (blocks) | Times as rare as a surface site |
|---|---|---|---|
| Surface site (ours, one try per 20-chunk square) | 400 | 320 | x1.0 |
| Water site (ours, one try per 14-chunk square) | 196 | 224 | x0.5 |
| Cave site (ours, one try per 17-chunk square) | 289 | 272 | x0.7 |
| Any site (ours: surface, water and cave grids together) | 90 | 152 | x0.2 |
| Villages (attempt, spacing 34) | 1156 | 544 | x2.9 |
| Pillager outposts (attempt, spacing 32) | 1024 | 512 | x2.6 |
| Ruined portals (attempt, spacing 40) | 1600 | 640 | x4.0 |
| Shipwrecks (attempt, spacing 24) | 576 | 384 | x1.4 |
| Trail ruins (attempt, spacing 34) | 1156 | 544 | x2.9 |
| Trial chambers (attempt, spacing 34) | 1156 | 544 | x2.9 |
| Ancient cities (attempt, spacing 24) | 576 | 384 | x1.4 |
| Amethyst geode (rarity filter) | 24 | 78 | x0.1 |
| Fossil upper (rarity filter) | 64 | 128 | x0.2 |
| Desert well (rarity filter) | 1000 | 506 | x2.5 |


How each layer's chance is shared: the kind a chunk rolls first, by weight. A kind that finds no spot (a ring
outside its biomes, stones on broken ground) falls back to another kind of the same layer rolled by weight from those
left, so the mix stays near the weights. Water sites have their own grid: they need still water, so they never
meet a land site, and their tries come on top of the surface ones.

| Kind | Surface weight | Surface: 1 in N chunks | Water weight | Water: 1 in N chunks | Cave weight | Cave: 1 in N chunks |
|---|---|---|---|---|---|---|
| Lone block | 1 | 12000 | - | - | 4 | 1662 |
| Dig pattern | 2 | 6000 | - | - | 4 | 1662 |
| Cold campfire | 3 | 4000 | - | - | 2 | 3323 |
| Mushroom ring | 4 | 3000 | - | - | 3 | 2216 |
| Flower ring | 4 | 3000 | - | - | - | - |
| Standing stones | 4 | 3000 | - | - | - | - |
| Trilithon | 2 | 6000 | - | - | - | - |
| Twin boulders | 3 | 4000 | - | - | - | - |
| Lily pad dive | - | - | 1 | 392 | - | - |
| Stepping stones | - | - | 1 | 392 | 2 | 3323 |
| Flower pots on a bench | 1 | 12000 | - | - | - | - |
| Complete the pattern | 2 | 6000 | - | - | 3 | 2216 |
| Rune pattern | - | - | - | - | 2 | 3323 |
| Offering pedestals | 2 | 6000 | - | - | 1 | 6647 |
| Rune monolith | 1 | 12000 | - | - | - | - |
| Hanging bell | 1 | 12000 | - | - | 2 | 3323 |
<!-- /report:bubbas_wanderings-density -->

Structures (`python3 tools/report.py bubbas_wanderings structures`; spacing lives in each `structure_set` JSON, read by the report): one try per region, before each kind's ground rules.

<!-- report:bubbas_wanderings-structures -->
How often a structure site is tried, next to vanilla's (1 in N chunks). A structure set tries once per
spacing-by-spacing region of chunks; each attempt then needs its own ground: a well needs dry, even ground in its
biomes (plains, forests, taigas, savanna, cherry groves), a flagpole the highest ground within 24 blocks at y 100 or more,
a look-through open land with a clear sightline 100 to 120 blocks long (12 directions tried). So each is rarer in play than its row.

| What | 1 in N chunks | Spacing (blocks) | Times as rare as a surface site |
|---|---|---|---|
| Wishing wells (ours, attempt, spacing 34, separation 11) | 1156 | 544 | x2.9 |
| Flagpoles (ours, attempt, spacing 10, separation 3) | 100 | 160 | x0.3 |
| Look throughs (ours, attempt, spacing 28, separation 14) | 784 | 448 | x2.0 |
| Glide arches (ours, attempt, spacing 20, separation 7) | 400 | 320 | x1.0 |
| Surface site (ours) | 400 | 320 | x1.0 |
| Villages (attempt, spacing 34) | 1156 | 544 | x2.9 |
| Desert well (rarity filter, deserts only) | 1000 | 506 | x2.5 |
<!-- /report:bubbas_wanderings-structures -->

Realized at the halved rates (`structuresnatural`, seed 20261207, real biomes, 361 tries each), on 26.4 with glide arches' own biome list (2026-12-10): wishing wells 102 built (28%, 1 in 4,091 chunks; 1 in 1,896 in plains, 1 in 1,651 in snowy taiga), flagpoles 36 (10%, 1 in 1,003), look-throughs 42 (12%, 1 in 6,739; 1 in 1,359 in plains, 1 in 1,742 in snowy plains, 1 in 1,394 in savanna), glide rings 24 (7%, 1 in 6,017, 14 of them courses, 1 in 10,314). On 2026-12-08 (26.3): wells 133 (1 in 3,138), flagpoles 14 (1 in 2,579, 3 with a look-through from the peak), look-throughs 53 (1 in 5,340), glide rings 21 (1 in 6,876, 11 courses, 1 in 13,127); 37 structures, closest two of one kind 120 blocks apart, of two kinds 72. Small sites (`sitesnatural`, the same seed, 1,089 chunks round spawn): 5 sites (3 land, 2 in caves, no water), about 1 in 220 chunks against the 1 in 90 planned tries (oceans and broken ground refuse many); closest two land sites 232 blocks apart. Before the halving (same seed, 2026-12-07): wells 140 of 361 (39%, 1 in 1,485), flagpoles 27 of 729 (4%, 1 in 1,323), look-throughs 35 of 361 at spacing 20 (10%, 1 in 4,126; vantage points raised tries built from 7% to 10 to 11%), glide rings 31 of 361 (9%, 1 in 2,282, 20 courses, 1 in 3,538), and on the owner's flat Tectonic tundra about 3 in 4 look-through tries built at spacing 12, 1 in 192 chunks. The survey also prints each kind's success and density per biome. Spacing is set by where a kind is densest, not by its world average: where the ground suits them most tries build (look-throughs 40 to 63% in plains), so a tight spacing packs open flat land. They gather where their ground is: wells on lowland plains and forests, flagpoles in hills and mountains, look-throughs on open land and coasts. A flagpole claims a summit only inside its own placement cell (`FlagpoleStructure.sameCell`, reading the set's spacing), so two tries never pole one peak. Ground height over those 37,249 chunks: 10% at y 62, median 67, 90% at 106, 99% at 128, max 185 (sea level 63); 12.4% of chunks reach y 100, so `FLAGPOLE_MIN_Y` puts flagpoles in the top eighth of the land.
