// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import net.fabricmc.loader.api.FabricLoader;

/** Wanderite trade tier bodies (specs/wanderings/README.md, "Wanderite trades"). */
public class TradesGameTest {
	static final List<Item> DISCS = List.of(Items.MUSIC_DISC_PIGSTEP, Items.MUSIC_DISC_OTHERSIDE, Items.MUSIC_DISC_RELIC, Items.MUSIC_DISC_5,
			Items.MUSIC_DISC_PRECIPICE, Items.MUSIC_DISC_CREATOR, Items.MUSIC_DISC_CREATOR_MUSIC_BOX);
	static final List<Item> TRIMS = List.of(Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE,
			Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE,
			Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE);
	static final List<Item> APOTHECARY = List.of(Items.POTION, Items.ENCHANTED_GOLDEN_APPLE);
	static final List<Item> DROVER = List.of(Items.AXOLOTL_BUCKET, Items.GOAT_HORN, Items.SNIFFER_EGG);

	/** A vanilla Wandering Trader: 3 different Wanderite offers from the disc rows, its 9 emerald offers intact; buying one works. */
	public void vanillaTraderShowsThreeWanderiteTrades(GameTestHelper helper) {
		WanderingTrader trader = helper.spawn(EntityTypes.WANDERING_TRADER, new BlockPos(2, 2, 2));
		MerchantOffers offers = trader.getOffers();
		List<MerchantOffer> wanderite = wanderite(offers);
		helper.assertTrue(wanderite.size() == WanderingsTuning.WANDERITE_TRADES_PER_VISIT, "expected 3 Wanderite offers, got " + wanderite.size());
		Set<Item> seen = new HashSet<>();
		for (MerchantOffer offer : wanderite) {
			Item item = offer.getResult().getItem();
			helper.assertTrue(DISCS.contains(item), "not a pool disc: " + item);
			helper.assertTrue(seen.add(item), "repeated disc: " + item);
			helper.assertTrue(offer.getItemCostA().count() == WanderingsTuning.PRICE_MUSIC_DISC, "disc price " + offer.getItemCostA().count());
			helper.assertTrue(offer.getMaxUses() == WanderingsTuning.USES_ONE_OF_A_KIND, "disc uses " + offer.getMaxUses());
		}
		// vanilla: 2 buying + 2 uncommon + 5 common, every one priced or paid in emeralds
		int emerald = 0;
		for (MerchantOffer offer : offers) {
			if (!wanderite.contains(offer)) {
				helper.assertTrue(offer.getItemCostA().item().value() == Items.EMERALD || offer.getResult().is(Items.EMERALD), "non-emerald offer " + offer.getResult());
				emerald++;
			}
		}
		helper.assertTrue(emerald == 9, "expected vanilla's 9 emerald offers, got " + emerald);

		MerchantOffer buy = wanderite.getFirst();
		ItemStack pay = new ItemStack(ModItems.WANDERITE, 64);
		helper.assertTrue(!buy.satisfiedBy(new ItemStack(Items.EMERALD, 64), ItemStack.EMPTY), "emeralds must not buy a Wanderite trade");
		helper.assertTrue(buy.satisfiedBy(pay, ItemStack.EMPTY), "Wanderite should buy it");
		ItemStack got = buy.assemble();
		helper.assertTrue(buy.take(pay, ItemStack.EMPTY), "take failed");
		trader.notifyTrade(buy);
		helper.assertTrue(pay.getCount() == 64 - WanderingsTuning.PRICE_MUSIC_DISC, "paid " + (64 - pay.getCount()));
		helper.assertTrue(DISCS.contains(got.getItem()), "bought " + got);
		helper.assertTrue(buy.isOutOfStock(), "one use, then out of stock");
		helper.succeed();
	}

	/** Explorer, Apothecary and Drover: their Wanderite offers (3, or the Apothecary's 2 without Infused Gems) on top of their emerald trades. */
	public void wanderersShowTheirWanderiteTrades(GameTestHelper helper) {
		boolean gems = FabricLoader.getInstance().isModLoaded("bubbas_infused_gems");
		check(helper, Wanderers.WANDERING_EXPLORER, TRIMS, 3, 5);
		check(helper, Wanderers.WANDERING_APOTHECARY, APOTHECARY, gems ? 3 : 2, 6);
		check(helper, Wanderers.WANDERING_DROVER, DROVER, 3, 5);
		helper.succeed();
	}

	private static void check(GameTestHelper helper, EntityType<? extends WanderingTrader> type, List<Item> pool, int count, int emeraldOffers) {
		WanderingTrader trader = helper.spawn(type, new BlockPos(2, 2, 2));
		MerchantOffers offers = trader.getOffers();
		List<MerchantOffer> wanderite = wanderite(offers);
		helper.assertTrue(wanderite.size() == count, type.getDescriptionId() + ": expected " + count + " Wanderite offers, got " + wanderite.size());
		Set<String> seen = new HashSet<>();
		for (MerchantOffer offer : wanderite) {
			ItemStack result = offer.getResult();
			boolean gem = result.getItem().builtInRegistryHolder().key().identifier().getNamespace().equals("bubbas_infused_gems");
			helper.assertTrue(gem || pool.contains(result.getItem()), type.getDescriptionId() + ": not in its pool: " + result);
			String what = result.getItem() + " " + result.get(DataComponents.INSTRUMENT) + " " + result.get(DataComponents.POTION_CONTENTS);
			helper.assertTrue(seen.add(what), type.getDescriptionId() + ": repeated " + what);
			if (result.is(Items.AXOLOTL_BUCKET)) {
				helper.assertTrue(result.get(DataComponents.AXOLOTL_VARIANT) == net.minecraft.world.entity.animal.axolotl.Axolotl.Variant.BLUE, "axolotl not blue");
			}
			if (result.is(Items.GOAT_HORN)) {
				String horn = result.get(DataComponents.INSTRUMENT).instrument().unwrapKey().orElseThrow().identifier().getPath();
				helper.assertTrue(List.of("admire_goat_horn", "call_goat_horn", "yearn_goat_horn", "dream_goat_horn").contains(horn), "not a screaming horn: " + horn);
			}
		}
		helper.assertTrue(offers.size() - wanderite.size() >= emeraldOffers,
				type.getDescriptionId() + ": emerald offers " + (offers.size() - wanderite.size()) + " < " + emeraldOffers);
		trader.discard();
	}

	static List<MerchantOffer> wanderite(MerchantOffers offers) {
		return offers.stream().filter(o -> o.getItemCostA().item().value() == ModItems.WANDERITE).toList();
	}
}
