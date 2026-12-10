<!-- dte:A2,A1 -->

# Item use, tools, weapons, armor

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Use / interaction flow and `InteractionResult`

`InteractionResult` is a sealed interface (src: common world/InteractionResult.java): `SUCCESS` (swing, client-predicted), `SUCCESS_SERVER` (swing only from server), `CONSUME` (no swing), `FAIL`, `PASS`, `TRY_WITH_EMPTY_HAND` (block `useItemOn` default: fall through to `useWithoutItem`). `Success#heldItemTransformedTo(ItemStack)` replaces the held stack (buckets, bottles); `withoutItem()` marks not-an-item-interaction. There is no `InteractionResultHolder` anymore (removed 1.21.2).

Item hooks (src: common world/item/Item.java):
```java
InteractionResult use(Level level, Player player, InteractionHand hand);     // right-click air (and fallback). Default handles CONSUMABLE, swappable EQUIPPABLE, BLOCKS_ATTACKS, KINETIC_WEAPON
InteractionResult useOn(UseOnContext ctx);                                    // right-click block. Default applies BLOCK_TRANSFORMER component (26.3)
InteractionResult interactLivingEntity(ItemStack, Player, LivingEntity target, InteractionHand);
void onUseTick(Level, LivingEntity, ItemStack, int ticksRemaining);           // while held use
ItemStack finishUsingItem(ItemStack, Level, LivingEntity);                    // after getUseDuration ticks; default CONSUMABLE.onConsume
boolean releaseUsing(ItemStack, Level, LivingEntity, int remainingTime);      // returns boolean now
int getUseDuration(ItemStack, LivingEntity);  ItemUseAnimation getUseAnimation(ItemStack);  boolean useOnRelease(ItemStack);
void inventoryTick(ItemStack, ServerLevel, Entity owner, @Nullable EquipmentSlot slot);       // server-only signature
boolean mineBlock(...); void hurtEnemy(ItemStack, LivingEntity target, LivingEntity attacker); void postHurtEnemy(...);
float getAttackDamageBonus(Entity victim, float damage, DamageSource); @Nullable DamageSource getItemDamageSource(LivingEntity);
boolean overrideStackedOnOther(...); boolean overrideOtherStackedOnMe(...); Optional<TooltipComponent> getTooltipImage(ItemStack);
void onCraftedBy(ItemStack, Player); boolean isFoil(ItemStack); boolean isBarVisible/ getBarWidth/ getBarColor(ItemStack);
```
Continuous use: in `use` call `player.startUsingItem(hand); return InteractionResult.CONSUME;` and give `getUseDuration` > 0 (or just use a `Consumable` component).

Example (docsref/item/custom/LightningStick.java, checked on 26.4):
```java
@Override public InteractionResult use(Level level, Player user, InteractionHand hand) {
    if (level.isClientSide()) return InteractionResult.PASS;            // isClientSide() is a method
    BlockPos p = user.blockPosition().relative(user.getDirection(), 10);
    LightningBolt bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);   // EntityTypes, not EntityType
    bolt.setPos(Vec3.atBottomCenterOf(p)); level.addFreshEntity(bolt);
    return InteractionResult.SUCCESS;
}
```
Cooldowns: `player.getCooldowns().addCooldown(stack, ticks)` / `addCooldown(Identifier group, ticks)` / `isOnCooldown(stack)` (src: common world/item/ItemCooldowns.java); or declaratively `Item.Properties#useCooldown(seconds)` / `new UseCooldown(seconds, Optional.of(groupId))` which vanilla applies after successful use.

Fabric events instead of subclassing (fapi fabric-events-interaction-v0): `UseItemCallback.EVENT` `(player, level, hand)`, `UseBlockCallback.EVENT` `(player, level, hand, BlockHitResult)`, `UseEntityCallback.EVENT`, `AttackBlockCallback`, `AttackEntityCallback`, `PlayerBlockBreakEvents.BEFORE/AFTER/CANCELED`. 26.1 added narrower ones that keep vanilla logic around the method call: `ItemEvents.USE_ON` / `ItemEvents.USE`, `BlockEvents.USE_ITEM_ON` / `BlockEvents.USE_WITHOUT_ITEM` (return non-null to replace the call). `ItemClickBehaviorCallback` for inventory click behaviour.

## Tools, weapons, shields

