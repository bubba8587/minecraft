<!-- dte:A2,A1 -->

# Shader packs (Iris) and non-vanilla pack features

Part of [Resource packs](README.md): scope, sources and the other parts are there.

## Shader packs: Iris (and OptiFine)

### Availability for 26.x (checked on Modrinth API, 2026-11-14)

- **Iris** `1.11.7+26.3-fabric` (2026-09-30) and `-neoforge`. 1.11.5/1.11.6 were released on 26.3 launch day.
  - Iris requires Sodium; 1.11.7 declares `mc26.3-0.9.2-fabric` as its dependency.
  - Branches `26.1`, `26.2`, `26.3` exist on github.com/IrisShaders/Iris.
  - The 26.3 build itself uses Loom 1.17.20, Loader 0.19.3 and Fabric API 0.160.5+26.3 (Iris `build.gradle.kts`).
- **Sodium** for 26.3: latest is `mc26.3-0.9.3-beta.5` (2026-11-12); `0.9.2` is the stable release paired with Iris.
- **OptiFine** download page lists up to Minecraft 26.2 (HD U K2 pre-releases). There is no 26.3 build as of this date. UNVERIFIED beyond the page listing.

### Iris cannot run on the Vulkan backend

`IrisMixinPlugin` reads `options.txt` `preferredGraphicsBackend`. If that contains `vulkan`, it applies only `VKOnly` mixins, and the shader-pack screen offers "Iris cannot run when using Vulkan. Would you like to switch to OpenGL?" (src: Iris `common/src/main/java/net/irisshaders/iris/mixin/IrisMixinPlugin.java`, `compat/sodium/config/ShaderPackScreenPlaceholder.java`). Iris patches `GlRenderPipeline` and `GlProgram` directly.

### Shader-pack format basics (OptiFine/Iris compatible)

A zip or folder in `.minecraft/shaderpacks/`, containing a `shaders/` directory.

- Programs are `<name>.vsh`, `.fsh`, optional `.gsh`, `.tcs`/`.tes` (tessellation), and `.csh` (compute; `_a`..`_z` suffixes for extra dispatches). All are GLSL; the pack picks its own `#version`.
- Program groups (Iris `shaderpack/loading/ProgramGroup.java`), in pipeline order:
  - `setup` and `begin` (compute);
  - `shadow` (`shadow`, `shadow_solid`, `shadow_cutout`, `shadow_water`, `shadow_entities`, `shadow_lightning`, `shadow_block`);
  - `shadowcomp[N]`;
  - `prepare[N]`;
  - `gbuffers_*`: `basic`, `line`, `textured`, `textured_lit`, `skybasic`, `skytextured`, `clouds`, `terrain`, `terrain_solid`, `terrain_cutout`, `damagedblock`, `block`, `block_translucent`, `beaconbeam`, `item`, `entities`, `entities_translucent`, `lightning`, `particles`, `particles_translucent`, `entities_glowing`, `armor_glint`, `spidereyes`, `hand`, `weather`, `water`, `hand_water`;
  - `deferred[N]` and `composite[N]`, where N is up to 99;
  - `final`;
  - `dh_terrain`, `dh_water`, `dh_generic`, `dh_shadow` for Distant Horizons.
  
  Missing gbuffers programs fall back along the OptiFine fallback chain (e.g. `terrain` -> `textured_lit` -> `textured` -> `basic`).
- Config files at `shaders/`:
  - `shaders.properties`: options, screens/sliders, `program.<name>.enabled`, blend/alpha overrides, custom textures, `iris.features.required/optional`, uniforms/variables.
  - `block.properties` (`block.<id>=<block ids/states/tags>` and `layer.<type>=...`), `item.properties`, `entity.properties`. These feed `mc_Entity`, `currentRenderedItemId` and so on.
  - `dimension.properties` (`dimension.<folder>=<dimension id>`). Without it, the legacy folders `world0`, `world-1` and `world1` are used for per-dimension program overrides.
  - `lang/*.lang` for option names.
- Iris feature flags (`iris.features.required`): `SEPARATE_HARDWARE_SAMPLERS`, `HIGHER_SHADOWCOLOR`, `CUSTOM_IMAGES`, `PER_BUFFER_BLENDING`, `COMPUTE_SHADERS`, `TESSELLATION_SHADERS`, `ENTITY_TRANSLUCENT`, `REVERSED_CULLING`, `BLOCK_EMISSION_ATTRIBUTE`, `CAN_DISABLE_WEATHER`, `SSBO`, `FADE_VARIABLE`, `TEXTURE_FILTERING` (Iris `FeatureFlags.java`).
- Iris PBR support: `_n`/`_s` normal and specular textures next to normal textures (Iris `pbr/`). Format details: UNVERIFIED beyond the existence of the PBR atlas code.

