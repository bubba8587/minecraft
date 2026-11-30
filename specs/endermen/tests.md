<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: milestone test objectives

Part of the [Reworked Mobs: endermen spec](README.md).

**Core** (every build, `ReworkedMobsCoreGameTest`):
- `endermanBuilderDeliversCairnBlock`: a builder carrying a missing block completes the cairn.

**Milestone, `CairnTradeGameTest`:**
- `tradePadTakesAndAnswers`: a built cairn has a pad (purpur under the spot, the spot not a design block). An item on it brings one enderman that looks at it and doesn't take it while it stares; it's taken once the stare is over and the enderman leaves. It isn't answered early, is answered once due, and the answer isn't taken back. An empty pad does nothing.

**Milestone, `EndermanGameTest`:**
- `terrainOracleAnswersFlatLayersAndCairns`: a regenerated superflat column equals the generator's; a cairn's design is the target inside its site.
- `cairnDesignsVaryAndUseOnlyEndBlocks`: 108 designs are deterministic per seed, with varied heights, sizes and trunk counts; only End blocks in the structure (including end stone brick stairs and walls and magenta, purple and pink glass), none natural, never obsidian; every cairn has offerings and rods; the tallest rod is the pointer, faces the stronghold and is the only one at that height; TNT present but rare. Then 2000 more designs: every form turns up, they average under 1 ms, and none has more than 120 End blocks.
- `endermanTakesStrayBlockAndFillsHole`: cobblestone on open ground is taken and fills a stone hole as stone.
- `busyEndermanIgnoresEyeContact`.
- `trampleFarmlandBackToDirt`.
- `breakingCairnAngersEndermen`: a floor block doesn't; a cairn block angers all around; hitting one near a site angers the others.
- `siteSpawnsBuildersUpToItsCap`: random natural spawns and spawner endermen and creepers stay vanilla, cairn spawns are caretakers; an unfinished site spawns exactly up to its cap (or one past it for a bottleneck builder), close to the site; newcomers include builders carrying a missing block destined for its spot.
- `wardStopsSpawningAndWork`.
- `carryingCaretakerStillDespawns`.
- `outOfOrderBuildersFinishHalfBuiltCairn` (environment `enderman_relay`, night): builders arriving out of order at a half-built cairn set blocks down and others bring them in; the cairn finishes within a night with no builder idle, and no builder leaves with a block the cairn still needs. Setup: a 93-block cairn, seed 1234, radius 8, built to one above its origin, 49 builders every 2 s carrying the missing blocks top first, each homed on the cairn as `cairn builders` builders are. Finished tick 2300-2700 (once 4100), 32 to 48 set-downs, longest idle carry 14-15 ticks, farthest carrier 16-18 blocks out. It turns the cairn spawner rule off and force-loads the field's chunks while it runs, then restores both (pass or fail).
- The game test world is superflat, so live tests stand in a target for their field (`TargetWorld.overrideTerrain`, through `EndermanGameTest.overrideTerrain`), and endermen judge nothing elsewhere on the test server. Every test's terrain stand-in and hand-placed cairn (`EndermanGameTest.site`) is undone when the test is done, pass or fail (`TestCleanup`): a failed test once left its stand-in over a neighbour's field and failed it too.

