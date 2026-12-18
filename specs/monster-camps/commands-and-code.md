<!-- dte:C1,B15,B17,B21 -->
# Monster camps: commands, builder's choices, code

Part of the [Reworked Mobs: monster camps spec](README.md).

- `/bubbas_reworked_mobs camp build <kind> <size> [seed]`: kinds skeleton, zombie, husk, stray, bogged, piglin, frostbite; sizes small, medium, large.
- `camp reset`: runs the daily reset now, for sure, whoever is near.
- `camp haunt`: turns every camp within 96 blocks haunted now, Finality or not ([haunted camps](haunted.md)).
- `camp list`: every known camp and outpost, armed or not, spawned or waiting, members alive.
- `camp patrol [kind] [mounted|foot]`: a patrol at you now ([patrols](patrols.md)).
- `camp locate <kind>`: the nearest camp of that kind ("Nearest <kind> camp at x y z, N blocks away."). It walks the camp structure set's spread grid ring by ring from where it runs, up to 6144 blocks, reading only each start chunk's structure start (`CampCommand.nearest`). Vanilla `/locate structure` returns the nearest camp of any kind, so it can't find a kind.

## Builder's choices

- Camp mobs are vanilla mobs (skeleton, zombie, husk, stray, bogged, frostbite) with a home radius at the camp; camp bogged don't lurk.
- A camp's banner check reads the block entities of the chunks its box touches (only while a player is within 96 blocks), not the world blocks; nothing is scanned.
- The roster spawns even with a creative player near (only spectators don't count), so building or inspecting a camp shows it.
- Re-arming makes the next daily check certain rather than spawning the roster instantly in front of the player (the "never refills while someone is there" rule).
- Leaders and helmets as above; no names, no glow.
- Patrol state (the last patrol's members and when it appeared) is saved with the camp; the spread-grid cells already read for camps (`CampPatrols.registerAround`) are still a per-session cache.
- Stable mounts: the mix is rolled per animal when stocked (level random, not the plan seed); every mount is leashed to the one post (the hoglin pen leashes only the first), so none wander out of the shade.
- The tower chest is "hidden" as "break in": the sealed ground floor has no doorway, only window slits to see it through.

## Code

- `camp/`:
  - `CampKind` (mob, banner, materials, `forBiome`; `CampPiece` saves the kind by its position in the enum, tag `Kind`, so a new kind always goes last: FROSTBITE is after PIGLIN), `CampTuning` (sizes and numbers), `CampStructure` (placement checks);
  - `CampPiece` (code-built layout; the plan from the seed before any world read; `towerSpots()`, `groundSpots()`);
  - `CampBanners` (patterns, `paint`, `matches`, `standsIn`);
  - `CampSite` (saved state: id = start chunk, kind or null for outposts, box, centre, size, tower and ground spots, spawned, armed, rearmed, members; a pillager outpost's `tower`, its tallest piece, read again from the start chunk for outposts saved before it was kept);
  - `CampSites` (registry as a Fabric level attachment `bubbas_reworked_mobs:camp_sites`; discovery from structure references of loaded chunks within 4 chunks of each player every second; arming; roster trigger; daily reset; pillager outposts' first-sight banner via `tidy`);
  - `CampRoster` (spawning, leader; `spawnOutpost`, `towerTop`, `bannerOutpost` for pillager outposts), `CampCommand`, `Camps` (registration, tick and entity-unload hooks), `CampShade`.
  - Shared `worldgen/ClippedBuild` (chunk-clipped placing, also used by `CryptYardPiece` and trader posts; writes without neighbour shape updates, as worldgen's region does, so a ladder or portal whose support is in a chunk not yet built stays in a command or test build too). **Clearing trees** (owner, 2026-11-30: structures in forests sat under trees):
    - `clearCover(x, z)` clears a column's trees and plants from the ground up, at most `CLEAR_SCAN` 48 blocks (never a heightmap, since a finished chunk's worldgen heightmaps are stale). Past `CLEAR_OPEN` 8 open blocks it takes only logs and leaves the build didn't place itself, so a branch overhanging from a neighbouring trunk (a mangrove's, 14 blocks up) goes while plants on a ledge above stay. `NetherBuild` keeps a 24-block reach under the roof.
    - A column in a neighbouring chunk (within vanilla's worldgen write zone) loses its leaves and vines only, never logs (they may be the piece's own posts): a chunk decorated after its neighbour was built grows canopy over it, and the last of them to be built takes it off.
    - Every tree block a piece replaces wakes the leaves beside it (a scheduled tick: vanilla's leaf distance then passes along), so a canopy whose trunk went decays as vanilla's do instead of floating for ever (worldgen block changes send no neighbour updates). Only leaves inside the write zone are read and woken (`ClippedBuild.inReach`): reading a block one chunk past it makes vanilla log "Detected unsafe terrain read during worldgen" (`CampsGameTest.campBuildsReadOnlyInsideWorldgenReach` builds every overworld camp chunk by chunk through `ReachGuard`, which records any such read).
    - Tests: `CampsGameTest.campClearsTheTreesInItsClearing` (a tree inside goes with its overhang, what's left decays, a tree just outside keeps its trunk); the natural client parts `campnatural` and `traderposts` visit real camps and posts (seed 20261116) and fail on leaves over the clearing or plaza and on stuck leaves round it (`TreeChecks`).
- **Mixins:** `CampMemberMixin` (`Mob.customServerAiStep` HEAD: installs `CampSunGoals` once per camp zombie and skeleton-family member; holds and ticks each member's `CampMemberMind`, [camp member minds](minds.md); adds the patrol goal and ticks its mind), `OutpostSpawnMixin` (`ChunkGenerator.getMobsAt`, wrapping `Structure.spawnOverrides()`: the pillager outpost's override is dropped, so its box spawns as the biome does; a mixin rather than overriding `pillager_outpost.json`, so mods that change the outpost's data keep working). `BoggedLurk` skips camp mobs.
- **Roster deaths:** Fabric `ServerEntityEvents.ENTITY_UNLOAD` with a destroying removal reason (killed or discarded, so conversions count too) removes the mob from its camp. A conversion (zombie to drowned, skeleton to stray; Fabric `MOB_CONVERSION`, `CampSites.converted`) puts the new mob on the roster in the old one's place; vanilla's conversion copies the entity tags (camp, post, lookout), and we copy the home and its radius, which vanilla doesn't, so the camp mind keeps running (`CampMindsGameTest.convertedMemberKeepsItsCampAndHome`). Entity tags: `bubbas_reworked_mobs.camp` and `bubbas_reworked_mobs.camp:<id>`; the leader also `bubbas_reworked_mobs.camp.leader`.
- **Data:** `worldgen/structure/monster_camp.json` (step `top_layer_modification`), `worldgen/structure_set/monster_camps.json`, `tags/worldgen/biome/has_structure/monster_camp.json`, `loot_table/chests/monster_camp.json`, `camp_room.json`, `camp_tower.json`, `camp_skull.json`.
