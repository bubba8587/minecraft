<!-- dte:B15,B16,B22 -->
<!-- covers: mods/bubbas_wanderings/* -->
# Bubba's Wander (spec)

**Status: started.** Mod id `bubbas_wanderings`; display name **Bubba's Wander** (Wander sites that generate Wanderite). Player pages: `player-docs/Projects/Bubba's Wander/` (an overview, Wander Sites, a page per site kind, Wanderite, Block of Wanderite, Wandering Visitors, Wanderite Trades). Small puzzles all over the world, above ground and in caves, in the spirit of Breath of the Wild's Koroks: notice something odd, put it right, and a **Wanderite** pops out. Wanderite buys a top trade tier ([Wanderite trades](visitors.md#wanderite-trades)) at the Wandering Trader and the three Wandering Visitors, who live in this mod ([Wandering Visitors](visitors.md#wandering-visitors)).

## Owner's rules

- **Dense, tiny, about noticing** (owner): many small sites, each a few blocks, above and below ground, rewarding a player who spots something out of place.
- **Natural vanilla blocks only** (owner; B15 fewNewBlocks): no polished stone in caves, no item frames, no target blocks, no new blocks. Flower pots on a little wooden bench are "pushing it" but allowed, since villagers use them.
- **Every puzzle can be retried** (owner): a site checks only the current state of its blocks, nothing gets used up, and any block of the right kind counts. Puzzles that a wrong move ruins for good (breaking flowers in order, say) are out.
- **No crazy systems** (owner): one small shared system for every kind.
- **Glide courses are fun, not safe** (owner, 2026-12-07): an Elytra with rockets is fast, so rings sit far apart; a course starts on a mountainside and runs out into open air along a curving path with diagonal rings; heights don't have to drop, and a course may go vertical. Rings look old and roughed up.
- **Glide rings are rarer than the other structures** (owner, 2026-12-07): found less often than their 1 in 1,200 chunks, on their own grid; rarity from needing high ground is fine.
- **Sites keep their distance** (owner, 2026-12-07, after a flat tundra crowded with sites and look-throughs): spacing is enforced, not only made rarer by chance. Two surface sites are never closer than about 8 chunks, no surface or shallow cave site comes within 48 blocks of a Wander structure, and no two different Wander structures come within 64 blocks of each other ([Spacing](sites.md#spacing)).
- **Hanging bells hang in big spaces** (owner, 2026-12-07): a 3 by 3 roof, the bell chained down from it, and a 3 by 3 column of air about 10 deep beneath.
- **Wanderite trade tier** at all four traders: the vanilla Wandering Trader, Explorer, Apothecary and Drover (see [Wanderite trades](visitors.md#wanderite-trades)).
- **The Wandering Visitors live here** (owner): the Wandering Explorer, Apothecary and Drover belong to Wander, so all four traders and their Wanderite trades are one mod. Reworked Mobs keeps trader posts and never depends on Wander.

## Parts

- [Sites](sites.md): how a site is recorded, checked and paid; every kind; where each goes; spacing between sites and structures.
- [Structures](structures.md): wishing wells, flagpoles, look-throughs and glide rings.
- [Wanderite](wanderite.md): the item, the Block of Wanderite and the advancements.
- [Numbers](numbers.md): site and structure rates next to vanilla's (`python3 tools/report.py bubbas_wanderings`), and the real-world surveys.
- [Wandering Visitors and Wanderite trades](visitors.md): the three Visitors, the shared spawn pool and the Wanderite trade tier.
- [Tests](tests.md): milestone test objectives.

## Compatibility

Bubba's mods are built and tested as one set (B22 oneModSet). Wander requires Totems & Artifacts, Reworked Mobs and Infused Gems (`fabric.mod.json` `depends`); the build compiles against Totems & Artifacts and Reworked Mobs, and every mod it requires (and theirs) is on the dev and test runtime (`specs/build.md`, "Our mods as dependencies").

| Mod | Adds | Status |
|---|---|---|
| Totems & Artifacts | Cave rune patterns and surface rune monoliths, carved and checked through its Chisel (with middle-click pick-block rune copy) and `api/RuneCarvings.CARVED`. Wander structures excluded from `Totem of Seeking` via `#c:hidden_from_locator_selection`. A Relic Map Shred among the Explorer's emerald sales. | built |
| Reworked Mobs | Its trader posts draw arrivals from the Visitors' pool (`api/TraderPostArrivals.CHOOSE_TYPE`); the Visitors count for "Open for Business". Inert resting undead beside flagpoles. Non-placeable offerings on Offering Pedestals use `Crypts` `GROUND` loot displays. Worldgen sites keep `CAIRN_MARGIN` (48 blocks) clear of Enderman Cairn candidates (`Endermen.nearCairnCandidate`). | built |
| Infused Gems | Four gem rows (effect, traveler's, fortune, volatile) among the Apothecary's Wanderite trades ([Wanderite trades](visitors.md#wanderite-trades)). | built |

## Kinds still to build

Parked / backlogged by the owner: blocked spring / dry basin (backlogged), ocean Wanderite / sunken reef (backlogged, pending ocean progression review), wayside shelter (possible idea, not as proposed), canopy vine-swing perch (possible idea, tricky placement), glow lichen ceiling constellations (super large, may not fit great).

Dropped by the owner: item frames, target blocks, polished stone in caves, counting or breaking flowers in order, a gap in a treeline, desert wells and abandoned camps (vanilla has both), a fairy ring around a giant mushroom, waterfall plunges (vanilla rivers make waterfalls hard to build), anything in the Nether (Wanderite is an Overworld thing), keyhole tunnel look-through, flower trail, and any finding helpers for Wanderite.

## Not vanilla, and why

- **Rings ride vanilla's player location check** (mixin on `ServerPlayer.doTick` at the `location` trigger) rather than a site-side search for players: sites don't tick, so the only cheap question is "is this player standing in a site?", asked where vanilla already asks it once a second for every player.
- **The solve tune is a short list of notes played from a level tick**, not scheduled block ticks: no block there owns it. It holds only notes still due (four per solve, gone within a second) and is dropped when the server stops.
- **The check hooks `ServerLevel.sendBlockUpdated`** (mixin), not Fabric's events. `PlayerBlockBreakEvents` misses everything that isn't a player's hand, and campfires lit by fire arrows send no game event (`CampfireBlock.onProjectileHit` sets the block silently). One hook on the change itself covers every cause, and costs one chunk-attachment lookup per change.
- **Small sites on vanilla's random spread math, not a placement modifier:** vanilla has no feature placement that keeps features apart; `RandomSpreadStructurePlacement.getPotentialStructureChunk` is vanilla's spacing for structures, used here as-is from the feature, with the numbers in `WanderingsTuning`.
- **`Landmarks`, not one structure set for every kind:** vanilla keeps different structures apart by putting them in one set (villages, nether complexes), but a set picks one structure per region and falls back to the others when it fails, so wells (half their tries build) would fill the regions look-throughs and flagpoles fail in, and glide rings would lose their own grid (owner's rule). Each kind keeps its set; `Landmarks` asks vanilla's own `findValidGenerationPoint` what the other kinds would build nearby.
- **`AbstractVillagerMixin` on `getOffers`:** vanilla offers no hook between a wandering trader's offers being filled and shown, and Fabric's `TradeOfferHelper` only covers villager professions and the vanilla trader's own sets, not the Visitors (subclasses with their own `updateTrades`). The trades themselves are vanilla's data types, loaded and rolled by vanilla code.
- **The spawn pool's `WanderingTraderSpawnerMixin`** (a `@WrapOperation`, so other mods can wrap the same call): vanilla's spawner spawns one hard-coded type.
- **Lily dives ride vanilla's water entry** (mixin at `Entity.updateFluidInteraction`'s `resetFallDistance` call): the fall distance only exists until that call clears it, and there is no event for entering water.
- **Rune patterns listen to Totems & Artifacts' `RuneCarvings.CARVED`** (a Fabric event in its `api` package): carvings are chunk data, not block changes, so `sendBlockUpdated` never sees them.
- **The solved runes' vanish is a short list ticked per level** (like the solve tune), cleared at once if the server stops so no rune stays lit. It takes only the site's own panel: carved faces on the solved side reached from the solved cell through touching carved faces on that plane (`TotemsRunes.panel`), so a player's carvings nearby stay unless they touch the panel. A panel lights in one write per chunk and vanishes in one (`RuneCarvings.lightAllToSpot`, aimed at the air where the Wanderite pops out, and `clearAll`). A monolith lights every carved side of both pillars' columns, within the monolith's height up or down, together (`TotemsRunes.glowAndVanishColumns`, through `RuneCarvings.lightFacesToSpot` and `clearFaces`): one write and one sync per chunk each way for all its sides, not one per side.
- **Well detection by a `WaterFluid.entityInside` mixin:** vanilla has no "item entered water" event; `entityInside` is vanilla's own per-block fluid contact call, so the check costs nothing when no item is in water and needs no scan or timer. A companion `Biome.shouldFreeze` mixin (`BiomeFreezeMixin`) keeps well shaft water liquid during worldgen and snowfall in snowy biomes.
- **Look check on the location trigger** (already hooked for the rings): a per-tick scoping check would cost 20 times as much for no gain. The raycast is vanilla's `ClipContext` block clip.
- **Look-through starts at its pumpkin:** `ChunkGenerator.createReferences` links a structure start only to chunks within 8 of it, so the arch stays within 7 chunks of the pumpkin's start chunk, capping the distance at 120; starting at the pumpkin lets vanilla's `random_spread` separation space pumpkins out. The peak variant keeps its pumpkin within 7 chunks of the start for the same reason.
- **Summit climb and sightline in `Plans`:** vanilla has no "find the local top" or "line of sight over terrain" search; structures that care about ground (the desert well, jigsaw villages) sample `getFirstFreeHeight` (was `getBaseHeight`) the same way, and `Plans.sightline` samples noise heights and biomes along the line.
- **Planning cost: search on vanilla's surface estimate, confirm on exact columns** (`ModStructures.terrain`). An exact height (`getBaseColumn`, what `getFirstFreeHeight` runs) fills a whole noise column, caves and aquifers included; vanilla structures take about 4 per start, and the summit climb, sightlines and glide courses took hundreds to about 2,000, each start planned up to 3 times by `Landmarks` (a `/locate wishing_well` took 3 s on the owner's Tectonic world, 2026-12-07). Every search step now reads `Terrain.rough`: the noise router's `chunk_surface_level` (vanilla's preliminary surface, the one aquifers and surface rules use; Tectonic defines its own), sampled at 16-block corners and blended as vanilla's `interpolated` does. It has no caves, overhangs or jagged peaks and comes in 8-block steps, so every screen allows `ROUGH_SLACK` 8. Only spots that pass read exact columns: the arch, its legs and the ground behind, the pumpkin and the sightline; a summit's last climb (`SUMMIT_EXACT_STEPS` 6 at 2 blocks, then 6 at 1); a course's launch and each ring settled on exact ground (it only rises; the course ends at the first ring that no longer fits). One column read gives both surface and floor. Both are cached per world's noise (`RandomState`), so `Landmarks` re-planning a start reads nothing new.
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

## Open

- Real-world mix: the last full survey (`sitesnatural`, seed 20261207, 1,089 chunks round spawn, before the water layer and before the halving) found 64 sites, about 1 in 17 chunks: lone block 11+8, dig 1+2, campfire 1+2, mushroom ring 3+2, flower ring 3+0, standing stones 8+0, trilithon 3+0, twin boulders 5+0, lily dive 2+0, stepping stones 1+0, flower pots 1+0, pattern 5+2, rune pattern 0+4 (surface + cave). At today's rates the same area held 5 ([numbers](numbers.md)), too few to read a mix from; a wider survey would. Water kinds are rare because few chunks hold the right water; if play shows too few of a kind, raise its weight or column tries.
- Density (owner, 2026-12-07: spacing enforced, then every rate halved the same night): one land try per 20-chunk square, one water try per 14 and one cave try per 17; realized at seed 20261207 on 26.4 wishing wells about 1 in 4,100 chunks, flagpoles 1 in 1,000, look-throughs 1 in 6,700 overall (about 1 in 1,400 in plains and savanna, 1 in 1,700 in snowy plains, the open land they need), glide rings 1 in 6,000 (courses 1 in 10,300) ([numbers](numbers.md)). If look-throughs feel too rare in play, the knob is their set's spacing (28, separation 14), not the 64-block rule.
- Mod icon: none yet (it must be made by a person, B14).
