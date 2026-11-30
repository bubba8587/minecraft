<!-- dte:C1,B17,B18,B19,D2 -->
# Endermen: cairn gifts, the ripple and the pulse (for Totems & Artifacts)

Part of the [Reworked Mobs: endermen spec](README.md).

Reworked Mobs' half of the Totems of the Beginning and the End (`specs/totems-artifacts/beginning.md`, `specs/totems-artifacts/end.md`). Totems & Artifacts reaches it only through `api/Endermen`; without that mod nothing here is used (no supplier: nothing given, nothing marked).

**API (`api/Endermen`; add, don't change):**
- `boolean restoreAround(ServerLevel, BlockPos centre, int radius, int ticksPerBlock)` → `enderman/Ripples`. False outside the overworld or with a generator the target world can't reproduce. The radius and speed are the caller's.
- `drawIn` / `stopDrawing`: kept for older callers, do nothing.
- `void setKin(Predicate<Player>)` → `enderman/Endermen.anger` skips kin (creative and spectator are skipped anyway).
- `void setCairnGifts(Supplier<ItemStack> offering)` → `enderman/CairnGifts`.
- `pulseAround(...)` and `revertEffect(...)`: see [the pulse](#the-pulse-totem-of-the-beginning) below.

**The ripple (`enderman/Ripples`).** Per column, as the ring passes (each column in one go):
1. top down, terrain-family blocks above the generated surface where the target is air are removed;
2. bottom up, air where the target is a family block is filled with the target (falling blocks only on a solid floor; never into a cell an entity's box touches, items and XP orbs excepted);
3. a family block of the wrong family at or one below the generated surface, not touching a fluid, becomes the target.
- **Protective blocks:** any of these anywhere in the column's height protects that column and every column within 2: anything not `TerrainKinds.isNatural`, any block entity, lava, cobblestone, mossy cobblestone, cobbled deepslate, smooth stone, dirt path, and geode blocks (amethyst block, budding amethyst, amethyst buds and clusters, smooth basalt).
- Structures and wards: the target world has no opinion there, so they're skipped.
- **Cost, any size:** the ripple works chunk by chunk (chunks ordered by their nearest column, columns inside a chunk nearest first), and asks for at most 48 chunks' generated terrain at once (`RIPPLE_WAVE_CHUNKS`, half the 96-chunk cache, so the worker finishes a wave before the cache could drop it and the endermen keep the other half); the next chunk is asked for as one finishes. All ripples in a level share a budget of about 64,000 blocks looked at a tick (`RIPPLE_BLOCKS_PER_TICK`, taken in turn; a started column always finishes). A big ripple's ring falls behind its pace rather than skip ground. A chunk whose terrain still isn't there when the ring reaches it waits up to 600 ticks, then is skipped. One ripple or pulse per centre at a time: a new one at a centre whose last one is still running isn't started.
- **Measured** (`EndermanTotemsGameTest.bigPulseCoversItsAreaWithinBudget`, radius 170, a paired beacon's biggest area, 396 chunks, centre at y 70 so nearly the whole height; the worker held to 50 ms a chunk as in a real world, ticks held to 20 a second): every chunk and all 90,785 columns worked, none skipped; done in about 1,000 ticks (50 s, inside the 60 s beacon rhythm); at most ~65,500 blocks in one tick, 1.2 ms a tick on average. Asking for every chunk at once (as before 2026-11-30) worked **none** of the 396: the cache dropped chunks while they were still being made, each was made 2-3 times, and every chunk timed out; at radius 96 (138 chunks) it finished but read up to 187,000 blocks in one tick.
- `Ripples.progress(level, centre)` reports a running or recently finished ripple's chunks, columns, skips, most blocks and time in a tick.
- Effects: reverse-portal particles on changed blocks (at most 48 a tick) and the block's place sound now and then. Updates with `Block.UPDATE_ALL`.
- `Ripples.dryRun` counts what a ripple would change without changing it (for a debug run).

**Cairn offerings (`enderman/CairnGifts`).**
- Saved level attachment `bubbas_reworked_mobs:cairn_gifts` (`offered`: a list of site origins; a `granted` list in old saves, from the removed completion gift, is ignored).
- Ticked every 100 ticks for sites within 96 of a player (not on the game test server).
- Needs: a supplier, the site picked by its seed (`OFFERING_SHARE`), not yet offered, its centre loaded and not warded, the cairn complete, and one of its own endermen within 16. Then 1 in 12 per check.
- The site is marked before the item is placed, as a Reworked Mobs loot display (`GROUND`, facing the cairn), with portal particles and the enderman teleport sound.
- Spot: 16 angles round the cairn starting at a seed-picked one, `radius() + 2` out, y from origin+3 down to origin-3, air on a floor that holds a display up, not on or above a design block.

**Numbers (in `EndermanTuning`):**
- offering share 0.30 of sites (`OFFERING_SHARE`, owner), checked every 100 ticks (`OFFERING_CHECK_TICKS`), 1 in 12 per check (`OFFERING_ONE_IN`), witness within 16 (`OFFERING_WITNESS_RANGE`), spot 2 outside the footprint (`OFFERING_GAP`);
- a ripple asks for at most 48 chunks' terrain at once (`RIPPLE_WAVE_CHUNKS`), looks at about 64,000 blocks a tick per level (`RIPPLE_BLOCKS_PER_TICK`), and a chunk waits up to 600 ticks for its terrain (`RIPPLE_PENDING_TICKS`), protection radius 2 (`RIPPLE_PROTECT_RADIUS`), at most 48 particles a tick (`RIPPLE_PARTICLES_PER_TICK`).

## The pulse (Totem of the Beginning)

The Totem of the Beginning is a reusable area pulse (`specs/totems-artifacts/beginning.md`). Reworked Mobs' side:
- **API:** `api/Endermen.pulseAround(level, centre, radius, ticksPerBlock, chance, oreChance, player)` and `revertEffect(level, pos)`; `restoreAround` is unchanged. Totems reaches them through `SleeperHook.pulseAround`. An older Totems against a newer Mobs (the old signature had a `recentTicks` parameter) hits the `LinkageError` fallback and does nothing.
- **Pulse rules** (`Ripples.pulse` / `Odds`): the same ripple and build protection as the full ripple, plus per change:
  - skip unbreakable blocks (destroy speed < 0);
  - skip where `level.mayInteract(player, pos)` fails (spawn protection);
  - then roll the chance (the ore chance when the generated block is in `c:ores`).
  - Ore targets are allowed only in pulses and only into air (never replacing a placed block).
  - Pile removal goes top down and stops at the first failed roll in a column, so piles shrink from the top; fills roll per block independently.
  - No memory of recent reverts (a hidden cooldown would break B19), so a block can revert again on the next pulse.
- **Revert effect:** `REVERSE_PORTAL` x6 + `SCULK_SOUL` x1 per changed block; `SCULK_CATALYST_BLOOM` at volume 0.35, pitch 0.5-0.6, at most once per `EndermanTuning.REVERT_SOUND_GAP_TICKS` (7) per level.
- **Beginning beacons and statues** don't work through endermen: Totems' `beginning/BeginningAreas` calls `pulseAround` directly every 60 s, with no player (no protection check).
