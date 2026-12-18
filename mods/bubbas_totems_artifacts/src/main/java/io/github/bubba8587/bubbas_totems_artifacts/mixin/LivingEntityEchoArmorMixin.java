// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoArmor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Echo Armour: the wearer's knockback from a hit, vanilla's plus the set's share. */
@Mixin(LivingEntity.class)
abstract class LivingEntityEchoArmorMixin {
	@WrapOperation(method = "dealDefaultKnockback",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDDLnet/minecraft/world/damagesource/DamageSource;F)V"))
	private void bta$echoArmorKnockback(LivingEntity self, double power, double xd, double zd, DamageSource source, float damage, Operation<Void> original) {
		original.call(self, EchoArmor.knockback(self, source, power), xd, zd, source, damage);
	}
}
