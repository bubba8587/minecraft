// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import java.util.List;
import java.util.function.UnaryOperator;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/** Lava fish (specs/world-tweaks/lava-fishing.md): recoloured vanilla fish, already cooked by the lava, fireproof. */
public final class LavaFish {
	/** Every lava fish: counts as a fish caught, like vanilla's #fishes (which dolphins and nautiluses also eat). */
	public static final TagKey<Item> LAVA_FISHES = TagKey.create(Registries.ITEM, BubbasWorldTweaks.id("lava_fishes"));

	// --- lava ---
	public static final Item MAGMA_COD = fish("magma_cod", p -> p.food(Foods.COOKED_COD));
	public static final Item EMBER_SALMON = fish("ember_salmon", p -> p.food(Foods.COOKED_SALMON));
	public static final Item BLAZE_PUFFER = fish("blaze_puffer", p -> p.food(Foods.PUFFERFISH, puffer(false)));

	// --- Soulfire Lava ---
	public static final Item BONEFISH = fish("bonefish", p -> p.food(
			new FoodProperties.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build(),
			Consumables.defaultFood().onConsume(new BoneChokeConsumeEffect(WorldTweaksTuning.BONEFISH_EAT_DAMAGE)).build()));
	public static final Item SOUL_SALMON = fish("soul_salmon", p -> p.food(Foods.COOKED_SALMON, Consumables.defaultFood()
			.onConsume(new ExperienceConsumeEffect(WorldTweaksTuning.SOUL_SALMON_XP_MIN, WorldTweaksTuning.SOUL_SALMON_XP_MAX)).build()));
	public static final Item GHOST_PUFFER = fish("ghost_puffer", p -> p.food(Foods.PUFFERFISH, puffer(true)));

	public static final List<Item> ALL = List.of(MAGMA_COD, EMBER_SALMON, BLAZE_PUFFER, BONEFISH, SOUL_SALMON, GHOST_PUFFER);

	private LavaFish() {
	}

	/** Blaze Puffer keeps the pufferfish's Hunger and Nausea with burning; Ghost Puffer only starts Phasing. */
	private static Consumable puffer(boolean soul) {
		if (soul) {
			return Consumables.defaultFood().onConsume(new PhasingConsumeEffect(WorldTweaksTuning.GHOST_PUFFER_PHASING_TICKS)).build();
		}
		return Consumables.defaultFood()
				.onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
						new MobEffectInstance(MobEffects.HUNGER, 300, 2), new MobEffectInstance(MobEffects.NAUSEA, 300, 0))))
				.onConsume(new IgniteConsumeEffect(WorldTweaksTuning.PUFFER_BURN_SECONDS)).build();
	}

	private static Item fish(String name, UnaryOperator<Item.Properties> props) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BubbasWorldTweaks.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(props.apply(new Item.Properties().fireResistant().setId(key))));
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.CONSUME_EFFECT_TYPE, BubbasWorldTweaks.id("ignite"), IgniteConsumeEffect.TYPE);
		Registry.register(BuiltInRegistries.CONSUME_EFFECT_TYPE, BubbasWorldTweaks.id("experience"), ExperienceConsumeEffect.TYPE);
		Registry.register(BuiltInRegistries.CONSUME_EFFECT_TYPE, BubbasWorldTweaks.id("phasing"), PhasingConsumeEffect.TYPE);
		Registry.register(BuiltInRegistries.CONSUME_EFFECT_TYPE, BubbasWorldTweaks.id("bone_choke"), BoneChokeConsumeEffect.TYPE);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
			Item after = Items.PUFFERFISH;
			for (Item fish : ALL) {
				entries.insertAfter(after, fish);
				after = fish;
			}
		});
	}
}
