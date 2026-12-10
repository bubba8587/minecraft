<!-- dte:A2,A1 -->

# Block content registries (fapi fabric-content-registries-v0, 26.3 contents)

Part of [Game content in code](README.md): scope, sources and the other parts are there.

Remaining APIs: `FlammableBlockRegistry`, `OxidizableBlocksRegistry`, `LandPathTypeRegistry`, `VibrationFrequencyRegistry`, `VillagerInteractionRegistries`, `fluid.EntityFluidInteractionRegistry`/`FluidBehavior`. Everything else moved.
```java
FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.RUBY_PLANKS, 5, 20);   // (igniteOdds, burnOdds); vanilla planks 5/20, logs 5/5, leaves 30/60
FlammableBlockRegistry.getDefaultInstance().add(ModTags.MY_LOGS, 5, 5);            // tag overload; getInstance(fireBlock) for other fire blocks
OxidizableBlocksRegistry.registerNextStage(COPPER_THING, EXPOSED_COPPER_THING);
OxidizableBlocksRegistry.registerWaxable(COPPER_THING, WAXED_COPPER_THING);
OxidizableBlocksRegistry.registerWeatheringCopperBlocks(WeatheringCopperCollection<Block>);   // 26.2 collections
LandPathTypeRegistry.register(block, PathType.DAMAGING, PathType.DAMAGING_NEIGHBOR);          // AI pathing
```
Oxidizing blocks must also behave as `WeatheringCopper` (random tick) for oxidation to happen; the registry only provides the mapping.

## Block transformers: stripping, tilling, flattening, scraping (26.3)

`DataComponents.BLOCK_TRANSFORMER` (`Holder<BlockTransformer>`) on the held item; `Item#useOn` default calls `transformer.transformBlock(ctx)`. Vanilla transformers `minecraft:axe`, `minecraft:hoe`, `minecraft:shovel` (`BlockTransformers.AXE/HOE/SHOVEL`) in `data/minecraft/block_transformer/*.json`.
```java
// Add to vanilla transformers from code (fapi fabric-item-api-v1 BlockTransformerHelper; testmod CustomBlockTransformsTest)
BlockTransformerHelper.registerStripping(ModBlocks.RUBY_LOG, ModBlocks.STRIPPED_RUBY_LOG);        // wraps target in CopyPropertiesProvider (keeps axis)
BlockTransformerHelper.registerTilling(ModBlocks.RICH_DIRT, Blocks.FARMLAND);
BlockTransformerHelper.registerFlattening(new Block[]{A, B}, Blocks.DIRT_PATH);
// overloads: (Block|Block[]|TagKey<Block>|BlockPredicate from, Block|BlockState|BlockStateProvider to)
BlockTransformerHelper.registerHoe(BlockTransformer.BlockTransformData.builder(
        BlockPredicate.allOf(BlockPredicate.solid(), BlockPredicate.matchesBlocks(Direction.DOWN, Blocks.BEDROCK)), Blocks.PACKED_ICE).build());
// registerAxe/registerHoe/registerShovel(BlockTransformData | BlockTransformer)

// Modify any transformer (e.g. another mod's):
BlockTransformerEvents.MODIFY.register((key, transforms, source, registries) -> {
    if (source.isBuiltIn() && key == SomeMod.CHISEL) transforms.add(BlockTransformer.BlockTransformData.builder(
        BlockPredicate.matchesBlocks(Blocks.NETHER_BRICKS), Blocks.CRACKED_NETHER_BRICKS).sound(SoundEvents.NETHER_BRICKS.hitSound().orElseThrow()).build());
});
```
- Your own new transformer: JSON in `data/<ns>/block_transformer/<id>.json` (a list of transform data), then give items `.delayedComponent(DataComponents.BLOCK_TRANSFORMER, ctx -> ctx.getOrThrow(MY_TRANSFORMER_KEY))` or via `DefaultItemComponentEvents` (fapi testmod gives all `#minecraft:pickaxes` a custom transformer). `BlockTransformData` JSON fields: `block_state_provider` (required; usually `minecraft:rule_based` with `rules: [{if_true: <block predicate>, then: <state provider>}]`), `sound`, `particle`, `disallowed_faces`, `loot`, `drop_strategy`, `update_from_neighbors` (default true), `transform_type`, `consume_on_use` (default true), `item_damage_per_use` (default 0) (src: common core/component/BlockTransformer.java:123-155). Vanilla axe rules use `{"type":"minecraft:copy_properties","source":{...}}` to keep the `axis`.
- The `registerStripping/Tilling/Flattening` helpers wrap the target provider in `CopyPropertiesProvider` and are kept equivalent to vanilla's transform data for that tool (e.g. stripping sets `SoundEvents.AXE_STRIP`) (src: fapi fabric-item-api-v1 impl/item/BlockTransformerHelperImpl.java); `registerAxe/Hoe/Shovel(BlockTransformData)` add your data as-is (no sound unless you set one).
- Removed: `StrippableBlockRegistry`, `TillableBlockRegistry`, `FlattenableBlockRegistry`, vanilla `AxeItem.STRIPPABLES`, `ShovelItem.FLATTENABLES`, `HoeItem.TILLABLES`.
