<!-- dte:A2,B15 -->

# New looks on existing blocks and items (resource packs)

Part of [Block-like features without new blocks](README.md): scope, sources and the other parts are there.

## How blockstate files combine (verified)

- **Blockstate files stack across packs, per state.** The loader instantiates every pack's `blockstates/<id>.json` from bottom to top and `putAll`s the results, so a higher pack replaces only the states its file matches (src: client `resources/model/BlockStateModelLoader.java:35-95`). To give `note_block[instrument=banjo,note=7,powered=false]` its own model, ship a file with just that variant key. Vanilla's `""` entry keeps covering every other state. Two packs touching different states of the same block both apply. Packs touching the same state: the higher one wins.
- Within one file, `variants` are applied first and `multipart` fills only the states the variants didn't match (`putIfAbsent`). Two `variants` keys that match the same state make that state's entry fail with a logged "Overlapping definition" warning. (src: client `renderer/block/dispatch/BlockStateModelDispatcher.java:40-57,80-97`). Careful: a `multipart` in a higher pack covers **every** state of the block and so replaces the lower packs' look for all of them.
- Hard-wired special renderers (chests, shulker boxes, banners, heads, bells, pots and so on) can't be replaced through blockstates (`../resourcepacks/blockstates-and-models.md#built-in-java-block-models-a-pack-cannot-replace-through-blockstates`).
- Variants can differ only by **state properties**, which is a fixed set per block. A resource pack has no per-position or per-NBT look for an ordinary placed block.

## Per-instance looks for items (verified)

Any stack can look like anything:
- `minecraft:item_model` (`DataComponents.ITEM_MODEL`, an Identifier) picks `assets/<ns>/items/<path>.json`. The definition needs no item with that id (refmod `lantern_charm_placed`). Each stack can carry its own.
- `minecraft:custom_model_data` (`CustomModelData(floats, flags, strings, colors)`) drives `range_dispatch`/`condition`/`select` with `"property": "minecraft:custom_model_data"` and `index`, and tints (`custom_model_data` tint source). One definition covers many looks. Filament sets both components on the displayed stack (`SimpleDecorationBlock.java` `visualItemStack`).
- `select` on `display_context` can show a 3D model when the stack is `fixed` (in an item display or item frame) and a flat icon in the GUI, with no second id. Format details: `../client/models-json.md#item-model-definitions-assetsnsitemsitem_idjson`, `../resourcepacks/item-model-definitions.md`.

## Per-instance looks for placed blocks (no new block)

| Way | Per-instance? | Client mod needed? | Notes |
|---|---|---|---|
| Blockstate properties of the existing block | only as many looks as the block has states | no (resource pack) | cheap, part of the chunk mesh; see `borrowed-states.md` for borrowing states |
| Display entity on or in the block space | yes, any item model | no (resource pack) | `display-entities.md`; per-frame entity render |
| `minecraft:player_head` with a `minecraft:profile` component `{texture: "<ns>:<path>"}` | yes, any skin-layout texture from a resource pack (`textures/<path>.png`) | no | the shape is fixed (an 8x8x8 head), and the profile is kept when placed (src: common `world/item/component/ResolvableProfile.java:28-31`, `world/entity/player/PlayerSkin.java:42-45`, `core/ClientAsset.java:19-27`). Polymer's `BlockModelType.HEAD` / `PolymerTexturedHeadBlock` builds on this. In-game render UNVERIFIED |
| Data-driven decor registries: `banner_pattern`, `decorated_pot_pattern` (pot sherd faces), `painting_variant` (`width`/`height` 1..16, `asset_id`) | yes, per placed instance | no (datapack + resource pack) | a painting is an entity, not a block. Shapes: `../datapack-registries/README.md` |
| Fabric Model Loading API `modifyBlockModelAfterBake` wrapping a vanilla block's model, with an `emitQuads` override that reads per-position data | yes | **yes**, clients without it see vanilla | API verified (`../client/model-loading-api.md#plugins`, `../client/model-loading-api.md#custom-blockstate-model-types-customunbakedblockstatemodel`). Reading attachment data from the meshing thread safely, and re-meshing the section when it changes (`LevelRenderer` section dirtying), is UNVERIFIED. Treat this as research before relying on it |
