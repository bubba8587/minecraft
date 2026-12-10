<!-- dte:A2,A1 -->

# Block entities

Part of [Game content in code](README.md): scope, sources and the other parts are there.

```java
// Block
public class CounterBlock extends BaseEntityBlock {            // or extends Block implements EntityBlock
    public CounterBlock(Properties p) { super(p); }             // NO codec() in 26.3
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CounterBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState s, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.COUNTER, CounterBlockEntity::tick);
    }
}
// Type registration (either form)
public static final BlockEntityType<CounterBlockEntity> COUNTER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
    ExampleMod.id("counter"), FabricBlockEntityTypeBuilder.create(CounterBlockEntity::new, ModBlocks.COUNTER_BLOCK).build());
// vanilla ctor is public now: new BlockEntityType<>(CounterBlockEntity::new, Set.of(ModBlocks.COUNTER_BLOCK))
// FabricBlockEntityTypeBuilder: addBlock(s), canPotentiallyExecuteCommands(bool); build(Type) deprecated. type.addValidBlock(block) via FabricBlockEntityType.

// Block entity
public class CounterBlockEntity extends BlockEntity {
    private int clicks;
    public CounterBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.COUNTER, pos, state); }
    public static void tick(Level level, BlockPos pos, BlockState state, CounterBlockEntity be) { /* server tick */ }

    @Override protected void saveAdditional(ValueOutput out) { super.saveAdditional(out); out.putInt("clicks", clicks); }
    @Override protected void loadAdditional(ValueInput in)  { super.loadAdditional(in); clicks = in.getIntOr("clicks", 0); }

    // client sync
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderGetter.Provider registries) { return saveWithoutMetadata(registries); }
    public void increment() { clicks++; setChanged(); level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }
}
```
- Saving uses `ValueOutput`/`ValueInput` (`net.minecraft.world.level.storage`, since 1.21.6), not raw NBT: `putInt/putLong/putFloat/putDouble/putBoolean/putString/putIntArray`, `store(name, Codec<T>, value)`, `storeNullable`, `store(MapCodec, value)`, `child(name)`, `childrenList(name)`, `list(name, Codec)`, `discard(name)`; reading `getIntOr(name, def)`, `getInt(name)` -> Optional, `getStringOr`, `read(name, Codec)` -> Optional, `child`/`childOrEmpty`, `childrenListOrEmpty`, `listOrEmpty(name, Codec)`, `lookup()` (`HolderGetter.Provider` in 26.4). Items: `out.store("Item", ItemStack.CODEC, stack)`; inventories: `ContainerHelper.saveAllItems(ValueOutput, NonNullList<ItemStack>[, boolean alsoWhenEmpty])` / `ContainerHelper.loadAllItems(ValueInput, NonNullList<ItemStack>)` (src: common world/ContainerHelper.java).
- `setChanged()` marks the chunk dirty but does NOT sync; call `level.sendBlockUpdated(...)` to push `getUpdatePacket()` to watchers. `getUpdateTag` is also used for initial chunk data.
- Item <-> block entity data: override `applyImplicitComponents(DataComponentGetter)`, `collectImplicitComponents(DataComponentMap.Builder)`, `removeComponentsFromTag(ValueOutput)`; stacks carry `BLOCK_ENTITY_DATA` (`TypedEntityData<BlockEntityType<?>>`).
- Removal hook: `BlockEntity#preRemoveSideEffects(BlockPos, BlockState)` (drop contents here; replaces doing it in `onRemove`). `setRemoved()`.
- Inventory: implement `Container`/`WorldlyContainer` (docsref/container/ImplementedContainer.java) or use Fabric Transfer API (`ContainerStorage`, `ItemStorage.SIDED`). Menus: menu doc.
- Renderer: `BlockEntityRenderers.register((WritableRegistry<...>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, type, Renderer::new)` (client, 26.4 form; render-state based, client doc).
- Fabric block-entity data attachments (fabric-data-attachment-api-v1) let you add data to vanilla BEs without mixins.
