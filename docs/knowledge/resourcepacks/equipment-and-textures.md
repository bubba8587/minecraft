<!-- dte:A2,A1 -->

# Equipment assets, textures and atlases

Part of [Resource packs](README.md): scope, sources and the other parts are there.

## Equipment assets (`assets/<ns>/equipment/<id>.json`)

Referenced by the `equippable` component's `asset_id` (an `equipment` asset key). Codec: client `resources/model/EquipmentClientInfo.java`.

```json
{ "layers": { "<layer_type>": [ { "texture": "ns:id", "dyeable": { "color_when_undyed": -6265536 }, "use_player_texture": false } ] },
  "trim_overrides": [ { "when": { "material": "minecraft:diamond", "pattern": "minecraft:coast" },
                        "texture": "ns:trim_pattern_asset", "palette": "minecraft:trim/diamond_darker" } ] }
```
- `layers` is a non-empty map; each list is non-empty.
- Layer types: `humanoid`, `humanoid_leggings`, `humanoid_baby`, `wings`, `wolf_body`, `horse_body`, `llama_body`, `pig_saddle`, `strider_saddle`, `camel_saddle`, `camel_husk_saddle`, `horse_saddle`, `donkey_saddle`, `mule_saddle`, `zombie_horse_saddle`, `skeleton_horse_saddle`, `happy_ghast_body`, `nautilus_saddle`, `nautilus_body`.
- The texture path is `textures/entity/equipment/<layer_type>/<path>.png`.
- `dyeable` is optional: present means the layer is tinted by `dyed_color`. `color_when_undyed` is optional RGB; without it the layer is hidden when undyed.
- `use_player_texture` (default false) uses the player's cape or elytra skin texture (vanilla `elytra.json`).
- `trim_overrides`: the first matching entry wins.
  - `when` needs at least one of `material` or `pattern`.
  - Each entry needs at least `texture` or `palette`. If `palette` is omitted, no recolor is applied.
  - The trim texture path is `textures/trims/entity/<layer_type>/<pattern asset path>.png`.

Real example, jar `equipment/diamond.json`:
```json
{ "layers": { "horse_body": [{"texture":"minecraft:diamond"}], "humanoid": [{"texture":"minecraft:diamond"}],
  "humanoid_baby": [{"texture":"minecraft:diamond"}], "humanoid_leggings": [{"texture":"minecraft:diamond"}],
  "nautilus_body": [{"texture":"minecraft:diamond"}] },
  "trim_overrides": [ { "palette": "minecraft:trim/diamond_darker", "when": { "material": "minecraft:diamond" } } ] }
```

Entity trim paletting (26.3):
- Each entity trim PNG carries `"palette": {"base_palette": "trim_base"}` in its `.png.mcmeta`.
- `PalettedTextureManager` (client `resources/palette/`) remaps the PNG's colors from `textures/palettes/trim_base.png` to the material's palette (`TrimMaterial.paletteId`, e.g. `minecraft:trim/gold` -> `textures/palettes/trim/gold.png`). It does this at runtime into dynamic `paletted/atlas_N` textures.
- A palette is a 1-row PNG whose pixels map index-to-index.

## Textures and `.png.mcmeta`

Sections (src: client `resources/metadata/**`):

**`animation`** (`AnimationMetadataSection`, `AnimationFrame`):
- `frametime`: positive int, default 1 tick.
- `interpolate`: bool, default false.
- `width`, `height`: frame size. Default is a square of min(w,h).
- `frames`: list of ints, or `{"index": n, "time": t}`.

Frames are laid out row by row in the PNG. Excerpt from jar `textures/block/prismarine.png.mcmeta`:
```json
{ "animation": { "frametime": 300, "interpolate": true, "frames": [0,1,0,2,0,3, ...] } }
```

**`texture`** (`TextureMetadataSection`):
- `blur`: bool, default false (linear filtering).
- `clamp`: bool, default false.
- `mipmap_strategy`: `auto` (default) / `mean` / `cutout` / `strict_cutout` / `dark_cutout`.
- `alpha_cutoff_bias`: float, default 0.

Vanilla leaves use `{"texture": {"mipmap_strategy": "dark_cutout"}}` (jar `textures/block/acacia_leaves.png.mcmeta`); misc overlays use `blur: true`.

**`gui`** (`GuiMetadataSection`; only read for the `gui` atlas): `{"gui": {"scaling": {...}}}`. `type` is one of:
- `stretch` (default);
- `tile` with `width`, `height` (positive ints);
- `nine_slice` with `width`, `height`, `border` (an int, or `{left,top,right,bottom}`) and `stretch_inner` (bool, default false). Borders must leave a center slice.

Examples:
```json
{ "gui": { "scaling": { "type": "nine_slice", "width": 200, "height": 20, "border": 3 } } }
```
(jar `textures/gui/sprites/widget/button.png.mcmeta`)
```json
{ "gui": { "scaling": { "type": "nine_slice", "width": 12, "height": 5, "border": { "left": 5, "right": 5, "top": 1, "bottom": 1 } } } }
```
(jar `textures/gui/sprites/hud/locator_bar_background.png.mcmeta`)

**`villager`**: `{"villager": {"hat": "none|partial|full"}}`, on villager and zombie-villager profession/type textures.

**`palette`**: `{"palette": {"base_palette": "<palette id>"}}`, on entity trim textures (`equipment-and-textures.md#equipment-assets-assetsnsequipmentidjson`).

Other texture notes:
- **Colormaps**: `textures/colormap/grass.png`, `foliage.png` and `dry_foliage.png` (256x256), sampled by temperature/downfall. Biome water colors are biome data (data pack), not a colormap.
- **Tooltip styles**: the `tooltip_style` component `ns:foo` uses GUI sprites `ns:tooltip/foo_background` and `ns:tooltip/foo_frame` (src: client `gui/screens/inventory/tooltip/TooltipRenderUtil.java`).
- Atlas sprite IDs drop `textures/` and `.png`, and get the atlas prefix (e.g. `minecraft:block/stone`).

### Atlas source types (src: client `renderer/texture/atlas/SpriteSources.java`, `sources/*`)

| `type` | Fields |
|---|---|
| `minecraft:directory` | `source` (dir under `textures/`, recursive), `prefix` (string prepended to sprite IDs) |
| `minecraft:single` | `resource` (texture ID), `sprite` (optional sprite ID; default = resource) |
| `minecraft:filter` | `pattern`: `{namespace?, path?}` regexes. Removes matching sprites added by **earlier** sources/packs. |
| `minecraft:unstitch` | `resource`; `divisor_x`/`divisor_y` (default 1); `regions`: [{`sprite`, `x`, `y`, `width`, `height`}] in divisor units |
| `minecraft:paletted_permutations` | `textures` (list of texture IDs); `palette_key` (palette ID); `permutations` (map suffix -> palette ID); `separator` (default `"_"`). Generates `<texture><sep><suffix>` sprites. |

Atlas files from all packs are **merged**, not replaced: sources are appended in pack order. Vanilla item trims:
```json
{ "type": "minecraft:paletted_permutations", "palette_key": "minecraft:trim_base",
  "permutations": { "gold": "minecraft:trim/gold", "...": "..." },
  "textures": [ "minecraft:trims/items/helmet_trim", "minecraft:trims/items/chestplate_trim" ] }
```
(Palette IDs resolve to `textures/palettes/<path>.png` as of 26.3.)

Fabric extras: `AtlasRegistry.register(AtlasManager.AtlasConfig)` adds a whole new atlas; `SpriteSourceRegistry.register(Identifier, MapCodec)` adds a source type (src: fabric-api `fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/`).
