// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.rope.HangingRopeBlock;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeSwingPhysics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player swinging on a rope passes through other hanging ropes without catching on them. */
@Mixin(LivingEntity.class)
abstract class LivingEntityRopeClimbMixin {
	@Inject(method = "onClimbable", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$swingThroughRopes(CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Player player && RopeSwingPhysics.activeSwing(player) != null
				&& player.getInBlockState().getBlock() instanceof HangingRopeBlock) {
			cir.setReturnValue(false);
		}
	}
}
