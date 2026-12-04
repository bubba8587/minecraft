// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.wanderer;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;

/** Wandering Explorer (green & gold): buys maps & cleared-camp banners, sells vanilla explorer maps & scouting gear. */
public class WanderingExplorer extends WandererNpc {
	public WanderingExplorer(EntityType<? extends WanderingTrader> type, Level level) {
		super(type, level);
	}

	@Override
	protected void populateTrades(ServerLevel level, MerchantOffers offers, RandomSource random) {
		// 2 buying offers (maps & banners — sink for cleared Monster Camp / Outpost banners)
		List<MerchantOffer> buys = new ArrayList<>();
		buys.add(buyForEmeralds(Items.MAP, 4, 2, 6));
		buys.add(buyForEmeralds(Items.FILLED_MAP, 1, 3, 4));
		buys.add(buyForEmeralds(Items.BANNER.white(), 1, 2, 6));
		buys.add(buyForEmeralds(Items.BANNER.black(), 1, 3, 6));
		buys.add(buyForEmeralds(Items.BANNER.red(), 1, 3, 6));
		buys.add(buyForEmeralds(Items.BANNER.blue(), 1, 2, 6));
		buys.add(buyForEmeralds(Items.COMPASS, 2, 3, 4));
		addRandomSubset(offers, buys, 2, random);

		// 1 vanilla Explorer Map (if a matching structure exists nearby)
		List<MerchantOffer> maps = new ArrayList<>();
		MerchantOffer monument = sellVanillaExplorerMap(level, this.blockPosition(), 14, StructureTags.ON_OCEAN_MONUMENT_MAPS,
				MapDecorationTypes.OCEAN_MONUMENT, "filled_map.monument");
		if (monument != null) {
			maps.add(monument);
		}
		MerchantOffer mansion = sellVanillaExplorerMap(level, this.blockPosition(), 16, StructureTags.ON_WOODLAND_MANSION_MAPS,
				MapDecorationTypes.WOODLAND_MANSION, "filled_map.mansion");
		if (mansion != null) {
			maps.add(mansion);
		}
		MerchantOffer trial = sellVanillaExplorerMap(level, this.blockPosition(), 14, StructureTags.ON_BURIED_TRIAL_CHAMBERS_MAPS,
				MapDecorationTypes.TRIAL_CHAMBERS, "filled_map.trial_chambers");
		if (trial != null) {
			maps.add(trial);
		}
		MerchantOffer treasure = sellVanillaExplorerMap(level, this.blockPosition(), 12, StructureTags.ON_TREASURE_MAPS,
				MapDecorationTypes.RED_X, "filled_map.buried_treasure");
		if (treasure != null) {
			maps.add(treasure);
		}
		if (!maps.isEmpty()) {
			addRandomSubset(offers, maps, 1, random);
		}

		// 3 scouting & navigation sales (distinct from Cartographer Villager)
		List<MerchantOffer> sells = new ArrayList<>();
		sells.add(sellForEmeralds(5, Items.SPYGLASS, 1, 3));
		sells.add(sellForEmeralds(4, Items.COMPASS, 1, 4));
		sells.add(sellForEmeralds(4, Items.CLOCK, 1, 4));
		sells.add(sellForEmeralds(6, Items.BUNDLE, 1, 3));
		sells.add(sellForEmeralds(4, Items.LEAD, 2, 4));
		sells.add(sellForEmeralds(10, Items.NAME_TAG, 1, 2));
		sells.add(sellForEmeralds(24, Items.RECOVERY_COMPASS, 1, 1));
		// Soft cross-mod tie-in: sell Relic Map Shred if Totems & Artifacts is installed
		Item shred = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("bubbas_totems_artifacts", "relic_map_shred"));
		if (shred != Items.AIR) {
			sells.add(sellForEmeralds(9, shred, 1, 2));
		}
		addRandomSubset(offers, sells, 3, random);
	}
}
