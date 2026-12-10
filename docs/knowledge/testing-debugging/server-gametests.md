<!-- dte:A2,A1 -->

# Server gametests (`fabric-gametest-api-v1`)

Part of [Testing and debugging](README.md): scope, sources and the other parts are there.

## How 26.x gametests work (vanilla model since 1.21.5)

Vanilla now stores tests in **registries**:
- `Registries.TEST_FUNCTION` (static, `BuiltInRegistries.TEST_FUNCTION`): `Consumer<GameTestHelper>` code.
- `Registries.TEST_INSTANCE` (dynamic, datapack `data/<ns>/test_instance/*.json`): a `GameTestInstance`. Types are registered in `TEST_INSTANCE_TYPE`: `minecraft:function` (`FunctionGameTestInstance`, runs a test function) and `minecraft:block_based` (`BlockBasedTestInstance`, driven by in-world test blocks).
- `Registries.TEST_ENVIRONMENT` (dynamic, `data/<ns>/test_environment/*.json`): a `TestEnvironmentDefinition` that sets world state up and tears it down. Built-in `minecraft:default` is `{"type":"minecraft:all_of","definitions":[]}`.

(src: common `net/minecraft/gametest/framework/{GameTestInstance,FunctionGameTestInstance,TestEnvironmentDefinition,GameTestEnvironments,TestData}.java`; vanilla-jar `data/minecraft/test_instance/always_pass.json`)

Old-style `@GameTest(template=...)`, `@GameTestGenerator`, `@BeforeBatch`, `TestContext`, `FabricGameTest` and `FabricGameTest.EMPTY_STRUCTURE` (Yarn/1.21.4 era) are all **gone**.

## Declaring tests with Fabric API

Fabric's annotation is `net.fabricmc.fabric.api.gametest.v1.GameTest`, not a vanilla annotation.
- Annotated methods on a class listed under the `fabric-gametest` entrypoint are auto-registered:
  - as a `TEST_FUNCTION` in `onInitialize`, and
  - as a `FunctionGameTestInstance` in `TEST_INSTANCE`, injected when dynamic registries load (mixin `RegistryDataLoaderMixin`).
- Registration happens only if `-Dfabric-api.gametest` is set **or** you are in a dev environment. That is why tests show up in `/test` in a normal `runClient`.
- (src: fapi `fabric-gametest-api-v1/src/main/java/net/fabricmc/fabric/impl/gametest/{FabricGameTestModInitializer,TestAnnotationLocator}.java`)

Rules, enforced by `TestAnnotationLocator.validateMethod` unless the class implements `CustomTestMethodInvoker`:
- `public`, non-`static`, returns `void`, exactly one parameter of type `net.minecraft.gametest.framework.GameTestHelper`.
- Superclass methods are scanned too.
- **Test id** = `<providing mod id>:<snake_case(SimpleClassName + "_" + methodName)>`. For example `RefModGameTest#placesStone` in mod `refmod-test` becomes `refmod-test:ref_mod_game_test_places_stone`. Use this id with filters and `/test run`.

Annotation attributes and defaults (they map 1:1 onto vanilla `TestData`):
```java
@GameTest(
	environment = "minecraft:default",            // TEST_ENVIRONMENT id
	dimension = "minecraft:overworld",
	structure = "fabric-gametest-api-v1:empty",   // 8x8x8 air box (data/fabric-gametest-api-v1/gametest/structure/empty.snbt)
	maxTicks = 20,                                // timeout; raise it for anything that waits
	setupTicks = 0,
	required = true,                              // false: failure doesn't fail the suite
	rotation = Rotation.NONE,
	manualOnly = false,
	maxAttempts = 1,
	requiredSuccesses = 1,
	skyAccess = false,                            // false: enclosed in barriers
	padding = 1                                   // NB: vanilla JSON default is 0, Fabric annotation default is 1
)
```

