<!-- dte:A2,A1 -->

# Class tweakers (successor of access wideners)

Part of [Fabric toolchain](README.md): scope, sources and the other parts are there.

src: fabric-docs `class-tweakers/*.md`; ct-jar `ClassTweakerReaderImpl`; fapi `*/src/main/resources/*.classtweaker`.

- File: `src/main/resources/<modid>.classtweaker` (fapi uses `.classtweaker`; `.accesswidener` still works).
- Register it in **both** places: `loom { accessWidenerPath = file(...) }` and `"accessWidener": "<modid>.classtweaker"` in fabric.mod.json. One file per mod.
- Header, first line, no leading whitespace (`Leading whitespace is not allowed`), and the namespace must equal the runtime namespace, `official` (`Namespace (%s) does not match current runtime namespace (%s)`):
  ```
  classTweaker v1 official      # access + inject-interface
  classTweaker v2 official      # also extend-enum
  accessWidener v2 official     # legacy header, still accepted
  ```
- Separate tokens with any whitespace (tabs or spaces). `#` starts a comment, including at the end of a line. Class names use internal form `a/b/C` with `$` for inner classes; dotted names are an error.

Directives (prefix any of them with `transitive-` to expose the change to mods that depend on yours; this only matters for libraries):

```
accessible   class   net/minecraft/world/inventory/MenuType$MenuSupplier
accessible   method  net/minecraft/world/entity/ai/sensing/SensorType  <init>  (Ljava/util/function/Supplier;)V
accessible   field   net/minecraft/world/damagesource/DamageSources  damageTypes  Lnet/minecraft/core/Registry;
extendable   class   <cls>                 # public + non-final
extendable   method  <cls> <name> <desc>   # non-final (+protected if private)
mutable      field   <cls> <name> <desc>   # strip final
inject-interface  net/minecraft/world/level/material/FlowingFluid  com/example/BucketEmptySoundGetter
inject-interface  net/minecraft/world/level/material/FlowingFluid  com/example/GenericInterface<+Ljava/lang/String;[Ljava/lang/Boolean;>
extend-enum  net/minecraft/world/inventory/RecipeBookType  EXAMPLE_MOD_RECIPE_BOOK_TYPE      # needs v2 header
transitive-accessible field net/minecraft/world/level/storage/loot/LootPool entries Ljava/util/List;
```

Semantics:
- `accessible` on a class or field makes it public. On a method it makes it public, and final if the method was private. Making a member accessible also makes its class accessible.
- `extendable` on a class makes it public and non-final. On a method it makes it non-final, and protected if it was private.
- `mutable` is for fields only.
- Use class tweakers when you need to: reference a private, protected or package class type; subclass a final class; override a final method; or make an injected interface or added enum constant visible at compile time. Use a Mixin `@Accessor`/`@Invoker` for plain field and method access instead: those need no Gradle refresh and also work on other mods' classes.
- **Class tweakers can only target vanilla Minecraft classes.** They do not apply to other mods.
- Unknown targets are silently ignored at runtime. Run `./gradlew validateAccessWidener` (it is part of `check`) to catch typos.
- After editing, refresh Gradle and re-run `genSources` to see the changes in the decompiled source.
- Inject-interface rules: every interface method must be `default`, usually throwing `UnsupportedOperationException`, then implemented by a mixin on the target. Prefix the method names with your modid (`example_mod$getFoo`). The interface must not live in the mixin package. Generic signatures go in `<...>` using JVM signature syntax.
- Enum extension: write an `enum` annotated `@Mixin(Target.class)` in the mixin package whose constants are the new entries. Use `@Shadow` on a constructor to pass arguments, and `MixinIntrinsics.currentEnumOrdinal()` (from `org.spongepowered.asm.mixin`) for ordinal-dependent constructors. Add an `extend-enum` line (v2 header) only if you want the constant visible at compile time. Without it, look it up with `Target.valueOf("EXAMPLE_MOD_X")`. Pitfalls: exhaustive `switch` expressions elsewhere throw on unknown constants, and serialized or ordinal-indexed enums (e.g. `Axolotl.Variant`) break saves.
- Fabric API itself uses `transitive-inject-interface` heavily. For example, `fabric-item-api-v1.classtweaker` injects `FabricItem` into `Item`, `FabricItem$Properties` into `Item$Properties`, `FabricItemStack` into `ItemStack` and `FabricTooltipFlag` into `TooltipFlag`. `fabric-block-api-v1` injects `FabricBlock` into `Block`. That is why methods like `Block#getProvidedEnchantmentPower` exist in your IDE.
- In 26.3 there is no `loom:injected_interfaces` usage left in fapi (`grep` finds none).
