<!-- dte:A2,A1 -->
# Client-side Fabric modding on Minecraft 26.4

Scope: everything that runs only on the physical client (entrypoint, events, input, commands, HUD, GUI, sounds, toasts, chat), plus links to the rendering, model and client-gametest files. Verified 2026-11-14 against Minecraft 26.3 decompiled sources (`/tmp/claude-0/mcsrc/client`, `.../common`), Fabric API 0.166.2+26.3 sources (branch 26.3) and a compiled + headlessly executed scratch mod (Loom 1.19.4, Loader 0.20.1, Java 25). The 26.4 API changes ([porting-26x/to-26-4.md](../porting-26x/to-26-4.md): GUI extraction signatures, `GuiPipeline`, client registries) are folded into these files, checked against decompiled 26.4 (`build/mcsrc/26.4/client`).

Source shorthands: `client` = `/tmp/claude-0/mcsrc/client/`, `common` = `/tmp/claude-0/mcsrc/common/`, `fapi:<module>` = `/tmp/claude-0/mcsrc/fabric-api/<module>/src/...`, `assets` = `/tmp/claude-0/mcsrc/vanilla-jar/assets/minecraft/`.

## Parts

### Core client APIs

- [entrypoint-and-events.md](entrypoint-and-events.md): Project layout and the client entrypoint; client lifecycle and tick events.
- [input-and-commands.md](input-and-commands.md): Key mappings (fabric-key-mapping-api-v1) and client commands.
- [hud-and-drawing.md](hud-and-drawing.md): The HUD (fabric-rendering-v1 `hud` package) and drawing with `GuiGraphicsExtractor` in HUD, screens and widgets.
- [screens.md](screens.md): Screens and widgets, adding to and listening on vanilla screens, container (menu) screens.
- [sounds-toasts-options.md](sounds-toasts-options.md): Client sounds; toasts, chat, overlay messages, titles; client-side data and options.

### Rendering

Scope: GPU abstraction (OpenGL/Vulkan), extraction/submit model, RenderPipeline/RenderType/shaders, level render events, debug drawing, entity/block-entity renderers, model layers, special item renderers, particles, tints, chunk layers, fluids, Sodium/Iris. Verified 2026-11-14 against 26.3 decompiled source + Fabric API 26.3 branch; every snippet marked **(ran)** was compiled and executed in a headless client gametest (Vulkan/lavapipe backend) and visually confirmed in screenshots.

Source shorthands: `client` = `/tmp/claude-0/mcsrc/client/`, `fapi:<module>` = `/tmp/claude-0/mcsrc/fabric-api/<module>/src/...`, `assets` = `/tmp/claude-0/mcsrc/vanilla-jar/assets/minecraft/`.

- [rendering-architecture.md](rendering-architecture.md): What changed since 1.21.5 (OpenGL and Vulkan backends), the extraction and submit/draw phases, rules for manual GPU work.
- [rendering-pipelines-shaders.md](rendering-pipelines-shaders.md): Vanilla and custom RenderTypes, custom RenderPipelines with your own shader, drawing with a custom pipeline yourself.
- [rendering-level-events-gizmos.md](rendering-level-events-gizmos.md): Level (world) render events (`LevelRenderEvents`) and Gizmos, the simplest way to draw lines and boxes.
- [rendering-entities-items.md](rendering-entities-items.md): Entity renderers, render states and models, block entity renderers, model layers; item rendering outside the GUI and special item renderers.
- [rendering-terrain-tints-particles.md](rendering-terrain-tints-particles.md): Chunk render layers (solid / cutout / translucent), block and item tints, particles, fluid rendering, texture atlases and sprite sources.
- [rendering-sodium-iris.md](rendering-sodium-iris.md): Sodium and Iris compatibility on 26.3.

### Models

Scope: resource-pack model formats as parsed by the 26.3 client, and Fabric's model APIs (`fabric-model-loading-api-v1` 8.1.1, `fabric-renderer-api-v1` 17.0.19, Indigo 9.1.27). Verified 2026-11-14 against 26.3 decompiled source (`/tmp/claude-0/mcsrc/client`), vanilla assets (`/tmp/claude-0/mcsrc/vanilla-jar/assets/minecraft`), Fabric API 26.3 sources and testmods.

Source shorthands: `client` = `/tmp/claude-0/mcsrc/client/`, `assets` = `/tmp/claude-0/mcsrc/vanilla-jar/assets/minecraft/`, `fapi:<module>` = `/tmp/claude-0/mcsrc/fabric-api/<module>/src/...`.

