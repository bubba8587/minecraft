<!-- dte:A2,A1 -->

# RenderPipeline, RenderType, shaders

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## Pick a vanilla RenderType first

`net.minecraft.client.renderer.rendertype.RenderTypes` factories (src: client `renderer/rendertype/RenderTypes.java`): `entitySolid(tex)`, `entityCutout(tex)`, `entityCutoutCull(tex)`, `entityCutoutZOffset(tex)`, `entityTranslucent(tex)`, `entityTranslucentCull(tex)`, `entityTranslucentEmissive(tex)`, `eyes(tex)`, `itemCutout/itemTranslucent(tex)`, `armorCutoutNoCull(tex)`, `entityShadow(tex)`, `beaconBeam(tex, translucent)`, `energySwirl(tex, u, v)`, `text(tex)`, `textSeeThrough(tex)`, `lines()`, `linesTranslucent()`, `linesDepthBias()`, `secondaryBlockOutline()`, `debugFilledBox()`, `debugQuads()`, `debugTriangleFan()`, `debugPoint()`, `leash()`, `lightning()`, `endPortal()`, `crumbling(tex)`, `outline(tex)`, `solidMovingBlock()/cutoutMovingBlock()/translucentMovingBlock()`. A model picks its default via `model.renderType(texture)` (EntityModel default = `RenderTypes::entityCutout`).
- `RenderTypes.lines()` uses vertex format `POSITION_COLOR_NORMAL_LINE_WIDTH`: every vertex needs `.setColor(argb).setNormal(pose, nx, ny, nz).setLineWidth(px)`. **(ran)**
- `RenderTypes.debugFilledBox()` = `POSITION_COLOR` QUADS, translucent, depth-tested. **(ran)**

## Custom RenderType (vanilla pipeline + own texture/settings)

```java
// 26.4 form (vanilla RenderTypes.ENTITY_TRANSLUCENT): the builder takes a pipeline per OIT stage
RenderType MY_TYPE = RenderType.create("modid_glow", RenderSetup.builder(
            stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT, stage)))
        .withTexture("Sampler0", Identifier.fromNamespaceAndPath("modid", "textures/entity/glow.png"))
        .useLightmap().useOverlay()
        .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
        .sortOnUpload()
        .createRenderSetup());
```
`RenderSetup.RenderSetupBuilder` (src: client `renderer/rendertype/RenderSetup.java`): `withTexture(samplerName, id[, Supplier<GpuSampler>])`, `useLightmap()`, `useOverlay()`, `affectsCrumbling()`, `sortOnUpload()`, `setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING|...)`, `setTextureTransform(...)`, `setOutline(OutlineProperty.NONE|AFFECTS_OUTLINE|IS_OUTLINE)`, `setOitPipelines(OitPipelineSet)`, `withForcedSolidModelPhase()`. Sizes: `RenderType.BIG_BUFFER_SIZE`, `SMALL_BUFFER_SIZE`, `TRANSIENT_BUFFER_SIZE`.
- Gotcha (from source, not run): when the user enables Video Settings -> Improved Transparency (OIT), translucent (blending) custom geometry is routed through OIT and `PreparedRenderType#drawFromBufferOit` throws `"Render type X does not have OIT pipelines set up."` if the RenderType has no `setOitPipelines(...)`. Vanilla translucent types all set one (e.g. `.setOitPipelines(RenderPipelines.OIT_DEBUG_FILLED_BOX)`). For custom translucent types either reuse a vanilla `OitPipelineSet` matching your vertex format or build one with `OitPipelineSet.builder(suffix, RenderPipeline.builder(snippet))` and `RenderPipelines.register(oitSet)`; test with the option on. UNVERIFIED at runtime.

## Custom RenderPipeline (+ own shader)  **(ran on 26.3; stale on 26.4)**

