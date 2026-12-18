<!-- dte:C1,B15,B17,B21 -->
# Monster camps: milestone test objectives

Part of the [Reworked Mobs: monster camps spec](README.md).

- A camp's roster appears when a player comes within range, by day or night, with one larger, tougher, better-geared leader.
- A camp mob lured more than 32 blocks from home drops its target and walks back inside its home radius; hit on the way, it fights back within a second; walled off from home, it gives up within 5 s of walking and tries again 30 s later; a lone patrol member patrols again within 20 s (`CampMindsGameTest`, [camp member minds](minds.md)).
- Breaking every banner in a camp stops it for good. Placing a matching banner back in its area brings it back.
- A pillager outpost spawns no vanilla pillagers; its roster is a captain and 6 pillagers, 2 on the tower top; its banners are its key; one with no banner gets one (`outpostIsACampOfPillagers`).
- Haunted camps: their own tests in [haunted camps](haunted.md#tests).
- Camp pieces never overlap, 32 seeds per kind and size (`CampsGameTest.campPiecesNeverOverlap`).
- A camp's kind follows the biome at its centre: desert and badlands husk, swamp and mangrove bogged, cold biomes stray or frostbite, everything else skeleton or zombie (`CampsGameTest.campKindFollowsTheBiome`).
- Skull rocks (full and half-buried), winding towers, ramps, bridges and ribcage arches: every block supported, and a zombie can walk each end to end (`skullRockCanBeWalkedInto`, `buriedSkullCanBeWalkedInto`, `windingTowerCanBeClimbed`, `towerRampCanBeClimbed`, `bridgeJoinsTwoTowers`, `ribcagePathRunsUnderTheRibs`).
- Camp fences and chains end cleanly: every fence side matches its neighbour, no fence touching no block at all, every chain end meets a chain on its axis, a fence, a wall or a sturdy face (`campFencesEndCleanly`, all kinds, large camps).
- Camp patrols (`CampPatrolsGameTest`): at night a player in an armed camp's territory gets a patrol of its kind with one banner-wearing leader; no patrol from a disarmed or fire-quieted camp; none for a player outside every territory or standing in a ward (`api/Endermen.keepOut`); the leader's map (`dropMap`, its chance aside) is a filled map centred on the camp at the territory's zoom, marked, and it drops no banner; members stay within 16 blocks of the leader while it walks (own environment `patrol_walk`, so no other test's players draw them off); a mounted patrol's leader rides its kind's mount (zombie horse, skeleton horse, camel husk with a parched).
- Every camp plan has a banner (on a tower or the ground) and a lean-to (`campPiecesNeverOverlap`).
- A zombie and a leader-sized zombie in a camp's room can path up the tunnel to the clearing by the fire, every kind and size (3 seeds each, and once on land rising round the camp); the two cells past the top step are ground with open air above (`zombieCanClimbOutOfTheRoom`). Nether outposts, the deepest rooms, also on seeds 100 to 139, every size (`outpostRoomWalksUpToTheFireOnManySeeds`).
- A camp builds the same however its chunk edges fall and in any chunk order, on a field reset each time (the reset puts back every block a camp reads or carves, 20 below the field, the margin too): every kind and size (two seeds) built whole, then in 2-wide slices forwards and backwards, then with the edges one block over, comes out block for block the same (`campsBuildTheSameInAnyChunkOrder`).
- Stables: in every large plan, some medium plans and not all, never small or Nether; built, they hold 1-2 mounts of the kind's undead mount or a horse or donkey, leashed to the post, persistent, under the roof, off the roster; restocked only when empty and while the post stands (`stablesHoldTetheredMounts`).
- The winding tower's chest and the skull rock's (full and half-buried) stand where planned with `chests/camp_tower` / `chests/camp_skull` and can open (`towerAndSkullChestsHoldTheirLoot`).
- Skull chests can hold a music disc and Nether outpost rooms a netherite upgrade template, read from the tables (`campChestsHoldRareItems`).
- Nether outposts generate only in crimson forests and the Nether wastes (`CampsGameTest.netherOutpostBiomes`).
- An outpost's roster is piglins with a piglin brute leader; its hoglins stand in their pen, the first leashed to the post, none huntable (`outpostRosterAndPennedHoglins`).
- A piglin can walk through an outpost's gate, climb its ramps and reach its portal room (`outpostGateCanBeWalkedThrough`, `outpostRampCanBeClimbed`, `outpostPortalRoomCanBeReached`).
- An outpost's portal matches its seeded state: lit, whole and unlit, or broken (`outpostPortalsMatchTheirState`).
- Natural outposts in a real Nether (seed 20261116): in an allowed biome, no lava within radius + 1 from 8 below to 3 above, a piglin can path from the fire to the ramp's platform, the gate and down the tunnel, hoglins penned and leashed; shot from above, close, side, tunnel, gate and portal (client part `outposts`, `OutpostsClientGameTest`).

## Walk checks

The server tests' "a zombie can walk from A to B" checks plan one path with `Walks.zombie` (the test package): a grown zombie, scaled as asked, with a follow range of 64 (`Walks.BUDGET`). A mob's follow range caps how far one path search walks, and vanilla's `PathFinder` overcounts walked distance on a node first reached the long way (`docs/knowledge/testing-debugging/server-gametests.md`, Gotchas): at a zombie's 35, about 1 in 11 outpost rooms (seeds 100-139) planned no full path to the fire, ending on top of the campfire 2 short, though the walk is 26.6 blocks. Real mobs don't plan it in one go: they re-path from where a partial path ends (piglin brutes, follow range 12, always do; camp members walking home renew their path every second), and players don't path. So the check asks whether the layout can be walked, not whether one search with a mob's own range finds it.