Example (pattern from fapi testmod `ExampleFabricTestSuite.java`):
```java
package io.github.bubba8587.refmod.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;     // 26.x: constants live in EntityTypes, not EntityType
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

public class RefModGameTest {
	@GameTest
	public void placesStone(GameTestHelper helper) {
		helper.setBlock(1, 1, 1, Blocks.STONE);              // coords are RELATIVE to the test structure origin
		helper.assertBlockPresent(Blocks.STONE, 1, 1, 1);
		helper.succeed();                                     // must succeed, or it times out at maxTicks and fails
	}

	@GameTest(structure = "refmod-test:diamond_on_floor", maxTicks = 100)
	public void structureLoads(GameTestHelper helper) {
		helper.succeedWhen(() -> helper.assertBlock(new BlockPos(0, 1, 0),
				b -> b == Blocks.DIAMOND_BLOCK, b -> Component.literal("expected diamond")));
	}

	@GameTest(dimension = "minecraft:the_nether")
	public void inNether(GameTestHelper helper) {
		helper.assertTrue(helper.getLevel().dimension() == Level.NETHER, "not in nether");
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void zombieBurns(GameTestHelper helper) {
		helper.setTime(6000);
		var z = helper.spawn(EntityTypes.ZOMBIE, 2, 2, 2);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(z.isOnFire(), "zombie not burning"))
			.thenSucceed();
	}
}
```

`CustomTestMethodInvoker`: per-test setup, extra parameters, and bypassing validation. Example from fabric-docs `reference/latest/src/gametest/.../EntityAttributesGameTest.java` and the fapi testmod `CustomTestInvokerTest.java`:
```java
public class MyTests implements CustomTestMethodInvoker {
	@GameTest
	public void hasDiamond(GameTestHelper helper, Block block) {   // 2 params allowed because the class is an invoker
		helper.succeedWhen(() -> helper.assertBlockPresent(block, 0, 1, 0));
	}

	@Override
	public void invokeTestMethod(GameTestHelper helper, Method method) throws ReflectiveOperationException {
		helper.setBlock(0, 1, 0, Blocks.DIAMOND_BLOCK);   // structure is already placed at this point
		method.invoke(this, helper, Blocks.DIAMOND_BLOCK);
	}
}
```
A `GameTestAssertException` thrown from the method is re-thrown unwrapped (`InvocationTargetException` is unwrapped for `RuntimeException`s).

`src/gametest/resources/fabric.mod.json` (already present in refmod):
```json
{ "schemaVersion": 1, "id": "refmod-test", "version": "1.0.0", "environment": "*",
  "entrypoints": {
    "fabric-gametest": ["io.github.bubba8587.refmod.test.RefModGameTest"],
    "fabric-client-gametest": ["io.github.bubba8587.refmod.test.RefModClientGameTest"] } }
```
The test mod's mod id becomes the test namespace. Classes not listed under `fabric-gametest` are ignored, and a listed class with no `@GameTest` methods only logs a warning.

## Structures (`.snbt` / `.nbt`)

Where structures are looked up, via `StructureTemplateManager` sources (src: common `world/level/levelgen/structure/templatesystem/StructureTemplateManager.java`; fapi mixin `StructureTemplateManagerMixin`):
1. The world's `generated/<ns>/structure/<path>.nbt`, which is what structure blocks save to.
2. Vanilla resources: `data/<ns>/structure/<path>.nbt` (gzipped NBT).
3. **Fabric adds** `data/<ns>/gametest/structure/<path>.snbt` (text SNBT, data-fixed from its `DataVersion`).

`@GameTest(structure = "refmod-test:diamond_on_floor")` finds `src/gametest/resources/data/refmod-test/gametest/structure/diamond_on_floor.snbt` or `.../data/refmod-test/structure/diamond_on_floor.nbt`. Dots are fine in the path, e.g. `exampletestsuite.diamond`.

SNBT shape (fapi `testmod/resources/data/fabric-gametest-api-v1-testmod/gametest/structure/exampletestsuite.diamond.snbt`):
```
{
    DataVersion: 2730,                 // any old version is data-fixed up; 26.3 world_version is 5023
    size: [8, 8, 8],
    data: [ {pos: [0, 0, 0], state: "minecraft:polished_andesite"}, ... ],
    entities: [],
    palette: [ "minecraft:polished_andesite", "minecraft:diamond_block", "minecraft:air" ]
}
```
(This is the `NbtUtils.structureToSnbt` format: `data` lists every block, and `palette` holds the strings. `NbtUtils.snbtToStructure` reads it.)

