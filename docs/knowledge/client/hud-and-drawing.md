<!-- dte:A2,A1 -->

# HUD and drawing with `GuiGraphicsExtractor`

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## HUD (fabric-rendering-v1 `hud` package)

`HudRenderCallback` was removed in 26.1. Use `HudElementRegistry` (package `net.fabricmc.fabric.api.client.rendering.v1.hud`). (src: fapi:fabric-rendering-v1 client `hud/*`, testmodClient `HudTests.java`, `HudStatusBarHeightsTest.java`)

```java
HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
        Identifier.fromNamespaceAndPath("modid", "demo_hud"),
        (GuiGraphicsExtractor graphics) -> {
            Minecraft mc = Minecraft.getInstance();
            graphics.fill(2, 2, 120, 30, 0x80000000);
            graphics.text(mc.font, "Demo HUD", 4, 4, CommonColors.WHITE, true);
            graphics.item(new ItemStack(Items.DIAMOND), 4, 12);
            graphics.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace("hud/heart/full"), 24, 14, 9, 9);
        });
```
(This element, in its 26.3 form, was rendered in a headless gametest screenshot.)

- `HudElement` = `void extractRenderState(GuiGraphicsExtractor graphics)` (26.4; the `DeltaTracker` argument is gone: use `graphics.deltaTracker()`), plus an optional `default void update(DeltaTracker)`.
- `HudElementRegistry`: `addFirst(id, el)` (under everything), `addLast(id, el)` (above everything), `attachElementBefore(vanillaId, id, el)`, `attachElementAfter(vanillaId, id, el)`, `removeElement(id)`, `replaceElement(id, original -> newElement)` (wrap vanilla, e.g. push/scale/pop `graphics.pose()` around `original.extractRenderState(...)`).
- `VanillaHudElements` ids, in draw order: `MISC_OVERLAYS` (vignette, spyglass, powder snow), `CROSSHAIR`, `SPECTATOR_MENU`, `HOTBAR`, `ARMOR_BAR`, `HEALTH_BAR`, `FOOD_BAR`, `AIR_BAR`, `MOUNT_HEALTH`, `INFO_BAR` (xp/locator/jump bar), `EXPERIENCE_LEVEL`, `INFO_BAR_FOREGROUND`, `HELD_ITEM_TOOLTIP`, `SPECTATOR_TOOLTIP`, `MOB_EFFECTS`, `BOSS_BAR`, `SLEEP`, `DEMO_TIMER`, `SCOREBOARD`, `OVERLAY_MESSAGE`, `TITLE_AND_SUBTITLE`, `CHAT`, `PLAYER_LIST`, `SUBTITLES`.
- Status bars stacked above the hotbar: `HudStatusBarHeightRegistry.addLeft/addRight(id, StatusBarHeightProvider)` (`int getStatusBarHeight(Player)`), `replaceLeft/replaceRight`, `getHeight(id)` (y offset from screen bottom; use `graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(id)` instead of the hardcoded `39 + ...`). Frozen once the client finished starting.
- Partial tick: `graphics.deltaTracker().getGameTimeDeltaPartialTick(false)` (`graphics.partialTicks()` returns `getGameTimeDeltaTicks()`, not the partial tick); `getGameTimeDeltaTicks()`, `getRealtimeDeltaTicks()`.
- HUD hidden (F1): `mc.gui.hud.isHidden()` / `toggle()`.
- Item decorations overlay on any GUI item: `ExtractItemDecorationsCallback.EVENT` `(graphics, font, stack, x, y)` (was `DrawItemStackOverlayCallback`/`RenderItemDecorationsCallback`).

## Drawing with `GuiGraphicsExtractor` (HUD, screens, widgets)

All calls *record* into a `GuiRenderState`; actual GPU work happens later in `GuiRenderer`. Coordinates are scaled GUI pixels. Matrix stack is 2D: `graphics.pose()` returns a JOML `Matrix3x2fStack` (`pushMatrix()`, `popMatrix()`, `translate(x, y)`, `scale(s)`/`scale(x, y)`, `rotate(radians)`); there is no z. (src: client `net/minecraft/client/gui/GuiGraphicsExtractor.java`)

