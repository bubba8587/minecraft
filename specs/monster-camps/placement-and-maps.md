<!-- dte:C1,B15,B17,B21 -->
# Monster camps: how common, and maps

Part of the [Reworked Mobs: monster camps spec](README.md).

**Owner's aim:** not crazy frequent, but frequent enough to replace natural spawns for grinding mobs. Natural surface spawning is cut to 15 %, so re-armable camps are where players farm skeletons and zombies. A player should usually find a camp of each type within a reasonable walk.

**Structure set `monster_camps`:** random spread, **spacing 12 chunks, separation 4** (owner, 2026-11-24: between the first 10/3 and the "two bumps down" 14/5; about 4.5 camps per km²), kept **4 chunks clear of villages** (vanilla outposts do the same). A camp needs fairly flat ground (a rise of at most 6 across it, `MAX_SLOPE`), a dry centre (bogged camps may have up to 2 wet corners, the others none), and its biome at the centre and four corners, so only about 15 % of tries make a camp.

**Biomes** (`has_structure/monster_camp`, 33 land biomes): plains, forests, taigas, snowy biomes, savannas, desert, badlands, swamp, mangrove, windswept hills and forest, sparse jungle, cherry grove, and highlands (windswept gravelly hills and savanna, snowy slopes, stony, jagged and frozen peaks, stony shore). No oceans, rivers, beaches, mushroom fields, deep dark or pale garden. Rough highland ground is still skipped by the slope rule; levelling it is open.

**Measured** by the client part `camps` (seed 20261116, every placement cell within 2048 blocks of spawn, 16.8 km²) **at the earlier spacing of 10**:
- 5.9 camps per km²: skeleton 2.6, zombie 2.7; husk, stray and bogged 0.2 each (they depend on how much desert, snow and swamp there is; this seed has little near spawn).
- Typical distance to the nearest camp of a kind (median over a grid of points): skeleton ~360 blocks, zombie ~340. Husk, stray and bogged ~1700-2200 ("find a desert, snowfield or swamp, then there are a few").
- Other spacings tried: 12 gave 4.5/km² (nearest ~350-400), 16 gave 2.3/km² (nearest ~500-580). Spacing is one number in the data file to tune after playtests.

## Maps (owner)

**Cartographer villagers sell maps to our places**, the way they sell ocean monument maps (shared with `specs/graveyards.md` and `specs/mob-factory/README.md`). Each costs a compass plus emeralds, like vanilla's:

| Map | Level | Emeralds | Marks |
|---|---|---|---|
| Graveyard Explorer Map | apprentice (2) | 8 | the nearest crypt yard, red X |
| Monster Camp Explorer Map | apprentice (2) | 8 | the nearest camp, white X |
| Fabricator Explorer Map | expert (4) | 20 | the nearest **Ancient Fabricator** itself (its teleporter pad), within 3000 blocks |

- They join vanilla's trade pools for those levels, so a cartographer offers them now and then among its usual trades.
- Fabricator office chests hold **no** Fabricator Explorer Map (owner); it is only sold by cartographers.
- **Data, vanilla systems:** structure tags `bubbas_reworked_mobs:on_graveyard_maps` (crypt_yard) and `on_camp_maps` (monster_camp); villager trades `data/bubbas_reworked_mobs/villager_trade/cartographer/{graveyard,camp,fabricator}_map.json` (vanilla `exploration_map` + `filtered` on map id; `filled_map` with an `item_name`); added to `#minecraft:cartographer/level_2` and `level_4` (`replace: false`). Map names are in the lang file. 26.3 has no map colour component, so the maps keep the default look.
- **The Fabricator map's X** (owner: a city X was wrong): our own item modifier `bubbas_reworked_mobs:fabricator_map` (`factory/FabricatorMapFunction`) finds the site with `FabricatorSites.nearest`, as `ancient_fabricator locate` does (`FabricatorTuning.MAP_SEARCH_RADIUS` 3000), then does what vanilla's `exploration_map` does (`MapItem.applyNewSavedData`, zoom 2, `renderBiomePreviewMap`, a trial-chambers X on the pad).
