<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Totem of the North Wind (`northwind/TotemOfNorthWindItem`, `northwind/NorthWind`, `compat/NorthWindBeaconPayload`)

Part of the [Bubba's Totems & Artifacts spec](README.md).

Owner's design; *(builder's choice)* marks what the owner didn't pick.

- **Item:** `bubbas_totems_artifacts:totem_of_north_wind`, one per stack, uncommon, found only. Look: a pale packed-ice idol with an icicle crown, blowing a gust from puffed cheeks, a snowflake on the chest. Tooltip: "Use while gliding: a gust of wind".
- **Used while gliding** (anything that makes the player fall-fly: Elytra, or Bubba's Extra Recipes' Glider): a firework rocket boost, then a 5 s item cooldown sweep (owner set the cooldown). Not used up. Not gliding: PASS, nothing happens, no cooldown.
  - The gust is vanilla's rocket boost: an attached `FireworkRocketEntity(level, stack, player)` spawned with `Projectile.spawnProjectile`, as `FireworkRocketItem.use` does. The stack is a rocket with `Fireworks(NORTH_WIND_FLIGHT, no explosions)`, so it never explodes or hurts; the entity is silent.
  - On the Glider the push is the Glider's weaker rocket boost: Extra Recipes' `FireworkRocketGliderMixin` scales any attached rocket, so no compat code is needed here.
  - Sound and look *(builder's choice)*: the wind charge burst sound (quieter, higher pitch) instead of the rocket's bang, a puff of snowflakes and a small gust; the rocket's spark trail stays. A held leash breaks, as with a rocket.
- **In a beacon** (Reworked Beacons): every player gliding anywhere in the beacon's area (vanilla's beacon box, full height) gets the same gust, then a 5 s cooldown before the next, so a glider is kept aloft with a gust every 5 s. Beacon text: "Gliders in the area get a gust of wind".
- **As a statue:** the same, within the statue radius (5). *(Builder's choice, not yet confirmed by the owner: it follows the rule that a statue gives its totem's area effect in a small radius, making a statue a launch pad or boost ring. The owner may prefer a decorative-only statue.)*
- **Cooldown (B19 noHiddenCooldowns):** hand use, beacon and statue share one timer: the item cooldown group of the totem's id (`ItemCooldowns`). So a North Wind totem anywhere in the inventory shows the sweep, and there are no double gusts. Without a totem on the player, the gusts themselves are the rhythm (one fires the moment the cooldown ends), like the other beacon totems. Only players glide, so there is no mob path.
- **Area tick:** beacon pulses (`TotemAreas.put`, `AREA_LIFETIME_TICKS`) and statue pulses (`StatueEffects`) set a `TotemAreas.Kind.NORTH_WIND` area. `ServerTickEvents.END_LEVEL_TICK` walks `level.players()` only while the level has a live North Wind area: fall-flying, not spectator, off cooldown, inside a box → gust and `NORTH_WIND_AREA_COOLDOWN_TICKS`.
- **Found** (owner, 2026-11-26): trial chamber vaults, 12 % per normal vault opening, 24 % per ominous one (`chests/trial_chambers/reward`, `reward_ominous`, through `TotemsLoot`). Vaults roll once per player per vault, so a full trial chamber gives roughly a 45 to 70 % chance of at least one. Not in the chambers' ordinary chests. Also in relic vault chests (weight 2) and as a relic vault pedestal statue.
- **Numbers** (`TotemsTuning`): `NORTH_WIND_COOLDOWN_TICKS` 100, `NORTH_WIND_AREA_COOLDOWN_TICKS` 100 (5 s, owner: "nerf CD by like 2s"), `NORTH_WIND_FLIGHT` 1, `NORTH_WIND_LOOT` 0.03 / 0.06.
- **Tests:**
  - Core `BubbasTotemsArtifactsCoreGameTest.northWindGustsGlidersOnly` (body `NorthWindGameTest.usedWhileGlidingBoosts`): not gliding → PASS, no cooldown, no rocket; gliding → success, cooldown on, the totem still in hand, one rocket owned by the player, the player pushed along their look (> 0.5 blocks/tick).
  - Milestone `NorthWindGameTest.statueAreaGustsGliders` (a glider inside gets a gust and the cooldown; outside the radius, or not gliding, nothing) and `beaconAreaGustsGliders` (`-PwithBeacons`: the payload accepts only this totem; a 1-layer beacon's area reaches 15 out and 80 up; a glider in it gets a gust). Each runs in its own test environment (`north_wind_statue`, `north_wind_beacon`), so in its own batch: an area gusts every glider in the level, which would hit other tests' players.
  - Also covered by `totemsAreFoundInLoot` (its loot entries), `totemsAreArtifacts` and the statue place/drop loop over every `TotemType`.
  - Client part `northwind` (`NorthWindClientGameTest`): held and in the hotbar, the cooldown sweep, the statue from the front and at 3/4 view, at 16x and 32x. Part `statues` lays out 11 statues.
- **Art:** item by `tools/totems-textures.py`, statue by `tools-local/make_statue_textures.py`; rows in `docs/art-todo.md`.
