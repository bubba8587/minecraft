<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: shared mechanics and where totems are found

Part of the [Bubba's Totems & Artifacts spec](README.md).

- **Items:** every totem is `stacksTo(1)`, found only (no recipes), in the mod's creative tab "Bubba's Totems & Artifacts". Rarity `UNCOMMON`, except the Beginning and the End (`RARE`). No new blocks except the statue (B15).
- **Held** = main or off hand of any living thing, players and mobs alike (B18; `totems/Held`). Keeping and Seeking also work anywhere in the inventory (Seeking: players only).
- **Numbers** live in `totems/TotemsTuning` (Warding: `warding/WardingTuning`; relics: `relic/RelicTuning`). All are starting values for the owner to tune.
- **Areas:** beacon and statue areas live in `totems/TotemAreas` (one `Kind` per totem; each area lapses unless refreshed, like `Wards`). `TotemAreas` doesn't depend on Reworked Beacons.
- **Beacon payloads** (Reworked Beacons): one class per totem under the entrypoint `bubbas_reworked_beacons:payload` in `fabric.mod.json`: `compat/WardingBeaconPayload`, `GatheringBeaconPayload`, `FortificationBeaconPayload`, `GrowthBeaconPayload`, `BeginningBeaconPayload`, `HerdingBeaconPayload`, `ClearSkiesBeaconPayload`, `NorthWindBeaconPayload`. Each accepts only its own totem; power 1, 1 layer needed. Each pulse refreshes the area for `AREA_LIFETIME_TICKS` (100), so it lapses about 5 s after the beacon stops. Only these classes touch the beacons API. Keeping, Seeking and the End have no payload.
- **Sneak-use on a block always places the totem's statue** (see [Totem statue](statues.md)).

## How totems are found (`totems/TotemsLoot`)

One extra pool per table and totem, added on top of the normal loot, through `LootTableEvents.MODIFY`. Tables a datapack replaced through Fabric are skipped. Chests only (plus Keeping's evoker drop): archaeology tables give a single item, so a second pool would break brushing. Every totem's tables, Warding's included, are in `TotemsLoot.all()`. Reworked Mobs tables are keyed by id, so there is no dependency.

| Totem | Chance per chest |
|---|---|
| Warding | woodland mansion 20 %, ancient city 12 %, trial chambers vault 3 %, ominous vault 6 %, Reworked Mobs noble crypt 12 % *(chest rates: agent's choice)*. Not from evokers (owner). With Reworked Mobs, crypt warding statues (noble 85 % per wing, family 65 %, pauper 35 %; `GraveTuning.CRYPT_STATUE_*`) are its biggest source (see [Totem statue](statues.md)) |
| Keeping | ancient city 6 %, end city treasure 8 %, stronghold library 10 %, woodland mansion 8 %, trial vaults; evoker 25 % (`EVOKER_KEEPING`, owner) beside vanilla's guaranteed Totem of Undying, so it is renewable through raids |
| Gathering | abandoned mineshaft 4 % (owner), simple dungeon 8 %, pillager outpost 12 %, trial vaults |
| Fortification | desert pyramid 15 % (the TNT trap), bastion "other" 8 %, stronghold crossing 8 %, trial vaults |
| Growth | jungle temple 20 %, shipwreck supply 6 %, igloo 15 %, trial vaults |
| Seeking | shipwreck map 12 %, buried treasure 10 %, big underwater ruin 8 %, village cartographer 10 %, trial vaults |
| Herding | village shepherd 12 %, butcher 8 %, tannery 8 %, trial vaults |
| Clear Skies | igloo 12 %, desert village house 6 %, shipwreck supply 5 %, trial vaults |
| North Wind | trial chamber vaults 12 % normal, 24 % ominous (owner: trial chambers are its source, and players will want several for beacon and statue flight routes); also relic vault chests and pedestals |
| The End | end city treasure 5 % |
| The Beginning | relic vault chests (weight 1) and grand relic vault pedestals, and a once-ever cairn offering (see [Totem of the Beginning](beginning.md)) |
| Grave Talisman | Reworked Mobs family vault 15 %, noble crypt 25 % (`TALISMAN_LOOT`) |

"Trial vaults" is `TotemsTuning.TRIAL_CHANCE` 0.7 % per normal trial chamber vault opening and `TRIAL_CHANCE_OMINOUS` 1.4 % per ominous one (owner, 2026-11-26: North Wind is the trial chamber totem, the rest are rare extras there; a vault opening gives any totem about 20 %, ominous 40 %, and about 60 % of those are North Wind), for each of those seven totems; vaults roll per player, like all trial vault loot. Warding and North Wind keep their own vault odds; the Beginning and the End are not in trial chambers.

Relic vault chests and pedestals also hold totems (see [Relic maps and relic vaults](relics.md)). Loot placement and chances are the agent's proposal, for the owner to review.
