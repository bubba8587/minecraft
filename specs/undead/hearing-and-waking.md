<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: hearing and waking

Part of the [Reworked Mobs: undead spec](README.md).

- **Listening:** the block entity implements `GameEventListener.Provider` (registered automatically for loaded full chunks, like sculk sensors), so hearing costs nothing between events. Vanilla vibration rules apply: sneaking silences steps, wool blocks, carpet muffles.
- **A disturbance meter, on the warden's model.** Owner's brief: "players have to do SOMETHING to wake them ... and not trigger them from a totally different hallway", but "don't make it too easy to get by them when being reckless".
  - Each heard noise adds points to the sleeper's meter: points x distance falloff x wall penalty x `sensitivity`.
  - The meter decays steadily.
  - At the wake threshold the sleeper wakes after a travel delay (a block tick of `floor(distance)` ticks); then the block goes and the real mob spawns with the same gear, facing the source.
  - No dice: the same noise always does the same thing.
- **Lazy decay, no ticker:** the meter is stored with the game time of its last change (block entity NBT `disturbance`, `disturbance_time`) and decayed on read.
- **Stirring:** crossing the stir threshold upward plays the mob's ambient sound quietly and low (volume 0.35, pitch 0.6-0.7) from the block, as the player's warning. Cheap: one sound, only on the crossing.
- **Chain waking:** a wake emits a custom `bubbas_reworked_mobs:awaken` game event. Other sleepers hear it through the same path (wool included). At most 4 wake per event (prior art capped cascades at 4), nearest first (`BY_DISTANCE` delivery with a budget set around the synchronous dispatch).
- If another mod cancels the spawn, the block stays (nothing is lost).

## The noise table

All values in `UndeadTuning` (starting values, owner to tune); code in `undead/sleeper/SleeperHearing` and `SleeperListener`.

