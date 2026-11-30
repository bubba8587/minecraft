// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.factory.Fabricators;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.warden.Digging;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Fabricator's Warden digs home, not away (specs/mob-factory/running.md "The Warden"). */
@Mixin(Digging.class)
abstract class WardenDigHomeMixin {
	@Inject(method = "stop(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/warden/Warden;J)V", at = @At("HEAD"), cancellable = true)
	private void brm$digHome(ServerLevel level, Warden body, long timestamp, CallbackInfo ci) {
		if (body.getRemovalReason() == null && Fabricators.digHome(level, body)) {
			ci.cancel();
		}
	}
}
