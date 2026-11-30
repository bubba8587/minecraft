<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: worldgen: one beside every ancient city; commands

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

## Worldgen: one beside every ancient city

- **Where:** sites are worked out from the seed, never stored.
  - For each ancient-city grid cell (vanilla's own `ancient_cities` placement, read from the structure set, so datapacks that move cities move Fabricators), the candidate city chunk is checked with the city's biome test: the biome at the chunk corner at y -27 must be in the city structure's biome set. Vanilla's test uses the centre piece's middle, so very rarely the two could disagree.
  - The Fabricator stands **150 blocks** from the city's centre (clear of the city's pieces, which reach 116) in a seeded direction, with the deck at **y -50** (city floors are about -51).
  - It is turned in quarter turns so its front faces the city. Its mob is seeded from the five.
- **The tunnel** runs from the front of the cavern straight (with a slight wander) toward the city's centre at deck level, easing down to the city floor, and stops 70 blocks from the centre.
  - It cuts its own gap through whatever of the city's outer ring is in its way (it is placed after the city).
  - A polished and chiseled deepslate **doorway** frames the passage 96 blocks from the city's centre.
  - The tunnel floor is deepslate tiles. Its sides are only touched where the world holds liquid (sealed with deepslate).
  - A hand-placed Fabricator (no city) has a winding entrance tunnel climbing out the front (+z), 5 wide, about 40 blocks long.
- **Placement:** a worldgen feature (`bubbas_reworked_mobs:ancient_fabricator`, every overworld biome, last decoration step, so after the city and the deep dark's sculk) places, per chunk, the part of the build inside that chunk.
  - Cost per chunk: a cheap seed hash and one biome lookup per nearby cell (cached), plus a rough distance test.
  - Only chunks near a cavern or its tunnel work out the design (cached for the last 6 sites).
  - Sculk patches grow from their seed chunk, as the cities' do. Chest loot tables are set at placement.
- **First run:** what worldgen can't do waits for the first time a player comes near (`Fabricators.prepare`, saved):
  - the patch shriekers are set to can't-summon;
  - the pad and its lamps are cleared of sculk;
  - the jukebox gets disc 13;
  - the Warden is spawned;
  - with Reworked Beacons, the floor beacon is loaded.
- **Verified in the client test (seed 20261116):** the Fabricator nearest spawn generated whole at (2515, -50, 850), and the structure manager confirms a real ancient city at its city spot. Screenshots `fabricator-worldgen`, `fabricator-city-door-nightvision`.
- **Saved data:** hand-placed Fabricators (`here`/`build`) are **saved with the world** (`bubbas_reworked_mobs:fabricator_sites`) and run like natural ones. Per-site state (prepared, Warden spawned, beacon loaded, broken) is in `bubbas_reworked_mobs:fabricator_states`.

## Commands (ops)

- `/bubbas_reworked_mobs ancient_fabricator here <mob> [seed]` builds one with the platform's middle at the player's feet.
- `ancient_fabricator build <pos> <mob> <seed> <turns>` builds one at a position, turned 0-3 quarter turns.
- Mobs: zombie, skeleton, creeper, spider, enderman.
- `ancient_fabricator locate` names the nearest one (natural or hand-placed) within 3000 blocks, its mob, and whether it still runs.
