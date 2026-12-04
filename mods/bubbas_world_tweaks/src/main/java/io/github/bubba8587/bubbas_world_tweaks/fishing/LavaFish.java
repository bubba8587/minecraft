// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import java.util.List;
import java.util.function.UnaryOperator;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;

/** Lava fish (specs/world-tweaks/lava-fishing.md): recoloured vanilla fish, already cooked by the lava, fireproof. */
public final class LavaFish {
	/** Every lava fish: counts as a fish caught, like vanilla's #fishes (which dolphins and nautiluses also eat). */
	public static final TagKey<Item> LAVA_FISHES = TagKey.create(Registries.ITEM, BubbasWorldTweaks.id("lava_fishes"));

	// --- lava ---
	public static final Item MAGMA_COD = fish("magma_cod", p -> p.food(Foods.COOKED_COD));
	public static final Item EMBER_SALMON = fish("ember_salmon", p -> p.food(Foods.COOKED_SALMON));
	public static final Item BLAZE_PUFFER = fish("blaze_puffer", p -> p.food(Foods.PUFFERFISH, Consumables.PUFFERFISH));
	public static final Item CINDERFIN = fish("cinderfin", p -> p.food(Foods.TROPICAL_FISH));

	// --- Soulfire Lava ---
	public static final Item BONEFISH = fish("bonefish", p -> p);
	public static final Item SOUL_SALMON = fish("soul_salmon", p -> p.food(Foods.COOKED_SALMON));
	public static final Item WISP_PUFFER = fish("wisp_puffer", p -> p.food(Foods.PUFFERFISH, Consumables.PUFFERFISH));
	public static final Item GHOSTFIN = fish("ghostfin", p -> p.food(Foods.TROPICAL_FISH));

	public static final List<Item> ALL = List.of(MAGMA_COD, EMBER_SALMON, BLAZE_PUFFER, CINDERFIN, BONEFISH, SOUL_SALMON, WISP_PUFFER, GHOSTFIN);

	private LavaFish() {
	}

	private static Item fish(String name, UnaryOperator<Item.Properties> props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(props.apply(new Item.Properties().fireResistant().setId(key))));
	}

	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
			Item after = Items.TROPICAL_FISH;
			for (Item fish : ALL) {
				entries.insertAfter(after, fish);
				after = fish;
			}
		});
	}
}