## Tests

- **Milestone:** `CampPatrolsGameTest.patrolSpawnsFromAnArmedCamp` (the camps' core test is `campRosterAppearsWithALeader`, below).

- **Client part `patrols`** (`PatrolsClientGameTest`): at night, foot patrols (`patrol-foot-zombie`, `-skeleton`) and mounted ones (`patrol-mounted-zombie`, `-skeleton`, `-husk`), front and `-side`, close enough to see the banner and spears; prints how far a mounted leader rides in 100 ticks. Part `campsurvey` (only when named) prints just the frequency survey and patrol territory coverage.
- **Core:** `ReworkedMobsCoreGameTest.campRosterAppearsWithALeader` (body in `CampsGameTest.rosterAppearsWithALeader`): a survival player near a small skeleton camp makes 3 + 1 appear: exactly one leader, larger, tougher, iron chestplate, no banner.
- **Milestone `CampsGameTest`** (on their own 48 x 48 field, `camp_field`, with sky access; every camp they build is checked to stay inside the test's walls, `specs/quality/test-isolation.md`):
  - `bannersAreTheKey`: break every banner → disarmed, roster removal counted, never resets; another kind's banner doesn't arm it; put the kind's banner back → re-armed, resets at the next check;
  - `aLitFireQuietsTheCamp`: lit campfire, no roster; fire out, roster appears; lit again after clearing, no reset;
  - `campsHaveShadeAndARoom`: every shade spot is roofed, at least 4 are in the room and 2 above ground; a zombie on the tunnel's stairs can walk down into the room (`roomSpot()`);
  - `exposedCampMobsSeekShade`: at noon the roster appears in shade; a bare-headed camp zombie put in the sun walks into shade;
  - `campMobsChaseIntoTheSun` (`camp_noon`): in a shelter open on one side, a camp zombie and skeleton have the camp sun goals once and no vanilla ones; idle, their path to a sunlit spot 11 out has no sunlit nodes; targeting a player there, the skeleton's path reaches the sun and the zombie walks out; target gone, the skeleton's path stops at the shade again. Objective, no test yet: a burning camp skeleton running for shade stops and fights the moment it gets a target;
  - `outpostIsACampOfPillagers` (`camp_night`): vanilla's watchtower template placed and registered with its box; it has 8 banners; `getMobsAt` has no pillagers; a survival player near makes exactly 7 pillagers appear and no others, one captain, 2 on the top floor; every banner broken → disarmed, roster gone, no reset; a banner back → re-armed, resets; registered again with no banner → gets one;
  - `membersAreGrownAndOnFoot`: 1000 zombies set up as camp and patrol members beside a chicken are never babies or jockeys; the chicken is not ridden, and no chicken is added;
  - `everyCampBlockIsSupported` (each kind): every built block passes `canSurvive` (nothing pops off on a block update), and no block in an overworld camp gives off light; each camp is built and checked with the light settled (`SettledLight`) (bogged camps' weeds are red mushrooms and moss, which give off no light; brown mushrooms glow at 1 and, since 26.4, grow in daylight too);
  - `aWipedTestAreaForgetsItsCamps`: a finished test's area wipe forgets the camps registered in it (`CampSites.forgetIn`), so no later test finds them;
  - plus the objectives above (`campPiecesNeverOverlap`, `campKindFollowsTheBiome`, the big-piece walks, `campFencesEndCleanly`, the outpost tests).
  - Shared with crypt yards: `GravesGameTest.everyYardBlockIsSupported` (each wealth); the noble sarcophagus lid is an upper slab, so its candle stands.
- **Client part `camps`** (`CampsClientGameTest`), screenshots looked at:
  - one camp of each kind built on a flat world, from above and close (`camp-<kind>-above`/`-close`);
  - three extra seeds per kind (small, medium, large) from above (`camp-<kind>-seed<n>-<size>`);
  - `camp-roster` (skeletons round the fire, a lookout on the tower, the leader), `camp-leanto` (a skeleton in its shade at noon), `camp-roster-night`;
  - `camp-room` / `camp-room-back`: standing in a natural camp's room (`roomSpot()`), night vision;
  - stables, chests and stairs (also alone as the part `campextras`): `camp-stable-<zombie|husk|skeleton>-close` / `-clearing` (mounts stocked once the light under the new roof has settled), `camp-skull-chest`, `camp-buried-chest`, `camp-tower-chest` (night vision), `camp-stairs-up-<skeleton|husk>` (from the room's doorway, on a stone block since superflat ground is too shallow for the room);
  - the nearest natural camp in seed 20261116 (`camp-natural-0`, a skeleton camp in a forest clearing); also checks that a zombie on the surface outside it can path down into its room (target `roomSpot()`, accuracy 2);
  - the big pieces: `camp-skull-*`, `camp-buried-*`, `camp-ribcage-*`, `camp-winding-*`, `camp-ramp-*`, `camp-bridge-*` (front, 3/4, side, far 34 blocks);
  - prints the frequency survey.
- **Client part `pillageroutposts`** (`PillagerOutpostsClientGameTest`, seed 20261116): the nearest natural pillager outpost is registered with its watchtower; with a survival player near, its roster is 7, one captain, 2 up the tower, and no other pillagers round it; shot from the side, above and on the top floor (`pillager-outpost-*`); then its banners are broken and the cleared cue is shot as it starts and 50 ticks on (`-cleared`, `-cleared-later`). Objective, no server test: the cue plays once per disarming, never for a bare outpost's first look.
