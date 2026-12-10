<!-- dte:A2,A1 -->

# Key mappings and client commands

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## Key mappings (fabric-key-mapping-api-v1)

Renamed in 26.1: `KeyBindingHelper.registerKeyBinding` -> `KeyMappingHelper.registerKeyMapping` (package `net.fabricmc.fabric.api.client.keymapping.v1`). Categories are vanilla records since 1.21.9: `KeyMapping.Category`. (src: client `net/minecraft/client/KeyMapping.java`, fapi:fabric-key-mapping-api-v1 testmodClient `KeyMappingsTest.java`)

```java
public static final KeyMapping.Category CATEGORY =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath("modid", "main"));
public static final KeyMapping OPEN_KEY = KeyMappingHelper.registerKeyMapping(
        new KeyMapping("key.modid.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, CATEGORY));
// toggle-style key (like sprint/sneak toggles):
public static final KeyMapping STICKY = KeyMappingHelper.registerKeyMapping(
        new ToggleKeyMapping("key.modid.sticky", InputConstants.KEY_R, CATEGORY, () -> true, false));

ClientTickEvents.END_CLIENT_TICK.register(client -> {
    while (OPEN_KEY.consumeClick()) client.gui.setScreen(new MyScreen(Component.literal("Demo")));
    if (STICKY.isDown()) { ... }
});
```
- Constructors: `KeyMapping(String name, int keysym, Category)`, `KeyMapping(String name, InputConstants.Type type, int value, Category)`, `KeyMapping(..., Category, int order)`. Vanilla built-in categories: `MOVEMENT, MISC, MULTIPLAYER, GAMEPLAY, INVENTORY, CREATIVE, SPECTATOR, DEBUG`.
- `KeyMapping.Category.register(id)` throws if the id is already registered; call once (static field). Category label translation key = `id.toLanguageKey("key.category")` -> `"key.category.modid.main"`. Key name is used directly as translation key (`"key.modid.open"`). Lang file: `assets/modid/lang/en_us.json`.
- Mod categories are sorted after all vanilla ones (Fabric `CategoryComparator`).
- `consumeClick()` returns true once per press (counts presses; loop with `while`). `isDown()` = currently held. `KeyMappingHelper.getBoundKeyOf(km)` returns the user-rebound `InputConstants.Key`.
- Mouse binding: `InputConstants.Type.MOUSE` with `InputConstants.MOUSE_BUTTON_*` (1 = left, 2 = middle, 3 = right, 4..8 extra).
- Raw key state without a mapping: `InputConstants.isKeyDown(int scancode)` (reads `SDL_GetKeyboardState`).
- Verified at runtime: pressing the mapping via client gametest `context.getInput().pressKey(OPEN_KEY)` triggered `consumeClick()` and opened the screen.

## Client commands (fabric-command-api-v2, client side)

Package `net.fabricmc.fabric.api.client.command.v2`. Renamed in 26.1: `ClientCommandManager` -> `ClientCommands`. (src: fapi:fabric-command-api-v2 client + testmodClient `ClientCommandTest.java`)

```java
ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
    ClientCommands.literal("demo")
        .requires(FabricClientCommandSource::attended)   // 26.2+: refuse when triggered by a server-sent click event
        .then(ClientCommands.argument("n", IntegerArgumentType.integer()).executes(ctx -> {
            int n = IntegerArgumentType.getInteger(ctx, "n");
            ctx.getSource().sendFeedback(Component.literal("n=" + n));   // or sendError(...)
            return Command.SINGLE_SUCCESS;
        }))));
```
- `FabricClientCommandSource`: `sendFeedback(Component)`, `sendError(Component)`, `getClient()`, `getPlayer()` (`LocalPlayer`), `getLevel()` (`ClientLevel`), `getEntity()`, `getPosition()`, `getRotation()`, `getMeta(String)`, `attended()`.
- Brigadier types (`IntegerArgumentType`, `StringArgumentType`) are fine in client commands (Fabric's own client `help` uses `StringArgumentType.greedyString()` in 26.4); server commands must use vanilla `SerializableArgument`s instead ([server commands](../systems/commands-text.md#common-argument-types-264-names)). Vanilla registry-backed arguments take no `buildContext` in 26.4 (`ItemArgument.item()`).
- `ClientCommands.refreshCommandCompletions()` after a `requires(...)` condition changes; `ClientCommands.getActiveDispatcher()` for the live dispatcher.
- Client commands shadow server commands of the same name; they are executed locally when typed in chat. Verified: typing `/demo 5` via gametest input ran the command (feedback appeared in chat).
