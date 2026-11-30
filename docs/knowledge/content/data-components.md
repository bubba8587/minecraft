<!-- dte:A2,A1 -->

# Data components

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Vanilla component list (26.3, `net.minecraft.core.component.DataComponents`)

Generic: `CUSTOM_DATA, MAX_STACK_SIZE, MAX_DAMAGE, DAMAGE, UNBREAKABLE, USE_EFFECTS, CUSTOM_NAME, ITEM_NAME, ITEM_MODEL, LORE, RARITY, ENCHANTMENTS, STORED_ENCHANTMENTS, CAN_PLACE_ON, CAN_BREAK, ATTRIBUTE_MODIFIERS, CUSTOM_MODEL_DATA, TOOLTIP_DISPLAY, TOOLTIP_STYLE, REPAIR_COST, CREATIVE_SLOT_LOCK, ENCHANTMENT_GLINT_OVERRIDE, INTANGIBLE_PROJECTILE, FOOD, CONSUMABLE, USE_REMAINDER, USE_COOLDOWN, DAMAGE_RESISTANT, TOOL, WEAPON, ATTACK_RANGE, MINIMUM_ATTACK_CHARGE, DAMAGE_TYPE, ENCHANTABLE, EQUIPPABLE, REPAIRABLE, GLIDER, DEATH_PROTECTION, BLOCKS_ATTACKS, PIERCING_WEAPON, KINETIC_WEAPON, ATTACK_ANIMATION, INTERACT_ANIMATION, BREAK_SOUND`; 26.x additions: `ADDITIONAL_TRADE_COST, BLOCK_TRANSFORMER, VILLAGER_FOOD, COMPOSTABLE, COOKING_FUEL, BREWING_FUEL, MOB_VISIBILITY, DYE` (26.1), `SULFUR_CUBE_CONTENT` (26.2), `WAXED`, `CUSHION_COLOR`, `SIGN_TEXT_FRONT/BACK`. Content: `DYED_COLOR, MAP_ID, MAP_DECORATIONS, CHARGED_PROJECTILES, BUNDLE_CONTENTS, POTION_CONTENTS, POTION_DURATION_SCALE, SUSPICIOUS_STEW_EFFECTS, WRITABLE_BOOK_CONTENT, WRITTEN_BOOK_CONTENT, TRIM, ENTITY_DATA, BUCKET_ENTITY_DATA, BLOCK_ENTITY_DATA, INSTRUMENT, PROVIDES_TRIM_MATERIAL, PROVIDES_BANNER_PATTERNS, JUKEBOX_PLAYABLE, RECIPES, LODESTONE_TRACKER, FIREWORK_EXPLOSION, FIREWORKS, PROFILE, NOTE_BLOCK_SOUND, BANNER_PATTERNS, BASE_COLOR, POT_DECORATIONS, CONTAINER, BLOCK_STATE, BEES, LOCK, CONTAINER_LOOT`, plus entity-variant components (`WOLF_VARIANT`, `CAT_VARIANT`, ... `PAINTING_VARIANT`). (src: common core/component/DataComponents.java)

## Custom component type

```java
// docsref/component/ModComponents.java; builder src: common core/component/DataComponentType.java
public static final DataComponentType<Integer> CLICK_COUNT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
    ExampleMod.id("click_count"),
    DataComponentType.<Integer>builder()
        .persistent(ExtraCodecs.NON_NEGATIVE_INT)         // Codec: saved to disk/commands/JSON; omit => transient
        .networkSynchronized(ByteBufCodecs.VAR_INT)       // StreamCodec<? super RegistryFriendlyByteBuf, T>; needed for client display
        .build());                                         // also .cacheEncoding(), .ignoreSwapAnimation()

public record Temperature(float temperature, boolean burnt) implements TooltipProvider {
    public static final Codec<Temperature> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.FLOAT.fieldOf("temperature").forGetter(Temperature::temperature),
        Codec.BOOL.optionalFieldOf("burnt", false).forGetter(Temperature::burnt)).apply(i, Temperature::new));
    public static final StreamCodec<ByteBuf, Temperature> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.FLOAT, Temperature::temperature, ByteBufCodecs.BOOL, Temperature::burnt, Temperature::new);
    @Override public void addToTooltip(Item.TooltipContext ctx, Consumer<Component> out, TooltipFlag flag, DataComponentGetter components) {
        out.accept(Component.translatable("item.example-mod.temperature.info", temperature).withStyle(ChatFormatting.GOLD));
    }
}
```
Rules: component values must be immutable and implement `equals/hashCode` (records). A client without the mod cannot decode a synced custom component (Fabric registry sync will refuse the connection for the missing registry entry).

Tooltips from components: vanilla only calls `TooltipProvider` for its own list; register yours with `ItemComponentTooltipProviderRegistry.addAfter(DataComponents.DAMAGE, MY_TYPE)` / `addBefore` / `addFirst` / `addLast` (overloads take `TooltipProvider.Getter<T>` for non-TooltipProvider types). Hide via `TOOLTIP_DISPLAY`. `TooltipFlag#shouldDisplayAllInformation()` (26.3, Fabric+NeoForge, `FabricTooltipFlag`) for recipe viewers.

## Reading/writing on stacks

```java
int n = stack.getOrDefault(MY_TYPE, 0);  stack.set(MY_TYPE, n + 1);   // set(type, null) removes
stack.has(T); stack.get(T); stack.remove(T);
stack.update(MY_TYPE, 0, v -> v + 1);
CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("x", 1));   // NBT bag; prefer real components
stack.applyComponents(DataComponentPatch); stack.copy(); stack.consume(1, livingEntity); stack.hurtAndBreak(1, entity, EquipmentSlot.MAINHAND);
```
Prototype (default) components: `item.components()` / `holder.components()` (bound only after datapack load). `ItemStack#getComponentsPatch()` holds the diff.

## Changing default components of other items

```java
// fapi fabric-item-api-v1 testmod DefaultItemComponentTest.java
DefaultItemComponentEvents.MODIFY.register(ctx -> {
    ctx.modify(Items.GOLD_INGOT, b -> b.set(DataComponents.ITEM_NAME, Component.literal("Fool's Gold")));
    ctx.modify(Items.BEEF, b -> b.set(DataComponents.FOOD, null));                                 // remove
    ctx.modify(Items.NETHERITE_AXE, (b, registries, item) -> { /* registries.getOrThrow(Enchantments.FIRE_ASPECT) */ });
    ctx.modify(item -> item.components().has(DataComponents.FIREWORKS), (b, item) -> b.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
});
```
Runs at every component bind (datapack load). Use a later event phase (`MODIFY.addPhaseOrdering(Event.DEFAULT_PHASE, late)`) to see other mods' changes.
