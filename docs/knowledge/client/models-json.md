<!-- dte:A2,A1 -->

# Model JSON: blockstates, block and item models, item model definitions

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## What changed (1.21.x -> 26.3) that trips people up

- 1.21.4 introduced item model definitions in `assets/<ns>/items/<item>.json`; **every item needs one** (no more implicit `models/item/<id>.json` lookup). Model `"overrides"` (predicate-based) are gone; use `select`/`condition`/`range_dispatch`.
- 26.x element format changes: element-level `"shade": false` is **no longer read** (silently ignored); use `"shade_direction_override": "up"` (vanilla converted 350 models). Element rotation accepts either `{"origin", "axis", "angle", "rescale"}` or free Euler `{"origin", "x", "y", "z", "rescale"}`. Elements can set `"light_emission": 0..15` (integer only; non-integer throws).
- Texture references may be objects: `{"sprite": "ns:block/x", "force_translucent": true}` (forces the TRANSLUCENT chunk layer). Render layer is otherwise derived from sprite alpha (`rendering-terrain-tints-particles.md#chunk-terrain-render-layers-solid--cutout--translucent`).
- Blockstate variants gained `"z"` rotation (`x`, `y`, `z` in 90 degree steps, `uvlock`, `weight`).
- New display context `on_shelf` (shelf block) besides `thirdperson_*`, `firstperson_*`, `head`, `gui`, `ground`, `fixed`.
- Item model definitions accept an optional `"transformation"` on `model`, `condition`, `select`, `range_dispatch`, `special` nodes.
- Java class renames: `BakedModel` is gone (since 1.21.5) -> `BlockStateModel` (+ `BlockStateModelPart`) for blocks, `ItemModel` for items; `BlockModel` (JSON) -> `CuboidModel` (`client/resources/model/cuboid/`); `ModelBakery`/`ModelManager` remain. FRAPI `FabricBakedModel` -> `FabricBlockStateModel`; Model Loading `FabricBakedModelManager` -> `FabricModelManager`, `WrapperUnbakedGroupedBlockStateModel` -> `WrapperUnbakedRootBlockStateModel`.

## Blockstate files: `assets/<ns>/blockstates/<block>.json`

Codec: client `renderer/block/dispatch/BlockStateModelDispatcher.java`, `Variant.java`, `multipart/*`.
```json
{ "variants": {
    "axis=x": { "model": "minecraft:block/oak_log_horizontal", "x": 90, "y": 90 },
    "axis=y": { "model": "minecraft:block/oak_log" },
    "axis=z": [ { "model": "modid:block/a", "weight": 3 }, { "model": "modid:block/b", "uvlock": true } ]
} }
```
```json
{ "multipart": [
    { "apply": { "model": "minecraft:block/oak_fence_post" } },
    { "when": { "north": "true" }, "apply": { "model": "minecraft:block/oak_fence_side", "uvlock": true } },
    { "when": { "OR": [ { "east": "true" }, { "west": "low|tall" } ] }, "apply": { "model": "modid:block/x", "y": 90 } }
] }
```
- Variant keys: `""` for blocks without properties; `prop=value,prop2=value` partial matches allowed. Variant fields: `model` (required), `x`, `y`, `z` (0/90/180/270), `uvlock` (bool), `weight` (in arrays, positive int, default 1).
- Multipart `when`: map of property -> `"a|b"` alternatives, or `{"AND": [...]}` / `{"OR": [...]}`; `"!value"` negates a term (src: client `multipart/KeyValueCondition.java`, `NEGATE = "!"`).
- Custom Fabric blockstate model types: `"fabric:type": "<ns>:<id>"` inside a variant (`model-loading-api.md#custom-blockstate-model-types-customunbakedblockstatemodel`).

## Block/item model JSON: `assets/<ns>/models/<path>.json`