```java
// Numbers below = vanilla iron tools (common world/item/Items.java:1629-1633)
// ToolMaterial is a record (src: common world/item/ToolMaterial.java)
// (TagKey<Block> incorrectBlocksForDrops, int durability, float speed, float attackDamageBonus, int enchantmentValue, TagKey<Item> repairItems)
public static final TagKey<Block> INCORRECT_FOR_GUIDITE = TagKey.create(Registries.BLOCK, ExampleMod.id("incorrect_for_guidite_tool"));
public static final ToolMaterial GUIDITE = new ToolMaterial(INCORRECT_FOR_GUIDITE, 455, 5.0F, 1.5F, 22, ModTags.REPAIRS_GUIDITE);

GUIDITE_SWORD   = register(ids.SWORD,   Item::new, new Item.Properties().sword(GUIDITE, 3.0F, -2.4F));
GUIDITE_PICKAXE = register(ids.PICKAXE, Item::new, new Item.Properties().pickaxe(GUIDITE, 1.0F, -2.8F));
GUIDITE_AXE     = register(ids.AXE,     Item::new, new Item.Properties().axe(GUIDITE, 6.0F, -3.1F));   // 26.3: no AxeItem
GUIDITE_SHOVEL  = register(ids.SHOVEL,  Item::new, new Item.Properties().shovel(GUIDITE, 1.5F, -3.0F));
GUIDITE_HOE     = register(ids.HOE,     Item::new, new Item.Properties().hoe(GUIDITE, -2.0F, -1.0F));
GUIDITE_SPEAR   = register(ids.SPEAR,   Item::new, new Item.Properties().spear(GUIDITE, 0.95F, 0.95F, 0.6F, 2.5F, 11.0F, 6.75F, 5.1F, 11.25F, 4.6F)); // = vanilla IRON_SPEAR numbers
```
- `pickaxe/axe/hoe/shovel` = `tool(material, BlockTags.MINEABLE_WITH_X, dmg, speed, disableBlocking)` + for axe/hoe/shovel a delayed `BLOCK_TRANSFORMER` pointing at `BlockTransformers.AXE/HOE/SHOVEL` (that is how stripping/tilling/pathing works since 26.3). Axes set `disableBlockingSeconds = 5`.
- Attack damage/speed args are added to the player base (1 dmg, 4.0 speed) via `ATTRIBUTE_MODIFIERS` with ids `Item.BASE_ATTACK_DAMAGE_ID` / `BASE_ATTACK_SPEED_ID`.
- The block tag (`incorrect_for_*`) must exist as data (`data/<ns>/tags/block/incorrect_for_guidite_tool.json`), typically including `#minecraft:incorrect_for_iron_tool` etc. Item tags `minecraft:pickaxes`, `swords`, ... are what enchantments and vanilla checks use: add your tools to them.
- Components directly: `new Tool(List<Tool.Rule> rules, float defaultMiningSpeed, int damagePerBlock, boolean canDestroyBlocksInCreative)` with `Tool.Rule.minesAndDrops(HolderSet<Block>, speed)`, `deniesDrops(...)`, `overrideSpeed(...)`; `new Weapon(int itemDamagePerAttack, float disableBlockingForSeconds)`; `KineticWeapon`, `PiercingWeapon`, `AttackRange`, `SwingAnimation` (spears, 1.21.11+).
- Shield (docsref/item/ModItems.java, matches vanilla `Items.SHIELD` on 26.4): `ShieldItem::new` with `.durability(336).component(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).repairable(tag).equippableUnswappable(EquipmentSlot.OFFHAND).dispensed(DispenseBehaviorIds.EQUIPMENT).delayedComponent(DataComponents.BLOCKS_ATTACKS, ctx -> new BlocksAttacks(0.25F, 1.0F, List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)), new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F), Optional.of(ctx.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)), Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK))).component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)`. Any item with `BLOCKS_ATTACKS` blocks on use.
- Tweak a builder-made component in place: `Item.Properties#modifyComponent(DataComponents.TOOL, (orig, registries, key) -> new Tool(...))` (fapi testmod `ModifyComponentsInPropertiesTestSetup`).

## Armor / equipment

```java
// docsref/item/armor/GuiditeArmorMaterial.java; src: common world/item/equipment/ArmorMaterial.java
public static final ResourceKey<EquipmentAsset> GUIDITE_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, ExampleMod.id("guidite"));
public static final ArmorMaterial GUIDITE_ARMOR = new ArmorMaterial(
    15,                                                         // base durability multiplier
    Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 8, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3, ArmorType.BODY, 11),
    5,                                                          // enchantment value
    SoundEvents.ARMOR_EQUIP_IRON,                               // Holder<SoundEvent>
    0.0F, 0.0F,                                                 // toughness, knockback resistance
    ModTags.REPAIRS_GUIDITE,                                    // TagKey<Item>
    GUIDITE_ASSET);
HELMET = register(ids.HELMET, Item::new, new Item.Properties().humanoidArmor(GUIDITE_ARMOR, ArmorType.HELMET));
// humanoidArmor already sets durability(type.getDurability(material.durability())); docsref sets it again (redundant)
```
- `Equippable.builder(EquipmentSlot)` -> `.setEquipSound(Holder<SoundEvent>)`, `.setAsset(ResourceKey<EquipmentAsset>)`, `.setCameraOverlay(Identifier)`, `.setAllowedEntities(EntityType<?>... | HolderSet)`, `.setDispensable`, `.setSwappable`, `.setDamageOnHurt`, `.setEquipOnInteract`, `.setCanBeSheared`, `.setShearingSound`, `.build()`. Any item can be wearable via `EQUIPPABLE`.
- Client assets: `assets/<ns>/equipment/<asset path>.json` (layers -> `textures/entity/equipment/<layer type>/<texture>.png`); item model as usual. See resource-pack/client docs.
- Animal armor: `wolfArmor`, `horseArmor`, `nautilusArmor` (26.x). Elytra-like: `GLIDER` component + `EQUIPPABLE` chest; Fabric `EntityElytraEvents.ALLOW/CUSTOM`.
