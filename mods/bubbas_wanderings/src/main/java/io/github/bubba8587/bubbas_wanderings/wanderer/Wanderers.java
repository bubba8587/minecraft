// dte:B15
package io.github.bubba8587.bubbas_wanderings.wanderer;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.compat.ReworkedMobsTraderPosts;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

/**
 * Shared Wandering NPC registry and weighted spawn pool: Wandering Explorer, Apothecary, and Drover
 * dilute the vanilla Wandering Trader in open-world spawns and, with Reworked Mobs installed, at its Trader Posts.
 */
public final class Wanderers {
	private static final ResourceKey<EntityType<?>> EXPLORER_KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWanderings.id("wandering_explorer"));
	public static final EntityType<WanderingExplorer> WANDERING_EXPLORER = Registry.register(BuiltInRegistries.ENTITY_TYPE, EXPLORER_KEY,
			EntityType.Builder.of(WanderingExplorer::new, MobCategory.CREATURE)
					.sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(10).build(EXPLORER_KEY));

	private static final ResourceKey<EntityType<?>> APOTHECARY_KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWanderings.id("wandering_apothecary"));
	public static final EntityType<WanderingApothecary> WANDERING_APOTHECARY = Registry.register(BuiltInRegistries.ENTITY_TYPE, APOTHECARY_KEY,
			EntityType.Builder.of(WanderingApothecary::new, MobCategory.CREATURE)
					.sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(10).build(APOTHECARY_KEY));

	private static final ResourceKey<EntityType<?>> DROVER_KEY = ResourceKey.create(Registries.ENTITY_TYPE, BubbasWanderings.id("wandering_drover"));
	public static final EntityType<WanderingDrover> WANDERING_DROVER = Registry.register(BuiltInRegistries.ENTITY_TYPE, DROVER_KEY,
			EntityType.Builder.of(WanderingDrover::new, MobCategory.CREATURE)
					.sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(10).build(DROVER_KEY));

	private static final ResourceKey<Item> EXPLORER_EGG_KEY = ResourceKey.create(Registries.ITEM, BubbasWanderings.id("wandering_explorer_spawn_egg"));
	public static final Item WANDERING_EXPLORER_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EXPLORER_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(WANDERING_EXPLORER).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG).setId(EXPLORER_EGG_KEY)));

	private static final ResourceKey<Item> APOTHECARY_EGG_KEY = ResourceKey.create(Registries.ITEM, BubbasWanderings.id("wandering_apothecary_spawn_egg"));
	public static final Item WANDERING_APOTHECARY_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, APOTHECARY_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(WANDERING_APOTHECARY).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG).setId(APOTHECARY_EGG_KEY)));

	private static final ResourceKey<Item> DROVER_EGG_KEY = ResourceKey.create(Registries.ITEM, BubbasWanderings.id("wandering_drover_spawn_egg"));
	public static final Item WANDERING_DROVER_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, DROVER_EGG_KEY,
			new SpawnEggItem(new Item.Properties().spawns(WANDERING_DROVER).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG).setId(DROVER_EGG_KEY)));

	private Wanderers() {
	}

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(WANDERING_EXPLORER, Mob.createMobAttributes());
		FabricDefaultAttributeRegistry.register(WANDERING_APOTHECARY, Mob.createMobAttributes());
		FabricDefaultAttributeRegistry.register(WANDERING_DROVER, Mob.createMobAttributes());
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> {
			output.insertAfter(Items.WANDERING_TRADER_SPAWN_EGG, WANDERING_EXPLORER_SPAWN_EGG);
			output.insertAfter(WANDERING_EXPLORER_SPAWN_EGG, WANDERING_APOTHECARY_SPAWN_EGG);
			output.insertAfter(WANDERING_APOTHECARY_SPAWN_EGG, WANDERING_DROVER_SPAWN_EGG);
		});
		ReworkedMobsTraderPosts.register();
	}

	/** Weighted draw from the shared pool (WanderingsTuning: 40% vanilla Trader, 20% Explorer, 20% Apothecary, 20% Drover). */
	public static EntityType<? extends WanderingTrader> pickType(RandomSource random) {
		int roll = random.nextInt(WanderingsTuning.POOL_TRADER_WEIGHT + WanderingsTuning.POOL_EXPLORER_WEIGHT
				+ WanderingsTuning.POOL_APOTHECARY_WEIGHT + WanderingsTuning.POOL_DROVER_WEIGHT);
		if ((roll -= WanderingsTuning.POOL_TRADER_WEIGHT) < 0) {
			return EntityTypes.WANDERING_TRADER;
		}
		if ((roll -= WanderingsTuning.POOL_EXPLORER_WEIGHT) < 0) {
			return WANDERING_EXPLORER;
		}
		if ((roll -= WanderingsTuning.POOL_APOTHECARY_WEIGHT) < 0) {
			return WANDERING_APOTHECARY;
		}
		return WANDERING_DROVER;
	}
}
