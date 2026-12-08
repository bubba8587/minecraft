<!-- dte:C1,B17,B18,B19 -->
# Reworked Mobs: drowned — tests and station idea

Part of the [drowned spec](README.md).

## Test world station idea (designed, not built)

"The drowned shore":

- A small pond with a 2-deep shelf by a grass bank and a deep middle.
- One drowned pinned to a lurk spot (`DrownedMind.pinTo`: keeps its spot with no player near).
- A villager on the bank behind a fence, facing the water, so the drowned sinks while the villager watches.
- Shots: from the bank (head just showing), and from the side at water level.

## Milestone test objectives

- **Core** (every build, `ReworkedMobsCoreGameTest`): `drownedGrabsAndDragsToDeepWater`. A survival player at the edge with their back turned is grabbed within 4s, held the whole way despite sneaking, and dragged backwards out over the pit, eyes under water, drowned upright; done as soon as it gets there.
- **Milestone** (`DrownedGameTest`):
  - `gripLoosensWithHitsAndTightensWhileDragging`
  - `secondDrownedJoinsAndHoldsHarder`
  - `staredAtItSinks`: stared at, sunk and crouched with its head at or under the surface; looked away from, eyes above the surface and upright.
  - `gripTightensToFullAndHitsHarder`: starts from a second short of full grip, not 10s of dragging.
  - `swimsToALurkSpotNearThePlayer`: from the deep pit to the shallows by the shore, facing it. This also covers, statistically, a drowned swimming out of a pit getting over the lip onto 2-deep shallows (a deterministic start under the lip didn't reproduce the hover, so there's no separate test).
  - `onlyBacksTurnedAreGrabbed`: facing it, or creative, not grabbed.
  - `hitsKnockAirOutUnlessWaterBreathing`
  - `gripPointsFavourAxesImpalingKnockback`
  - `strongerAndNoTridents`: 200 natural spawns, tuned health and armor, no tridents.
  - `spawnerDrownedStayVanilla`: spawner and trial spawner drowned get the vanilla flag, 20 health, tridents possible; the flag survives a save.
  - `savedWhileLurkingHasGravityAfterReload` (own environment `drowned_reload`): lurking switches gravity off; saved and loaded, it has gravity again (`DrownedMixin.readAdditionalSaveData`).
  - `releaseLiftReachesTheHeldPlayer` (`drowned_release`): a recoil release lifts a held survival player by 0.3 and sets vanilla's knockback flag (`syncVelocity`), so the player's own game gets it.
  - `buriedTreasureCanHoldATrident`: buried treasure holds a trident entry at `TREASURE_TRIDENT_CHANCE` (structure, no rolling).
  - `huntsASwimmerAndGrabsThem` (`drowned_hunt`): a player under water in the pit is hunted from the pit floor and grabbed within 15s, never hit, and the chase target is dropped once it holds them.
  - `breaksABoatAndGrabsItsRider` (`drowned_boat`): a player in a boat over the pit: the hull takes blows until the boat breaks, the grab comes at least 0.75s after the break, and the rider is never hit. Unit: `BoatBlowsTest` (the fourth blow breaks a vanilla boat; never the first). Trace `DrownedReports.boatHunt`.
  - `riderSteppingOutIsHuntedWithNoBeat` (`drowned_boat`): a rider who steps out of the boat while it is hunted is chased as a swimmer within 2 ticks, with no break beat (that is only for a broken boat).
  - `boatBreakIsOneBeatForEveryDrownedAndCheap` (`drowned_boat`): three drowned on one boat: none grabs before the break beat is over, the grab never shares a tick with the rider picking up the boat's item, and no server tick from the break to the grab takes 250 ms (5 ticks; a loop, a search or a chunk load would). Reports `DrownedReports.boatBreakCost` (per tick: server time, packets to the rider, entities, advancements) and `boatDestroyParts` (each vanilla part timed cold and warm).
  - Player-action cells (ways out):
    - `givesUpAnUnreachableSpotAndPicksAnother`: the pool walled off from the pit, a player standing still on the bank; it gives the first spot up within the travel limit for can't-get-there (a few paths, not one a tick), picks another, never lurks.
    - `lungeAtAFencedPlayerEndsInTime`: a turned back at the edge starts a lunge; the player steps back behind a fence during the wind-up; the lunge ends within its limit, it backs off, the player is never grabbed.
    - `heldPlayerGoingCreativeIsLetGo`: a held survival player who switches to creative is let go within a second; it backs off.
    - `wardedOffItLeavesEveryState`: an avoid target in its brain (what a Totem of Warding's pulse leaves) takes it out of LURK, DRAG (letting the villager go), RETREAT, and TRAVEL within 2 ticks, and it rests (IDLE) once the avoid target expires. Totems & Artifacts' `WardingGameTest.pulseMakesADraggingDrownedLetGo` checks a real pulse: the held holder is let go within 3 ticks and the drowned backs off.
  - Trace (`DrownedReports.unreachableSpot`, `python3 tools/report.py mobs unreachableSpot`): the walled-off scene as a timeline. Trace `DrownedReports.swimmerHunt`: the swimmer column.
  - Tests use their own structure `drowned_pool` (land, 2-deep shallows, an 8-deep pit), not one dug under the shared field: digging below a shared structure leaves blocks the runner never clears and made `SleeperNoiseGameTest.strongLightCalmsSleepersInWorld` fail every run.
- **Client cost of a boat break** (`DrownedBoatLagClientGameTest`, client part `boatlag`, only when named, about 2.5 min): the camera player in a boat, a real drowned breaks it and grabs them, three rounds (cold, then warm); prints `[boatlag]` lines per tick (client frame, server tick, particles, entities) and the server thread's sampled stacks for any tick over 25 ms (`[boatlag-stack]`).
- **Client** (`DrownedClientGameTest`, client part `drowned`). Screenshots (previews kept in `docs/previews/drowned/`):
  - `drowned-lurk`, `drowned-lurk-low`: upright, head above water;
  - `drowned-sunk`: a villager stares, under the surface;
  - `drowned-grab`: surged at a villager with its back turned;
  - `drowned-drag-deep`: upright under water holding it;
  - `drowned-swim`: lying, swimming to its spot;
  - `drowned-crawl-side`, `drowned-crawl-front`: lying, crawling on land, at night;
  - `drowned-held-player`: the camera player held, third person, with the grabbed hint.
- **Not yet tested (objectives):**
  - A hunt ends within a second of its limit, of the victim going creative, and 2s after they leave the water; two timed-out hunts and it leaves them alone.
  - Hit by a swimmer while idle or lurking, it hunts them; hit from land, it backs off.
  - A passive mob afloat within 16 blocks is hunted with a player near, and not without one.
  - Two drowned hunting one swimmer: the second takes the other leg.
  - Riptide frees a held player and launches them, and awards `grip_broken` (and `grip_broken_three` with three holding) as the meter does. Objective, no test yet: a riptide release in DRAG goes through `DrownedMind.brokenFree`.
  - Knockback and Impaling hits in a live grab.
  - A held player can target the drowned with the crosshair (client).
  - It crawls back down the bank dragging a victim.
  - Hit from the shore (lurking, traveling, or idle), it backs off and lurks somewhere else.
  - Two timed-out lunges at one player and it leaves them alone for 30s.
  - A drag that goes past 60s lets go.
  - A reloaded drowned throws off a saved passenger.
  - The held player isn't drawn sitting.
