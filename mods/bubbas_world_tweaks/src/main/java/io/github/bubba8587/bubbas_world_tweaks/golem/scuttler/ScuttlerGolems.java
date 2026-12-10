// dte:C8,B15
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import net.minecraft.world.level.block.state.predicate.BlockStatePredicate;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

/** Scuttler Golem registration, build pattern and event hooks. */
public final class ScuttlerGolems {
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWorldTweaks.id("scuttler_golem"));
	public static final EntityType<ScuttlerGolem> SCUTTLER_GOLEM = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
			EntityType.Builder.<ScuttlerGolem>of(ScuttlerGolem::new, MobCategory.MISC).sized(0.98F, 1.0F).eyeHeight(0.75F)
					.clientTrackingRange(10).build(KEY));

	private static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id("scuttler_golem_spawn_egg"));
	public static final Item SCUTTLER_GOLEM_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(SCUTTLER_GOLEM).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG).setId(EGG_KEY)));

	/** Pumpkin spot in front of two sculk blocks in a line, and the full build with a carved pumpkin or jack o'lantern. */
	private static @Nullable BlockPattern base;
	private static @Nullable BlockPattern full;

	private ScuttlerGolems() {
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(SCUTTLER_GOLEM, ScuttlerGolem.createAttributes());
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(output -> output.insertAfter(Items.COPPER_GOLEM_SPAWN_EGG, SCUTTLER_GOLEM_SPAWN_EGG));
		ServerTickEvents.END_LEVEL_TICK.register(ScuttlerTransit::tick);
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> ScuttlerTransit.chunkLoaded(level, chunk.getPos().pack()));
		UseBlockCallback.EVENT.register(ScuttlerStations::onUseBlock);
	}

	public static BlockPattern basePattern() {
		if (base == null) {
			base = BlockPatternBuilder.start().aisle(" ##")
					.where('#', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.SCULK))).build();
		}
		return base;
	}

	public static BlockPattern fullPattern() {
		if (full == null) {
			full = BlockPatternBuilder.start().aisle("^##")
					.where('^', BlockInWorld.hasState(state -> state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN)))
					.where('#', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.SCULK))).build();
		}
		return full;
	}

	/** The pattern lying flat on the ground in any horizontal direction, starting at the pumpkin spot. */
	public static BlockPattern.@Nullable BlockPatternMatch findFlat(BlockPattern pattern, LevelReader level, BlockPos pumpkinPos) {
		for (Direction forwards : Direction.Plane.HORIZONTAL) {
			BlockPattern.BlockPatternMatch match = pattern.matches(level, pumpkinPos, forwards, Direction.UP);
			if (match != null) {
				return match;
			}
		}
		return null;
	}

	/** Whether a pumpkin placed at this spot would complete a scuttler golem. */
	public static boolean canBuild(LevelReader level, BlockPos topPos) {
		return findFlat(basePattern(), level, topPos) != null;
	}
}
