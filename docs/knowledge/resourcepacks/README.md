<!-- dte:A2,A1 -->
# Resource packs, models, shaders (and shader-pack mods) for Minecraft 26.3

Scope: everything under `assets/<ns>/` that a resource pack or a Fabric mod's client resources can supply, the JSON/GLSL formats, how the 26.3 client loads them, plus Iris/Sodium/CTM-style mods and tooling. Verified 2026-11-14 against Minecraft 26.3 (resource pack format **97.1**, `version.json` `pack_version.resource_major=97, resource_minor=1`), the decompiled 26.3 client (`/tmp/claude-0/mcsrc/client`), the vanilla jar assets, Iris branch `26.3` (1.11.7), Sodium `dev` (0.9.3 betas) and Blockbench 5.2.2.

Source shorthand: `client <path>` = `/tmp/claude-0/mcsrc/client/<path>`, `common <path>` = `/tmp/claude-0/mcsrc/common/<path>`, `jar <path>` = `/tmp/claude-0/mcsrc/vanilla-jar/assets/minecraft/<path>`.

## Parts

- [pack-mcmeta-and-layout.md](pack-mcmeta-and-layout.md): `pack.mcmeta` sections (`pack`, `overlays`, `filter`, `language`) and what exists under `assets/minecraft/` in the 26.3 jar.
- [blockstates-and-models.md](blockstates-and-models.md): Blockstate variants and multipart, built-in models a pack cannot replace, block and item model JSON.
- [item-model-definitions.md](item-model-definitions.md): Item model definitions (`assets/<ns>/items/`): model types, `condition`/`select`/`range_dispatch` properties, special models, tint sources, mod-added types.
- [equipment-and-textures.md](equipment-and-textures.md): Equipment assets, textures and `.png.mcmeta`, atlas source types.
- [fonts-sounds-lang.md](fonts-sounds-lang.md): Waypoint styles, fonts, `sounds.json`, language files, texts, and Fabric mods shipping assets.
- [shaders.md](shaders.md): Shaders: what a resource pack can still override, GLSL rules in 26.3, post effects.
- [shader-packs-and-mod-features.md](shader-packs-and-mod-features.md): Iris and OptiFine shader packs (availability, no Vulkan, format basics, how mod rendering interacts with Iris and Sodium); CTM-style and other mod-added pack features.
- [tooling-and-testing.md](tooling-and-testing.md): Blockbench, textures, the quick test loop.

## The big changes in 1.21.x -> 26.x that will catch you out

