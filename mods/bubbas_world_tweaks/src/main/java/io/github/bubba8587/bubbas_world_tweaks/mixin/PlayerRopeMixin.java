// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import io.github.bubba8587.bubbas_world_tweaks.HeldAloft;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherLead;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeSwingPhysics;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rope-swing and Tether Golem lead physics every tick on both sides; no gliding while holding a rope or carried on a Tether Golem's lead; no floating kick while held. */
@Mixin(Player.class)
abstract class PlayerRopeMixin extends LivingEntity {
	private PlayerRopeMixin(EntityType<? extends LivingEntity> type, Level level) {
		super(type, level);
	}

	@Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
	private void bubbas_world_tweaks$noGlidingOnARope(CallbackInfoReturnable<Boolean> cir) {
		if (RopeSwingPhysics.holdsRope((Player) (Object) this) || TetherLead.carrier((Player) (Object) this) != null) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void bubbas_world_tweaks$ropeSwing(CallbackInfo ci) {
		Player player = (Player) (Object) this;
		if (!player.canSimulateMovement()) {
			// Other players on this client move as the server says: no pendulum of our own fighting it
			return;
		}
		RopeSwingPhysics.tick(player, this.jumping);
		TetherLead.tick(player);
		if (!this.level().isClientSide() && (RopeSwingPhysics.holdsRope(player) || TetherLead.carrier(player) != null)) {
			HeldAloft.note(player);
		}
	}
}
