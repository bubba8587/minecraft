<!-- dte:A2,A1 -->

# Shaders

Part of [Resource packs](README.md): scope, sources and the other parts are there.

## What a resource pack can still override

Pipelines are Java objects (`RenderPipeline`, built in client `net/minecraft/client/renderer/pipeline/RenderPipelines.java` (26.4; on demand per parameters and OIT stage)). They fix blend state, depth state, vertex format, bind-group layouts (uniform and sampler names) and shader **defines**. A pack cannot change any of that.

A pack **can** replace the GLSL source a pipeline references:
- `withVertexShader("core/terrain")` -> `assets/minecraft/shaders/core/terrain.vsh`;
- fragment -> `.fsh`;
- includes -> `shaders/include/*.glsl`.

The loader collects every file under `shaders/` ending `.vsh`/`.fsh` keyed by `ns:path-without-extension`, plus `shaders/include/**.glsl` (src: client `renderer/ShaderManager.java#loadConfigs`). A failed compile falls back or crashes, depending on whether the pipeline is required or optional. 26.4 also changed terrain vertex packing (`terrain.vsh` reads a texel buffer) and OIT now uses subpasses: core-shader overrides from 26.3 break (list checked against the 26.4 jar).

The jar has these core shaders:
- `block`, `terrain`, `entity`, `item`, `particle`, `text`, `glint`, `gui`, `clouds`, `sky`, `sky_occluder`, `stars`, `panorama`, `lightmap`, `world_border`, `debug_point`;
- `position*` variants, `screentriangle` (26.4; was `screenquad`);
- `blit_screen`, `blit_clouds`, `blit_depth_bounds`, `integrate_depth`;
- `animate_sprite*`;
- `oit_composite`, `oit_depth_bounds_cull`;
- `rendertype_{beacon_beam,crumbling,end_portal,entity_shadow,leash,lightning,lines,outline,water_mask}`.

Includes: `animation_sprite chunksection dynamictransforms fog fullscreen_triangle globals light matrix oit oit_add_transmittance oit_common oit_depth_bounds oit_depth_sample oit_sample projection sample_lightmap terrainglobals texture_sampling`. Post shaders: `bits blit box_blur color_convolve entity_outline_box_blur entity_sobel invert rotscale spiderclip`.

## GLSL rules in 26.3 (shaderc path)

Source: client `com/mojang/blaze3d/pipeline/GlslCompiler.java` (26.4; was `renderpearl/frontend/shaders`), `com/mojang/renderpearl/backend/opengl/GlPipelineRecompiler.java`.

Compilation path:
- Source goes through `shaderc_compile_into_spv` with target env Vulkan 1.2, `auto_bind_uniforms`, and the pipeline defines added as macros.
- The OpenGL backend converts SPIR-V back to GLSL 330 with SPIRV-Cross. Vulkan consumes the SPIR-V directly.

Header and includes:
- Header used by every vanilla shader:
  ```glsl
  #version 330
  #extension GL_ARB_separate_shader_objects : require
  ```
- Includes are `#include <minecraft:fog.glsl>` (an Identifier, resolved to `shaders/include/fog.glsl`). Missing or malformed IDs fail the compile. **`#moj_import` no longer works.**
- Shaders used before resource packs load (e.g. `core/position_tex_color`) inline their blocks instead of including (see the comment in the jar file).

Inputs, outputs and built-ins:
- Every `in`/`out` needs `layout(location = N)`. Vertex-to-fragment varyings are linked **by location only**.
- Vertex attribute names must match the vertex format: `Position`, `Color`, `UV0`, `UV1`, `UV2`, `UV3`, `Normal`, `LineWidth`, `ChunkPosition`, `ChunkVisibility` (src: client `DefaultVertexFormat.java`).
- Use Vulkan-style built-ins: `gl_VertexIndex` (see jar `include/fullscreen_triangle.glsl`) and `gl_InstanceIndex`. `RENDERPEARL_INSTANCE_INDEX_INCLUDES_BASE_INSTANCE` tells you which instance-index semantics apply.

Uniforms and samplers:
- Non-opaque uniforms must live in `layout(std140) uniform <Name> { ... };` blocks whose names match the pipeline's bind groups.
- Only samplers can be loose (`uniform sampler2D Sampler0;`).
- Bind-group names (src: client `BindGroupLayouts.java`):
  - uniform blocks: `DynamicTransforms`, `Projection`, `ChunkSection`, `TerrainUniform`, `Fog`, `Globals`, `Lighting`, `CloudInfo`, `LightmapInfo`, `SpriteAnimationInfo`;
  - texel buffer: `CloudFaces`;
  - samplers: `Sampler0`, `Sampler1`, `Sampler2` (lightmap), `InSampler`, `DissolveMaskSampler`, `Sprite`, `CurrentSprite`, `NextSprite`, `GlintSampler`, `DepthBoundsSampler`, `Coeff0..N` (OIT).

