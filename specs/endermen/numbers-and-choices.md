<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: numbers and builder's choices

Part of the [Reworked Mobs: endermen spec](README.md).

## Numbers (all in `EndermanTuning`; builder's starting values, owner to playtest)

| | Value |
|---|---|
| Site regions / separation | 24 x 24 chunks (384 blocks) / 4 chunks from edges; about 1 in 6 regions passes the dry-flat test (8 sites within 1500 blocks of spawn on seed 20261116): roughly one cairn per 900 x 900 blocks, about 3x rarer than villages |
| Site ground | above sea level, dry, 8 points 4 out within 2 blocks |
| Main trunk height (chorus) | 8-14 |
| TNT offering | 16 % of cairns (34 % desert/badlands) |
| Job search | every 20-30 ticks; all columns within 5, + 16 random within 12 (pickups) / 16 within 16 (holes) |
| Pickup band | real top (max 8 above original ground) down to 1 below original ground |
| Hole depth | up to 12 below the original surface |
| Unnatural blocks | 5 % each time found (only those in `caretaker_liftable`) |
| Cairn work radius | 48 |
| Reach / teleport if farther / stuck | 4 / 20 blocks / a failed path try (no path closer, or 2 s without reaching its next path point) |
| Job timeout | 30 s, the spot then skipped 60 s |
| A spot given up | no standing spot within reach, or 3 failed tries 0.5 s apart; skipped 60 s |
| Beat | 0.5 s on starting a job (and after one, before the next) |
| Carrying, nowhere to put it | looks for 10 s, then leaves |
| Spawn check | every 5 s, player within 96 of the site |
| Spawn chance | 4 % + 31 % x growth³; 35 % complete; x (1 + 0.3 per own enderman present) |
| Cap | 2 + 6 x growth²; 8 complete (+1 builder when all present are builders whose blocks can't go in and the next block is unclaimed) |
| Counting radius | 64 blocks around a site |
| Vigil | ring 3 outside the footprint, 60 s at a time, gaze moves every 2-6 s |
| Set-down | 2 to 4 outside the footprint (`SET_DOWN_GAP_MIN`/`MAX`), within 4 of the origin's height, 3 clear of the trade pad, 12 tries per plan |
| Errand | 25 % per idle look round, a random land spot at least 12 off and at most 32 along each axis, only if there is work there |
| Leaving with a block | teleports 16-45 blocks off (at most 32 along each axis), vanishes 3-8 s later |
| Leaves by day | 1 in 400 a tick under open sky (~20 s); name tags keep one |
| Fillers | broken ground within 48 of a site remembered (cap 512); while one waits: chance at least 35 %, up to 4 past the cap |
| Pace (model) | 30 End blocks ~14 nights, 45 ~22, 60 ~30, with a player nearby; 1-2 blocks a night for the first week or so |
| Spawn ring | 12-28 blocks out, within 6 up/down of site ground, no player within 24 |
| Builders among newcomers (unfinished) | 50 % rising to 90 % with growth |
| Anger radius | 24 |
| Glow | within 96 of a player, every 4 ticks, completeness re-checked every 2 s |
| Terrain cache | 96 chunks per level; structure margin 2 |

## Builder's choices (the owner may want to change these)

1. **Stray flowers and other natural features are not moved unless a cairn wants them.** The design says "a stray flower elsewhere gets moved", but with no record of placed blocks every natural flower, pumpkin and mushroom would count as stray (features can't be reproduced), and endermen would strip meadows. So natural non-terrain blocks are only fetched for a nearby unfinished cairn that wants exactly that block (stray flowers do get carried to offering spots). Say if you want more.
2. **The worldgen stub is natural offerings only** (owner: nothing unnatural a player could notice).
3. **No banners** on cairns (owner); stained glass is the only end-city decoration besides stairs and slabs.
4. **The stronghold pointer is one of four directions** (the rod lies flat facing N/E/S/W).
5. **Overworld only.** Nether and End endermen stay vanilla.
6. **The game rule switches the spawning only**, like `watcher_creepers`; the jobs follow `mobGriefing`.
7. **Snowballing is stateless:** "more endermen about" raises the rate, so nothing is saved per site. Killing them slows it; it never stops a nexus (E2).
8. **Holes are only refilled within 12 blocks of the original surface,** and only from the bottom up (so mines, deep pits and caves are left; open pits fill slowly). Water and lava are never put back.
9. Endermen also clear natural blocks out of the cairn's way (grass under the footing, a tree grown into its spot).
10. Unnatural blocks are only touched near or above the original ground with an open face, never in mines, and only the few in `caretaker_liftable`.
11. Breaking a cairn block in creative doesn't anger them (easier for the owner to build and test).
12. Endermen are not saved with a job: after a reload each picks one again (vanilla saves the carried block).
13. **Builders are a slow End-block source** (vanilla drops a carried block on death): killing the builders of an unfinished cairn gives purpur, end stone and end rods before the End. Left as is; say if it should be curbed (e.g. builders' blocks vanish on death).
14. **(builder)** An enderman with nowhere to put its block looks round for 10 s before leaving with it (it used to leave at once with a block nothing needed, and to hold a cairn block with no room to set it down for good).
15. **(builder)** A spot an enderman can't reach (walled off, nowhere to stand within reach) or that someone stands in is given up for 60 s after a few tries; its block goes elsewhere.
16. **(builder)** Errands look round a random land spot at most 32 blocks off along each axis (was up to 40), vanilla's own teleport reach.
17. **(builder)** Trading: hitting the staring enderman calls the trade off; an answer due while something lies on the pad is laid beside it; the rest of a stack answer (two of three pearls) drops beside the pad.

Cairn forms have their own list ([cairns](cairns.md#builders-choices-owner-may-change)).