Parser: client `resources/model/cuboid/CuboidModel.java`, `CuboidModelElement.java`, `CuboidFace.java`, `ItemTransforms.java`.
```json
{
  "parent": "minecraft:block/block",
  "ambientocclusion": true,
  "gui_light": "side",
  "textures": {
    "particle": "#all",
    "all": "modid:block/frame",
    "glass": { "sprite": "modid:block/frame_glass", "force_translucent": true }
  },
  "elements": [
    { "from": [0, 0, 0], "to": [16, 16, 16],
      "rotation": { "origin": [8, 8, 8], "axis": "y", "angle": 22.5, "rescale": false },
      "shade_direction_override": "up",
      "light_emission": 15,
      "faces": {
        "north": { "texture": "#all", "uv": [0, 0, 16, 16], "cullface": "north", "rotation": 90, "tintindex": 0 },
        "up":    { "texture": "#glass" }
      } }
  ],
  "display": {
    "gui": { "rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625] },
    "on_shelf": { "rotation": [0, 180, 0] }
  }
}
```
- Top-level: `parent`, `textures`, `elements`, `display`, `gui_light` (`side`|`front`), `ambientocclusion`. Plus `"fabric:type"` for Fabric custom deserializers.
- Element: `from`/`to` (0..16, may exceed slightly), `rotation` (`origin` + either `axis`/`angle` or `x`/`y`/`z` Euler; `rescale`), `shade_direction_override` (direction name), `light_emission` (int 0-15), `faces` (1-6 of `down/up/north/south/west/east`).
- Face: `texture` (`#slot` or id), `uv` (4 floats; default from element bounds), `cullface`, `rotation` (0/90/180/270), `tintindex` (-1 default; index into the block's `BlockTintSource` list or the item model's `tints`).
- Item sprites: parent `minecraft:item/generated` with `layer0`, `layer1`... (or `item/handheld` for tools).
- Display contexts: `thirdperson_righthand`, `thirdperson_lefthand`, `firstperson_righthand`, `firstperson_lefthand`, `head`, `gui`, `ground`, `fixed`, `on_shelf` (`rotation`, `translation`, `scale`).
- Texture ids are atlas sprite ids (`ns:block/x` -> `assets/ns/textures/block/x.png`). Since 26.x there are separate `blocks` and `items` atlases (`TextureAtlas.LOCATION_BLOCKS` / `LOCATION_ITEMS`; `atlases/blocks.json` covers `textures/block/**` plus a few entity sprites, `atlases/items.json` covers `textures/item/**` + trim permutations). `MaterialBaker` resolves a model texture in the items atlas first, then the blocks atlas (src: client `resources/model/sprite/MaterialBaker.java#bake`). Block models used in terrain must only use blocks-atlas sprites (`textures/block/...`); FRAPI's `SimpleUnbakedExtraModel` rejects block models with sprites from any other atlas. Put block textures under `textures/block/`, item textures under `textures/item/`.
- Animated textures: `x.png.mcmeta` `{"animation": {"frametime": 2, "interpolate": false, "frames": [...]}}`.

## Item model definitions: `assets/<ns>/items/<item_id>.json`

Codec: client `renderer/item/ClientItem.java`, `ItemModels.java` (types), `properties/{conditional,numeric,select}/*Properties.java`, `color/item/ItemTintSources.java`, `special/SpecialModelRenderers.java`.
```json
{ "model": { "type": "minecraft:model", "model": "modid:item/ruby" },
  "hand_animation_on_swap": true, "oversized_in_gui": false, "swap_animation_scale": 1.0 }
```
Block items: `{"model": {"type": "minecraft:model", "model": "modid:block/ruby_block"}}`.

Model node types (`"type"`, namespace optional):
| type | fields |
|---|---|
| `model` | `model` (model id), `tints` (list, optional), `transformation` (optional) |
| `composite` | `models` (list of nodes drawn together) |
| `condition` | `property` (boolean property id + its fields), `on_true`, `on_false`, `transformation` |
| `select` | `property` (+ fields), `cases: [{"when": value-or-list, "model": node}]`, `fallback`, `transformation` |
| `range_dispatch` | `property` (+ fields), `scale` (default 1.0), `entries: [{"threshold": f, "model": node}]`, `fallback`, `transformation` |
| `special` | `base` (model id used for particle/transforms), `model: {"type": "<special renderer>", ...}`, `transformation` |
| `empty` | - |
| `bundle/selected_item` | - |

