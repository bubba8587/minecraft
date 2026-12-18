<!-- dte:A2,A1 -->

# Client gametests (`fabric-client-gametest-api-v1`)

Part of [Testing and debugging](README.md): scope, sources and the other parts are there.

## Model

- Implement `net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest` (`void runTest(ClientGameTestContext context)`) and list it under the `fabric-client-gametest` entrypoint.
- Enabled by `-Dfabric.client.gametest`, which `configureTests` sets on the `clientGameTest` run, inheriting `client`, run dir `build/run/clientGameTest`, `--username Player0`.
- Tests run **sequentially** on a dedicated "Test thread". The game stays **paused** except inside wait calls.
- With a server running, there is exactly one server tick per client tick, and at most one client tick per frame.
- After each test the runner asserts that no world is open and no server is running. Always use try-with-resources on contexts.
- When all tests finish the client stops. The first uncaught exception is rethrown on the client thread, so the game crashes, the process exits with an error, and the Gradle task fails. Remaining tests do not run.
- (src: fapi `fabric-client-gametest-api-v1/src/client/java/.../api/client/gametest/v1/package-info.java`, `impl/client/gametest/FabricClientGameTestRunner.java`, `threading/ThreadingImpl.java`)

System properties:
- `fabric.client.gametest`: enables the tests.
- `fabric.client.gametest.modid=a,b`: runs only tests provided by those mod ids.
- `fabric.client.gametest.testModResourcesPath`: Loom sets this to the gametest resources dir; it is where `assertScreenshotEquals(...).save()` writes templates.
- `fabric.client.gametest.disableJoinAsyncStackTraces`

(src: `impl/client/gametest/TestSystemProperties.java`)

The fabric-docs warning about `-Dfabric.client.gametest.disableNetworkSynchronizer` is **stale**: no such property exists in the 26.3 source.

## API (`net.fabricmc.fabric.api.client.gametest.v1.*`)

`context.ClientGameTestContext`:
- Constants: `DEFAULT_TIMEOUT = 200` ticks (10 s), `NO_TIMEOUT = -1`.
- Waiting:
  - `waitTick()`, `waitTicks(n)`
  - `waitFor(Predicate<Minecraft>[, timeout])` returns ticks waited
  - `waitForScreen(Class<? extends Screen> | null)`
- Screens:
  - `setScreen(Supplier<Screen>)`
  - `clickScreenButton(translationKey)`, `tryClickScreenButton(key)`
- Screenshots:
  - `takeScreenshot(name | TestScreenshotOptions)` returns a `Path` under `<gameDir>/screenshots/`
  - `assertScreenshotEquals(templateName | TestScreenshotComparisonOptions)`
  - `assertScreenshotContains(template)` returns a `Vector2i` position
- Threads:
  - `runOnClient(FailableConsumer<Minecraft>)`
  - `computeOnClient(FailableFunction<Minecraft,T>)`
- Other: `getInput()` returns a `TestInput`; `worldBuilder()` returns a `TestWorldBuilder`; `restoreDefaultGameOptions()`.

`world.TestWorldBuilder`:
- `setUseConsistentSettings(bool)`
- `adjustSettings(Consumer<WorldCreationUiState>)`
- `create()` returns a `TestSingleplayerContext`
- `createServer([Properties])` returns a `TestDedicatedServerContext`

Consistent-settings defaults: FLAT world, seed `1`, no structures, `ADVANCE_TIME=false`, `ADVANCE_WEATHER=false`, `SPAWN_MOBS=false`, `RESPAWN_RADIUS=0`.

- **Turning monster spawning back on takes two steps.** `gamerule spawn_mobs true` alone leaves natural monster spawning off: the server's monster flag (`ServerChunkCache.spawnEnemies`, set by `MinecraftServer.updateMobSpawningFlags` from `spawn_mobs && spawn_monsters`) only refreshes when `spawn_monsters` or the difficulty changes, and the world was created with `spawn_mobs` false. Follow it with `gamerule spawn_monsters false` then `true`. (src: `ServerChunkCache.tickChunks`, `MinecraftServer.onGameRuleChanged`)
- Vanilla never spawns a monster within 24 blocks of the world spawn point (`NaturalSpawner.isRightDistanceToPlayerAndSpawnPoint`), which is where the test player starts: build anything that needs natural spawns elsewhere.
- `tick sprint` runs at 20 tps in a client test (one server tick per client tick), so it saves no time.

Contexts:
- `TestSingleplayerContext` (AutoCloseable): `getWorldSave()` returns a `TestWorldSave` (`getSaveDirectory()`, `open()`), plus `getConnection()` and `getServer()`.
- `TestServerContext`: `runCommand(String)`, `runOnServer(...)`, `computeOnServer(...)`, `waitFor(Predicate<MinecraftServer>[, timeout])`.
- `TestDedicatedServerContext` (AutoCloseable): a real dedicated server in the same JVM. `connect()` returns a `TestDedicatedServerConnection`.
  - Defaults: `online-mode=false`, `spawn-protection=0`, `max-players=1`, `sync-chunk-writes=false` on non-Windows.
  - **Needs `eula.txt` in the run dir.** `configureTests { eula = true }` writes it via the `acceptGameTestEula` task.
- `TestServerConnection`:
  - `waitForChunksDownload()`, `waitForChunksRender([waitForDownload][, timeout])`
  - `waitForClientboundPackets()`, `waitForServerboundPackets()`
  - `waitForClientboundEntityUpdates(EntityType, ...)`
  - `getClientPlayer()` (LocalPlayer), `getServerPlayer()`, `getClientLevel()`, `getServerLevel()`