**Milestone, `EndermanMindsGameTest`** (the mind's ways out, [the caretaker's mind](minds.md#tests)): `builderWithNowhereToPutItsBlockLeaves`, `builderWalledOffFromItsSpotGivesUp`, `playerStandingWhereTheBlockGoesIsSkipped`. Trace `MobsReports.endermanWalledOff`.

**Milestone, `EndermanTotemsGameTest`:**
- `rippleRestoresGroundButNotBuilds`: checks its own ripple is done (`Ripples.running(level, centre)`); other tests' pulses share the level.
- `offeringLaidOncePerCairn`.
- `pulseOddsTerrainOverOre`: ten pulses at 0.12/0.012 over a dug-out field with ore two below the surface. The first pulse fills 5-22 % of 243 terrain cells; after ten, terrain > 50 %, ore < 30 % and under a third of terrain; ore spots only ever air or ore.
- `bigPulseCoversItsAreaWithinBudget`: a radius-170 pulse at chance 0 (changes nothing) over ~396 force-loaded chunks, four times the terrain cache, with each chunk's terrain held to 50 ms (`TerrainOracle.MIN_BUILD_MILLIS`) and ticks held to 20 a second: every chunk and column worked, none skipped, and no tick looks at more than `RIPPLE_BLOCKS_PER_TICK` plus one column's worst case. Prints `[endermen] big pulse ...` (chunks, ticks, most blocks and ms in a tick). About 55 s, most of it the 20-a-second pace; it slows the rest of its batch to that pace while it runs.
- `pulseRepeatsAndBuilds`: chance 1: re-dug blocks come back on the next pulse; stone in an ore spot stays stone; a plank keeps its columns untouched.

**Milestone, `CairnTradeGameTest`:**
- `tradePadsSitInDifferentPlaces`: ten cairns, including the test world's seeds 11, 22, 33 and 44, all have pads at different offsets, and all seven cairn forms get a pad.
- `tradeTableAlwaysAnswers`: 2000 rolls, never empty, more than 15 kinds, rare discs and sniffer eggs among them.
- `heldItemLaysOnTheGround`: one at a time, not on top of a display, not in mid-air.
- `hittingTheStaringEndermanCallsTheTradeOff` (environment `enderman_trade_hit`): hit mid-stare, it leaves TRADE and turns on the player within a second; the trade goes nowhere, the item stays, and the enderman loses its taker tag.
- `aWardEndsTheStare` (environment `enderman_trade_hit`): a ward put over the cairn mid-stare takes the enderman out of TRADE within 3 ticks; the check trades nothing, drops the stare and the taker tag, the item stays; once the ward is gone the offer trades again.
- `answerForATakenPadLiesBesideIt`: a second item laid while the answer is away stays on the pad, the answer lies beside it, and the next check treats the second item as a new offer.

**Client parts:**
- `endermen` (`EndermenClientGameTest`, a default-preset world, seed 20261116): `cairn-1-stub` to `cairn-3-stub` (the three sites nearest spawn as generated) and `enderman-carrying` (an enderman carrying a purpur pillar).
- `cairnforms` (`CairnFormsClientGameTest`): one finished cairn of each form plus three more seeds on a flat world, from the north-west: `cairn-form-<form>-<seed>` and `cairn-forms-row`; prints each one's block counts.
- `trading` (`CairnTradeClientGameTest`, `-PclientTests=trading`, real key presses):
  - `trade-pad-cairn-a-above`, `trade-pad-cairn-b-above`: two cairns (seeds 2026 and 11) from above, each with its pad in its own spot;
  - `trade-pad`;
  - `trade-enderman-staring`: the enderman beside the pad, its head bowed toward the offered rotten flesh;
  - `trade-offered`: a survival player sneaks and middle-clicks rotten flesh onto the plinth, 5 → 4 in hand;
  - `trade-answered`: the courier enderman and its answer on the plinth;
  - `laid-on-grass`: an apple laid on grass, and a plain middle click lays nothing.

**Not yet tested (objectives):**
- Day leave: a caretaker under open sky at noon is gone within 60 s; a name-tagged one and one in the dark stay.
- Cairn spawning still runs with `spawn_mobs` false and stops with `spawn_monsters` false.
- A `cairn here` site is still a site after the level is saved and reloaded (the test world's verify step checks it with `cairn locate`); `cairn builders` builders complete a cut-down cairn.
- A high cairn block is reached by teleporting onto the cairn.
- A stray flower is fetched for an offering.
- A liftable unnatural block is taken only sometimes; planks and glass never.
- A torn-down cairn drops back to the unfinished rate and a repaired one returns to the high rate (spawning numbers checked as functions only).
- The vigil ring forms around a complete cairn and breaks up when it's damaged (checked in the test world tour, `cairns_vigil`).
- The footing feature places only natural offerings, no End blocks.
- Endermen keep out of a ward placed by Totems & Artifacts (needs both mods; `WardingGameTest` could call `api/Endermen.isKeptOut`).
