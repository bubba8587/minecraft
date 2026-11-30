<!-- dte:A2,A1 -->

# Sodium and Iris compatibility (26.3)

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

Current builds (Modrinth API, 2026-11-14): Sodium `mc26.3-0.9.3-beta.5-fabric` (2026-11-12), Iris `1.11.7+26.3-fabric` (2026-09-30). Sodium's dev-branch `fabric.mod.json` (2026-11-13) declares `breaks: {"iris": "<=1.12.0", "fabric-api": "<0.145.1", ...}`, i.e. the next Sodium will need a newer Iris; always check pairings on Modrinth.

Sodium (`net.caffeinemc.mods.sodium.api.*`, Maven `https://maven.caffeinemc.net/releases`):
- Sodium **implements FRAPI** (`"fabric-renderer-api-v1:contains_renderer": true`, provides `indium`), so models built with Fabric Renderer API / Model Loading API render correctly; Indigo disables itself. Vanilla `BlockStateModel`s and JSON models need nothing special.
- It replaces chunk meshing: mixins into `SectionCompiler`, `ModelBlockRenderer`, `LevelRenderer` terrain paths will not run. Use FRAPI/model-loading hooks or `LevelRenderEvents` instead.
- It replaces the Video Settings screen: add options with Sodium's config API (`ConfigEntryPoint`, see `USAGE.md` in its repo), not by mixing into `VideoSettingsScreen`.
- Animated sprites used in custom rendering that bypasses vanilla helpers: call `SpriteUtil.INSTANCE.markSpriteActive(sprite)` each frame, otherwise the animation may freeze.
- Block entity culling hook: `BlockEntityRenderHandler.instance().addRenderPredicate(type, predicate)`.
- Do not assume `BufferBuilder`/vertex layout internals of terrain; Sodium uses its own vertex formats (`VertexFormatRegistry`, `VertexBufferWriter` for fast writes).
Iris (`net.irisshaders.iris.api.v0.IrisApi.getInstance()`):
- Custom shaders/pipelines are **ignored or broken when a shader pack is active** (Iris docs `docs/development/compatibility/core-shaders.md`): prefer vanilla `RenderTypes`/pipelines; provide fallbacks.
- `isShaderPackInUse()`, `isRenderingShadowPass()`, `assignPipeline(RenderPipeline, IrisProgram)` (API v0.3) to tell Iris which gbuffers program should replace your custom pipeline (`IrisProgram.BASIC, TEXTURED, TERRAIN_*, TRANSLUCENT, ENTITIES, ENTITIES_TRANSLUCENT, BLOCK, PARTICLES, LINES, ...`), `assignPipelineShadow(...)`, `registerShadowRenderCallback(...)` (API v0.4), `isReverseZDuringShaders()`. Compile against Iris with `compileOnly "maven.modrinth:iris:<version>"` and guard calls with `FabricLoader.getInstance().isModLoaded("iris")`. (src: Iris branch `26.3`, `common/src/api/java/net/irisshaders/iris/api/v0/IrisApi.java`)
General compatibility checklist:
1. Submit geometry through `SubmitNodeCollector`/`RenderTypes`; avoid manual `RenderPass`es unless needed.
2. Never call GL directly (Vulkan backend exists; also Iris/Sodium state).
3. Put world-query code in extraction; render from render state (Sodium/Iris may extract on different schedules, shadow pass renders twice).
4. Use Fabric events (`LevelRenderEvents`, `HudElementRegistry`, `ScreenEvents`) rather than mixins into `LevelRenderer`/`GameRenderer`/`Gui`.
5. Use FRAPI or vanilla JSON for block models; chunk-meshing mixins break under Sodium.
