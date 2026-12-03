// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulBurning;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Soulfire-lit arrows inflict Soulfire burning on hit. */
@Mixin(AbstractArrow.class)
abstract class AbstractArrowSoulfireMixin {
	@WrapOperation(method = "onHitEntity",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;igniteForSeconds(F)V"))
	private void bubbas_reworked_mobs$soulfireArrow(Entity target, float seconds, Operation<Void> original) {
		if (SoulBurning.isSoulBurning((Entity) (Object) this)) {
			SoulBurning.igniteForSeconds(target, seconds);
			return;
		}
		original.call(target, seconds);
	}
}
