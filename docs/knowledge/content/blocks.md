<!-- dte:A2,A1 -->

# Blocks: registering, states, shapes, interaction

Part of [Game content in code](README.md): scope, sources and the other parts are there.

## Registering blocks

```java
// docsref/block/ModBlocks.java; vanilla Blocks.register (common world/level/block/Blocks.java:5655)
private static Block register(ResourceKey<Block> key, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
    return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
}
private static Block register(BlockItemId id, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
    Block block = register(id.block(), factory, props);
    Registry.register(BuiltInRegistries.ITEM, id.item(), new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item())));
    return block;
}
public static final Block RUBY_BLOCK = register(ModBlockItemIds.RUBY_BLOCK, Block::new,
    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(5.0F, 6.0F).sound(BlockSoundSets.METAL).requiresCorrectToolForDrops());
public static final Block RUBY_STAIRS = register(ids.RUBY_STAIRS, p -> new StairBlock(RUBY_BLOCK.defaultBlockState(), p), BlockBehaviour.Properties.ofFullCopy(RUBY_BLOCK));
public static final Block RUBY_DOOR = register(ids.RUBY_DOOR, p -> new DoorBlock(BlockSetType.IRON, p), BlockBehaviour.Properties.of().noOcclusion());
```
Collections of colored blocks: `ColorCollection.registerBlocks(baseName, registerFn, factory, props...)` (26.2; see vanilla `Blocks.WOOL`, accessed as `Blocks.WOOL.white()`).

`BlockBehaviour.Properties` (src: common world/level/block/state/BlockBehaviour.java): `of()`, `ofFullCopy(block)`, `ofLegacyCopy(block)`, `mapColor(MapColor|DyeColor|Function<BlockState,MapColor>)`, `noCollision()`, `noOcclusion()`, `friction`, `speedFactor`, `jumpFactor`, `bounceRestitution`, `fallDistanceReduction` (new), `sound(ResourceKey<BlockSoundSet>)` (26.4: `BlockSoundSets.X`, `net.minecraft.world.level.block.sounds`; `SoundType` is gone), `lightLevel(ToIntFunction<BlockState>)`, `strength(destroy, blast)`, `strength(f)`, `instabreak()`, `destroyTime`, `explosionResistance`, `randomTicks()`, `dynamicShape()`, `noLootTable()`, `overrideLootTable(Optional<ResourceKey<LootTable>>)`, `ignitedByLava()`, `liquid()`, `forceSolidOn/Off()`, `pushReaction(PushReaction)` (values: `PUSH_PULL`, `PUSH`, `POPPED`, `IMMOVEABLE`, `IGNORE_ENTITY`; there is no `DESTROY`/`BLOCK`/`NORMAL`: plants use `POPPED`), `air()`, `isValidSpawn(...)`, `isRedstoneConductor(...)`, `isSuffocating(...)`, `isViewBlocking(StateArgumentPredicate<AABB>)` (now takes an AABB argument), `postProcess`, `emissiveRendering(Predicate<BlockState>)`, `requiresCorrectToolForDrops()`, `offsetType(OffsetType)`, `noTerrainParticles()`, `requiredFeatures(...)`, `instrument(NoteBlockInstrument)`, `replaceable()`, `setId(ResourceKey<Block>)`, `overrideDescription(String)`.
Fabric extras: `FabricBlock.FabricProperties#blockId()` / `blockIdOrThrow()`; `FabricBlock#getAppearance(...)` (connected textures), `FabricBlock#getProvidedEnchantmentPower(...)` (26.3); tag `fabric:can_climb_trapdoor_above` (`BlockFunctionalityTags`).

Mining: hardness from `strength`; tool requirement = `requiresCorrectToolForDrops()` + block tags `minecraft:mineable/pickaxe` etc. + `needs_iron_tool`/`incorrect_for_*` tags (data). Drops come from the block loot table; forgetting it = no drops.

## Block subclasses: states, shapes, interaction

