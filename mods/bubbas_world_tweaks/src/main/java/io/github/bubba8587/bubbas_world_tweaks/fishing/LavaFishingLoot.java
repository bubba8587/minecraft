// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/** Lava fishing in other loot: Fire Fishing in Nether chests and piglin bartering (as vanilla's Soul Speed), and lava fish in Nether chests. */
public final class LavaFishingLoot {
	private LavaFishingLoot() {
	}

	private static LootPoolEntryContainer.Builder<?> fish(Item fish, int weight, int most) {
		return LootItem.lootTableItem(fish).setWeight(weight).apply(SetItemCountFunction.setCount(Holder.direct(
				new UniformGenerator(Holder.direct(new ConstantValue(1)), Holder.direct(new ConstantValue(most))))));
	}

	public static void initialize() {
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (source == LootTableSource.REPLACED) {
				return;
			}
			var fireFishing = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(LavaFishing.FIRE_FISHING);
			if (WorldTweaksTuning.NETHER_CHESTS.contains(key.identifier())) {
				builder.withPool(LootPool.lootPool()
						.add(LootItem.lootTableItem(Items.BOOK).apply(EnchantRandomlyFunction.randomEnchantment().withEnchantment(fireFishing)))
						.when(LootItemRandomChanceCondition.randomChance(WorldTweaksTuning.FIRE_FISHING_BOOK_CHANCE)));
				builder.withPool(LootPool.lootPool()
						.add(fish(LavaFish.MAGMA_COD, WorldTweaksTuning.CHEST_MAGMA_COD_WEIGHT, 4))
						.add(fish(LavaFish.EMBER_SALMON, WorldTweaksTuning.CHEST_EMBER_SALMON_WEIGHT, 3))
						.add(fish(LavaFish.BLAZE_PUFFER, WorldTweaksTuning.CHEST_BLAZE_PUFFER_WEIGHT, 2))
						.add(fish(LavaFish.BONEFISH, WorldTweaksTuning.CHEST_BONEFISH_WEIGHT, 2))
						.add(fish(LavaFish.SOUL_SALMON, WorldTweaksTuning.CHEST_SOUL_SALMON_WEIGHT, 2))
						.add(fish(LavaFish.GHOST_PUFFER, WorldTweaksTuning.CHEST_GHOST_PUFFER_WEIGHT, 1))
						.when(LootItemRandomChanceCondition.randomChance(WorldTweaksTuning.CHEST_FISH_CHANCE)));
			} else if (key.identifier().equals(WorldTweaksTuning.PIGLIN_BARTERING)) {
				builder.modifyPools(pool -> pool
						.add(LootItem.lootTableItem(Items.BOOK).setWeight(WorldTweaksTuning.FIRE_FISHING_BARTER_BOOK_WEIGHT)
								.apply(EnchantRandomlyFunction.randomEnchantment().withEnchantment(fireFishing)))
						.add(LootItem.lootTableItem(Items.FISHING_ROD).setWeight(WorldTweaksTuning.FIRE_FISHING_BARTER_ROD_WEIGHT)
								.apply(EnchantRandomlyFunction.randomEnchantment().withEnchantment(fireFishing))));
			}
		});
	}
}
