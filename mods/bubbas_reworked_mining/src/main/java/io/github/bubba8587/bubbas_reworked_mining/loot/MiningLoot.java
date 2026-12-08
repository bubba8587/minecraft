// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.loot;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import io.github.bubba8587.bubbas_reworked_mining.MiningTuning;
import io.github.bubba8587.bubbas_reworked_mining.enchant.ModEnchantments;
import io.github.bubba8587.bubbas_reworked_mining.registry.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.entries.UniformContainerBase;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemDamageFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootPredicates;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;

/** Loot additions: rare finds on stone and deepslate. */
public final class MiningLoot {
	/** Stone-type blocks that can give finds, and deepslate. */
	public static final Set<String> STONE_IDS = Set.of("minecraft:stone", "minecraft:granite", "minecraft:diorite",
			"minecraft:andesite", "minecraft:tuff");
	public static final Set<String> DEEPSLATE_IDS = Set.of("minecraft:deepslate");

	private MiningLoot() {
	}

	public static void initialize() {
		Map<ResourceKey<LootTable>, Boolean> finds = new HashMap<>();
		for (String id : STONE_IDS) {
			finds.put(blockTable(id), false);
		}
		for (String id : DEEPSLATE_IDS) {
			finds.put(blockTable(id), true);
		}

		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (source == LootTableSource.REPLACED) {
				return;
			}
			if (MiningTuning.LAVA_FISHING_TREASURE.contains(key.identifier())) {
				builder.modifyPools(pool -> pool.add(NestedLootTable.inlineLootTable(quartzGear(registries))
						.setWeight(MiningTuning.LAVA_FISHING_QUARTZ_GEAR_WEIGHT)));
				return;
			}
			Boolean deepslate = finds.get(key);
			if (deepslate != null) {
				builder.withPool(findPool(deepslate, registries));
				return;
			}
			Float chance = MiningTuning.TRUE_UNBREAKING_LOOT.get(key);
			if (chance != null) {
				Holder<Enchantment> trueUnbreaking = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.TRUE_UNBREAKING);
				builder.withPool(LootPool.lootPool()
						.add(LootItem.lootTableItem(Items.BOOK).apply(new EnchantRandomlyFunction.Builder().withEnchantment(trueUnbreaking)))
						.when(LootItemRandomChanceCondition.randomChance(chance)));
			}
		});
	}

	/** One piece of quartz gear, worn and enchanted as vanilla's fishing treasure gear is. */
	private static LootTable quartzGear(HolderLookup.Provider registries) {
		LootPool.Builder pool = LootPool.lootPool();
		for (Item item : ModItems.QUARTZ_GEAR) {
			pool.add(LootItem.lootTableItem(item));
		}
		return LootTable.lootTable().withPool(pool)
				.apply(SetItemDamageFunction.setDamage(Holder.direct(new net.minecraft.world.level.storage.loot.providers.number.floats.UniformGenerator(
						Holder.direct(new net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue(0.0F)),
						Holder.direct(new net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue(MiningTuning.LAVA_FISHING_QUARTZ_GEAR_MAX_WEAR))))))
				.apply(EnchantWithLevelsFunction.enchantWithLevels(registries.lookupOrThrow(Registries.ENCHANTMENT),
						Holder.direct(new net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue(MiningTuning.LAVA_FISHING_QUARTZ_GEAR_ENCHANT_LEVELS))))
				.build();
	}

	private static ResourceKey<LootTable> blockTable(String blockId) {
		Identifier id = Identifier.parse(blockId);
		return ResourceKey.create(Registries.LOOT_TABLE, id.withPrefix("blocks/"));
	}

	private static LootPool.Builder findPool(boolean deepslate, HolderLookup.Provider registries) {
		Holder<Enchantment> fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);

		LootPool.Builder pool = LootPool.lootPool()
				.when(InvertedLootItemCondition.invert(registries.lookupOrThrow(Registries.PREDICATE).getOrThrow(LootPredicates.TOOL_CAN_SILK_TOUCH)))
				.when(ExplosionCondition.survivesExplosion())
				.when(BonusLevelTableCondition.bonusLevelFlatChance(fortune,
						deepslate ? MiningTuning.DEEPSLATE_FIND_CHANCE : MiningTuning.STONE_FIND_CHANCE));
		if (deepslate) {
			pool.add(nuggets(Items.IRON_NUGGET, MiningTuning.DEEPSLATE_FIND_IRON_NUGGET))
					.add(nuggets(Items.GOLD_NUGGET, MiningTuning.DEEPSLATE_FIND_GOLD_NUGGET))
					.add(LootItem.lootTableItem(Items.LAPIS_LAZULI).setWeight(MiningTuning.DEEPSLATE_FIND_LAPIS))
					.add(LootItem.lootTableItem(Items.EMERALD).setWeight(MiningTuning.DEEPSLATE_FIND_EMERALD))
					.add(LootItem.lootTableItem(Items.DIAMOND).setWeight(MiningTuning.DEEPSLATE_FIND_DIAMOND));
		} else {
			pool.add(nuggets(Items.IRON_NUGGET, MiningTuning.FIND_IRON_NUGGET))
					.add(nuggets(Items.GOLD_NUGGET, MiningTuning.FIND_GOLD_NUGGET))
					.add(LootItem.lootTableItem(Items.LAPIS_LAZULI).setWeight(MiningTuning.FIND_LAPIS))
					.add(LootItem.lootTableItem(Items.EMERALD).setWeight(MiningTuning.FIND_EMERALD));
		}
		return pool;
	}

	private static UniformContainerBase.Builder<?> nuggets(Item item, int weight) {
		return LootItem.lootTableItem(item).setWeight(weight).apply(SetItemCountFunction.setCount(
				Holder.direct(new UniformGenerator(ContextIntProviders.exactly(1), ContextIntProviders.exactly(MiningTuning.NUGGET_MAX)))));
	}
}
