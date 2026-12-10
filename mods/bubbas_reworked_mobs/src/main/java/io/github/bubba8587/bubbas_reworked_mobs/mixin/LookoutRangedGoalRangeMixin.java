// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Watchtower lookouts on vanilla's plain ranged goal (Frostbites) pace their throws for tower range (specs/monster-camps/minds.md). */
@Mixin(RangedAttackGoal.class)
abstract class LookoutRangedGoalRangeMixin {
	@Shadow
	@Final
	private Mob mob;

	@Shadow
	@Final
	@Mutable
	private float attackRadius;

	@Shadow
	@Final
	@Mutable
	private float attackRadiusSqr;

	@Inject(method = "tick", at = @At("HEAD"))
	private void brm$lookoutRange(CallbackInfo ci) {
		if (this.mob.entityTags().contains(CampTuning.LOOKOUT_TAG) && this.attackRadius < CampTuning.LOOKOUT_RANGE) {
			this.attackRadius = (float) CampTuning.LOOKOUT_RANGE;
			this.attackRadiusSqr = this.attackRadius * this.attackRadius;
		}
	}
}
