<!-- dte:A2,A1 -->

# Source sets, run configs, tasks

Part of [Fabric toolchain](README.md): scope, sources and the other parts are there.

## Split environment source sets

`splitEnvironmentSourceSets()` creates `src/client/java` and `src/client/resources`. `main` compiles against the **common** MC jar only, so any reference from `main` to `net.minecraft.client.*` (`Minecraft`, `Screen`, renderers) is a compile error. `client` sees both. Both are packaged into one jar. The manifest gets `Fabric-Loom-Split-Environment: true` and `Fabric-Loom-Client-Only-Entries: <list of client classes and files>` (src: built `mods/refmod/build/libs/refmod-0.1.0+26.3.jar`). Put client entrypoints and client mixin configs in `src/client`. `genSources` produces `genCommonSourcesWithVineflower` and `genClientOnlySourcesWithVineflower` (src: `/tmp/claude-0/gensrc.log`).

Always declare both source sets in `loom.mods { "<modid>" { sourceSet main; sourceSet client } }`. Otherwise Loader sees two classpath entries as different "mods" in dev, and resources or mixins from one half go missing (fabric-docs `loom/classpath-groups.md`).

## Run configurations

Default runs are `client` and `server`, giving the tasks `runClient` and `runServer`. All run in `run/` with `-Dfabric.development=true`. IDE run configs are generated when `.idea` exists (task `genEclipseRuns`; `vscode` gives `genVsCodeProject`). Fabric API DSL adds more:

```groovy
fabricApi {
    configureDataGeneration {       // -> run config "datagen" -> task runDatagen
        client = true               // run datagen with the client (needed for model/blockstate providers using client classes)
        outputDirectory = file("src/main/generated")   // default
        addToResources = true       // default: generated dir added to main resources
        createSourceSet = false     // true -> separate `datagen` source set; then set modId = "example-datagen"
        strictValidation = false    // -Dfabric-api.datagen.strict-validation
        createRunConfiguration = true
    }
    configureTests {                // -> runGameTest (server, run dir build/run/gameTest)
        createSourceSet = true      //    runClientGameTest (client, build/run/clientGameTest)
        modId = "example-mod-test"  // required when createSourceSet = true (source set `gametest`)
        enableGameTests = true
        enableClientGameTests = true
        eula = true                 // writes eula.txt (task acceptGameTestEula)
        clearRunDirectory = true    // task deleteGameTestRunDir
        username = "Player0"
    }
}
```

Datagen passes `-Dfabric-api.datagen`, `-Dfabric-api.datagen.output-dir=...` and `-Dfabric-api.datagen.modid=...`. Server gametests use `-Dfabric-api.gametest`. Client gametests use `-Dfabric.client.gametest` (and `fabric.client.gametest.testModResourcesPath`). (src: loom-jar `configuration/fabricapi/*` strings)

## Built-in Microsoft login (replaces DevAuth in most cases)

Loom 1.19 has the tasks `microsoftLogin` ("Logs in to Minecraft with a Microsoft account", device-code flow) and `microsoftLogout`. After logging in, `runClient` launches with your real account ("Using Microsoft account {} to launch Minecraft"). The token is stored encrypted in platform secure storage. Use `./gradlew runClient --offline` to skip it, or `--profile=<name>` for named accounts. On platforms without secure storage the stored account gets deleted. (src: loom-jar `task/launch/auth/*`, `AbstractRunTask` strings.) Exact persistence location: UNVERIFIED. An alternative third-party mod is "DevAuth Neo" (Modrinth slug `dev-auth-neo`, lists 26.3) as a `localRuntime` dependency. Its config is UNVERIFIED.

## Other tasks

- `genSources`: decompiles MC with Vineflower and attaches the sources in the IDE. Class tweaker and interface-injection changes need a Gradle refresh plus `genSources` to show up. Injected interfaces appear in the decompiled source, e.g. `public static class Properties implements net.fabricmc.fabric.api.item.v1.FabricItem.Properties` in `Item.java`.
- `downloadAssets`, `extractNatives`, `validateAccessWidener` (part of `check`), `migrateMappings`, `migrateClassTweakerMappings`, `exportClasspath`.
- Registrable task classes: `net.fabricmc.loom.task.FabricModJsonV1Task` (generate fabric.mod.json from a `json {}` block), `net.fabricmc.loom.task.DownloadTask` (`url`, `output`, `sha1`, `maxAge`), `net.fabricmc.loom.task.ValidateMixinNameTask` (checks the mixin class name matches its target; `source(sourceSets.main.output)`), `net.fabricmc.loom.task.tool.ModEnigmaTask`, `net.fabricmc.loom.task.prod.ClientProductionRunTask` / `ServerProductionRunTask` (`mods.from(...)`, `jvmArgs`, `programArgs`, `runDir`, `javaLauncher`, `useXVFB`, `tracy {}`; the server task also takes `installerVersion` (required), `loaderVersion` and `minecraftVersion`).

```groovy
tasks.register("runProductionClientGameTest", net.fabricmc.loom.task.prod.ClientProductionRunTask) {
    jvmArgs.add("-Dfabric.client.gametest")
    useXVFB = true       // default true on Linux when CI env var set; needs `apt install xvfb`
}
dependencies { productionRuntimeMods "net.fabricmc.fabric-api:fabric-api:${fabric_api_version}" }
```

## Caches and fixing them

- `~/.gradle/caches/fabric-loom` holds MC jars, assets and decompile caches for all projects. `.gradle/loom-cache` in the root project holds nested jars. `build/loom-cache` is per project.
- Corrupt cache: `./gradlew --refresh-dependencies` (or delete `~/.gradle/caches/fabric-loom/<mcversion>`).

## CI

The example-mod workflow (`.github/workflows/build.yml`) runs `actions/checkout@v6`, `gradle/actions/wrapper-validation@v6`, then `actions/setup-java@v5` with `java-version: '25'` and `distribution: 'microsoft'`, then `./gradlew build`, then uploads `build/libs/`.
