<!-- dte:A2,A1 -->

# pack.mcmeta and folder layout

Part of [Resource packs](README.md): scope, sources and the other parts are there.

## `pack.mcmeta`

Sections the client reads (`new MetadataSectionType(...)` in source): `pack`, `overlays`, `filter`, `language`. `features` is data-pack-only. Texture `.mcmeta` sections (`animation`, `texture`, `gui`, `villager`, `palette`) are covered in `equipment-and-textures.md#textures-and-pngmcmeta`.

### `pack` (src: common `server/packs/metadata/pack/PackMetadataSection.java`, `PackFormat.java`)

Fields:
- `description` (Text component, required).
- `min_format`, `max_format` (`PackFormat`). Either an int `97`, or `[major, minor]` such as `[97, 1]`.
  - A bare int in `min_format` means `major.0`.
  - A bare int in `max_format` means `major.*` (minor = `Integer.MAX_VALUE`).
  - You must give both or neither ("must declare both min_format and max_format").
- `pack_format` (int, legacy) and `supported_formats` (legacy int range `[a,b]` or `{"min_inclusive":a,"max_inclusive":b}`).

Validation rules worth knowing:
- If min major > 64 and `supported_formats` is present, the pack fails with "key supported_formats is deprecated starting from pack format 65. Remove supported_formats".
- If min major <= 64 (the pack also targets old versions), it needs `supported_formats` whose min equals `min_format` major, and a `pack_format` inside the range.
- A pack declaring only `pack_format` > 64 fails: "missing mandatory fields min_format and max_format".

Minimal 26.3-only pack:
```json
{
  "pack": {
    "description": "My pack",
    "min_format": [97, 1],
    "max_format": 97
  }
}
```
Pack spanning 1.20.5 (format 32) to 26.3:
```json
{ "pack": { "description": "x", "pack_format": 32, "supported_formats": [32, 64], "min_format": 32, "max_format": 97 } }
```
`pack.png` is the icon at the pack root.

### `overlays` (src: common `server/packs/OverlayMetadataSection.java`)

```json
"overlays": {
  "entries": [
    { "directory": "ov_26_3", "min_format": [97, 0], "max_format": 97 },
    { "directory": "ov_old", "formats": [34, 64], "min_format": 34, "max_format": 64 }
  ]
}
```
- `directory` must match `[-_a-zA-Z0-9.]+`. It is a sibling of `assets/` at the pack root, holding its own `assets/...`.
- Entries take `min_format`/`max_format` and/or legacy `formats`. If any entry's minimum is <= 64, every entry must carry `formats`.
- Applicable overlays are stacked on top of the base pack, in order.

### `filter` (src: common `server/packs/resources/ResourceFilterSection.java`, `util/IdentifierPattern.java`)

```json
"filter": { "block": [ { "namespace": "minecraft", "path": "textures/block/.*_ore\\.png" } ] }
```
- Both fields are optional Java regexes, matched with `Pattern.asPredicate`, so they are **find** matches, not full matches.
- It hides matching files from **lower-priority** packs, including vanilla.

### `language` (src: client `resources/metadata/language/LanguageMetadataSection.java`, `resources/language/LanguageInfo.java`)

```json
"language": { "tlh_aa": { "name": "tlhIngan Hol", "region": "Qo'noS", "bidirectional": false } }
```
- The key is 1-16 chars. `name` and `region` must be non-empty strings. `bidirectional` defaults to false; true means RTL.
- Then ship `assets/<ns>/lang/tlh_aa.json`.

## Folder layout: what exists under `assets/minecraft/` in the 26.3 jar

Top-level entries in `jar .` with file counts:

