<!-- dte:C1,B15,B17,B18 -->
# Spiders: giant spider lairs (owner, 2026-12-10)

Part of the [Reworked Mobs: spiders spec](README.md). Giant spiders come only from lairs; no biome spawns them.

## The owner's design

- **A lair, like a monster camp but made of trees** (owner): a worldgen structure with its own giant, which comes back while a web still stands; **tear down every web to stop it for good**, with particles when it clears.
- **Heavy webbing** (owner: "a significant amount of webbing").
- **Advancements** for entering a lair, slaying its giant and clearing it.
- **Biomes** (owner): jungle, bamboo jungle ("dense enough") and both old-growth taigas (pine and spruce: "the tall-podzol-forest biomes").
- **It brings its own trees, real ones** (owner): vanilla's own giant trees, never hand-built trunks, so a lair never depends on what the forest grew.
- **Dense in the middle, fading out** (owner): web placement, both cobweb blocks and spun webs, crowds the middle and thins toward the trees, the cobweb hanging as an upside-down dome, thickest at its top middle; the webs themselves are unchanged.
- **High in the air** (owner): the webbing hangs up in the trees: an upside-down dome of cobweb hanging over the glade between the crowns, the spun webs, the home web and the cocoons all high up.
- **A loose ring** (owner): the trees aren't set out on a neat circle: each stands nearer or farther, unevenly spaced, with ordinary trees scattered round the outside.
- **Prior art (inspiration only, nothing recreated):** Tolkien's Mirkwood spiders (a lightless forest with thick webs strung between the branches, prey wrapped and hung in the trees) and Shelob's lair (a way in choked with webs). Taken from them: webs strung high between the trees, the curtains that wall the glade with one way in, the cocoons hung overhead, bones on the floor. Sources: [Tolkien Gateway, Flies and Spiders](https://tolkiengateway.net/wiki/Flies_and_Spiders), [LOTR wiki, Spiders](https://lotr.fandom.com/wiki/Spiders), [Tolkien Gateway, Torech Ungol](https://tolkiengateway.net/wiki/Torech_Ungol), [Encyclopedia of Arda, Shelob's Lair](https://www.glyphweb.com/arda/s/shelobslair.html).

## What the player sees

- **The build** (`LairPiece`): built whole from the chunk holding its centre (the middle of the start chunk). Worldgen lets a piece write one chunk out, as vanilla's own structures do when they place trees, so the lair comes out the same in any chunk order. In this order:
  - **a glade** 7 across the middle: cleared of trees, bamboo and plants, a podzol, coarse dirt and rooted dirt floor;
  - **6-8 giant trees**, vanilla's own (`mega_jungle_tree` in jungles and bamboo jungles, `mega_spruce` in old-growth spruce taiga, `mega_pine` in old-growth pine taiga): 11 out from the centre ±2, unevenly spaced (each up to 0.3 of an even gap off), each grown from a seed picked so its trunk stands at least 22 above the glade (vanilla's range: jungle 10-31, spruce and pine 13-30), and forced (owner): stood on the highest of its four ground columns on a 2x2 of podzol with dirt packed under it, and if vanilla still refuses, the trunk's way cleared of everything but wood and leaves and grown again; trunk webs and curtains go only on trees that stand;
  - **3-6 ordinary trees** of the same kind (`jungle_tree`, `spruce`, `pine`) scattered 14-18 out;
  - the glade floor's leavings: cobwebs gathered toward the middle (14% there, none at the edge), bone blocks, skeleton skulls and brown mushrooms, none within 2 of a trunk;
  - **the web dome** (owner: an upside-down hemisphere), its flat top 17 up and its cobweb crowded at the top middle, thinning outward and downward: 95% full there falling to 8% at the edge and 6 down (by the 1.6 power of the distance left, the depth counting as 6 blocks to the edge's 15), only a 15% share of that scattered in the layer above the top, and strands hanging from it, more and longer (up to 6) toward the middle;
  - **web curtains** between neighbouring trees up to the dome's top, out at the edge so kept light: 8% low down to 30% at the top; at the way in, only from 7 up, so the ground there is open; a few cobwebs clinging round every trunk, more higher up.
- **Woken** (a survival or adventure player within 48 blocks, every chunk of the lair loaded), the first time:
  - its **spun webs** go up, crowded in the middle: the home web 10 up over the centre, 6 more 3 out round it (8-11 up), one across every gap between trees (the giant's 5-web cap doesn't apply to these);
  - **2 cocooned animals** (pig, sheep or chicken) hang from the web dome;
  - **its giant comes out** in the glade: persistent (never despawns), holding the 3x3 chunks centred on the lair's as its [territory](territories.md) (its whole 22-block reach) with the lair's webs as its own.
- **Coming back** (like a camp): a lair with no giant and at least one web standing rolls each new day, while nobody is within 96 blocks, a 1 in 3 chance of a new giant, which comes out the next time someone is near.
- **Clearing it:** tearing down every web (3 hits, shears or fire each; the giant's own new webs count too) clears the lair for good. A cleared lair never gets another giant. The cue: a low spider death shriek and a vault powering down, a burst of silk, 600 flakes of drifting white ash and a ring of puffs round the glade. Any web torn down anywhere now puffs silk along its strands.
- **Advancements** (Wild tab): *Walk Into My Parlour* (step into a lair; vanilla's location trigger on the structure), *Itsy Bitsy* (slay a giant spider; now under it), *Spring Cleaning* (goal: tear down every web in a lair; everyone within 8 blocks of the lair's square).

## Numbers (SpiderTuning `LAIR_*`, structure set `spider_lairs`)

| What | Value | Next to |
|---|---|---|
| Placement | random spread, spacing 16 chunks, separation 6, 4 chunks clear of villages | jungle temple 32/8, our camps 24/8: lairs get 4x a jungle temple's tries per area, but only in four rare biomes |
| Site | the start chunk's middle and 4 points 12 out all in a lair biome and dry; at most 5 blocks of slope; at or over sea level | jungle temples check only the biome |
| Size | reaches 22 from the centre; giants 6-8 at 11 ±2, trunks 22+ tall; glade 7; web dome topped 17 up | a medium camp is 21 across; a vanilla giant jungle tree averages 20 tall |
| Woken / away | 48 / 96 blocks | camps: the same |
| New giant while away | 1/3 a day, only with a web standing | camps: 1/3 a day while unlooted |
| Spun webs / cocoons | 1 home + 6 round it, one per gap / 2 | a roaming giant's cap: 5 webs |

- Seed 20261122 (the natural test world): the nearest lair is in its SPOTS.txt; a giant tree vanilla won't grow (a slope or rock in its way) leaves a gap in the ring rather than stopping the lair.
- World-wide rarity is the owner's to judge by play (CLAUDE.md); these are the defaults.

## Player-action table

| The player | The lair does |
|---|---|
| comes within 48 (not creative or spectator) | wakes: webs, cocoons and the giant the first time; a due giant comes out |
| steps inside | *Walk Into My Parlour* |
| fights the giant | the giant's own [mind](giants.md#the-giants-mind) (little spiders, territory) |
| kills the giant, webs still up | nothing at once; a 1/3 roll each day while everyone is 96+ away; a new giant the next visit |
| tears down a web | silk puff; the lair forgets it at its next check (every second while someone is within 96) |
| tears down the last web | cleared for good: the cue and *Spring Cleaning* |
| leaves and comes back with the giant alive | nothing new: one giant at a time |

The lair checks every 20 ticks (`LAIR_CHECK_TICKS`), only with all its chunks loaded, and finds natural lairs from the structure references of loaded chunks within 4 chunks of a player. It keeps its state in a level attachment (`spider_lairs`): webs, giant, due, cleared.

## Not vanilla, and why

- **Waking, refilling and clearing** are our own (vanilla structures have no such state); they follow monster camps' rules and distances so the two read alike.
- `SpiderLairs.dress` places its spun webs at random angles round the glade (`random-spot`): where a web hangs, not a place for a mob to go.
- `SpiderLairs.cocoons` hangs its prey at random spots under the web dome (`random-spot`): where a cocoon hangs, not a place for a mob to go.
- **The whole lair builds from one chunk** instead of each chunk building its own part (as camps do): vanilla's trees spill into the next chunks, and webs placed by another chunk first would stunt them, so only a single pass is the same every time.

## Tests

- Core: `ReworkedMobsCoreGameTest.spiderLairWakesWithWebsAndItsGiant`.
- Milestone `SpiderLairGameTest`: `tearingDownEveryWebClearsTheLair`, `aStandingWebBringsANewGiant`, `lairsBuildTheSameInAnyChunkOrder`, `giantsComeOnlyFromLairsInTallForests`.
- Client part `lairs` (`SpiderLairClientGameTest`): the natural lair at seed 20261122 from above, outside its way in, in its glade and up at its web dome; a jungle, a spruce and a pine lair built on a flat world, each from outside and up from its glade.
- Commands: `/bubbas_reworked_mobs spider lair [jungle|spruce|pine]` builds one where you stand (it wakes when a survival player comes near).
