// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorMobs;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stormie's climbing steps aside for deactivated and web-resting spiders (specs/spiders/stormies.md). After Stormie's
 * merge.
 */
@Mixin(value = Spider.class, priority = 1500)
abstract class StormieDeactivatedSpiderMixin {
	@Inject(method = "onTravel", at = @At("HEAD"), cancellable = true, remap = false)
	private void brm$limpWhenDeactivated(Vec3 relative, boolean pre, CallbackInfoReturnable<Boolean> cir) {
		if (FabricatorMobs.isDeactivated((Spider) (Object) this) || io.github.bubba8587.bubbas_reworked_mobs.spider.WebSettleGoal.resting((Spider) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
