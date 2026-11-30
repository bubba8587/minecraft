// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPosts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Camp floor guards and leaders: random walk spots stay on their floor (camp/CampPosts); only a chase goes past it. */
@Mixin(GoalUtils.class)
abstract class CampGuardStrollMixin {
	@Inject(method = "isRestricted(ZLnet/minecraft/world/entity/PathfinderMob;Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
	private static void brm$guardStrollsOnItsFloor(boolean restrict, PathfinderMob mob, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		CampPosts.Area area = ((CampPosts.Holder) mob).brm$area();
		if (restrict && area != null && area.floor >= 1) {
			cir.setReturnValue(!area.walks(pos));
		}
	}

	@Inject(method = "isRestricted(ZLnet/minecraft/world/entity/PathfinderMob;Lnet/minecraft/world/phys/Vec3;)Z", at = @At("HEAD"), cancellable = true)
	private static void brm$guardStrollsOnItsFloorVec(boolean restrict, PathfinderMob mob, Vec3 pos, CallbackInfoReturnable<Boolean> cir) {
		CampPosts.Area area = ((CampPosts.Holder) mob).brm$area();
		if (restrict && area != null && area.floor >= 1) {
			cir.setReturnValue(!area.walks(BlockPos.containing(pos)));
		}
	}
}
