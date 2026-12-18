// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TotemOfUnendingItem;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A dropped Totem of Unending falling out of the world goes back to its pedestal instead of vanishing. */
@Mixin(Entity.class)
abstract class EntityBelowWorldUnendingMixin {
	@Inject(method = "onBelowWorld", at = @At("HEAD"), cancellable = true)
	private void bta$unendingReturns(CallbackInfo ci) {
		if (TotemOfUnendingItem.returnFromVoid((Entity) (Object) this)) {
			ci.cancel();
		}
	}
}