Example blocks (jar `shaders/include/globals.glsl`, `dynamictransforms.glsl`):
```glsl
layout(std140) uniform Globals { ivec3 CameraBlockPos; float GlintAlpha; vec3 CameraOffset; float GameTime;
                                 vec2 ScreenSize; int MenuBlurRadius; int UseRgss; };
layout(std140) uniform DynamicTransforms { mat4 ModelViewMat; mat4 TextureMat; vec4 ColorModulator; vec3 ModelOffset; };
```
Block member order is data layout. Copy vanilla blocks exactly; 26.3 reshuffled `Globals` and `DynamicTransforms`.

Defines you will see:
- `ALPHA_CUTOUT`, `MULTIDRAW_TERRAIN`, `IS_GUI`, `IS_SEE_THROUGH`, `IS_GRAYSCALE`;
- OIT: `OIT`, `OIT_DEPTH_BOUNDS`, `OIT_TRANSMITTANCE`, `OIT_ACCUMULATE`, `OIT_ALPHA_ONLY`, `OIT_ADDITIVE`, `OIT_ALWAYS_WRITE_DEPTH`, `OIT_OPAQUE_PARTS_THRESHOLD`, `OIT_WAVELET_RANK`, `OIT_COEFF_COUNT`, `OIT_COEFF_ATTACHMENT_COUNT`;
- backend: `RENDERPEARL_DEPTH_IS_ZERO_TO_ONE`, `RENDERPEARL_EXPLICIT_DEPTH_INVARIANCE`.

Translucent-capable shaders (terrain, entity, item, particle, text, clouds, ...) are compiled several times with different OIT defines and must keep those `#ifdef` branches.

## Post effects (`assets/<ns>/post_effect/<id>.json`; src: client `renderer/PostChainConfig.java`, `PostPass.java`, `UniformValue.java`)

Top level:
- `targets`: map ID -> `{width?, height?, persistent: false, clear_color: 0 (ARGB)}`. An empty `{}` means screen-sized.
- `passes`: list.

Each pass:
- `vertex_shader` and `fragment_shader` (shader IDs, e.g. `minecraft:core/screentriangle`, `minecraft:post/blit`).
- `output` (target ID).
- `inputs`. Each input is either:
  - `{sampler_name, target, use_depth_buffer=false, bilinear=false}`, or
  - `{sampler_name, location (texture ID), width, height, bilinear=false}`.
  
  Sampler names must be unique. **In GLSL the sampler is `<sampler_name>Sampler`** (e.g. `"In"` -> `uniform sampler2D InSampler;`).
- `uniforms`: map from block name to a list of `{name, type, value}`. `type` is one of `int`, `ivec3`, `float`, `vec2`, `vec3`, `vec4`, `matrix4x4`. List order is the std140 member order.

Every pass also gets a `SamplerInfo` block `{ vec2 OutSize; vec2 InSize; }` (more sizes per input).

External targets:
- For `end_of_frame`, `/posteffect`, spectator effects and `blur`, only `minecraft:main` is available.
- `entity_outline` additionally gets `minecraft:entity_outline`.

Fragment example, jar `shaders/post/invert.fsh`:
```glsl
uniform sampler2D InSampler;
layout(location = 0) in vec2 texCoord;
layout(std140) uniform SamplerInfo { vec2 OutSize; vec2 InSize; };
layout(std140) uniform InvertConfig { float InverseAmount; };
layout(location = 0) out vec4 fragColor;
void main(){ vec4 c = texture(InSampler, texCoord); fragColor = vec4(mix(c, 1.0 - c, InverseAmount).rgb, 1.0); }
```
(With the matching `"uniforms": {"InvertConfig": [{"name":"InverseAmount","type":"float","value":0.8}]}` in jar `post_effect/invert.json`.)

Which post effects run (src: client `renderer/GameRenderer.java`):
- `minecraft:end_of_frame` (26.3). Always requested; a pack that ships `post_effect/end_of_frame.json` gets a permanent full-screen effect that runs before the others.
- Player post effects set by `/posteffect add|remove|clear|list <targets> <id>`. Needs permission level 2; the server sends `ClientboundPostEffectsPacket` (src: common `server/commands/PostEffectCommand.java`). This is how a data pack plus resource pack combo triggers custom screen effects.
- Spectating a creeper, spider or enderman gives `creeper`, `spider` or `invert`.
- `blur` is used for the menu background blur and reads `Globals.MenuBlurRadius`.
- `entity_outline` is used for the glowing effect.

There is no `transparency` chain any more (OIT is built in).
