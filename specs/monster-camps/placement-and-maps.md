<!-- dte:C1,B15,B17,B21 -->
# Monster camps: how common, and maps

Part of the [Reworked Mobs: monster camps spec](README.md).

**Owner's aim:** not crazy frequent, but frequent enough to replace natural spawns for grinding mobs. Natural surface spawning is cut to 15 %, so re-armable camps are where players farm skeletons and zombies. A player should usually find a camp of each type within a reasonable walk.

**Structure set `monster_camps`:** random spread, **spacing 12 chunks, separation 4** (owner, 2026-11-24: between the first 10/3 and the "two bumps down" 14/5; about 4.5 camps per km²), kept **4 chunks clear of villages** (vanilla outposts do the same). A camp needs fairly flat ground (a rise of at most 6 across it, `MAX_SLOPE`), a dry centre (bogged camps may have up to 2 wet corners, the others none), and its biome at the centre and four corners, so only about 15 % of tries make a camp.

**Biomes** (`has_structure/monster_camp`, 33 land biomes): plains, forests, taigas, snowy biomes, savannas, desert, badlands, swamp, mangrove, windswept hills and forest, sparse jungle, cherry grove, and highlands (windswept gravelly hills and savanna, snowy slopes, stony, jagged and frozen peaks, stony shore). No oceans, rivers, beaches, mushroom fields, deep dark or pale garden. Rough highland ground is still skipped by the slope rule; levelling it is open.

**Measured** (`python3 tools/report.py mobs campDensity`):

<!-- report:camp-density -->
Monster camp density on a normal overworld (seed 20261116, 484 placement cells over 16.78 km^2 round origin; vanilla villages ~1-2/km^2, pillager outposts ~0.3-0.6/km^2).

| Kind | Count | Per km^2 | Median nearest (blocks) |
|---|---|---|---|
| All camps | 85 | 5.07 | 251 |
| skeleton | 36 | 2.15 | 406 |
| zombie | 39 | 2.32 | 319 |
| husk | 2 | 0.12 | 1916 |
| stray | 2 | 0.12 | 2504 |
| bogged | 6 | 0.36 | 1848 |
<!-- /report:camp-density -->

Earlier spacings tried: 10 gave 5.9/km², 16 gave 2.3/km². Spacing is one number in the data file to tune after playtests.

## Maps (owner)

**Cartographer villagers sell maps to our places**, the way they sell ocean monument maps (shared with `specs/graveyards.md` and `specs/mob-factory/README.md`). Each costs a compass plus emeralds, like vanilla's:

| Map | Level | Emeralds | Marks |
|---|---|---|---|
| Graveyard Explorer Map | apprentice (2) | 8 | the nearest crypt yard, red X |
| Monster Camp Explorer Map | apprentice (2) | 8 | the nearest camp, white X |
| Fabricator Explorer Map | expert (4) | 20 | the nearest **Ancient Fabricator** structure (`locate_offset [8, 0, 8]` marks its origin) |

- They join vanilla's trade pools for those levels, so a cartographer offers them now and then among its usual trades.
- Fabricator office chests hold **no** Fabricator Explorer Map (owner); it is only sold by cartographers.
- **Data, vanilla systems:** structure tags `bubbas_reworked_mobs:on_graveyard_maps` (crypt_yard), `on_camp_maps` (monster_camp) and `on_fabricator_maps` (ancient_fabricator); villager trades `data/bubbas_reworked_mobs/villager_trade/cartographer/{graveyard,camp,fabricator}_map.json` (vanilla `exploration_map` + `filtered` on map id; `filled_map` with an `item_name`); added to `#minecraft:cartographer/level_2` and `level_4` (`replace: false`). Map names are in the lang file. 26.3 has no map colour component, so the maps keep the default look.
