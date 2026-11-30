// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.bogged.BoggedLurk;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drives the lurking bogged once a server tick, after its goals (specs/undead/variants.md). */
@Mixin(Mob.class)
abstract class BoggedLurkMixin {
	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void brm$boggedLurk(ServerLevel level, CallbackInfo ci) {
		if ((Object) this instanceof Bogged bogged) {
			BoggedLurk.tick(level, bogged);
		}
	}
}
