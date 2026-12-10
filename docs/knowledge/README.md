<!-- dte:A2,A1 -->
# Knowledge base

Reference notes for building Fabric mods, datapacks and resource packs on **Minecraft 26.4** (Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Loom 1.19.7, Java 25, data pack format 129.0, resource pack format 104.0). Written 2026-11-14 against 26.3 and ported to 26.4 using [porting-26x/to-26-4.md](porting-26x/to-26-4.md) and `build/mcsrc/26.4`; a page or claim marked 26.3 was verified there. Research agents worked from the decompiled 26.3 source, Fabric API's 26.3 branch, vanilla data files and current docs. Claims carry `(src: ...)` pointers. `UNVERIFIED` marks the few that couldn't be checked.

These notes are a map, not the territory. Check names against the source before relying on them (`specs/knowledge-base.md`), and fix a note when the source disagrees.

## Layout

Each topic is a folder: `<topic>/README.md` gives the scope, the sources, what catches people out and a list of the parts; `<topic>/<part>.md` answers one question and stands alone. Open the README first, then only the part you need.

## Start here

| If you're... | Read |
|---|---|
| New to 26.x or porting from 1.21 | `porting-26x/README.md` (breaking changes; `porting-26x/yarn-to-mojang.md` is the Yarn to Mojang name cheat sheet) |
| Setting up a build, fabric.mod.json, class tweakers | `toolchain/README.md` |
| Changing vanilla behavior | `mixins/README.md` |
| Looking for prior art or a library | `reference-mods/README.md`, `libraries/README.md` (`specs/prior-art.md`, B9 libsOverHandroll) |
| Writing or changing mob AI | `mob-ai/README.md` (how SmartBrainLib, vanilla's brain mobs and the big mob mods scaffold behaviour; why our goal-based minds use `Phases`) and `specs/mob-behavior.md` |
| Wanting a block-like feature (B15 fewNewBlocks) | `no-new-blocks/README.md` (display entities, retextures, borrowed states, data on existing blocks, decision guide) |
| Making a placed vanilla block drop something depending on the item it was placed from ("Synthetic Diamond Ore") | `item-keyed-block-drops/README.md` (block entity: datapack `match_block`; no block entity: a mod-added state property) |

## Mods

- `content/README.md`: registries, sounds, particles, effects, potions, enchantments, recipes, loot, tags, game rules, trades, what's data-driven only; items, data components, tools, blocks, block entities, fluids; entities, AI, spawning, projectiles.
- `systems/README.md`: index for `systems/serialization.md` (Codec, StreamCodec, ValueInput/Output), `systems/networking.md`, `systems/persistence.md` (attachments, SavedData), `systems/commands-text.md` (Brigadier, permissions, Components), `systems/events.md`, `systems/menus-transfer.md`, `systems/world.md` (dimensions, biomes, worldgen), `systems/resources-config-serverside.md` (resource loading, dynamic registries, config, server-side-only mods).
- `client/README.md`: key mappings, HUD, GUI drawing (`GuiGraphicsExtractor`), screens, client events, sounds, toasts. `client/rendering-*.md`: the 26.x renderer (OpenGL/Vulkan backends, extract vs submit, RenderPipeline, shaders, `LevelRenderEvents`), entity and block entity renderers, tints, particles, Sodium/Iris compatibility. `client/models-json.md` and `client/model-loading-api.md`: blockstate, model and item-model-definition JSON, Model Loading API, FRAPI meshes. `client/gametest.md`: client game tests and the headless recipe.

## Packs

- `datapacks/README.md`: pack.mcmeta, layout, functions and macros, every command, predicates, loot, recipes, advancements, tests, tooling, headless testing.
- `datapack-registries/README.md`: JSON shape of every data-driven registry with vanilla examples.
- `resourcepacks/README.md`: models, item model definitions, blockstates, equipment, atlases, fonts, shaders, post effects, shader packs (Iris), tooling.

## Shipping

- `publishing/README.md`: Modrinth (project setup, API, **content rules incl. the generative-AI rule** in `publishing/licenses-and-content-rules.md`), versioning, CI workflows, multi-version.
- `testing-debugging/README.md`: server and client game tests, unit tests, headless servers, logs, crash reports, profiling.

## Keeping this current

When the target Minecraft version changes: bump `gradle.properties`, run `./gradlew :refmod:genSources` and `python3 tools/mcsrc.py`, read the Fabric blog post for the release and the `develop/porting/` page in fabric-docs, then sweep `porting-26x/README.md` and every note that names a changed API. `mods/refmod` and `datapacks/refpack` must still build and pass their tests.
