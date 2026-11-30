<!-- dte:A2,A1 -->

# Yarn -> Mojang cheat sheet (all Mojang names verified to exist in 26.3 source)

Part of [Porting to 26.x](README.md): scope, sources and the other parts are there.

Yarn names are given for searching old code. Paths are relative to `net/minecraft/` unless they start with `com/`. `(c)` means client-only (in `/tmp/claude-0/mcsrc/client`). **`Identifier` is the Mojang name in 26.3** (`resources/Identifier.java`); `ResourceLocation` no longer exists (Mojang renamed it in 1.21.11).

## Core, registries, ids

| Yarn | Mojang 26.3 | Path |
|---|---|---|
| `Identifier` | `Identifier` (`fromNamespaceAndPath`, `parse`, `withDefaultNamespace`, `getNamespace`, `getPath`) | `resources/Identifier` |
| `RegistryKey` | `ResourceKey` (`create(registryKey, id)`, **`identifier()`** returns the id, `registry()`) | `resources/ResourceKey` |
| `Registry` | `Registry` | `core/Registry` |
| `Registries` (static registries) | `BuiltInRegistries` | `core/registries/BuiltInRegistries` |
| `RegistryKeys` | `Registries` | `core/registries/Registries` |
| `RegistryEntry` | `Holder` | `core/Holder` |
| `RegistryEntryList` | `HolderSet` | `core/HolderSet` |
| `RegistryWrapper.WrapperLookup` | `HolderLookup.Provider` | `core/HolderLookup` |
| `DynamicRegistryManager` | `RegistryAccess` | `core/RegistryAccess` |
| `TagKey` | `TagKey` | `tags/TagKey` |
| `BlockTags` / `ItemTags` | same | `tags/` |
| `Util` | `Util` | `util/Util` (note: package `net.minecraft.util`) |
| `MathHelper` | `Mth` | `util/Mth` |
| `Random` (MC) | `RandomSource` | `util/RandomSource` |
| `StringIdentifiable` | `StringRepresentable` | `util/StringRepresentable` |
| `Uuids` | `UUIDUtil` | `core/UUIDUtil` |
| `Formatting` | `ChatFormatting` (mostly superseded by `Style`) | `ChatFormatting` |

## World, positions, math

| Yarn | Mojang | Path |
|---|---|---|
| `World` | `Level` | `world/level/Level` |
| `ServerWorld` | `ServerLevel` | `server/level/ServerLevel` |
| `ClientWorld` | `ClientLevel` (c) | `client/multiplayer/ClientLevel` |
| `WorldView` | `LevelReader` | `world/level/LevelReader` |
| `WorldAccess` | `LevelAccessor` | `world/level/LevelAccessor` |
| `BlockView` | `BlockGetter` | `world/level/BlockGetter` |
| `BlockPos` | `BlockPos` (`above/below/relative/offset/north`) | `core/BlockPos` |
| `Vec3d` | `Vec3` | `world/phys/Vec3` |
| `Box` | `AABB` | `world/phys/AABB` |
| `Direction` | `Direction` | `core/Direction` |
| `ChunkPos` | `ChunkPos` (a **record** since 26.1) | `world/level/ChunkPos` |
| `WorldChunk` | `LevelChunk` | `world/level/chunk/LevelChunk` |
| `Heightmap` | `Heightmap` | `world/level/levelgen/Heightmap` |
| `GameMode` | `GameType` | `world/level/GameType` |
| `GameRules` | `GameRules` (moved package) | `world/level/gamerules/GameRules` |
| `PersistentState` | `SavedData` | `world/level/saveddata/SavedData` |
| `WorldSavePath` | `LevelResource` | `world/level/storage/LevelResource` |
| `Biome` / `DimensionType` | same | `world/level/biome/Biome`, `world/level/dimension/DimensionType` |
| `BlockHitResult` | `BlockHitResult` | `world/phys/BlockHitResult` |
| `RaycastContext` | `ClipContext` | `world/level/ClipContext` |
| `VoxelShape` / `VoxelShapes` | `VoxelShape` / `Shapes` | `world/phys/shapes/` |
| `ShapeContext` | `CollisionContext` | `world/phys/shapes/CollisionContext` |

## Entities

