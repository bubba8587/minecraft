<!-- dte:C8,B15,B17 -->
# World Tweaks: Scuttler Golem (built)

Part of the [Bubba's World Tweaks spec](README.md).

A small sculk ant that tends a rune-addressed 2x2 sculk patch and carries whole barrels (with everything in them) underground between matching-address patches.

**Design (owner):**

- **Built:** a carved pumpkin (or jack o'lantern) in front of **two sculk blocks in a line**, all three lying flat on the ground like an ant (head, thorax, abdomen). It spawns on the middle block facing the pumpkin. A pumpkin stacked on sculk builds nothing.
- **Carries the barrel itself:** it picks up the entire barrel (contents kept) and sets it down at the other end.
- **Digs in only through 2x2 sculk patches (owner):** each patch is a **2x2 patch of sculk blocks** flush in the floor with nothing solid or liquid above.
- **Rune-addressed stations (owner, 2026-12-16):**
  - **Patch address:** carve **all 4 Chisel runes** onto the top faces of a 2x2 sculk patch (rotation-free unordered multiset; partially carved 1–3 rune patches stay glowing and do not route until all 4 are carved). Matching addresses link **strict 1-to-1 pairs** across any distance in the same dimension (`ScuttlerNetwork` `SavedData`). If a **third** patch carves an address already claimed by a pair, it does not register; after a `SCUTTLER_CONFLICT_DELAY_TICKS` (25 ticks) grace window (so click-cycling past a taken rune cancels cleanly), the conflicting patch plays a sculk shriek, puffs sculk soul / smoke particles, and overwrites its own 4 runes with the first unused 2x2 pattern from a curated list (falling back to a full 4-rune scan).
  - **Ceiling barrel spots:** carve **1 Chisel rune** on the **underside (`DOWN` face)** of any full ceiling block **2 to 5 blocks above the floor** (leaving at least 1 air block above the barrel) within **5 blocks horizontally** (±2 vertically) of the 2x2 patch. Barrels sit on the ground directly underneath; one Scuttler manages up to **8 barrel spots** around its patch.
  - **Two-way, no click-linking:** any ready barrel (full or redstone-powered) under a ceiling rune routes to an empty floor spot under the matching ceiling rune at a partner patch. Delivered barrels wait for a contents change or a fresh redstone pulse (`ScuttlerStations.markDelivered`). A Scuttler built or led near a carved 2x2 patch adopts it automatically.
  - **Rune glow:** sculk is dark, so **sculk patch runes glow** from the initial carve until a Scuttler is assigned and a partner patch exists (system ready), dim while idle, and **glow again** whenever a Scuttler is actively sinking into or surfacing from that patch (or if the route becomes unstaffed). **Ceiling runes** stay dim while idle, **glow for 40 ticks (2 s)** with downward enchanting glyphs and a sculk click when freshly carved in range, and **glow** while a Scuttler is actively picking up or delivering at that spot.
- **Travels underground:** it sinks into the ground like spreading sculk and surfaces at the partner patch after a delay based on distance. In transit it exists only as data, so unloaded chunks between don't matter; if the destination chunk isn't loaded when due, it surfaces when that chunk loads.
- **Not silent:** its sounds and vibrations are ordinary.
- **Look:** an ant lifting its bodyweight: A's low head and bone-rib "arms" holding the barrel, C's stubby legs, a big ant abdomen (owner's picks across three art rounds).

**As built:**

- Entity `bubbas_world_tweaks:scuttler_golem`, `golem.scuttler.ScuttlerGolem extends AbstractGolem`. `MobCategory.MISC`, hitbox **0.98 x 1.0**, eye height 0.75, tracking range 10, 20 health, speed 0.25, step height 1.
- Registration, build pattern, events: `golem.scuttler.ScuttlerGolems` (ticks `ScuttlerTransit` and `ScuttlerNetwork`). Cross-mod rune hook: `api/ScuttlerRunes` (World Tweaks), registered by Totems & Artifacts' `compat/ScuttlerRunesBridge` (`RuneCarvings.CARVED` and `RuneCarvings.CLEARED`).
- **Stations (`golem.scuttler.ScuttlerStations` & `golem.scuttler.ScuttlerNetwork`):** `patchAddress` reads the 4 `Direction.UP` faces of a 2x2 sculk patch (sorted); `barrelSpotUnder` resolves `Direction.DOWN` ceiling runes 2–5 blocks above a sturdy floor within `SCUTTLER_STATION_RADIUS` 5 (up to `SCUTTLER_MAX_BARRELS` 8 per patch). `ScuttlerNetwork` (`scuttler_network.dat`) persists patch addresses, assigned Scuttler UUIDs, and cached barrel runes for unloaded-chunk routing, and drives all patch/ceiling rune glow transitions.
- **Pauses (owner):** every transition keeps the `SCUTTLER_PAUSE_TICKS` 25 beat (`Phases`): before lifting, after lifting, on the patch before sinking, after surfacing, before setting down, after setting down, and in `IDLE` before checking the next barrel — never single-tick state snaps. Loaded while `SINKING` or `SURFACING`, it resumes where it was (`Phases.resume` with saved time).
- **Taking & setting down:** `ItemStack(BARREL).applyComponents(barrel.collectComponents())` (contents, custom name, lock), then `clearContent()` and air. Setting down places `barrel[facing=up]` + `applyComponentsFromItemStack` + `ScuttlerStations.markDelivered`.
- **Blocked drop-off / fallback:** if the destination floor spot is occupied or broken on arrival, it waits beside it tapping a leg for `SCUTTLER_RETURN_TICKS` 400 (20 s), then brings the barrel back to its original floor spot; if that is also blocked after another 400 ticks, it sets the barrel down on the nearest free spot beside itself (off sculk if possible) so a barrel is never held permanently.
- **Transit (`golem.scuttler.ScuttlerTransit`):** `SavedData` per dimension (`scuttler_transit.dat`). Trip time `max(SCUTTLER_MIN_TRIP_TICKS 40, ceil(distance * SCUTTLER_TICKS_PER_BLOCK 5))`. Loaded chunks only; parked travellers wake on `ServerChunkEvents.CHUNK_LOAD`.
- **Death:** `dropEquipment` drops the carried barrel with its contents; removal unassigns the Scuttler from its home patch so the patch runes glow again.
- **Client (`client/golem/scuttler/`):** model at `SCALE` 1.0, ribs locked upright when carrying and splayed to 0.62 rad when empty, eyes-style emissive glow layer `scuttler_golem_glow.png`, 128x128 (32x 256x256).
- Tuning: `WorldTweaksTuning` "Scuttler Golem".

## Mind

`ScuttlerGolem`'s states are a `Phases` (`specs/mob-behavior.md`), tracked for traces (`python3 tools/report.py tweaks scuttlerSculkBroken`). It works for players and doesn't watch them: only their changes to its stations, its body and its chunk matter.

| State | Breaks the pickup (barrel or sculk) | Blocks or breaks the drop-off | Covers or breaks a patch | Walls in it or its target | Leashes or boats it | Hits or shoots it | Its chunk unloads | Anything else (walks away, stands by, sneaks, hides, creative or spectator, a second player, day or night, dies or logs out) |
|---|---|---|---|---|---|---|---|---|
| IDLE | nothing to lift; stays | won't lift (can't set off); stays | won't lift while either end has no patch; stays | walking back: 4 paths that can't reach and it leaves the pickup a while; then it goes home underground from a patch by its drop-off | HELD | STARTLED | saved; carries on | nothing; any player can give an empty golem a new route |
| GOING | carries on | carries on; finds out at the drop-off (WAITING) | its patch re-checked every 10 ticks: walks to the next nearest, or WAITING | patch: skipped after 4 tries, next nearest; station: blocked, so it brings the barrel back or sets it down; 20 s limit: WAITING | HELD, keeps the barrel | STARTLED | saved; walks on after its beat | nothing |
| SINKING | carries on | carries on | in its beat: own patch gone, walks to another; far end has none, WAITING. Digging: if the far end has none once under, comes back up | carries on (it's on its patch) | in its beat: HELD; digging: comes back up from as deep as it got, then HELD | in its beat: STARTLED; digging: keeps digging (hurt sound and flash) | saved; resumes as deep as it was | nothing |
| SURFACING | finds out at the next step | finds out at the next step | finds out at the next step | finds out at the next step | finishes coming up, then HELD | finishes coming up (hurt sound and flash) | saved; resumes as high as it was | nothing |
| SETTING_DOWN | putting back on broken sculk: WAITING | delivering to a blocked drop-off: WAITING beside it | carries on | carries on (it's there) | HELD | STARTLED | saved; beat replays | nothing |
| WAITING | at the pickup: after 20 s sets the barrel down beside itself | at the drop-off: after 20 s brings it back (owner) | goes as soon as a patch is clear; after 20 s brings it back, puts it back, or (empty) rests | after 20 s, as for the other columns | HELD | STARTLED | saved; the 20 s restart | nothing |
| STARTLED | runs, then picks up where it was | runs, then picks up where it was | runs, then picks up where it was | runs, then picks up where it was | runs on the lead, then HELD | keeps running (the 3 s don't restart) | saved; ends at its limit | nothing |
| HELD | re-checked once let go | re-checked once let go | re-checked once let go | re-checked once let go | let go: WAITING, picks up where it was | STARTLED (runs on the lead), then HELD | saved with the lead | nothing |

Underground it is data, not a mind: if every patch by its destination stays covered it waits under, safe, until one is clear (any 2x2 patch within 4 blocks of the station counts).

Per state (limit and fallback, beat, what it re-checks):

- **Ready barrel:** full (comparator 15) or powered. A barrel a Scuttler delivered is marked with its contents and whether it was powered (`ScuttlerStations.markDelivered`, kept in the barrel's custom data), and is not ready again until its contents change or power comes on having been off since it arrived (power going off never sends it). So two Scuttlers on opposite routes between the same two stations do not pass one barrel back and forth. A barrel put back or set down beside the golem is not marked. Test `ScuttlerRouteGameTest.aDeliveredBarrelIsNotReadyAgainUntilItChanges`.
- **IDLE**: open-ended (waits by its pickup for a ready barrel). Beat 25. Every 10 ticks: its pickup, `canSetOff`, or the way home.
- **GOING** (to a patch or station): 25 + 400 ticks, then WAITING (that walk counts as a failed try). Beat 25. Every tick: leash or boat; at its target; every 10 ticks its patch; its path when it ends or every 40 ticks (`Attempts`).
- **SINKING**: 25 + 30 + 10 ticks, then SURFACING. Beat 25 on the patch. At the beat's end: still on a whole patch, and a patch at the far end; digging, a lead pulls it up.
- **SURFACING**: 30 + 10 ticks, then WAITING. No beat. Walks on at 30 ticks.
- **SETTING_DOWN** (at the station with a barrel): 25 + 10 ticks, then WAITING. Beat 25. At the beat's end: the station takes the barrel, and it's in reach.
- **WAITING**: 400 ticks (`SCUTTLER_RETURN_TICKS`), then IDLE: with a barrel it brings it back (or puts it back if it never left the pickup), or sets it down beside itself if it was already bringing it back. Beat 10. Every 10 ticks: retries its next step.
- **STARTLED** (hit by anything in vanilla's `panic_causes` tag): `GOLEM_STARTLED_TICKS` 60, then WAITING, which retries its next step. Beat `GOLEM_STARTLE_BEAT_TICKS` 8: stops and looks at the attacker; then vanilla's `PanicGoal` at the copper golem's speed (1.5).
- **HELD** (on a lead or riding): open-ended (a player is moving it). Every tick: let go, then WAITING.
