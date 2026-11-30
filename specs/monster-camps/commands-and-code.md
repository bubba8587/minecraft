<!-- dte:C1,B15,B17,B21 -->
# Monster camps: commands, builder's choices, code

Part of the [Reworked Mobs: monster camps spec](README.md).

- `/bubbas_reworked_mobs camp build <kind> <size> [seed]`: kinds skeleton, zombie, husk, stray, bogged, piglin; sizes small, medium, large.
- `camp reset`: runs the daily reset now, for sure, whoever is near.
- `camp list`: every known camp and outpost, armed or not, spawned or waiting, members alive.
- `camp patrol [kind] [mounted|foot]`: a patrol at you now ([patrols](patrols.md)).
- `camp locate <kind>`: the nearest camp of that kind ("Nearest <kind> camp at x y z, N blocks away."). It walks the camp structure set's spread grid ring by ring from where it runs, up to 6144 blocks, reading only each start chunk's structure start (`CampCommand.nearest`). Vanilla `/locate structure` returns the nearest camp of any kind, so it can't find a kind.

## Builder's choices

- Camp mobs are vanilla mobs (skeleton, zombie, husk, stray, bogged) with a home radius at the camp; camp bogged don't lurk.
- A camp's banner check reads the block entities of the chunks its box touches (only while a player is within 96 blocks), not the world blocks; nothing is scanned.
- The roster spawns even with a creative player near (only spectators don't count), so building or inspecting a camp shows it.
- Re-arming makes the next daily check certain rather than spawning the roster instantly in front of the player (the "never refills while someone is there" rule).
- Leaders and helmets as above; no names, no glow.
- Patrol state (the last patrol's members and when it appeared) is saved with the camp; the spread-grid cells already read for camps (`CampPatrols.registerAround`) are still a per-session cache.
- Stable mounts: the mix is rolled per animal when stocked (level random, not the plan seed); every mount is leashed to the one post (the hoglin pen leashes only the first), so none wander out of the shade.
- The tower chest is "hidden" as "break in": the sealed ground floor has no doorway, only window slits to see it through.

## Code

- `camp/`:
  - `CampKind` (mob, banner, materials, `forBiome`), `CampTuning` (sizes and numbers), `CampStructure` (placement checks);
  - `CampPiece` (code-built layout; the plan from the seed before any world read; `towerSpots()`, `groundSpots()`);
  - `CampBanners` (patterns, `paint`, `matches`, `standsIn`);
  - `CampSite` (saved state: id = start chunk, kind or null for outposts, box, centre, size, tower and ground spots, spawned, armed, rearmed, members);
  - `CampSites` (registry as a Fabric level attachment `bubbas_reworked_mobs:camp_sites`; discovery from structure references of loaded chunks within 4 chunks of each player every second; arming; roster trigger; daily reset; outposts; `disarmedOutpostAt`);
  - `CampRoster` (spawning, leader), `CampCommand`, `Camps` (registration, tick and entity-unload hooks), `CampShade`.
  - Shared `worldgen/ClippedBuild` (chunk-clipped placing, also used by `CryptYardPiece` and trader posts).
- **Mixins:** `CampMemberMixin` (`Mob.customServerAiStep` HEAD: installs `CampSunGoals` once per camp zombie and skeleton-family member; holds and ticks each member's `CampMemberMind`, [camp member minds](minds.md); adds the patrol goal and ticks its mind), `OutpostSpawnMixin` (`ChunkGenerator.getMobsAt` HEAD: inside a disarmed outpost, return the biome's spawns). `BoggedLurk` skips camp mobs.
- **Roster deaths:** Fabric `ServerEntityEvents.ENTITY_UNLOAD` with a destroying removal reason (killed or discarded, so conversions count too) removes the mob from its camp. Entity tags: `bubbas_reworked_mobs.camp` and `bubbas_reworked_mobs.camp:<id>`; the leader also `bubbas_reworked_mobs.camp.leader`.
- **Data:** `worldgen/structure/monster_camp.json` (step `top_layer_modification`), `worldgen/structure_set/monster_camps.json`, `tags/worldgen/biome/has_structure/monster_camp.json`, `loot_table/chests/monster_camp.json`, `camp_room.json`, `camp_tower.json`, `camp_skull.json`.
