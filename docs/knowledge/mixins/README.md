<!-- dte:A2,A1 -->
# Mixins on Fabric 26.x (Sponge Mixin 0.8.7 Fabric fork + MixinExtras 0.5.5)

Scope: writing, debugging and keeping mixins compatible on unobfuscated MC 26.x with Fabric Loader 0.20.1. Verified 2026-11-14 against Loader 0.20.1 (bundles `net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7`, `io.github.llamalad7:mixinextras-fabric:0.5.5`, ASM 9.10.1), MC 26.3 source and Fabric API 0.166.2+26.3 mixins.

Sources (short names): `loader-jar` = `fabric-installer.json` and `META-INF/jars/` inside fabric-loader-0.20.1.jar; `sm-jar` = sponge-mixin 0.17.5 (javap); `mx-jar` = mixinextras-fabric 0.5.5 (javap); `fapi` = `/tmp/claude-0/mcsrc/fabric-api/**/mixin/**`; `common`/`client` = 26.3 decompiled source; `fabric-docs` = `/tmp/claude-0/mcsrc/fabric-docs/develop/mixins/*`.

## Parts

- [config-and-anatomy.md](config-and-anatomy.md): The mixin config JSON and the anatomy of a mixin class.
- [targets.md](targets.md): Target selectors and descriptors, `@At` values, slices.
- [injectors.md](injectors.md): Mixin core injectors: `@Inject`, `@Redirect`, `@ModifyArg(s)`, `@ModifyVariable`, `@ModifyConstant`, options, static/interface targets, constructors, records, enums, lambdas, inner classes.
- [accessors-and-interfaces.md](accessors-and-interfaces.md): `@Accessor` and `@Invoker`, and interface injection ("duck interfaces").
- [mixinextras.md](mixinextras.md): MixinExtras 0.5.5 (bundled): `@ModifyExpressionValue`, `@ModifyReturnValue`, `@WrapOperation`, `@WrapWithCondition`, `@WrapMethod`, `@Local`/`@Share`/`@Cancellable`, `@Expression`.
- [debugging.md](debugging.md): Debugging mixins (export, audit, hot swap) and the most common crash and failure causes.

## What is different on 26.x (read first)

- **Mojang names at runtime.** MC 26.1+ is unobfuscated. The names you see in the decompiled source (`LivingEntity#actuallyHurt`) are the runtime names. There is no intermediary, so **no refmap** is needed or generated. Built jars contain none (checked the refmod jar and fapi's `fabric-item-api-v1` jar), and no fapi `*.mixins.json` has a `refmap` key. Leave `remap` at its default; it does nothing useful now. Copying a 1.21 mixin that targets `method_1234`/`field_5678` or Yarn names (`PlayerEntity`, `onUse`) will fail with "no targets found". Rename everything to Mojang names.
- **Real local variable and parameter names exist** in the bytecode LVT. MixinExtras `@Local(name = "...")` is now the stable way to capture locals; fapi uses it widely, e.g. `@Local(name = "belowState") BlockState belowState` (fapi `fabric-block-api-v1/.../mixin/block/LivingEntityMixin.java`). Prefer it over `ordinal`/`index`.
- **Lambdas are compiled synthetic methods** `lambda$<enclosingMethod>$<n>`, and you target them by that name: `method = "lambda$slotsChanged$0"` (fapi `EnchantmentMenuMixin`), `"lambda$load$0"` (fapi `WorldLoaderMixin`). These numbers can shift between MC versions. Re-check them every port.
- **Java 25 bytecode**: use `"compatibilityLevel": "JAVA_25"` (the highest enum value in sm-jar `MixinEnvironment$CompatibilityLevel`). Vanilla uses JEP 447 (statements before `super(...)`) in constructors, so constructor `HEAD` is not "before super" in the usual sense; see `injectors.md#constructors`.
- **The `fabricloader` version you `depends` on selects the Mixin behaviour level.** `>=0.20.0` gives compat 0.17.5. Enum extension needs `>=0.19.0` (`../toolchain/fabric-mod-json.md`).
- The decompiled source shows **injected interfaces** (`Item.Properties implements FabricItem.Properties`, `ValueInput extends FabricValueInput`). Those come from Fabric API class tweakers, not vanilla. Do not target them as vanilla methods.
- Many 1.21 targets were renamed or removed in 26.1-26.3 (render pipeline rewrite, `Screen#render` becoming `extractRenderState`, `Entity#interactAt` removal, `AxeItem` and others gone in 26.3). See `../porting-26x/README.md`.

## Compatibility etiquette (checklist)

1. Prefer Fabric API events and hooks over a mixin (see the other knowledge files). Prefer data (tags, components, datapack registries) over code.
2. Prefer MixinExtras chainable injectors over `@Redirect`, `@Overwrite` and HEAD-cancelling `@Inject`.
3. Inject as narrowly as possible: precise `@At` with descriptors, slices, and `ordinal` only when necessary.
4. Prefix every added member (`@Unique` fields and methods, duck methods, accessor methods) with `<modid>$`.
5. Keep handlers small and delegate to normal classes outside the mixin package.
6. Keep `defaultRequire: 1`, and run the game once per MC bump to catch failures.
7. Make optional-integration mixins conditional with a config plugin plus `@Pseudo`/`targets`.
8. Do not mix into other mods' internals unless you coordinate with their authors.
9. Never call `MixinExtrasBootstrap.init()`, never shade Mixin or MixinExtras, and never bundle ASM.
10. Use `Loom ValidateMixinNameTask` (`../toolchain/source-sets-and-runs.md#other-tasks`) if you follow the `<Target>Mixin` naming convention.

## Where to look

- Real-world 26.3 mixins: `/tmp/claude-0/mcsrc/fabric-api/*/src/{main,client}/java/net/fabricmc/fabric/mixin/**`. Grep for an annotation to find examples: `grep -rn "@WrapOperation" --include=*.java /tmp/claude-0/mcsrc/fabric-api`.
- Testmod mixins: `*/src/testmod*/java/**/mixin/**`.
- fabric-docs: `develop/mixins/bytecode.md` (bytecode, descriptors, locals, lambdas, `new` patterns) and `develop/mixins/accessors.md`.
- Target classes: `/tmp/claude-0/mcsrc/common/net/minecraft/**` and `/tmp/claude-0/mcsrc/client/net/minecraft/**`.
- Upstream docs: SpongePowered Mixin wiki (still mostly valid), and the MixinExtras wiki (github.com/LlamaLad7/MixinExtras/wiki).
