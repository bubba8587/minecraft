// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.world.entity.monster.zombie.RangedZombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Watchtower Frostbite lookouts throw from tower height (specs/monster-camps/minds.md). */
@Mixin(RangedZombie.class)
abstract class LookoutThrowRangeMixin {
	@ModifyExpressionValue(method = "shouldDoRangedAttack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/monster/zombie/RangedZombie;getMaxRangedAttackDistance()F"))
	private float brm$lookoutThrowRange(float range) {
		if (((RangedZombie) (Object) this).entityTags().contains(CampTuning.LOOKOUT_TAG)) {
			return Math.max(range, (float) CampTuning.LOOKOUT_RANGE);
		}
		return range;
	}
}
