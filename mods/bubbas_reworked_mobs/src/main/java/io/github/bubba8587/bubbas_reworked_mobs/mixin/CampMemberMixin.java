// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPatrolGoal;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPosts;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSunGoals;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Camp members' sun goals (camp/CampSunGoals, once per mob), their posts' areas as their home (camp/CampPosts), their
 * mind (camp/CampMemberMind), and the patrol goal for camp patrols.
 */
@Mixin(Mob.class)
abstract class CampMemberMixin implements CampPosts.Holder, CampMemberMind.Holder {
	private static final Set<Mob> BRM$SHADE_GOALS = Collections.newSetFromMap(new WeakHashMap<>());

	@Shadow
	@Final
	protected GoalSelector goalSelector;

	@Shadow
	public abstract boolean hasHome();

	@Unique
	private CampPosts.@Nullable Area brm$area;
	@Unique
	private boolean brm$areaResolved;
	@Unique
	private @Nullable CampMemberMind brm$mind;
	@Unique
	private @Nullable CampPatrolGoal brm$patrol;

	@Override
	public @Nullable CampMemberMind brm$mind() {
		return brm$mind;
	}

	@Override
	public CampPosts.@Nullable Area brm$area() {
		return brm$area;
	}

	@Override
	public void brm$setArea(CampPosts.@Nullable Area area) {
		brm$area = area;
		brm$areaResolved = true;
	}

	@Inject(method = "isWithinHome(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
	private void brm$postAreaPos(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (brm$area != null && hasHome()) {
			cir.setReturnValue(brm$mind != null && brm$mind.holding() ? brm$area.walks(pos) : brm$area.sees(pos));
		}
	}

	@Inject(method = "isWithinHome(Lnet/minecraft/world/phys/Vec3;)Z", at = @At("HEAD"), cancellable = true)
	private void brm$postAreaVec(Vec3 pos, CallbackInfoReturnable<Boolean> cir) {
		if (brm$area != null && hasHome()) {
			BlockPos at = BlockPos.containing(pos);
			cir.setReturnValue(brm$mind != null && brm$mind.holding() ? brm$area.walks(at) : brm$area.sees(at));
		}
	}

	@Inject(method = "canAttack", at = @At("HEAD"), cancellable = true)
	private void brm$campTargets(net.minecraft.world.entity.LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		if (brm$mind != null && !brm$mind.mayTarget(target)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void brm$campMemberAi(ServerLevel level, CallbackInfo ci) {
		Mob mob = (Mob) (Object) this;
		if (mob.hasHome() && mob.entityTags().contains(CampTuning.CAMP_TAG)) {
			if (!brm$areaResolved) {
				brm$setArea(CampPosts.resolve(level, mob));
			}
			if (brm$mind == null) {
				brm$mind = new CampMemberMind(mob);
			}
			brm$mind.tick(level, brm$area);
		}
		if (mob instanceof PathfinderMob pathfinder && CampSunGoals.applies(mob) && BRM$SHADE_GOALS.add(mob)) {
			CampSunGoals.install(pathfinder, goalSelector);
		}
		// Camp patrols: the patrol goal, once, and its mind's clock.
		if (brm$patrol == null && mob.entityTags().contains(CampTuning.PATROL_TAG)) {
			String patrol = CampPatrolGoal.patrolOf(mob);
			if (patrol != null) {
				brm$patrol = new CampPatrolGoal(mob, patrol);
				goalSelector.addGoal(4, brm$patrol);
			}
		}
		if (brm$patrol != null) {
			brm$patrol.tickMind();
		}
	}

	@Inject(method = "customServerAiStep", at = @At("TAIL"))
	private void brm$campMemberAfterGoals(ServerLevel level, CallbackInfo ci) {
		if (brm$mind != null) {
			brm$mind.afterGoals();
		}
	}
}
