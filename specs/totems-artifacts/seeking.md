<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Seeking (`seeking/TotemOfSeekingItem`, `SeekKinds`, `Seeker`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

## Targets

- The totem points to a **random target**: a structure or a biome of the holder's dimension, half and half (owner, 2026-11-26). Reaching it records the find and picks the next target from there.
- **Structures:** every structure whose structure set uses a random-spread or concentric-rings placement in this dimension (vanilla's and other mods', e.g. deep-sea fortresses, crypt yards, monster camps; relic vaults use their own placement, so the maps stay the way to them), excluding any structure tagged `#c:hidden_from_locator_selection` (`SeekKinds.HIDDEN`, used by Wander to keep its puzzle structures out of the locator pool; a saved target that becomes hidden rerolls on the next check). A random structure set first, then a random structure in it, so the five village kinds or seven ruined portal kinds don't crowd out the rest.
- **Biomes:** every biome the dimension's biome source can make, never the one under the holder.
- **No POIs** (owner): vanilla only knows POIs in chunks that have generated.
- **Mystery** (owner): the tooltip shows only the count; the target's name appears when it is found. The one totem that keeps a tooltip and a find message (owner, 2026-12-14).
- No target kind possible (e.g. a single-biome flat world without structures): no target, the needle spins.
- No beacon form (owner: none for now; a new beacon mechanic may come later). The statue fills maps (below).

## The search (`Seeker`, never freezing the server)

- **Distance band:** a target is at least 128 blocks (`SEEK_MIN_DISTANCE`) and at most 2000 (`SEEK_REACH`) from where it was picked, horizontally. Nothing in the band: a new kind is picked on the next check.
- **Structures:** vanilla's /locate order for one structure (concentric rings, then the random-spread grid ring by ring, stopping at the first ring with an allowed hit, then past the reach). It **never loads or generates chunks:** a candidate counts when vanilla's quick structure check says a start is there or would be generated there (in rare cases a structure that fails to fit still counts). In the client test world the first result (a stronghold) matched /locate exactly.
- **Biomes:** vanilla's /locate biome order (a square spiral of columns, heights outward from the picker's), every 64 blocks across and up (`SEEK_BIOME_STEP`, `SEEK_BIOME_STEP_Y`), sampling the biome noise only. A hit only counts at or below the ground: the generator's height estimate for that column (`getFirstFreeHeight`, `WORLD_SURFACE_WG`), then down the column every 16 blocks (`SEEK_BIOME_STEP_GROUND`); the spot is the highest such sample (biome noise also answers in the air, where the ground below can differ).
  - **Generated land wins:** a hit in land that already exists counts only if that chunk's saved biomes hold the biome somewhere in the spot's column: read straight from the chunk when loaded, else from its saved file off the main thread (`chunkScanner().scanChunk` with `CollectFields` for `Status` and `sections`, decoded with the level's `biomeContainerCodec`, the way vanilla's `StructureCheck` reads saved structure starts; the search waits for the read). No saved chunk: the noise answer stands (the generator will make it). This matters whenever world generation changed after land was made (e.g. the natural test world, built without Tectonic, played with it: the noise said river over saved plains). Structures already work this way through vanilla's structure check.
- **Already found:** a search skips spots near the totem's recorded finds of that kind in that dimension: 64 blocks for a structure (`SEEK_SKIP_STRUCTURE`), 384 for a biome (`SEEK_SKIP_BIOME`).
- **2 ms per tick budget** for all searches together (`SEEK_BUDGET_NANOS`). Results are cached by dimension, kind, picking spot and skip list (512 entries, `SEEK_CACHE_SIZE`; cleared on server stop). The found position is saved on the totem, so it survives restarts without searching again.

## Pointing and finding (B17)

