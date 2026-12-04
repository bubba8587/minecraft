// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.wanderer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

/** Base class for specialized Wandering NPCs sharing the Wandering Trader spawn pool and Trader Posts. */
public abstract class WandererNpc extends WanderingTrader {
	protected WandererNpc(EntityType<? extends WanderingTrader> type, Level level) {
		super(type, level);
	}

	@Override
	protected final void updateTrades(ServerLevel level) {
		MerchantOffers offers = this.getOffers();
		offers.clear();
		populateTrades(level, offers, this.random);
	}

	protected abstract void populateTrades(ServerLevel level, MerchantOffers offers, RandomSource random);

	protected static void addRandomSubset(MerchantOffers offers, List<MerchantOffer> pool, int count, RandomSource random) {
		List<MerchantOffer> copy = new ArrayList<>(pool);
		Collections.shuffle(copy, new java.util.Random(random.nextLong()));
		for (int i = 0; i < Math.min(count, copy.size()); i++) {
			MerchantOffer offer = copy.get(i);
			if (offer != null) {
				offers.add(offer);
			}
		}
	}

	protected static MerchantOffer buyForEmeralds(Item wanted, int wantedCount, int emeralds, int maxUses) {
		return new MerchantOffer(new ItemCost(wanted, wantedCount), new ItemStack(Items.EMERALD, emeralds), maxUses, 2, 0.05F);
	}

	protected static MerchantOffer sellForEmeralds(int emeralds, Item result, int resultCount, int maxUses) {
		return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(result, resultCount), maxUses, 2, 0.05F);
	}

	protected static MerchantOffer sellStackForEmeralds(int emeralds, ItemStack result, int maxUses) {
		return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), result, maxUses, 2, 0.05F);
	}

	protected static MerchantOffer sellPotion(int emeralds, Item bottleType, Holder<Potion> potion, int maxUses) {
		return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), PotionContents.createItemStack(bottleType, potion), maxUses, 3, 0.05F);
	}

	/** Builds a vanilla Explorer Map offer for an existing vanilla structure tag (no custom map items). */
	protected static @Nullable MerchantOffer sellVanillaExplorerMap(ServerLevel level, BlockPos origin, int emeralds,
			TagKey<Structure> tag, Holder<MapDecorationType> icon, String translationKey) {
		BlockPos target = level.findNearestMapStructure(tag, origin, 100, true);
		if (target == null) {
			return null;
		}
		ItemStack map = MapItem.create(level, target.getX(), target.getZ(), (byte) 2, true, true);
		MapItem.renderBiomePreviewMap(level, map);
		MapItemSavedData.addTargetDecoration(map, target, "+", icon);
		map.set(net.minecraft.core.component.DataComponents.ITEM_NAME, Component.translatable(translationKey));
		return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.of(new ItemCost(Items.COMPASS, 1)), map, 2, 5, 0.05F);
	}
}
