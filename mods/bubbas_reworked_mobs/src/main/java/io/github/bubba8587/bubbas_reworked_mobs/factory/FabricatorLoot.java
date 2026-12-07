// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.factory;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** Fabricator chest loot tables (specs/mob-factory/running.md "Loot", "Spare parts"). */
public final class FabricatorLoot {
	/** The office chests (with spare Infused Gems gems). */
	public static final ResourceKey<LootTable> OFFICE = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/fabricator_office"));
	/** The reject vault under the deck (with a rare-pool roll of enchanted iron, gold apples, diamonds). */
	public static final ResourceKey<LootTable> REJECTS = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/fabricator_rejects"));
	/** The chests sunk in the lower city's floors (with diamonds, emeralds and a mostly-full rare pool). */
	public static final ResourceKey<LootTable> BURIED = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/fabricator_buried"));

	private FabricatorLoot() {
	}
}
