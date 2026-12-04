// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.fishing;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/** Where Fire Fishing is found: Nether chests and piglin bartering, as vanilla's Soul Speed is. */
public final class FireFishingLoot {
	private FireFishingLoot() {
	}

	public static void initialize() {
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (source == LootTableSource.REPLACED) {
				return;
			}
			var fireFishing = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(LavaFishing.FIRE_FISHING);
			if (WorldTweaksTuning.FIRE_FISHING_CHESTS.contains(key.identifier())) {
				builder.withPool(LootPool.lootPool()
						.add(LootItem.lootTableItem(Items.BOOK).apply(EnchantRandomlyFunction.randomEnchantment().withEnchantment(fireFishing)))
						.when(LootItemRandomChanceCondition.randomChance(WorldTweaksTuning.FIRE_FISHING_BOOK_CHANCE)));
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
