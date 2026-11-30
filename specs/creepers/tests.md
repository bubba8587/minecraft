<!-- dte:C1,B17,B18,B19,D2 -->
# Creepers: milestone test objectives

Part of the [Reworked Mobs: creepers spec](README.md).

- **Core** (every build, `ReworkedMobsCoreGameTest`): `creeperSprintingNearbyStartlesWalkingDoesNot`.
- **Core** (`ReworkedMobsCoreGameTest`): `biomeCreepersKeepTheirSkins`: creepers spawned after `fillbiome` to birch forest, desert and nether wastes get birch, sand and vanilla, and keep them after a save/load round trip.
- **`CreeperGameTest`** (milestone):
  - `hitsFillTheMeterAndItDrains` (one hit still lingers after 5 s, gone by ~8 s; three hits light it);
  - `chasedThenHitOnceLightsIt` (80 ticks of `chased` reach the cap without lighting it; one hit then does);
  - `fullMeterHissesAndDefuses` (sneak, then backing out of range; then a hit during the hiss means sneaking no longer saves the player);
  - `blindedCreeperIgnoresMotion`;
  - `chargedCreeperStaysVanilla`;
  - `nearMissesStartle` (a snowball 1 block off counts, one 7.5 off doesn't);
  - `hidesWhenLookedAt` (behind a wall it walks to a half-hidden spot with its eyes in view; peekaboo: hidden when looked at, half out again when looked away);
  - `watcherSpawnsBehindCoverOutOfViewAndSpacedOut` (spawns out of sight, outside the view cone, 15-21 blocks away, watching; no second one within 48 blocks of it in 20 tries; vanilla random spawns blocked). It failed once in about 12 runs early on and never again (maxTicks 200); watch it;
  - `creepsToCloserCoverWhenUnseen` (far wall spot first, over 14 blocks, then a spot 3+ blocks closer, never closer than 3);
  - `runsToFartherCoverWhenShot` (a still player's arrow hit sends it to a peek spot 3+ blocks farther; one arrow doesn't light it);
  - `runsToFartherCoverWhenApproached` (player walks at it for 24 ticks; it notices; the meter never passes the chase cap or lights; it reaches a spot 3+ blocks farther, jumpy (meter above 0));
  - `approachThroughSolidWallGoesUnnoticed` (stone wall between: no reaction; fails with the sight check off) and `approachThroughGlassIsNoticed`;
  - client part `pillarmock` (`PillarMockClientGameTest`, named-only, never in the full suite): staged mock-ups of the planned pillar creeper, six biomes; no feature code;
  - `neverOpenGroundWithCoverAround` (one 3-tall log 9 blocks out; never open ground for 240 ticks, and it reaches a spot);
  - `watcherLeavesOutOfSightByDay` (day, watcher with `leaveIn(0)`; seen while leaving for 20+ ticks without vanishing, then vanishes where no player can see it).
- **`CreeperPillarGameTest`** (milestone; environments `creeper_pillar`, `creeper_pillar_off`, `creeper_pillar_bump`, with game rules `mob_griefing` and `random_tick_speed` 0 so grass doesn't decay mid-test):
  - `buildsPillarOfGroundBlocksAndPeeks` (grass field, mobGriefing on, no cover: a 2-high pillar of exactly the ground's grass block state, exactly two 1-deep dents and no 2-deep hole, then it holds a peek spot beside the pillar);
  - `noPillarWithoutMobGriefing` (no block changes, never carries, open-ground stance);
  - `addsOneBlockOnALoneBlock` (a lone grass block 10.5 blocks from the player: it builds on it, adds exactly one, one dent).
- **`PillarClientGameTest`** (client part `pillar`, in the full suite): plains and desert, a creeper watching an armor stand with real AI (held still with NoAI only for each shot): `pillar-<biome>-carry`, `-second`, `-peek`, `-peek-near`, `-side`.
- **`CreeperClientGameTest`** (client part `creepers`): screenshots `creeper-peek` (from the watched armor stand: half behind a one-log tree), `creeper-peek-side`, `creeper-hidden` (player looking at it), `creeper-caught` (looked away, then straight back), `creeper-startle-bar` (the `show_meters` bar after two hits), `creeper-window` (from inside a small plank house, it peeks round the pane's frame) and `creeper-window-outside`. `creeper-caught` and `creeper-window` wait 10 ticks after it settles, since the client shows mob movement a few ticks late.
- **`BiomeCreepersClientGameTest`** (client part `biomecreepers`): every skin in a row, four per shot left to right, plus charged vanilla and charged birch, a birch creeper half behind a birch trunk and a sand creeper against sand, at 16x and 32x.
- **Not yet tested (objectives):**
  - with cover 18 blocks off and none nearer, it walks there (far cover);
  - in the open it holds 12 and edges back while looked at;
  - it backs off when dashed at in the open;
  - peekaboo triggers when the player looks within 25 degrees of its edge, not only its eyes;
  - riders and mounts are counted once;
  - knockback toward it startles;
  - gliding with elytra startles;
  - a sneaking player closing in makes it back behind cover;
  - it repositions when the target leaves its view;
  - the game rule off brings vanilla spawns back;
  - it goes back to its old spot when caught walking up in the open;
  - the leave countdown runs 2x when not looked at;
  - a hissing leaving creeper doesn't vanish;
  - pillars: looked at mid-build it freezes and resumes when looked away;
  - pillars: a startle or approach mid-carry puts the block back in its dent;
  - pillars: the 5-minute cooldown;
  - pillars: death while carrying puts the block down.
