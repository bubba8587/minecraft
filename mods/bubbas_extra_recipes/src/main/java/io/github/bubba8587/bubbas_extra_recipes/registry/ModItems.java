// dte:C3
package io.github.bubba8587.bubbas_extra_recipes.registry;

import io.github.bubba8587.bubbas_extra_recipes.ExtraRecipesTuning;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;
import io.github.bubba8587.bubbas_extra_recipes.BubbasExtraRecipes;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

public final class ModItems {
	/** assets/bubbas_extra_recipes/equipment/glider.json: the wings drawn on the player. */
	public static final ResourceKey<EquipmentAsset> GLIDER_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, BubbasExtraRecipes.id("glider"));

	/** The Glider. */
	public static final Item GLIDER = register("glider", new Item.Properties()
			.durability(ExtraRecipesTuning.GLIDER_DURABILITY)
			.repairable(Items.PHANTOM_MEMBRANE)
			.rarity(Rarity.UNCOMMON)
			.component(DataComponents.GLIDER, Unit.INSTANCE)
			.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
					.setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
					.setAsset(GLIDER_ASSET)
					.setDamageOnHurt(false)
					.build()));

	/** Quartz Shard: blasted from andesite, diorite or granite; 4 make one nether quartz. */
	public static final Item QUARTZ_SHARD = register("quartz_shard", new Item.Properties());

	private ModItems() {
	}

	private static Item register(String path, Item.Properties props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BubbasExtraRecipes.id(path));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(props.setId(key)));
	}

	/** World Tweaks' lava and Soulfire Lava fishing junk, when that mod is present. */
	private static final java.util.Set<Identifier> LAVA_JUNK = java.util.Set.of(
			Identifier.fromNamespaceAndPath("bubbas_world_tweaks", "gameplay/fishing/lava/junk"),
			Identifier.fromNamespaceAndPath("bubbas_world_tweaks", "gameplay/fishing/soulfire_lava/junk"));

	public static void initialize() {
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (source != LootTableSource.REPLACED && LAVA_JUNK.contains(key.identifier())) {
				builder.modifyPools(pool -> pool.add(LootItem.lootTableItem(QUARTZ_SHARD).setWeight(10).apply(SetItemCountFunction.setCount(
						Holder.direct(new UniformGenerator(Holder.direct(new ConstantValue(1)), Holder.direct(new ConstantValue(3))))))));
			}
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> output.insertAfter(Items.ELYTRA, GLIDER));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
				.register(output -> output.insertAfter(Items.QUARTZ, QUARTZ_SHARD));
	}
}
