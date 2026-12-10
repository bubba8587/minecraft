<!-- dte:C1,B15,B17,B18 -->
# Spiders: territories (owner, 2026-11-23)

Part of the [Reworked Mobs: spiders spec](README.md).

Owner: "really want these giant spiders to be able to take over a chunk of forests": a home web, 4 subsidiary webs in a 2x2-chunk claim, no other giant webs there, small spiders hang out in the subsidiary webs.

- **Claim:** `spider/SpiderTerritories`. When a giant without a territory spins a web, the web's chunk plus 3 more form the square: the quarter of the chunk the hub sits in picks the direction (hub in the low-x half of its chunk: the square extends to the chunk at x-1, else x+1; same for z), so the web is at least 8 blocks from every edge. If that square overlaps another giant's claim, the other three 2x2 squares holding the web's chunk are tried; if all overlap, no territory.
- **Retry:** a giant with webs but no territory tries to claim round its newest web every 200 ticks (`TERRITORY_CLAIM_RETRY_TICKS`), and again each time it spins a new web. This also covers giants from saves made before territories.
- **Spinning with a territory:** `GiantSpider.spin` (the existing trunk-pair search) only accepts pairs whose hub is inside its own territory and at least 6 blocks sideways from its other territory webs (`TERRITORY_WEB_SPACING`). It stops at 5 webs (`TERRITORY_WEBS`). The old area cap (5 webs within 12) applies only to giants without a territory. While it has fewer than 5 webs it spins every 200-400 ticks (`TERRITORY_SPIN_INTERVAL_MIN/MAX`) instead of 400-800.
- **Exclusive:** a hub inside anyone else's territory is refused (`SpiderTerritories.mayWeb`). A giant without a territory spins only on unclaimed chunks.
- **Wandering:** with a territory and fewer than 5 webs (or no standing home web), its `WanderGoal` picks standing spots anywhere in the territory's box (y from 16 below to 3 above its home web). With all 5, it wanders round its home web as before. Without a territory it wanders round itself (`ROAM_RANGE`), so a giant boxed in by claims drifts off instead of circling a web it can't claim from.
- **Home web:** the territory's web list is saved home first; webs that are gone are dropped from it (only when their chunk's entities are loaded, so unloaded webs still count). `GiantSpider.rememberWeb` never forgets the home web when trimming to `OWN_WEBS_MAX`.
- **Saved:** a Fabric persistent level attachment `bubbas_reworked_mobs:spider_territories` (list of owner UUID, square's min chunk x/z, webs as UUID + hub pos, the chunk the giant was last seen in). In memory: a map by owner and a `Long2ObjectMap` by packed chunk, so every lookup is a hash lookup.
- **Release:** (builder's rule) when the giant is removed for good (death, despawn, `/kill`, discard: Fabric `ENTITY_UNLOAD` with a removal reason that `shouldDestroy()`, as `CampSites` does for camp mobs). Also a stale check: every 200 ticks (`TERRITORY_CHECK_TICKS`), a territory whose giant is known gone for 6000 ticks (5 min, `TERRITORY_STALE_TICKS`) is released. Known gone (`SpiderTerritories.ownerGone`): it isn't a loaded entity (`Level.getEntity(UUID)`) and every chunk within one of where it was last seen has its entities loaded, so it would be there (`world/Absence`, the rule in `specs/vanilla-subsystems.md` "Remembered entities"). Each check that finds it alive, and its unloading with a chunk, remembers its chunk (saved as `last_seen`). A giant out chasing prey in unloaded land keeps its claim however long its territory stays loaded; a giant never seen falls back to its own 4 chunks. Unloading with the chunk does not release it. A giant that comes back to a released territory re-claims on its next retry if the land is still free.
- **Settling small spiders:** `spider/WebSettleGoal`, added to every vanilla `Spider` (so cave spiders and the giant's little spiders too) by `mixin/SpiderSettleMixin` at the end of `Spider.registerGoals`, priority 5, flags MOVE and JUMP. Skipped for `NestSpider` (nest sleepers pose themselves). A `GiantSpider` carries the same goal (priority 2) for its day rest in its own web ([giants](giants.md)).
  - It checks once every 100 ticks (`SETTLE_CHECK_TICKS`), and only with no target: the chunk it stands in (`SpiderTerritories.at`), then that territory's subsidiary webs (entity lookups by UUID), nearest first, with fewer than 2 settlers (`SETTLERS_PER_WEB`; counted with one small entity box query round the web), not one it couldn't reach lately.
  - Settled: tag `bubbas_reworked_mobs.web_settler`, vanilla home restriction `setHomeTo(web hub, 8)` (`SETTLE_HOME_RADIUS`), so its vanilla stroll keeps it near. It walks (`Travel`: 3 failed paths, 20 ticks apart, then the web is skipped 60 s) to the ground under the hub: the first standing spot straight down from the hub, else the nearest column within 2 that has one (`BlockPos.spiralAround`). If it has strayed more than 4 blocks it walks back.
  - Resting: 50 % per check (`REST_CHANCE`): at the spot under the hub it climbs straight up at 0.1 blocks a tick (`REST_CLIMB_SPEED`) to the hub, rests there 300-700 ticks (`REST_TICKS_MIN/MAX`, drawn on each rest), then climbs straight back down. Only if its body fits at the hub and no other spider is there. While up (tag `bubbas_reworked_mobs.web_resting`) it has no gravity and Stormie's Spiders' `onTravel` steps aside (`StormieDeactivatedSpiderMixin`, same hook as the Fabricator's limp spiders). A spider saved while resting gets its gravity back on load. A target ends the rest at once and it drops.
  - Unsettles (home cleared, tag removed) when its web is gone or its territory is released.

- **Hand-rolled (why):** the claim map (no vanilla per-chunk ownership registry; POI is block-based and the owner asked for no new blocks); the straight climb up to the web (vanilla and Stormie's have no rope climb; Stormie's navigator can't path to a point in mid-air or on a wall); the ground under a hub (a straight drop down one column: vanilla's random spot pickers find a random spot, not the one under a given point). The rest uses vanilla's home restriction and stroll.
- **No world scanning added:** chunk-keyed lookups; the giant's existing trunk search is unchanged; the settle check is a hash lookup plus at most 5 entity lookups and one small box query per spider every 5 s.

## The web rest mind

`WebSettleGoal.State` on `Phases` (`web settle`; a giant's is `giant web rest`).

| State | Walks away 40 blocks | Stands still 60 s nearby | Sneaks / stays out of sight | Hides behind a wall | Hits it (melee) | Shoots it | Dies or logs out | Goes creative or spectator | Leashes, boats or pushes it into water | Walls off its web | A second player arrives | Day/night turns | Wards it (a Totem of Warding's pulse within 8, or a ward over it) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **IDLE** | Vanilla | Vanilla (a target in the dark) | Vanilla | Vanilla | Vanilla hurt-by: fights | As melee | Vanilla | Vanilla | Vanilla | - | Vanilla | A giant: by day it heads for its web (WALK) | The ward's goal runs it off (vanilla) |
| **WALK** (to the ground under its web, at most 15 s) | Walks on | A target: IDLE (it fights) | Walks on | Walks on | IDLE: fights | As melee | Walks on | Walks on | Riding: IDLE | 3 failed paths: IDLE, the web skipped 60 s | Walks on | A giant: walks on | The ward's goal outranks it: IDLE, runs off |
| **CLIMB** (up its thread, at most 12 s) | Climbs on | A target: drops (IDLE) and fights | Climbs on | Climbs on | Drops and fights | As melee | Climbs on | Climbs on | - | - | Climbs on | Climbs on | A settler goes DOWN at 2× speed, then flees on landing; a giant drops (its WARDED) |
| **REST** (a settler 15-35 s; a giant until dusk, at most a day) | Rests on | A target: drops and fights | Rests on | Rests on | Drops and fights | As melee | Rests on | Rests on | - | - | Rests on | A giant: at dusk, DOWN | A pulse or ward area sends a settler DOWN at 2× speed, then `WardFleeGoal` scuttles it away on landing; a giant drops (its WARDED) |
| **DOWN** (down its thread, at most 12 s) | Climbs down | A target: drops and fights | Climbs down | Climbs down | Drops and fights | As melee | Climbs down | Climbs down | - | - | Climbs down | Climbs down | Climbs down (2× speed when warded), then runs off or walks out; a giant drops (its WARDED) |

- **IDLE:** open-ended (its other goals run). **WALK:** limit `SETTLE_WALK_TICKS` (300) → IDLE. **CLIMB:** limit `REST_CLIMB_TICKS` (240) → DOWN; entering it takes gravity off and tags it resting. **REST:** a settler's is planned, `REST_TICKS_MIN`-`MAX` → DOWN; a giant's has the limit `GIANT_REST_TICKS` (12000) → DOWN and ends at dusk (`Level.isBrightOutside`). **DOWN:** limit `REST_CLIMB_TICKS` → IDLE; climbs at 2× `REST_CLIMB_SPEED` while warded. `SpiderSettleMixin` gives spiders a ticked `Warded.memoryStore()`, so both a Warding pulse and a ward area over the web (`sense/Warded.isWarded`) send CLIMB/REST to DOWN and keep IDLE from re-settling until the scare ends. Entering IDLE gives gravity back and stops its path. Every acting state ends at once when it has a target (vanilla's goals then fight), is riding, or (a giant) has something to do.

## Numbers (`SpiderTuning`)

| What | Value |
|---|---|
| Territory | 2x2 chunks (a lair's giant: 3x3 centred on the lair, `Territory.span`); home web + 4 subsidiary (`TERRITORY_WEBS` 5); webs at least 6 apart sideways |
| Spinning while building | every 200-400 ticks (normal 400-800) |
| Claim retry | every 200 ticks |
| Release | on death/removal; or giant known gone 6000 ticks: not loaded, with its last-seen chunk loaded (checked every 200) |
| Settlers | checked every 100 ticks; 2 per subsidiary web; home radius 8 round the hub; walk gives up after 300 ticks |
| Resting | 50 % per check; 300-700 ticks; climb 0.1 blocks a tick |

## Builder's choices (owner to review)

- (builder) Territory released on death/removal, plus the 5-minute stale rule above.
- (builder) A giant with no free territory keeps roaming (round itself, not its web) and spinning only on unclaimed land; it claims as soon as one of its webs is on free ground.
- (builder) Home web cut: the oldest remaining territory web becomes home; the giant spins replacements up to 5.
- (builder) Settlers use subsidiary webs only, not the home web; 2 per web.
- (builder) Resting spiders sit upright in the middle of the web (Stormie's doesn't orient them in mid-air). Looks like the spider sits on the strands; checked in screenshots.
- (builder) Giant spawning is unchanged: a giant can still spawn inside a claimed territory (the 48-block spacing from other giants still applies). It then has to find free land for its own webs. Could be tightened to "no giant spawns in a claimed territory" if the owner wants.
- (builder) The `webs` client scenes release the giant's territory after each spin so the approved screenshots keep their three close-set webs.

## Tests

- Milestone `SpiderTerritoryGameTest.claimsATerritoryOthersCantWebIn`: the home web's chunk and 3 neighbours (4 chunks) are claimed, the home web is first; a second giant spins 0 strands there and has no territory.
- Milestone `SpiderTerritoryGameTest`:
  - `homeWebAndFourSubsidiaryWebs`: home web, then a subsidiary on the other trunk row (both inside the territory); with 5 webs it spins nothing though a free trunk pair is in reach; after one goes it spins the 5th; 4 subsidiary webs.
  - `aSpiderSettlesByASubsidiaryWeb`: a vanilla spider in the territory takes the subsidiary web's hub as its home (not the home web's) and walks to within 4 blocks of it.
  - `deathReleasesTheTerritory`: killed giant's claim is gone once it's removed; another giant claims there.
  - `aGiantInUnloadedLandKeepsItsClaim`: a giant unloaded with its chunk last seen in unloaded land isn't counted missing; with the chunk it was last seen in loaded without it, it is.
  - `savedAcrossAReload`: the attachment encodes and decodes with owner, square and webs; after dropping the in-memory claims, they're read back from the attachment with the chunk lookup intact.
- Each territory test runs in its own test environment (`spider_territory_claim/webs/settle/death/save`, empty like `spiders`): environments run as separate batches, so no neighbouring test's giant sits in its 2x2 chunks. Other giant tests (`GiantSpiderGameTest`) use `spinFree`, which releases the claim right after spinning, for the same reason.
- New test structure `territory_field` (20x16x20, stone floor, open).
- Client part `territories` (`TerritoriesClientGameTest`): a spruce grove, a giant with home + 4 subsidiary webs, a vanilla spider that settles and rests in a subsidiary web. Shots: territory-overview, territory-home-web, territory-spider-resting, territory-spider-from-below, territory-spider-resting-32x.
- Milestone objectives without a test yet:
  - A territory whose giant is known gone 5 minutes is released.
  - A resting spider that's hit drops and fights; one saved while resting has gravity after load.
  - A giant blocked by claims on all sides spins only on free land and claims there.
  - Nest sleepers and Fabricator spiders never settle.

## Open

- Should giants be kept from spawning inside another giant's territory?
- Numbers to playtest: 2 settlers per web, rest chance and length, the 6-block web spacing.