No `codec()` override in 26.3 (removed with the `block_type` registry; delete `MapCodec CODEC` + `codec()` from ported code, including on `BaseEntityBlock` subclasses; docsref still shows it).
```java
public class LampBlock extends Block {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");    // or BlockStateProperties.LIT
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.boxZ(16.0, 13.0, 16.0)); // pre-rotated (north input)

    public LampBlock(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(FACING, Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT, FACING); }
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPES.get(s.getValue(FACING)); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getAbilities().mayBuild) return InteractionResult.PASS;
        level.setBlockAndUpdate(pos, s.cycle(LIT));
        level.playSound(player, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.TRY_WITH_EMPTY_HAND;  // default: falls through to useWithoutItem
    }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
}
// light: BlockBehaviour.Properties.of().lightLevel(s -> s.getValue(LampBlock.LIT) ? 15 : 0)
```
- Properties: `BooleanProperty.create(name)`, `IntegerProperty.create(name, min, max)`, `EnumProperty.create(name, Class<E extends Enum & StringRepresentable>[, values])`; shared ones in `BlockStateProperties`. Every state combination needs a blockstate JSON variant (client).
- Shapes (`net.minecraft.world.phys.shapes`): `Block.box(x1,y1,z1,x2,y2,z2)` (0..16 pixel units), `Block.cube(size)`, `Block.column(sizeXZ, minY, maxY)`, `Block.boxZ(...)`, `Shapes.or(...)`, `Shapes.block()`, `Shapes.empty()`, `Shapes.rotateHorizontal(north)`, `rotateAll`, `rotateHorizontalAxis`; `getShapeForEachState(fn[, ignoredProps...])` caches per state. Overrides: `getShape`, `getCollisionShape`, `getInteractionShape`, `getVisualShape`, `getOcclusionShape(BlockState)`, `getBlockSupportShape`, `getEntityInsideCollisionShape`. Use `noOcclusion()` for non-full blocks.
- Lifecycle/neighbour hooks (protected unless noted): `onPlace(state, level, pos, oldState, movedByPiston)`, `affectNeighborsAfterRemoval(state, ServerLevel, pos, movedByPiston)` (replaces old `onRemove`), `neighborChanged(state, level, pos, Block, @Nullable Orientation, movedByPiston)`, `updateShape(state, LevelReader, ScheduledTickAccess, pos, Direction, neighborPos, neighborState, RandomSource)`, `canSurvive(state, LevelReader, pos)`, `entityInside(state, level, pos, entity, InsideBlockEffectApplier, boolean isPrecise)`, `onProjectileHit`, `onExplosionHit`, `attack(state, level, pos, player)`; public: `setPlacedBy(level, pos, state, @Nullable LivingEntity, ItemStack)`, `playerWillDestroy(level, pos, state, player)` (returns BlockState), `playerDestroy(...)`, `stepOn(level, pos, state, entity)`, `fallOn(level, state, pos, entity, double fallDistance)`, `animateTick(state, level, pos, random)` (client particles), `getCloneItemStack(LevelReader, pos, state, boolean includeData)`, `getMenuProvider`.
- Update flags: `Block.UPDATE_NEIGHBORS` 1, `UPDATE_CLIENTS` 2, `UPDATE_ALL` 3; `level.setBlock(pos, state, flags)`, `setBlockAndUpdate`.

### Ticks

- Random ticks: `.randomTicks()` (or override `isRandomlyTicking(state)`) + `@Override protected void randomTick(BlockState, ServerLevel, BlockPos, RandomSource)`.
- Scheduled ticks: `level.scheduleTick(pos, this, delayTicks)` (from `ScheduledTickAccess`/`LevelAccessor`, also inside `updateShape` via the `ticks` param) + `@Override protected void tick(BlockState, ServerLevel, BlockPos, RandomSource)`.
- Per-tick logic needs a block entity ticker (`block-entities.md`).

### Redstone

```java
@Override protected boolean isSignalSource(BlockState s) { return true; }
@Override protected int getSignal(BlockState s, BlockGetter level, BlockPos pos, Direction dir) { return s.getValue(POWERED) ? 15 : 0; } // weak; default delegates to ownSignal
@Override protected int getDirectSignal(BlockState s, BlockGetter level, BlockPos pos, Direction dir) { return 0; }       // strong
@Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
@Override protected int getAnalogOutputSignal(BlockState s, Level level, BlockPos pos, Direction dir) { return 7; }       // comparator (now gets a Direction)
// reading: level.hasNeighborSignal(pos), level.getBestNeighborSignal(pos); notify: level.updateNeighborsAt(pos, this)
// react: neighborChanged(...)  (Orientation replaces fromPos since 1.21.2)
```
New hook: `ownSignal(BlockState, BlockGetter, BlockPos)` is what default `getSignal` returns. `shouldRedstoneWireConnectTo(state, level, pos, @Nullable Direction)`.

### Waterlogging (pattern from common world/level/block/LanternBlock.java)

```java
public class PipeBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    // add WATERLOGGED in createBlockStateDefinition and default state (false)
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(WATERLOGGED, ctx.getLevel().getFluidState(ctx.getClickedPos()).is(Fluids.WATER));
    }
    @Override protected BlockState updateShape(BlockState s, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction d, BlockPos np, BlockState ns, RandomSource r) {
        if (s.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(s, level, ticks, pos, d, np, ns, r);
    }
    @Override protected FluidState getFluidState(BlockState s) {
        return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
    }
}
```
