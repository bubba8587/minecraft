<!-- dte:A2,A1 -->

# Client entrypoint, lifecycle and tick events

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## Project layout and client entrypoint

Use Loom split source sets (`loom { splitEnvironmentSourceSets() }`): common code in `src/main/java`, client-only in `src/client/java`, client resources in `src/client/resources` (or keep assets in `src/main/resources/assets/...`, both end up in the jar). The compiler then prevents common code from touching client classes. `@Environment(EnvType.CLIENT)` is not needed in `src/client`.

`fabric.mod.json`:
```json
"entrypoints": {
  "main":   ["com.example.ExampleMod"],
  "client": ["com.example.client.ExampleModClient"]
}
```
```java
public class ExampleModClient implements net.fabricmc.api.ClientModInitializer {
    @Override public void onInitializeClient() { /* register everything client-side here */ }
}
```
`onInitializeClient` runs before the window/GPU device exists and before resources load. Safe: registering events, key mappings, renderers, model layers, render pipelines (static fields), HUD elements, particle providers. Not safe: touching `Minecraft.getInstance().level`, `RenderSystem.getDevice()`, textures, fonts. Use `ClientLifecycleEvents.CLIENT_STARTED` for "after the game window is up".

## Client lifecycle and tick events (fabric-lifecycle-events-v1)

Package `net.fabricmc.fabric.api.client.event.lifecycle.v1` (src: fapi:fabric-lifecycle-events-v1 client):

| Event | Callback signature |
|---|---|
| `ClientLifecycleEvents.CLIENT_STARTED` | `(Minecraft client)` |
| `ClientLifecycleEvents.CLIENT_STOPPING` | `(Minecraft client)` |
| `ClientTickEvents.START_CLIENT_TICK` / `END_CLIENT_TICK` | `(Minecraft client)` |
| `ClientTickEvents.START_LEVEL_TICK` / `END_LEVEL_TICK` | `(ClientLevel level)` (renamed from `*_WORLD_TICK`) |
| `ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE` | `(Minecraft client, ClientLevel level)` (was `ClientWorldEvents`) |
| `ClientChunkEvents.CHUNK_LOAD` / `CHUNK_UNLOAD` | `(ClientLevel level, LevelChunk chunk)` |
| `ClientEntityEvents.ENTITY_LOAD` / `ENTITY_UNLOAD` | `(Entity entity, ClientLevel level)` |
| `ClientBlockEntityEvents.BLOCK_ENTITY_LOAD` / `UNLOAD` | `(BlockEntity be, ClientLevel level)` |

```java
ClientTickEvents.END_CLIENT_TICK.register(client -> {
    if (client.player == null) return;            // title screen / loading
    while (MY_KEY.consumeClick()) { ... }
});
```
Client ticks run at 20 TPS on the render thread; `client.player`/`client.level` are `null` outside a world. Client tick runs inside a per-tick gizmo collector, so `Gizmos.*` debug shapes can be emitted from `END_CLIENT_TICK` (see `rendering-level-events-gizmos.md#debug-drawing-gizmos-simplest-way-to-draw-linesboxes--ran`).

Useful `Minecraft` accessors (src: client `net/minecraft/client/Minecraft.java`): `getInstance()`, fields `player`, `level`, `options`, `font`, `gui`, `gameRenderer`; methods `getSoundManager()`, `getTextureManager()`, `getResourceManager()`, `getWindow()`, `getDeltaTracker()`, `getEntityRenderDispatcher()`, `getBlockEntityRenderDispatcher()`, `getItemModelResolver()`, `getModelManager()`, `getAtlasManager()`, `getEntityModels()`, `textInputManager()`, `hasShiftDown()/hasControlDown()/hasAltDown()`, `isLocalServer()`, `getConnection()`-style access via `player.connection` (`ClientPacketListener#sendChat(String)`, `#sendCommand(String)`).
