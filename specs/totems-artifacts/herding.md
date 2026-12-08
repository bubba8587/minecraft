<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of Herding (`herding/Herding`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

- **Held:** livestock follow the holder as if they held their food. Every animal counts except tamed pets (builder's choice; bees and axolotls included). Hooks vanilla's temptation: `TemptGoalMixin.shouldFollow` (goal mobs) and `TemptingSensorMixin.playerHoldingTemptation` (brain mobs such as goats).
- **In a beacon or as a statue: a pasture without fences.** Livestock in the area won't walk out of it (`TotemAreas.Kind.HERDING`; `Herding.keepsIn` uses the wards' node-evaluator mixins: nodes outside are BLOCKED for livestock inside).
  - Overlapping pastures: an animal belongs to one, the pasture holding it whose centre is nearest (ties: the lower box corners, then the upper), so the fence line is the same every restart (`Herding.pastureOf`; milestone `herdingOverlapGoesToNearerPasture`).
  - A lead still pulls them out, and so does a player holding the totem within 10 blocks (`HERD_LEAD_OUT_RANGE`; `getNearestPlayer` with `EntitySelector.NO_SPECTATORS`).
  - Beacon text: "Keeps animals inside the area".
- **Art:** a spruce ram-headed idol with a gold bell (item and statue are builder art).
- Doesn't overlap a gem effect.