| Purpose | 26.4 method |
|---|---|
| size | `guiWidth()`, `guiHeight()` |
| rectangle | `fill(x0, y0, x1, y1, argb)`, `fill(GuiPipeline, x0, y0, x1, y1, argb)`, `fillGradient(x0, y0, x1, y1, argbTop, argbBottom)`, `outline(x, y, w, h, argb)`, `horizontalLine(x0, x1, y, argb)`, `verticalLine(x, y0, y1, argb)` |
| text | `text(Font, String/Component/FormattedCharSequence, x, y, argb[, dropShadow])`, `centeredText(Font, String/Component/FormattedCharSequence, centerX, y, argb)`, `textWithWordWrap(Font, FormattedText, x, y, width, argb[, shadow])` (returns height), `textWithBackdrop(...)` |
| items | `item(ItemStack, x, y[, seed])`, `item(LivingEntity owner, stack, x, y, seed)`, `fakeItem(stack, x, y)`, `itemDecorations(Font, stack, x, y[, countText])` |
| texture region | `blit(GuiPipeline, Identifier texture, x, y, float u, float v, int w, int h, int texW, int texH[, int argb])`; `blit(pipeline, tex, x, y, u, v, w, h, srcW, srcH, texW, texH[, argb])` (scaled); `blit(Identifier, x0, y0, x1, y1, u0, u1, v0, v1)` (normalized UV) |
| GUI atlas sprite | `blitSprite(GuiPipeline, Identifier sprite, x, y, w, h[, float alpha / int argb])` (honors nine-slice/tile scaling from `.mcmeta`); partial: `blitSprite(pipeline, sprite, spriteW, spriteH, texX, texY, x, y, w, h[, argb])`; `blitSprite(pipeline, TextureAtlasSprite, x, y, w, h[, argb])` |
| scissor | `enableScissor(x0, y0, x1, y1)`, `disableScissor()`, `containsPointInScissor(x, y)` |
| layering | `nextStratum()` (start a new layer drawn above everything so far), `blurBeforeThisStratum()` |
| tooltip | `setTooltipForNextFrame(Font, Component, x, y)`, `setTooltipForNextFrame(Font, ItemStack, x, y)`, `setComponentTooltipForNextFrame(Font, List<Component>, x, y)` |
| other | `entity(...)`, `skin(...)`, `book(...)`, `bannerPattern(...)`, `map(MapRenderState)`, `requestCursor(CursorType)` |

- Pipeline argument (26.4: a `GuiPipeline`, `net.minecraft.client.gui`): almost always `GuiPipeline.TEXTURED` (was `RenderPipelines.GUI_TEXTURED`). Others: `TEXTURED_PREMULTIPLIED_ALPHA`, `DEFAULT` (untextured), `INVERT`, `TEXT_HIGHLIGHT`. Mouse position inside any extract method: `graphics.mouseX()`/`mouseY()`.
- Texture path for `blit` is the full file path: `Identifier.withDefaultNamespace("textures/gui/container/dispenser.png")`. Sprite ids for `blitSprite` are atlas ids **without** `textures/gui/sprites/` and `.png`: file `assets/modid/textures/gui/sprites/widget/foo.png` -> `Identifier.fromNamespaceAndPath("modid", "widget/foo")`. The `gui` atlas (`assets/minecraft/atlases/gui.json`) is a `directory` source over `gui/sprites` (+ `mob_effect/` prefix over `mob_effect`), so any namespace's `textures/gui/sprites/**` is stitched automatically.
- GUI sprite scaling metadata `foo.png.mcmeta`: `{"gui": {"scaling": {"type": "nine_slice", "width": 32, "height": 32, "border": 4}}}`; other types `stretch` (default) and `tile` (`width`, `height`). Animated GUI sprites use the normal `"animation"` block.
- Custom 3D-in-GUI ("picture in picture") renderers: `PictureInPictureRendererRegistry.register(ctx -> new MyPipRenderer(...))` (`ctx.minecraft()`); see fapi:fabric-rendering-v1 testmodClient `gui/PictureInPictureRendererTest.java`.
- Tooltip components: `ClientTooltipComponentCallback.EVENT` maps a `TooltipComponent` to a `ClientTooltipComponent`.
