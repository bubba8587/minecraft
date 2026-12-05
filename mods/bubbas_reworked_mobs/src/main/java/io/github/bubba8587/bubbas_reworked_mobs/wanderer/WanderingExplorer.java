// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.wanderer;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Util;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

/** Wandering Explorer (green & gold): buys maps & cleared-camp banners, sells vanilla explorer maps & scouting gear. */
public class WanderingExplorer extends WandererNpc {
	private static final ResourceKey<LootTable> RELIC_SHRED_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
			Identifier.fromNamespaceAndPath("bubbas_totems_artifacts", "gameplay/trader_relic_shred"));

	private record ExplorerMap(int emeralds, TagKey<Structure> tag, Holder<MapDecorationType> icon, String name) {
	}

	private static final List<ExplorerMap> EXPLORER_MAPS = List.of(
			new ExplorerMap(14, StructureTags.ON_OCEAN_MONUMENT_MAPS, MapDecorationTypes.OCEAN_MONUMENT, "filled_map.monument"),
			new ExplorerMap(16, StructureTags.ON_WOODLAND_MANSION_MAPS, MapDecorationTypes.WOODLAND_MANSION, "filled_map.mansion"),
			new ExplorerMap(14, StructureTags.ON_BURIED_TRIAL_CHAMBERS_MAPS, MapDecorationTypes.TRIAL_CHAMBERS, "filled_map.trial_chambers"),
			new ExplorerMap(12, StructureTags.ON_TREASURE_MAPS, MapDecorationTypes.RED_X, "filled_map.buried_treasure"));

	public WanderingExplorer(EntityType<? extends WanderingTrader> type, Level level) {
		super(type, level);
	}

	@Override
	protected void populateTrades(ServerLevel level, MerchantOffers offers, RandomSource random) {
		// 2 buying offers (maps & banners — sink for cleared Monster Camp / Outpost banners)
		List<MerchantOffer> buys = new ArrayList<>();
		buys.add(buyForEmeralds(Items.MAP, 4, 1, 6));
		buys.add(buyForEmeralds(Items.FILLED_MAP, 1, 3, 4));
		buys.add(buyForEmeralds(Items.BANNER.white(), 1, 1, 6));
		buys.add(buyForEmeralds(Items.BANNER.black(), 1, 1, 6));
		buys.add(buyForEmeralds(Items.BANNER.red(), 1, 1, 6));
		buys.add(buyForEmeralds(Items.BANNER.blue(), 1, 1, 6));
		buys.add(buyForEmeralds(Items.COMPASS, 1, 1, 4));
		addRandomSubset(offers, buys, 2, random);

		// 1 vanilla Explorer Map: the first kind, in a random order, with a structure in reach
		List<ExplorerMap> kinds = new ArrayList<>(EXPLORER_MAPS);
		Util.shuffle(kinds, random);
		for (ExplorerMap kind : kinds) {
			MerchantOffer map = sellVanillaExplorerMap(level, this.blockPosition(), kind.emeralds(), kind.tag(), kind.icon(), kind.name());
			if (map != null) {
				offers.add(map);
				break;
			}
		}

		// 3 scouting & navigation sales (distinct from Cartographer Villager)
		List<MerchantOffer> sells = new ArrayList<>();
		sells.add(sellForEmeralds(5, Items.SPYGLASS, 1, 3));
		sells.add(sellForEmeralds(4, Items.COMPASS, 1, 4));
		sells.add(sellForEmeralds(5, Items.CLOCK, 1, 4));
		sells.add(sellForEmeralds(6, Items.BUNDLE, 1, 3));
		sells.add(sellForEmeralds(6, Items.LEAD, 1, 4));
		sells.add(sellForEmeralds(20, Items.NAME_TAG, 1, 2));
		sells.add(sellForEmeralds(24, Items.RECOVERY_COMPASS, 1, 1));
		ItemStack shred = relicShred(level);
		if (!shred.isEmpty()) {
			sells.add(sellStackForEmeralds(9, shred, 2));
		}
		addRandomSubset(offers, sells, 3, random);
	}

	/** A Relic Map Shred rolled by Totems & Artifacts' own loot table; empty without that mod. */
	static ItemStack relicShred(ServerLevel level) {
		LootTable table = level.getServer().reloadableRegistries().getLootTable(RELIC_SHRED_LOOT);
		List<ItemStack> rolled = table.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY));
		return rolled.isEmpty() ? ItemStack.EMPTY : rolled.getFirst();
	}
}