- Vanilla's lodestone compass: the totem carries an untracked `minecraft:lodestone_tracker` aimed at the target; its item model is a `minecraft:compass` (target `lodestone`) dispatch over 16 needle frames. While a search runs, the needle spins; when it answers, a quiet lodestone-lock sound plays.
- Works anywhere in a **player's** inventory (not spectators); checks every 20 ticks (`SEEK_UPDATE_TICKS`). A target from another dimension is dropped and a new one picked in the current dimension.
- **Arrival:**
  - Structure: within 24 blocks of its spot horizontally (`SEEK_ARRIVE`), or inside one of its pieces within 160 (`SEEK_ARRIVE_INSIDE`).
  - Biome: standing in that biome within 48 blocks of its spot (`SEEK_ARRIVE_BIOME`), so a cave biome means going down.
  - Biome, safety net: within 24 blocks of its spot with the biome anywhere in the player's column (sampled every 4 blocks).
- **On a find:** totem-of-undying particles around the player, an amethyst resonate and a soft level-up chime, and the action bar "Found: Jungle Temple (4/32)". Then the next target is picked from there.
- **Memory:** components `bubbas_totems_artifacts:seeking_target` (kind, picking spot, found position) and `seeking_found` (kind and position of each find, oldest first). Up to 32 finds (`SEEK_MEMORY`); past that the oldest is forgotten. Tooltip: "Found: 4/32".
- Old saves: `seeking_type` and `seeking_beacon_until` stay registered (unused) so older totems and compasses still load.
- Names: biomes use their own names; structures use `structure.<ns>.<path>` (the key other locator mods read; ours adds vanilla's, e.g. "Jungle Temple", "Plains Village", "Ruined Portal"), else the id in title case.

## Statue: fills a map (`seeking/SeekingMap`, owner 2026-11-26)

- **Polaroid (owner):** use a map (filled or empty) on a Seeking statue; it goes into a hidden slot, is drawn in over time, then pops out of the statue's front (item entity with a little outward push, cartography-table sound, happy-villager sparkles). One map at a time: a busy statue refuses another (`insert` false, FAIL). No taking it out early; breaking the statue drops it.
  - An empty map becomes `MapItem.create(level, statue x, statue z, scale 0, tracking)` first. Locked maps and maps of another dimension are ejected unchanged at the next pulse.
- **The slot (B15, no block entity):** an `item_display` with zero scale at the statue's centre, tagged `bubbas_totems_artifacts.seeking_map`, carrying the map; found by an AABB query on the statue's block. If the statue goes (removal hook `affectNeighborsAfterRemoval`, or the job sees it gone), the map drops.
- **Drawing is vanilla's:** `MapItem.update` from a Fabric `FakePlayer` stood at a series of spots, 16 calls per spot (vanilla draws one column stripe in 16 per call). The spots are a grid over the map, each cell's half-diagonal within the drawing radius less 2 pixels (128 / 2^scale pixels, halved under a ceiling), left to right, top to bottom (owner; each spot overlaps the last, whose chunks are still loaded): 1 spot for a scale-0 Overworld map, 256 for scale 4.
- **Never generating on the main thread:** before each spot is drawn, its patch is loaded with our ticket type `bubbas_totems_artifacts:seeking_map` (loading only, no simulation, no timeout) via `addTicketAndLoadWithRadius`, covering everything vanilla's drawing reads from the spot: the drawing radius plus one pixel (vanilla also reads the shading row north of the drawn rows, and each pixel's whole square of ground), clipped to the map, + 1 chunk. The spot is drawn once that future completes; the previous patch's ticket is dropped after the next one draws (fewer reloads at overlaps). Jobs advance every server tick (one spot at most per job per tick); the statue's 20-tick pulse starts a job and puts out enchant particles.
- Jobs live in memory per level and statue: a server restart or unloaded statue chunk drops the job and its tickets, and the next pulse starts the map again from scratch.
- Copies of the map (same map id) update live, like any map.

**Prior art:** Explorer's Compass (CC-BY-NC-SA, no 26.3), OmniCompass (MIT, 26.1.2), Luna's Structure Compass (MIT, 1.21.8): structure compasses that pick from a GUI list and run a locate. None does random wandering targets with a found memory, and none has a 26.3 build to depend on (B9).
