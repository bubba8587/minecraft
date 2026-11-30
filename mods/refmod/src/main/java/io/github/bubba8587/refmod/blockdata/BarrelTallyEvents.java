// dte:A2,A4
package io.github.bubba8587.refmod.blockdata;

import io.github.bubba8587.refmod.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;

/** Tally stick on a vanilla barrel counts up its tally instead of opening it (specs/reference-projects.md 17b). */
public final class BarrelTallyEvents {
	private BarrelTallyEvents() {
	}

	public static void initialize() {
		// Fires from ServerPlayerGameMode#useItemOn (and the client's prediction) before the block's or the item's own use logic.
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player.isSpectator() || !player.getItemInHand(hand).is(ModItems.TALLY_STICK)
					|| !level.getBlockState(hit.getBlockPos()).is(Blocks.BARREL)) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide()) {
				int count = BarrelTallies.increment(level, hit.getBlockPos());
				player.sendOverlayMessage(Component.translatable("message.refmod.barrel_tally", count));
			}
			// Non-PASS on both sides: the client swings and sends the packet, the server skips the barrel menu.
			return InteractionResult.SUCCESS;
		});
	}
}
