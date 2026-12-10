<!-- dte:C1,B15,B17,B18,B19,D2 -->
# Undead: natural spawning

Part of the [Reworked Mobs: undead spec](README.md).

Owner confirmed: the cut applies everywhere (surface, caves, Nether, End), monsters only; the older camps idea's "no surface spawns, vanilla underground" does not override it.

- One small mixin cuts the global monster cap to a game-rule percentage (`bubbas_reworked_mobs:monster_cap_percent`, default 15), with an off switch for spawn-control mods (`bubbas_reworked_mobs:cut_monster_spawns`).
- It sits at HEAD of `NaturalSpawner$SpawnState#canSpawn`, the per-mob test natural spawning runs after it has picked a mob and a spot, so it sees the type and the position. Biome spawns get the cut cap; spots whose monster list comes from a structure (witch huts, monuments, outposts, fortresses) keep vanilla's cap.
- One hook does both jobs, and it only ever says no, so it composes with other spawn mods.
- The per-player cap is left at vanilla's; in multiplayer the cut global cap is what binds.
- Other categories, light rules, spawners, trial spawners and raids are untouched.
- 26.4's natural Frostbite spawns and its wider Stray spawns are in the monster category, so the cut covers them too.
- Wards (Totems & Artifacts) refuse natural monster spawns with their own mixin on the same method (`specs/totems-artifacts/warding.md`).
