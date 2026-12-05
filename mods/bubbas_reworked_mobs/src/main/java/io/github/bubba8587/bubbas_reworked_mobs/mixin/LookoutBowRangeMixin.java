// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Watchtower bow lookouts engage from tower height (specs/monster-camps/minds.md). */
@Mixin(RangedBowAttackGoal.class)
abstract class LookoutBowRangeMixin<T extends Monster & RangedAttackMob> {
	@Shadow
	@Final
	private T mob;

	@Shadow
	@Final
	@Mutable
	private float attackRadiusSqr;

	@Inject(method = "tick", at = @At("HEAD"))
	private void brm$lookoutBowRange(CallbackInfo ci) {
		if (this.mob.entityTags().contains(CampTuning.LOOKOUT_TAG)) {
			float rangeSqr = (float) (CampTuning.LOOKOUT_RANGE * CampTuning.LOOKOUT_RANGE);
			if (this.attackRadiusSqr < rangeSqr) {
				this.attackRadiusSqr = rangeSqr;
			}
		}
	}
}
