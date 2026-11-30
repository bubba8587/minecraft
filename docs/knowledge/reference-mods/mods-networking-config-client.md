<!-- dte:A2,A1 -->

# Reference mods: networking, config screens, client

Part of [Reference mods](README.md): scope, sources and the other parts are there.

Format: **Name** (`modrinth-slug`): license, Fabric 26.3 build on Modrinth (version, date), repo at `branch`. Paths are relative to the repo root.

## Networking-heavy mods

The 26.3 Fabric API calls are `PayloadTypeRegistry.clientboundPlay()` / `serverboundPlay()` (not `playS2C`/`playC2S`) (src: fabric-api `fabric-networking-api-v1/src/main/java/net/fabricmc/fabric/api/networking/v1/PayloadTypeRegistry.java` lines 172-179).

**AppleSkin** (`appleskin`): Unlicense (public domain, copy freely). `3.0.10+mc26.3` (2026-09-17). github.com/squeek502/AppleSkin at `26.3-fabric`.
- `java/squeek/appleskin/network/SyncHandler.java`: registers three S2C payloads with `PayloadTypeRegistry.clientboundPlay().register(ID, CODEC)` and sends them on change with `ServerPlayNetworking.send`. This is the minimal "sync hidden server state to the HUD" pattern.
- `java/squeek/appleskin/network/SaturationSyncPayload.java`: a record payload with a `StreamCodec`.
- `java/squeek/appleskin/network/ClientSyncHandler.java`: the client receiver.

**Construction Wand** `src/main/java/dev/smto/constructionwand/Network.java`: a hand-written `StreamCodec<ByteBuf, List<BlockPos>>` and `StreamCodec.composite(...)` for payloads.

**Tech Reborn** `RebornCore/src/main/java/reborncore/common/network/Packets.java` and `src/main/java/techreborn/packets/Packets.java`: many C2S GUI packets in one place.

**Carry On** (`carry-on`): LGPL-3.0. `2.12.2` (2026-11-09). github.com/Tschipp/CarryOn at `26.3`. Fabric and NeoForge. Picks up blocks and entities and syncs the carried state: `Fabric/src/main/java/tschipp/carryon/platform/FabricPlatformHelper.java` (payload registration). Other paths UNVERIFIED.

**Ledger testmod** `src/testmod/kotlin/com/github/quiltservertools/ledger/testmod/commands/packet/HandshakeC2SPacket.kt`: a versioned handshake protocol between client and server.

Others on 26.3 but not inspected: Plasmo Voice (LGPL-3.0, `plasmo-voice`, a Kotlin multi-platform build with a separate UDP voice protocol), Do a Barrel Roll (GPL-3.0, codeberg.org/enjarai/do-a-barrel-roll), Simple Voice Chat (ARR).

## Config screens

**YetAnotherConfigLib** (`yacl`): LGPL-3.0-or-later. `3.9.7+26.3-fabric`. github.com/isXander/YetAnotherConfigLib at `main` (Stonecutter: `mc("26.1")`, `mc("26.2")`, `mc("26.3")`). The `port/26.3` branch is older.
- `src/testmod/java/dev/isxander/yacl3/test/GuiTest.java`, `ConfigTest.java`, `AutogenConfigTest.java`: builder API and annotation-driven autogen.

**Zoomify** (`zoomify`): LGPL-3.0. `2.17.0+mc26.3`. github.com/isXander/Zoomify at `main` (Stonecutter `versions/versions.json`: 26.1, 26.2, 26.3). Kotlin.
- `src/main/kotlin/dev/isxander/zoomify/config/ZoomifySettings.kt`: a real YACL config with presets (`Presets.kt`) and a live demo image (`config/demo/ZoomDemoImageRenderer.kt`).
- `src/fabric/kotlin/dev.isxander.zoomify.fabric/integrations/ModMenuIntegration.kt`.

**MidnightLib** (`midnightlib`): MIT. `1.10.0+26.3-fabric`. github.com/TeamMidnightDust/MidnightLib at `multiversion`. One annotation-based config class, so no screen code to write.
- `src/main/java/eu/midnightdust/lib/config/MidnightConfig.java`; `src/test/java/eu/midnightdust/test/config/MidnightConfigExample.java`.

**Cloth Config** (`cloth-config`): LGPL-3.0. github.com/shedaniel/ClothConfig at `v26.3`: `common/src/main/java/me/shedaniel/autoconfig/example/ExampleConfig.java`. **Enchantments-Plus** `config/ClothConfigIntegration.java` + `ModMenuIntegration.java` show real-world Cloth with Mod Menu. Mod Menu (`modmenu`, MIT, `26.3` branch) is the entrypoint every config screen hangs off.

## HUD overlays and client-only QoL

