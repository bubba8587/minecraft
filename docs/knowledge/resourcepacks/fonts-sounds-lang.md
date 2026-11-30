<!-- dte:A2,A1 -->

# Waypoint styles, fonts, sounds, language files, texts, mod assets

Part of [Resource packs](README.md): scope, sources and the other parts are there.

## Waypoint styles (`assets/<ns>/waypoint_style/<id>.json`)

Used by the locator bar (src: client `resources/WaypointStyle.java`):
- `near_distance`: int, default 128.
- `far_distance`: int, default 332.
- `sprites`: non-empty list.

Each sprite resolves to GUI sprite `hud/locator_bar_dot/<id>`. Example, jar `waypoint_style/bowtie.json`:
```json
{ "near_distance": 64, "sprites": [ "minecraft:bowtie", "minecraft:default_0", "minecraft:default_1", "minecraft:default_2", "minecraft:default_3" ] }
```

## Fonts (`assets/<ns>/font/<id>.json`)

File: `{"providers": [ {type..., "filter": {...}} ]}` (src: client `gui/font/FontManager.java`, `gui/font/providers/*`, `com/mojang/blaze3d/font/SpaceProvider.java`).

`filter` (optional, all providers) is a map of font options to bools: `"uniform"` (Force Unicode font) and `"jp"` (Japanese glyph variants). The provider is used only when every listed option matches.

| `type` | Fields |
|---|---|
| `bitmap` | `file` (texture ID incl. `.png`, under `textures/`); `ascent` (int, required); `height` (int, default 8); `chars` (list of equal-length strings, one per glyph row; `\u0000` = empty) |
| `ttf` | `file` (ID under `font/`, e.g. `minecraft:foo.ttf`); `size` (default 11); `oversample` (default 1); `shift` ([x,y], default [0,0]); `skip` (string or list of strings of codepoints to skip) |
| `space` | `advances`: map codepoint -> float advance |
| `unihex` | `hex_file` (zip of `.hex`, ID under `font/`); `size_overrides`: [{`from`, `to`, `left`, `right`}] |
| `reference` | `id` (another font, e.g. `minecraft:include/default`) |

jar `font/default.json`:
```json
{ "providers": [
  { "type": "reference", "id": "minecraft:include/space" },
  { "type": "reference", "id": "minecraft:include/default", "filter": { "uniform": false } },
  { "type": "reference", "id": "minecraft:include/unifont" } ] }
```
- Vanilla fonts: `default`, `uniform`, `alt` (enchanting), `illageralt`, plus `include/{default,space,unifont}`.
- Text components choose one with `"font": "ns:id"`.

## Sounds (`assets/<ns>/sounds.json`, `sounds/**.ogg`) and language files

### `sounds.json` (src: client `resources/sounds/SoundEventRegistrationSerializer.java`, `Sound.java`)

```json
{ "block.example.chime": {
    "replace": false,
    "subtitle": "subtitles.block.example.chime",
    "sounds": [ "example:block/chime1",
                { "name": "example:block/chime2", "volume": 1.0, "pitch": 1.0, "weight": 1, "stream": false,
                  "preload": false, "attenuation_distance": 16, "type": "file" },
                { "name": "minecraft:block.note_block.bell", "type": "event" } ] } }
```
- Event keys are sound-event IDs within the file's namespace.
- `replace: true` discards lower packs' entries for that event; otherwise lists merge.
- `name` resolves to `sounds/<path>.ogg` when `type` is `file`.
- Ogg Vorbis only. Positional sounds must be **mono**.
- Mods register `SoundEvent`s in Java (`Registries.SOUND_EVENT`); a pack can only add sound files to existing events, or define events that commands play by ID (`/playsound` accepts unregistered IDs).

### Language files

- `lang/<code>.json` is a flat `{ "key": "value" }` map, merged across packs and namespaces; later packs win.
- Placeholders are `%s` and `%1$s`.
- `lang/deprecated.json` (vanilla only) has `{"removed":[keys], "renamed":{old:new}}`. `ClientLanguage` applies it, so renamed keys in old packs keep working (src: common `locale/DeprecatedTranslationsInfo.java`).

## Texts and misc

- `texts/splashes.txt`: one splash per line. Packs replace the whole file (it is not merged).
- `texts/credits.json`: `[{"section": "...", "disciplines": [{"discipline": "...", "titles": [{"title": "...", "names": ["..."]}]}]}]`.
- `texts/end.txt` (the end poem; `PLAYERNAME` is substituted) and `texts/postcredits.txt`.
- `regional_compliancies.json`: `{"KOR": [{"delay": 1440, "period": 60, "title": "<lang key>", "message": "<lang key>"}]}`.
- Panorama: `textures/gui/title/background/panorama_0..5.png`.

## Fabric mods shipping assets

- A mod's `src/main/resources/assets/<modid>/...` is served as a mod resource pack, using every format above. Use your mod ID as the namespace.
- Built-in optional packs: `ResourceLoader.registerBuiltinPack(Identifier id, ModContainer container, PackActivationType type)`, with overloads taking a `Component` display name and/or a sub-path. Content lives in `resources/resourcepacks/<id path>/` (src: fabric-api `fabric-resource-loader-v1/src/main/java/net/fabricmc/fabric/api/resource/v1/ResourceLoader.java`).
- Datagen providers exist for models, blockstates and item definitions (fabric-data-generation-api). See `../toolchain/datagen.md`.
- Do not look for `BlockRenderLayerMap`/`ItemBlockRenderTypes`. Layering is per texture (`blockstates-and-models.md#block-and-item-models-assetsnsmodelsjson`).
