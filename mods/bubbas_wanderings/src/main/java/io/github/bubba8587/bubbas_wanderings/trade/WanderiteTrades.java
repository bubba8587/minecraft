// dte:B15
package io.github.bubba8587.bubbas_wanderings.trade;

import static io.github.bubba8587.bubbas_wanderings.WanderingsTuning.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.item.Instruments;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.InstrumentComponent;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * The Wanderite trade tier (specs/wanderings/visitors.md, "Wanderite trades"): vanilla villager trades and trade sets, one set
 * per trader type ({@link #setFor}), written by datagen from WanderingsTuning into src/main/generated.
 */
public final class WanderiteTrades {
	/** The four traders whose rows are listed here, by entity type id. */
	public static final Identifier WANDERING_TRADER = Identifier.withDefaultNamespace("wandering_trader");
	public static final Identifier EXPLORER = BubbasWanderings.id("wandering_explorer");
	public static final Identifier APOTHECARY = BubbasWanderings.id("wandering_apothecary");
	public static final Identifier DROVER = BubbasWanderings.id("wandering_drover");

	/** The Apothecary's effect gem rows (Infused Gems). */
	public static final String GEMS_MOD = "bubbas_infused_gems";
	public static final ResourceKey<VillagerTrade> EFFECT_GEM = trade("effect_gem");
	public static final ResourceKey<VillagerTrade> TRAVELER_GEM = trade("traveler_gem");
	public static final ResourceKey<VillagerTrade> FORTUNE_GEM = trade("fortune_gem");
	public static final ResourceKey<VillagerTrade> VOLATILE_GEM = trade("volatile_gem");
	public static final List<ResourceKey<VillagerTrade>> APOTHECARY_GEMS = List.of(EFFECT_GEM, TRAVELER_GEM, FORTUNE_GEM, VOLATILE_GEM);

	private WanderiteTrades() {
	}

	/** The Wanderite trade set of a trader type: bubbas_wanderings:wanderite/&lt;namespace&gt;/&lt;path&gt;. */
	public static ResourceKey<TradeSet> setFor(EntityType<?> type) {
		return setFor(BuiltInRegistries.ENTITY_TYPE.getKey(type));
	}

	public static ResourceKey<TradeSet> setFor(Identifier type) {
		return ResourceKey.create(Registries.TRADE_SET, BubbasWanderings.id("wanderite/" + type.getNamespace() + "/" + type.getPath()));
	}

	/** The villager trade tag holding a trader type's rows. */
	public static TagKey<VillagerTrade> tagFor(Identifier type) {
		return TagKey.create(Registries.VILLAGER_TRADE, BubbasWanderings.id("wanderite/" + type.getPath()));
	}

	static ResourceKey<VillagerTrade> trade(String name) {
		return ResourceKey.create(Registries.VILLAGER_TRADE, BubbasWanderings.id("wanderite/" + name));
	}

	/** One row: a trade's key and how it's built. */
	public record Row(ResourceKey<VillagerTrade> key, int price, ItemStackTemplate gives, int uses) {
		VillagerTrade build() {
			return VillagerTrade.builder(new TradeCost(ModItems.WANDERITE, this.price), this.gives, this.uses, 1, 0.0F).build();
		}
	}

	/** Every trader's rows (the gem row aside), in table order. Instruments come from the registry being built. */
	public static Map<Identifier, List<Row>> rows(HolderGetter<Instrument> instruments) {
		Map<Identifier, List<Row>> rows = new LinkedHashMap<>();
		List<Row> trader = new ArrayList<>();
		for (Item disc : List.of(Items.MUSIC_DISC_PIGSTEP, Items.MUSIC_DISC_OTHERSIDE, Items.MUSIC_DISC_RELIC, Items.MUSIC_DISC_5,
				Items.MUSIC_DISC_PRECIPICE, Items.MUSIC_DISC_CREATOR, Items.MUSIC_DISC_CREATOR_MUSIC_BOX)) {
			trader.add(item(disc, PRICE_MUSIC_DISC, USES_ONE_OF_A_KIND));
		}
		rows.put(WANDERING_TRADER, trader);

		List<Row> explorer = new ArrayList<>();
		explorer.add(item(Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, PRICE_SILENCE_TRIM, USES_ONE_OF_A_KIND));
		for (Item trim : List.of(Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE, Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE,
				Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE, Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE,
				Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE)) {
			explorer.add(item(trim, PRICE_TRIM, USES_ONE_OF_A_KIND));
		}
		rows.put(EXPLORER, explorer);

		List<Row> apothecary = new ArrayList<>();
		apothecary.add(new Row(trade("luck_potion"), PRICE_LUCK_POTION,
				new ItemStackTemplate(Items.POTION, DataComponentPatch.builder().set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.LUCK)).build()),
				USES_LUCK_POTION));
		apothecary.add(item(Items.ENCHANTED_GOLDEN_APPLE, PRICE_ENCHANTED_GOLDEN_APPLE, USES_ONE_OF_A_KIND));
		rows.put(APOTHECARY, apothecary);

		List<Row> drover = new ArrayList<>();
		drover.add(new Row(trade("blue_axolotl_bucket"), PRICE_BLUE_AXOLOTL,
				new ItemStackTemplate(Items.AXOLOTL_BUCKET, DataComponentPatch.builder().set(DataComponents.AXOLOTL_VARIANT, Axolotl.Variant.BLUE).build()),
				USES_ONE_OF_A_KIND));
		for (ResourceKey<Instrument> horn : List.of(Instruments.ADMIRE_GOAT_HORN, Instruments.CALL_GOAT_HORN, Instruments.YEARN_GOAT_HORN,
				Instruments.DREAM_GOAT_HORN)) {
			drover.add(new Row(trade(horn.identifier().getPath()), PRICE_SCREAMING_HORN,
					new ItemStackTemplate(Items.GOAT_HORN, DataComponentPatch.builder().set(DataComponents.INSTRUMENT, new InstrumentComponent(instruments.getOrThrow(horn))).build()),
					USES_ONE_OF_A_KIND));
		}
		drover.add(item(Items.SNIFFER_EGG, PRICE_SNIFFER_EGG, USES_SNIFFER_EGG));
		rows.put(DROVER, drover);
		return rows;
	}

	private static Row item(Item item, int price, int uses) {
		return new Row(trade(BuiltInRegistries.ITEM.getKey(item).getPath()), price, new ItemStackTemplate(item), uses);
	}

	/** Datagen bootstrap: every row's villager trade. */
	public static void bootstrapTrades(BootstrapContext<VillagerTrade> context) {
		rows(context.lookup(Registries.INSTRUMENT)).values().forEach(list -> list.forEach(row -> context.register(row.key(), row.build())));
	}

	/** Datagen bootstrap: one trade set per trader, drawing its tag's rows without repeats. */
	public static void bootstrapSets(BootstrapContext<TradeSet> context) {
		HolderGetter<VillagerTrade> trades = context.lookup(Registries.VILLAGER_TRADE);
		for (Identifier type : List.of(WANDERING_TRADER, EXPLORER, APOTHECARY, DROVER)) {
			ResourceKey<TradeSet> key = setFor(type);
			context.register(key, new TradeSet(trades.getOrThrow(tagFor(type)), ContextIntProviders.exactly(WANDERITE_TRADES_PER_VISIT), false,
					Optional.of(key.identifier().withPrefix("trade_set/"))));
		}
	}
}
