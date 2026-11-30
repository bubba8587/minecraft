<!-- dte:A2,A1 -->

# Enchantments

Part of [Game content in code](README.md): scope, sources and the other parts are there.

Enchantments are a dynamic registry (JSON in `data/<ns>/enchantment/`). There is no code `Enchantment` class to subclass. What code can do:
- Reference: `ResourceKey<Enchantment>`; resolve `registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key)`; level on a stack: `EnchantmentHelper.getItemEnchantmentLevel(Holder<Enchantment>, ItemInstance)`.
- Register new **effect types** referenced from enchantment JSON:
```java
// docsref/enchantment/ModEnchantmentEffects.java + effect/LightningEnchantmentEffect.java
public record LightningEnchantmentEffect(LevelBasedValue amount) implements EnchantmentEntityEffect {
    public static final MapCodec<LightningEnchantmentEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        LevelBasedValue.CODEC.fieldOf("amount").forGetter(LightningEnchantmentEffect::amount)).apply(i, LightningEnchantmentEffect::new));
    @Override public void apply(ServerLevel level, int enchLevel, EnchantedItemInUse ctx, Entity target, Vec3 pos) {
        EntityTypes.LIGHTNING_BOLT.spawn(level, target.blockPosition(), EntitySpawnReason.TRIGGERED);
    }
    @Override public MapCodec<? extends EnchantmentEntityEffect> codec() { return CODEC; }
}
Registry.register(BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE, ExampleMod.id("lightning_effect"), LightningEnchantmentEffect.CODEC);
```
  Also `ENCHANTMENT_LOCATION_BASED_EFFECT_TYPE`, `ENCHANTMENT_VALUE_EFFECT_TYPE`, `ENCHANTMENT_LEVEL_BASED_VALUE_TYPE`, `ENCHANTMENT_PROVIDER_TYPE`, and new effect **component types** in `ENCHANTMENT_EFFECT_COMPONENT_TYPE` (registered as `DataComponentType`s; vanilla pattern in common world/item/enchantment/EnchantmentEffectComponents.java). Then use `"effects": { "minecraft:post_attack": [ { "effect": { "type": "example-mod:lightning_effect", ... } } ] }` in JSON.
- Fabric hooks (fapi fabric-item-api-v1 `EnchantmentEvents`): `ALLOW_ENCHANTING` (`TriState allowEnchanting(Holder<Enchantment>, ItemStack, EnchantingContext)`), `MODIFY_WITH_LOOKUP` (`(ResourceKey<Enchantment>, Enchantment.Builder, ResourceSource, RegistryOps.RegistryInfoLookup)`); `MODIFY` is deprecated. Per-item: override `FabricItem#canBeEnchantedWith(ItemStack, Holder<Enchantment>, EnchantingContext)`.
- Item enchantability: `Item.Properties#enchantable(int)` + item tags `minecraft:enchantable/*` (data).
- Enchanting-table power from blocks: override `FabricBlock#getProvidedEnchantmentPower(BlockState, BlockGetter, BlockPos)` (26.3).
- Datagen: `docsref/` client `datagen/ExampleModEnchantmentGenerator.java`.
