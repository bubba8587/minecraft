<!-- dte:C1,B15,B17,B21 -->
# Monster camps: camp patrols (owner, 2026-11-25; B21 earnedSafety)

Part of the [Reworked Mobs: monster camps spec](README.md).

**Why they exist (B21):** the map stays about as dangerous as vanilla, and clearing camps or warding is how a player makes an area safer. Patrols carry a camp's danger out across the land around it, so clearing a camp quiets its whole territory. **Rate target:** a player out at night in an unsafe area (inside an armed camp's territory, not warded) should usually meet about one patrol a night.

- **Territory:** each armed camp (a banner of its kind standing, no lit fire quieting it) owns the land within `CampTuning.PATROL_TERRITORY` (**320**) blocks of its centre. Disarmed and quieted camps own none. Nether outposts and pillager outposts send no patrols (vanilla pillager patrols are unchanged).
  - **Measured** (`python3 tools/report.py mobs patrolCoverage`):

<!-- report:patrol-coverage -->
Patrol territory coverage on a normal overworld (seed 20261116, 64-block grid within 1536 of origin; 85 camps within 2048 blocks, 772 camp-biome points, 894 dry-land points).

| Radius (blocks) | Camp-biome land covered | All dry land covered |
|---|---|---|
| 320 (current) | 97.54 % | 89.49 % |
| 256 | 92.23 % | 84.34 % |
| 384 | 99.35 % | 91.83 % |
| 448 | 99.74 % | 92.39 % |
<!-- /report:patrol-coverage -->
  - Camps a player has never been near aren't registered yet, so the spawner reads the camp structure starts of the spread-grid cells within the territory radius of the player (once per cell per session, `CampPatrols.registerAround`) and registers them, as `camp locate` reads them. A cell whose chunk already has its structure starts is read at once; otherwise the chunk is requested with `getChunkFuture`, called from a background thread (called on the main thread it waits for the chunk, `ServerChunkCache.getChunkFuture`), so it's generated on the worldgen threads and the camp registers when it arrives, so flying into new land causes no main-thread hitch; such a camp counts from the next patrol check.
