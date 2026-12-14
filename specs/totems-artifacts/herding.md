<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Herding (`herding/Herding`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

- **Held:** livestock follow the holder as if they held their food. Every animal counts except tamed pets (builder's choice; bees and axolotls included). Hooks vanilla's temptation: `TemptGoalMixin.shouldFollow` (goal mobs) and `TemptingSensorMixin.playerHoldingTemptation` (brain mobs such as goats).
- **In a beacon or as a statue: a pasture without fences.** Livestock in the area won't walk out of it (`TotemAreas.Kind.HERDING`; `Herding.keepsIn` uses the wards' node-evaluator mixins: nodes outside are BLOCKED for livestock inside).
  - Overlapping pastures: an animal belongs to one, the pasture holding it whose centre is nearest (ties: the lower box corners, then the upper), so the fence line is the same every restart (`Herding.pastureOf`; milestone `herdingOverlapGoesToNearerPasture`).
  - A lead still pulls them out, and so does a player holding the totem within 10 blocks (`HERD_LEAD_OUT_RANGE`; `getNearestPlayer` with `EntitySelector.NO_SPECTATORS`).
  - Beacon text: "Keeps animals inside the area".
- **Statue pasture:** 12 across, 6 up or down (25x13x25), the one statue with its own radius (see [statues](statues.md#statues-give-their-totems-effect)). Next to vanilla: a 1-layer beacon reaches 20 (41x41); the other statues 5 (11x11).
- **Whistle (used, owner 2026-12-14, after The Witcher 3's horse whistle):** `herding/HerdingWhistle`, numbers in `TotemsTuning` ("Herding whistle").
  - Right-click (not sneaking; sneak-on-block still places the statue) plays three flute notes over 8 ticks (`WHISTLE_NOTES`, `WHISTLE_NOTE_TICKS`; volume 3, heard 48 blocks), and at tick 14 (`WHISTLE_ARRIVE_TICK`) the player's mounts land behind them with a poof and their ambient sound.
  - **Mounts:** `Saddleable` and `OwnableEntity`, owner is the player (horses, donkeys, mules, llamas, camels, nautiluses, tamed skeleton/zombie horses with an owner); grown, alive, not leashed, ridden, riding, or ordered to sit. Within 128 across, 64 up or down (`WHISTLE_RANGE`, `WHISTLE_RANGE_Y`; only loaded entities, `getEntitiesOfClass`), nearest 6 (`WHISTLE_MAX_MOUNTS`). Re-found at arrival, so a mount ridden off meanwhile stays.
  - **Landing spot** (`spotBehind`): behind the player's facing, distances 5, 4, 6, 3, 7, 8, straight back first then swinging out 25, 50, 75 degrees to either side, then 0, +-1, +-2, +-3 in height. A spot passes vanilla's pet-teleport test (`TamableAnimal.canTeleportTo`: WALKABLE path type, not on leaves, no collision), or for a swimmer (`WaterBoundPathNavigation`) water; mounts keep 2 blocks (or their width + 0.5) apart. A mount with no spot stays; if none came, "No room behind you for your mounts". The mount faces the player and doesn't walk to them (no new mob state).
  - **Cooldown:** 600 ticks (30 s) when mounts are coming (`WHISTLE_COOLDOWN_TICKS`); 40 when none are in range, with "None of your mounts are close enough to hear" (`WHISTLE_MISS_COOLDOWN_TICKS`). Vanilla: a goat horn 7 s, an ender pearl 1 s; pets teleport to an owner only past 12 blocks.
  - Test: `herdingWhistleBringsOwnMounts` (core): an owned horse and donkey land behind a player facing east, apart; a wild horse stays.
- **Art:** a spruce ram-headed idol with a gold bell (item and statue are builder art).
- Doesn't overlap a gem effect.
