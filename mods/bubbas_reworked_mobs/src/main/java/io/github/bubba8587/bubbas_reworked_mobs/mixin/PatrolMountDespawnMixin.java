// dte:B15,B17,B21,C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Camp patrol mounts despawn far away, like their riders, unless claimed by a player. */
@Mixin(Animal.class)
abstract class PatrolMountDespawnMixin {
	@Inject(method = "removeWhenFarAway", at = @At("HEAD"), cancellable = true)
	private void brm$patrolMountsDespawn(double distSqr, CallbackInfoReturnable<Boolean> cir) {
		Animal animal = (Animal) (Object) this;
		if (animal.entityTags().contains(CampTuning.PATROL_MOUNT_TAG) && !animal.isLeashed()
				&& !(animal instanceof AbstractHorse horse && (horse.isTamed() || horse.isSaddled()))) {
			cir.setReturnValue(true);
		}
	}
}
