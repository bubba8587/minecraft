<!-- dte:A2,A1 -->

# 26.4 snapshots (in progress; minecraft.wiki "Java Edition 26.4", snapshots 1-7)

Part of [Porting to 26.x](README.md): scope, sources and the other parts are there.

- Data pack format **127.0**, resource pack **103.0** (vs 121.0 / 97.1 in 26.3).
- Fabric API builds exist for snapshots (`0.166.0+26.4` .. `0.166.2+26.4` on maven). Depend on snapshot MC with `-` ranges (`">=26.4-"`).
- New `minecraft:block_sound_set` registry (data-driven block sound sets: `volume`, `pitch`, `break_sound`, `step_sound`, `place_sound`, `hit_sound`, `fall_sound`). Expect `SoundType` constants to become registry-backed; mods that create `new SoundType(...)` will likely need to port. UNVERIFIED code impact. Sound set `minecraft:amethyst` was renamed `amethyst_block`, and `twisting_vines` was removed.
- New feature type `crevasse`. Predicate `below_heightmap`. `matching_fluids` block predicate gained `state`. Environment attribute `visual/has_sky_occluder`.
- Many new tags, e.g. `block/pathfinding/*` (pathfinding moved toward tags), `fluid/swimmable`, `entity_type/immune_to_weakness`, `immune_to_wither`, `item/sheep_wool_dyes`, `item/knocks_back_players_even_with_zero_damage`.
- `/effect` accepts mob effect tags. `/fillbiome` is block-accurate. The command report format changed. There is a new `pattern` (regex) argument type.
- `minecraft:consumable` `sound` and `minecraft:equippable` `equip_sound`/`shearing_sound` became truly optional.
- Rendering: terrain vertex data is now read from a texel buffer (new packing in `terrain.vsh`). OIT uses subpasses. `screenquad.vsh` was renamed `screentriangle.vsh`. Shader packs and core-shader mods will break.
- Content: ice caves biome, frostbite mob, Freezing effect, calcite block set, ice and snow bricks, jukebox playlist containers.
