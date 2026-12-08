<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: milestone test objectives

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

**Test isolation:** each test builds a whole Fabricator far from the test grid with forced chunks and runs it without a player. Every site has its own absolute spot (x 30000 + n x 256), forced chunks are counted per chunk, and the site, chunks, entities and players are cleaned up when the test is done, pass or fail (`TestCleanup`, `TestAreaCleanupMixin`).

- **Core** (`ReworkedMobsCoreGameTest`, body in `MobFactoryGameTest`): `fabricatorSendsItUpAndItWakesReworked`: the drop lands limp on the pad (looking down, unhurt, silent, no target), the lamps count, the lift, it's sent up, and it wakes as a watcher creeper.
- **Milestone** (`MobFactoryGameTest`):
  - `redstoneStopsTheTeleporter`: the count never starts, lamps dark, the mob stays, nothing sent;
  - `breakingTheHiddenSpawnerStopsItForGood`: once a mob has dropped, the spawner is broken; broken is saved, the deck mob wakes, no more drops;
  - `wardenWakesWhenItHearsAPlayerAtTheMachine`: one Warden, passive and persistent, wakes angry at a survival player at the floor beacon;
  - `wardenWaitsForADifficultyThatAllowsIt` (environment `fabricator_peaceful`): first run on Peaceful spawns no Warden and doesn't mark it spawned; on Normal it comes;
  - `wokenWardenDigsHomeNotAway`: a woken Warden left on the pad with its dig cooldown run out digs, isn't removed, and stands passive at its window;
  - `passiveWardenTurnsGraduallyToWatchThePad`: a passive Warden set facing away turns at most 10 degrees a tick (no snapping) and within about 2 s faces what it watches, body following;
  - `floorBeaconDebuffsPlayers`: a survival player by the pad has a lowered block break speed from the floor beacon's Mining Fatigue gem within 90 ticks. Its Fabricator also carries the secrets checks: the tell is chiseled over a ladder; reject and buried chests carry their tables and the buried ones can open; the throat holds twisting vines; the intake is open; the spawner is where the design says and hidden on all six sides;
  - `officeTableHoldsAGemPool`: the office table's gem entries sit behind a random_chance;
  - `officeGemsCarryTheirEffect`: office-chest gems (seeded rolls until one turns up) carry their effect component (they came out blank when the entries used the pre-26.x `functions` key);
  - `lootFilesUseCurrentKeys`: no `bubbas_*` loot table or item modifier on the server uses an old-form key (`"function"`, `"functions"` outside a sequence, a `"conditions"` list);
  - `chestTablesRollTheirLoot` (no Fabricator built): reject and buried tables roll items, reject gear comes out damaged, every office chest holds valuables and a treasure;
  - `realStructureGeneratesOnNormalOverworldAndRoundTrips`: `ancient_fabricator` generates valid `FabricatorPiece` starts on a normal overworld, `locate_offset` matches piece origin X/Z, and both standalone and city-linked pieces round-trip through NBT.
- **Client part `factories`** (`FactoriesClientGameTest`):
  - the look shots, one per camera: the overview, intake and lower-front shots as in play only; the city door with night vision only;
  - the secrets shots (`secrets(...)`), printing `[fabricator] design blocks ...` with the intake, terrace and causeway light;
  - `factory-countdown`: a deactivated zombie on the pad mid-count;
  - `factory-lift`: all lamps lit, lifted;
  - `factory-burst`: the moment it fires, the departure burst over the pad (preview `docs/previews/factories/fabricator-burst.png`);
  - `factory-arrival`: the zombie limp on the surface at night in its particles;
  - `factory-worldgen` and `factory-city-door-nightvision`: the natural Fabricator nearest spawn and its doorway, with the "real ancient city there: true" check printed.
- **Not yet tested (objectives):**
  - with the surface lit and a dark cave pocket 20 above the pad, a deactivated zombie fired from the pad arrives in the pocket;
  - a natural (unforced) site rests before its first drop and between counts;
  - a ward over the drop point stops drops while a deactivated mob already on the pad is still lifted and sent (a ward through `api/Endermen.keepOut`, or a real Totems & Artifacts ward, both on the test game);
  - a player riding the pad lands on the surface;
  - the Warden ignores its jukebox after waking;
  - taking the gem out of the floor beacon ends its effect;
  - a pile caps at 12;
  - the Fabricator survives a save and reload (sites, states, persistent deactivated mobs);
  - `ancient_fabricator locate`;
  - a natural Fabricator near every city in a large area;
  - a natural (city-turned) Fabricator's causeway meets its city tunnel;
  - the hut lands on the side away from a leaning causeway.