### How a Fabric mod's rendering interacts with Iris and Sodium

- Resource-pack and mod **core shader overrides are ignored when an Iris shader pack is active**. Iris substitutes its own programs per `RenderPipeline` (Iris doc `docs/development/compatibility/core-shaders.md`).
- Iris maps vanilla pipelines to programs in a static table (`IrisPipelines`). A mod's own `RenderPipeline` that is not mapped gets `null` and renders with its own unpatched shader. With a shader pack on, that usually means it draws into gbuffers with the wrong outputs: invisible, unlit, or broken.
- Fix with the Iris API `net.irisshaders.iris.api.v0.IrisApi`:
  ```java
  if (FabricLoader.getInstance().isModLoaded("iris")) {
      IrisApi.getInstance().assignPipeline(MY_PIPELINE, IrisProgram.ENTITIES_TRANSLUCENT);
      // also: assignPipelineShadow(pipeline, IrisShadowProgram.X), isShaderPackInUse(), isRenderingShadowPass(),
      //       registerShadowRenderCallback(cb), getSunPathRotation(), isReverseZDuringShaders()
  }
  ```
  - `IrisProgram` values: `BASIC`, `TEXTURED`, `TERRAIN`, `TERRAIN_SOLID`, `TERRAIN_CUTOUT`, `TRANSLUCENT`, `SKY_BASIC`, `SKY_TEXTURED`, `ARMOR_GLINT`, `ENTITIES`, `ENTITIES_TRANSLUCENT`, `CLOUDS`, `BLOCK`, `BLOCK_TRANSLUCENT`, `HAND`, `HAND_TRANSLUCENT`, `PARTICLES`, `PARTICLES_TRANSLUCENT`, `EMISSIVE_ENTITIES`, `BEACON_BEAM`, `LINES`.
  - The `RenderPipeline` type here is `com.mojang.renderpearl.api.pipeline.RenderPipeline`.
  - `assignPipeline` throws if the pipeline is already assigned.
  - Compile against the Iris API jar as `compileOnly`; the Maven coordinates are UNVERIFIED (Iris has historically published to `maven.irisshaders.dev` and Modrinth Maven).
- The safest route is to reuse vanilla pipelines and `RenderType`s (entity cutout or translucent, item sheets) and emit standard vertex formats. Those are already mapped. Avoid custom vertex formats.
- **Sodium** replaces chunk (terrain) rendering with its own shaders (`assets/sodium/shaders/blocks/block_layer_opaque.{vsh,fsh}`, `#version 460 core`, which also `#include <minecraft:oit.glsl>`). Consequences:
  - Resource-pack overrides of `core/terrain` do nothing with Sodium installed.
  - Custom block models must go through vanilla `BlockStateModel` or the Fabric Renderer API. Sodium ships its own FRAPI implementation (module `frapi`, `SodiumRenderer`), so Indium is obsolete; its last build targets 1.20.6.
  - Per-quad emissive and transparency info from JSON models is respected by Sodium. UNVERIFIED in detail for `light_emission`.
- Iris treats Sodium terrain pipelines specially: it checks for a `sodium` namespace, blend state and the `CUTOUT` define (`IrisPipelines.getPipeline`).

## Non-vanilla resource-pack features (mods)

Vanilla has no CTM, random textures, emissives, CIT or custom entity models. The `.jem` CEM format is OptiFine's; vanilla entity models are Java `LayerDefinition`s and cannot be changed from JSON.

26.3 builds that exist on Modrinth:
- **Continuity** `3.0.1+26.3` (2026-09-16): OptiFine-format connected textures (`assets/<ns>/optifine/ctm/**.properties`, methods such as `ctm`, `horizontal`, `vertical`, `top`, `random`, `repeat`, `fixed`, `overlay*`) and emissive textures (`_e` suffix via `optifine/emissive.properties`). It requires FRAPI (Indigo or Sodium).
- **Entity Texture Features** `7.2.7` (Fabric, NeoForge): random/custom entity textures (`optifine/random/entity/...`), emissive entities, blinking.
- **Entity Model Features** `3.3.12`: OptiFine CEM `.jem`/`.jpm` models.
- **Polytone** `26.3-6.8.7`: data-driven colormaps, block and fluid tints, biome fog colors, particle and sound tweaks.
- **CIT**: CIT Resewn stopped at 1.19.4. There is no maintained 26.3 CIT mod (search found only niche "variants-cit"). Use vanilla item model definitions instead (`item-model-definitions.md`), e.g. `select` on `minecraft:component` with `component: "minecraft:custom_name"`, `condition` with `minecraft:component` predicates, or `custom_model_data`.
- **Fresh Animations** (`1.11.2`, 26.2 and 26.3) is a resource pack that needs ETF+EMF.