| Yarn | Mojang | Path |
|---|---|---|
| `Entity` / `LivingEntity` | same | `world/entity/` |
| `MobEntity` | `Mob` | `world/entity/Mob` |
| `PathAwareEntity` | `PathfinderMob` | `world/entity/PathfinderMob` |
| `PlayerEntity` | `Player` (extends `Avatar`) | `world/entity/player/Player` |
| `ServerPlayerEntity` | `ServerPlayer` | `server/level/ServerPlayer` |
| `ClientPlayerEntity` | `LocalPlayer` (c) | `client/player/LocalPlayer` |
| `EntityType` | `EntityType`. **Vanilla constants live in `EntityTypes`** | `world/entity/EntityType`, `world/entity/EntityTypes` |
| `SpawnGroup` | `MobCategory` | `world/entity/MobCategory` |
| `EntityAttributes` | `Attributes` | `world/entity/ai/attributes/Attributes` |
| `StatusEffect` / `StatusEffectInstance` | `MobEffect` / `MobEffectInstance` | `world/effect/` |
| `DamageSource` | `DamageSource` | `world/damagesource/DamageSource` |
| `EquipmentSlot` | `EquipmentSlot` | `world/entity/EquipmentSlot` |
| `ProjectileEntity` | `Projectile` | `world/entity/projectile/Projectile` |
| `ItemEntity` | `ItemEntity` | `world/entity/item/ItemEntity` |
| `ExperienceOrbEntity` | `ExperienceOrb` | `world/entity/ExperienceOrb` |

## Items, blocks, components

| Yarn | Mojang | Path |
|---|---|---|
| `Item` / `Item.Settings` | `Item` / `Item.Properties` | `world/item/Item` |
| `ItemStack` | `ItemStack`; immutable twin `ItemStackTemplate` | `world/item/` |
| `ItemConvertible` | `ItemLike` | `world/level/ItemLike` |
| `Items` / `BlockItem` | same | `world/item/` |
| `ItemGroup` / `ItemGroups` | `CreativeModeTab` / `CreativeModeTabs` | `world/item/` |
| `ItemUsageContext` | `UseOnContext` | `world/item/context/UseOnContext` |
| `ItemPlacementContext` | `BlockPlaceContext` | `world/item/context/BlockPlaceContext` |
| `ActionResult` | `InteractionResult` (sealed interface) | `world/InteractionResult` |
| `Hand` | `InteractionHand` | `world/InteractionHand` |
| `ToolMaterial` | `ToolMaterial` (record) | `world/item/ToolMaterial` |
| `TooltipType` | `TooltipFlag` | `world/item/TooltipFlag` |
| `Rarity` | `Rarity` | `world/item/Rarity` |
| `ComponentType` / `DataComponentTypes` | `DataComponentType` / `DataComponents` | `core/component/` |
| `FoodComponent` | `FoodProperties` | `world/food/FoodProperties` |
| `ConsumableComponent` | `Consumable` | `world/item/component/Consumable` |
| `EquippableComponent` | `Equippable` | `world/item/equipment/Equippable` |
| `AttributeModifiersComponent` | `ItemAttributeModifiers` | `world/item/component/ItemAttributeModifiers` |
| `Block` / `Blocks` | same | `world/level/block/` |
| `AbstractBlock.Settings` | `BlockBehaviour.Properties` | `world/level/block/state/BlockBehaviour` |
| `BlockState` | `BlockState` (`getValue`, `setValue`) | `world/level/block/state/BlockState` |
| `StateManager` | `StateDefinition` | `world/level/block/state/StateDefinition` |
| `Properties` (block state) | `BlockStateProperties` | `world/level/block/state/properties/BlockStateProperties` |
| `BooleanProperty` / `IntProperty` | `BooleanProperty` / `IntegerProperty` | same dir |
| `BlockSoundGroup` | `SoundType` | `world/level/block/SoundType` |
| `BlockWithEntity` | `BaseEntityBlock` | `world/level/block/BaseEntityBlock` |
| `BlockEntity` / `BlockEntityType` | same; **vanilla constants in `BlockEntityTypes`** | `world/level/block/entity/` |
| `FluidState` / `Fluids` | same | `world/level/material/` |
| `Enchantment` | `Enchantment` | `world/item/enchantment/Enchantment` |
| `Recipe` / `RecipeType` / `Ingredient` / `RecipeSerializer` | same (`RecipeSerializer` is a record) | `world/item/crafting/` |
| `LootTable` / `LootPool` / `ItemEntry` | `LootTable` / `LootPool` / `LootItem` | `world/level/storage/loot/...` |
| `LootContextParameters` | `LootContextParams` | `world/level/storage/loot/parameters/LootContextParams` |

