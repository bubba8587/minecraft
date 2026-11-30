<!-- dte:C4,B9,B15,B17,B18,B19 -->
# Infused Gems: gems in Reworked Beacons (owner, 2026-11-16)

Part of the [Bubba's Infused Gems spec](README.md).

With Bubba's Reworked Beacons installed (`specs/reworked-beacons.md`), a finished Gem goes in a beacon's item slot and stays there (removable). Without it, nothing here loads and the mod works as before.

- **Who and what (owner):** every living thing in the beacon's area gets the gem's effects as if worn: main effect, bonus and drawback; players and mobs, the builder included. No protection from a harmful gem but one's own gems (B18 equalTreatment).
- **Pyramid caps Base Power (owner):** 1 layer I, 2 up to III, 3 up to V, 4 VI. The beacon screen shows the gem's tooltip lines plus the beacon's "Only outputting Base Power N".
- **Strength:** `BEACON_SHARE = 0.5` in the model (exported `beacon_share`). Builder's proposal, **approved by the owner for now; revisit after playtesting.**
  - Each effect gets `BEACON_SHARE x the effect's worn cap x the gem's quality`: half of what a full netherite set of 12 copies of that gem gives (armor totals are linear in quality).
  - The bonus works the same way; the drawback counts as one worn drawback (`drawbackSum([size])`).
  - The pyramid cap rescales quality by `factor(capped Base Power) / factor(gem's Base Power)`.
  - A perfect gem in a full beacon lands at about a vanilla beacon's level I to II, below a perfect armor set.
  - Examples (perfect gem, 4 layers): Speed +37.5 %, Strength +3 damage, Resistance -20 % damage, Regeneration 0.4 HP/s, Haste +50 % mining and +25 % attack speed, Breeze and Ender 50 % chance, Saturation up to 13 food; harmful Poison 0.75 HP/s (never below 1 HP), Slowness 27 %.
- **Stronger applies:** beacon totals join the receiver's worn totals per effect with `max` (`GemTotals.stronger`), against armor and other beacons; potions compare as for worn gems (`GemValues`). Never added.
- **Timing:** effects last the beacon's effect time (vanilla's 9 + 2 x layers seconds), so they fade soon after leaving the area.
- **Standalone payments off (owner):** `GemBeaconPayload.replacesStandalonePayments()` is true, so with gems installed the beacon's gem-base payments (amethyst shard = Speed, ...) are switched off. Only finished gems and other mods' beacon items (the Totem of Warding) fit the slot.
- **Code:**
  - `compat/GemBeaconPayload` is the only class touching the beacons API, registered under the `bubbas_reworked_beacons:payload` entrypoint; `suggests` (not `depends`) in `fabric.mod.json`.
  - Build: `compileOnly` / `gametestCompileOnly project(':bubbas_reworked_beacons')`; `-PwithBeacons` puts the beacons jar on the game test classpath.
  - Each pulse calls `GemBeacons.receive` on every entity in `context.livingEntities()`. A receipt (beacon pos, gem, capped Base Power, end time = now + `effectDurationTicks`) is kept in the attachment `bubbas_infused_gems:beacon_gems` (not saved; synced to the player itself for its client-side effects). The worn tick drops receipts that ran out.
  - Worn totals are recomputed only when a receipt is new or changed, so the Absorption equip-fill rule isn't re-triggered each pulse. The client recomputes its own totals when the attachment changes or a receipt runs out.
- Verified both ways: core suite without the beacons jar, full suite with it (`-PwithBeacons -PmilestoneTests`).
- Not done: a client screenshot of the beacon screen holding a gem.
