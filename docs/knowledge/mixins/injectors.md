<!-- dte:A2,A1 -->

# Injectors (Mixin core)

Part of [Mixins](README.md): scope, sources and the other parts are there.

All examples target `LivingEntity#actuallyHurt(ServerLevel, DamageSource, float)` (src: common `net/minecraft/world/entity/LivingEntity.java:1951`) unless noted. Its body calls `getDamageAfterArmorAbsorb(source, dmg)`, `getDamageAfterMagicAbsorb`, `setAbsorptionAmount`, `setHealth(getHealth() - dmg)` and `this.gameEvent(GameEvent.ENTITY_DAMAGE)`, and it contains the constant `3.4028235E37F`.

## `@Inject` with `CallbackInfo` / `CallbackInfoReturnable`

```java
@Inject(method = "actuallyHurt", at = @At("HEAD"), cancellable = true)
private void example_mod$cancel(ServerLevel level, DamageSource source, float dmg, CallbackInfo ci) {
    if (source.is(DamageTypeTags.IS_FALL)) ci.cancel();              // void method -> CallbackInfo
}

@Inject(method = "getMaxHealth", at = @At("RETURN"), cancellable = true)
private void example_mod$max(CallbackInfoReturnable<Float> cir) {   // non-void -> CallbackInfoReturnable<T> (boxed)
    cir.setReturnValue(cir.getReturnValue() * 2);                   // setReturnValue implies cancel
}
```
- The handler takes the target's parameters (all of them, or none), then `ci`/`cir`, then optional `@Local` captures. It must be `void` and private. Make it `static` only if the target is static.
- `cancellable = true` is required to call `cancel()`/`setReturnValue()`.
- Cancelling at HEAD skips everyone else's later injections and vanilla logic, so it is the most incompatible way to do things. Cancel only conditionally.
- Avoid the legacy `locals = LocalCapture.CAPTURE_FAILHARD` style. It is brittle and every local must be listed. Use `@Local`.

## `@Redirect` (avoid; use `@WrapOperation`)

Replaces one call or field access. **Only one mod can redirect a given instruction**; a second one crashes or gets skipped. fapi still has 58 for historical reasons, but new code should use `@WrapOperation` (120 uses in fapi), `@ModifyExpressionValue` or `@WrapWithCondition`.

## `@ModifyArg` / `@ModifyArgs`

```java
@ModifyArg(method = "actuallyHurt",
           at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"),
           index = 0)
private float example_mod$clampHealth(float health) { return Math.max(health, 1.0F); }
```
`index` picks the argument (0-based); you can omit it if only one argument has that type. Add the target's parameters after the modified argument to receive them. `@ModifyArgs(... ) void m(Args args)` (`args.get(i)`, `args.set(i, v)`) allocates on every call and breaks on some targets. Prefer several `@ModifyArg`s.

## `@ModifyVariable`

```java
@ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true)
private float example_mod$halve(float dmg) { return dmg / 2; }
```
Selection is by type, plus `ordinal` (Nth local of that type), `index` (LVT slot), `name` (works on 26.x thanks to the LVT) or `argsOnly`. Pick the injection point carefully: `STORE` (an `@At("STORE")` value accepted by `@ModifyVariable`) and `LOAD` are common. Prefer `@ModifyExpressionValue` on the expression that produces the value.

## `@ModifyConstant` (prefer MixinExtras)

```java
@ModifyConstant(method = "actuallyHurt", constant = @Constant(floatValue = 3.4028235E37F))
private float example_mod$cap(float original) { return Float.MAX_VALUE; }
```
Note that some constants are inlined by javac. A `static final` primitive or String from any class (even another class's constant) gets copied into the using method, so you have to target the literal. 0 and 1 compare-to-zero forms need `expandZeroConditions`. `@ModifyExpressionValue(at = @At(value = "CONSTANT", args = "floatValue=..."))` is the chainable alternative.

## `@Surrogate`, `@Group`, `@Coerce`

- `@Group(name, min, max)` lets one of several alternative injectors match.
- `@Coerce` on a handler parameter accepts a supertype, or a type you cannot reference (a private class), as `Object`. fapi uses it 5 times.

## Injector options common to all

`require` (min matches, else error), `expect` (min, warning only; with `-Dmixin.debug.countInjections`), `allow` (max), `order` (sm 0.17 and MixinExtras support an `order` int; default 1000, lower applies first), `remap` (irrelevant on 26.x), `id`, `constraints`.

## Static and interface targets

Fabric's fork supports injectors in interface mixins. Static targets need static handlers. Mixing into an **interface** (default or static methods) is allowed. Add new methods through an injected interface (`accessors-and-interfaces.md#interface-injection-duck-interfaces`) rather than `@Unique` public methods on interface mixins. Accessor interfaces (`accessors-and-interfaces.md#accessors-and-invokers-accessor-invoker`) are interfaces too, but they are a different thing.

## Constructors

- Inject at `@At("TAIL")` or `@At("RETURN")` to run after construction (field initialisers done).
- Fabric relaxes the upstream restriction, so default injection points like HEAD work inside `<init>` (fabric-docs `loader/index.md`: "allowing all default injection points inside constructors"). On 26.x, vanilla constructors may run code **before** `super(...)` (JEP 447), so "HEAD" may precede super. To be explicit, use `@At(value = "CTOR_HEAD", unsafe = true, args = "enforce=POST_DELEGATE")` (after the `super()`/`this()` call) or `enforce=POST_INIT` (after field initialisers).
- Use `@ModifyArg` on the `super(...)` INVOKE (`target = "Lnet/minecraft/world/entity/Entity;<init>(...)V"`) to alter what the parent receives.
- You cannot cancel a constructor.

## Records, enums, lambdas, inner and anonymous classes

- **Records** (e.g. `ChunkPos` is a record since 26.1; `ToolMaterial`, `ItemStackTemplate`): they are final classes with final fields. `@Inject` into the canonical constructor `<init>` or accessor methods works. Adding fields with `@Unique` works but they are not part of `equals`/`hashCode`/codec. Changing a component value needs `@Mutable @Shadow @Final` plus an assignment, or `@ModifyVariable(argsOnly = true)` at ctor HEAD. A sealed interface such as `InteractionResult` cannot get new implementors.
- **Enums**: inject as normal. Adding constants means enum extension (`../toolchain/class-tweakers.md`), meaning an `enum` mixin.
- **Lambdas**: target `lambda$outer$N`. The parameters are captured variables first, then the lambda parameters. A method reference (`Foo::bar`) does not create a synthetic method, so target `bar` itself or wrap the `invokedynamic` creation site. MixinExtras `@WrapOperation` can wrap the lambda call site by targeting the functional interface `INVOKE` (e.g. `Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V`).
- **Anonymous and local classes**: `@Mixin(targets = "net.minecraft.network.protocol.common.custom.CustomPacketPayload$1")` (fapi `CustomPayloadStreamCodecMixin`). Names like `$1` or `$1BlockCounter` are compiler-assigned and fragile.
