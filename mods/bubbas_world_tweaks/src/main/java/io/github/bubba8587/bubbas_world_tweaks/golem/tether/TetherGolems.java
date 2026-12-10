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
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

/** Tether Golem registration and Lodestone build check. */
public final class TetherGolems {
	private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWorldTweaks.id("tether_golem"));
	public static final EntityType<TetherGolem> TETHER_GOLEM = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
			EntityType.Builder.<TetherGolem>of(TetherGolem::new, MobCategory.MISC).sized(0.55F, 0.55F).eyeHeight(0.28F)
					.clientTrackingRange(10).build(KEY));

	private static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id("tether_golem_spawn_egg"));
	public static final Item TETHER_GOLEM_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(TETHER_GOLEM).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG).setId(EGG_KEY)));


	private TetherGolems() {
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(TETHER_GOLEM, TetherGolem.createAttributes());
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS)
				.register(output -> output.insertAfter(StokerGolems.STOKER_GOLEM_SPAWN_EGG, TETHER_GOLEM_SPAWN_EGG));
	}

	/** Whether a pumpkin placed at this spot would summon a Tether Golem: a Lodestone directly underneath. */
	public static boolean canBuild(LevelReader level, BlockPos topPos) {
		return level.getBlockState(topPos.below()).is(Blocks.LODESTONE);
	}

	/** Whether this spot holds a finished build: a carved pumpkin or jack o'lantern directly on a Lodestone. */
	public static boolean isBuilt(LevelReader level, BlockPos topPos) {
		BlockState head = level.getBlockState(topPos);
		return (head.is(Blocks.CARVED_PUMPKIN) || head.is(Blocks.JACK_O_LANTERN)) && canBuild(level, topPos);
	}
}
