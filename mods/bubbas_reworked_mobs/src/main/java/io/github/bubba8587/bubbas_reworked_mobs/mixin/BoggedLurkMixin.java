// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.bogged.BoggedLurk;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Drives the lurking bogged once a server tick and suppresses targeting while hiding (specs/undead/variants.md). */
@Mixin(Mob.class)
abstract class BoggedLurkMixin {
	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void brm$boggedLurk(ServerLevel level, CallbackInfo ci) {
		if ((Object) this instanceof Bogged bogged) {
			BoggedLurk.tick(level, bogged);
		}
	}

	@Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
	private void brm$boggedCanAttack(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Bogged bogged && !BoggedLurk.mayTarget(bogged)) {
			cir.setReturnValue(false);
		}
	}
}
