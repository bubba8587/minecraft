<!-- dte:A2,A1 -->

# Development environment tips and logging

Part of [Fabric toolchain](README.md): scope, sources and the other parts are there.

## Development environment tips

- IntelliJ IDEA 2025.3+ with the **Minecraft Development** plugin (MCDev). It gives mixin target completion, copying class tweaker entries (`Copy / Paste Special > AW Entry`), and mixin inspections. Eclipse needs 2025-12+ for Java 25.
- https://mcsrc.dev decompiles any MC version in the browser (Vineflower to WASM) and copies mixin targets and class tweaker lines via right-click "Copy Class Tweaker / Access Widener".
- **Hotswap**: start the run config in Debug mode, then Build Project (Ctrl+F9). A plain JDK can only change method bodies. The **JetBrains Runtime** (JBR 25) with `-XX:+AllowEnhancedClassRedefinition` can add and remove methods, fields and classes. JBR replaces DCEVM, which does not exist for 25. Point the run config's JRE at JBR.
- **Mixin hotswap**: add `-javaagent:"<absolute path to sponge-mixin-0.17.5+mixin.0.8.7.jar>"` to the run config VM options. Find the path under External Libraries; it lives in `~/.gradle/caches/modules-2/files-2.1/net.fabricmc/sponge-mixin/`. Or set `-Dmixin.hotSwap=true` (UNVERIFIED whether the agent is still required with that).
- Reload in game: `F3+T` reloads assets, `/reload` reloads data.
- Logs are in `run/logs/latest.log` (also `debug.log`), crash reports in `run/crash-reports/`, and mixin exports in `run/.mixin.out/` (see `../mixins/README.md`).
- Reproducing a production environment: build the jar and use `ServerProductionRunTask`/`ClientProductionRunTask`, or drop it into a real Fabric install. On 26.x, dev and prod names are identical (no intermediary), so "works in dev, breaks in prod" now mostly comes from classpath grouping or missing `include`d dependencies, not remapping.
- Run multiple clients by defining a second run (`source-sets-and-runs.md#run-configurations`), each with its own `runDirectory` and `--username`.
- RenderDoc: set `fabric.loom.renderdoc.enabled=true` in gradle.properties, then run `runClientRenderDoc`.

## Logging

- Use SLF4J. Loader and MC put it on the classpath, backed by log4j2.
  ```java
  public static final Logger LOGGER = LoggerFactory.getLogger("example-mod"); // org.slf4j
  // or vanilla's helper: com.mojang.logging.LogUtils.getLogger()  (logger named after the calling class)
  LOGGER.info("Loaded {} entries", n); LOGGER.debug(...); LOGGER.warn("x", throwable);
  ```
- `debug` is hidden by default. In dev, add `log4j-dev.xml` at the project root and set `loom.log4jConfigs.from "log4j-dev.xml"`:
  ```xml
  <Configuration><Loggers>
    <Logger name="example-mod" level="debug" additivity="false">
      <AppenderRef ref="SysOut"/><AppenderRef ref="ServerGuiConsole"/>
    </Logger>
  </Loggers></Configuration>
  ```
- Loader's own verbosity is controlled by `-Dfabric.log.level=debug`.
- Keep production logs quiet: use `info` only for one-time startup facts, and `warn`/`error` when something is actually wrong.
