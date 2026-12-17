// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.creeper;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Creeper;

/** The hiss: vanilla's swell for the mind's HISS state, in SwellGoal's slot (specs/creepers/senses-and-fuse.md). */
public final class CreeperFuseGoal extends Goal implements io.github.bubba8587.bubbas_reworked_mobs.undead.FireWard.MindAtWork {
	/** Whoever lit it is still there to defuse it: alive, in the level, not a spectator. */
	private static final TargetingConditions STILL_THERE = TargetingConditions.forNonCombat().ignoreLineOfSight().ignoreInvisibilityTesting();

	private final Creeper creeper;

	public CreeperFuseGoal(Creeper creeper) {
		this.creeper = creeper;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	private CreeperMind mind() {
		return CreeperAccess.mind(creeper);
	}

	@Override
	public boolean canUse() {
		return CreeperMind.active(creeper) && mind().isFusing();
	}

	@Override
	public boolean atWork() {
		return canUse();
	}

	@Override
	public void start() {
		creeper.getNavigation().stop();
	}

	/** Interrupted mid-hiss: the swell runs back down until the goal is back to tend it. */
	@Override
	public void stop() {
		creeper.setSwellDir(-1);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		CreeperMind mind = mind();
		LivingEntity target = mind.startler();
		String calm = calmsDown(target, mind.wasHitDuringFuse());
		if (calm != null) {
			mind.defuse(calm);
			return;
		}
		creeper.setSwellDir(1);
		if (target != null) {
			creeper.getLookControl().setLookAt(target, 30.0F, 30.0F);
		}
	}

	/** Why the hiss calms down (C1), or null if it doesn't: vanilla SwellGoal's exits always, sneaking only if not hit since it began. */
	private String calmsDown(LivingEntity target, boolean hit) {
		if (target == null || target.isRemoved() || !(creeper.level() instanceof ServerLevel level) || !STILL_THERE.test(level, creeper, target)) {
			return "whoever lit it is gone";
		}
		if (creeper.distanceToSqr(target) > CreeperTuning.DEFUSE_RANGE * CreeperTuning.DEFUSE_RANGE) {
			return target.getName().getString() + " is out of range";
		}
		if (!creeper.getSensing().hasLineOfSight(target)) {
			return target.getName().getString() + " is out of sight";
		}
		if (!hit && target.isShiftKeyDown()) {
			if (target instanceof net.minecraft.server.level.ServerPlayer player) {
				io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(player, "creeper_defused");
			}
			return target.getName().getString() + " sneaks";
		}
		return null;
	}
}
