// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulBurning;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Soulfire-burning zombie's punch passes on Soulfire, as a burning one passes on fire. */
@Mixin(Zombie.class)
abstract class ZombieSoulfireMixin {
	@WrapOperation(method = "doHurtTarget",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;igniteForSeconds(F)V"))
	private void bubbas_reworked_mobs$soulPunch(Entity target, float seconds, Operation<Void> original) {
		if (SoulBurning.isSoulBurning((Entity) (Object) this)) {
			SoulBurning.igniteForSeconds(target, seconds);
			return;
		}
		original.call(target, seconds);
	}
}
