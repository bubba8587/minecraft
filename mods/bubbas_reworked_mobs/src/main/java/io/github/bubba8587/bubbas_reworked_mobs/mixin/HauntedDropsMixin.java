// dte:C1,B22
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A haunted camp's ghostly member drops nothing: no loot, no gear, no experience. */
@Mixin(LivingEntity.class)
abstract class HauntedDropsMixin {
	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void brm$hauntedDropNothing(ServerLevel level, DamageSource source, CallbackInfo ci) {
		if (CampHaunting.isHaunted((LivingEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
