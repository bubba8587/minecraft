// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPosts;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Camp floor guards and leaders: cells of their own up tunnel above their feet are blocked (camp/CampPosts). */
@Mixin(WalkNodeEvaluator.class)
abstract class CampGuardClimbMixin {
	@Inject(method = "getPathTypeOfMob", at = @At("HEAD"), cancellable = true)
	private void brm$guardsNeverClimb(PathfindingContext context, int x, int y, int z, Mob mob, CallbackInfoReturnable<PathType> cir) {
		CampPosts.Area area = ((CampPosts.Holder) mob).brm$area();
		if (area != null && area.blocksClimb(x, y, z, mob.getBlockY())) {
			cir.setReturnValue(PathType.BLOCKED);
		}
	}
}
