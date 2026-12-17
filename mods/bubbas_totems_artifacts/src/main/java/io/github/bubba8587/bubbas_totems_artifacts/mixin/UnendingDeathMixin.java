// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.unending.Apparitions;
import io.github.bubba8587.bubbas_totems_artifacts.unending.Unending;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Totem of Unending death-blink into The Beginning and zero-drop Apparition dissolution. */
@Mixin(LivingEntity.class)
abstract class UnendingDeathMixin {
	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void bta$unendingSave(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
			if (Unending.trySaveToBeginning(level, player)) {
				cir.setReturnValue(true);
			}
		}
	}

	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void bta$apparitionNoLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (Apparitions.isApparition(self)) {
			Apparitions.onDeathDissolve(level, self);
			ci.cancel();
		}
	}

	@Inject(method = "dropExperience", at = @At("HEAD"), cancellable = true)
	private void bta$apparitionNoXp(ServerLevel level, @Nullable Entity killer, CallbackInfo ci) {
		if (Apparitions.isApparition((LivingEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
