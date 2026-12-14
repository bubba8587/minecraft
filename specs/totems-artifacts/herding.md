<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Herding (`herding/Herding`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

- **Held:** livestock follow the holder as if they held their food. Every animal counts except tamed pets (builder's choice; bees and axolotls included). Hooks vanilla's temptation: `TemptGoalMixin.shouldFollow` (goal mobs) and `TemptingSensorMixin.playerHoldingTemptation` (brain mobs such as goats).
- **In a beacon or as a statue: a pasture without fences.** Livestock in the area won't walk out of it (`TotemAreas.Kind.HERDING`; `Herding.keepsIn` uses the wards' node-evaluator mixins: nodes outside are BLOCKED for livestock inside).
  - Overlapping pastures: an animal belongs to one, the pasture holding it whose centre is nearest (ties: the lower box corners, then the upper), so the fence line is the same every restart (`Herding.pastureOf`; milestone `herdingOverlapGoesToNearerPasture`).
  - A lead still pulls them out, and so does a player holding the totem within 10 blocks (`HERD_LEAD_OUT_RANGE`; `getNearestPlayer` with `EntitySelector.NO_SPECTATORS`).
  - Beacon text: "Keeps animals inside the area".
- **Statue pasture:** 12 across, 6 up or down (25x13x25), the one statue with its own radius (see [statues](statues.md#statues-give-their-totems-effect)). Next to vanilla: a 1-layer beacon reaches 20 (41x41); the other statues 5 (11x11).
- **Whistle (owner, 2026-12-14, after The Witcher 3's horse whistle):** `herding/HerdingWhistle`, numbers in `TotemsTuning` ("Herding whistle", "Whistled mount"). See [Whistle](#whistle) below.
- **Art:** a spruce ram-headed idol with a gold bell (item and statue are builder art).
- Doesn't overlap a gem effect.

## Whistle

- **Binding:** using the totem on a mount (`UseEntityCallback`, before the mount's own interaction, so it doesn't ride or open its inventory) binds that one mount to that totem (`ModComponents.BOUND_MOUNT`: its UUID and name; no tooltip, owner 2026-12-14: no totem tooltips). Binding plays one flute note and happy-villager sparkles over the mount. Bindable: a grown saddleable mount the player owns (`Saddleable` and `OwnableEntity`: horses, donkeys, mules, llamas, camels, nautiluses), or any grown harnessed happy ghast (vanilla gives them no owner, so the binding is what makes it yours). Anything else passes to vanilla. Binding again replaces it; a statue made from the totem drops an unbound one.
- **Use** (right-click, not on a mount; sneak-on-block still places the statue): three flute notes over 8 ticks (`WHISTLE_NOTES`, `WHISTLE_NOTE_TICKS`; volume 3, heard 48 blocks). At tick 14 (`WHISTLE_ARRIVE_TICK`) the bound mount answers if it is loaded, in this dimension, within 128 across and 64 up or down (`WHISTLE_RANGE`, `WHISTLE_RANGE_Y`), and free (not leashed, ridden, carried, told to sit).
  - Within 24 blocks (`WHISTLE_WALK_RANGE`) it walks over. Farther, it first jumps to a spot behind the player (`spotBehind`: distances 10, 8, 12, 6, 4, straight back then 25, 50, 75 degrees to either side, then 0, +-1, +-2, +-3 in height; a spot passes vanilla's pet-teleport test, `TamableAnimal.canTeleportTo`: WALKABLE, not on leaves, no collision; a swimmer needs water, a flier open air) and walks from there.
  - **Cooldown:** 80 ticks (4 s) when it answered (`WHISTLE_COOLDOWN_TICKS`); 20 when nothing could (`WHISTLE_MISS_COOLDOWN_TICKS`: none bound, out of range or not free, no water near for a nautilus, no room behind): one low flute note (`WHISTLE_FAIL_NOTE`) and a puff of smoke in front of the player, as vanilla's failed taming; no text (owner: fewer messages). Vanilla: a goat horn 7 s, an ender pearl 1 s.
- **Nautiluses** (swimmers: `WaterBoundPathNavigation`) come only through water. With the player in water they swim to the player. With the player on land they swim to the nearest water block near them that they fit in (`waterNear`: vanilla's `BlockPos.withinManhattan`, nearest first, 10 blocks Manhattan and 4 up or down, `WHISTLE_SHORE_RANGE`, `WHISTLE_SHORE_RANGE_Y`), re-picked every 20 ticks as the player moves, and arrive within 2 blocks of it (`WHISTLE_SHORE_ARRIVE`). No water that near: the failed whistle (low note, smoke, the short cooldown), and a nautilus already coming goes IDLE. A far one jumps to water behind the player, else to that nearest water.
- **Pastures** don't hold a mount that is answering (`Herding.keepsIn`).

### The whistled mount's mind (`herding/WhistleMind`)

Phases `whistled mount`: IDLE (open-ended: vanilla moves it), HEED (10-tick beat, `WHISTLE_HEED_TICKS`: stops, looks at the player, plays its ambient sound), then COME (limit 300 ticks, `WHISTLE_COME_TICKS`, falling back to IDLE). Leaving COME, however it ends, stops its navigation and clears a brain mount's walk target, look target and can't-reach memory: vanilla is back in charge.

- **Overriding wander, then restoring it:** a goal mount (horses, donkeys, mules, llamas) gets a hold goal at priority 0 (`WHISTLE_GOAL_PRIORITY`; above its float, panic, caravan, tempt, stroll and look goals, below a ward's -1) holding MOVE and LOOK while the mind isn't IDLE; the mind steers its navigation through `Travel`. A brain mount (camels, nautiluses, happy ghasts) gets the player as its `WALK_TARGET` (its stroll needs that memory empty, so it waits) and `LOOK_TARGET`; a sitting camel stands. The goal stays registered and idle afterwards; nothing is removed or replaced.
- **Coming:** paths to the player with `Travel` (3 tries, a 10-tick pause), re-pathing every 20 ticks to follow a moving player, at 1.6 farther than 8 blocks and 1.0 within (`WHISTLE_RUN_SPEED`, `WHISTLE_TROT_SPEED`; a horse strolls at 0.7, is tempted at 1.25); brain mounts at twice that (`WHISTLE_BRAIN_SPEED_SCALE`; a camel strolls at 2.0). Arrives within 2.5 blocks plus half its width (`WHISTLE_ARRIVE`) and goes IDLE.
- **Can't get there** (`Travel` gives up, or a brain mount can't reach its walk target for 40 ticks): once per whistle it jumps behind the player and tries again; after that it goes IDLE.
- **Re-checks every tick in HEED and COME:** (a nautilus also, every 20 ticks, water near a player on land) player present, alive, in this level, not a spectator, within 1.5x the whistle range; the mount not hurt, leashed, ridden, carried or told to sit.

| State | Walks away 40 blocks | Stands still | Sneaks / out of sight | Hides behind a wall | Hits it / shoots it | Dies or logs out | Creative / spectator | Leashes, rides or boats it | Walls off the path | Second player | Day/night | Whistles again |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| HEED | comes after the beat | comes | comes (it heard) | comes | IDLE, vanilla panic | IDLE | creative: comes; spectator: IDLE | IDLE | comes, then as COME | ignored | no change | keeps heeding |
| COME | follows (re-paths every 20 ticks) until 300 ticks, then IDLE; a nautilus follows along the water, IDLE once no water is near them | arrives, IDLE | follows | paths round; if it can't, one jump behind, then IDLE | IDLE, vanilla panic | IDLE | creative: keeps coming; spectator: IDLE | IDLE (riding it is arriving) | one jump behind, then IDLE | ignored | no change | keeps coming |
| IDLE | vanilla | vanilla | vanilla | vanilla | vanilla | vanilla | vanilla | vanilla | vanilla | vanilla | vanilla | HEED |

Tests (`NewTotemsGameTest`): `herdingWhistleCallsItsBoundMount` (core: only the bound horse walks to the player and goes IDLE; another owned donkey stays), `herdingWhistleBindsOnlyYourMounts`, `herdingWhistleFarMountLandsBehind`, `herdingWhistleHitMountStopsComing`, `herdingWhistleCamelWalksIn` (a brain mount), `herdingWhistleNautilusMeetsAtTheShore` (a player on land: it swims to the pool's near edge and stays in the water; 12 blocks from water there is nowhere to meet). In a 17-block test both the horse and the camel arrive at tick 91 after the whistle (10-tick heed, about 4 s walking).

### Not vanilla, and why

- The landing-spot search behind the player: vanilla's pet teleport picks a random spot within 3 blocks of the owner; the whistle wants it behind the camera and farther out, so it tries spots in a fixed order and uses vanilla's own spot test for each.
- The whistle tune's note timing is a small per-level tick list; vanilla has no scheduled-sound system.

