<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of the Beginning (`beginning/TotemOfTheBeginningItem`, `beginning/BeginningAreas`, `compat/BeginningBeaconPayload`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

Owner's design (C6 detail, spec not leaf). Player page: `Totem of the Beginning.md`. The ground-reverting itself lives in Reworked Mobs: `specs/endermen/ripple-and-pulse.md`, "The pulse" and "Cairn gifts, the ripple and the nexus".

- **Item:** `bubbas_totems_artifacts:totem_of_the_beginning`, `stacksTo(1)`, `Rarity.RARE` (aqua name, a step above the other totems: it is a once-ever cairn gift), in the creative tab after Seeking. Never used up. Tooltip: "Use: the ground nearby slowly remembers how it began".
- **Use:** the ground within 8 blocks ripples back toward how it generated over about 3 seconds (7 ticks a block), then a 60-second item cooldown sweep.
  - The pulse is a cylinder, as far up and down as out, from the player's feet.
  - Without Reworked Mobs, or outside the overworld, it does nothing (PASS) and sets no cooldown, with no message. The client shows the use animation only in the overworld with Reworked Mobs installed.
  - Item use sound: `SCULK_CATALYST_BLOOM` at pitch 0.5.
- **Odds per pulse:** each eligible block goes back with a 12 % chance; a mined-out ore spot gets its ore back far more rarely (1.2 %), and only into empty space. A spot can be reverted again on the very next use: there is no hidden "recently reverted" window (B19 noHiddenCooldowns).
- **Anti-ore-farming** rests on the low ore chance (a tenth of terrain's), ore only ever into air, and the visible 60 s cooldown.
- **Never touched:** builds, unbreakable blocks, spawn-protected ground.
- **Effect:** each changed block gives a dark soul puff with purple portal motes and a low, soft sculk sound (at most about 3 sounds a second).
- **Why these numbers (builder):** at 12 % a fully dug patch is about 70 % back after 10 pulses (10 minutes), so healing a crater is a session's background chore, not instant, while one pulse visibly changes something. Ore at 1.2 % means about 80 pulses (80 minutes of standing and clicking) per ore spot on average; mining normally is far faster, so no ore farm. 60 s cooldown and radius 8 as the owner suggested.

## In a beacon or as a statue

- Both revert blocks directly with the same area pulse as the hand version: same chances, same puff and throttled sound, builds untouched. There is no player, so there is no spawn-protection check.
- **Rhythm** (`BeginningAreas`): once every 60 s on the world clock, the held totem's own rhythm (`BEGINNING_AREA_PULSE_TICKS` 1200, owner 2026-11-30: so an unattended beacon or statue brings an ore spot back no faster than standing there with the totem, about every 80 minutes; a source is due when `gameTime % 1200` falls in its call interval, so each pulses exactly once per 60 s, all in step), spreading 2 ticks per block (`BEGINNING_AREA_TICKS_PER_BLOCK`).
- **Beacon:** the pulse covers the beacon's whole area (radius half the area's larger horizontal size, a cylinder as far up and down), centred on the beacon. Beacon text: "Every 60 s the ground here slowly remembers how it began". Accepted only when Reworked Mobs is installed *(builder's choice: without it the totem would do nothing, so the beacon refuses it)*.
- **Statue:** `StatueEffects.pulses` includes BEGINNING; radius `STATUE_RADIUS` (5).
- Beginning beacons don't draw caretaker endermen; cairns keep their own nexus (Reworked Mobs' `Endermen.drawIn` stays in the API, unused by Totems).

## What the ripple changes (builder's choices, owner may change)

1. **Build protection is per column, radius 2, the whole cylinder's height.** Safe rather than thorough: a torch at the bottom of a mine keeps the crater above it too, and a mine with rails or torches is only partly filled (pockets round each torch).
2. **Cobblestone, mossy cobblestone, cobbled deepslate, smooth stone and dirt paths count as built** (terrain generation never makes them on its own), so cobblestone houses are safe. Dirt and plain stone builds are *not* recognised: a pure dirt hut standing on the ground can be taken away like a dirt pillar.
3. **Geodes' insides are left alone** (their shell protects the column), and so are lava pools.
4. **Water and lava are never filled over or put back;** a crater that flooded stays a pond.
5. **A strip mine the player stands in fills round them but not where they stand,** so they can end up in a 1x2 pocket of stone. No block goes where a mob or player is.
6. **The top-layer swap only happens away from water** (like the endermen), so natural sand and gravel by rivers and lakes stay.
7. Each column is done in one go, filling bottom up, so sand and gravel always land on a floor.

## Getting one

Found only as a once-ever offering at some complete cairns (Reworked Mobs; `specs/endermen/README.md`), and in relic vault chests (weight 1) and grand relic vault pedestals. Never crafted. There is no reward for completing a cairn (owner).

## Numbers

| | Value | Where |
|---|---|---|
| Pulse radius | 8 blocks, a cylinder as far up and down | `TotemsTuning.BEGINNING_PULSE_RADIUS` |
| Pulse speed | 7 ticks per block (about 3 s to the edge) | `BEGINNING_PULSE_TICKS_PER_BLOCK` |
| Cooldown | 1200 ticks (60 s) | `BEGINNING_PULSE_COOLDOWN_TICKS` |
| Chance per block | 0.12 | `BEGINNING_PULSE_CHANCE` |
| Chance per ore spot | 0.012 | `BEGINNING_PULSE_ORE_CHANCE` |
| Beacon/statue rhythm | every 1200 ticks (60 s), 2 ticks per block | `BEGINNING_AREA_PULSE_TICKS`, `BEGINNING_AREA_TICKS_PER_BLOCK` |
| Build protection | a column is skipped if it or any column within 2 holds a built/placed block | `EndermanTuning.RIPPLE_PROTECT_RADIUS` |
| Waiting for generated terrain | a chunk not worked out yet when the ring reaches it waits up to 30 s | `EndermanTuning.RIPPLE_PENDING_TICKS` |
| Big areas | the pulse works 48 chunks at a time and about 64,000 blocks a tick; a paired beacon's biggest area (radius 170) takes about 50 s, inside the 60 s rhythm, covering all of it; a pulse isn't restarted at a beacon while its last one runs | `EndermanTuning.RIPPLE_WAVE_CHUNKS`, `RIPPLE_BLOCKS_PER_TICK` |
| Cairns that leave an offering | 0.30, picked from each site's seed (owner) | `EndermanTuning.OFFERING_SHARE` |
| Offering timing | checked every 5 s while a player is within 96; 1 in 12 per check (about a minute) once complete with one of its endermen within 16 of the centre | `OFFERING_CHECK_TICKS`, `OFFERING_ONE_IN`, `OFFERING_WITNESS_RANGE` |
| Offering spot | 2 blocks outside the cairn's footprint, side picked by the seed; appears with an enderman's teleport sound and portal particles (no enderman walks over to set it down) | `OFFERING_GAP` |

`TotemsTuning.BEGINNING_RADIUS` (24) and `BEGINNING_TICKS_PER_BLOCK` (2) are no longer used by any code; remove them.

## Code

- `compat/SleeperHook` has `restoreAround` and `setUpEndermen(offering, kin)`; `ReworkedMobsSleepers` calls the Reworked Mobs api methods and ignores a `LinkageError` from an older Reworked Mobs. `BubbasTotemsArtifacts.onInitialize` calls `setUpEndermen` once.
- Reworked Mobs' `pulseAround` does the reverting (`specs/endermen/ripple-and-pulse.md`, "The pulse").
- Textures: `tools/totems-textures.py`; rows in `docs/art-todo.md`.
