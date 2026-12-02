<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: drowned sleepers in shipwrecks

Part of the [Reworked Mobs: undead spec](README.md).

Owner's design: the ship's drowned crew, lying or sitting **inside** shipwreck interiors (cabins and hold), waking like other sleepers. They must be inside the boat, not outside on the sand (owner).

- **Drowned sleeper** (creative: "Sleeping Drowned"). Underwater sleepers are already waterlogged (`SleeperBlock.WATERLOGGED`).
- **Placement:** each empty or flooded spot on a wooden floor with wood overhead within 4 blocks has a 12 % chance of a sleeper. Full wrecks get a crew of several (a full ship in the test world had 7); broken fragments with little room inside mostly have none.
- **Gear:** 15 % a trident, 15 % a fishing rod, 10 % a nautilus shell in the off hand, 25 % a leather cap.
- **Woken drowned are vanilla** (owner): a drowned sleeper wakes as a plain vanilla `minecraft:drowned`, flagged vanilla like spawner drowned (`DrownedAccess.brm$makeVanilla`, saved under `VANILLA_KEY`), so none of the drowned rework applies. Gear, name and its target are kept (`WokenDrowned` hands over the target the waking rule set, which is only ever a survival or adventure player who woke it: `hearing-and-waking.md` "No wake-up violence"); after that it targets by vanilla rules only (owner: one waking above water by day may stay confused). Objective, not yet a test: a drowned sleeper woken by a survival player has that player as its target once it has become a vanilla drowned.

| What | Value | Where |
|---|---|---|
| Chance per spot between decks | 12 % | `UndeadTuning.SHIPWRECK_CREW_CHANCE` |
| Sitting (if there's room above) | 30 % | `ShipwreckCrew.place` |
| Trident / rod / shell / cap | 15 % / 15 % / 10 % / 25 % | `ShipwreckCrew.place` |

Code:
- `UndeadVariant.DROWNED`: block, item, and woken entity type `woken_drowned` (`WokenDrowned extends Drowned`). Tags `#woken_undead`, `#grabs_loot`, `#zombies`, `#burn_in_daylight`; particle texture prismarine; vanilla `DrownedRenderer`.
- `WokenDrowned` is a one-tick shim: on its first server tick it converts itself (`Mob.convertTo`, keeping equipment) into a vanilla drowned. Old saves holding a woken drowned convert the same way when they load.
- `mixin/ShipwreckCrewMixin` runs at every RETURN of `ShipwreckPieces.ShipwreckPiece.postProcess` (it has two exits; TAIL alone missed every chunk after a wreck's first) and calls `undead/ShipwreckCrew.place` over the piece box clipped to the chunk.
- Spots: `ShipwreckCrew.inHull` = air or water, sturdy wooden floor, wood within 4 above. It checks one column only, so every chunk sees the same answer (a sideways check across chunk edges would read unbuilt neighbours).
- Per-spot roll from vanilla's positional random (`XoroshiroRandomSource(seed).forkPositional().at(pos)`, seed = world seed ^ piece centre).

Tests:
- Milestone `ShipwreckCrewGameTest`: `shipwrecksHaveADrownedCrew` (a vanilla full shipwreck piece built as worldgen builds it has drowned sleepers), `drownedSleeperWakesAsADrowned`.
- Client part `shipwrecks` (`ShipwreckClientGameTest`): checks the nearest natural shipwrecks of seed 20261116 and fails if any crew sleeper isn't between decks (one full wreck had 7, all inside; fragments 0). Screenshots: `drowned-compare` / `-close` (drowned sleepers sitting and lying beside a vanilla drowned, same look), `shipwreck-sleeper-0..2` (crew below deck). The variants part's `variants-sleepers` shows the stray sleepers with their clothes.
