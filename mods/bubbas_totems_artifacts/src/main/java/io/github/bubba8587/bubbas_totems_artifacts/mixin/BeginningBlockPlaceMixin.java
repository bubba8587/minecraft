// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningNexus;
import io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Schedules player-placed blocks in The Beginning to pop back into their inventory. */
@Mixin(BlockItem.class)
abstract class BeginningBlockPlaceMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void bta$onPlaceInBeginning(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (!cir.getReturnValue().consumesAction()) {
			return;
		}
		if (context.getLevel() instanceof ServerLevel serverLevel
				&& serverLevel.dimension().equals(BeginningTuning.THE_BEGINNING)
				&& context.getPlayer() instanceof ServerPlayer player) {
			ItemStack single = context.getItemInHand().copyWithCount(1);
			if (single.isEmpty()) {
				single = new ItemStack((BlockItem) (Object) this);
			}
			BeginningNexus.onPlayerPlacedBlock(serverLevel, player, context.getClickedPos(), single);
		}
	}
}
