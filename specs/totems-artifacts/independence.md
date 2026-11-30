<!-- dte:C6,B15,B17,B18,B19 -->
# Totems & Artifacts: Independence, pieces moved from Reworked Mobs, tooling

Part of the [Bubba's Totems & Artifacts spec](README.md).

Same pattern as Reworked Beacons. `fabric.mod.json` `depends` on Fabric API only and `suggests` `bubbas_reworked_mobs` and `bubbas_reworked_beacons`; the build has `compileOnly` against both. Neither mod requires the other. Owner's principle: "mods should work standalone, but that doesn't mean fallbacks everywhere": each mod runs alone, but removing a mod doesn't need a stand-in for its items.

**The sleeper hook** (Reworked Mobs `io.github.bubba8587.bubbas_reworked_mobs.api.Sleepers`; stable: add, don't change):

- `int calm(ServerLevel, Vec3 centre, double radius, float points)`: takes points off sleepers' disturbance meters in range (wake is 100). The held Warding totem's pulse.
- `void keepAsleep(ServerLevel, Object source, AABB area, int lifetimeTicks)` / `void release(ServerLevel, Object source)`: sleepers in the area never wake from noise; each source's area lapses unless refreshed. A full-pyramid ward. Backed by Reworked Mobs' `undead/sleeper/SleepAreas`.
- `boolean isKeptAsleep(Level, BlockPos)`, `boolean isSleeper(Level, BlockPos)`, `double nearestSqr(Level, Vec3, double range)` (client or server; what the talisman senses).

**The endermen hook** (Reworked Mobs `api.Endermen`; stable: add, don't change): `keepOut(ServerLevel, Object source, AABB area, int lifetimeTicks)` / `release(ServerLevel, Object source)` / `isKeptOut(Level, BlockPos)`. Every ward also keeps Reworked Mobs' endermen (their jobs and cairn spawning) out, through `SleeperHook.keepEndermenOut` / `releaseEndermen`.

**How this mod reaches Reworked Mobs:** only through `compat/SleeperHook`, picked once by `FabricLoader.isModLoaded("bubbas_reworked_mobs")`. Only `compat/ReworkedMobsSleepers` names Reworked Mobs' classes, and it is created only when that mod is loaded.

**Without Reworked Mobs:**
- The talisman senses `#minecraft:undead` mobs only.
- The Totem of Warding still scares monsters, stops natural spawns in a ward, keeps monsters and happy ghasts out and pushes flyers out; it just has no sleepers to calm or keep asleep.
- The Totem of the Beginning does nothing, and beacons refuse it.
- No relic shreds in Reworked Mobs' chests, no crypt vaults, no vault guards; vault weapons hang in glow item frames.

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

Reworked Mobs doesn't depend on Reworked Beacons at all; it `suggests` Totems & Artifacts.

**Saved worlds (old item ids):** `ModItems` registers a Fabric registry alias per moved item (`BuiltInRegistries.ITEM.addAlias(old, new)`). A lookup of `bubbas_reworked_mobs:grave_talisman` / `:totem_of_warding` that isn't registered falls back to the new item, so old stacks (chests, inventories, item frames, commands, the test world) load as the new items and are saved under the new id.
- Chosen because vanilla has no item-id alias, and a DataFixer is heavier and only runs on version bumps.
- The alias lives here, so it works with or without Reworked Mobs. Without this mod the old stacks have no item and Minecraft drops them as unknown (vanilla behaviour for a removed item); there is deliberately no fallback in Reworked Mobs (owner: fine as is). Players updating Reworked Mobs should install this mod alongside.
- The newer totems have new ids, so they need no alias.
