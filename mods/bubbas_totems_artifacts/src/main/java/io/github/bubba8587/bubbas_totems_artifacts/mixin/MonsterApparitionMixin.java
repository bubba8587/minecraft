// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.mixin;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.ApparitionSpawner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ensures Monster-based Apparitions report zero loot and zero XP drops. */
@Mixin(Monster.class)
abstract class MonsterApparitionMixin {
	@Inject(method = "shouldDropLoot", at = @At("HEAD"), cancellable = true)
	private void bta$apparitionNoLoot(ServerLevel level, CallbackInfoReturnable<Boolean> cir) {
		if (ApparitionSpawner.isApparition((LivingEntity) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "shouldDropExperience", at = @At("HEAD"), cancellable = true)
	private void bta$apparitionNoXp(CallbackInfoReturnable<Boolean> cir) {
		if (ApparitionSpawner.isApparition((LivingEntity) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
