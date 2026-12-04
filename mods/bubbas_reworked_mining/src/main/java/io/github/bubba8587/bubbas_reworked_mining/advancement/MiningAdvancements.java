// dte:C7
package io.github.bubba8587.bubbas_reworked_mining.advancement;

import io.github.bubba8587.bubbas_reworked_mining.loot.MiningLoot;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Mining advancement moments: weak picks on deepslate, bare hands on stone, rare finds. */
public final class MiningAdvancements {
	private MiningAdvancements() {
	}

	public static void initialize() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer sp) {
				broke(sp, state, sp.getMainHandItem());
			}
		});
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			if (!(context.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player)) {
				return;
			}
			BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
			if (state == null) {
				return;
			}
			String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
			boolean deepslate = MiningLoot.DEEPSLATE_IDS.contains(id);
			if (!deepslate && !MiningLoot.STONE_IDS.contains(id)) {
				return;
			}
			for (ItemStack drop : drops) {
				if (!drop.is(state.getBlock().asItem()) && !drop.is(Items.COBBLESTONE) && !drop.is(Items.COBBLED_DEEPSLATE)) {
					EventTrigger.award(player, "rare_find");
					if (deepslate && drop.is(Items.DIAMOND)) {
						EventTrigger.award(player, "rare_find_diamond");
					}
				}
			}
		});
	}

	static void broke(ServerPlayer player, BlockState state, ItemStack tool) {
		if (state.is(Blocks.DEEPSLATE) && tool.is(ItemTags.PICKAXES) && !tool.is(Items.DIAMOND_PICKAXE) && !tool.is(Items.NETHERITE_PICKAXE)) {
			EventTrigger.award(player, "deepslate_weak_pick");
		}
		if (state.is(BlockTags.BASE_STONE_OVERWORLD) && tool.isEmpty()) {
			EventTrigger.award(player, "stone_bare_hand");
		}
	}
}
