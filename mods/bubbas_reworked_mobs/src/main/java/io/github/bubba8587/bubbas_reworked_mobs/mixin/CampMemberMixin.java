// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPatrolGoal;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPosts;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSunGoals;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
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
 * Camp members' sun goals (camp/CampSunGoals, once per mob), their posts' areas as their home (camp/CampPosts), the
 * camp leash, and the patrol goal for camp patrols.
 */
@Mixin(Mob.class)
abstract class CampMemberMixin implements CampPosts.Holder {
	private static final Set<Mob> BRM$SHADE_GOALS = Collections.newSetFromMap(new WeakHashMap<>());

	@Shadow
	@Final
	protected GoalSelector goalSelector;

	@Shadow
	public abstract boolean hasHome();

	private static final Set<Mob> BRM$PATROL_GOALS = Collections.newSetFromMap(new WeakHashMap<>());

	/** Camp mobs walking home after a chase. */
	private static final Set<Mob> BRM$RETURNING = Collections.newSetFromMap(new WeakHashMap<>());

	@Unique
	private CampPosts.@Nullable Area brm$area;
	@Unique
	private boolean brm$areaResolved;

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
			cir.setReturnValue(brm$area.sees(pos));
		}
	}

	@Inject(method = "isWithinHome(Lnet/minecraft/world/phys/Vec3;)Z", at = @At("HEAD"), cancellable = true)
	private void brm$postAreaVec(Vec3 pos, CallbackInfoReturnable<Boolean> cir) {
		if (brm$area != null && hasHome()) {
			cir.setReturnValue(brm$area.sees(BlockPos.containing(pos)));
		}
	}

	@Inject(method = "customServerAiStep", at = @At("HEAD"))
	private void brm$campMemberAi(ServerLevel level, CallbackInfo ci) {
		Mob mob = (Mob) (Object) this;
		if (mob.hasHome() && mob.entityTags().contains(CampTuning.CAMP_TAG)) {
			if (!brm$areaResolved) {
				brm$setArea(CampPosts.resolve(level, mob));
			}
			if (brm$area != null && brm$area.floor >= 1) {
				brm$guard(mob, brm$area);
			} else {
				brm$leash(mob);
			}
		}
		if (mob instanceof PathfinderMob pathfinder && CampSunGoals.applies(mob) && BRM$SHADE_GOALS.add(mob)) {
			CampSunGoals.install(pathfinder, goalSelector);
		}
		// Camp patrols: the patrol goal, once.
		if (mob.entityTags().contains(CampTuning.PATROL_TAG) && !BRM$PATROL_GOALS.contains(mob)) {
			String patrol = CampPatrolGoal.patrolOf(mob);
			if (patrol != null) {
				BRM$PATROL_GOALS.add(mob);
				goalSelector.addGoal(4, new CampPatrolGoal(mob, patrol));
			}
		}
	}

	/** A floor guard (or the leader): drops a target out of its sight; with none, walks back into its walk area. */
	private static void brm$guard(Mob mob, CampPosts.Area area) {
		if (mob.tickCount % 10 != 0) {
			return;
		}
		LivingEntity target = mob.getTarget();
		if (target != null && !area.sees(target.blockPosition())) {
			mob.setTarget(null);
			mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
			target = null;
		}
		if (target == null && !area.walks(mob.blockPosition()) && (mob.tickCount % 20 == 0 || mob.getNavigation().isDone())) {
			mob.getNavigation().moveTo(area.spot.getX() + 0.5, area.spot.getY(), area.spot.getZ() + 0.5, 1.0);
		}
	}

	/** Camp leash (specs/monster-camps/README.md). */
	private static void brm$leash(Mob mob) {
		BlockPos home = mob.getHomePosition();
		double away = mob.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
		if (BRM$RETURNING.contains(mob)) {
			if (mob.isWithinHome()) {
				BRM$RETURNING.remove(mob);
				return;
			}
			mob.setTarget(null);
			mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET); // brain mobs
			if (mob.tickCount % 20 == 0 || mob.getNavigation().isDone()) {
				mob.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.1);
			}
		} else if (away > CampTuning.LEASH_RANGE * CampTuning.LEASH_RANGE && mob.tickCount % 10 == 0) {
			BRM$RETURNING.add(mob);
		}
	}
}
