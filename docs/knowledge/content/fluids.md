<!-- dte:A2,A1 -->

# Fluids

Part of [Game content in code](README.md): scope, sources and the other parts are there.

In 26.4 a fluid is one registered `Fluid` (no flowing twin): a `FlowingFluid` carries `SOURCE` and `LEVEL` state properties, and its constants come from `Fluid.Properties`. (src: common world/level/material/Fluids.java, FlowingFluid.java, WaterFluid.java; in-tree: World Tweaks `soullava/SoulfireLava.java`)

```java
public class AcidFluid extends FlowingFluid {
    public AcidFluid(Fluid.Properties p) { super(p); }
    @Override protected boolean canConvertToSource(ServerLevel level) { return false; }
    @Override protected int getSlopeFindDistance(LevelReader level) { return 4; }
    @Override protected int getDropOff(LevelReader level) { return 1; }
    @Override public int getTickDelay(LevelReader level) { return 5; }
    @Override public double getFlowScale(Level level) { return 0.014; }   // current strength; default 0 (water 0.014)
    @Override public boolean canBeReplacedWith(FluidState s, BlockGetter level, BlockPos pos, FluidState other, Direction dir) { return false; }
    @Override public BlockState createLegacyBlock(FluidState s) { return ModBlocks.ACID.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(s)); }
}
ACID_FLUID = Registry.register(BuiltInRegistries.FLUID, ModFluidIds.ACID, new AcidFluid(Fluid.Properties.of()
        .bucketItem(ModItemIds.ACID_BUCKET)          // ResourceKey<Item>
        .soundEvent(SoundEvents.BUCKET_FILL)         // pickup sound
        .dripParticle(ParticleTypes.DRIPPING_WATER)
        .explosionResistance(100.0F)
        .drag(0.8F).fogType(FogType.WATER).fallDistanceMultiplier(0.0F)
        .dripstoneTransferProbability(0.17578125)    // drips into cauldrons under dripstone; omit for none
        .pathfindable()));
ACID = register(ModBlockIds.ACID, p -> new LiquidBlock(ModFluids.ACID_FLUID, p), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER));  // no block item
```
- Gone in 26.4: `getFlowing()`, `isSame`, `Fluids.FLOWING_*`, `PointedDripstoneBlock.canFillCauldron`, `Fluid.is(TagKey)` (use `fluid.builtInRegistryHolder().is(tag)` or `fluidState.is(tag)`). `getSource()` returns the source `FluidState`. `getBucket()`, `getPickupSound()`, `getDripParticle()`, `getExplosionResistance()` still exist but read `Fluid.Properties`: set the property, don't override.
- Fluid tags drive behaviour: add to `#minecraft:water`-like tags only if you want water physics; lava-only behaviours (`Entity.isInLava()`, striders, burning) read the exact fluid id `FluidIds.LAVA`, not the tag. Fabric fluid behaviour (fabric-block-api-v1, 26.4): `FabricFluid` hooks on the fluid (`handleEntityTravelInFluid`, `canSupportBoats`, `canEntityDrownInFluid`, `canEntitySprintInFluid`, `onEntityFluidEnter/Exit`, `travelLikeInWater/InLava`) and `Fluid.Properties` extras (`supportsBoats()`, `allowSprintingIn()`, `canDrownIn()`, `allowMovingDown()`, `itemEntityMovementMultiplier(d)`); entity side `EntityFluidExtension.isInFluid(TagKey|ResourceKey)`. Flow interception: `FluidFlowEvents.ALLOW` (`boolean allowFlow(FluidState, LevelAccessor, BlockPos)`).
- Entities: `Entity.fluidInteraction` (`EntityFluidInteraction`) replaces `wasTouchingWater` and friends; `onEnterFluid(Holder<Fluid>)` fires on entering any fluid.
- Rendering: `FluidRenderingRegistry.register(fluid, FluidModel.Unbaked)` with the one fluid (client doc). Fog: docsref/fog.
