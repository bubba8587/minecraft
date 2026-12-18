// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningUntouchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Beginning holds players to Adventure mode's rules: no breaking, no building, no using items on blocks (client and server). */
@Mixin(Player.class)
abstract class PlayerBeginningUntouchableMixin {
	@Inject(method = "blockActionRestricted", at = @At("HEAD"), cancellable = true)
	private void bta$noBreaking(Level level, BlockPos pos, GameType gameType, CallbackInfoReturnable<Boolean> cir) {
		if (BeginningUntouchable.applies((Player) (Object) this, level) && !BeginningUntouchable.mayBreak(level.getBlockState(pos))) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "mayBuild", at = @At("HEAD"), cancellable = true)
	private void bta$noBuilding(CallbackInfoReturnable<Boolean> cir) {
		Player self = (Player) (Object) this;
		if (BeginningUntouchable.applies(self, self.level())) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "mayUseItemAt", at = @At("HEAD"), cancellable = true)
	private void bta$noItemsOnBlocks(BlockPos pos, Direction direction, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		Player self = (Player) (Object) this;
		if (BeginningUntouchable.applies(self, self.level()) && !BeginningUntouchable.mayUseOnBlocks(stack)) {
			cir.setReturnValue(false);
		}
	}
}
