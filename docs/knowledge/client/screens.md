<!-- dte:A2,A1 -->

# Screens and widgets

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

(src: client `gui/screens/Screen.java`, `gui/components/*`; reference fabric-docs `reference/latest/src/client/java/com/example/docs/rendering/screens/*` updated to 26.4 names below)

```java
public class DemoScreen extends Screen {
    private final @Nullable Screen parent;
    private EditBox box;
    public DemoScreen(Component title, @Nullable Screen parent) { super(title); this.parent = parent; }

    @Override protected void init() {                        // called on open AND on every resize
        box = addRenderableWidget(new EditBox(font, width / 2 - 100, 60, 200, 20, Component.literal("input")));
        box.setMaxLength(64);
        box.setResponder(text -> { /* on change */ });
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 - 50, 90, 100, 20).build());
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {   // 26.4: mouse via g.mouseX()/mouseY()
        super.extractRenderState(g);                          // background + widgets
        g.centeredText(font, title, width / 2, 20, 0xFFFFFFFF);
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return true; }
}
// open: Minecraft.getInstance().gui.setScreen(new DemoScreen(Component.literal("Demo"), null));
```
- Fields: `minecraft`, `font`, `width`, `height`, `title`. Lifecycle: `init()`, `tick()`, `removed()`, `added()`, `onClose()`, `resize(w, h)`, `rebuildWidgets()`, `shouldCloseOnEsc()`, `isPauseScreen()`, `isInGameUi()`.
- Adding: `addRenderableWidget(w)` (drawn + interactive), `addRenderableOnly(r)`, `addWidget(listener)`, `removeWidget`, `clearWidgets`.
- Background hooks: `extractBackground(g)`, `extractBlurredBackground(g)`, `extractMenuBackground(g)`, `extractTransparentBackground(g)`, `extractPanorama(g)` (26.4: all take only the extractor).
- Input methods take event records: `keyPressed(KeyEvent)` (`key()`, `keycode()`, `modifiers()`), `mouseClicked(MouseButtonEvent, boolean doubleClick)`, `mouseReleased(MouseButtonEvent)`, `mouseDragged(MouseButtonEvent, dx, dy)`, `mouseScrolled(x, y, scrollX, scrollY)`, `charTyped(CharacterEvent)` (`codepoint()`, `codepointAsString()`).
- Widgets (`net.minecraft.client.gui.components`): `Button` (`Button.builder(msg, onPress).bounds(x, y, w, h).pos/size/width/tooltip(Tooltip.create(...)).build()`; subclass `Button.Plain`), `EditBox` (`getValue`, `setValue`, `setResponder`, `setMaxLength`, `setHint(Component)`, `addFormatter(EditBox.TextFormatter)`, `setTextColor`, `setBordered`; no `setFilter`), `MultiLineEditBox`, `Checkbox`, `CycleButton`, `AbstractSliderButton`, `StringWidget`, `MultiLineTextWidget`, `ImageButton`, `SpriteIconButton`, `ObjectSelectionList`/`ContainerObjectSelectionList`, `ImageWidget`, `ItemDisplayWidget`, `PlayerFaceWidget`, tabs (`tabs/*`), layouts (`gui/layouts/*`: `LinearLayout`, `GridLayout`, `HeaderAndFooterLayout`, `FrameLayout`).
- Custom widget: `extends AbstractWidget`, implement `protected void extractWidgetRenderState(GuiGraphicsExtractor g)` and `protected void updateWidgetNarration(NarrationElementOutput out)`; `isHovered()`, `getX()/getY()`, `width/height`.
- **Custom text-input widgets (SDL, since 26.3):** notify the IME/text-input manager when focus changes or typing silently breaks: `Minecraft.getInstance().onTextInputFocusChange(this, focused)` (vanilla `EditBox` already does). (src: client `gui/components/EditBox.java:539`, fabric blog 26.3)
- Verified at runtime: the screen above with `EditBox` + `Button` + `blitSprite(..."widget/button"...)` + `blit(...dispenser.png...)` rendered correctly and accepted typed characters.

## Adding to / listening on vanilla screens (fabric-screen-api-v1)

(src: fapi:fabric-screen-api-v1 client `ScreenEvents.java`, `Screens.java`, testmodClient `ScreenTests.java`)
```java
ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
    if (screen instanceof TitleScreen) {
        Screens.getWidgets(screen).add(Button.builder(Component.literal("Demo"),
                b -> client.gui.setScreen(new DemoScreen(Component.literal("Demo"), screen))).bounds(4, 4, 60, 20).build());
        ScreenEvents.afterExtract(screen).register((s, g) -> { /* draw on top */ });   // 26.4: (Screen, GuiGraphicsExtractor)
        ScreenKeyboardEvents.allowKeyPress(screen).register((s, keyEvent) -> true);   // false cancels
    }
});
```
- Global: `ScreenEvents.BEFORE_INIT`, `ScreenEvents.AFTER_INIT` `(Minecraft, Screen, int w, int h)`.
- Per-screen (register inside `BEFORE_INIT`/`AFTER_INIT`, they are cleared when the screen re-inits): `ScreenEvents.remove(screen)`, `beforeExtract(screen)`, `afterBackground(screen)`, `afterForeground(screen)` (container screens: above slots/labels, below carried item/tooltip), `afterExtract(screen)`, `beforeTick(screen)`, `afterTick(screen)`. Old names `beforeRender/afterRender` are now `beforeExtract/afterExtract`.
- `ScreenMouseEvents.allow/before/afterMouseClick|Release|Drag|Scroll(screen)`, `ScreenKeyboardEvents.allow/before/afterKeyPress|KeyRelease|CharType(screen)`; `allow*` returns boolean to cancel.
- `Screens.getWidgets(screen)` (mutable list of `AbstractWidget`s, adding registers them as children), `Screens.getFont(screen)`, `Screens.getMinecraft(screen)`.

## Container (menu) screens

(src: client `gui/screens/inventory/AbstractContainerScreen.java`, `gui/screens/MenuScreens.java`)
```java
public class DirtChestScreen extends AbstractContainerScreen<DirtChestMenu> {
    private static final Identifier BG = Identifier.withDefaultNamespace("textures/gui/container/dispenser.png");
    public DirtChestScreen(DirtChestMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);                       // or (menu, inv, title, imageWidth, imageHeight)
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
    }
    @Override public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        g.blit(GuiPipeline.TEXTURED, BG, leftPos, topPos, 0f, 0f, imageWidth, imageHeight, 256, 256);
    }
}
// ClientModInitializer:
MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN, ModMenuTypes.DIRT_CHEST, DirtChestScreen::new);
```
- Fields: `imageWidth/imageHeight` (default 176x166, final, set via constructor), `leftPos/topPos`, `titleLabelX/Y`, `inventoryLabelX/Y`, `menu`, `hoveredSlot`. Hooks (26.4, extractor only): `extractContents(g)`, `extractLabels(g)`, `extractSlots(g)`, `extractCarriedItem(g)`, `containerTick()`, `slotClicked(...)`.
- `MenuScreens.register(registry, type, factory)` (26.4: takes `BuiltInClientRegistries.MENU_SCREEN`, cast to `WritableRegistry`) is private in vanilla, made public by `fabric-transitive-access-wideners-v1` (no Fabric wrapper class; Fabric's old `HandledScreens` is gone). Extended menus with open data are in `fabric-menu-api-v1` (common side: `ExtendedMenuType`, see that module).
