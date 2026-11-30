<!-- dte:A2,A1 -->

# Sounds, particles, status effects, potions and brewing

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Sounds

```java
// docsref/sound/CustomSounds.java, src: common sounds/SoundEvent.java
public static final SoundEvent METAL_WHISTLE = register("metal_whistle");
private static SoundEvent register(String name) {
    Identifier id = ExampleMod.id(name);
    return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    // or SoundEvent.createFixedRangeEvent(id, 16f)
}
```
Holder form for components (`Consumable.sound`, `Equippable.setEquipSound`): `Registry.registerForHolder(...)` or `BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ev)`. Play: `level.playSound(@Nullable Player except, BlockPos, SoundEvent, SoundSource, vol, pitch)` (server: pass `null` to send to everyone; client-predicted: pass the acting player). Assets: `assets/<ns>/sounds.json` + `assets/<ns>/sounds/*.ogg`; `SoundType` for blocks is a plain constructor `new SoundType(vol, pitch, break, step, place, hit, fall)`. Client sound instances: fabric-sound-api-v1 (see client doc).

## Particles

```java
// docsref/ExampleMod.java, src: fapi fabric-particles-v1 FabricParticleTypes
public static final SimpleParticleType SPARKLE = FabricParticleTypes.simple();        // simple(alwaysSpawn)
Registry.register(BuiltInRegistries.PARTICLE_TYPE, ExampleMod.id("sparkle"), SPARKLE);
// Parameterized: FabricParticleTypes.complex(MapCodec<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>) or the Function<ParticleType<T>, ...> overloads
```
Spawn server-side: `serverLevel.sendParticles(type, x, y, z, count, dx, dy, dz, speed)`; client: `level.addParticle(...)`. Client needs `assets/<ns>/particles/<id>.json` + a provider via `ParticleProviderRegistry` (renamed from `ParticleFactoryRegistry`; client doc). `FabricBlockParticleOption` for block-state particles.

## Status effects (MobEffect)

```java
// docsref/effect/TaterEffect.java, src: common world/effect/MobEffect.java
public class TaterEffect extends MobEffect {
    public TaterEffect() { super(MobEffectCategory.BENEFICIAL, 0xe9b8b3); } // (category, color[, ParticleOptions])
    @Override public boolean shouldApplyEffectTickThisTick(int tickCount, int amplifier) { return true; }
    @Override public boolean applyEffectTick(ServerLevel level, LivingEntity e, int amp) { /*...*/ return true; } // false = remove effect
    // hooks: onEffectStarted(LivingEntity,int), onEffectAdded(LivingEntity,int),
    //        onMobRemoved(ServerLevel,LivingEntity,int,Entity.RemovalReason), onMobHurt(ServerLevel,LivingEntity,int,DamageSource,float)
}
public static final Holder<MobEffect> TATER = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, ExampleMod.id("tater"), new TaterEffect());
// attribute effects: new X().addAttributeModifier(Attributes.MOVEMENT_SPEED, id, 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
entity.addEffect(new MobEffectInstance(TATER, 200, 0));  // MobEffectInstance takes Holder<MobEffect>
```
Effects are referenced as `Holder<MobEffect>` everywhere (`MobEffects.POISON` is a Holder). Lang key `effect.<ns>.<path>`; icon `assets/<ns>/textures/mob_effect/<path>.png`. Fabric hooks: `ServerMobEffectEvents` (6 events: allow/before/after add & remove) and `FabricMobEffect` (fapi fabric-entity-events-v1 `entity/event/v1/effect/`).

## Potions and brewing

```java
// docsref/potion/ExampleModPotions.java, src: common world/item/alchemy/Potion.java
public static final ResourceKey<Potion> TATER_KEY = ResourceKey.create(Registries.POTION, ExampleMod.id("tater"));
public static final Holder<Potion> TATER = Registry.registerForHolder(BuiltInRegistries.POTION, TATER_KEY,
        new Potion("tater", new MobEffectInstance(ExampleModEffects.TATER, 3600, 0)));
```
- **26.3: brewing recipes are datapack recipes** (`RecipeType.BREWING`, `BrewingRecipe`, `BrewingInput`). `FabricPotionBrewingBuilder` is removed (docsref still shows it: stale). Vanilla shape, one file per container (`data/minecraft/recipe/brewing/*.json`, 279 files):
```json
{ "type": "minecraft:brewing",
  "input":   { "item": "minecraft:lingering_potion", "potion_contents": { "potions": "minecraft:awkward" } },
  "reagent": { "item": "minecraft:blaze_powder" },
  "output":  { "id": "minecraft:lingering_potion", "components": { "minecraft:potion_contents": { "potion": "minecraft:strength" } } } }
```
- Datagen: `FabricBrewingProvider` (extends vanilla `BrewingProvider`; already registers vanilla containers potion/splash/lingering) with `buildMix(Holder<Potion> in, Item reagent, Holder<Potion> out)` / `buildStartMix(...)`, invoked inside a `FabricRecipeProvider` (src: fapi fabric-data-generation-api-v1 testmod `DataGeneratorTestEntrypoint` line ~238).
- The recipe's `input` is a `PotionIngredient` whose `item` is a plain `Ingredient`, so Fabric custom ingredients work there: `{"item": {"fabric:type": "fabric:components", "base": "minecraft:suspicious_stew", "components": {"minecraft:suspicious_stew_effects": [{"id": "minecraft:saturation", "duration": 7}]}}}` brews only that stew. The bottle slot takes any item a brewing recipe names (`PotionIngredient.isPotionInput` reads `RecipePropertySet.BREWING_INPUTS`). (Verified in bubbas_infused_gems game tests, real stand.)
- Brewing stand fuel is `DataComponents.BREWING_FUEL` (`Item.Properties#brewingFuel(ResourceKey<ContextIntProvider> uses)`), see items doc.
