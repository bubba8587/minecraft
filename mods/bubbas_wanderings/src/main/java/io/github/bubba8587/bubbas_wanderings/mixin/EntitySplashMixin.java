// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.Holder;
import net.minecraft.world.level.material.FluidIds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lily pad dives: a server player entering water, with the fall distance water is about to clear. */
@Mixin(Entity.class)
public abstract class EntitySplashMixin {
	@Shadow
	public double fallDistance;

	@Inject(method = "onEnterFluid", at = @At("HEAD"))
	private void bubbas$diveCheck(Holder<Fluid> fluid, CallbackInfo ci) {
		if (fluid.is(FluidIds.WATER) && (Object) this instanceof ServerPlayer player) {
			Sites.playerSplashed(player, this.fallDistance);
		}
	}
}