Making a structure:
- `/test export*` and `/test create` export via `StructureUtils.testStructuresTargetDir`. **Nothing sets that in Fabric 26.3** (a property `fabric-api.gametest.structures.output-dir` appears in fapi's build.gradle but no Java code reads it), so export prints "Test structure exporting is disabled".
- Workaround A: build the structure in `runClient`, save it with a Structure Block (SAVE mode, name `refmod-test:foo`), then copy `run/saves/<world>/generated/refmod-test/structure/foo.nbt` to `src/gametest/resources/data/refmod-test/structure/foo.nbt`.
- Workaround B: run the client with `-DMC_DEBUG_ENABLED -DMC_DEBUG_SAVE_STRUCTURES_AS_SNBT` (vanilla debug flags, see `debugging-tools.md#vanilla-mc_debug-flags`). Structure blocks then save `.snbt` to `generated/<ns>/structure/`. Copy that to `.../gametest/structure/`.
- For simple cases skip structures entirely: use the default empty structure and `helper.setBlock` in code.

## Test environments and JSON-defined tests

Environment definition types (src: common `TestEnvironmentDefinition.java`):

| type | fields |
|---|---|
| `all_of` | `definitions: [env, ...]` |
| `clock_time` | `clock: <world_clock>`, `time: int` (26.x has `WorldClock`s, replacing a single day time) |
| `difficulty` | `difficulty` |
| `function` | `setup?: <function id>`, `teardown?: <function id>`; run at permission level GAMEMASTER |
| `game_rules` | `rules: { ... }` (GameRuleMap) |
| `timeline_attributes` | `timelines: [<timeline id>...]` |
| `weather` | `weather: "clear" | "rain" | "thunder"` |

`src/gametest/resources/data/refmod-test/test_environment/rainy_peaceful.json`:
```json
{ "type": "minecraft:all_of", "definitions": [
  { "type": "minecraft:weather", "weather": "rain" },
  { "type": "minecraft:difficulty", "difficulty": "peaceful" } ] }
```
Use it with `@GameTest(environment = "refmod-test:rainy_peaceful")`. The registry lookup is `getOrThrow`, so a typo crashes test registration at world load.

A pure-datapack test, which needs no Java (`TestData.CODEC` fields; `function` must already exist in `TEST_FUNCTION`, or use `minecraft:block_based`):
```json
// data/<ns>/test_instance/my_test.json
{ "type": "minecraft:block_based", "environment": "minecraft:default",
  "structure": "<ns>:my_test", "max_ticks": 100,
  "setup_ticks": 0, "required": true, "rotation": "none", "manual_only": false,
  "max_attempts": 1, "required_successes": 1, "sky_access": false, "padding": 0 }
```
Block-based tests use the in-world Test Block (start/log/accept/fail modes) inside the structure. Running datapack tests on the vanilla test server: `GameTestMainUtil` options `--universe`, `--report <file>`, `--tests <ns:glob*>`, `--verify`, `--repeatCount`, `--packs <dir>`. Fabric replaces this entry point with its own system properties.

## Running and reports

JVM system properties (src: fapi `impl/gametest/GameTestSystemProperties.java`, `FabricGameTestRunner.java`, mixin `server/MainMixin.java`):

| Property | Effect |
|---|---|
| `-Dfabric-api.gametest` | The dedicated server launches `GameTestServer` instead of a normal server. **The EULA check is bypassed.** Experimental features are on. It exits when done, and exits with **-1 if the server fails to start** (otherwise Gradle would pass with zero tests). |
| `-Dfabric-api.gametest.report-file=<path>` | Writes a JUnit-style XML (`JUnitLikeTestReporter`, parent dirs created). |
| `-Dfabric-api.gametest.filter=<selector>` | Namespaced id selector with wildcards, e.g. `refmod-test:*`, `refmod-test:ref_mod_game_test_places_*`. |
| `-Dfabric-api.gametest.verify=true` | Runs selected tests 100 times per 90° rotation (catches flaky or rotation-dependent tests). Needs a filter. |

`GameTestServerMixin` makes `isDedicatedServer()` return true during gametests, so dedicated-only commands are registered and mods that check for a dedicated server behave as they would on one.

Loom's `configureTests` creates the `gameTest` run, inheriting `server`, with property `fabric-api.gametest` and run dir `build/run/gameTest`. It does **not** set a report file. Add one (put it *after* the `fabricApi { configureTests ... }` block, e.g. at the end of `gradle/fabric-mod.gradle`):
```groovy
loom {
	runs {
		named('gameTest') {
			vmArg "-Dfabric-api.gametest.report-file=${project.layout.buildDirectory.file('test-results/gametest/TEST-gametest.xml').get().asFile}"
			// vmArg "-Dfabric-api.gametest.filter=${project.mod_id}-test:*"
		}
	}
}
tasks.named('runGameTest') {
	outputs.file(project.layout.buildDirectory.file('test-results/gametest/TEST-gametest.xml'))
}
```
- Putting it under `build/test-results/**` lets CI report actions and the `upload-artifact` step from `../publishing/README.md` pick it up.
- A Gradle-only ad-hoc filter: `./gradlew :refmod:runGameTest -Dfabric-api.gametest.filter=...`. This does NOT forward to the forked JVM. Use a project property instead: `if (project.hasProperty('gtFilter')) vmArg "-Dfabric-api.gametest.filter=${project.gtFilter}"`.

Note for multi-mod builds: gametests run per subproject with only that mod and its test mod on the classpath.

In-game (`runClient`, dev env): tests are registered, so:
- `/test run <id>`, `/test runmultiple <id> [n]`, `/test runclosest`, `/test runthese`, `/test runthat`, `/test runfailed`
- `/test verify <id>`, `/test locate <id>`
- `/test resetclosest`, `/test clearall`, `/test stop`, `/test pos`
- `/test create <id> [w h d]`

(src: common `gametest/framework/TestCommand.java`). This is the fastest way to iterate on one test visually.

## Gotchas

- Forgetting `helper.succeed()` makes the test fail with a timeout after `maxTicks` (default **20 ticks = 1 s**).
- Coordinates are relative, and y=0 is the structure's floor layer. The default empty structure is 8×8×8 of air, and the test is enclosed in barriers unless `skyAccess = true`.
  - The barrier ceiling blocks the heightmaps and `canSeeSky`, so any test of something that reads the sky (a heightmap like `MOTION_BLOCKING_NO_LEAVES`, `canSeeSky`, sun-burning, "under the sky" rules) needs `skyAccess = true` (found 2026-11-29 with the creeper cave rules). Anything built from a heightmap (a camp, a yard) lands on the roof without it.
  - The walls stand one block outside the area. The game test server's grid (`StructureGridSpawner`, `clearOnBatch` false) only moves forward, so no later test reuses a spot: what a test leaves above or below its area reaches nobody, but a build wider than its area reaches the neighbour 5 blocks over.
- Tests in one batch run in parallel in the same world, so do not depend on global state such as game rules or time unless you use an environment. `setTime` affects the whole level. Batches are grouped by `environment` (vanilla `GameTestBatchFactory` keys batches on environment + dimension), so giving a test its own environment (an empty `{"type":"minecraft:all_of","definitions":[]}` file is enough) runs it alone: useful when tests can hear or see each other (game-event listeners reach 16 blocks, across neighbouring test structures).
- Registry ids: use `Identifier` (26.x Mojang name, `net.minecraft.resources.Identifier`), never `ResourceLocation` (pre-1.21.11).
- Don't put gametest classes in `src/main`. With `createSourceSet = true` they stay out of the release jar.
- A "can a mob walk from A to B" check (`createPath(...).canReach()`) is bounded by the mob's follow range: `PathFinder` drops any node whose walked distance reaches it, and it sets a node's `walkedDistance` before checking the new route is better, so a node first reached the long way keeps the long distance. A zombie (follow range 35) in a Nether outpost's room needed a 36 budget for a 26.6-block walk up to the fire (found 2026-12-08). Layout checks give the walker a 64 follow range (Reworked Mobs' `Walks.zombie`); real mobs walk long routes in legs, re-pathing from where a partial path ends.
