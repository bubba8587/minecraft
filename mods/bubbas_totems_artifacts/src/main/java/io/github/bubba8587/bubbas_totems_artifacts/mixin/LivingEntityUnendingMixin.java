// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TotemOfUnendingItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Totem of Unending fatal-blow rescue. */
@Mixin(LivingEntity.class)
abstract class LivingEntityUnendingMixin {
	@WrapOperation(method = "hurtServer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;checkTotemDeathProtection(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
	private boolean bta$unendingSave(LivingEntity entity, DamageSource killingDamage, Operation<Boolean> original) {
		return original.call(entity, killingDamage)
				|| (entity instanceof ServerPlayer player && TotemOfUnendingItem.trySaveFromDeath(player, killingDamage));
	}
}
