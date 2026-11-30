<!-- dte:A2,A1 -->

# Target selectors and descriptors

Part of [Mixins](README.md): scope, sources and the other parts are there.

- `method = "name"` matches every overload with that name. That is fine if there is only one, otherwise it is ambiguous and may apply to several overloads. Disambiguate with a descriptor: `method = "encode(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;Lio/netty/buffer/ByteBuf;)V"` (fapi `PacketEncoderMixin`).
- Constructors are `"<init>"` (or `"<init>(Lnet/minecraft/...;)V"`); the static initialiser is `"<clinit>"`. Arrays work too: `method = {"foo", "bar"}`.
- `@At(target = ...)` uses the fully qualified member form `Lowner;name(args)ret` for methods and `Lowner;name:Ltype;` for fields:
  - `"Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"`
  - `"Lnet/minecraft/tags/FluidTags;WATER:Lnet/minecraft/tags/TagKey;"`
  - For `NEW`, target the class `"net/minecraft/world/damagesource/CombatTracker"` or a constructor descriptor `"(Ljava/lang/String;Ljava/lang/Throwable;)Lio/netty/handler/codec/EncoderException;"` (fapi `IdDispatchCodecMixin`).
- Descriptor letters: `Z` boolean, `B` byte, `C` char, `S` short, `I` int, `J` long, `F` float, `D` double, `V` void, `Lpkg/Cls;` object, `[` array. Inner classes use `$`: `Lnet/minecraft/world/item/Item$Properties;`. Generics are erased (`Ljava/util/List;`). See fabric-docs `mixins/bytecode.md` for a full bytecode primer: stack, locals, conditionals, lambdas, `new` patterns.
- The owner in an `INVOKE` target is the class named at the call site (the static receiver type in source), not the class that declares the method. If source calls `this.setHealth(...)` inside `LivingEntity`, the owner is `LivingEntity`. Check this with IntelliJ's bytecode viewer or MCDev completion.
- `@Desc(...)` (`target = @Desc(...)` on injectors, `desc = @Desc` on `@At`) is an alternative structured form. It is rarely used.
- `ordinal = N` on `@At` picks the Nth match (0-based) among the instructions matching that `@At` (within the slice). Omitting it means "all matches". `allow`/`expect`/`require` on the injector bound the count. Example: `@ModifyArg(..., at = @At(value = "INVOKE", target = "...", ordinal = 0), index = 2, allow = 1)` (fapi `WorldLoaderMixin`).
- Use MCDev (IntelliJ) for target completion and `Copy Mixin target`. On https://mcsrc.dev, right-click to copy mixin targets.

## `@At` values (sm-jar `injection/points/*` `@AtCode`s, plus MixinExtras)

| Value | Matches | Notes |
|---|---|---|
| `HEAD` | first instruction | In constructors: see `injectors.md#constructors` |
| `RETURN` | every `xRETURN` | Inject sees the return value via `CallbackInfoReturnable#getReturnValue` |
| `TAIL` | the **last** `RETURN` only | "end of method" |
| `INVOKE` | before a method call matching `target` | `shift = At.Shift.AFTER` for after the call |
| `INVOKE_ASSIGN` | after a call whose result is stored to a local | For `@ModifyVariable`/`@Inject` after `x = foo()` |
| `INVOKE_STRING` | call to a method taking one String constant | `args = "ldc=someString"` |
| `FIELD` | `GETFIELD/PUTFIELD/GETSTATIC/PUTSTATIC` matching `target` | `opcode = Opcodes.PUTFIELD` to narrow |
| `NEW` | `NEW` of class or ctor descriptor `target` | |
| `CONSTANT` | load of a constant | `args = {"intValue=5"}`, `floatValue=`, `stringValue=`, `classValue=`, `nullValue=true`, `expandZeroConditions=...` |
| `JUMP` | jump instruction | `opcode = Opcodes.IFEQ` etc. |
| `CTOR_HEAD` | constructor head with enforcement | needs `unsafe = true`; `args = "enforce=POST_DELEGATE"` (also `POST_INIT`, `PRE_BODY`, `DEFAULT`) |
| `LOAD` / `STORE` | local variable load or store | Only for `@ModifyVariable` (sm-jar `modify/BeforeLoadLocal`, `AfterStoreLocal`) |
| `MIXINEXTRAS:EXPRESSION` | matches an `@Expression` | MixinExtras 0.5+ |

`shift` takes `NONE`, `BEFORE`, `AFTER` or `BY` (with `by = n`; capped by `maxShiftBy`, default 0 to 3). `@At(id=...)` and `@At(slice=...)` refer to named slices.

## Slices

Restrict where an `@At` searches:

```java
@Inject(method = "actuallyHurt",
        slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"),
                       to   = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getAbsorptionAmount()F", ordinal = 0))
```

Slices are inclusive. Multiple named slices are possible with `@Slice(id = "a", ...)` plus `@At(slice = "a")`.
