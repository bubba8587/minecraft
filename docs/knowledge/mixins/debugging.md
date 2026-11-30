<!-- dte:A2,A1 -->

# Debugging mixins and the most common crash causes

Part of [Mixins](README.md): scope, sources and the other parts are there.

## Debugging

JVM flags (add to `loom.runs.client.jvmArguments` or IDE VM options; property names from sm-jar `MixinEnvironment$Option`):

| Flag | Effect |
|---|---|
| `-Dmixin.debug.export=true` | Writes every transformed class to `run/.mixin.out/class/**.class`. Open them in IntelliJ to see the real result |
| `-Dmixin.debug.export.decompile=true` | Also decompiles the exports (needs a decompiler on the classpath; UNVERIFIED with Vineflower) |
| `-Dmixin.debug.export.filter=net.minecraft.world.entity.*` | Restricts which classes are exported |
| `-Dmixin.debug.verbose=true` | Verbose logging of mixin application |
| `-Dmixin.debug=true` | Enables all debug options |
| `-Dmixin.debug.countInjections=true` | Warns when `expect` is not met |
| `-Dmixin.debug.strict=true`, `-Dmixin.debug.verify=true` | Stricter checks; bytecode verification |
| `-Dmixin.checks=true` / `-Dmixin.checks.interfaces=true` | Checks that mixins implement their declared interfaces fully |
| `-Dmixin.dumpTargetOnFailure=true` | Dumps the target class bytes when an injection fails |
| `-Dmixin.hotSwap=true` | Mixin hot-swap agent support (see `../toolchain/dev-environment.md#development-environment-tips`) |
| `-Dmixin.ignoreRequired=true` | Turns `required` failures into warnings (diagnostic only) |

- `@Debug(export = true)` on one mixin class exports just its targets.
- `@Local(print = true)` dumps the available locals at the injection point.
- Loader extras: `-Dfabric.debug.logTransformErrors=true`, `-Dfabric.debug.logClassLoadErrors=true`.
- IntelliJ: View > Show Bytecode on the decompiled MC class shows the real owner and descriptor for `@At` targets.
- From the CLI, javap the jars Loom caches: `javap -c -l -p -cp ~/.gradle/caches/fabric-loom/26.3/minecraft-common.jar net.minecraft.world.entity.LivingEntity`. Use `minecraft-client-only.jar` for client classes. `-l` prints the LocalVariableTable, so you can check `@Local(name=...)` names. For example, `actuallyHurt` has locals `level, source, dmg, originalDamage, absorbedDamage, serverPlayer`.
- Breakpoints work inside handler methods (the code is merged into the target class), as long as the sources are attached.

## Most common crash and failure causes

| Symptom (log text) | Cause / fix |
|---|---|
| `InvalidInjectionException: ... No targets found` / `Critical injection failure: @Inject annotation on X could not find any targets matching 'foo'` / `... required 1 but 0 succeeded` | Wrong method name or descriptor, an old Yarn or intermediary name, the method renamed in 26.x, or the wrong owner in `@At(target)`. Check against the 26.3 source. |
| `InvalidInjectionException: Invalid descriptor on ...! Expected (...)V but found (...)V` | Handler parameters do not match: missing or extra target params, `CallbackInfo` vs `CallbackInfoReturnable`, or wrong primitive vs boxed type. |
| `Mixin transformation of X failed` then `NoClassDefFoundError: net/minecraft/client/...` on a server | Client mixin in the common config, or a client class referenced from common code or a mixin signature. Move it to the client config or source set. |
| `IllegalClassLoadError: com.example.mixin.Foo is in a defined mixin package ... and cannot be referenced directly` | Something references a mixin class directly. Move helpers out of the mixin package, and cast to an interface instead. |
| `MixinTargetAlreadyLoadedException` / `Attempted to load class X too early` | Your code loaded the target class before mixins applied, e.g. a static reference in a `preLaunch` entrypoint, or a mixin plugin touching MC classes. |
| `@Shadow field/method ... was not located in the target class` | The shadow name or type is wrong, or you used `@Shadow` on a superclass member (extend the superclass instead). |
| `Cannot cancel ... not cancellable` | Missing `cancellable = true`. |
| `@Redirect conflict` / `... is already redirected by ...` | Two mods redirect the same call. Switch to `@WrapOperation`. |
| `ClassCastException` on a `(Duck) obj` cast | The mixin implementing the duck did not apply (failed silently with `defaultRequire` 0, or a config not registered in fabric.mod.json). |
| `Non-unique Mixin config name` | Two mods ship the same config file name. Prefix it with your modid. |
| `Unsupported compatibility level`/class version errors | Missing or wrong `compatibilityLevel`. Use `JAVA_25`. |
| Mixin silently does nothing | `defaultRequire` is 0, the config is not listed in fabric.mod.json, the mixin is not listed in the config's arrays, or it is listed under `client` but you are testing a server. |
| `VerifyError` / `Bad local variable type` | `@ModifyVariable` or `LocalRef` type mismatch, or `ordinal` picked the wrong local. Use `@Local(name=...)`. |
