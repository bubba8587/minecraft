<!-- dte:C1,B15,B17,B21 -->
# Monster camps: trader posts

Part of the [Reworked Mobs: monster camps spec](README.md).

A wandering trader's market square: a striped wool stall, llama pens, a hitching rail, a signpost, a lit campfire and often a cart. Vanilla's daily wandering-trader spawn is sent to a nearby post, and its llamas arrive tied up in the pens.
- **Governing leaf:** C1 (Reworked Mobs' direction); no new leaf.
- **B15:** all vanilla blocks (wool stairs from 26.3), no new blocks.
- **Home:** Reworked Mobs, next to camps, crypt yards and Nether outposts. It shares their code-built structure machinery (`worldgen/ClippedBuild`, the chunk-clipped build and fence pass, the footprint plan, the locate-by-placement-grid search), and it is about a mob. World Tweaks has no worldgen structure code.
- **Prior art (B9):** `tools/prior-art.py` ("wandering trader post structure", "wandering trader camp", "trader camp", "wandering trader spawn"): no mod adds wandering-trader posts. Ocean/Desert Villager Trader add their own traders with structures (a different idea); "Wanderful Trades" adds trades; the rest change spawn rates or block traders. Built on vanilla's `WanderingTraderSpawner` (one injection) and vanilla blocks; only the choice of place is hand-rolled (the odds, timing, trader, llamas and despawning are vanilla's).

## Placement

- Structure `bubbas_reworked_mobs:trader_post` (step `top_layer_modification`, like camps); set `trader_posts` (random spread, spacing 30, separation 10 (owner, 2026-11-29: "nerf trading post spawn frequency, i see a lot of them"), salt 20261124; exclusion zone 3 chunks from villages).
- Biomes `#bubbas_reworked_mobs:has_structure/trader_post`: plains, sunflower plains, meadow, savanna, savanna plateau, desert. A desert post needs a non-desert biome 48 blocks out in one of the four directions (desert edges only).
- `TraderPostStructure`:
  - nine samples (centre, corners and edge middles 10 out) must be dry and in the tag;
  - the ground may rise or fall at most 4 (`MAX_SLOPE`; at 6, posts cut deep into hillsides);
  - the floor is the mean of the nine sample heights, at or above sea level;
  - kept 2 chunks clear of camp and crypt-yard placement-grid candidates (checked from their sets' `getPotentialStructureChunk`, before their own terrain checks, so conservative): a camp's skeletons next to the trader would spoil it.
- **Density** at 30 chunks (2026-11-29, client part `traderposts`): 1 post in 3.8 x 3.8 km round spawn from 6 in-biome candidates (a small sample). Rejections are mostly biome (13 of ~100 grid candidates near spawn were in post biomes); of those in biome, about a third pass the terrain checks.

## Layout (`TraderPostPiece`)

- **Local frame** round the centre: u across, w toward the front. The seed picks:
  - the front (4 ways) and mirror;
  - colours: primary blue or red; stripes primary/white/secondary/white, primary/secondary, or light blue/white/red/white;
  - pens: one on the left, 60 % also one on the right;
  - a cart (60 %).
- **Plaza** u -9..9, w -8..10, levelled to the post's floor height (rocky columns topped with coarse dirt); a 4-block skirt slopes a block per block back to the land; trees and plants cleared to the sky over the plaza and skirt (`ClippedBuild.clearCover`), anything solid 6 up over the plaza. Soil plazas get coarse dirt patches (busier near the stall and fire), a dirt path out the front (w 4 to 14) and in front of the counter; sand plazas stay sand. Pen floors are coarse dirt and grass.
- **Footprints** (local, inclusive), all keeping a gap of at least 1 and inside the plaza:
  - stall u -3..3, w -7..-3;
  - fire u -2..2, w 1..3;
  - pens u ±5..±9, w -3..3;
  - cargo pile (one-pen posts) u 5..7, w -2..0;
  - rail u 4..8, w 6..7;
  - signpost u 2, w 6..8;
  - cart u -8..-4, w 5..8;
  - entrance banners u ±2, w 10.
- **Stall:**
  - spruce fence posts at the corners (3 high);
  - roof: back eave wool stairs (y+4, w -7), ridge wool (y+5, w -6/-5), front eave stairs (y+4, w -4), overhang stairs (y+3, w -3), wool gable ends; striped by u;
  - back wall wool (y+2..3) over barrels (one with `chests/trader_post`) and a hay bale;
  - counter (w -4): barrel, three stripped spruce logs, barrel; on it a potted blue orchid, two carpets, three lit dyed candles, a lantern;
  - a rug of carpets (w -6), a hanging lantern under the ridge, wall banners on the front posts and back wall;
  - **the trader's cache** (owner, 2026-11-30; like vanilla's abandoned camps): in half the posts (`TraderPosts.CACHE_CHANCE`, from the seed, `TraderPostPiece.cache()`), an oxidized copper chest one under the floor beneath the rug (u 0, w -6), with no tell;
  - no displayed goods on the counter (owner: players could just take them).
