<!-- dte:A2,A1 -->

# Fabric Loader API (src: loader-jar `net/fabricmc/loader/api/*`, javap)

Part of [Fabric toolchain](README.md): scope, sources and the other parts are there.

```java
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.api.EnvType;

FabricLoader fl = FabricLoader.getInstance();
fl.isModLoaded("sodium");                         // boolean; also true for `provides` aliases
fl.getModContainer("example-mod")                  // Optional<ModContainer>
  .map(c -> c.getMetadata().getVersion().getFriendlyString());
fl.getAllMods();                                   // Collection<ModContainer>
fl.getConfigDir();                                 // Path: <gameDir>/config   (getConfigDirectory(): File, legacy)
fl.getGameDir();                                   // Path                      (getGameDirectory(): File, legacy)
fl.isDevelopmentEnvironment();                     // true when -Dfabric.development=true (Loom runs)
fl.getEnvironmentType() == EnvType.CLIENT;         // PHYSICAL side: CLIENT or SERVER
fl.getRawGameVersion();                            // "26.3"
fl.getGameInstance();                              // MinecraftServer (dedicated) or Minecraft (client); avoid
fl.getLaunchArguments(boolean sanitize);
fl.getObjectShare();                               // cross-mod key/value: get/put/putIfAbsent/remove/whenAvailable("modid:key", (k,v)->{})
fl.getMappingResolver();                           // useless on 26.x: runtime namespace is "official" == Mojang names

// Custom entrypoints
List<MyApi> apis = fl.getEntrypoints("example-mod:api", MyApi.class);
for (EntrypointContainer<MyApi> c : fl.getEntrypointContainers("example-mod:api", MyApi.class)) {
    c.getProvider().getMetadata().getId(); c.getEntrypoint(); c.getDefinition();
}
fl.invokeEntrypoints("example-mod:api", MyApi.class, api -> api.register(registry));
```

- `ModContainer`: `getMetadata()`, `getRootPaths()`, `findPath("assets/x/y.json")` returning `Optional<Path>` (the safe way to read your own jar's files), `getOrigin()`, `getContainingMod()`, `getContainedMods()`. `getRootPath()`/`getPath()` are deprecated.
- `ModMetadata`: `getId, getVersion, getName, getDescription, getAuthors, getContributors, getContact, getLicense, getIconPath(size), getEnvironment, getProvides, getDependencies, getDepends/getRecommends/getSuggests/getConflicts/getBreaks, getCustomValue(key)` (returns a `CustomValue` tree: `getAsObject/getAsArray/getAsString/getAsNumber/getAsBoolean`), `containsCustomValue`.
- `Version.parse(String)` and `SemanticVersion.parse(String)`, `VersionPredicate.parse(">=1.2")`, for version checks against other mods.
- Initializer interfaces: `net.fabricmc.api.ModInitializer#onInitialize()`, `ClientModInitializer#onInitializeClient()`, `DedicatedServerModInitializer#onInitializeServer()`, `net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint#onPreLaunch()`.
- `@Environment(EnvType.CLIENT)` / `@EnvironmentInterface` (`net.fabricmc.api`) are still present. Loader strips annotated members on the wrong side unless `-Dfabric.disableEnvironmentStrip=true` is set. With split source sets you should rarely need them.

**Physical vs logical side:** `getEnvironmentType()` reports the physical side. In singleplayer, the integrated server runs inside the CLIENT environment, so server logic must check `level.isClientSide()` (verified in `common net/minecraft/world/level/Level.java`) or run in server events. It must never branch on EnvType.

## Loader system properties (loader-jar `SystemProperties`)

`fabric.development`, `fabric.side`, `fabric.modsFolder`, `fabric.addMods` (extra mod paths), `fabric.gameVersion`, `fabric.log.level`, `fabric.log.file`, `fabric.classPathGroups` (set by Loom from `loom.mods`), `fabric.disableEnvironmentStrip`, `fabric.debug.disableModIds`, `fabric.debug.logClassLoad`, `fabric.debug.logClassLoadErrors`, `fabric.debug.logTransformErrors`, `fabric.debug.throwDirectly`, `fabric.debug.disableClassPathIsolation`, `fabric.debug.disableModShuffle`, `fabric.debug.loadLate`, `fabric.debug.replaceVersion`, `fabric.debug.discoveryTimeout`, `fabric.debug.resolutionTimeout`, `fabric.loader.useCompatibilityClassLoader`, `fabric.noGui` (no Swing error window), `fabric.unitTest`.