| | Value | Warden, for comparison (26.3 source) |
|---|---|---|
| Events heard | `#bubbas_reworked_mobs:sleepers_hear` = `#minecraft:vibrations` + awaken | `#minecraft:warden_can_listen` (vibrations + shriek) |
| Listener radius | 16 | 16 |
| Footstep (step, swim, flap: vanilla frequency 1) | 40 points walking, x2 sprinting (the source's `isSprinting`; faster movement also means more steps per second) | every vibration: +35 anger |
| Every other vibration | 55 + 2.5 x its vanilla vibration frequency (`VibrationSystem.getGameEventFrequency`): landing / projectile land / splash 60, item use 62.5, entity action / equip 65-67.5, hit (entity damage) 72.5, eat / drink 75, chest open 80, block break 85, place 87.5, death 92.5 | +35 each; a projectile +10 the first time |
| Explosion, lightning | 1000 (wakes anything within ~10 blocks) | +35 |
| Awaken (a neighbour waking) | 300 (wakes sleepers within ~6 blocks at once) | n/a |
| Distance falloff | 1 within 2 blocks, then `((12 - d) / 10)^2`: 3 blocks 0.81, 4: 0.64, 5: 0.49, 6: 0.36, 8: 0.16, 10: 0.04, 12+: 0 | none (only a 2 s cooldown between vibrations) |
| Walls | x0.3 per opaque full block (`isSolidRender`) on the straight line from the noise's block centre to the sleeper's, ends excluded, at most 3 counted. One `traverseBlocks` walk, after the cheap checks | vibrations ignore walls |
| Wool | the vanilla 6-ray `#occludes_vibration_signals` check: fully blocked | same |
| Decay | 0.5 per tick (10 a second): a half-disturbed sleeper settles in 5 s, a nearly woken one in 10 s | -1 anger per second |
| Thresholds | stir 50, wake 100 | agitated 40, angry 80, max 150 |
| Ignored | see the list below | spectators, sneaking, non-targetable sources |

Ignored by sleepers:
- spectators;
- `dampensVibrations` sources;
- sneaking, for `#ignore_vibrations_sneaking` events (steps, landings, item use, shooting);
- `#dampens_vibrations` on the affected block (carpets);
- the sleeper's own block;
- sources in `#bubbas_reworked_mobs:does_not_wake_sleepers` (default `#minecraft:undead`, so a woken horde shuffling past doesn't cascade by footsteps; only awaken events chain);
- animals (mob category other than monster or misc), except when they are hurt or killed (a fight is loud);
- a sleeper with `sensitivity` 0.

## What it adds up to

Each of these is a deterministic game test in `SleeperNoiseGameTest`, at vanilla speeds (walking 0.216 blocks a tick, sprinting 0.28, a step every ~1.7 blocks):

- Sprinting in circles 6 blocks out wakes it in ~1.2 s (test: <= 30 ticks).
- Sprinting straight past 6 blocks out wakes it before the player is 3 blocks past.
- Walking right past 3 blocks out wakes it within ~2 s (test: <= 50 ticks from 6 blocks before).
- Walking past 5 blocks out stirs it (peak ~85) without waking, and it settles to 0 within 10 s.
- Walking past 7 out (peak ~28) or sprinting past 11 out doesn't wake it.
- One footstep at 5 blocks is ~20 points.
- Two blocks broken or placed 4 blocks away wake it; one doesn't.
- Three jump landings 3.5 blocks away wake it; two don't.
- Two hits on a pig 3 blocks away wake it.
- An explosion 8 blocks away wakes it at once; one 15 away does nothing.
- Sprinting past 5 out behind 2 blocks of stone doesn't wake it (in the open it does).
- One awaken event wakes default sleepers 2 and 5 blocks away, but not one 10.5 away.
- Sneaking past 2 out is silent.

Also:
- Walking slowly round a sleeper at 3 blocks still wakes it within ~10 s (the meter gains ~3 per step net). At 8+ blocks, walking never adds up.
- Opening a chest right next to a sleeper (80) plus a few steps wakes it; the player has to sneak to loot.

## Creative mode, sensitivity, the woken mob

- **Creative mode** (the owner tests in creative): vanilla's `Player.getMovementEmission` emits steps and landings for any player on foot, creative included, and none while flying (`abilities.flying`). A creative player's steps wake sleepers like a survival player's (tested), but a woken undead never targets a creative or spectator player. A player's landing is checked from its movement packets (`updateFallDistanceAndCheckFallDamageForClientControlledEntity`) and heard on the server like any step.
- **Sensitivity:** each sleeper has a `sensitivity` (block entity NBT, default 1) that multiplies every noise: 0 never wakes (decor, warded), large always wakes (traps). Strong light and keep-asleep areas (the `api.Sleepers` hook, used by Totems & Artifacts' full-pyramid wards) scale it at read time (see [calming sleepers](calming-and-api.md)).
- Robbing keeps its own per-theft chance (see [robbing](robbing-and-mining.md)), multiplied by `sensitivity`.
- **The woken mob** is persistent (never despawns, outside the mob cap), keeps the sleeper's custom name and always drops its gear. One that wakes empty-handed grabs what's lying within 3 blocks, weapons first (see [grabbing what's lying around](loot-displays.md#grabbing-whats-lying-around)).
- **No wake-up violence** (owner: "the sleepers fight each other when they wake up!"). A woken mob takes its waker as its target only if the waker is a survival or adventure player. The awaken event's source is the mob that just woke (and footsteps can come from other mobs), so without this rule chain-woken undead targeted each other. A sleeper woken by a neighbour, a villager, a creeper or anything else wakes without a target and finds players with its normal AI.
  - **Retaliation stays vanilla** (owner: "undead can retaliate against arrows in the traditional vanilla sense"): a woken zombie hit by a skeleton's stray arrow may fight back through vanilla's `HurtByTargetGoal`.
  - Tests: `chainWokenUndeadDoNotFightEachOther`, `onlyASurvivalWakerIsTargeted`, `retaliationAgainstUndeadStaysVanilla`.

## Waking in tight spots

A sleeper lying somewhere lower than its mob is tall (a crypt wall niche under a slab, a shallow grave) would wake into a box overlapping blocks: not suffocating (its eyes clear a half slab) but stuck. Crypt niches are two blocks deep, so a lying sleeper (2 long, centred on its block) would otherwise lie half in the wall.

- `SleeperWaking.stepOutIfStuck` checks the mob's full bounding box against blocks only (`noBlockCollision`, so other mobs don't make a spot look blocked).
- If it's stuck, it moves to the nearest free spot with ground under it within 2 blocks, nearest first (`BlockPos.withinManhattan`, down included): beside it on the same level first (a niche's open side), then one up, then diagonals. With none, it stays.
- Milestone test: `BubbasReworkedMobsGameTest.sleeperInANicheStepsOutWhenItWakes`.
