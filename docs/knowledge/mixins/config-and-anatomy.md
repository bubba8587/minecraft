<!-- dte:A2,A1 -->

# Mixin config JSON and the anatomy of a mixin class

Part of [Mixins](README.md): scope, sources and the other parts are there.

## Mixin config JSON

`src/main/resources/<modid>.mixins.json` (common) and `src/client/resources/<modid>.client.mixins.json` (client):

```json
{
  "required": true,
  "minVersion": "0.8",
  "package": "com.example.mixin",
  "compatibilityLevel": "JAVA_25",
  "mixins": ["LivingEntityMixin", "accessor.ServerLevelAccessor"],
  "client": [],
  "server": [],
  "injectors": { "defaultRequire": 1 },
  "overwrites": { "requireAnnotations": true },
  "mixinextras": { "minVersion": "0.5.0" }
}
```

Recognised keys (sm-jar `MixinConfig` `@SerializedName`s): `required, minVersion, package, compatibilityLevel, mixins, client, server, priority, mixinPriority, plugin, refmap, refmapWrapper, setSourceFile, verbose, target, parent, requiredFeatures, injectors {defaultRequire, defaultGroup, maxShiftBy, namespace, injectionPoints, dynamicSelectors}, overwrites {conformVisibility, requireAnnotations}`. MixinExtras adds `"mixinextras": {"minVersion": "0.5.0"}`. Set that whenever you use `@Expression`; fapi does (e.g. `fabric-entity-events-v1.mixins.json`).

Register the configs in fabric.mod.json:

```json
"mixins": [
  "example-mod.mixins.json",
  { "config": "example-mod.client.mixins.json", "environment": "client" }
]
```

Rules:
- `package` must contain **only** mixin classes. Loader and Mixin refuse to load classes from a mixin package normally, so helpers, interfaces you inject, events and so on go elsewhere. Config file names must be globally unique; Loader errors with `Non-unique Mixin config name %s used by the mods %s and %s`.
- `defaultRequire: 1` makes every injector that matches nothing a hard error at startup. Keep it on. You learn about broken targets on the next port instead of getting silent no-ops.
- Client-only targets (`net.minecraft.client.*`) go in the client config, and that config is registered with `"environment": "client"`, **or** in the `"client"` array of a shared config. With split source sets, put the class in `src/client/java`. A client mixin that loads on a dedicated server crashes with `ClassNotFoundException`/`NoClassDefFoundError` for `net/minecraft/client/...`.
- A `plugin` (`IMixinConfigPlugin`: `shouldApplyMixin(targetClassName, mixinClassName)`, `preApply`, `postApply`, `getMixins()`) makes mixins conditional, e.g. only when another mod is loaded. Use `FabricLoader.getInstance().isModLoaded(...)` inside it. Examples: fapi `ClientGameTestMixinConfigPlugin`, `IndigoMixinConfigPlugin`.
- Mixin classes should be `abstract` (classes) or `interface` (accessors). That way you can extend the target's superclass and declare `@Shadow abstract` methods without implementing them.

## Anatomy of a mixin class

```java
package com.example.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)                       // or @Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class LivingEntityMixin extends Entity {   // extend the target's SUPERCLASS to call inherited methods
    private LivingEntityMixin(EntityType<?> type, Level level) { super(type, level); } // never called

    @Shadow public abstract float getHealth();                // src: common net/minecraft/world/entity/LivingEntity.java
    @Shadow public int hurtTime;                              // public field
    @Shadow @Final private net.minecraft.world.damagesource.CombatTracker combatTracker; // private final field
    @Shadow protected int noActionTime;

    @Unique private int example_mod$hits;                     // new field; @Unique -> renamed on clash
    @Unique private void example_mod$count() { example_mod$hits++; }

    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void example_mod$onHurt(ServerLevel level, DamageSource source, float dmg, CallbackInfo ci) {
        example_mod$count();
    }
}
```

- `@Mixin(value = X.class, priority = 1000)`: default priority 1000. A lower value is applied first. For `@Overwrite`/merged members a higher priority wins; for injectors it only orders them. Use `targets = "..."` (binary name with `$`) for private, package-private or anonymous classes such as `"net.minecraft.world.level.chunk.LevelChunkSection$1BlockCounter"` (fapi `ChunkSectionBlockStateCounterMixin`).
- `@Shadow` references an existing member. Its declaration (name, type, static-ness) must match. Add `@Final` for final fields and `@Mutable` if you assign to them. For shadowed private methods, declare them `private` too, or `abstract` in an abstract mixin.
- `@Unique` marks members that are only yours. Always prefix them with `<modid>$` (fabric-docs convention). For private `@Unique` members Mixin renames on conflict; public ones conflict and crash.
- `@Overwrite` replaces a whole method body, and it requires `overwrites.requireAnnotations` plus the javadoc `@author`/`@reason` tags. **Avoid it.** fapi has exactly 1 use. It breaks every other mod touching that method.
- `@Intrinsic` and `@Implements`/`@Interface` (soft implementation): rare. Prefer interface injection (`accessors-and-interfaces.md#interface-injection-duck-interfaces`).
- `@Pseudo` lets you target a class that may not exist (another mod). It also needs `@Mixin(targets="...")`.
- `@Debug(export = true, print = true)` on a mixin class exports and prints the transformed target for that class only.
- Accessing the target instance: `((LivingEntity) (Object) this)`. Calling your mixin's added interface from outside: `((MyDuck) entity).example_mod$foo()`. For a final target class, cast through `Object` first.
