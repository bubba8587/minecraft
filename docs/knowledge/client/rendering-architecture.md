<!-- dte:A2,A1 -->

# Rendering architecture: backends, extraction and submit, manual GPU work

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## Architecture: what changed since 1.21.5

| Era | Change |
|---|---|
| 1.21.5 | `RenderPipeline` (immutable GPU state + shaders + vertex format) replaces `ShaderProgram`/`RenderSystem` state toggling; `GpuDevice`, `RenderPass`, `CommandEncoder`, `GpuBuffer`, `GpuTexture` introduced (Blaze3D abstraction). Core shader `.json` files removed: shaders are referenced from pipelines in code. |
| 1.21.6-1.21.8 | GUI becomes render-state based (`GuiRenderState`, `GuiRenderer#prepare`), 2D `Matrix3x2fStack` for GUI, HUD layers -> Fabric `HudElementRegistry`. |
| 1.21.9-1.21.11 | Entities/block entities/particles extract into render states and **submit** to `SubmitNodeCollector` (feature renderers batch them). `RenderType` split into `RenderType` + `RenderSetup` in `net.minecraft.client.renderer.rendertype`; factories in `RenderTypes`. Gizmos (debug shapes). |
| 26.1 | Unobfuscated; GUI class renamed `GuiGraphicsExtractor`; auto chunk layers from sprite transparency (no `BlockRenderLayerMap`); `FluidModel`; `BlockTintSource`. |
| 26.2 | Backend split: package `com.mojang.renderpearl` with `backend/opengl` and an **optional Vulkan backend**; bind-group layouts on pipelines; raw GL is unsupported. Screen setters move to `Minecraft.gui`. |
| 26.3 | GLFW -> SDL3 windowing/input; `RenderPass#setPipeline` takes a `CompiledRenderPipeline` (`RenderSystem.getCompiledPipeline(pipeline)`); Order-Independent Transparency ("Improved Transparency" option) with `OitPipelineSet`; reversed-Z depth (clear 0.0, compare `GREATER_THAN_OR_EQUAL`). |

Key packages (26.3):
- `com.mojang.renderpearl.api.device` - `GpuDevice` (`RenderSystem.getDevice()`), `GpuBackend`, `DeviceFeatures/Limits`.
- `com.mojang.renderpearl.api.commands` - `CommandEncoder` (`device.createCommandEncoder()`), `RenderPass`, `RenderPassDescriptor`, `GpuFence`.
- `com.mojang.renderpearl.api.pipeline` - `RenderPipeline` (+ `.Builder`, `.Snippet`), `CompiledRenderPipeline`, `BindGroupLayout`, `ColorTargetState`, `BlendFunction`, `DepthStencilState`, `CompareOp`, `PrimitiveTopology`, `PolygonMode`, `ShaderType`.
- `com.mojang.renderpearl.api.buffers` (`GpuBuffer`, `GpuBufferSlice`), `.textures` (`GpuTexture`, `GpuTextureView`, `GpuSampler`), `.vertex` (`VertexFormat`, `VertexFormatElement`).
- `com.mojang.renderpearl.backend.opengl` / `.backend.vulkan` - implementations; never reference directly.
- `com.mojang.blaze3d.systems.RenderSystem` - static glue: `getDevice()`, `getCompiledPipeline(p)`, `getDynamicUniforms()`, `bindDefaultUniforms(pass)`, `getModelViewMatrixCopy()`, `getModelViewStack()`, `getProjectionType()`, `getSequentialBuffer(topology)`, `assertOnRenderThread()`.
- `com.mojang.blaze3d.vertex` - `PoseStack`, `VertexConsumer`, `BufferBuilder`, `DefaultVertexFormat`, `MeshData`.
- `net.minecraft.client.renderer` - `RenderPipelines`, `SubmitNodeCollector`, `StagedVertexBuffer`, `LevelRenderer`, `GameRenderer`, `extract/LevelExtractor`, `state/**` (render states), `feature/**` (feature renderers that consume submits).

Backend selection: `Options#preferredGraphicsBackend()` = `PreferredGraphicsApi.DEFAULT|OPENGL|VULKAN` (`options.txt` key `preferredGraphicsBackend:"vulkan"`). DEFAULT/OPENGL try OpenGL 3.3 core then Vulkan; VULKAN tries Vulkan then OpenGL (src: client `net/minecraft/client/PreferredGraphicsApi.java`). Log line: `Using graphics backend Vulkan, using drivers: ...`. Consequences for mods:
- No `GL11.*`/`GL30.*`/`GlStateManager` calls; no assumptions about GL texture ids. Everything goes through `GpuDevice`/`CommandEncoder`/`RenderPass`.
- Shaders are GLSL `#version 330` source compiled by the game for both backends (frontend `GlslCompiler` -> SPIR-V for Vulkan, src: client `com/mojang/renderpearl/frontend/shaders/`). Uniforms are UBO blocks (`layout(std140) uniform DynamicTransforms {...}`), samplers are named (`Sampler0`), vertex inputs/varyings need explicit `layout(location = N)`, and vanilla shaders use `#extension GL_ARB_separate_shader_objects : require`. Copy a vanilla shader as a template.
- Opening a `RenderPass` while another is open throws `IllegalStateException: Close the existing render pass before performing additional commands` (also triggered by buffer uploads, see `rendering-architecture.md#rules-for-manual-gpu-work`).

## The two phases: extraction and submit/draw

Every frame: (1) **extraction** on the main thread copies game state into render states (`LevelRenderState`, `EntityRenderState`, `BlockEntityRenderState`, `GuiRenderState`, ...); (2) **submit** turns render states into `SubmitNode`s in a `SubmitNodeCollector`; (3) **draw**: feature renderers batch submits by `RenderType` and record GPU passes. Rules:
- Do world queries only in extract methods (`extractRenderState`, `LevelExtractionEvents`). Submit/draw code must use the render state only.
- Render states are reused between frames/entities: always overwrite every field you read in submit.
- Attach mod data to vanilla render states with `FabricRenderState` (every vanilla render state implements it via mixin): `RenderStateDataKey<T> KEY = RenderStateDataKey.create(() -> "modid:foo")`; `state.setData(KEY, value)` in extraction, `state.getData(KEY)` / `getDataOrDefault` when submitting. (src: fapi:fabric-rendering-v1 `FabricRenderState.java`, `RenderStateDataKey.java`)
- Render-state caches can be invalidated with `InvalidateRenderStateCallback.EVENT` (fires when Fabric invalidates cached extracted state, e.g. resource reload).

## Rules for manual GPU work

- Uploading/copying buffers or textures (`StagedVertexBuffer.upload`, `CommandEncoder.writeToBuffer`, `copyToBuffer`, `writeToTexture`) is illegal while any `RenderPass` is open.
- Always `try (RenderPass pass = ...)`; leaving a pass open breaks the frame.
- Use `RenderSystem.getDevice()` only after the client started (not in `onInitializeClient`).
- Check `RenderSystem.isOnRenderThread()`; GPU calls only on the render thread.
- Prefer submits over manual passes: they work with OIT, entity outlines, Iris and Sodium.
