<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Warding

Part of the [Bubba's Totems & Artifacts spec](README.md).

Owner's goal: mob-free zones without spamming torches. Owner decisions: `docs/research/area-gems-and-warding.md` ("Owner decisions"); the beacon side: `specs/reworked-beacons.md`. Numbers in `warding/WardingTuning`. *(agent's choice)* marks the builder's picks. Follows B17 (vanilla flee behaviour, the cooldown sweep, the spawner light rule), B18 (mobs holding a totem pulse too) and B19 (the pulse rhythm shows as the cooldown sweep).

**The item** (`bubbas_totems_artifacts:totem_of_warding`, `warding/TotemOfWardingItem`): an artifact like the Totem of Undying (uncommon, stacks to 1), found only (owner: a mix of places, more common than the Totem of Undying), never a gem. Placeholder art from `tools/warding-textures.py` (16x and 32x).

## Held

- **Rhythm (owner):** in either hand (`Item.inventoryTick`, MAINHAND or OFFHAND) it pulses every 10 s (`PULSE_INTERVAL_TICKS` 200), the first as soon as it is held off cooldown. Players get vanilla's cooldown sweep (`ItemCooldowns.addCooldown`); other holders use a weak map of next pulse times. Held, it doesn't stop spawns (owner).
- **The cooldown doesn't block setting a statue down:** `StatuePlaceCooldownMixin` (server `ServerPlayerGameMode.useItemOn`) and `ClientStatuePlaceCooldownMixin` (client `MultiPlayerGameMode.performUseItemOn`) skip the vanilla cooldown check for any `StatueTotemItem` used on a block; right-click in the air still respects it.
- **Visuals:** soul-fire ring at shin height (below a player's eyes), rising souls, low amethyst chime *(agent's choice)*.
- **Pulse:** every `Enemy` within 8 blocks (`PULSE_RADIUS`) flees the holder for 100 ticks (`FLEE_TICKS`), keeping away while within 12 (`FLEE_KEEP_AWAY`), speeds 1.0 / 1.2 within 7, like a creeper from a cat *(keep-away: agent's choice)*.
  - Goal-driven `PathfinderMob`s get `WardFleeGoal` (priority 0, MOVE flag, added on first scare). Vanilla's `AvoidEntityGoal` can't be reused: it only flees entities a monster could target, which leaves out creative players and monsters holding a totem; its picks are copied.
  - The goal tries `FLEE_TRIES` (6) vanilla `getPosAway` positions and runs to the one farthest from the holder, so it runs straight away instead of sidestepping.
  - Brain mobs with `AVOID_TARGET` (piglins, hoglins) get that memory for 100 ticks.
  - Not affected (limitation): slimes, ghasts, phantoms, vexes, the warden, breezes.
  - Sleepers within 8 blocks lose 40 points (`PULSE_CALM_POINTS`, via `Sleepers.calm`) *(agent's choice)*.
- **Mob holders:** a mob holding a totem pulses on the same rhythm (B18), and a woken undead can pick one up *(agent's choice; open question)*.

## Wards (a totem in a Reworked Beacons beacon; owner)

`compat/WardingBeaconPayload` accepts the totem, power 1, 1 layer. `apply` = `Wards.put(level, pos, area, levels >= 4, 100)`. Screen lines: "No monsters spawn or enter", and "Sleeping undead stay asleep" (4 layers) or, greyed, "4 layers: sleeping undead stay asleep". The sleeper line shows only when Reworked Mobs is installed *(agent's choice: without it the line describes nothing)*. `-PwithBeacons` puts the beacons jar on the game test classpath.

- **Any pyramid: no natural monster spawns** inside (`WardSpawnStateMixin`; `PhantomSpawnerMixin` wraps `isValidEmptySpawnBlock`, so phantoms count *(agent's choice)*). Spawners, trial spawners, raids, bosses and commands spawn as normal (owner).
- **Any pyramid: monsters don't walk in.** `WalkNodeEvaluatorMixin` / `SwimNodeEvaluatorMixin` (HEAD of `getPathTypeOfMob`) return BLOCKED for a kept-out mob's node inside a ward it isn't in. Every 20 ticks (`WARD_SWEEP_TICKS`) goal-driven monsters inside walk out through the nearest side; no despawn or damage *(agent's choice)*. Ranged monsters outside can still shoot in (limitation).
- **Any pyramid: an invisible wall for every kept-out mob** (owner: every monster, including ones that don't path, and happy ghasts, wild or ridden).
  - "Kept out" = `Enemy` or a happy ghast (`WardBarrier.keptOut`). The ward sweep skips what `keptOut` skips (deactivated Fabricator mobs).
  - `WardBarrier` runs at the TAIL of each such mob's `LivingEntity.tick` (`MobTickMixin`, server) within 3 blocks of a ward. `Wards.blocksEntry` checks "any wards in this level?" first, so it costs one map check per mob tick when no ward exists. No damage; mobs slide along the edge.
  - At the edge moving in: inward motion dropped. Crossed in since last tick: put back on the edge (the barrier keeps its own "last seen outside" per mob in a weak map, because the mob's old-position fields weren't reliable).
  - Already inside: pushed 0.06 blocks/tick outward through the nearest side (top or bottom for no-gravity mobs); walkers also walk out. The nearest-face exit is computed once (`WardBarrier.exitNormal`).
  - Steered vehicle (a ridden happy ghast): moved out by min(depth + 0.6, 1) blocks a tick, with `ClientboundMoveVehiclePacket` to the rider; a small rubber-band on lag (limitation). Passengers are skipped.
- **4 layers: sleepers inside stay asleep** (`Sleepers.keepAsleep` for the ward's area).
- **Lifetime:** `Wards.put(level, key, AABB, keepsSleepersAsleep, lifetimeTicks)` lapses unless refreshed. Each 80-tick beacon pulse refreshes it for 100 ticks (`WARD_DEFAULT_LIFETIME_TICKS`), so a ward ends about 5 s after its beacon stops. One map lookup when no ward exists.
- **Trapped inside a ward** (owner reported a skeleton in an enclosed ward "stuck running/jittering"): a monster inside plans its walk out (`WardFleeGoal`, up to 6 `getPosTowards` tries). When none gives a walk that ends outside (an enclosed room), it counts as trapped for 10 s (`TRAPPED_RECHECK_TICKS` 200): it stops trying to leave, the outward push skips it, and it behaves normally (fights), then looks for a way out again. *Builder's choice the owner may change: trapped monsters fight as normal rather than cower.*
