// dte:C3,B15
package io.github.bubba8587.bubbas_extra_recipes.blockstate;

import java.util.Set;

import io.github.bubba8587.bubbas_extra_recipes.network.ExtraStatesHandshake;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import io.github.bubba8587.bubbas_extra_recipes.advancement.EventTrigger;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Item-keyed drops on a block with no block entity, without a new block. */
public final class SyntheticOre {
	public static final BooleanProperty SYNTHETIC = BooleanProperty.create("synthetic");

	/** Block ids that get the property. */
	public static final Set<String> BLOCK_IDS = Set.of("minecraft:deepslate_diamond_ore");

	private SyntheticOre() {
	}

	public static boolean isSynthetic(BlockState state) {
		return state.getValueOrElse(SYNTHETIC, false);
	}

	public static boolean isSyntheticItem(ItemStack stack) {
		if (!stack.is(Items.DEEPSLATE_DIAMOND_ORE)) {
			return false;
		}
		BlockItemStateProperties props = stack.get(DataComponents.BLOCK_STATE);
		return props != null && "true".equals(props.properties().get("synthetic"));
	}

	public static void initialize() {
		ExtraStatesHandshake.initialize();
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
			if (drops.isEmpty() && state != null && isSynthetic(state)
					&& context.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player) {
				EventTrigger.award(player, "synthetic_dud");
			}
		});
	}
}
