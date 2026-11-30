<!-- dte:A2,A1 -->
# Testing and debugging Fabric mods on 26.x

Scope: server gametests, client gametests, JUnit unit tests, headless dedicated-server smoke tests, logs, crash reports, mixin debugging, profiling and hot reload for this repo's Fabric mods. Verified 2026-11-14 against Minecraft 26.3 (decompiled source), Fabric API branch 26.3 (`fabric-gametest-api-v1`, `fabric-client-gametest-api-v1` and their testmods), fabric-docs `develop/automatic-testing.md`, and Loom `dev/1.19` source.

Short source paths used below:
- `common` = `/tmp/claude-0/mcsrc/common/`
- `client` = `/tmp/claude-0/mcsrc/client/`
- `fapi` = `/tmp/claude-0/mcsrc/fabric-api/`
- `loom` = FabricMC/fabric-loom `dev/1.19`

## Parts

- [server-gametests.md](server-gametests.md): How 26.x gametests work, declaring tests with Fabric API, structures, test environments and JSON-defined tests, running and reports, gotchas.
- [gametest-helper.md](gametest-helper.md): The `GameTestHelper` cheat sheet.
- [client-gametests.md](client-gametests.md): Client gametests: the model, the API, headless in CI.
- [unit-tests.md](unit-tests.md): Unit tests with fabric-loader-junit.
- [headless-server.md](headless-server.md): The headless dedicated-server smoke test.
- [logs-and-crash-reports.md](logs-and-crash-reports.md): Log files, crash reports, common 26.x failure signatures.
- [debugging-tools.md](debugging-tools.md): IDE, mixin debugging, Loader debug properties, in-game commands and keys, `MC_DEBUG_*` flags, profiling, hot reload; the copy-paste test and debug block for `gradle/fabric-mod.gradle`.

## What this repo already has

`gradle/fabric-mod.gradle`, applied by every `mods/<id>/build.gradle`:
```groovy
fabricApi {
	configureTests {
		createSourceSet = true
		modId = "${project.mod_id}-test"
		enableGameTests = true
		enableClientGameTests = true
		eula = true
	}
}
test { useJUnitPlatform() }
```
- `mods/refmod/src/gametest/{java,resources}`: a separate test mod (`refmod-test`) with its own `fabric.mod.json` and entrypoints `fabric-gametest` and `fabric-client-gametest`.
- **No `fabric-loader-junit` dependency yet.** Add it before writing `src/test/java` tests (`unit-tests.md`).

Commands (do NOT run Gradle in `/home/user/minecraft` while other agents are using it):

| Command | What runs | Run dir |
|---|---|---|
| `./gradlew :refmod:build` | compile, JUnit `test`, then **`runGameTest`** (Loom wires `check.dependsOn runGameTest`) | `mods/refmod/build/run/gameTest/` |
| `./gradlew :refmod:runGameTest` | server gametests only | same |
| `./gradlew :refmod:runClientGameTest` | client gametests (real client window; xvfb in CI) | `mods/refmod/build/run/clientGameTest/` (deleted before each run by `deleteGameTestRunDir`) |
| `./gradlew :refmod:runServer` / `runClient` | normal dev runs | `mods/refmod/run/` |

Run config names are `gameTest` and `clientGameTest`, so the tasks are `runGameTest` and `runClientGameTest`. **Not** `runGametest`: that is the name inside Fabric API's own build. (src: loom `configuration/fabricapi/FabricApiTesting.java`)

## Where to look

- `/tmp/claude-0/mcsrc/fabric-api/fabric-gametest-api-v1/src/{main,testmod}`
- `/tmp/claude-0/mcsrc/fabric-api/fabric-client-gametest-api-v1/src/{client,testmodClient}` (javadoc in `api/client/gametest/v1/**`)
- `/tmp/claude-0/mcsrc/common/net/minecraft/gametest/framework/` (`GameTestHelper`, `TestData`, `TestEnvironmentDefinition`, `TestCommand`, `GameTestMainUtil`)
- `/tmp/claude-0/mcsrc/fabric-docs/develop/automatic-testing.md`, `develop/debugging.md`, `develop/loom/{fabric-api,production-run-tasks}.md`, `reference/latest/{build.gradle,src/gametest,src/test}`
- `/tmp/claude-0/mcsrc/fabric-api/.github/workflows/build.yml` (server_test and client_test jobs) and `build-logic/src/main/groovy/fabric-api.root-testing.gradle`
- Loom: `configuration/fabricapi/FabricApiTesting.java`, `task/AbstractRunTask.java` (xvfb), `task/prod/*ProductionRunTask.java`, `src/main/resources/log4j2.fabric.xml`
