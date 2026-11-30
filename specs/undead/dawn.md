<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: back to sleep at dawn

Part of the [Reworked Mobs: undead spec](README.md).

- Woken skeletons, zombies, husks and strays that were awake during the night and are still about at sunrise, with nothing to fight, go back to sleep. They walk to the nearest place out of the sun within **16 blocks** (4 up or down) and become a sleeper block again, keeping everything they carry (gear, picked-up loot, name).
- **Owner's rule: an undead can always sleep by sitting down in a pocket where it's safe to stand.** A place is any spot on a solid floor with a roof over it (something that blocks light: glass and barriers don't count) that is dim (block light 7 or less: a candle-lit crypt is fine, a torch-lit room isn't):
  - room to stand: it **sits** down there;
  - a one-high niche (a crypt wall niche): it **lies** down, from beside it (it has no room to step in first);
  - an **open grave** (a pit walled on three sides), roof or not: it lies down.
- Crypts refill themselves, and a cleared graveyard quietly fills up again if survivors are left.
- Only undead that saw the night: those woken by day (underground, say) don't go straight back to sleep. The resting dead are not involved.
- A soft sound (the sleeper's place sound) plays as it settles.

| What | Value | Where |
|---|---|---|
| Search range | 16 blocks across, 4 up/down | `UndeadTuning.SLEEP_SEARCH_RANGE`, `SLEEP_VERTICAL_RANGE` |
| Searches again every | 3 s (+ up to 1 s) | `UndeadTuning.SLEEP_RESEARCH_TICKS` |
| Dim enough | block light <= 7 | `UndeadTuning.SLEEP_MAX_LIGHT` |
| Walk speed there | 1.2x | `BackToSleep` |

Code:
- `undead/sleeper/BackToSleep` is a vanilla `MoveToBlockGoal` (vanilla subsystems over hand-rolled scans): the nearest-first search, throttling and walking are vanilla's.
  - `isValidTarget` = the floor under a valid place (`BackToSleep.pose`); it lies down when within 1.6 blocks (`acceptedDistance`).
  - Registered at priority 1 in `WokenZombie` and `WokenSkeleton` (so husks and strays too).
  - Runs only by day (`isBrightOutside`, overworld-like dimensions), with no target, not riding or leashed.
- "Saw the night" is the entity tag `bubbas_reworked_mobs.saw_night`, added in `customServerAiStep` while it's dark (`BackToSleep.noteNight`), so it survives a reload.
- Lying down: `BackToSleep.lieDown` places the variant's sleeper block (pose from the place, facing the open side for a niche, waterlogged in water), copies every equipment slot and the custom name into the block entity, then discards the mob.

Tests (milestone, `DawnGameTest`):
- `survivorsGoBackToSleepAtDawn`: at noon a woken zombie that saw the night lies down in a stone niche, as a sleeper with its helmet and shovel.
- `onlyThoseWhoSawTheNight`: one woken by day stays up.
- `sitsDownUnderAnyCover`: under a plain stone canopy with standing room it sits down.
- No screenshots (no new visuals: the sleeper poses are the existing ones).
