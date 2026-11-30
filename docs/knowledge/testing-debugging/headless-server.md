<!-- dte:A2,A1 -->

# Headless dedicated-server smoke test

Part of [Testing and debugging](README.md): scope, sources and the other parts are there.

Goal: boot the server with the mod, reach "Done", then stop. This catches mixin apply failures, registry errors and missing dependencies on the server side, including client-class leaks into common code.

Option A: dev run with stdin. Loom's `runServer` passes `nogui` by default (`RunConfigSettings` "By default nogui is specified"), and `RunGameTask` forwards stdin.
```bash
mkdir -p mods/refmod/run && echo 'eula=true' > mods/refmod/run/eula.txt   # agreeing to https://aka.ms/MinecraftEULA
printf 'stop\n' | timeout 600 ./gradlew :refmod:runServer --console=plain | tee server.log
grep -q 'Done (' server.log && ! grep -qE 'ERROR|Exception|Mixin apply failed' server.log
```
`DedicatedServer` queues console lines (`consoleInput`) and drains them each tick, so a `stop` piped in before startup completes runs on the first tick. "Done (Xs)! For help, type \"help\"" is logged just before that (src: common `server/dedicated/DedicatedServer.java` L165-173, L246, L423-432). Grepping for `ERROR` is noisy; tune the patterns.

Option B: auto-stop entrypoint, the pattern Fabric API's CI uses (`runAutoTestServer` with `-Dfabric.autoTest`). Put it in the gametest source set:
```java
public class AutoStopServer implements DedicatedServerModInitializer {
	@Override public void onInitializeServer() {
		if (System.getProperty("refmod.autoTest") == null) return;
		int[] ticks = {0};
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (++ticks[0] == 50) {
				MixinEnvironment.getCurrentEnvironment().audit();   // force-load all mixin targets: fails on broken mixins
				server.halt(false);
			}
		});
	}
}
```
Register it under `"server"` in `src/gametest/resources/fabric.mod.json`, then:
```groovy
loom { runs { autoTestServer { inherit server; vmArg '-Drefmod.autoTest'; source sourceSets.gametest; runDir 'build/run/autoTest' } } }
```
(src: fapi `fabric-api-base/src/testmod/.../FabricApiAutoTestServer.java`, `build-logic/.../fabric-api.root-testing.gradle`). You still need an `eula.txt` in that run dir: write it in CI (`mkdir -p ... && echo eula=true > .../eula.txt`).

Option C: production server via the Fabric installer (closest to users):
```groovy
tasks.register('runProdServer', net.fabricmc.loom.task.prod.ServerProductionRunTask) {
	installerVersion = '1.1.2'          // required; latest on maven.fabricmc.net
	// loaderVersion / minecraftVersion default to the project's
	runDir = file('build/run/prodServer')
	programArgs.add('nogui')            // UNVERIFIED whether the prod task adds nogui itself
}
// dependencies { productionRuntimeMods "net.fabricmc.fabric-api:fabric-api:${fabric_api_version}" }
```
Then run `printf 'stop\n' | ./gradlew :refmod:runProdServer` after writing `build/run/prodServer/eula.txt`.

Vanilla server CLI (src: common `server/Main.java`):
- `--nogui`
- `--initSettings`: writes `server.properties` and `eula.txt`, then quits.
- `--universe <dir>`, `--world <name>`, `--port <n>`
- `--safeMode`: vanilla datapack only.
- `--forceUpgrade`, `--eraseCache`, `--recreateRegionFiles`, `--bonusChest`, `--demo`
- `--jfrProfile`, `--pidFile <path>`, `--serverId`

The EULA (`eula.txt`, `eula=true`) is required unless `-Dfabric-api.gametest` is set.

Useful `server.properties` for smoke tests:
- `level-type=minecraft:flat`
- `online-mode=false`
- `sync-chunk-writes=false` (much faster on Linux)
- `pause-when-empty-seconds` (default 60)
- `max-tick-time` (default 60000 ms; `ServerWatchdog` crashes the server if one tick exceeds it; `-1` disables it, useful while paused in a debugger)
