// dte:B15
package io.github.bubba8587.bubbas_wanderings.mixin;

import io.github.bubba8587.bubbas_wanderings.wanderer.WandererCompanions;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A wanderer's companion animals count down their stay every AI step, where trader llamas count theirs. */
@Mixin(Mob.class)
abstract class CompanionStayMixin {
	@Inject(method = "aiStep", at = @At("TAIL"))
	private void bubbas$companionStay(CallbackInfo ci) {
		WandererCompanions.tick((Mob) (Object) this);
	}
}
