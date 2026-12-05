// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.wanderer;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/** Wandering Drover (ochre & cream): buys pastoral goods and sells husbandry gear & regional critters. */
public class WanderingDrover extends WandererNpc {
	public WanderingDrover(EntityType<? extends WanderingTrader> type, Level level) {
		super(type, level);
	}

	@Override
	protected void populateTrades(ServerLevel level, MerchantOffers offers, RandomSource random) {
		// 2 pastoral buying offers
		List<MerchantOffer> buys = new ArrayList<>();
		buys.add(buyForEmeralds(Items.WOOL.white(), 18, 1, 6));
		buys.add(buyForEmeralds(Items.LEATHER, 6, 1, 6));
		buys.add(buyForEmeralds(Items.HONEYCOMB, 4, 1, 6));
		buys.add(buyForEmeralds(Items.HAY_BLOCK, 3, 1, 6));
		buys.add(buyForEmeralds(Items.EGG, 16, 1, 6));
		buys.add(buyForEmeralds(Items.FEATHER, 24, 1, 6));
		addRandomSubset(offers, buys, 2, random);

		// 3 husbandry & exotic regional critter sales
		List<MerchantOffer> sells = new ArrayList<>();
		sells.add(sellForEmeralds(6, Items.LEAD, 1, 4));
		sells.add(sellForEmeralds(8, Items.SADDLE, 1, 2));
		sells.add(sellForEmeralds(20, Items.NAME_TAG, 1, 2));
		sells.add(sellForEmeralds(3, Items.SHEARS, 1, 3));
		sells.add(sellForEmeralds(9, Items.AXOLOTL_BUCKET, 1, 2));
		sells.add(sellForEmeralds(6, Items.TADPOLE_BUCKET, 1, 3));
		sells.add(sellForEmeralds(7, Items.ARMADILLO_SCUTE, 2, 3));
		sells.add(sellForEmeralds(28, Items.SNIFFER_EGG, 1, 1));
		sells.add(sellForEmeralds(3, Items.SWEET_BERRIES, 6, 5));
		addRandomSubset(offers, sells, 3, random);
	}
}
