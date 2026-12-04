// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.golem.tether;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems;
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

/** Tether Golem registration and Lodestone build pattern. */
public final class TetherGolems {
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWorldTweaks.id("tether_golem"));
	public static final EntityType<TetherGolem> TETHER_GOLEM = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
			EntityType.Builder.<TetherGolem>of(TetherGolem::new, MobCategory.MISC).sized(0.55F, 0.55F).eyeHeight(0.28F)
					.clientTrackingRange(10).build(KEY));

	private static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id("tether_golem_spawn_egg"));
	public static final Item TETHER_GOLEM_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawnEgg(TETHER_GOLEM).setId(EGG_KEY)));

	private static @Nullable BlockPattern base;
	private static @Nullable BlockPattern full;

	private TetherGolems() {
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(TETHER_GOLEM, TetherGolem.createAttributes());
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(output -> output.insertAfter(StokerGolems.STOKER_GOLEM_SPAWN_EGG, TETHER_GOLEM_SPAWN_EGG));
	}

	public static BlockPattern basePattern() {
		if (base == null) {
			base = BlockPatternBuilder.start().aisle(" ", "#")
					.where('#', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.LODESTONE))).build();
		}
		return base;
	}

	public static BlockPattern fullPattern() {
		if (full == null) {
			full = BlockPatternBuilder.start().aisle("^", "#")
					.where('^', BlockInWorld.hasState(state -> state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN)))
					.where('#', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.LODESTONE))).build();
		}
		return full;
	}

	/** Whether a pumpkin placed at this spot would summon a Tether Golem. */
	public static boolean canBuild(LevelReader level, BlockPos topPos) {
		return basePattern().find(level, topPos) != null;
	}
}
