// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningUntouchable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nothing is spawned in The Beginning but its own (Echoes, wild Glimmers): no hatched chickens, endermites, boats or minecarts. */
@Mixin(ServerLevel.class)
abstract class ServerLevelBeginningSpawnMixin {
	@Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
	private void bta$nothingSpawns(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (BeginningUntouchable.refusesSpawn((ServerLevel) (Object) this, entity)) {
			cir.setReturnValue(false);
		}
	}
}
