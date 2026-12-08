// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.relic;

import java.util.EnumMap;
import java.util.Map;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;

/** Where relic map shreds are found, and the vaults' Infused Gems loot. */
public final class RelicLoot {
	/** The vault guard's gemmed gear (Infused Gems). */
	public static final ResourceKey<LootTable> GUARD_GEAR = ResourceKey.create(Registries.LOOT_TABLE, BubbasTotemsArtifacts.id("relic_vault/guard_gear"));
	/** The loose Infused Gems gem a vault chest may hold. */
	public static ResourceKey<LootTable> vaultGem(RelicVaultPiece.Kind kind) {
		return ResourceKey.create(Registries.LOOT_TABLE, BubbasTotemsArtifacts.id("relic_vault/gem_" + kind.name().toLowerCase(java.util.Locale.ROOT)));
	}

	private RelicLoot() {
	}

	public static void initialize() {
		Map<ResourceKey<LootTable>, Float> shreds = RelicTuning.SHRED_LOOT;
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			if (source == LootTableSource.REPLACED) {
				return;
			}
			Float chance = shreds.get(key);
			if (chance != null) {
				builder.withPool(LootPool.lootPool().add(LootItem.lootTableItem(Relics.RELIC_MAP_SHRED).apply(() -> new RelicShredFunction(java.util.Optional.empty())))
						.when(LootItemRandomChanceCondition.randomChance(chance)));
			}
		});
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			for (RelicVaultPiece.Kind kind : RelicVaultPiece.Kind.values()) {
				if (table.is(kind.loot)) {
					context.getLevel().getServer().reloadableRegistries().getLootTable(vaultGem(kind)).getRandomItemsRaw(context, drops::add);
				}
			}
		});
	}

	/** The weapon shown on a vault's pedestal: enchanted and gemmed (Infused Gems). */
	public static ItemStack primeWeapon(WorldGenLevel level, RelicVaultPiece.Kind kind, RandomSource random, net.minecraft.core.BlockPos pos) {
		MinecraftServer server = level.getServer();
		if (server == null) {
			return new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
		}
		String name = "relic_vault/prime_weapon_" + kind.name().toLowerCase(java.util.Locale.ROOT);
		LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, BubbasTotemsArtifacts.id(name)));
		LootParams params = new LootParams.Builder(level.getLevel())
				.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(pos))
				.create(LootContextParamSets.CHEST);
		return table.getRandomItems(params, random).stream().findFirst().orElseGet(() -> new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
	}

	/** The vault guard's gemmed pieces by slot. */
	public static Map<EquipmentSlot, ItemStack> gemmedGear(WorldGenLevel level, RandomSource random) {
		Map<EquipmentSlot, ItemStack> gear = new EnumMap<>(EquipmentSlot.class);
		MinecraftServer server = level.getServer();
		if (server == null) {
			return gear;
		}
		LootTable table = server.reloadableRegistries().getLootTable(GUARD_GEAR);
		LootParams params = new LootParams.Builder(level.getLevel()).create(LootContextParamSets.EMPTY);
		for (ItemStack stack : table.getRandomItems(params, random)) {
			Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
			gear.put(equippable != null ? equippable.slot() : EquipmentSlot.MAINHAND, stack);
		}
		return gear;
	}
}