- [models-json.md](models-json.md): What changed since 1.21.x, blockstate files, block/item model JSON, item model definitions, runtime access to baked models.
- [model-loading-api.md](model-loading-api.md): Fabric Model Loading API: plugins, custom JSON model formats, custom blockstate model types, Fabric Renderer API (FRAPI) meshes.

### Client game tests

- [gametest.md](gametest.md): `fabric-client-gametest-api-v1`: build setup, writing a test, the API, running headless (verified recipe).

## The ten things that will bite you (1.21.x -> 26.3)

1. **Mojang names everywhere; Yarn is dead.** `DrawContext` -> `GuiGraphicsExtractor`, `MatrixStack` -> `PoseStack`, `RenderLayer` -> `RenderType` (now in `net.minecraft.client.renderer.rendertype`), `KeyBinding` -> `KeyMapping`, `Identifier` *is* the Mojang name now (`net.minecraft.resources.Identifier`, created with `Identifier.fromNamespaceAndPath(ns, path)` / `Identifier.withDefaultNamespace(path)` / `Identifier.parse("ns:path")`).
2. **GUI drawing is "extraction", and most methods were renamed.** `GuiGraphics` no longer exists: the class is `net.minecraft.client.gui.GuiGraphicsExtractor`. `drawString` -> `text`, `drawCenteredString` -> `centeredText`, `renderItem` -> `item`, `renderItemDecorations` -> `itemDecorations`, `renderTooltip` -> `setTooltipForNextFrame`. `Screen#render` -> `Screen#extractRenderState`, `renderBackground` -> `extractBackground`, `AbstractWidget#renderWidget` -> `extractWidgetRenderState`. 26.4: these take only the `GuiGraphicsExtractor` (mouse from `graphics.mouseX()`/`mouseY()`), and the texture pipeline is `GuiPipeline.TEXTURED` (was `RenderPipelines.GUI_TEXTURED`; `RenderPipelines` moved to `client.renderer.pipeline`). (src: client `net/minecraft/client/gui/GuiGraphicsExtractor.java`, `gui/screens/Screen.java`)
3. **Screen/HUD moved off `Minecraft`** (26.2): `Minecraft.getInstance().setScreen(s)` -> `Minecraft.getInstance().gui.setScreen(s)`; current screen `mc.gui.screen()`; toasts `mc.gui.toastManager()`; HUD object `mc.gui.hud` (class `net.minecraft.client.gui.Hud`), chat `mc.gui.hud.getChat()`. (src: client `gui/Gui.java`, `gui/Hud.java`)
4. **GLFW is gone, SDL3 replaced it (26.3).** Key codes in `InputConstants.KEY_*` are now **SDL scancodes** (e.g. `KEY_A = 4`, `KEY_0 = 39`), mouse buttons are `MOUSE_BUTTON_LEFT = 1`, `MIDDLE = 2`, `RIGHT = 3`. Never hardcode GLFW numbers; use `InputConstants` or `org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_*`. (src: client `com/mojang/blaze3d/platform/InputConstants.java`)
5. **Rendering backend is abstracted ("renderpearl") with OpenGL and Vulkan backends.** No raw GL calls. GPU API lives in `com.mojang.renderpearl.api.*` (`GpuDevice`, `RenderPass`, `RenderPipeline`, `GpuTexture`...). Default order: try OpenGL, fall back to Vulkan (or the reverse if the user picks Vulkan in Video Settings -> Graphics API). See `README.md#rendering`.
6. **Render-state extraction everywhere.** Entity, block entity, HUD, GUI, level rendering: first copy data into a `*RenderState` ("extract"), then "submit" to a `SubmitNodeCollector`. Never read the `Level`/entity from the submit/draw phase.
7. **Renderer registries are vanilla now.** `EntityRendererRegistry` / `BlockEntityRendererRegistry` (Fabric) are `@Deprecated`; call vanilla `EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, provider)` / `BlockEntityRenderers.register((WritableRegistry<...>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, type, provider)` (26.4 signatures; made public by Fabric's transitive access wideners). Code-driven item model types, tints and properties register into `BuiltInClientRegistries` too (the `ID_MAPPER`s are gone in 26.4). `EntityModelLayerRegistry` -> `ModelLayerRegistry`, `ColorProviderRegistry` -> `BlockColorRegistry`, `HudRenderCallback` removed -> `HudElementRegistry`, `WorldRenderEvents` -> `LevelRenderEvents` + `LevelExtractionEvents`.
8. **`BlockRenderLayerMap` is gone.** Chunk layer (solid/cutout/translucent) is computed per quad from the sprite's pixels; force translucency in the model JSON with `{"sprite": "...", "force_translucent": true}`. See `rendering-terrain-tints-particles.md#chunk-terrain-render-layers-solid--cutout--translucent`.
9. **`PoseStack#mulPose(Quaternionf)` no longer exists** (only `mulPose(Matrix4fc)` / `mulPose(Transformation)`). Use `poseStack.rotate(Axis.YP.rotationDegrees(45))` or `poseStack.rotateDegrees(Axis.YP, 45)`. The fabric-docs BER example that calls `mulPose(Axis.XP.rotationDegrees(90))` does not compile on 26.3. (src: client `com/mojang/blaze3d/vertex/PoseStack.java`)
10. **Text colors are ARGB; alpha 0 = invisible.** `graphics.text(font, "x", x, y, 0xFFFFFF)` draws nothing (it checks `ARGB.alpha(color) != 0`). Use `0xFFFFFFFF` / `CommonColors.WHITE`. `text(font, str, x, y, color)` defaults to **drop shadow = true**.

Also: Java 25 unnamed lambda params (`_`) are used throughout Fabric API sources; `EntityType.COW` is now `EntityTypes.COW`; dye-colored block families are `ColorCollection`s (`Blocks.WOOL.white()`, `Blocks.STAINED_GLASS.red()`, there is no `Blocks.WHITE_WOOL`).

## Where to look

- Vanilla GUI: client `net/minecraft/client/gui/{GuiGraphicsExtractor,Gui,Hud}.java`, `gui/screens/**`, `gui/components/**`, `gui/render/GuiRenderer.java`, `gui/render/pip/*`.
- Input: client `com/mojang/blaze3d/platform/{InputConstants,Window,TextInputManager}.java`, `net/minecraft/client/{KeyMapping,ToggleKeyMapping,KeyboardHandler,MouseHandler}.java`, `input/*Event.java`.
- Fabric testmods (best examples): `fapi:*/src/testmodClient/java/**` - rendering (HUD, tooltip, level render events, PiP, armor), screen, key mapping, command, sound, particles, fluids, model loading, renderer.
- Fabric porting notes: https://fabricmc.net/2026/03/14/261.html, .../2026/06/15/262.html, .../2026/09/15/263.html; rename tables in `fabric-docs/versions/26.1.2/develop/porting/fabric-api.md`.
- fabric-docs `develop/rendering/*` and `reference/latest` are written against 26.2: several snippets do **not** compile on 26.3 (`PoseStack#mulPose(Quaternionf)`, `singleplayer.getClientLevel().waitForChunksRender()`, 10-arg `submitModel(...)`, drawing a `RenderPass` from `AFTER_TRANSLUCENT_TERRAIN`). Treat them as hints, verify against source.

## Where to look: rendering

- client `com/mojang/renderpearl/**` (device, passes, pipelines, GL and Vulkan backends), `com/mojang/blaze3d/systems/RenderSystem.java`, `com/mojang/blaze3d/vertex/*`.
- client `net/minecraft/client/renderer/{RenderPipelines,BindGroupLayouts,LevelRenderer,GameRenderer,StagedVertexBuffer,SubmitNodeCollector,OrderedSubmitNodeCollector,SubmitNodeCollection}.java`, `rendertype/*`, `feature/*`, `extract/LevelExtractor.java`, `state/**`, `entity/**`, `blockentity/**`, `special/*`, `item/*`, `oit/*`.
- assets `shaders/core/*.vsh|fsh`, `shaders/include/*.glsl`, `post_effect/*.json`.
- fapi:fabric-rendering-v1 testmodClient (`LevelRenderEventsTests`, `FeatureRendererTest`, `ArmorRenderingTests`, `gui/*`, `SpecialBlockRendererTest`, `AtlasTests`, `CustomSpriteSourcesTest`), fapi:fabric-particles-v1 testmodClient, fapi:fabric-rendering-fluids-v1 testmodClient.
- fabric-docs `develop/rendering/world.md`, `develop/blocks/block-entity-renderer.md`, `develop/entities/*` (26.2-era; see compile gotchas above).

## Where to look: models

- client `resources/model/**` (loading/baking: `ModelBakery`, `ModelManager`, `ModelDiscovery`, `cuboid/*`, `sprite/{Material,SpriteId,TextureSlots,AtlasManager}`), `renderer/block/dispatch/**`, `renderer/item/**`, `renderer/special/**`.
- assets `blockstates/`, `models/block/`, `models/item/`, `items/`, `atlases/`, `equipment/`.
- fapi:fabric-model-loading-api-v1 and fapi:fabric-renderer-api-v1 testmodClient (Java + `resources/assets/*-testmod/{blockstates,models,items}`).
