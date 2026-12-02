<!-- dte:A2,A1 -->

# Tooling and testing

Part of [Resource packs](README.md): scope, sources and the other parts are there.

## Blockbench

Version 5.2.4 is current (winget `JannisX11.Blockbench`, 2026-12-01; the notes below were read from the 5.2.2 source).
- Format "Java Block/Item" (`js/formats/java/java_block.ts`) has a per-project `java_block_version` up to `'26.3'`.
- It exports:
  - `light_emission`;
  - `shade_direction_override` (only when the project version is >= 26.3; older versions get `shade: false`);
  - free and Euler rotations (>= 1.21.11; otherwise angles snap to 22.5);
  - `force_translucent` texture objects.
- On import it maps `shade: false` to `shade_direction_override: "up"`.
- It writes models only. Write `items/*.json` and blockstates by hand, with datagen, or with misode's generators. Exactly which asset generators misode offers for 26.3 is UNVERIFIED; it has historically had model, blockstate, item definition, atlas, font, equipment and post-effect editors.
- "Modded Entity" exports Java code for Fabric/Forge entity models. Bedrock formats are irrelevant here.

## Textures

- Any PNG editor works (Aseprite, GIMP, Krita, Paint.NET). Keep 8-bit RGBA.
- Remember that **any partial alpha now moves a quad to the translucent pass**. Clean up semi-transparent edge pixels on cutout textures (leaves, plants), or they become translucent and sort.
- Animated strips: frames stacked vertically (or set `width`/`height`).
- PackSquash can optimise and validate packs (UNVERIFIED 26.3 support).

## Quick test loop

- Put an **unzipped folder** in `.minecraft/resourcepacks/` and enable it. Edit files in place, then press **F3+T** to reload resources (debug keys are now rebindable options in 26.x; `KeyboardHandler` -> `reloadResourcePacks()`).
- **Linked folders inside a pack** (`DirectoryValidator`, `PathAllowList`): a pack containing a symbolic link is refused unless the link's target matches a line in the game folder's `allowed_symlinks.txt` (`[prefix]C:\path\`, `[glob]...` or `[regex]...`; a bare line is a prefix). On 26.3 a Windows junction is not seen as a link and passes; 26.4-pre-1 refuses junctions outright, allow list or not. `tools/art-live.ps1` uses this for live art editing from the repo (`specs/textures.md` "Editing by hand").
- `/reload` reloads data packs only.
- Watch `latest.log` for:
  - `Unable to parse ...` and `Exception loading blockstate definition` (blockstates);
  - `Missing textures in model ...` and `Unresolved texture references in ...`;
  - `Couldn't parse GLSL: ...` (shaderc errors with file and line);
  - `Failed to parse post chain at ...`;
  - `Invalid sounds.json in resourcepack`.
- **F3+S** dumps every atlas and dynamic texture (`TextureManager#dumpAllSheets`) to the debug texture folder (`TextureUtil.getDebugTexturePath`, under the game dir) to check stitching and paletting.
- Post effects: `/posteffect add @s mypack:fx` (cheats or op) and `/posteffect clear @s`. Or name the file `post_effect/end_of_frame.json` for always-on.
- Item models: `/give @s stick[item_model="mypack:ruby"]`. Component-driven variants: `/give @s stick[custom_model_data={floats:[1.0],flags:[true],strings:["a"],colors:[16711680]}]`.
- Shaders: test on **both** Graphics API settings (OpenGL and Vulkan). Code that SPIRV-Cross accepts on GL still has to be valid Vulkan GLSL for shaderc, which is the same front end for both.
- Fabric dev: assets in `src/main/resources/assets/<modid>/` hot-reload with F3+T when running from the IDE with resources on the classpath (the Gradle `runClient` task copies resources, so rebuild resources first). Do not run Gradle in the shared build here.
