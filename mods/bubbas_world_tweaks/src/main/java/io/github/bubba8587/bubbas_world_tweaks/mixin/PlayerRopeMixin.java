// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.rope.RopeSwingPhysics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies inelastic pendulum rope-swing physics every tick on both sides. */
@Mixin(Player.class)
abstract class PlayerRopeMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void bubbas_world_tweaks$ropeSwing(CallbackInfo ci) {
		RopeSwingPhysics.tick((Player) (Object) this);
	}
}
