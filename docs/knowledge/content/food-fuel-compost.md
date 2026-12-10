<!-- dte:A2,A1 -->

# Food, consumables, fuel, compost

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Food and consumables

```java
// docsref/item/ModItems.java (checked on 26.4)
public static final Consumable POISON_CONSUMABLE = Consumables.defaultFood()
    .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.POISON, 6 * 20, 1), 1.0f)).build();
public static final FoodProperties POISON_FOOD = new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).alwaysEdible().build();
POISONOUS_APPLE = register(ids.POISONOUS_APPLE, Item::new, new Item.Properties().food(POISON_FOOD, POISON_CONSUMABLE));
```
- `FoodProperties(int nutrition, float saturation, boolean canAlwaysEat)`; `food(FoodProperties)` uses `Consumables.DEFAULT_FOOD`.
- `Consumable(float consumeSeconds, ItemUseAnimation animation, Holder<SoundEvent> sound, boolean hasConsumeParticles, List<ConsumeEffect> onConsumeEffects)`; builder `consumeSeconds`, `animation`, `sound`, `soundAfterConsume`, `hasConsumeParticles`, `onConsume`. Presets: `Consumables.defaultFood()`, `defaultDrink()`, `DEFAULT_FOOD`, `DEFAULT_DRINK`, `HONEY_BOTTLE`, `MILK_BUCKET`, `CHORUS_FRUIT`, `GOLDEN_APPLE`, ...
- Consume effects (`net.minecraft.world.item.consume_effects`): `ApplyStatusEffectsConsumeEffect`, `RemoveStatusEffectsConsumeEffect`, `ClearAllStatusEffectsConsumeEffect.INSTANCE`, `TeleportRandomlyConsumeEffect`, `PlaySoundConsumeEffect`; custom types register a `MapCodec` in `BuiltInRegistries.CONSUME_EFFECT_TYPE`.
- Non-food consumable: only `CONSUMABLE` (e.g. potions, drinks). Leftover: `usingConvertsTo(Items.GLASS_BOTTLE)` (`USE_REMAINDER`).
- Villager food: `villagerFood(nutrition)` (26.3; replaces hard-coded villager food map).

## Fuel, compost, brewing fuel (26.3 components)

Values are `ResolvableInt`/`ResolvableFloat`: either a constant or a reference to a reloadable `context_int_provider`/`context_float_provider` entry (resolved with a loot context; vanilla references let smokers/blast furnaces halve burn time).
```java
// Reference vanilla providers (recommended; behaves like vanilla in smokers/blast furnaces):
new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_COAL)               // 1600 ticks in furnace, 800 in fast furnaces
                     .compostable(ContextIntProviders.COMPOSTABLE_MEDIUM)              // 65% chance of +1 layer
                     .brewingFuel(ContextIntProviders.BREWING_DEFAULT_USES);           // 20 uses
// Constants:
new Item.Properties().component(DataComponents.COOKING_FUEL,
    new CookingFuel(new ResolvableInt.Constant(2400), ResolvableFloat.fromKey(ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER)));
new Item.Properties().component(DataComponents.COMPOSTABLE, new Compostable(new ResolvableInt.Constant(1))); // always +1 layer
// Other mods' / vanilla items:
DefaultItemComponentEvents.MODIFY.register(ctx -> ctx.modify(Items.STICK,
    b -> b.set(DataComponents.COMPOSTABLE, new Compostable(ContextIntProviders.COMPOSTABLE_LOW))));
```
- `Compostable.layers` = number of layers added (clamped 0..7), not a percent. Vanilla keys: `COMPOSTABLE_LOW` (30%), `LOW_MEDIUM` (50%), `MEDIUM` (65%), `MEDIUM_HIGH` (85%), `ALWAYS_ADD_ONE` (100%) (src: common world/level/storage/loot/providers/number/ints/ContextIntProviders.java). The Fabric 26.3 blog example `new Compostable(new ResolvableInt.Constant(1*100))` is wrong (adds 100 layers -> instantly full).
- Cooking keys: `COOKING_TIME_BAMBOO` 50, `WOOL_SLABS` 50, `WOOL_CARPETS` 67, `DRY_PLANTS` 100, `WOOD_ITEMS_EXTRA_SMALL` 100, `WOOL` 100, `WOOD_SLABS` 150, `WOOD_ITEMS_LARGE` 200, `ROOTS`/`WOOD_BLOCKS`/`WOOD_ITEMS_SMALL` 300, `HANGING_SIGNS` 800, `BOATS` 1200, `COAL` 1600, `BLAZE_ROD` 2400, `DRIED_KELP_BLOCK` 4001, `COAL_BLOCK` 16000, `LAVA_BUCKET` 20000. A constant burn time does NOT get halved in blast furnace/smoker; define your own `data/<ns>/context_int_provider/...json` like vanilla's `cooking/time_coal.json` (`{"type":"minecraft:div","left":1600,"right":{"type":"minecraft:conditional","condition":"minecraft:block/fast_cooking",...}}`) and reference it with `cookingFuel(myKey)`.
- Furnace checks `itemStack.has(DataComponents.COOKING_FUEL)`; composter checks `COMPOSTABLE`; there is no item-tag path.
- Removed in 26.3: `FuelRegistry`, `FuelValueEvents` (docsref still uses it), `CompostingChanceRegistry`/`CompostableRegistry` (docsref still uses it), vanilla `FuelValues`.