`TestInput`:
- Keys: `holdKey` / `releaseKey` / `pressKey` / `holdKeyFor(..., ticks)` taking `KeyMapping`, `Function<Options,KeyMapping>` (e.g. `o -> o.keyUse`), `InputConstants.Key`, or an `int` key code.
- Modifiers: `holdControl`, `holdShift`, `holdAlt` and their releases.
- Mouse: `holdMouse` / `releaseMouse` / `pressMouse` / `holdMouseFor`, `scroll(amount | x, y)`, `setCursorPos`, `moveCursor`.
- Camera and text: `lookAt(yaw, pitch | BlockPos)`, `typeChar(codePoint)`, `typeChars(String)`.
- Window: `resizeWindow(w, h)`.
- **26.x uses SDL3, not GLFW, for input.** `InputConstants.KEY_T == 23` and `KEY_RETURN == 40` are SDL scancodes. Always use `InputConstants.KEY_*` constants or key mappings; never raw GLFW numbers from old examples. (src: client `com/mojang/blaze3d/platform/InputConstants.java`)
- **The left mouse button is 1, not 0** (SDL numbering): `pressMouse(InputConstants.MOUSE_BUTTON_LEFT)` clicks a screen button, and `AbstractWidget.isValidClickButton` accepts only `button() == 1`; a `MouseButtonInfo(0, 0)` click is silently ignored. Before a click on a screen, `setCursorPos` takes window pixels (GUI coordinates times the GUI scale). (src: client `net/minecraft/client/gui/components/AbstractWidget.java`)

Screenshot options:
- `TestScreenshotOptions.of(name)`
- `TestScreenshotComparisonOptions.of(templateName | NativeImage)` with `.withGrayscale()`, `.withRegion(x, y, w, h)`, `.withAlgorithm(TestScreenshotComparisonAlgorithm.exact() | meanSquaredDifference(f) | defaultAlgorithm())`, `.save()`, `.saveWithFileName(..)`
- Common to both: `.disableCounterPrefix()`, `.withSize(w, h)`, `.withDeltaTicks(f)`, `.withDestinationDir(path)`
- Templates are looked up in the test mod's resources at `templates/<name>.png`, e.g. `src/gametest/resources/templates/sound_button.png`.

Example (patterned on fapi testmod `ClientGameTestTest.java`):
```java
public class RefModClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("refmod-world");

			BlockPos pos = context.computeOnClient(mc -> BlockPos.containing(mc.player.position()).east(2).above(2));
			sp.getServer().runCommand("setblock %d %d %d minecraft:chest".formatted(pos.getX(), pos.getY(), pos.getZ()));
			context.waitFor(mc -> mc.level.getBlockState(pos).is(Blocks.CHEST));
			context.getInput().lookAt(pos);
			context.waitTick();
			context.getInput().pressKey(o -> o.keyUse);
			context.waitForScreen(ContainerScreen.class);
			context.setScreen(() -> null);
		}

		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
		     TestDedicatedServerConnection conn = server.connect()) {
			conn.waitForChunksRender();
			context.takeScreenshot("refmod-server");
		}
	}
}
```
Results of an action often appear only after a tick (`waitTick`) or a packet round trip (`waitForServerboundPackets` then `waitForClientboundPackets`). When debugging, take a screenshot first. 26.x client API differences: the current screen is `client.gui.screen()`, and the F3 overlay is `client.debugEntries.setOverlayVisible(bool)` (from the fapi testmod).

Per-tick measurements (steps, jerk, speed): a `takeScreenshot` inside the sampling loop can let several game ticks pass before the next `waitTick()` returns (seen: 3 ticks, so every item's step tripled for one sample). Read `mc.level.getGameTime()` with each sample and compare only samples exactly one tick apart, counting and bounding the skipped ones so the check can't go empty (`TotemsClientGameTest`, Gathering full inventory).

## Headless in CI

- Loom 1.19 dev run tasks (`AbstractRunTask`) automatically wrap **client** runs in `xvfb-run -a` when **env `CI` is set, the OS is Linux, and `xvfb-run` is on PATH** (`getUseXvfb()` can override this). GitHub Actions sets `CI=true`. (src: loom `task/AbstractRunTask.java` ~L180, `util/XVFBExistsValueSource.java`)
- Install: `sudo apt-get install -y xvfb`. Fabric API's CI also installs `mesa-vulkan-drivers` and runs a matrix over `preferredGraphicsBackend:"opengl"` and `"vulkan"` via `run/options.txt`.
- 26.x has a Vulkan backend. `PreferredGraphicsApi.DEFAULT` tries GL, then Vulkan; client args include `--graphicsBackend`, `--vulkanValidation`, `--renderDebugLabels`. (src: client `PreferredGraphicsApi.java`, `main/Main.java`)
- Upload `mods/*/build/run/clientGameTest/screenshots/` as an artifact with `if: ${{ !cancelled() }}`. The workflow is in `../publishing/github-actions.md#githubworkflowsbuildyml-build-and-test-on-push-and-pr`.

Production-environment variant (fabric-docs `reference/latest/build.gradle`). It runs the built jar through the real launcher path. On 26.x the mods collection defaults to the `jar` output plus `productionRuntimeMods`:
```groovy
dependencies {
	productionRuntimeMods "net.fabricmc.fabric-api:fabric-api:${project.fabric_api_version}"
}
tasks.register('runProductionClientGameTest', net.fabricmc.loom.task.prod.ClientProductionRunTask) {
	jvmArgs.add('-Dfabric.client.gametest')
	useXVFB = true   // default: true only on Linux with env CI set
	// runDir defaults to <project>/run
}
```
The test mod lives in the `gametest` source set, so it is not in the main jar. For a production client gametest, add the gametest jar to `mods` (e.g. `mods.from(tasks.named('gametestJar'))`; the task name is UNVERIFIED). Alternatively, keep production runs for smoke tests and dev runs for gametests.
