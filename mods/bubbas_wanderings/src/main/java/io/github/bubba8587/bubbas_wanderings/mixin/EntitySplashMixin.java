// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lily pad dives: a server player entering water, with the fall distance vanilla is about to clear. */
@Mixin(Entity.class)
public abstract class EntitySplashMixin {
	@Shadow
	protected boolean wasTouchingWater;
	@Shadow
	protected boolean firstTick;
	@Shadow
	public double fallDistance;

	@Inject(method = "updateFluidInteraction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;resetFallDistance()V"))
	private void bubbas$diveCheck(CallbackInfoReturnable<Boolean> cir) {
		if (!this.wasTouchingWater && !this.firstTick && (Object) this instanceof ServerPlayer player) {
			Sites.playerSplashed(player, this.fallDistance);
		}
	}
}