Properties:
- `condition` (boolean): `using_item`, `broken`, `damaged`, `fishing_rod/cast`, `has_component` (`component`, `ignore_default`), `bundle/has_selected_item`, `selected`, `carried`, `extended_view`, `keybind_down` (`keybind`), `view_entity`, `component` (component predicate), `custom_model_data` (`index`).
- `range_dispatch` (numeric): `bundle/fullness`, `damage`, `cooldown`, `time`, `compass`, `crossbow/pull`, `use_cycle`, `use_duration`, `count`, `custom_model_data`.
- `select`: `custom_model_data`, `main_hand`, `charge_type`, `trim_material`, `block_state` (`block_state_property`), `display_context`, `local_time`, `context_entity_type`, `context_dimension`, `component` (`component`).
- Tints (`tints` list on `model` nodes): `constant` (`value`), `dye` (`default`), `grass` (`temperature`, `downfall`), `firework`, `potion`, `team`, `custom_model_data` (`index`, `default`). Colors are ARGB ints (e.g. `-6265536`).
- Special renderer types: `bell, banner, book, conduit, chest, copper_golem_statue, head, player_head, shulker_box, shield, trident, decorated_pot, end_cube` (+ mod-registered).

Examples from vanilla (assets `items/bow.json`, `items/shield.json`, `items/leather_helmet.json`):
```json
{ "model": { "type": "minecraft:condition", "property": "minecraft:using_item",
    "on_false": { "type": "minecraft:model", "model": "minecraft:item/bow" },
    "on_true": { "type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.05,
        "entries": [ { "threshold": 0.65, "model": { "type": "minecraft:model", "model": "minecraft:item/bow_pulling_1" } },
                     { "threshold": 0.9,  "model": { "type": "minecraft:model", "model": "minecraft:item/bow_pulling_2" } } ],
        "fallback": { "type": "minecraft:model", "model": "minecraft:item/bow_pulling_0" } } } }
```
```json
{ "model": { "type": "minecraft:special", "base": "minecraft:item/shield",
    "model": { "type": "minecraft:shield" } } }
```
Glowing item parts: `light_emission` only exists on cuboid elements. `item/generated` layers are baked by `ItemModelGenerator` with emission 0, so a flat item can't glow; put the lit part on a small cuboid (child of `item/generated` for the hand transforms; a child's `elements` replace the parent's geometry) and draw it with the flat item through a `composite` node. Worked example: Bubba's Reworked Mobs' Grave Talisman (`specs/undead/README.md`), which also registers a custom numeric property in `BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE` (datagen must register it too before writing a `range_dispatch` that uses it).

Custom code-driven types (register in client init with `Registry.register(BuiltInClientRegistries.X, id, codec)`; 26.4 replaced the `ID_MAPPER`s): `ITEM_MODEL_TYPE`, `SPECIAL_MODEL_RENDERER_TYPE`, `ITEM_TINT_SOURCE_TYPE`, `CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE`, `RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE`, `SELECT_ITEM_MODEL_PROPERTY_TYPE`. Special renderer walkthrough: `rendering-entities-items.md#item-rendering-outside-gui-special-item-renderers`.

Datagen of these files (`FabricModelProvider`, `BlockModelGenerators`, `ItemModelGenerators`, `ItemModelUtils.plainModel/conditional/...`) is covered in `../toolchain/datagen.md`; fabric-docs reference `ExampleModModelProvider.java`.

## Runtime access to baked models

- `Minecraft.getInstance().getModelManager()`; `getItemModel(Identifier)`, `getItemProperties(Identifier)`, `getBlockStateModelSet()`, `getBlockModelSet()`, `getFluidStateModelSet()` (src: client `resources/model/ModelManager.java`); per-state `BlockStateModel` with `collectParts(RandomSource, List<BlockStateModelPart>)`, `particleMaterial()`, `materialFlags()`.
- Extra standalone models (not referenced by any blockstate/item): register with the Model Loading API (`ExtraModelKey`, `model-loading-api.md#plugins`) and fetch with `((FabricModelManager) mc.getModelManager()).getModel(KEY)` (`ModelManager implements FabricModelManager` in 26.3, so a cast is not even needed).
- Render a block model from a BER/entity: `collector.submitBlockModel(poseStack, renderType, parts, tintLayers, light, overlay, outlineColor)` or the vanilla `BlockModelResolver` from the renderer context.
