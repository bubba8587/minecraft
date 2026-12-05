// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.wanderer;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/** Wandering Apothecary (plum & brass): fills in beyond the Village Cleric with rare reagents and brews. */
public class WanderingApothecary extends WandererNpc {
	public WanderingApothecary(EntityType<? extends WanderingTrader> type, Level level) {
		super(type, level);
	}

	@Override
	protected void populateTrades(ServerLevel level, MerchantOffers offers, RandomSource random) {
		// 2 reagent buying offers
		List<MerchantOffer> buys = new ArrayList<>();
		buys.add(buyForEmeralds(Items.GLOW_INK_SAC, 6, 1, 6));
		buys.add(buyForEmeralds(Items.SPIDER_EYE, 12, 1, 6));
		buys.add(buyForEmeralds(Items.FERMENTED_SPIDER_EYE, 3, 1, 5));
		buys.add(buyForEmeralds(Items.PHANTOM_MEMBRANE, 2, 1, 4));
		buys.add(buyForEmeralds(Items.SLIME_BALL, 6, 1, 6));
		buys.add(buyForEmeralds(Items.BLAZE_POWDER, 4, 1, 4));
		buys.add(buyForEmeralds(Items.GHAST_TEAR, 1, 2, 3));
		buys.add(buyForEmeralds(Items.RABBIT_FOOT, 2, 1, 3));
		addRandomSubset(offers, buys, 2, random);

		// 2 rare brewing ingredients
		List<MerchantOffer> reagents = new ArrayList<>();
		reagents.add(sellForEmeralds(10, Items.DRAGON_BREATH, 1, 2));
		reagents.add(sellForEmeralds(4, Items.GLISTERING_MELON_SLICE, 2, 4));
		reagents.add(sellForEmeralds(4, Items.MAGMA_CREAM, 2, 4));
		reagents.add(sellForEmeralds(8, Items.TURTLE_SCUTE, 1, 2));
		reagents.add(sellForEmeralds(4, Items.PUFFERFISH, 2, 4));
		reagents.add(sellForEmeralds(3, Items.HONEYCOMB, 3, 5));
		reagents.add(sellForEmeralds(7, Items.BREWING_STAND, 1, 2));
		addRandomSubset(offers, reagents, 2, random);

		// 2 ready-made splash/lingering utility brews
		List<MerchantOffer> brews = new ArrayList<>();
		brews.add(sellPotion(6, Items.SPLASH_POTION, Potions.SWIFTNESS, 3));
		brews.add(sellPotion(7, Items.SPLASH_POTION, Potions.FIRE_RESISTANCE, 3));
		brews.add(sellPotion(6, Items.SPLASH_POTION, Potions.NIGHT_VISION, 3));
		brews.add(sellPotion(6, Items.SPLASH_POTION, Potions.WATER_BREATHING, 3));
		brews.add(sellPotion(8, Items.SPLASH_POTION, Potions.SLOW_FALLING, 2));
		brews.add(sellPotion(9, Items.LINGERING_POTION, Potions.REGENERATION, 2));
		brews.add(sellPotion(8, Items.SPLASH_POTION, Potions.INVISIBILITY, 2));
		addRandomSubset(offers, brews, 2, random);
	}
}
