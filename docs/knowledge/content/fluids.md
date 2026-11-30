<!-- dte:A2,A1 -->

# Fluids

Part of [Game content in code](README.md): scope, sources and the other parts are there.

```java
// docsref/fluid/ (26.2, signatures match 26.3 FlowingFluid/Fluid abstract methods)
public abstract class AcidFluid extends FlowingFluid {
    @Override public Fluid getFlowing() { return ModFluids.ACID_FLOWING; }
    @Override public Fluid getSource() { return ModFluids.ACID_STILL; }
    @Override public Item getBucket() { return ModItems.ACID_BUCKET; }
    @Override protected boolean canConvertToSource(ServerLevel level) { return false; }
    @Override protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) { Block.dropResources(state, level, pos, state.hasBlockEntity() ? level.getBlockEntity(pos) : null); }
    @Override protected int getSlopeFindDistance(LevelReader level) { return 4; }
    @Override public int getDropOff(LevelReader level) { return 1; }
    @Override public int getTickDelay(LevelReader level) { return 5; }
    @Override protected float getExplosionResistance() { return 100f; }
    @Override protected boolean canBeReplacedWith(FluidState s, BlockGetter level, BlockPos pos, Fluid other, Direction dir) { return false; }
    @Override protected BlockState createLegacyBlock(FluidState s) { return ModBlocks.ACID.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(s)); }
    @Override public boolean isSame(Fluid f) { return f == getSource() || f == getFlowing(); }
    public static class Flowing extends AcidFluid { /* createFluidStateDefinition adds LEVEL; getAmount = state.getValue(LEVEL); isSource false */ }
    public static class Source extends AcidFluid { /* getAmount 8; isSource true */ }
}
ACID_STILL = Registry.register(BuiltInRegistries.FLUID, ModFluidIds.ACID_STILL, new AcidFluid.Source());
ACID = register(ModBlockIds.ACID, p -> new LiquidBlock(ModFluids.ACID_STILL, p), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER));  // no block item
```
- Fluid tags drive behaviour: add to `#minecraft:water`-like tags only if you want water physics. Fabric fluid behaviour API (26.2, non-experimental in 26.3): `EntityFluidInteractionRegistry.register(TagKey<Fluid>, FluidBehavior.simple()...build())` (swimming, boats, drowning, `onFluidEntered/Exited`). Flow interception: `FluidFlowEvents.ALLOW` (`boolean allowFlow(FluidState, LevelAccessor, BlockPos)`; the 26.3 blog calls it `FluidFlowCallback.EVENT`, the actual class is `net.fabricmc.fabric.api.block.v1.FluidFlowEvents`).
- Rendering: `FluidRenderingRegistry.register(...)` with a `FluidModel.Unbaked` (26.1, client doc). Fog: docsref/fog.
