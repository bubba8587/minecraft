<!-- dte:A2,A1 -->

# Unit tests (fabric-loader-junit)

Part of [Testing and debugging](README.md): scope, sources and the other parts are there.

Add to `gradle/fabric-mod.gradle`:
```groovy
dependencies {
	testImplementation "net.fabricmc:fabric-loader-junit:${project.loader_version}"   // 0.20.1 exists; brings junit-jupiter-engine + junit-platform-launcher (runtime)
}
test {
	useJUnitPlatform()                 // already present
	// systemProperty 'fabric.side', 'server'   // default is CLIENT (see below)
}
```
- `fabric-loader-junit` registers a JUnit `LauncherSessionListener` that boots **Knot**, with `fabric.development=true` and `fabric.unitTest=true`.
- Test classes therefore load through Fabric's class loader, with **mixins and class tweakers applied**.
- The side defaults to CLIENT and can be overridden with `-Dfabric.side=server`. (src: fabric-loader `junit/.../FabricLoaderLauncherSessionListener.java`)
- **Mod entrypoints do not run.** The fabric-docs example calls its own `BeanTypes.register()` in `@BeforeAll`.
- It is pinned to JUnit BOM 5.10.0. On Gradle 9 the `junit-platform-launcher` runtime dependency is required, and fabric-loader-junit supplies it.

Registry-dependent classes need a bootstrap. Without it you get `IllegalArgumentException: Not bootstrapped (called from registry ResourceKey[minecraft:root / minecraft:game_event])` from `ExceptionInInitializerError`, the first time something touches `Items`, `Blocks`, or `BuiltInRegistries`.
```java
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

class MyCodecTest {
	@BeforeAll
	static void beforeAll() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		MyModRegistries.register();     // your own static registration, if the test needs it
	}

	@Test
	void stackTemplate() {
		ItemStackTemplate t = new ItemStackTemplate(Items.DIAMOND, 65);   // 26.x immutable stack template
		Assertions.assertTrue(t.is(Items.DIAMOND));
		Assertions.assertEquals(65, t.count());
	}
}
```
(src: fabric-docs `reference/latest/src/test/java/com/example/docs/codec/BeanTypeTest.java`; common `net/minecraft/server/Bootstrap.java`, `SharedConstants.java#tryDetectVersion`)

What is usable after `Bootstrap.bootStrap()`:
- Built-in static registries and their contents (`BuiltInRegistries.*`, `Items`, `Blocks`, `EntityTypes`, `DataComponents`)
- Codecs, `JsonOps`/`NbtOps`, `Component`, `Identifier`, `BlockState` properties, `ItemStackTemplate`, `ItemStack` basics, and math utils.

What is not usable:
- Anything needing a `ServerLevel` or `MinecraftServer`, dynamic registries (biomes, enchantments, damage types, recipes, loot: these load from datapacks), tags (unbound until a server loads them), or client classes that touch rendering or `Minecraft.getInstance()`.
- Use gametests for those.
- `Bootstrap.validate()` also checks translations and attributes; normally skip it.

Gotchas:
- Tests live in `src/test/java`. The `test` source set sees `main`. With `splitEnvironmentSourceSets()` it does **not** see `client` classes unless you add `sourceSets.client.output` to the test classpath (UNVERIFIED whether Loom does this automatically).
- Keep pure logic in plain classes without Minecraft types so most tests need no bootstrap.
