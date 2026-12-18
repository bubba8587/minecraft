<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: links to other mods, pieces moved from Reworked Mobs, tooling

Part of the [Bubba's Totems & Artifacts spec](README.md).

Our mods are one set (B22 oneModSet; `specs/build.md`, "Our mods as dependencies"). `fabric.mod.json` `depends` on Reworked Mobs, Reworked Beacons, Infused Gems and World Tweaks; the build compiles against Reworked Mobs and Reworked Beacons (their APIs) and every game test runs with all four loaded. Reworked Mobs requires this mod back (its crypts' warding statues) but never compiles against it.

**The sleeper hook** (Reworked Mobs `io.github.bubba8587.bubbas_reworked_mobs.api.Sleepers`; stable: add, don't change):

- `int calm(ServerLevel, Vec3 centre, double radius, float points)`: takes points off sleepers' disturbance meters in range (wake is 100). The held Warding totem's pulse.
- `void keepAsleep(ServerLevel, Object source, AABB area, int lifetimeTicks)` / `void release(ServerLevel, Object source)`: sleepers in the area never wake from noise; each source's area lapses unless refreshed. A full-pyramid ward. Backed by Reworked Mobs' `undead/sleeper/SleepAreas`.
- `boolean isKeptAsleep(Level, BlockPos)`, `boolean isSleeper(Level, BlockPos)`, `double nearestSqr(Level, Vec3, double range)` (client or server; what the talisman senses).

**The endermen hook** (Reworked Mobs `api.Endermen`; stable: add, don't change): `keepOut(ServerLevel, Object source, AABB area, int lifetimeTicks)` / `release(ServerLevel, Object source)` / `isKeptOut(Level, BlockPos)`. Every ward also keeps Reworked Mobs' endermen (their jobs and cairn spawning) out, through `SleeperHook.keepEndermenOut` / `releaseEndermen`.

**The ghostly hook** (Reworked Mobs `api.Ghostly`; stable: add, don't change): `mark`, `isGhostly`, `burst`: the shared ghostly white look Echoes wear ([ghostly](../ghostly.md)), reached through `SleeperHook.markGhostly` / `isGhostly` / `ghostlyBurst`.

**How this mod reaches Reworked Mobs:** through `compat/SleeperHook` (its one instance is `compat/ReworkedMobsSleepers`, the only class naming Reworked Mobs' API), so the seam stays in one place.

**From the other mods:** sleepers for the talisman, the Totem of Warding and full wards; the Totem of the Beginning's ripple; relic shreds in Reworked Mobs' chests, crypt vaults, vault guards and point-down vault weapons (loot displays); totems in Reworked Beacons beacons; Infused Gems gems on vault weapons, guards and in vault chests; relic shreds in World Tweaks' deep-sea fortress chests.

## Tooling

`tools/install-to-modrinth.ps1`, `tools/build-testworld.py` (`MODS`) and `mods/testworldshots` (`modsUnderTest`) include this mod. The test world builder names `bubbas_totems_artifacts:totem_of_warding` (the saved world's old-id totems load through the alias). No mod icon yet; it must be person-made (B14).

## Moved from Reworked Mobs

The Grave Talisman and the Totem of Warding started in Reworked Mobs. Behaviour is unchanged; the names moved:

| Piece | In `bubbas_reworked_mobs` | Now in `bubbas_totems_artifacts` |
|---|---|---|
| Grave Talisman | `:grave_talisman`, `undead/GraveTalisman`, `client/undead/GraveTalismanGlow`, property `bubbas_reworked_mobs:grave_talisman_glow` | `:grave_talisman`, `talisman/GraveTalisman`, `client/talisman/GraveTalismanGlow`, property `bubbas_totems_artifacts:grave_talisman_glow` |
| Totem of Warding | `:totem_of_warding`, `warding/*` (`TotemOfWardingItem`, `Wards`, `WardBarrier`, `WardFleeGoal`, `WardingTuning`; loot in `totems/TotemsLoot`) | same names under `warding/` |
| Ward mixins | `MobTickMixin`, `PhantomSpawnerMixin`, `Walk/SwimNodeEvaluatorMixin`, `MobAccessor`, ward half of `SpawnStateMixin` | same names (prefix `bta$`), plus `WardSpawnStateMixin` (the ward check only); Reworked Mobs' `SpawnStateMixin` keeps only the monster-cap cut |
| Beacon payload | `compat/WardingBeaconPayload` | same class here; lang keys `beacon.bubbas_totems_artifacts.ward*` |
| Assets | Reworked Mobs assets and 32x pack | this mod's assets and its own 32x pack `bubbas_totems_artifacts_32x` |
| Texture scripts | `tools/warding-textures.py`, Reworked Mobs `tools-local/make_talisman_textures.py` | same script (writes here) / `mods/bubbas_totems_artifacts/tools-local/` |
| Creative tab | Reworked Mobs tab | its own tab "Bubba's Totems & Artifacts" |


**Saved worlds (old item ids):** `ModItems` registers a Fabric registry alias per moved item (`BuiltInRegistries.ITEM.addAlias(old, new)`). A lookup of `bubbas_reworked_mobs:grave_talisman` / `:totem_of_warding` that isn't registered falls back to the new item, so old stacks (chests, inventories, item frames, commands, the test world) load as the new items and are saved under the new id.
- Chosen because vanilla has no item-id alias, and a DataFixer is heavier and only runs on version bumps.
- The alias lives here. Reworked Mobs requires this mod, so the old stacks always find their item.
- The newer totems have new ids, so they need no alias.
