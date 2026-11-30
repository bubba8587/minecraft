<!-- dte:A2,A1 -->

# Blockstates and block/item models

Part of [Resource packs](README.md): scope, sources and the other parts are there.

## Blockstates (`assets/<ns>/blockstates/<block>.json`)

Codec: client `renderer/block/dispatch/BlockStateModelDispatcher.java`. The file must contain `variants` or `multipart`, or both. With both, `variants` win and `multipart` fills only the states no variant matched (`putIfAbsent`). Two variant keys that match the same state log an "Overlapping definition" warning, and that key is skipped.

Files stack across packs **per state**: `BlockStateModelLoader` instantiates every pack's file from bottom to top and lets later ones overwrite only the states they match. A pack that only lists `"instrument=banjo,note=7,powered=false"` for `note_block` changes that one state and keeps vanilla's look for the rest. A `multipart` covers every state, though, and so replaces all of them. (src: client `resources/model/BlockStateModelLoader.java:35-95`; uses in `../no-new-blocks/retextures.md` and `../no-new-blocks/borrowed-states.md`)

### Variants

`"variants": { "<prop>=<val>,<prop>=<val>": <model-or-weighted-list>, "": ... }`

A model object (`Variant.MAP_CODEC`):
- `model` (required, ID under `models/`).
- `x`, `y`, `z`: `Quadrant`, one of 0/90/180/270. **`z` is new.**
- `uvlock` (bool, default false).

A weighted list is `[ {model..., "weight": 1}, ... ]`, where `weight` is a positive int, default 1. Real example, jar `blockstates/stone.json`:
```json
{ "variants": { "": [
  { "model": "minecraft:block/stone" },
  { "model": "minecraft:block/stone_mirrored" },
  { "model": "minecraft:block/stone", "y": 180 },
  { "model": "minecraft:block/stone_mirrored", "y": 180 } ] } }
```

### Multipart

`"multipart": [ { "when": <condition>, "apply": <model-or-weighted-list> } ]`. `when` is optional.

A condition is either:
- `{prop: terms}`, a key/value map, AND-ed. Terms are a string like `"side|up"`, with `!` to negate (e.g. `"!none"`). For legacy reasons ints and bools are accepted.
- `{"AND": [cond...]}` or `{"OR": [cond...]}`, with exactly one key.

Unknown property names throw. A condition that is always true or always false logs a warning. Excerpt from jar `blockstates/redstone_wire.json`:
```json
{ "apply": { "model": "minecraft:block/redstone_dust_dot" },
  "when": { "OR": [ { "east": "none", "north": "none", "south": "none", "west": "none" },
                    { "east": "side|up", "north": "side|up" } ] } }
```

### Built-in (Java) block models a pack cannot replace through blockstates

`client renderer/block/BuiltInBlockModels.java` hard-wires these: air, mob heads/skulls, player heads, banners and wall banners, (dyed) shulker boxes, ender/normal/trapped/copper chests, copper golem statue, bell (moving part), conduit, decorated pot, enchanting table (book), end gateway, end portal, and `wildflowers`/`pink_petals` (flower beds).

- Their blockstate JSON exists but typically points to a particle-only model. Example, jar `models/block/chest.json`: `{"textures":{"particle":"minecraft:block/oak_planks"}}`.
- Retexture them via their entity textures (atlases `chests`, `shulker_boxes`, `banner_patterns`, ...) instead.

## Block and item models (`assets/<ns>/models/**.json`)

Parsed by Gson (not a Codec) in client `resources/model/cuboid/CuboidModel.java`, `CuboidModelElement.java`, `CuboidFace.java`, `ItemTransform(s).java`.

