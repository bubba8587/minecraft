<!-- dte:A2,A1 -->

# MixinExtras 0.5.5 (bundled, no setup)

Part of [Mixins](README.md): scope, sources and the other parts are there.

Loader bundles MixinExtras as a nested mod (`META-INF/jars/mixinextras-fabric-0.5.5.jar`, mod id `mixinextras`) and initialises it. Do not shade it or call `MixinExtrasBootstrap`. Packages: `com.llamalad7.mixinextras.injector.*`, `.injector.wrapoperation.*`, `.injector.wrapmethod.*`, `.sugar.*`, `.expression.*` (src: mx-jar).

These injectors **chain**: several mods can apply them to the same instruction. That is why they are preferred over `@Redirect`, `@ModifyConstant`, `@Overwrite` and cancelling `@Inject`.

## `@ModifyExpressionValue`: change the result of a call, field read, constant, `new` or instanceof

```java
@ModifyExpressionValue(method = "actuallyHurt",
    at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
private float example_mod$armor(float original) { return original * 0.9F; }
```

## `@ModifyReturnValue`: change what a method returns (at each `RETURN`)

```java
@ModifyReturnValue(method = "getMaxHealth", at = @At("RETURN"))
private float example_mod$max(float original) { return original + 4; }
```

## `@ModifyReceiver`: change the object a call is invoked on

`@ModifyReceiver(method=..., at=@At(value="INVOKE", target=...)) private Foo m(Foo receiver, <call args...>)`.

## `@WrapOperation`: wrap a call, field get/set, `instanceof` or `new`; call `original` zero or more times

```java
@WrapOperation(method = "actuallyHurt",
    at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
private void example_mod$wrapSetHealth(LivingEntity instance, float health, Operation<Void> original) {
    if (!example_mod$godMode(instance)) original.call(instance, health);   // receiver first for instance calls
}
```
- `Operation<R>#call(Object... args)` takes the receiver (for non-static calls) followed by the arguments. Passing the wrong count throws `IncorrectArgumentCountException`.
- Primitive returns are boxed (`Operation<Float>`, `Operation<Void>`).
- Wrapping a field `GETFIELD` gives `(Owner instance, Operation<T>)`. `PUTFIELD` gives `(Owner instance, T value, Operation<Void>)`.

## `@WrapWithCondition`: skip a void call (or field set) conditionally

```java
@WrapWithCondition(method = "actuallyHurt",
    at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;gameEvent(Lnet/minecraft/core/Holder;)V"))
private boolean example_mod$noDamageEvent(LivingEntity instance, Holder<GameEvent> event) { return !example_mod$quiet; }
```
The call-site owner is `LivingEntity` even though `gameEvent(Holder)` is declared in `Entity` (src: common `Entity.java:1455`). Verified with `javap -c` on the real jar: `invokevirtual gameEvent:(Lnet/minecraft/core/Holder;)V` with owner `LivingEntity`. Using `Entity` as the owner here would match nothing.

## `@WrapMethod`: wrap an entire method (the chainable replacement for `@Overwrite` and HEAD cancelling)

```java
@WrapMethod(method = "decode")
private void wrapWithContext(ChannelHandlerContext ctx, ByteBuf input, List<Object> out, Operation<Void> original) {
    ScopedValue.where(PacketContextImpl.VALUE, this.packetContext).run(() -> original.call(ctx, input, out));
}
```
(src: fapi `fabric-networking-api-v1/.../PacketDecoderMixin.java`.) The parameters are the target's parameters followed by `Operation<R>`, and it returns R. Not calling `original` replaces the method in a way that composes with other wrappers. fapi has 15 uses.

## Sugar: `@Local`, `@Share`, `@Cancellable`

