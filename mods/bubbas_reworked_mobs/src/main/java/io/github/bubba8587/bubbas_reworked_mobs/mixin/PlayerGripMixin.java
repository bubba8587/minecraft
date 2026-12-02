// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sneaking doesn't get a held player off their {@link io.github.bubba8587.bubbas_reworked_mobs.grip.Gripper}
 * (specs/drowned/README.md "Why the victim rides").
 */
@Mixin(Player.class)
abstract class PlayerGripMixin {
	@Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
	private void brm$heldByDrowned(CallbackInfoReturnable<Boolean> cir) {
		if (((Player) (Object) this).getVehicle() instanceof Drowned
				|| ((Player) (Object) this).getVehicle() instanceof io.github.bubba8587.bubbas_reworked_mobs.grip.Gripper) {
			cir.setReturnValue(false);
		}
	}
}
