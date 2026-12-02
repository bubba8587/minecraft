// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.client.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.spider.SilkCocoon;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Upright victims wrapped in a spider's cocoon hang head down (all living entity renderers, including villagers). */
@Mixin(LivingEntityRenderer.class)
abstract class CocoonVictimPoseMixin<T extends LivingEntity, S extends LivingEntityRenderState> {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"))
	private void brm$upsideDownInCocoon(T entity, S state, float partialTicks, CallbackInfo ci) {
		if (entity.getVehicle() instanceof SilkCocoon && !SilkCocoon.horizontal(entity)) {
			state.isUpsideDown = true;
		}
	}
}
