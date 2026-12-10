<!-- dte:C1,B15,B17,B19 -->
# Ancient Fabricators: worldgen and commands

Part of the [Reworked Mobs: Ancient Fabricators spec](README.md).

## Worldgen: real structure in the deep dark

- **Where:** a real `Structure` (`bubbas_reworked_mobs:ancient_fabricator`, `FabricatorStructure` / `FabricatorPiece`, see [real-structures.md](real-structures.md)) with its own random-spread structure set `ancient_fabricators` (spacing 24, separation 8, salt `20261203`, `locate_offset: [8, 0, 8]`, `exclusion_zone` 8 chunks from `minecraft:ancient_cities`) in `#minecraft:has_structure/ancient_city` (deep dark).
  - At `STRUCTURE_STARTS`, the biome at the chunk middle at `y = -27` must be deep dark, and no ancient city may sit within 128 blocks.
  - When an ancient city sits **128–195 blocks** away, the Fabricator turns in quarter turns so its front faces the city and digs a tunnel into the city's outer ring (stopping 70 blocks from the city's centre, keeping the tunnel end within the 8-chunk structure reference radius).
  - Otherwise, the Fabricator stands alone with its winding 40-block entrance tunnel climbing out the front (+z).
  - Deck height is **y -50** (city floors are about -51); its mob is seeded from the five.
- **The tunnel** (when city-linked) runs from the front of the cavern straight (with a slight wander) toward the city's centre at deck level, easing down to the city floor, and stops 70 blocks from the centre.
  - It cuts its own gap through whatever of the city's outer ring is in its way (`step: underground_decoration`, placed after the city).
  - A polished and chiseled deepslate **doorway** frames the passage 96 blocks from the city's centre.
  - The tunnel floor is deepslate tiles. Its sides are only touched where the world holds liquid (sealed with deepslate).
- **Placement:** `FabricatorPiece` carries a cheap conservative bounding box at `STRUCTURE_STARTS` (so `/locate`, explorer maps and the Totem of Seeking never compute `FactoryDesign`), and `postProcess` places each chunk's slice lazily via `FactoryDesign.placeIn`.
  - Sculk patches grow from their seed chunk, as the cities' do. Before a slice grows its patches, it places the build in the neighbouring chunks within a patch's reach (13 blocks round each seed; worldgen may write one chunk out), so a patch spreads over the finished build instead of stopping at an unbuilt chunk border. A slice placed later keeps sculk a patch already grew over it (sculk over a block the world-gen spreader may replace; a vein, sensor, shrieker or catalyst over air where the build leaves its support). Each patch's shriekers are set to can't-summon right after it grows. Chest loot tables are set at placement.
  - Walls and bars settle their connections after each slice, those one block over its border too (their neighbours here are built now), so a wall cut by a chunk border joins both sides whichever chunk generates first. A block already as the build wants it is left alone. Milestone `MobFactoryGameTest.builtChunkByChunkItSettlesAcrossBorders` builds a site slice by slice in a mixed chunk order and checks every wall and bar, every vein's support and every shrieker.
  - The op command and tests build the whole thing at once on the live level (`FactoryDesign.place`). Chunks loaded but not yet ticked still hold worldgen's block entities as pending tags (`LevelChunk.pendingBlockEntities`, made real in `postProcessGeneration` when the chunk first ticks), and `LevelChunk.removeBlockEntity` doesn't clear those, so overwriting a sculk sensor or shrieker there used to log vanilla's "Tried to load a DUMMY block entity" later. `place` first makes them real (`LoadedBlockEntities.promotePending`, vanilla's own `getBlockEntity` promotion), as every command build does (`ClippedBuild.buildNow` for camps, outposts, crypt yards and trader posts; `CairnSite.buildAll`). Natural generation never warned: it writes to `ProtoChunk`s, whose `removeBlockEntity` clears pending tags too. Milestones `MobFactoryGameTest.placingLeavesNoPendingBlockEntities` and `GravesGameTest.commandBuildsLeaveNoPendingBlockEntities`.
- **First run:** what worldgen can't do waits for the first time a player comes near (`Fabricators.prepare`, saved), and for the blocks it touches (pad, lamps, jukebox, Warden spot, floor beacon) to be loaded: it never loads a chunk, and tries again each tick until they are:
  - shriekers in loaded chunks are set to can't-summon (worldgen already did its own; this catches sites built before it did);
  - the pad and its lamps are cleared of sculk;
  - the jukebox gets disc 13 (it loops: the empty chest on top puts it in playlist mode);
  - the Warden is spawned;
  - with Reworked Beacons, the floor beacon is loaded.
- **Saved data:** hand-placed Fabricators (`here`/`build`) are **saved with the world** (`bubbas_reworked_mobs:fabricator_sites`) and run like natural ones. Per-site state (prepared, Warden spawned, beacon loaded, broken) is in `bubbas_reworked_mobs:fabricator_states`.

## Commands (ops)

- `/bubbas_reworked_mobs ancient_fabricator here <mob> [seed]` builds one with the platform's middle at the player's feet.
- `ancient_fabricator build <pos> <mob> <seed> <turns>` builds one at a position, turned 0-3 quarter turns.
- Mobs: zombie, skeleton, creeper, spider, enderman.
- `ancient_fabricator locate` names the nearest one (natural or hand-placed) within 3000 blocks, its mob, and whether it still runs.
