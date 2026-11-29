<!-- dte:C1,B15 -->
# Camp mini dungeons: docs report (2026-11-29)

Builder report for merging into `specs/monster-camps.md` and the player docs. Governs: C1 (owner). Built from the design `docs/reports/camp-dungeon-design-2026-11-29.md` (that file stays the reference for art direction and the worked examples; merge what's below into the spec, then both reports can go). All blocks vanilla (B15); no new art, so no `docs/art-todo.md` rows.

Marked **(owner)**, **(designer)** (the design doc's call, kept) or **(builder)** (mine or the first builder's).

## Owner decisions (2026-11-29)

- Floor guards may always follow the player **down**, never **up** past their own floor.
- Only surface members chase out into the open. The leader stays in the bottom hall, day and night.
- Patrols unchanged.
- Roster totals are the designer's: 6 / 8 / 10.
- The design's four open questions take the designer's defaults, each a single switch or constant in `CampTuning`:
  - caves are sealed (`SEAL_CAVES = true`);
  - the hoard only in three-floor camps (`HOARD_IN_EVERY_HALL = false`);
  - totals 6 / 8 / 10 (`CampTuning.posts`);
  - medium camps 50/50 two or three floors (`MEDIUM_THIRD_FLOOR_CHANCE = 0.5`).

## Player-facing changes (player-docs, Monster Camps page)

Replace "### The underground room" and fix the Sizes table, Loot table, The roster and Banners sections. Suggested text:

**Sizes table:**

| Size | Monsters | Banners | Towers | Stable | Underground floors |
|---|---|---|---|---|---|
| Small | 5 and a leader | 3 (1 above ground, 2 below) | up to 1 | none | 2 |
| Medium | 7 and a leader | 4 or 5 | up to 2 | about half | 2 or 3 (half each) |
| Large | 9 and a leader | 6 | up to 3 | always | 3 |

**### Under the camp** (replaces "The underground room"):

> - Under every camp lies a small dungeon: two or three rooms, each a floor below the last, joined by stair tunnels.
> - The top room is the camp's cellar, under the fire: timber ceiling, bedrolls, cobwebs and bones.
> - The rooms below are older and rougher: old stone masonry, hanging chains and roots, and a skull on the floor under the room's banner.
> - The bottom room is the **leader's hall**: taller, the oldest stonework with bone in its walls, bone pillars in the corners, and a stepped dais under the banner with the kind's skull on it. The stairs into it always turn on the way down, so you can't see into the hall until you're nearly there.
> - The rooms and stairs are sealed in rock, so caves, water and lava never break into them.
> - Where the ground is too shallow (or on a superflat world) a camp gets fewer floors, or none.

**The roster** (replace the first two bullets, keep the rest):

> - The camp's monsters appear when a player comes within about 48 blocks, day or night.
> - Some stand guard above ground: archers man the towers first, the rest stand round the fire (by day in the shade, or down in the top room when there isn't enough shade).
> - The others guard the floors below, at least two monsters on each floor, and the leader waits in its hall at the bottom, day and night.
> - **Guards defend their own floor.** They follow you down to the floors below theirs, but never up: run back up the stairs and they stop at the foot of them (archers keep shooting). So only the monsters above ground ever chase you out into the sun.

**Loot table:** add two rows after "Room chest" and rename it:

> | Top room chest | In the top underground room, in every camp | (as today) |
> | Hall chest | In the second floor's room, in every camp | Bones, arrows, coal, nuggets, string, candles, some iron and gold; often an ingot, emeralds or golden carrots, and sometimes an enchanted book, sword or bow, a golden apple or a name tag |
> | Hoard | In the leader's hall of three-floor camps (all large camps, half of medium ones) | Bones, gold, iron, emeralds, arrows, golden carrots; usually one enchanted iron weapon, armor piece or bow; sometimes an enchanted book, a golden apple, a name tag or (rarely) a diamond |

(Small and two-floor medium camps' leaders sit on a hall chest: their hall is floor 2.)

**Banners are the key** (add a bullet):

> - Every underground room has a banner too, hung on its wall, so to disarm a camp you have to fight your way down to the bottom.

**Infobox "Contains":** "A roster of monsters with a leader, banners, loot chests, a small dungeon of two or three rooms underground; a stable in bigger camps".

## Spec facts (specs/monster-camps.md)

Replace "Planned: camps become mini dungeons" with a built section (2026-11-29), and fix "Shade and the underground room", "Chest tiers", "Banners are the key", Code, Tests. The design doc's sections 1-6 describe the layout, hazards, art and loot as built; the facts below are what the code does, including where it differs or adds.

### Layout (`camp/CampDungeon`, planned in `CampPiece.Plan`)

- **Saved layout:** `CampPiece` saves `"Layout": 2` and `"Dungeon"` (int array: option index per floor, -1 none). A piece loaded without `Layout` (a camp generated before this change) keeps the single room and its old box: chunks of it not yet generated build the same camp they would have. Nether outposts always use the single portal room (`kind.nether()`).
- **Random streams:** the surface plan's main stream keeps every draw in place. The dungeon has its own stream, `seed ^ 0xD06E0F` (`CampDungeon.Draws`, every draw made up front): floors (medium: one float against `MEDIUM_THIRD_FLOOR_CHANCE`), room 1's half-widths, then per floor 2-3 its size rolls, the tunnel's second-lane side, banner and chest picks, and a shuffle of its 9 options, then a furnishing seed.
- **Room 1** is today's room under the fire; only its size comes from the dungeon stream: half-width across `clamp((7 + step - 1) / 2 + roll, 1, 5)`, half-depth toward the stairs `clamp(2 + roll, 1, 2)` (3 in large camps); roll -1/0/+1 at 25/50/25 %. Today's offset rule stays.
- **Lower floors:** floor-to-floor 7 (`FLOOR_DEPTH`), into the hall one more (`HALL_EXTRA_DEPTH`). Room base 7 wide x 5 deep x 3 high, width step small -2 / medium 0 / large +2; the hall +2 deep and 4 high, at least 5 wide. Floor depths below the fire's ground: room 1 -5, floor 2 -12 (or -13 as the hall), floor 3 -20.
- **Options** per floor (index 0-8): `option / 3` is the wall of the room above the down doorway goes in (0 far, 1 counter-clockwise side, 2 clockwise side of its up wall), `option % 3` the turn at the mid landing (0 straight, 1 left, 2 right). The first option in the floor's shuffled order that passes every check wins: reach (`Size.dungeonReach` small 16, medium 19, large 21 on each axis from the fire), 1 block of rock between shells except the parts that join (the buried skull rock's box included), floor block at least `MIN_FLOOR_ABOVE_BOTTOM` (4) above the world's bottom, cover (below). Options are checked at hall size and at middle size, so either fits. No option: that floor and those below are dropped; the deepest floor built becomes the hall.
- **The hall's tunnel always turns** (only turning options for the deepest floor; a straight one picked for floor 3 is re-picked or dropped). **(builder)** Where it turns into the hall the mid landing is 3 rows deep instead of 2 (`HALL_TURN_LANDING`), so no line of sight from the last stair above round the corner into the hall (tested by raycast).
- **Tunnels:** 2 wide, 4 air above every doorway, landing and stair (as `TUNNEL_HEADROOM`): doorway, top landing, flight A of 4 stairs, a 2 x 2 mid landing, flight B (3 stairs and a flat cell, or 4 stairs into the hall), the doorway into the room below. Stairs are `kind.stairs()`, into the hall `kind.hallStairs()`. Landings and doorways use the floor's floor mix (falling blocks swapped for rock).
- **Cover** (worldgen, `CampStructure`): the ground (`getFirstOccupiedHeight`, `OCEAN_FLOOR_WG`, cached per column) at each lower room shell's 4 corners and middle and at its mid landing must be at least `DUNGEON_COVER` (3) above the shell top. Room 1 keeps today's rules. For camps built with the command, the live world's heightmap, plus **(builder)** a solid block under each lower room's shell corners and middle (`CampCommand.liveGround`).
- **Box:** today's surface box grown to every room and tunnel shell plus 1 (small about 17 out, medium 20, large 22, down to about -22). Banner and lit-fire checks read block entities over its chunks, as before.

### Sealing (`CampDungeon.seal`)

- Every non-solid cell next to a carved cell (cave air, water, plants, glow lichen, vines, dripstone, a spawner, anything giving light; sand or gravel directly over air) becomes the floor's rock; lava within `LAVA_SEAL` (2) of a carved cell too; the cells under every tunnel walking block and room floor too.
- The surface tunnel's open top is left alone, as today.
- **(builder, fixed this session)** The lower tunnel's top cells (doorway, landing and first stairs next to room 1) reach the block under the camp's ground: their ceiling is the ground itself. They are sealed like the rest now, so the camp's trodden sand or gravel over them becomes the kind's rock instead of falling in, and a dip in the ground there is filled. Seen as 1-2 rock cells in the trodden ground beside room 1. (Found by the new falling-ground check: in husk, skeleton and stray camps the trodden sand and gravel hung over the tunnel.)
- **First-visit tidy (designer):** the first time a player comes within range and every chunk of the rooms and tunnels is loaded, one pass over their air boxes turns any fluid or light-giving block into air, and unwaterlogs blocks (features from neighbouring chunks that decorate after ours was built). Saved as `tidied` on the site.

### Art (as the design's section 3)

- Room 1: kind's rock walls, beamed plank ceiling, trodden floor (mud as packed mud), corner cobwebs, a few bone blocks (none by a doorway), 1-2 carpet bedrolls along a side wall.
- Middle floor: `CampKind.oldRock` walls, `deepFloor` floor, rock ceiling with a log beam every 3rd row, cobwebs, bone blocks 8 %, 1-2 iron chains from the ceiling, the kind's skull under the banner, moss carpet in bogged camps.
- Hall: `ancientRock` walls (10 % bone; husk: a chiseled sandstone band at floor + 2), rock ceiling, `deepFloor` hall mix, bone-block pillars in the corners the chest doesn't use, a dais of 3 slabs (`hallSlab`, the middle one double) under the banner with the kind's skull on it.
- Hanging roots in zombie and bogged lower rooms. No light anywhere. No plain ice.

### Banners and chests

- One wall banner per room (`CampBanners.wall`, painted), at floor + room height (the top air row), facing in, in the middle of the banner wall: the far wall (opposite the up doorway) unless it has the down doorway, then a side wall without a doorway; in the hall always the far wall. The floor cell in front of it stays clear.
- Totals: small 3, medium 4-5, large 6. `CampBanners.standsIn` and the arming rules are unchanged: every banner of the kind in the box, rooms included, has to go.
- One chest per room, in a corner of the banner wall (the one farther from the down doorway; in the hall either), facing in. Tables: floor 1 `chests/camp_room` (unchanged), floor 2 `chests/camp_hall`, floor 3 `chests/camp_hoard` (`CampKind.floorLoot`). Contents and expected values: the design's 5.1 and 5.2 (built as written). Not in `RelicTuning`'s map-shred tables (designer).
- Chest tiers now rise: fire < room < hall < tower < hoard < skull.

### Roster and posts (`CampRoster.spawnPosted`, `camp/CampPosts`)

- Posts (leader not counted), `CampTuning.posts`: surface / floor 1 / floor 2 / floor 3:
  - small (2 floors): 2 / 2 / 1 / 0, total 6;
  - medium, 2 floors: 3 / 2 / 2 / 0, total 8;
  - medium, 3 floors: 2 / 2 / 2 / 1, total 8;
  - large (3 floors): 3 / 2 / 2 / 2, total 10;
  - plus the leader, posted to the hall. Guards of a floor that wasn't built go to the deepest built floor, or to the surface; the total never changes. Superflat: everyone on the surface, the leader by the fire.
- `CampTuning.Size.roster` (3 / 5 / 7) stays for single-room camps and Nether outposts.
- Entity tags: `bubbas_reworked_mobs.camp.floor:<n>` (0 the surface), `bubbas_reworked_mobs.camp.lookout` on tower archers (their home stays the platform, radius 2).
- Surface archers man the towers first; the rest stand round the fire, by day (burning kinds) in the surface shade spots, then room 1's cells.
- **Areas** per post (`CampPosts.Area`, built once per site and floor from the saved floors):
  - walk: its room, the rooms below and the tunnels between (surface members: today's home sphere, fire + `r + 2`, plus every floor);
  - sight: the walk area plus its own up tunnel (floor 1: the surface tunnel; leader: the hall plus its up tunnel).
- **How:** `CampMemberMixin` answers `Mob.isWithinHome(BlockPos)` and `(Vec3)` with the sight area for any member with a post and a home, so vanilla's `TargetGoal` and `MeleeAttackGoal` drop targets outside it and strolls stay in it. Floor guards and the leader get a vanilla home at the walk area's middle with a radius to its far corner. Every 10 ticks a floor guard or leader drops a target outside its sight area and, with no target outside its walk area, walks back to its room's spot. Surface members keep today's leash (32 from the fire).
- **Not walking up** (`mixin/CampGuardClimbMixin`, `WalkNodeEvaluator.getPathTypeOfMob`, like the ward mixins): a floor guard's or the leader's paths treat its own up tunnel as `BLOCKED`: every cell higher than its feet, and **(builder, this session)** the doorway cell too unless it already stands in the tunnel. So melee guards wait inside the room by the foot of the stairs, and one knocked up the stairs can still walk down.
  - Why the doorway: room 1's up doorway is open to the sky (the stairs fix). By day a floor-1 guard waiting in it for a player up the stairs stood in sunlight and burned, which is the cheese the owner ruled out. Found by the new noon posts test.
- Sun goals unchanged (`CampSunGoals`); floor guards never reach the sky, so they never matter for them.
- Patrols unchanged.

### Saved site fields (`CampSite`, all optional; old sites read empty and behave as before)

- `floors`: per built floor, the room's air box, its up tunnel's air boxes (row by row; floor 1: the surface tunnel), its spot and its banner position;
- `planned`: floors planned (0 = a single-room camp, old roster);
- `leader`: the hall's leader spot (one cell from the middle toward the dais);
- `tidied`: the first-visit tidy has run.
- The record codec's sixteen-field limit: these and `throne` live in a nested `MapCodec` (`CampSite.Extras`) saved at the same level.
- The shade list gains every lower floor's cells.

### Code

- New: `camp/CampDungeon` (plan, build, seal, furnish), `camp/CampPosts`, `mixin/CampGuardClimbMixin`; `loot_table/chests/camp_hall.json`, `camp_hoard.json`.
- Changed: `CampPiece` (layout tag, the plan's room 1 and dungeon, box, surface tunnel split out, `floors()`, `carvedCells()`, `stepBlocks()`), `CampStructure` (ground sampler for the cover check), `CampCommand` (`liveGround`), `CampKind` (`oldRock`, `ancientRock`, `hallBand`, `deepFloor`, `hallSlab`, `hallStairs`, `roots`, `floorLoot`), `CampTuning` (dungeon numbers, `posts`, `rosterTotal`, switches), `CampSite`, `CampSites` (`tidy`), `CampRoster` (`spawnPosted`), `CampMemberMixin` (areas as home, guard leash), `Camps` (loot keys).

## Numbers (CampTuning, for playtests)

| Name | Value |
|---|---|
| `LAYOUT` | 2 |
| `ROOM_BASE_WIDTH` / `DEPTH` / `HEIGHT` | 7 / 5 / 3 |
| `FLOOR_DEPTH`, `HALL_EXTRA_DEPTH` | 7, 1 |
| `HALL_EXTRA_ROOM_DEPTH`, `HALL_EXTRA_HEIGHT` | 2, 1 |
| `FLIGHT_A`, `HALL_TURN_LANDING` | 4, 3 rows |
| `Size.widthStep` | small -2, medium 0, large +2 |
| `Size.dungeonReach` | small 16, medium 19, large 21 |
| `MEDIUM_THIRD_FLOOR_CHANCE` | 0.5 |
| `DUNGEON_COVER`, `MIN_FLOOR_ABOVE_BOTTOM`, `LAVA_SEAL` | 3, 4, 2 |
| `SEAL_CAVES`, `HOARD_IN_EVERY_HALL` | true, false |
| `posts` | as above |

## Builder's choices to review

- **(builder)** The hall turn's mid landing is 3 rows deep (one more than elsewhere) to hide the hall round the corner.
- **(builder)** Guards and the leader wait inside their room, not in its up doorway (above).
- **(builder)** Lower tunnels' top cells sealed under the ground (above).
- **(builder)** Camps built by command check for solid rock under each lower room as well as the cover.
- **(builder)** Tunnels below room 1 are cut straight through the ground with no built walls (only the seal where the ground is open); rooms have built walls. In stone that reads as a dug passage between built rooms.
- **(builder)** The leader's spot is one cell in front of the hall's middle, toward the dais.

## Milestone test objectives

All in `CampDungeonGameTest` (deep field `camp_deep_field`, 48 x 46 x 48, ground 22 above the bottom, refilled by `resetDeep`; environments `camp_deep` midnight and `camp_deep_noon`):

- `dungeonFloorsBySize`: small 2, large 3, medium 2 or 3 (35-65 % three over 64 seeds), every kind; room sizes within range; shells a block apart except joined parts, inside the box and within reach; every planned floor built on deep flat ground; the deepest room is the hall and its tunnel turns.
- `shallowWorldDropsFloors`: a world 12 deep under the camp gets only floor 1, which is the hall; superflat depth gets no rooms.
- `everyFloorCanBeWalked`: every kind and size, 3 seeds plus once on rising land: a zombie and a leader-sized zombie path from each room up to the room above (room 1: to the fire's side) and back down; 4 air over every tunnel cell.
- `everyBannerIsReachable`: one wall banner of the kind per room, at the top air row, facing in, walkable to from the up doorway; surface banners gone leaves it armed, all room banners but one too, the last disarms it, one put back re-arms it.
- `roomChestsByFloor`: every room's chest with its tier's table, in the banner-wall row, can open, can be walked to.
- `hoardOddsAsStated`: 1000 rolls: hoard diamonds 30-80, enchanted gear 820-900; hall never a diamond.
- `dungeonSealsHazards`: a water pocket, a lava pocket, a cave and a spawner across room 2 and its tunnel: no fluid in or touching a carved cell, no lava within 2, no non-solid shell cell, no spawner.
- `legacyPieceBuildsTheOldRoom`: a piece with no `Layout` builds the single room with the old box, nothing dug below, no room banner; a saved mini-dungeon piece reloads the same plan and box.
- `rosterSplitByFloor` / `AtNoon`: members per post match `posts` for the floors built, the leader in the hall, archers on the towers first, floor guards in their rooms under rock.
- `guardsDefendTheirFloor`: a floor-1 guard and the leader keep a player in the hall; up in room 1, the floor-2 guard and the leader drop them and the floor-1 guard keeps them; a floor-2 guard's path toward room 1 never climbs past its doorway; it stays on its floor or below.
- **New this session** `postsHoldAtNight` / `postsHoldAtNoon`: a damage-proof player walks the hall, the hall's stairs, room 2, room 1, the top of the surface tunnel and the fire's side, 60 ticks each; sampled every 10 ticks, the leader never leaves its hall, no floor guard stands above a step over its own floor, none stands under open sky (heightmap, not sky light, which lags after the field is refilled). Failed before the doorway fix (a floor-1 guard in the sunlit doorway at noon).
- `hallIsHiddenFromAbove`: no clear line from any cell of the room above, or of the hall's tunnel above its landing, to the hall floor; every kind, two seeds.
- `everyDungeonBlockIsSupported`: every block from the ground down survives an update, **(new this session)** no sand or gravel over air, nothing in the camp gives off light; a large camp of each kind. (Above the ground it leaves the surface to `CampsGameTest.everyCampBlockIsSupported`: bogged camps' brown mushrooms fail `canSurvive` in full sky light on 26.3, the known BACKLOG item, which made this test flaky.)
- Core `rosterAppearsWithALeader`: a small camp on the shallow field plans 2 floors and spawns 6.
- Objectives, no test yet: a surface member chases a player out of the clearing up to the leash (the leash test covers surface members as before); first-visit tidy clears a fluid placed in a room after it was built; a natural world's lower floors respect the cover check on a hillside.

## Client screenshots (`CampsClientGameTest`)

- Part `campdungeon` (also run by `camps`): large zombie, large husk and small skeleton camps built into a raised stone block on the flat world, night vision. Empty rooms: `camp-floor<n>-<kind>` (from the up doorway), `-back`, `camp-stairs-up<n>-<kind>`, `camp-tunnel<n>-<kind>` (from the mid landing down flight B). Then the roster spawned and frozen (no AI): `camp-hall-<kind>` (leader before the dais) and `camp-floor1-<kind>-roster`. Then an exploded view: the same camp built into a block of smooth basalt that is then cleared, leaving the dungeon standing in the air, at noon from two corners: `camp-cutaway-<size>-<kind>`, `-b`.
- Part `camps`: the natural camp (seed 20261116, a small zombie camp, 2 floors) now checks a zombie on its surface can path to its **bottom** room, and adds `camp-natural-floor<n>`.
- Run with `-PclientTests=campdungeon` (about 1 minute) or `camps` (about 3 minutes).
- The test world should be rebuilt (`python tools/build-testworld.py`) once this is merged, so its natural camp shows its floors.
