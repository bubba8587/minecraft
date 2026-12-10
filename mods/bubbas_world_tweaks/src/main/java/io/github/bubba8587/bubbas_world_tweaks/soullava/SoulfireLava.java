// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.mixin.CauldronDispatcherAccessor;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

/** Soulfire Lava registrations: fluid, block, cauldron, bucket, and Soul Sand Valley pools. */
public final class SoulfireLava {
	private static final ResourceKey<Item> BUCKET_KEY = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id("soulfire_lava_bucket"));
	public static final ResourceKey<Fluid> KEY = ResourceKey.create(Registries.FLUID, BubbasWorldTweaks.id("soulfire_lava"));
	public static final FlowingFluid STILL = Registry.register(BuiltInRegistries.FLUID, KEY,
			new SoulfireLavaFluid(Fluid.Properties.of()
					.bucketItem(BUCKET_KEY)
					.soundEvent(SoundEvents.BUCKET_FILL_LAVA)
					.dripParticle(ParticleTypes.SOUL_FIRE_FLAME)
					.explosionResistance(100.0F)
					.randomTicking()
					.drag(0.5F)
					.fogType(FogType.LAVA)
					.fallDistanceMultiplier(0.5F)
					.dripstoneTransferProbability(WorldTweaksTuning.SOUL_LAVA_DRIP_CHANCE)));

	public static final CauldronInteraction.Dispatcher CAULDRON_INTERACTIONS = new CauldronInteraction.Dispatcher();

	private static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, BubbasWorldTweaks.id("soulfire_lava"));
	public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY,
			new SoulfireLavaBlock(STILL, BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA)
					.mapColor(MapColor.COLOR_CYAN)
					.lightLevel(state -> 10)
					.emissiveRendering(state -> true)
					.setId(BLOCK_KEY)));

	private static final ResourceKey<Block> CAULDRON_KEY = ResourceKey.create(Registries.BLOCK, BubbasWorldTweaks.id("soulfire_lava_cauldron"));
	public static final Block CAULDRON = Registry.register(BuiltInRegistries.BLOCK, CAULDRON_KEY,
			new SoulfireLavaCauldronBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON)
					.lightLevel(state -> 10)
					.setId(CAULDRON_KEY)));

	private static final ResourceKey<ContextIntProvider> FUEL_PROVIDER = ResourceKey.create(Registries.CONTEXT_INT_PROVIDER,
			BubbasWorldTweaks.id("cooking/time_soulfire_lava_bucket"));
	public static final Item BUCKET = Registry.register(BuiltInRegistries.ITEM, BUCKET_KEY,
			new SoulfireLavaBucketItem(STILL, new Item.Properties()
					.craftRemainder(Items.BUCKET)
					.stacksTo(1)
					.cookingFuel(FUEL_PROVIDER)
					.dispensed(DispenseBehaviorIds.FILLED_BUCKET)
					.setId(BUCKET_KEY)));

	public static final ResourceKey<PlacedFeature> POOL_PLACED = ResourceKey.create(Registries.PLACED_FEATURE,
			BubbasWorldTweaks.id("soulfire_lava_pool"));

	private SoulfireLava() {
	}

	public static boolean isSoulfireLava(FluidState state) {
		return isSoulfireLava(state.getType());
	}

	public static boolean isSoulfireLava(Fluid fluid) {
		return fluid == STILL;
	}

	/** Lava that isn't Soulfire Lava (Soulfire Lava is in #minecraft:lava, so vanilla treats it as lava). */
	/** Inside Soulfire Lava (fluid or cauldron): Soulfire plus lava, nothing with Soulguard; blazes convert. */
	public static void entityInside(Level level, Entity entity, InsideBlockEffectApplier applier) {
		if (level instanceof ServerLevel server) {
			SoulfireHook.tryTransformBlaze(server, entity);
		}
		if (entity instanceof LivingEntity living && SoulfireHook.hasSoulguard(living)) {
			return;
		}
		applier.apply(InsideBlockEffectType.LAVA_IGNITE);
		applier.runAfter(InsideBlockEffectType.LAVA_IGNITE, SoulfireHook::lavaHurt);
		if (level instanceof ServerLevel server) {
			SoulfireHook.igniteSoulfire(server, entity, 300);
		}
	}

	public static boolean isRegularLava(FluidState state) {
		return state.is(FluidTags.LAVA) && !isSoulfireLava(state);
	}

	public static boolean isRegularLava(Fluid fluid) {
		return fluid.builtInRegistryHolder().is(FluidTags.LAVA) && !isSoulfireLava(fluid);
	}

	/** True when Soul Sand sits under this Soulfire Lava surface, at most SOUL_BUBBLE_DEPTH blocks down through Soulfire Lava. */
	public static boolean soulSandUnder(Level level, BlockPos surface) {
		BlockPos.MutableBlockPos p = surface.mutable();
		for (int i = 0; i <= WorldTweaksTuning.SOUL_BUBBLE_DEPTH; i++) {
			p.move(0, -1, 0);
			if (level.getBlockState(p).is(Blocks.SOUL_SAND)) {
				return true;
			}
			if (!isSoulfireLava(level.getFluidState(p))) {
				return false;
			}
		}
		return false;
	}

	public static void initialize() {
		// Pick block and asItem: a cauldron, as vanilla aliases its filled cauldrons in Items
		Item.BY_BLOCK.put(CAULDRON, Items.CAULDRON);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, BubbasWorldTweaks.id("soulfire_lava_pool"), SoulfireLavaPoolFeature.CODEC);
		registerCauldronInteractions();
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.SOUL_SAND_VALLEY),
				GenerationStep.Decoration.LAKES, POOL_PLACED);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(entries -> entries.insertAfter(Items.LAVA_BUCKET, BUCKET));
	}

	private static void registerCauldronInteractions() {
		CauldronInteraction fillSoulLava = (state, level, pos, player, hand, stack) -> CauldronInteractions.emptyBucket(
				level, pos, player, hand, stack, CAULDRON.defaultBlockState(), SoundEvents.BUCKET_EMPTY_LAVA);
		((CauldronDispatcherAccessor) (Object) CauldronInteractions.EMPTY).bubbas_world_tweaks$put(BUCKET, fillSoulLava);
		((CauldronDispatcherAccessor) (Object) CauldronInteractions.LAVA).bubbas_world_tweaks$put(BUCKET, fillSoulLava);
		((CauldronDispatcherAccessor) (Object) CauldronInteractions.WATER).bubbas_world_tweaks$put(BUCKET, fillSoulLava);
		((CauldronDispatcherAccessor) (Object) CauldronInteractions.POWDER_SNOW).bubbas_world_tweaks$put(BUCKET, fillSoulLava);

		CauldronInteractions.addDefaultInteractions(CAULDRON_INTERACTIONS);
		((CauldronDispatcherAccessor) (Object) CAULDRON_INTERACTIONS).bubbas_world_tweaks$put(BUCKET, fillSoulLava);
		((CauldronDispatcherAccessor) (Object) CAULDRON_INTERACTIONS).bubbas_world_tweaks$put(Items.BUCKET,
				(state, level, pos, player, hand, stack) -> CauldronInteractions.fillBucket(
						state, level, pos, player, hand, stack, new ItemStack(BUCKET), s -> true, SoundEvents.BUCKET_FILL_LAVA));
	}
}
