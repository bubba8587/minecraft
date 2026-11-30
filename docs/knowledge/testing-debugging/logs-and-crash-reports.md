<!-- dte:A2,A1 -->

# Logs and crash reports

Part of [Testing and debugging](README.md): scope, sources and the other parts are there.

## Log files

- Dev runs use Loom's `log4j2.fabric.xml` (src: loom `src/main/resources/log4j2.fabric.xml`):
  - `logs/latest.log` and the console at `${sys:fabric.log.level:-info}`
  - `logs/debug.log` at `${sys:fabric.log.debug.level:-debug}` (everything at debug and above)
  - Rolled logs become `logs/YYYY-MM-DD-N.log.gz` and `logs/debug-N.log.gz`
  - Logger `net.minecraft` is capped at `fabric.log.level`
- Locations:
  - dev: `mods/<id>/run/logs/`
  - gametests: `mods/<id>/build/run/gameTest/logs/` and `.../clientGameTest/logs/`
  - production: `<instance>/logs/`
- `-Dfabric.log.level=debug` shows debug output on the console and in latest.log for everything.
- Fabric Loader also reads `fabric.log.level` and `fabric.log.file` (src: fabric-loader `impl/util/SystemProperties.java`).
- Per-mod debug logging (fabric-docs `develop/debugging.md`): create `log4j-dev.xml` at the project root and add it with `loom.log4jConfigs.from "log4j-dev.xml"`:
  ```xml
  <Configuration><Loggers>
    <Logger name="refmod" level="debug" additivity="false"><AppenderRef ref="SysOut"/><AppenderRef ref="ServerGuiConsole"/></Logger>
  </Loggers></Configuration>
  ```
  Use `LoggerFactory.getLogger("<modid>")` (SLF4J) so this applies.
- Thread names in log lines tell you the side: `Render thread` is the client and `Server thread` the integrated or dedicated server. Client gametests add a `Test thread`.

## Crash reports

- Path: `crash-reports/crash-<yyyy-MM-dd_HH.mm.ss>-server.txt` (server, watchdog) or `-client.txt` (client) under the game dir (src: common `server/MinecraftServer.java` L770, `server/dedicated/ServerWatchdog.java` L62; client `Minecraft.java` L982).
- Anatomy (src: common `CrashReport.java#getFriendlyReport`, `SystemReport.java`):
  1. Header `---- Minecraft Crash Report ----` plus a joke comment.
  2. `Time:`, then `Description:` (e.g. "Ticking entity", "Exception in server tick loop", "Initializing game", "Watching Server").
  3. The **root exception and stack trace**. Read this first and find the first frame in your package. Mixin-injected frames show as `handler$zza000$refmod$onTick` and similar.
  4. "A detailed walkthrough of the error...", then `-- Head --` (Thread and stacktrace), then category blocks such as `-- Entity being ticked --`, `-- Block being ticked --`, `-- Affected level --` (coordinates, entity type).
  5. `-- System Details --`: Minecraft Version / Version ID, OS, Java Version (should be 25), JVM Flags, **Debug Flags** (`-DMC_DEBUG_*`), memory, CPUs, and **`Fabric Mods`** (every loaded mod with version, added by `fabric-crash-report-info-v1`), then server/world details.
- A JVM-level crash (native, GPU driver) produces `hs_err_pid*.log` in the working dir, not a crash report.
- `ServerWatchdog`: "A single server tick took X seconds (should be max Y)", then a crash report with **all thread dumps**. This is how you find deadlocks and infinite loops on the server thread.
- Client force-crash for testing: hold the `key.debug.crash` mapping, F3+C by default. In 26.x debug keys are rebindable `KeyMapping`s in `Options` (`keyDebugCrash`, `keyDebugReloadResourcePacks`, ...), category DEBUG.
- Fabric Loader dependency errors (missing or incompatible mods) are not crash reports. They are a "Incompatible mods found!" GUI or log section with a resolution list.

## Common 26.x failure signatures

- `NoSuchFieldError` / `NoSuchMethodError` / `ClassNotFoundException` naming Yarn or intermediary (`class_1234`, `method_5678`, `net.minecraft.entity.player.PlayerEntity`): a 1.21.x mod jar on 26.x, or a dependency built for obfuscated MC.
- `Mixin apply for mod X failed ... InvalidInjectionException: @Inject annotation on Y could not find any targets`: the target signature changed. Check the 26.3 source and the mixin export (6.2).
- `Not bootstrapped`: a unit test that touches registries without `Bootstrap.bootStrap()`.
- `Registry is already frozen` / `Trying to access unbound value`: registering too late (outside `onInitialize`), or reading a tag or holder before a server has loaded data.
- Client-only class loaded on the dedicated server (`ClassNotFoundException: net.minecraft.client.*`): common code references client classes. The smoke test (`headless-server.md`) catches this.