**26.4 reworked pipelines; this section and "Drawing with a custom pipeline yourself" below are the 26.3 recipe and have not been re-run.** What changed (src: client `renderer/pipeline/RenderPipelines.java`, `renderer/rendertype/RenderSetup.java`, `com/mojang/blaze3d/pipeline/RenderPipeline.java`): `RenderPipelines` moved to `net.minecraft.client.renderer.pipeline`; there is no `RenderPipelines.register` and no per-type pipeline constants or `*_SNIPPET`s beyond `GLOBALS`, `MATRICES_FOG`, `OIT*`, `GLINT`, `IMPROVED_FOG`, `CLOUDS_IN_FOG`, `OUTLINE`, `ANIMATE_SPRITE`. Vanilla builds pipelines on demand per parameters and OIT stage (`RenderPipelines.entity(EntityParameters)`, `debugPrimitive(...)`, `dynamicPipeline(params, id, supplier)` + `finishDynamicPipeline(builder, name, supportsOit, oitStage, nonOitSetup)`), or registers a fixed one for precompilation with `RenderPipelines.precompiled(pipeline, RenderPassLayout...)` (access-widened by Fabric; throws if called after startup). A `RenderSetup` takes `builder(Function<OitStage, RenderPipeline>)` or `nonOitBuilder(pipeline)`. Rebuild the recipe from vanilla's `debugPrimitive` and `RenderTypes.DEBUG_FILLED_BOX` before relying on it.

```java
public static final RenderPipeline THROUGH_WALLS = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)          // inherits shaders, format, blend, bind groups
                .withLocation(Identifier.fromNamespaceAndPath("modid", "pipeline/through_walls"))
                .withVertexShader(Identifier.fromNamespaceAndPath("modid", "core/demo"))   // assets/modid/shaders/core/demo.vsh
                .withFragmentShader(Identifier.fromNamespaceAndPath("modid", "core/demo")) // assets/modid/shaders/core/demo.fsh
                .withDepthStencilState(Optional.empty())                      // no depth test -> visible through walls
                .build());
```
- `RenderPipelines.register(...)` / `registerOptional(...)` and all `*_SNIPPET` fields are private in vanilla and made **public by `fabric-transitive-access-wideners-v1`** (comments "Access widened by fabric-transitive-access-wideners-v1" in the decompiled source). They work only with Fabric API present.
- Register in a static field initialized during client init (before the first resource reload): `ShaderManager` compiles `RenderPipelines.requiredPipelines()` on reload; `RenderSystem.getCompiledPipeline(p)` throws `"Failed to find or load pipeline <loc>"` for pipelines never registered.
- Builder (src: client `com/mojang/blaze3d/pipeline/RenderPipeline.java` in 26.4): `withLocation`, `withVertexShader/withFragmentShader(String|Identifier)`, `withShaderDefine(key[, int|float])`, `withBindGroupLayout(BindGroupLayouts.X)`, `withPolygonMode`, `withCull(bool)`, `withColorTargetState([index,] ColorTargetState)` (e.g. `new ColorTargetState(BlendFunction.TRANSLUCENT)`, `ColorTargetState.DEFAULT`), `withDepthStencilState(DepthStencilState | Optional)` (`new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, writeDepth)`, `DepthStencilState.DEFAULT`), `withVertexBinding(0, DefaultVertexFormat.X)`, `withPrimitiveTopology(PrimitiveTopology.QUADS|TRIANGLES|LINES|TRIANGLE_FAN|...)`, `withPushConstantSize`, `withSnippet`, `build()` / `buildSnippet()`.
- Useful vanilla snippets on 26.3 (`RenderPipelines.*_SNIPPET`; most are gone in 26.4, see above): `GLOBALS`, `MATRICES_FOG`, `MATRICES_FOG_LIGHT_DIR`, `GENERIC_BLOCKS`, `BLOCK`, `TERRAIN`, `ENTITY`, `ENTITY_EMISSIVE`, `EYES`, `ITEM`, `TEXT`, `WORLD_TEXT`, `LINES`, `DEBUG_FILLED`, `PARTICLE`, `GUI`, `GUI_TEXTURED`, `GUI_TEXT`, `OUTLINE`, `CLOUDS`, `END_PORTAL`, `BEACON_BEAM`, plus `OIT_*` variants.
- Bind group layouts (`net.minecraft.client.renderer.BindGroupLayouts`): `GLOBALS`, `PROJECTION`, `DYNAMIC_TRANSFORMS`, `FOG`, `LIGHTING`, `SAMPLER0/1/2` and combos, `CHUNK_SECTION`, `TERRAIN_INFO`, `LIGHTMAP_INFO`, ... Uniform block names in GLSL must match (`Projection`, `DynamicTransforms`, `Fog`, `Globals`, `Lighting`).
- Shader files: `assets/<ns>/shaders/<path>.vsh` and `.fsh`; the id passed to `withVertexShader` is `<ns>:<path>` without extension. Includes: `#include <minecraft:dynamictransforms.glsl>` -> `assets/minecraft/shaders/include/dynamictransforms.glsl`; your own includes go in `assets/<ns>/shaders/include/*.glsl`. Post-effect chains: `assets/<ns>/post_effect/*.json`. There are no core-shader `.json` program files any more.
- Depth is reversed-Z: clear value 0.0, "closer" = greater. Vanilla depth compare is `GREATER_THAN_OR_EQUAL`; use the same when defining depth-tested pipelines.
- `FabricRenderPipeline` extension: `((FabricRenderPipeline.Builder) builder).withUsePipelineDrawModeForGui(true)` lets a GUI pipeline draw non-QUADS topologies (see fapi:fabric-rendering-v1 testmodClient `gui/GuiRendererNonQuadsTest.java`).

