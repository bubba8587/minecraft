// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.ApparitionSpawner;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TotemOfUnendingItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Totem of Unending fatal-blow rescue and Apparition zero-drop guard. */
@Mixin(LivingEntity.class)
abstract class LivingEntityUnendingMixin {
	@Inject(method = "checkTotemDeathProtection", at = @At("RETURN"), cancellable = true)
	private void bta$unendingSave(DamageSource killingDamage, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue() && (Object) this instanceof ServerPlayer player && TotemOfUnendingItem.trySaveFromDeath(player, killingDamage)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void bta$apparitionDropNothing(ServerLevel level, DamageSource source, CallbackInfo ci) {
		if (ApparitionSpawner.isApparition((LivingEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