| Change | Since | What it means |
|---|---|---|
| `ResourceLocation` is now `net.minecraft.resources.Identifier` (Mojang names) | 1.21.11 | Every codec in this doc uses `Identifier.CODEC`. |
| Render layer comes from the texture's pixels, not from Java | 26.1 | `ItemBlockRenderTypes` no longer exists. A quad goes to SOLID, CUTOUT or TRANSLUCENT according to its sprite's alpha. A texture entry can force translucency: `{"sprite": "...", "force_translucent": true}`. (src: client `resources/model/cuboid/FaceBakery.java`, `renderer/chunk/ChunkSectionLayer.java#byTransparency`) |
| Model texture values must be strings or objects | 26.1 | Non-string values are rejected. |
| `transformation` field on all item-model types | 26.1 | `model`, `special`, `composite`, `condition`, `select`, `range_dispatch` take `transformation` (a matrix or a decomposed object). |
| Beds and signs are ordinary JSON block models | 26.2 | The `bed`, `standing_sign` and `hanging_sign` special models are gone. The `beds` and `signs` atlases were merged into `blocks`. Bed textures are `block/<color>_bed_*`, sign textures are `block/<wood>_sign.png`. |
| Experimental Vulkan backend ("renderpearl") | 26.2 | Options -> Video -> Graphics API: Default / Prefer Vulkan / Prefer OpenGL. `options.txt` key `preferredGraphicsBackend`. (src: client `net/minecraft/client/PreferredGraphicsApi.java`, `com/mojang/renderpearl/**`) |
| Every shader is compiled by **shaderc** to SPIR-V, on OpenGL too | 26.3 | GL gets GLSL 330 back from SPIRV-Cross. Use `#include <ns:file.glsl>`; `#moj_import` is gone. Every `in`/`out` needs `layout(location=N)`. Vertex outputs are matched to fragment inputs **by location only**. Use Vulkan built-ins such as `gl_VertexIndex`. |
| `shade` removed from model elements | 26.3 | Replaced by `shade_direction_override` (a direction). `"shade": false` becomes `"shade_direction_override": "up"`. |
| Element `light_emission` (0-15) | 1.21.x | Still present. Vanilla uses it in `block/cross_emissive.json`. |
| Free element rotation | 1.21.11 (per Blockbench) | `rotation` takes either `axis` + any `angle`, or Euler `x`/`y`/`z`. The 22.5-degree restriction is gone. |
| Order-independent transparency (OIT) replaces "Improved/Fabulous transparency" | 26.3 | `post_effect/transparency.json` and `shaders/post/transparency.fsh` were removed. Added new `oit_*` shaders and includes. Debug toggle F3+X. |
| `post_effect/end_of_frame.json` hook and `/posteffect` command | 26.3 | A pack can now ship an always-on full-screen post effect. Data packs/ops can push post effects to players. |
| Equipment `trim_overrides` | 26.3 | Replaces `trim_palette_replacements`. Entity armor-trim textures are no longer in a `trims` atlas; they are paletted on demand from `textures/trims/entity/...` plus a `palette` mcmeta section. |
| Palette textures moved to `textures/palettes/` | 26.3 | `trim/color_palettes/*` became `palettes/trim/*` and `palettes/trim_base.png`. Palette IDs `<ns>:<path>` resolve to `textures/palettes/<path>.png`. |
| Tint source `minecraft:map_color` removed | 26.3 | The component it read is gone. |
| Text shaders merged | 26.2 / 26.3 | `core/text` uses defines `IS_GUI`, `IS_SEE_THROUGH`, `IS_GRAYSCALE`. `text_background` was removed in 26.3. |
| Pack formats over 64 must use `min_format`/`max_format` | 1.21.9+ | `supported_formats` is an **error** for packs whose minimum is over 64 (see `pack-mcmeta-and-layout.md#packmcmeta`). |

Resource-pack format by version (per minecraft.wiki changelogs): 26.1 = 84.0, 26.2 = 88.0, 26.3 = 97.1, 26.4 = 104.0 (`version.json`). The last integer-only client format was 64 (src: common `net/minecraft/server/packs/metadata/pack/PackFormat.java#lastPreMinorVersion` -> `CLIENT_RESOURCES -> 64`).

## Where to look in the source

- Pack metadata: common `net/minecraft/server/packs/**` (`PackFormat`, `OverlayMetadataSection`, `ResourceFilterSection`), client `resources/metadata/**`.
- Models: client `resources/model/cuboid/*` (JSON model), `resources/model/sprite/*` (`TextureSlots`, `Material`, `MaterialBaker`, `AtlasManager`), `renderer/block/dispatch/**` (blockstates), `renderer/block/BuiltInBlockModels.java`.
- Item definitions: client `renderer/item/**`, `renderer/special/**`, `color/item/**`.
- Atlases and textures: client `renderer/texture/atlas/**`, `renderer/texture/SpriteContents.java`, `MipmapStrategy.java`, `resources/palette/**`.
- Shaders: client `renderer/pipeline/RenderPipelines.java` (26.4), `BindGroupLayouts.java`, `ShaderManager.java`, `PostChain*.java`, `PostPass.java`, `com/mojang/renderpearl/**` (backend abstraction, shaderc/SPIRV-Cross).
- Fonts: client `gui/font/**`, `com/mojang/blaze3d/font/**`.
- Sounds: client `resources/sounds/**`, `sounds/SoundManager.java`.
- Changelogs: minecraft.wiki "Java Edition 26.1/26.2/26.3", sections "Item models", "Shaders", "Textures", "Resource pack", "Texture atlas".
