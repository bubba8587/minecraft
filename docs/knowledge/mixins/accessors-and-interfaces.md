<!-- dte:A2,A1 -->

# Accessors, invokers and interface injection

Part of [Mixins](README.md): scope, sources and the other parts are there.

## Accessors and invokers (`@Accessor`, `@Invoker`)

Use these to read and write private fields or call private methods without a class tweaker. They work on mod classes too and need no Gradle refresh. (src: fabric-docs `mixins/accessors.md`; fapi has 99 `@Accessor`s and 28 `@Invoker`s.)

```java
package com.example.mixin.accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("noActionTime") int example_mod$getNoActionTime();      // instance getter: prefix with modid
    @Accessor("noActionTime") void example_mod$setNoActionTime(int v); // setter
    @Accessor("combatTracker") @Mutable void example_mod$setCombatTracker(CombatTracker t); // final field -> @Mutable

    @Invoker("getDamageAfterArmorAbsorb")
    float example_mod$invokeArmor(DamageSource source, float damage);
}

@Mixin(SomeClass.class)
public interface SomeClassAccessor {
    @Accessor("SOME_STATIC") static Map<String, Integer> getSomeStatic() { throw new AssertionError(); }
    @Invoker("<init>") static SomeClass create(int a, String b) { throw new AssertionError(); } // constructor invoker
}

// use
int t = ((LivingEntityAccessor) entity).example_mod$getNoActionTime();
((FinalTargetAccessor) (Object) finalTargetInstance).example_mod$x();   // final target class: cast through Object
```

- An accessor interface may contain only `@Accessor`/`@Invoker` methods. It goes in the mixin package and is listed in the config (`"accessor.LivingEntityAccessor"`).
- The name can be inferred from `getX`/`setX`/`isX`/`callX`/`invokeX`, but always give it explicitly. Modid-prefixed method names cannot be inferred.
- Accessors cannot make a private **type** usable in your signatures. Use a class tweaker `accessible class`, or `@Coerce`/`Object`.

## Interface injection ("duck interfaces")

Two variants:
1. **Plain duck**: `public interface ExampleDuck { int example_mod$getHits(); }` outside the mixin package. The mixin `implements ExampleDuck` and implements the method. Callers cast: `((ExampleDuck) entity).example_mod$getHits()`.
2. **Class-tweaker injected**, visible at compile time with no cast:
   ```java
   package com.example.api;                         // NOT the mixin package
   public interface BucketEmptySoundGetter {
       default Optional<SoundEvent> example_mod$getBucketEmptySound() { throw new UnsupportedOperationException(); }
   }
   ```
   ```
   inject-interface  net/minecraft/world/level/material/FlowingFluid  com/example/api/BucketEmptySoundGetter
   ```
   ```java
   @Mixin(FlowingFluid.class)
   abstract class FlowingFluidMixin extends Fluid implements BucketEmptySoundGetter {
       @Override public Optional<SoundEvent> example_mod$getBucketEmptySound() {
           return Optional.of(this.builtInRegistryHolder().is(FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY);   // 26.4: no Fluid.is(TagKey)
       }
   }
   ```
   (src: fabric-docs `class-tweakers/interface-injection.md`, reference `FlowingFluidMixin.java`.) Methods must be `default` for the class tweaker. Subclasses may override.
