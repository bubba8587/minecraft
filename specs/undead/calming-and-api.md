<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: calming sleepers (light and bells), the sleeper hook

Part of the [Reworked Mobs: undead spec](README.md).

The Grave Talisman and the Totem of Warding live in Bubba's Totems & Artifacts (C6; `specs/totems-artifacts/README.md`: the talisman, the totem's pulse, wards, the totem statue; old saved items load there through registry aliases). What stays here is what calms or wakes sleepers on its own (light, bells) and the hook that mod uses.

Numbers in `UndeadTuning`: `LIGHT_CALM_LEVEL`, `LIGHT_CALM_FACTOR`, `BELL_POINTS`, `BELL_RANGE`.

**Light** (owner: strong light near a sleeper makes it a little harder to wake, like torches on spawners):
- `SleeperBlockEntity.effectiveSensitivity(level)` = stored sensitivity x 0.7 (`LIGHT_CALM_FACTOR`) at block light 12 or more (`LIGHT_CALM_LEVEL`, just above what spawners allow), and x 0 inside a keep-asleep area (`SleepAreas`, below). Used by hearing, bells and robbing.
- Sky light doesn't count. The light lookup only happens for noises in earshot. Placing the torch is itself a noise.
- *Agent's choice:* the step at 12 and the x0.7.
- Test note: the game test server's light engine lags (block light still 0 forty ticks after placing glowstone), so the light test waits up to 600 ticks.

**Bells** (owner: extra loud to sleepers, heard as far as players hear them):
- `BellBlockMixin` (RETURN of `attemptToRing(Entity, Level, BlockPos, Direction)`) calls `undead/sleeper/SleeperBells.rang`, which walks the loaded chunks' sleepers within 32 blocks (`BELL_RANGE`, no chunk loads; `SleeperFinder`) and feeds each through the listener's shared `hear` path (wool, walls, stir, wake, travel delay).
- A ring is 250 points at the bell (`BELL_POINTS`), falling off linearly to 0 at 32: it wakes sleepers within about 19 blocks and stirs them out to about 25. *Agent's choice:* the 250 and the linear falloff.
- Walls and wool muffle a bell like any noise (owner: a surface bell doesn't wake a crypt below).
- Any ring counts (a hit, a projectile, redstone). The listener ignores the bell's own BLOCK_CHANGE vibration so it isn't counted twice.

## Sleeper hook for other mods (`api/Sleepers`)

A small public class, `io.github.bubba8587.bubbas_reworked_mobs.api.Sleepers`, the same idea as Reworked Beacons' payload API. Stable: add methods, don't change them. Its user today is Bubba's Totems & Artifacts, which compiles against it; each requires the other (B22 oneModSet), and this mod never compiles against Totems. The other API class for crypts is `api/Crypts` (`specs/graveyards.md`).

- `int calm(ServerLevel, Vec3 centre, double radius, float points)`: takes points off the disturbance meter of sleepers in range (wake 100; never below 0).
- `void keepAsleep(ServerLevel, Object source, AABB area, int lifetimeTicks)` / `void release(ServerLevel, Object source)`: sleepers inside the area never wake from noise, bells or robbing. Each source's area lapses unless refreshed, so callers need no cleanup hook. Backed by `undead/sleeper/SleepAreas`; `effectiveSensitivity` checks it.
- `boolean isKeptAsleep(Level, BlockPos)`, `boolean isSleeper(Level, BlockPos)`, `double nearestSqr(Level, Vec3, double range)` (client or server).
