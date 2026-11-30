<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: vigil, ender pearls, particles, hostility, wards

Part of the [Reworked Mobs: endermen spec](README.md).

## Vigil (owner)

- An enderman with nothing to do near a complete cairn walks to its place in a ring around it: 3 blocks outside the footprint, at an angle fixed by its id so the ring spreads out (`vigilPlace`). A place it can't reach is given up for 60 s like any job's spot ([the caretaker's mind](minds.md)).
- It stands there staring at the cairn, its gaze drifting to a new point on it every 2-6 s (`VIGIL_GAZE_*`; owner: they looked frozen), for a minute at a time, then looks for work and most likely takes its place again.
- Newcomers at a complete cairn arrive empty-handed, so a finished cairn gathers a growing ring of silent watchers.
- A vigil isn't work: eye contact still angers them.
- If the cairn is damaged the vigil breaks up (and the site spawns builders again).
- The vigil ring stays (owner); builders don't wait in a ring, they set blocks down ([spawning](spawning.md#builders-set-blocks-down)).

## Ender pearls (owner)

Finished cairns are the overworld's pearl source: the vigil ring is there to be farmed. It is dangerous: hitting one near a cairn angers all within 24. The cap of 8 is how many stand at once, and a complete site refills at 35 % per 5-second check while a player is near, roughly 4 a minute at night while they're being killed. The owner keeps this refill rate.

## Particles on complete cairns (owner; `CairnGlow`)

- A complete cairn within 96 blocks of a player shimmers: every 4 ticks a few purple portal particles around two random blocks of it, and one end rod sparkle drifting up from its highest block.
- The sparkle is sent long-distance, so a finished cairn shows from far off at night.
- Completeness is re-checked every 2 s. Vanilla particles, no assets.

## Hostility (E4)

- Vanilla eye contact still angers an idle enderman. One busy on a job (repairing or building, not standing vigil) ignores it (`isBeingStaredBy` returns false).
- Breaking a block of a cairn that stood as designed, or hitting a caretaker within 64 blocks of a site, angers every caretaker within 24 blocks of it at that player (vanilla's anger timer).
- Creative and spectator players don't anger them this way. Explosions don't count.

## Wards (E2)

- Reworked Mobs API `api/Endermen` (`keepOut`, `release`, `isKeptOut`, `isCairnBlock`; like `api/Sleepers`, it lapses unless refreshed).
- Inside a kept-out area endermen judge nothing (no repair, no building there), and a site whose centre is inside spawns nothing.
- Bubba's Totems & Artifacts calls it for **every** ward (any pyramid) through its `compat/SleeperHook` (`keepEndermenOut` / `releaseEndermen`; `ReworkedMobsSleepers` calls the API and ignores a `LinkageError` from an older Reworked Mobs).
- The Totem of Warding's barrier also keeps endermen (monsters) from walking in.
