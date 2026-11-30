<!-- dte:A2,A1 -->

# Performance and rendering mods, block and entity info overlays

Part of [Third-party libraries](README.md): scope, sources and the other parts are there.

## Performance / rendering mods (compat targets, rarely compile deps)

| Mod | 26.3 status | Notes for mod authors |
|---|---|---|
| Sodium | 0.9.2+mc26.3 stable (2026-09-15); 0.9.3-beta.1-5 (2026-10-15 to 11-12) | `provides: ["indium"]`, so **Sodium implements Fabric Renderer API (FRAPI) itself and Indium is obsolete.** Its `breaks` list includes `iris <=1.12.0`. Every Iris release for 26.3 so far (latest 1.11.7) pins Sodium 0.9.2, so **with Iris, use Sodium 0.9.2, not the 0.9.3 betas.** Maven: `net.caffeinemc:sodium-fabric:0.9.2+mc26.3` at maven.caffeinemc.net/releases. API packages: `net.caffeinemc.mods.sodium.api.*` (e.g. `api.config.ConfigEntryPoint` for adding to Sodium's options screen, `api.blockentity.BlockEntityRenderPredicate`). |
| Iris | 1.11.7+26.3-fabric | Requires Sodium 0.9.x. Check for shaders with `net.irisshaders.iris.api.v0.IrisApi.getInstance().isShaderPackInUse()` (class present in jar). `compileOnly "maven.modrinth:iris:1.11.7+26.3-fabric"`. |
| Lithium | mc26.3-0.26.3-fabric | Server/logic optimizations. No API needed. Modrinth maven only. |
| Indium | NO, and **not needed** | Last build was for 1.21.1. Sodium provides `indium`. |
| FerriteCore | 9.0.0-fabric | Memory. Covers 26.1.2-26.3. |
| ModernFix | NO on Fabric | Fabric stops at 1.21.4. The 26.1 branch publishes NeoForge only. |
| Entity Culling | 1.12.1 | Mods with entities or BEs that must always render can opt out (UNVERIFIED API; see tr7zw/EntityCulling). |
| Sodium Extra, MoreCulling, ImmediatelyFast, Continuity, C2ME, Krypton | have 26.3 builds (some beta/alpha) | |

Rendering gotcha: FRAPI custom models (`fabric-renderer-api-v1`) work with Sodium directly. Don't add Indium as a dependency.

## Block/entity info overlays

### Jade - OK, 26.3.5+fabric (Modrinth maven)

```groovy
dependencies { compileOnly "maven.modrinth:jade:26.3.5+fabric"; localRuntime "maven.modrinth:jade:26.3.5+fabric" }
```
Fabric entrypoint key `jade` (src: Jade 26.3-fabric `src/main/resources/fabric.mod.json`):
```java
@WailaPlugin   // snownee.jade.api.WailaPlugin (needed on NeoForge; harmless on Fabric)
public class MyJade implements snownee.jade.api.IWailaPlugin {
    @Override public void register(IWailaCommonRegistration r) { r.registerBlockDataProvider(MyServerData.INSTANCE, GrinderBlockEntity.class); }
    @Override public void registerClient(IWailaClientRegistration r) { r.registerBlockComponent(MyTooltip.INSTANCE, GrinderBlock.class); }
}
public enum MyTooltip implements IBlockComponentProvider {
    INSTANCE;
    @Override public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) { tooltip.add(Component.literal("...")); }
    @Override public Identifier getUid() { return Identifier.fromNamespaceAndPath("mymod", "grinder"); }
}
```
`"entrypoints": { "jade": ["com.example.compat.MyJade"] }`. Docs: jademc.readthedocs.io.

### WTHIT - OK, fabric-21.0.0

Requires **Bad Packets** (`lol.bai:badpackets:fabric-0.12.3`). Artifacts use a loader prefix inside the version string: `wthit-api:fabric-21.0.0`, `wthit:fabric-21.0.0`, and `mojmap-21.0.0` for platform-independent code.
```groovy
repositories { maven { url = 'https://maven2.bai.lol'; content { includeGroup 'lol.bai'; includeGroup 'mcp.mobius.waila' } } }
dependencies {
    compileOnly "mcp.mobius.waila:wthit-api:fabric-21.0.0"
    localRuntime "mcp.mobius.waila:wthit:fabric-21.0.0"
    localRuntime "lol.bai:badpackets:fabric-0.12.3"
}
```
Plugins are declared in **`waila_plugins.json` or `wthit_plugins.json`** at the jar root, not in an entrypoint. In 21.x the format splits plugins into common and client, and `IWailaPlugin` is `@Deprecated`:
```json
{ "mymod:main": { "common": "com.example.compat.MyWthitCommon", "client": "com.example.compat.MyWthitClient" } }
```
```java
public class MyWthitClient implements mcp.mobius.waila.api.IWailaClientPlugin {
    @Override public void register(IClientRegistrar r) { r.body(new MyProvider(), GrinderBlock.class); }   // also head/tail/icon/override/redirect/dataContext/eventListener
}
public class MyWthitCommon implements mcp.mobius.waila.api.IWailaCommonPlugin { @Override public void register(ICommonRegistrar r) { /* server data providers */ } }
```
(src: wthit dev/26.3 `src/api/java/mcp/mobius/waila/api/IWailaClientPlugin.java`, `IClientRegistrar.java`, `platform/fabric/src/main/resources/waila_plugins.json`.)
