// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;

/**
 * Camp members' sun goals (specs/monster-camps/shade.md "Sun AI"): vanilla's {@link RestrictSunGoal} and
 * {@link FleeSunGoal}, run only while the mob has no live target.
 */
public final class CampSunGoals {
	private CampSunGoals() {
	}

	/** Whether the mob gets the camp sun goals. */
	public static boolean applies(Mob mob) {
		return (mob instanceof Zombie || mob instanceof AbstractSkeleton) && mob.is(EntityTypeTags.BURN_IN_DAYLIGHT)
				&& mob.entityTags().contains(CampTuning.CAMP_TAG);
	}

	/** Swaps the vanilla sun goals (if any) for the camp ones. */
	public static void install(PathfinderMob mob, GoalSelector goals) {
		goals.removeAllGoals(goal -> goal.getClass() == RestrictSunGoal.class || goal.getClass() == FleeSunGoal.class);
		goals.addGoal(2, new Shelter(mob));
		goals.addGoal(3, new Flee(mob));
	}

	/** Whether the mob is fighting: it has a live target. */
	public static boolean fighting(Mob mob) {
		LivingEntity target = mob.getTarget();
		return target != null && target.isAlive();
	}

	/** Paths stop at the shade while idle. */
	public static final class Shelter extends RestrictSunGoal {
		private final PathfinderMob mob;

		public Shelter(PathfinderMob mob) {
			super(mob);
			this.mob = mob;
		}

		@Override
		public boolean canUse() {
			return !fighting(mob) && super.canUse();
		}
	}

	/** Runs for shade when burning and idle; a target cuts the run short. */
	public static final class Flee extends FleeSunGoal {
		public Flee(PathfinderMob mob) {
			super(mob, 1.0);
		}

		@Override
		public boolean canContinueToUse() {
			return !fighting(mob) && super.canContinueToUse();
		}
	}
}