## Data, NBT, network, commands

| Yarn | Mojang | Path |
|---|---|---|
| `NbtCompound` / `NbtList` / `NbtElement` | `CompoundTag` / `ListTag` / `Tag` | `nbt/` |
| `NbtOps` | `NbtOps` | `nbt/NbtOps` |
| `ReadView` / `WriteView` | `ValueInput` / `ValueOutput` | `world/level/storage/` |
| `PacketByteBuf` / `RegistryByteBuf` | `FriendlyByteBuf` / `RegistryFriendlyByteBuf` | `network/` |
| `PacketCodec` / `PacketCodecs` | `StreamCodec` / `ByteBufCodecs` | `network/codec/` |
| `CustomPayload` | `CustomPacketPayload` | `network/protocol/common/custom/CustomPacketPayload` |
| `ClientConnection` | `Connection` | `network/Connection` |
| `ServerPlayNetworkHandler` | `ServerGamePacketListenerImpl` | `server/network/` |
| `ClientPlayNetworkHandler` | `ClientPacketListener` (c) | `client/multiplayer/` |
| `PlayerManager` | `PlayerList` | `server/players/PlayerList` |
| `ServerChunkManager` | `ServerChunkCache` | `server/level/ServerChunkCache` |
| `ServerCommandSource` / `CommandManager` | `CommandSourceStack` / `Commands` | `commands/` |
| `Text` / `MutableText` / `Style` | `Component` / `MutableComponent` / `Style` | `network/chat/` |
| `ScoreboardObjective` | `Objective` | `world/scores/Objective` |
| `ResourceManager` | `ResourceManager` | `server/packs/resources/ResourceManager` |
| `TestContext` | `GameTestHelper` | `gametest/framework/GameTestHelper` |
| `RecipeExporter` / `ShapedRecipeJsonBuilder` | `RecipeOutput` / `ShapedRecipeBuilder` | `data/recipes/` |
| `BlockStateModelGenerator` / `ItemModelGenerator` | `BlockModelGenerators` / `ItemModelGenerators` (c) | `client/data/models/` |

## Menus and GUI (client)

| Yarn | Mojang | Path |
|---|---|---|
| `ScreenHandler` / `ScreenHandlerType` | `AbstractContainerMenu` / `MenuType` | `world/inventory/` |
| `NamedScreenHandlerFactory` | `MenuProvider` | `world/MenuProvider` |
| `Slot` | `Slot` | `world/inventory/Slot` |
| `Inventory` / `SimpleInventory` | `Container` / `SimpleContainer` | `world/` |
| `PlayerInventory` | `Inventory` | `world/entity/player/Inventory` |
| `MinecraftClient` | `Minecraft` (c) (`gui` field holds the screen since 26.2) | `client/Minecraft` |
| `MinecraftServer` | `MinecraftServer` | `server/MinecraftServer` |
| `Screen` / `HandledScreen` | `Screen` / `AbstractContainerScreen` (c) | `client/gui/screens/...` |
| `DrawContext` | **`GuiGraphicsExtractor`** (c). `GuiGraphics` does not exist in 26.x | `client/gui/GuiGraphicsExtractor` |
| `TextRenderer` | `Font` (c) | `client/gui/Font` |
| `ButtonWidget` / `TextFieldWidget` / `ClickableWidget` | `Button` / `EditBox` / `AbstractWidget` (c) | `client/gui/components/` |
| `Drawable` / `Element` | `Renderable` / `GuiEventListener` (c) | `client/gui/components/...` |
| `KeyBinding` | `KeyMapping` (c) | `client/KeyMapping` |
| `InputUtil` | `InputConstants` (c) | `com/mojang/blaze3d/platform/InputConstants` |

## Rendering (client)

