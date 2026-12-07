// dte:B15
package io.github.bubba8587.bubbas_wanderings.trade;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.trading.VillagerTrade;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

/** Datagen (`./gradlew :bubbas_wanderings:runDatagen`): the Wanderite trades, tags and sets into src/main/generated (committed). */
public class WanderiteTradeData implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();
		pack.addProvider(Entries::new);
		pack.addProvider(Tags::new);
		pack.addProvider(GemTrade::new);
	}

	@Override
	public void buildRegistry(RegistrySetBuilder builder) {
		builder.add(Registries.VILLAGER_TRADE, WanderiteTrades::bootstrapTrades);
		builder.add(Registries.TRADE_SET, WanderiteTrades::bootstrapSets);
	}

	/** Every row's trade and every trader's set. */
	private static class Entries extends FabricDynamicRegistryProvider {
		Entries(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void configure(HolderLookup.Provider registries, FabricDynamicRegistryProvider.Entries entries) {
			HolderLookup.RegistryLookup<VillagerTrade> trades = registries.lookupOrThrow(Registries.VILLAGER_TRADE);
			WanderiteTrades.rows(registries.lookupOrThrow(Registries.INSTRUMENT)).values()
					.forEach(list -> list.forEach(row -> entries.add(trades, row.key())));
			var sets = registries.lookupOrThrow(Registries.TRADE_SET);
			for (var type : List.of(WanderiteTrades.WANDERING_TRADER, WanderiteTrades.EXPLORER, WanderiteTrades.APOTHECARY, WanderiteTrades.DROVER)) {
				entries.add(sets, WanderiteTrades.setFor(type));
			}
		}

		@Override
		public String getName() {
			return "Wanderite trades";
		}
	}

	/** One villager trade tag per trader; the Apothecary's gem row is optional. */
	private static class Tags extends FabricTagsProvider<VillagerTrade> {
		Tags(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, Registries.VILLAGER_TRADE, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			WanderiteTrades.rows(registries.lookupOrThrow(Registries.INSTRUMENT)).forEach((type, rows) -> {
				var tag = this.builder(WanderiteTrades.tagFor(type));
				rows.forEach(row -> tag.add(row.key()));
				if (type.equals(WanderiteTrades.APOTHECARY)) {
					tag.addOptional(WanderiteTrades.EFFECT_GEM);
				}
			});
		}
	}

	/**
	 * The effect gem trade, written as plain JSON: Infused Gems isn't on this mod's classpath. A rare-loot gem (its
	 * loot_table/gems/rare roll), loaded only when Infused Gems is installed.
	 */
	private static class GemTrade implements DataProvider {
		private final PackOutput.PathProvider path;

		GemTrade(FabricPackOutput output) {
			this.path = output.createRegistryElementsPathProvider(Registries.VILLAGER_TRADE);
		}

		@Override
		public CompletableFuture<?> run(CachedOutput output) {
			JsonObject json = new JsonObject();
			JsonArray conditions = new JsonArray();
			JsonObject loaded = new JsonObject();
			loaded.addProperty("condition", "fabric:all_mods_loaded");
			JsonArray mods = new JsonArray();
			mods.add(WanderiteTrades.GEMS_MOD);
			loaded.add("values", mods);
			conditions.add(loaded);
			json.add("fabric:load_conditions", conditions);
			JsonObject wants = new JsonObject();
			wants.addProperty("id", BuiltInRegistries.ITEM.getKey(ModItems.WANDERITE).toString());
			wants.addProperty("count", WanderingsTuning.PRICE_EFFECT_GEM);
			json.add("wants", wants);
			JsonObject gives = new JsonObject();
			gives.addProperty("id", WanderiteTrades.GEMS_MOD + ":gem");
			json.add("gives", gives);
			JsonObject modifier = new JsonObject();
			modifier.addProperty("type", WanderiteTrades.GEMS_MOD + ":random_gem");
			modifier.add("infusion", ints(1, 2, 2, 3));
			modifier.add("tier", ints(1, 1, 2));
			modifier.addProperty("variant", "normal");
			json.add("given_item_modifier", modifier);
			json.addProperty("max_uses", WanderingsTuning.USES_ONE_OF_A_KIND);
			return DataProvider.saveStable(output, json, this.path.json(WanderiteTrades.EFFECT_GEM.identifier()));
		}

		private static JsonArray ints(int... values) {
			JsonArray array = new JsonArray();
			for (int v : values) {
				array.add(v);
			}
			return array;
		}

		@Override
		public String getName() {
			return "Wanderite effect gem trade";
		}
	}
}
