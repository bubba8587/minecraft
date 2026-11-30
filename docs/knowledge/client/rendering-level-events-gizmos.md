<!-- dte:A2,A1 -->

# Level render events and debug drawing (Gizmos)

Part of [Client-side modding](README.md): scope, sources and the other parts are there.

## Level (world) render events (fabric-rendering-v1 `level` package)

`WorldRenderEvents` was renamed to `LevelRenderEvents` in 26.1 and reorganized in 26.3 (BEFORE/AFTER_ENTITIES and DEBUG_RENDER are gone). Package `net.fabricmc.fabric.api.client.rendering.v1.level`. (src: fapi:fabric-rendering-v1 client `level/*.java`, testmodClient `LevelRenderEventsTests.java`)

Extraction events (`LevelExtractionEvents`, context `LevelExtractionContext`: `level()`, `camera()`, `deltaTracker()`, `gameRenderer()`, `levelRenderer()`, `levelState()`):
- `AFTER_BLOCK_OUTLINE_EXTRACTION` `(ctx, @Nullable HitResult)` - attach data to `ctx.levelState().blockOutlineRenderState` (setting it to null cancels vanilla outline).
- `END_EXTRACTION` `(ctx)` - extract any custom per-frame data (read the world here).

Drawing events, in frame order (`LevelRenderEvents`):
| Event | Context | Notes |
|---|---|---|
| `BEFORE_RENDER_PASS` | `LevelTerrainRenderContext` | No pass open: you may open/close your own `RenderPass`. |
| `START_MAIN` | terrain ctx | Inside main pass. |
| `AFTER_OPAQUE_TERRAIN` | terrain ctx | Inside main pass. |
| `COLLECT_SUBMITS` | `LevelRenderContext` | Add submits to `ctx.submitNodeCollector()`. |
| `AFTER_SOLID_FEATURES` | render ctx | Inside main pass. |
| `AFTER_TRANSLUCENT_FEATURES` | render ctx | |
| `BEFORE_BLOCK_OUTLINE` | `(ctx, BlockOutlineRenderState) -> boolean` | return false to cancel vanilla outline. |
| `BEFORE_GIZMOS` | render ctx | |
| `BEFORE_TRANSLUCENT_TERRAIN` | render ctx | `submitCustomGeometry` here works **(ran)**. |
| `AFTER_TRANSLUCENT_TERRAIN` | render ctx | Pass still open with classic transparency: do not open passes/upload buffers. |
| `AFTER_RENDER_PASS` | render ctx | Main pass closed: safe for your own `RenderPass` **(ran)**. |
| `END_MAIN` | render ctx | Before clouds/weather/late debug. |

`LevelRenderContext`: `submitNodeCollector()`, `poseStack()`, `sectionsToRender()`, plus `levelState()` (`LevelRenderState`; camera position `levelState().cameraRenderState.pos`), `gameRenderer()`, `levelRenderer()`.

World-space geometry via submits **(ran)**:
```java
LevelRenderEvents.BEFORE_TRANSLUCENT_TERRAIN.register(context -> {
    Vec3 cam = context.levelState().cameraRenderState.pos;
    PoseStack ps = context.poseStack();
    ps.pushPose();
    ps.translate(-cam.x, -cam.y, -cam.z);                     // world coords from here
    AABB box = new AABB(new BlockPos(0, 100, 0));
    int color = ARGB.colorFromFloat(0.5f, 0, 1, 0);
    context.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.debugFilledBox(),
            (pose, buf) -> { buf.addVertex(pose, (float) box.minX, (float) box.minY, (float) box.minZ).setColor(color); /* ... 24 verts */ });
    context.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.lines(), (pose, buf) -> {
        buf.addVertex(pose, 0f, 100f, 0f).setColor(0xFFFF0000).setNormal(pose, 0, 1, 0).setLineWidth(2f);
        buf.addVertex(pose, 0f, 110f, 0f).setColor(0xFFFF0000).setNormal(pose, 0, 1, 0).setLineWidth(2f);
    });
    ps.popPose();
});
```
Lower-level: `FeatureRendererRegistry.register(FeatureRendererType<T>, Supplier<FeatureRenderer<T>>)` + `((FabricOrderedSubmitNodeCollector) collector).submitCustom(SubmitRenderPhases.X, node)` for a fully custom batched feature (see testmodClient `FeatureRendererTest.java`). Phases: `SOLID, SHADOWS, NAME_TAGS, SEE_THROUGH_NAME_TAGS, TEXTS, SHAPE_OUTLINES, TRANSLUCENT_BLOCKS_AND_ITEMS, TRANSLUCENT_MODELS, TRANSLUCENT_CUSTOM_GEOMETRY, GIZMOS, BREAKING_OVERLAY, WATER_MASK, AFTER_TERRAIN, ALWAYS_ON_TOP, OUTLINE`.

## Debug drawing: Gizmos (simplest way to draw lines/boxes)  **(ran)**

`net.minecraft.gizmos.Gizmos` (common package, works client and integrated-server side) adds debug primitives into the current thread's `GizmoCollector`. The client installs a per-tick collector around `Minecraft#tick()`, so calls from `ClientTickEvents.END_CLIENT_TICK` work:
```java
ClientTickEvents.END_CLIENT_TICK.register(client -> {
    if (client.player == null) return;
    Gizmos.cuboid(new BlockPos(1, 101, 2), GizmoStyle.strokeAndFill(0xFFFFFF00, 3f, 0x4000FFFF));
    Gizmos.line(Vec3.ZERO, new Vec3(0, 120, 0), 0xFFFF0000, 2f);
    Gizmos.billboardTextOverBlock("hi", pos, 0, 0xFFFFFFFF, 1f);
});
```
API: `cuboid(AABB|BlockPos[, padding], GizmoStyle[, coloredCorner])`, `circle(Vec3, radius, style)`, `line(Vec3, Vec3, argb[, width])`, `arrow(...)`, `rect(...)`, `point(Vec3, argb, size)`, `billboardTextOverBlock/OverMob/billboardText(...)`; each returns `GizmoProperties` with `setAlwaysOnTop()`, `persistForMillis(int)`, `fadeOut()`. `GizmoStyle.stroke(argb[, width])`, `fill(argb)`, `strokeAndFill(stroke, width, fill)`. Calling outside a collector throws `"Gizmos cannot be created here! No GizmoCollector has been registered."`. (src: common `net/minecraft/gizmos/Gizmos.java`, client `Minecraft.java#collectPerTickGizmos`)