- **Pens:** a spruce fence ring 5 x 7, a gate toward the plaza with lanterns on the fences either side, hay (a stack of two plus one) in a back corner, two water cauldrons in the other. A post with one pen has a cargo pile of hay and barrels on the other side.
- **Rail:** two 2-high posts, a fence top bar, two water cauldrons and a hay bale in front.
- **Signpost:** stripped log 2 high, fence, lantern; waxed spruce wall signs front and back ("Trader Post / All welcome", translatable `sign.bubbas_reworked_mobs.trader_post.line1/line2` with English fallback).
- **Cart:** spruce top slabs 4 x 2, dark oak trapdoor wheels (open, on the sides), barrel (`chests/trader_post_cart`), hay, barrel, carpet; fence shaft.
- **Campfire:** lit, with two log benches (builder: unlike dark monster camps, it is a person's camp, and the light keeps the night quiet).
- **Trader banner:** base colour, yellow rhombus, zigzag hem (triangles bottom) in the other colour; red banners also a zigzag top.
- Blocks with entities are only painted when the chunk being built holds them (worldgen block entities have no level, so sign text is loaded as NBT, not `setText`).
- **Loot** (nothing that undercuts trading):
  - stall barrel: 3-5 stacks of wheat, dried kelp, bread, string, dyes, paper, now and then a lead; emeralds weight 4 of 93, one at most per pick;
  - cart barrel: 2-4 stacks of food (wheat, kelp, carrots, potatoes), maybe a hay bale or a lead;
  - the cache (`chests/trader_post_cache`, after vanilla's `abandoned_camp_secret_chest`): 4-10 emeralds; two of a diamond, a potion (invisibility, night vision, healing, leaping), 1-3 gold, a lead or two, a name tag; and one of vanilla's buried exploration maps (ancient city, trial chambers, mineshaft, desert and jungle temples, warm ocean ruins, mansion).

## The trader's arrival (`TraderPosts`, `WanderingTraderSpawnerMixin`, `TraderLlamaTetherMixin`)

- **One injection** in `WanderingTraderSpawner.spawn`, at its meeting-point lookup: after vanilla has picked a player and passed its 1-in-10 roll. Vanilla's check every 20 minutes and its 25-75 % chance are unchanged.
- `TraderPosts.redirect`:
  - a village meeting point (bell) within 48 of the player wins (vanilla);
  - else the nearest post whose centre is within 96 (found from the set's placement grid and structure starts: a handful of chunk lookups, only on a successful roll). Only posts whose start chunk is already loaded count (`nearest(..., load = false)`): the spawner never loads or generates a chunk on the server thread. The `traderpost locate`/`arrive` commands do load (`load = true`), as vanilla's locate does;
  - `arrive` needs the post's trader spot and llama spots loaded and clear, and the biome not in `#without_wandering_trader_spawns`; otherwise vanilla places the trader as usual.
- **Which trader:** the public hook `api/TraderPostArrivals.CHOOSE_TYPE` (a Fabric event; the first listener to name a type wins) picks it, a vanilla Wandering Trader when nobody answers. Bubba's Wander (which requires Reworked Mobs) answers with its own spawn pool (the Wandering Trader or one of its Wandering Visitors, [Bubba's Wander](../wanderings/README.md)); Reworked Mobs doesn't require Wander, so without it a vanilla trader comes. The advancement "Open for Business" counts any entity in `#bubbas_reworked_mobs:trader_post_traders` (the vanilla trader; Wander adds its three).
- **The trader** appears at the spot behind the counter (u 0, w -5): despawn delay 48000 (vanilla); wander target and home the post centre, home radius 12 (builder: it wanders round the post like vanilla traders round a bell, not tied to the counter).
- **Llamas:** two animals, a trader's own through the public hook `api/TraderPostArrivals.COMPANION` (Bubba's Wander: the Explorer's chested mules, the Drover's goat and frog), else `TRADER_LLAMA.spawn(EVENT)`; one per pen (or both in the one pen), leashed to a lead knot on the pen's back fence; tagged `bubbas_reworked_mobs.trader_post` and `bubbas_reworked_mobs.tether:<fence pos>`; despawn delay 47999.
- **Leaving:** vanilla keeps any trader llama leashed to something other than its trader forever. `TraderLlamaTetherMixin` makes the post's own tether count like the trader's lead, so a tethered llama counts down and leaves when its stay is up (its knot goes with it); otherwise penned llamas would pile up after every visit. A llama a player leads away (or ties up elsewhere) follows vanilla's rule again.
- **No griefing:** `spawn_overrides` for the monster category, `piece` box, empty list (vanilla's mechanism): no natural monster spawns inside. Light from lanterns, candles and the fire. Endermen already leave structure pieces alone (`EndermanTuning.STRUCTURE_MARGIN`).
- Between visits the post stands empty and intact.

## Calling a trader (`TraderPostVisits`)

- **Owner (2026-12-10):** finding a post means something: walking onto its plaza may call a wanderer there, apart from vanilla's daily trader (which already comes near the player, so a post that only redirects it adds little).
- Once a second (`CHECK_TICKS` 20), for every overworld player who isn't a spectator: the nearest post within 32 whose start chunk is loaded (`TraderPosts.nearest(..., load = false)`), if the player's column is on its plaza.
- **A try:** skipped while any entity in `#bubbas_reworked_mobs:trader_post_traders` is within 8 of the plaza (no try spent); else the post's cooldown starts (`COOLDOWN_DAYS` 3, 72,000 ticks, per post on the level's clock, saved as `trader_post_visits` on the level) and `CHANCE` 50% calls one through `TraderPosts.arrive` (the same arrival as the redirect: the chosen type behind the counter, two llamas penned, vanilla's 48,000-tick stay), with vanilla's trader-reappeared sound and a puff of cloud. A blocked arrival still spends the try.
- **Vanilla untouched:** the call never touches `WanderingTraderData` (vanilla's 24,000-tick spawn delay and 25-75% chance) or its one-trader bookkeeping, so natural traders come exactly as before. Vanilla's daily roll brings a trader about once every 2 to 3 weeks of play (2.5 to 7.5% a day); a post visited whenever it's due calls one about every 6 days (50% every 3 days).
- Test: `TraderPostGameTest.visitingAPostMayCallAWanderer` (an unlucky try starts the cooldown; a lucky one in it calls nobody; after it a lucky one calls a wanderer behind the counter; none is spent while one is there; vanilla's timer and odds unchanged). Not covered: the once-a-second plaza check finding a post under a player, which needs a worldgen post (test posts are built by command, so the structure lookup finds none).

## Commands

- `/bubbas_reworked_mobs trader_post build [seed]`
- `trader_post locate`: the nearest post's plaza centre and height, within 3000 blocks.
- `trader_post arrive`: brings a trader to the nearest post within 96 blocks now.
- `/locate structure bubbas_reworked_mobs:trader_post` works.

## Code

`api/TraderPostArrivals`; `traderpost/`: `TraderPosts` (registration, keys, `nearest`, `redirect`, `redirectTo`, `arrive`, `tetheredAtPost`), `TraderPostStructure`, `TraderPostPiece` (plan, footprints, spots: `traderSpot`, `llamaSpots`, `tetherPosts`, `gates`, `gateFronts`, `entrance`, `penInsides`, `plaza`, `at(u, dy, w)`), `TraderPostCommand`. Mixins `WanderingTraderSpawnerMixin`, `TraderLlamaTetherMixin`. Data: `worldgen/structure/trader_post.json`, `worldgen/structure_set/trader_posts.json`, `tags/worldgen/biome/has_structure/trader_post.json`, `loot_table/chests/trader_post.json`, `trader_post_cart.json`.

## Numbers for the owner to playtest

- Spacing 30 chunks, separation 10 (a candidate every 480 blocks; vanilla villages are 34 / 8). To change it, edit `worldgen/structure_set/trader_posts.json`.
- Draw range 96 blocks from the player; village bells within 48 still win; the trader stays within 12 of the post.
- Loot as above.
- **Measured** (`python3 tools/report.py mobs traderPosts`):

<!-- report:trader-posts -->
Trader post density on a normal overworld (seed 20261116, 3.84 x 3.84 km round origin).

| Metric | Value |
|---|---|
| Cells checked | 64 |
| Candidates in post biomes | 6 |
| Posts generated | 1 |
| Posts per km^2 | 0.07 |
| Acceptance in post biomes | 16.67 % |
<!-- /report:trader-posts -->

## Milestone test objectives

- `TraderPostGameTest` (milestone):
  - `traderPostBiomes`: in: plains, sunflower plains, meadow, savanna, savanna plateau, desert; out: forest, dark forest, taiga, jungle, swamp, river, ocean, beach, snowy plains, badlands, mushroom fields, windswept hills;
  - `postPiecesNeverOverlap`: 300 seeds, gap 1, inside the plaza;
  - `everyPostBlockIsSupportedAndFencesEndCleanly`: four seeds (one or two pens, with and without a cart);
  - `postCanBeWalkedThrough`: a trader from the entrance reaches the counter and each pen gate;
  - `tetheredLlamasLeaveWhenTheirStayIsUp`: post llamas and their knots go; a trader llama tied up elsewhere stays (vanilla);
  - `somePostsHideACache`: some of 40 seeds and not all; the chest is oxidized copper with the cache loot, one under the floor, covered;
  - `vanillaPlacementWithoutANearbyPost`: no post: vanilla; a post over 96 blocks off: vanilla; a village bell within 48: vanilla.
- **Milestone:** `TraderPostGameTest.traderArrivesWithLlamasPenned`: with two pens and with one, the trader arrives behind the counter with vanilla's stay, two llamas penned (one per pen when two), tethered to the pen fence and counted as tethered at the post.
- **Client part `traderposts`** (`TraderPostsClientGameTest`): natural posts in seed 20261116, each checked for biome, flat dry floor, sound blocks, clean fences, no monster spawns, and a trader's walk to the counter and gates; shots `traderpost-<i>-above/-front/-left/-backright`, `traderpost-0-counter/-pen`; the daily-spawn redirect from a player 30 blocks off (`traderpost-arrival-front/-pen/-above`); a night shot (`traderpost-night`); prints the density.
- **Not covered by a test:** the injection point itself firing inside vanilla's daily tick. The test calls the same `TraderPosts.redirect` the mixin calls, and the mixin would fail to apply at startup if its target moved.
- **Natural test world:** sign "Trader post (wandering trader)" (`specs/testworld/natural-world.md`).
