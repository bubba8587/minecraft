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

	/** One villager trade tag per trader (the gem row is written as optional: datagen never sees GemTrade's JSON). */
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
					WanderiteTrades.APOTHECARY_GEMS.forEach(tag::addOptional);
				}
			});
		}
	}

	/**
	 * The Apothecary's effect gem trades, written as plain JSON: Infused Gems isn't on this mod's compile classpath.
	 */
	private static class GemTrade implements DataProvider {
		private final PackOutput.PathProvider path;

		GemTrade(FabricPackOutput output) {
			this.path = output.createRegistryElementsPathProvider(Registries.VILLAGER_TRADE);
		}

		@Override
		public CompletableFuture<?> run(CachedOutput output) {
			return CompletableFuture.allOf(
					save(output, WanderiteTrades.EFFECT_GEM, WanderingsTuning.PRICE_EFFECT_GEM, null, ints(1, 2, 2, 3), ints(1, 1, 2), "normal", 0.0F),
					save(output, WanderiteTrades.TRAVELER_GEM, WanderingsTuning.PRICE_SPECIAL_GEM,
							strings("minecraft:speed", "minecraft:jump_boost", "minecraft:slow_falling", "minecraft:water_breathing",
									"minecraft:dolphins_grace", "minecraft:night_vision"),
							ints(2, 2, 3), ints(1, 2), "any", 0.0F),
					save(output, WanderiteTrades.FORTUNE_GEM, WanderingsTuning.PRICE_SPECIAL_GEM,
							strings("minecraft:luck", "minecraft:hero_of_the_village", "minecraft:haste"),
							ints(1, 2, 2, 3), ints(1, 2), "normal", 0.0F),
					save(output, WanderiteTrades.VOLATILE_GEM, WanderingsTuning.PRICE_SPECIAL_GEM, null, ints(2, 3, 3), ints(2, 2, 3), "any", 0.85F));
		}

		private CompletableFuture<?> save(CachedOutput output, net.minecraft.resources.ResourceKey<VillagerTrade> key, int price, JsonArray effects,
				JsonArray infusion, JsonArray tier, String variant, float preferHarmful) {
			JsonObject json = new JsonObject();
			JsonObject wants = new JsonObject();
			wants.addProperty("id", BuiltInRegistries.ITEM.getKey(ModItems.WANDERITE).toString());
			wants.addProperty("count", price);
			json.add("wants", wants);
			JsonObject gives = new JsonObject();
			gives.addProperty("id", WanderiteTrades.GEMS_MOD + ":gem");
			json.add("gives", gives);
			JsonObject modifier = new JsonObject();
			modifier.addProperty("type", WanderiteTrades.GEMS_MOD + ":random_gem");
			if (effects != null) {
				modifier.add("effects", effects);
			}
			modifier.add("infusion", infusion);
			modifier.add("tier", tier);
			modifier.addProperty("variant", variant);
			if (preferHarmful > 0.0F) {
				modifier.addProperty("prefer_harmful", preferHarmful);
			}
			json.add("given_item_modifier", modifier);
			json.addProperty("max_uses", WanderingsTuning.USES_ONE_OF_A_KIND);
			return DataProvider.saveStable(output, json, this.path.json(key.identifier()));
		}

		private static JsonArray ints(int... values) {
			JsonArray array = new JsonArray();
			for (int v : values) {
				array.add(v);
			}
			return array;
		}

		private static JsonArray strings(String... values) {
			JsonArray array = new JsonArray();
			for (String v : values) {
				array.add(v);
			}
			return array;
		}

		@Override
		public String getName() {
			return "Wanderite effect gem trades";
		}
	}
}