```java
@Inject(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
private void example_mod$log(ServerLevel level, DamageSource source, float dmg, CallbackInfo ci,
                             @Local(name = "originalDamage") float originalDamage,      // by LVT name (26.x has names)
                             @Local(ordinal = 0) LocalFloatRef dmgRef) {                // mutable reference
    dmgRef.set(dmgRef.get() * 0.5F);
}
```
- `@Local` attributes (mx-jar): `name[]`, `ordinal`, `index`, `argsOnly`, `type`, `print` (prints the local table at that point to the log, a great debugging aid). Use `LocalRef<T>`/`LocalIntRef`/`LocalFloatRef`/etc. (`com.llamalad7.mixinextras.sugar.ref.*`) to **write** a local.
- `@Share("key") LocalRef<T> ref` shares a value between several handlers of the same mixin in the same target method invocation. fapi `LivingEntityMixin` in content-registries shares a `TagKey<Fluid>` between a `@ModifyExpressionValue` and a `@ModifyArg`. `namespace` sets the sharing scope.
- `@Cancellable CallbackInfo ci` adds cancellation to non-`@Inject` handlers such as `@WrapOperation`. fapi has 1 use.
- Sugar works on all injector types, including Mixin's own.

## `@Expression` / `@Definition` (MixinExtras 0.5): match by Java-like expression

```java
@Definition(id = "HalfTransparentBlock", type = HalfTransparentBlock.class)
@Expression("? instanceof HalfTransparentBlock")
@ModifyExpressionValue(method = "tesselate", at = @At("MIXINEXTRAS:EXPRESSION"))
private boolean modifyNonOverlayCheck(boolean original, @Local(name = "relativeBlock") Block block) { ... }
```
(src: fapi `fabric-rendering-fluids-v1/.../FluidRendererMixin.java`)

```java
@Definition(id = "WATER", field = "Lnet/minecraft/tags/FluidTags;WATER:Lnet/minecraft/tags/TagKey;")
@Definition(id = "getFluidHeight", method = "Lnet/minecraft/world/entity/LivingEntity;getFluidHeight(Lnet/minecraft/tags/TagKey;)D")
@Expression("this.getFluidHeight(WATER)")
@ModifyExpressionValue(method = "aiStep", at = @At("MIXINEXTRAS:EXPRESSION"))
```
(src: fapi content-registries `fluid/LivingEntityMixin.java`, 26.3; in 26.4 `aiStep` no longer makes this call, so read it as syntax only)

- `@Definition` takes `id` plus one of `method[]`, `field[]`, `type[]` or `local[]` (`@Local`), and optionally `remap`. `@Expression` takes `value[]` and `id`.
- `?` is a wildcard. Expressions can match calls, field accesses, `instanceof`, casts, `new`, arithmetic, comparisons, array access and literals.
- When the expression matches a whole subexpression, `@ModifyExpressionValue` modifies the value. Use `@At(value = "MIXINEXTRAS:EXPRESSION", ...)` with an `@Expression` containing `@(...)` to mark a sub-part (UNVERIFIED syntax details; see the MixinExtras wiki "Expressions").
- Add `"mixinextras": {"minVersion": "0.5.0"}` to the config.

Choosing an injector:

| You want to... | Use |
|---|---|
| Run code at a point, maybe cancel | `@Inject` (cancel sparingly) |
| Change a call's argument | `@ModifyArg` |
| Change a value produced by an expression | `@ModifyExpressionValue` |
| Change a method's return value | `@ModifyReturnValue` |
| Skip a void call | `@WrapWithCondition` |
| Replace, guard or decorate a call | `@WrapOperation` |
| Replace or decorate a whole method | `@WrapMethod` |
| Read or modify a local | `@Local` (+ `LocalRef`) |
| Pass data between your handlers | `@Share` |
| Match something awkward (instanceof, comparisons, nested) | `@Expression` |
| Change a constant | `@ModifyExpressionValue` on `CONSTANT`, else `@ModifyConstant` |
| Never | `@Overwrite`, `@Redirect` (unless unavoidable) |