| Yarn | Mojang | Path |
|---|---|---|
| `MatrixStack` | `PoseStack` | `com/mojang/blaze3d/vertex/PoseStack` |
| `VertexConsumerProvider` | (was `MultiBufferSource`; **removed in 26.2**) use `SubmitNodeCollector` / `OrderedSubmitNodeCollector` | `client/renderer/SubmitNodeCollector` |
| `VertexConsumer` / `BufferBuilder` | same | `com/mojang/blaze3d/vertex/` |
| `Tessellator` | (was `Tesselator`; **removed**) | - |
| `RenderLayer` | `RenderType` | `client/renderer/rendertype/RenderType` |
| `BlockRenderLayer` | `ChunkSectionLayer` | `client/renderer/chunk/ChunkSectionLayer` |
| `EntityRenderer` / `EntityRendererFactory.Context` | `EntityRenderer` / `EntityRendererProvider.Context` | `client/renderer/entity/` |
| `BlockEntityRenderer` | `BlockEntityRenderer` | `client/renderer/blockentity/` |
| `EntityModel` / `ModelPart` / `EntityModelLayer` | `EntityModel` / `ModelPart` / `ModelLayerLocation` | `client/model/...` |
| `Camera` / `GameRenderer` / `WorldRenderer` | `Camera` / `GameRenderer` / `LevelRenderer` | `client/...` |
| `Sprite` / `SpriteAtlasTexture` | `TextureAtlasSprite` / `TextureAtlas` | `client/renderer/texture/` |
| `ParticleManager` | `ParticleEngine` | `client/particle/ParticleEngine` |
| `ParticleEffect` / `ParticleTypes` | `ParticleOptions` / `ParticleTypes` | `core/particles/` |
| `SoundEvent` / `SoundEvents` / `SoundCategory` | `SoundEvent` / `SoundEvents` / `SoundSource` | `sounds/` |
| `PositionedSoundInstance` | `SimpleSoundInstance` | `client/resources/sounds/SimpleSoundInstance` |

## Frequently used methods (verified in 26.3)

| Yarn | Mojang 26.3 |
|---|---|
| `world.isClient` | `level.isClientSide()` (`Level`) |
| `world.spawnEntity(e)` | `level.addFreshEntity(e)` (`LevelWriter`) |
| `world.setBlockState(pos, s)` | `level.setBlockAndUpdate(pos, s)` / `setBlock(pos, s, flags)` |
| `world.getTime()` | `level.getGameTime()` (`LevelAccessor`) |
| `world.getRegistryKey()` | `level.dimension()` |
| `entity.getWorld()` / `getPos()` / `getBlockPos()` / `getVelocity()` | `entity.level()` / `position()` / `blockPosition()` / `getDeltaMovement()` |
| `entity.damage(world, src, amt)` | `entity.hurtServer(ServerLevel, DamageSource, float)` |
| `entity.discard()` | `discard()` |
| `player.getStackInHand(hand)` | `getItemInHand(hand)` (`LivingEntity`) |
| `player.sendMessage(text, false)` | `serverPlayer.sendSystemMessage(Component)` |
| `player.sendMessage(text, true)` | `sendOverlayMessage(Component)` (`Player`); `displayClientMessage` no longer exists |
| `stack.isOf(item)` / `decrement(n)` / `increment(n)` / `getName()` | `stack.is(item)` / `shrink(n)` / `grow(n)` / `getHoverName()` |
| `stack.get(DataComponentTypes.X)` | `stack.get(DataComponents.X)` (`DataComponentHolder`) |
| `block.getDefaultState()` | `defaultBlockState()` |
| `appendProperties(StateManager.Builder)` | `createBlockStateDefinition(StateDefinition.Builder)` |
| `state.get(P)` / `state.with(P, v)` | `getValue(P)` / `setValue(P, v)` |
| `Block#onUse` / `onUseWithItem` | `useWithoutItem` / `useItemOn` (`BlockBehaviour`) |
| `Block#onStateReplaced` | `affectNeighborsAfterRemoval(BlockState, ServerLevel, BlockPos, boolean)` |
| `Item#use(World, PlayerEntity, Hand)` / `useOnBlock(ItemUsageContext)` | `use(Level, Player, InteractionHand)` / `useOn(UseOnContext)` |
| `server.getPlayerManager()` / `getOverworld()` / `getWorld(key)` | `getPlayerList()` / `overworld()` / `getLevel(key)` |
| `MinecraftClient.getInstance().setScreen(s)` | `Minecraft.getInstance().gui.setScreen(s)` (26.2+) |
| `Screen#render(DrawContext, ...)` | `extractRenderState(GuiGraphicsExtractor, int, int, float)` |
| `Text.literal/translatable` | `Component.literal/translatable` |
| `Identifier.of(ns, path)` | `Identifier.fromNamespaceAndPath(ns, path)` / `Identifier.parse("ns:path")` |
| `RegistryKey#getValue()` | `ResourceKey#identifier()` |
| `Registry.register(Registries.ITEM, id, item)` | `Registry.register(BuiltInRegistries.ITEM, id, item)` (vanilla itself uses `Items.registerItem(ItemIds.X, ...)`) |