## Drawing with a custom pipeline yourself  **(ran)**

Two choices:
1. **Preferred:** wrap the pipeline in a `RenderType` (3.2 with your pipeline) and submit geometry through `submitCustomGeometry` in a level render event (`rendering-level-events-gizmos.md#level-world-render-events-fabric-rendering-v1-level-package`). The feature system handles buffers, uniforms, sorting.
2. **Manual pass** (custom depth/target handling), adapted from fabric-docs `CustomRenderPipeline.java` and fixed for 26.3. It must run where **no render pass is open**: `LevelRenderEvents.AFTER_RENDER_PASS` (or `BEFORE_RENDER_PASS`). Running it in `AFTER_TRANSLUCENT_TERRAIN` (as fabric-docs does) crashes on 26.3 with `IllegalStateException: Close the existing render pass before performing additional commands` from `StagedVertexBuffer.upload()`.
```java
private static final StagedVertexBuffer STAGED = new StagedVertexBuffer(() -> "modid waypoint", RenderType.SMALL_BUFFER_SIZE);

LevelRenderEvents.AFTER_RENDER_PASS.register(context -> {
    Vec3 cam = context.levelState().cameraRenderState.pos;
    VertexFormat format = THROUGH_WALLS.getVertexFormatBinding(0);
    PrimitiveTopology topo = THROUGH_WALLS.getPrimitiveTopology();
    StagedVertexBuffer.Draw draw = STAGED.appendDraw(format, topo,
            topo == PrimitiveTopology.QUADS ? RenderSystem.getProjectionType().vertexSorting() : null);
    Matrix4f m = new Matrix4f().translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
    VertexConsumer vc = STAGED.getVertexBuilder(draw);
    vc.addVertex(m, x, y, z).setColor(0x80FF00FF); // ... 4 vertices per quad
    STAGED.upload();
    StagedVertexBuffer.ExecuteInfo info = STAGED.getExecuteInfo(draw);
    if (info != null) {
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy());
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "modid through walls", target.getColorTextureView(), Optional.empty(),
                target.getDepthTextureView(), OptionalDouble.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(THROUGH_WALLS));   // NOT pass.setPipeline(THROUGH_WALLS)
            RenderSystem.bindDefaultUniforms(pass);                              // Projection, Fog, Globals, Lighting
            pass.setUniform("DynamicTransforms", transforms);
            // textured: pass.setUniform("Sampler0", textureView, sampler);
            pass.setVertexBuffer(0, info.vertexBuffer().slice());
            pass.setIndexBuffer(info.indexBuffer(), info.indexType());
            pass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0);
        }
    }
    STAGED.endFrame();
});
// close STAGED when GameRenderer closes (fabric-docs uses a mixin on GameRenderer#close at RETURN).
```
`DynamicGpuData#writeTransform(Matrix4f modelView[, Vector4f colorModulator][, Vector3f modelOffset, Matrix4f textureMatrix])`. `RenderPass` methods: `setPipeline(CompiledRenderPipeline)`, `setUniform(name, GpuBuffer|GpuBufferSlice)`, `setUniform(name, GpuTextureView, GpuSampler)`, `setVertexBuffer`, `setIndexBuffer`, `drawIndexed`, `draw`, `enableScissor`, `pushDebugGroup/popDebugGroup`. (src: client `com/mojang/renderpearl/api/commands/RenderPass.java`, `CommandEncoder.java`)