| Path | Count | Loader / format |
|---|---|---|
| `atlases/*.json` | 12 | Atlas source lists: `banner_patterns`, `blocks`, `celestials`, `chests`, `decorated_pot`, `gui`, `items`, `map_decorations`, `paintings`, `particles`, `shield_patterns`, `shulker_boxes` (src: client `resources/model/sprite/AtlasManager.java`) |
| `blockstates/*.json` | 1288 | `blockstates-and-models.md#blockstates-assetsnsblockstatesblockjson` (src: client `resources/model/BlockStateModelLoader.java`, `renderer/block/dispatch/BlockStateModelDispatcher.java`) |
| `equipment/*.json` | 45 | `equipment-and-textures.md#equipment-assets-assetsnsequipmentidjson` (src: client `resources/model/EquipmentAssetManager.java`, `EquipmentClientInfo.java`) |
| `font/*.json`, `font/include/*.json` | 7 | `fonts-sounds-lang.md#fonts-assetsnsfontidjson` |
| `gpu_warnlist.json` | 1 | `{"renderer":[regex],"version":[regex],"vendor":[regex]}`. Matches trigger the GPU warning. |
| `items/*.json` | 1658 | Item model definitions, `item-model-definitions.md` (src: client `resources/model/ClientItemInfoLoader.java`) |
| `lang/en_us.json`, `lang/deprecated.json` | 2 | `fonts-sounds-lang.md#sounds-assetsnssoundsjson-soundsogg-and-language-files`. All other languages come from the asset index, not the jar. |
| `models/block`, `models/item` | 4192 | `blockstates-and-models.md#block-and-item-models-assetsnsmodelsjson` |
| `particles/*.json` | 115 | `{"textures": ["minecraft:generic_0", ...]}`. Sprite IDs are in the `particles` atlas (`textures/particle/`). |
| `post_effect/*.json` | 5 | `blur`, `creeper`, `entity_outline`, `invert`, `spider`. `shaders.md` |
| `regional_compliancies.json` | 1 | Region-specific play-time warnings |
| `shaders/core`, `shaders/include`, `shaders/post` | 89 | `shaders.md` |
| `texts/` | 4 | `credits.json`, `end.txt`, `postcredits.txt`, `splashes.txt`. `fonts-sounds-lang.md#texts-and-misc` |
| `textures/` | 4182 | Subfolders: `block colormap effect entity environment font gui item map misc mob_effect painting palettes particle trims` |
| `waypoint_style/*.json` | 2 | `fonts-sounds-lang.md#waypoint-styles-assetsnswaypoint_styleidjson` |

Not in the jar, but valid pack content: `sounds.json` and `sounds/**/*.ogg` (vanilla ships these through the asset index), other `lang/*.json`, and `font/unifont.zip` / `.hex`. Mods can add any namespace. The paths are the same under `assets/<modid>/`.

Notable texture subfolders:
- `textures/environment/` holds `clouds.png`, `end_sky.png`, `rain.png`, `snow.png` and `celestial/` (`sun.png`, `end_flash.png`, `moon/`). `celestial/` is stitched into the `celestials` atlas.
- `textures/gui/sprites/` is the GUI atlas (sprite IDs without the prefix, e.g. `minecraft:widget/button`). Also `gui/title/background/panorama_N.png`.
- `textures/palettes/` holds `trim_base.png` and `trim/*.png`.
- `textures/trims/items/*_trim.png` holds item trim overlays. `textures/trims/entity/{humanoid,humanoid_leggings}/*.png` holds entity trims, each with a `palette` mcmeta.
- `textures/entity/equipment/<layer_type>/<asset>.png` holds armor and body textures.
- `textures/colormap/` holds `grass.png`, `foliage.png`, `dry_foliage.png`.

Atlases and their sources (jar `atlases/`):

| Atlas | Sources | Mipmaps |
|---|---|---|
| `blocks` | dir `block` -> prefix `block/`; dir `entity/conduit`; single `entity/bell/bell_body`; single `entity/enchantment/enchanting_table_book` | yes |
| `items` | dir `item` -> prefix `item/`; `paletted_permutations` for item trims | no |
| `gui` | dir `gui/sprites` (prefix `""`); dir `mob_effect` -> prefix `mob_effect/` | no. Only atlas that reads the `gui` mcmeta section. |
| `celestials` | `environment/celestial` | no |
| `particles` | `particle` | no |
| `banner_patterns` | `entity/banner` | no |
| `shield_patterns` | `entity/shield` | no |
| `chests` | `entity/chest` | no |
| `shulker_boxes` | `entity/shulker` | no |
| `decorated_pot` | `entity/decorated_pot` | no |
| `paintings` | `painting` | no |
| `map_decorations` | `map/decorations` | no |

Gotchas:
- There is **no `trims` (armor) atlas** any more.
- Models look a texture up in the **items atlas first, then blocks** (src: client `resources/model/sprite/MaterialBaker.java#bake`). An item model may reference `block/...` textures and a block model may reference `item/...`, provided the sprite was stitched into one of those two atlases.