Top-level fields:
- `parent`: model ID. Special values are `builtin/generated` (the extruded-sprite generator, `ItemModelGenerator`; vanilla `item/generated` uses it) and `builtin/missing`.
- `ambientocclusion`: bool. Inherited from the parent when absent, default true.
- `gui_light`: `"front"` or `"side"`. Items use `front`, blocks use `side`.
- `textures`: map of slot -> value. A value is:
  - `"#otherSlot"`, a reference;
  - `"ns:path"`, a sprite ID;
  - `{"sprite": "ns:path", "force_translucent": true}` (new in 26.1).

  Special slots: `particle`, and `layer0..layer4` for `builtin/generated`. Child textures override the parent's; references resolve across the whole chain. Unresolved references are logged as "Unresolved texture references in ...".
- `display`: per-context transforms with keys `thirdperson_righthand`, `thirdperson_lefthand`, `firstperson_righthand`, `firstperson_lefthand`, `head`, `gui`, `ground`, `fixed`, **`on_shelf`** (new, for shelf blocks). Each has `rotation` [deg xyz], `translation` [px] and `scale`.
  - Translation is clamped to +/-80 px (5 blocks); scale is clamped to +/-4.
  - A missing context means no transform; left-hand contexts fall back to the right-hand ones.
  - Context names come from common `world/item/ItemDisplayContext.java`.
- `elements`: list of cuboids. If absent, the parent's elements are used.

Element fields:
- `from`, `to`: [x,y,z] in model pixels. Each component must be within -16..32.
- `rotation`, one of two forms:
  - `{"origin":[x,y,z], "axis":"x|y|z", "angle": <any float>, "rescale": bool}`;
  - `{"origin":[...], "x":deg, "y":deg, "z":deg, "rescale": bool}`, Euler angles applied as ZYX.
  - Arbitrary angles are allowed (vanilla `template_hanging_sign_rot_3.json` uses `-67.5`). `rescale` scales the result to keep the block footprint.
- `shade_direction_override`: `"down|up|north|south|west|east"`. The element is shaded as if every face faced that direction. Vanilla uses `"up"` in 333 elements (crosses, plants). **`shade` no longer exists** and is silently ignored.
- `light_emission`: int 0..15, otherwise a parse error. The faces render at at least this block-light level.
- `faces`: map from direction to a face; 1-6 entries.

Face fields:
- `texture` (required, normally `#slot`).
- `uv`: [u1,v1,u2,v2] in 0..16. Defaults to the element's projected bounds. Reversing min and max mirrors the face.
- `rotation`: 0/90/180/270.
- `cullface`: a direction; the face is culled when that neighbour hides it.
- `tintindex`: int, default -1 (no tint).

Real example, jar `models/block/cross_emissive.json` (excerpt):
```json
{ "ambientocclusion": false, "textures": { "particle": "#cross" },
  "elements": [ { "from": [0.8,0,8], "to": [15.2,16,8],
      "rotation": { "origin": [8,8,8], "axis": "y", "angle": 45, "rescale": true },
      "shade_direction_override": "up", "light_emission": 15,
      "faces": { "north": { "uv": [0,0,16,16], "texture": "#cross_emissive" },
                 "south": { "uv": [0,0,16,16], "texture": "#cross_emissive" } } } ] }
```
Forced-translucent texture, jar `models/block/green_stained_glass.json`:
```json
{ "parent": "minecraft:block/cube_all",
  "textures": { "all": { "force_translucent": true, "sprite": "minecraft:block/green_stained_glass" } } }
```

Render-pass rule (26.1+). For each quad, the client checks the UV region of its sprite (all animation frames):
- any partial alpha -> TRANSLUCENT;
- only 0/255 alpha with some 0 -> CUTOUT;
- otherwise SOLID.

`force_translucent` forces TRANSLUCENT. Items use `translucent*Sheet` or `cutout*Sheet` the same way. So to make glass translucent, give the PNG partial alpha, or use `force_translucent` when mipmaps would blur it. (src: client `renderer/texture/SpriteContents.java#computeTransparency`, `resources/model/geometry/BakedQuad.java` `MaterialInfo.of`.)

Item model JSON (`models/item/*.json`) is the same format, e.g. jar `models/item/diamond.json`: `{"parent":"minecraft:item/generated","textures":{"layer0":"minecraft:item/diamond"}}`.