26.x client rename to know: `GuiGraphics` is now **`GuiGraphicsExtractor`** and widget `render(...)` is `extractRenderState(...)` (src: client `net/minecraft/client/gui/GuiGraphicsExtractor.java`, `components/AbstractWidget.java`). MidnightLib's `stonecutter.gradle.kts` replacement list is a handy rename table (`GuiGraphics`→`GuiGraphicsExtractor`, `renderContent`→`extractContent`, `renderListSeparators`→`extractListSeparators`, `ResourceLocation`→`Identifier` at >=1.21.11-rc2).

- **AppleSkin** (Unlicense, see `mods-networking-config-client.md#networking-heavy-mods`): `java/squeek/appleskin/client/HUDOverlayHandler.java` (food and saturation overlay, through `mixin/HudMixin.java`), `client/TooltipOverlayHandler.java` + `mixin/ClientTooltipComponentMixin.java` (custom tooltip component), `client/DebugInfoHudEntry.java` (an F3 debug entry), `client/REITooltipPlugin.java`.
- **Tech Reborn** `RebornCore/src/client/java/reborncore/client/RebornCoreClient.java`: `HudElementRegistry.addLast(Identifier, HudElement)`. Enchancement's `EnchancementClient.java` uses `attachElementBefore(VanillaHudElements.HELD_ITEM_TOOLTIP, ...)`/`attachElementAfter(VanillaHudElements.CROSSHAIR, ...)`. Farmer's Delight `client/gui/HUDOverlays.java` still draws through a mixin, and has the `HudElementRegistry` calls commented out "until AppleSkin swaps".
- **BetterF3** (`betterf3`): MIT. `20.0.0`. github.com/TreyRuffy/BetterF3 at `architectury/26.3`. `common/src/main/java/me/cominixo/betterf3/modules/BaseModule.java` + `CoordsModule.java` and others (modular debug-screen lines), `common/.../mixin/DebugScreenEntryListMixin.java` (hooks the 26.x debug screen entry list), and unit tests (`modules/BaseModuleCachingTest.java`).
- **Shulker Box Tooltip** (`shulkerboxtooltip`): MIT. `5.4.3+26.3-fabric`. github.com/MisterPeModder/ShulkerBoxTooltip at `26.3.x`. `fabric/src/main/java/com/misterpemodder/shulkerboxtooltip/fabric/ShulkerBoxTooltipClientImpl.java` (`ClientTooltipComponentCallback`), `common/.../impl/renderer/VanillaPreviewRenderer.java`, `api/renderer/PreviewRenderer.java` (a public API other mods implement).
- **Status Effect Bars** (`status-effect-bars`): LGPL-3.0. `1.0.12` is listed for 26.3 but was published 2026-06-18, and `main` builds against `minecraft_version=26.2`. A tiny example of a Hud mixin plus a Mod Menu/config screen: `src/main/java/io/github/a5b84/statuseffectbars/mixin/HudMixin.java`, `StatusEffectBarRenderer.java`.

## Shaders and rendering-heavy mods

- **Iris** (`iris`): LGPL-3.0. `1.11.7+26.3-fabric`. github.com/IrisShaders/Iris at `26.3` (there is also `26.3-new`; the default branch is `26.1`). Paths: `common/src/main/java/net/irisshaders/iris/pipeline/IrisRenderingPipeline.java`, `pipeline/IrisPipelines.java` (mapping vanilla `RenderPipeline`s to shader programs), `mixin/MixinLevelRenderer.java`, `mixin/MixinRenderPipeline.java`/`MixinGlRenderPipeline.java` (hooks into the 26.x pipeline and GL backend), `shaderpack/ShaderPack.java`.
- **Continuity** (`continuity`): LGPL-3.0. `3.0.1+26.3`. github.com/PepperCode1/Continuity at `26.3/dev`. Connected textures through Fabric's model API: `src/main/java/me/pepperbell/continuity/client/model/CtmBlockStateModel.java` (wraps `BlockStateModel`), `model/QuadProcessors.java`, `model/EmissiveItemGeometry.java`, `resource/CtmResourceReloader.java`, `mixin/SpriteLoaderMixin.java` (adding sprites to atlases).
- **ImmediatelyFast** (`immediatelyfast`): LGPL-3.0-or-later. `1.17.1+26.3-fabric`. github.com/RaphiMC/ImmediatelyFast at `26.3`. Paths: `common/src/main/java/net/raphimc/immediatelyfast/feature/map_atlas_generation/MapAtlas.java`, `feature/sign_text_buffering/SignAtlasRenderTarget.java` (render targets), `feature/resource_pack_conflict_handling/CoreShaderBlacklist.java`.
- **Mutant Monsters** `client/renderer/rendertype/ModRenderTypes.java` (1.3) is the smallest custom-pipeline example. Debugify `src/client/java/dev/isxander/debugify/client/mixins/basic/mc165305/RenderPipelinesMixin.java` patches a vanilla pipeline.
- Sodium (`sodium`) is LicenseRef-Polyform-Shield-1.0.0: read only, no copying, no forks. Entity Culling and LambDynamicLights use custom licenses: read only. Entity Model Features (`entity-model-features`) is LGPL-3.0 (not inspected).
