// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.golem.stoker;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import net.minecraft.world.level.block.state.predicate.BlockStatePredicate;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

/** Stoker Golem registration and build pattern. */
public final class StokerGolems {
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWorldTweaks.id("stoker_golem"));
	public static final EntityType<StokerGolem> STOKER_GOLEM = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
			EntityType.Builder.<StokerGolem>of(StokerGolem::new, MobCategory.MISC).sized(0.8F, 1.4F).eyeHeight(1.05F)
					.fireImmune().clientTrackingRange(10).build(KEY));

	private static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id("stoker_golem_spawn_egg"));
	public static final Item STOKER_GOLEM_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(STOKER_GOLEM).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG).setId(EGG_KEY)));

	/** Pumpkin spot over one chiseled polished blackstone, and the full build with a carved pumpkin or jack o'lantern. */
	private static @Nullable BlockPattern base;
	private static @Nullable BlockPattern full;

	private StokerGolems() {
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(STOKER_GOLEM, StokerGolem.createAttributes());
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(output -> output.insertAfter(AmethystGolems.AMETHYST_GOLEM_SPAWN_EGG, STOKER_GOLEM_SPAWN_EGG));
	}

	public static BlockPattern basePattern() {
		if (base == null) {
			base = BlockPatternBuilder.start().aisle(" ", "#")
					.where('#', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.CHISELED_POLISHED_BLACKSTONE))).build();
		}
		return base;
	}

	public static BlockPattern fullPattern() {
		if (full == null) {
			full = BlockPatternBuilder.start().aisle("^", "#")
					.where('^', BlockInWorld.hasState(state -> state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN)))
					.where('#', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.CHISELED_POLISHED_BLACKSTONE))).build();
		}
		return full;
	}

	/** Whether a pumpkin placed at this spot would complete a stoker golem. */
	public static boolean canBuild(LevelReader level, BlockPos topPos) {
		return basePattern().find(level, topPos) != null;
	}
}