- **Spawning** (our own `camp/CampPatrols`, modelled on vanilla's `PatrolSpawner`; vanilla's only drives `PatrollingMonster`s, which our mobs aren't):
  - every `PATROL_CHECK_TICKS` (600, 30 s) each non-spectator player has a `PATROL_CHANCE` (10 %) roll;
  - the player's nearest camp whose territory holds them, if its last patrol is gone and `PATROL_COOLDOWN` (6000 ticks, 5 min) has passed since it appeared;
  - burning kinds (skeleton, zombie, stray, bogged, frostbite) only while the sun doesn't burn (night, `CampShade.sunBurns`); husk patrols day or night;
  - the spot: one of `PATROL_SPOT_TRIES` (10) points 24-47 blocks from the player on each axis, each sign random (vanilla `PatrolSpawner`'s exact offset, so 34-66 blocks away) on valid spawn ground for the kind (vanilla spawn placement), block light at most 8 (vanilla's patrol rule), not warded and no lit fire within the undead fire ward's reach (`UndeadTuning.FIRE_WARD_RADIUS`); a spot the player can't see wins, else the first seen one;
  - **wards:** no patrol for a player standing in a ward, and no member spawns in one. Totems & Artifacts only stops natural spawns, but every ward also calls `api/Endermen.keepOut`, so the check is `EndermanWards.isWarded` (no dependency on that mod). Walking into a ward is already blocked by its node-evaluator mixins;
  - gamerules: none in peaceful, or with `spawn_mobs`, `spawn_monsters` or `spawn_patrols` off (owner, 2026-11-29: vanilla's patrol switch turns ours off too, one switch for all patrols). `mobGriefing` doesn't matter. The game test server never runs the timer (tests call `trySpawn`).
- **Encounter estimate** from these numbers: the burning kinds' night (sky dark enough that the sun doesn't burn, roughly tick 12,500 to 23,500) is about 11,000 ticks, 18 checks; a patrol in a night with chance 1 - 0.9^18 ≈ **85 %**, a second one (after the 5-minute cooldown) about 20 %, so about **one patrol a night** on average (≈1.05), the first after about 5 minutes. A player crossing into another camp's territory can meet that camp's too. Husk land sees about twice that over a whole day.
- **Size** (leader included): small camp 2-3, medium 3-4, large 4-5 (`PATROL_SIZE_MIN` 2 + size step + 0-1). Members spread round the leader like vanilla's (each a few blocks off the last).
- **Members:** the camp's own mob type, vanilla spawn gear rolls (reason `PATROL`), no babies or chicken jockeys (`CampRoster.finalizeGrownOnFoot`, as for camp members); tagged `bubbas_reworked_mobs.patrol` and `.patrol:<camp id>`, not on the camp roster (killing a patrol doesn't clear or count against the camp). They despawn like normal monsters; their mounts carry `.patrol.mount` and despawn too (`PatrolMountDespawnMixin`, since skeleton horses otherwise never do).
- **The banner carrier (leader, `.patrol.leader`):** an ordinary member (no leader scaling; owner, 2026-11-29: the banner holder is normal, like a pillager captain) carrying the camp kind's banner in its off-hand (`CampBanners.item`; owner, 2026-11-25: not on the head, where vanilla counts it as a helmet and an undead leader never burns), drop chance 0, no loot pickup (so it never swaps the banner). On death (with `mob_drops` on) it drops, **1 time in 4** (`PATROL_MAP_CHANCE`; owner, 2026-11-29: patrols should be a fight first), **a vanilla filled map** named Monster Camp Explorer Map: centred exactly on the camp (`MapCentreInvoker`; vanilla only makes grid-aligned maps), zoom `CampPatrols.mapZoom()` = 3 for 320 (1024 blocks across), biome preview like explorer maps, the camp marked with the white X the cartographer's camp map uses. No new item.
- **Moving together** (`camp/CampPatrolGoal`, priority 4, MOVE; vanilla's `LongDistancePatrolGoal` logic): the leader's first target is the player's spot when it appeared, then a point up to 64 blocks off along each axis (vanilla's `findPatrolTarget` square; one closer than 32 is pushed out to 32), pulled back inside the territory. It walks in 10-block steps (aimed a little to the side, as vanilla does; each step's spot comes from vanilla's `LandRandomPos.getPosTowards`, which never picks water, so undead patrols don't walk the sea floor) at 0.85 speed, handing each step to the members within 16 blocks, who walk straight to it at 1.0 and wait there (within 3, `PATROL_FOLLOWER_ARRIVE`) for the next one; a mob that can't path yet (a fresh spawn still in the air) waits instead of counting as stuck; a member with no companion within 16 stops for 20 s and then looks for its patrol again (vanilla stops for good; [the patrol mind](#the-patrol-mind)). A failed step tries the target directly, then a random step and a 200-tick wait (vanilla). Steps whose surface is more than 4 above or below stay at the mob's height (roofs, overhangs). They attack players they see (their vanilla targeting); no walking home. The undead fire ward (priority 1) outranks the goal, so an idle patrol veers round a lit fire.
- **Riders:** camps with a stable (`CampPatrols.campHasStable`, from `CampSite.hasStable()`: every large camp, about half of medium) send mounted patrols half the time (`PATROL_MOUNTED_CHANCE`): the leader always rides, each follower with chance `PATROL_RIDER_SHARE` (50 %). Zombie and Frostbite on zombie horse; skeleton and stray on skeleton horse; husk on camel husk with a parched passenger behind (vanilla 26.3's camel husk jockey; the parched counts toward the size); bogged on foot. Zombie, husk and Frostbite riders carry an **iron spear** half the time (`PATROL_SPEAR_CHANCE`), using vanilla's `SpearUseGoal` (zombies have it); skeleton and stray riders keep their bows (owner, 2026-11-29; skeletons have no spear AI). Riders drive their mounts (client test: a mounted leader rode 8.4 blocks in 100 ticks).
- **Command:** `/bubbas_reworked_mobs camp patrol [kind] [mounted|foot]` spawns a patrol 8-14 blocks from the player on each axis (about 11-20 away) now, from the nearest camp of the kind (or the camp whose territory holds the player), ignoring the timer, cooldown and time of day.
- **Code:** `camp/CampPatrols` (timer, territory, spot, spawn, map), `camp/CampPatrolGoal`, numbers in `CampTuning` (`PATROL_*`); the goal is added in `CampMemberMixin`; `Camps` registers the tick and the leader's death drop (`ServerLivingEntityEvents.AFTER_DEATH`).

## The patrol mind

`CampPatrolGoal` keeps its state in a `Phases` (`camp patrol`), ticked every mob tick from `mixin/CampMemberMixin`. Fights are vanilla's: the goal pauses while the member has a target and picks up again after.

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its target | A second player arrives | Day/night turns |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **PATROLLING** | Chases while it sees the player in its follow range (vanilla; no leash); after the fight it walks to its step, or goes ALONE if the chase left it more than 16 from the others | Attacks once it sees the player (vanilla) | Vanilla | Vanilla | Vanilla's hurt-by: it fights | As melee | Target gone: back to its step | Vanilla drops the target | Can't be leashed (a monster); in a boat its steps fail: STUCK; water: swims | Its step unreachable: vanilla's stuck branch, STUCK | Vanilla nearest target | Burning kinds burn by day (patrols spawn only at night) |
| **STUCK** (after a random step) | Vanilla targeting; after 10 s PATROLLING | As PATROLLING | Vanilla | Vanilla | It fights | As melee | Idles | Ignores | As PATROLLING | After 10 s it tries again | Vanilla | As PATROLLING |
| **ALONE** (no companion within 16) | Vanilla targeting; after 20 s PATROLLING, or ALONE again with nobody near | As PATROLLING | Vanilla | Vanilla | It fights | As melee | Idles | Ignores | Vanilla | No step to walk | Vanilla | As PATROLLING |

- **PATROLLING:** open-ended (on patrol: each step ends when vanilla's navigation arrives or gives up). A failed step → STUCK; no companion within `PATROL_COMPANION_RANGE` (16) when it checks between steps → ALONE.
- **STUCK:** limit `PATROL_STUCK_COOLDOWN` (200) → PATROLLING (vanilla's wait after a failed path). Entered with vanilla's random step.
- **ALONE:** limit `PATROL_ALONE_TICKS` (400, 20 s) → PATROLLING, which looks for a companion again (replaces a flag that stopped the member for life).
- **Keeping together while the leader waits:** a follower with no step that is more than `PATROL_REGROUP_DISTANCE` (6) from its leader walks back to it (leader looked for within `PATROL_REGROUP_RANGE`, 48, once a second, `Every`), so followers don't stroll off while the leader is ALONE or between steps and the patrol regroups when it ends.
- No beat: both waits start with the goal stopping, so vanilla's idle goals (look around) play.
- Test: `CampMindsGameTest.aLonePatrolMemberPatrolsAgainLater` (`patrol_walk`): a lone leader goes ALONE, is still ALONE halfway through its time, leaves ALONE within its limit (deterministic: the rule, not the random step search), and hands its step to a companion put beside it.

## Saved with the camp

- a camp's last patrol is saved with the camp: `CampSite.Patrol` (its members' UUIDs and the game time it appeared), field `patrol` (`members`, `spawned_at`) in the nested `CampSite.Extras` map codec (the record codec's sixteen-field limit). `CampPatrols` reads and writes `site.patrol` and marks the camps changed (`CampSites.save`) when a patrol spawns. Game time is saved with the world, so the 5-minute cooldown carries over a restart; a patrol whose members are still loaded and alive still holds the camp's next one back.
- **Old saves:** a site with no `patrol` field reads as no patrol, cooldown over (so after the update each camp can send one patrol, then the saved cooldown applies).
- Test hook: `CampSites.reloadFromSaved(level)` (drops the in-memory camps so the next lookup reads the saved attachment), like `SpiderTerritories.reloadFromSaved`.

## Tests (`CampPatrolsGameTest`)

- `noPatrolSpawnsInAFireWard` (`camp_night`): lit fires buried a block under the ground (so no light reaches the spawn spots; the block-light rule can't stand in for the ward): a lit campfire and a lit soul campfire under two of the four spawn squares, 24 tries: no member within the ward (6 across, 3 up and down) of either fire, and patrols still come from the other side (at least 20 of 24); all four squares warded: 24 tries, no patrol.
- `leadersCanDropAMap` (`camp_night`): 100 patrol leaders killed (the real death event) drop at least one map.
- `patrolBesideALakeStaysDry` (`patrol_walk`): a 9-wide land strip between two lakes 11 wide and 3 deep (wider than a step, so no land across the water is in reach); a zombie patrol walks along it for 300 ticks (the leader at least 5 blocks); no member is ever in the water.
- `skeletonLeaderBurnsInDaylight` (`camp_noon`): the leader holds its banner in its off-hand and has none on its head; with vanilla's random helmets taken off, the leader and every follower catch fire in the sun.
- `patrolStateSurvivesAReload` (own environment `patrol_save`, since the reload swaps every camp of the level for its saved copy): a patrol, then the camps saved, decoded and reloaded: the patrol's members and time are read back and the cooldown still blocks a second one; with the saved time moved past the cooldown, the live patrol still blocks it; with the patrol gone, the camp sends another; with the `patrol` field removed (an old save), the camp has no patrol and sends one.

## Open (playtest)

- **Patrol stalls on narrow land (playtest):** a leader whose step search finds no land spot (both the side-aimed and the direct try; likely on a strip a few blocks wide between waters) takes vanilla's stuck branch: a random 8-block step, then 200 ticks off the patrol goal. In the lake test this happened about once in 9 patrols in 300 ticks. Not changed (vanilla's rule); worth watching along rivers and coasts.

## Builder's choices

- **(builder)** A follower near the leader's step drops it and idles with vanilla's goals (looks around, a rare stroll) rather than standing frozen under the patrol goal; with no leader left it is an ordinary mob, and every 20 s it looks for a companion within 16 again ([the patrol mind](#the-patrol-mind)).
- **(builder)** The fire ward test buries its fires to separate the ward rule from the light rule. Fires on the surface are also kept off by the light rule (light 15 near a campfire, patrols need 8 or less).
