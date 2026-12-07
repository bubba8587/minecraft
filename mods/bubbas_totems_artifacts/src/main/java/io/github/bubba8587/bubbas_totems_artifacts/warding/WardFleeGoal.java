// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import java.util.EnumSet;

import io.github.bubba8587.bubbas_totems_artifacts.mixin.BrainAccessor;
import io.github.bubba8587.bubbas_totems_artifacts.mixin.MobAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Vanilla's flee behavior. */
public final class WardFleeGoal extends Goal {
	/** Outranks every goal a mob registers, a mind's own priority-0 goals included. */
	public static final int PRIORITY = -1;

	private final PathfinderMob mob;
	private @Nullable Entity scarer;
	private long scaredUntil;
	private @Nullable WardShape ward;
	private long leaveUntil;
	private long trappedUntil;
	private @Nullable Path path;

	private WardFleeGoal(PathfinderMob mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	/** This mob's flee goal, added to its goals the first time. */
	public static WardFleeGoal of(PathfinderMob mob) {
		WardFleeGoal goal = find(mob);
		if (goal == null) {
			goal = new WardFleeGoal(mob);
			((MobAccessor) mob).bta$goalSelector().addGoal(PRIORITY, goal);
		}
		return goal;
	}

	/** This mob's flee goal among its own goals, or null before the first scare. */
	private static @Nullable WardFleeGoal find(PathfinderMob mob) {
		GoalSelector selector = ((MobAccessor) mob).bta$goalSelector();
		for (WrappedGoal wrapped : selector.getAvailableGoals()) {
			if (wrapped.getGoal() instanceof WardFleeGoal goal) {
				return goal;
			}
		}
		return null;
	}

	/** Whether goals move the mob (zombies, skeletons, creepers, spiders, endermen, the Boss Piglin...): it has goals and no brain behaviours. */
	public static boolean isGoalDriven(PathfinderMob mob) {
		return find(mob) != null || !isBrainDriven(mob) && !((MobAccessor) mob).bta$goalSelector().getAvailableGoals().isEmpty();
	}

	/** Whether vanilla's Brain moves the mob (piglins, hoglins, wardens, breezes...): its brain has behaviours. */
	public static boolean isBrainDriven(Mob mob) {
		return !((BrainAccessor) mob.getBrain()).bta$behaviorsByPriority().isEmpty();
	}

	/** Whether this mob is fleeing a totem holder right now (for tests). */
	public static boolean isScared(PathfinderMob mob) {
		WardFleeGoal goal = find(mob);
		return goal != null && goal.scarer != null && mob.level().getGameTime() < goal.scaredUntil;
	}

	/** Run from scarer until until (game time). */
	public void scare(Entity scarer, long until) {
		this.scarer = scarer;
		this.scaredUntil = until;
	}

	/** Walk out of area until until (game time). */
	public void leave(WardShape area, long until) {
		this.ward = area;
		this.leaveUntil = until;
	}

	private long now() {
		return mob.level().getGameTime();
	}

	private boolean scared() {
		return scarer != null && scarer.isAlive() && now() < scaredUntil
				&& mob.distanceToSqr(scarer) < WardingTuning.FLEE_KEEP_AWAY * WardingTuning.FLEE_KEEP_AWAY;
	}

	private boolean leaving() {
		return ward != null && now() < leaveUntil && now() >= trappedUntil && ward.contains(mob.position());
	}

	/** Inside a ward with no way out (an enclosed room under a beacon pair). */
	public static boolean isTrapped(PathfinderMob mob) {
		WardFleeGoal goal = find(mob);
		return goal != null && mob.level().getGameTime() < goal.trappedUntil;
	}

	@Override
	public boolean canUse() {
		Vec3 pos = null;
		if (scared()) {
			pos = fleeTarget();
		}
		if (pos == null && leaving()) {
			Path out = wayOut();
			if (out == null) {
				if (canPlan()) {
					trappedUntil = now() + WardingTuning.TRAPPED_RECHECK_TICKS;
				}
				return false;
			}
			path = out;
			return true;
		}
		if (pos == null) {
			return false;
		}
		path = mob.getNavigation().createPath(pos.x, pos.y, pos.z, 0);
		return path != null;
	}

	/** Whether a walk can start where it is: its body clear of blocks, and ground navigation only from the ground, a liquid or a ride. */
	private boolean canPlan() {
		boolean placed = !(mob.getNavigation() instanceof GroundPathNavigation) || mob.onGround() || mob.isInLiquid() || mob.isPassenger();
		return placed && mob.level().noCollision(mob, mob.getBoundingBox().deflate(0.01));
	}

	/**
	 * A path that ends outside the ward, or null: straight out through each side, nearest first, then a few vanilla
	 * positions toward the nearest side.
	 */
	private @Nullable Path wayOut() {
		Vec3 from = mob.position();
		Vec3[] sides = { WardShape.AXES[0], WardShape.AXES[1], WardShape.AXES[2], WardShape.AXES[3] };
		java.util.Arrays.sort(sides, java.util.Comparator.comparingDouble(side -> ward.depth(from, side)));
		for (Vec3 side : sides) {
			Vec3 exit = from.add(side.scale(ward.depth(from, side) + 3.0));
			Path out = mob.getNavigation().createPath(exit.x, exit.y, exit.z, 1);
			if (endsOutside(out)) {
				return out;
			}
		}
		Vec3 exit = exitPoint(ward, from);
		for (int i = 0; i < WardingTuning.FLEE_TRIES; i++) {
			Vec3 pos = DefaultRandomPos.getPosTowards(mob, 16, 7, exit, Math.PI / 2);
			Path out = pos == null ? null : mob.getNavigation().createPath(pos.x, pos.y, pos.z, 0);
			if (endsOutside(out)) {
				return out;
			}
		}
		return null;
	}

	private boolean endsOutside(@Nullable Path path) {
		Node end = path == null ? null : path.getEndNode();
		return end != null && !ward.contains(end.x + 0.5, end.y + 0.5, end.z + 0.5);
	}

	/** The farthest from the scarer of a few vanilla flee positions, or null if none gets farther away. */
	private @Nullable Vec3 fleeTarget() {
		Vec3 best = null;
		double bestDistance = scarer.distanceToSqr(mob);
		for (int i = 0; i < WardingTuning.FLEE_TRIES; i++) {
			Vec3 pos = DefaultRandomPos.getPosAway(mob, 16, 7, scarer.position());
			if (pos != null && scarer.distanceToSqr(pos) > bestDistance) {
				best = pos;
				bestDistance = scarer.distanceToSqr(pos);
			}
		}
		return best;
	}

	@Override
	public boolean canContinueToUse() {
		return !mob.getNavigation().isDone() && (scared() || leaving());
	}

	@Override
	public void start() {
		mob.getNavigation().moveTo(path, WardingTuning.FLEE_WALK_SPEED);
	}

	@Override
	public void stop() {
		path = null;
	}

	@Override
	public void tick() {
		boolean close = scarer != null && scared() && mob.distanceToSqr(scarer) < 49.0;
		mob.getNavigation().setSpeedModifier(close ? WardingTuning.FLEE_SPRINT_SPEED : WardingTuning.FLEE_WALK_SPEED);
	}

	/** A point a few blocks outside the shape through its nearest side (walking mobs leave sideways, never up or down). */
	static Vec3 exitPoint(WardShape shape, Vec3 from) {
		Vec3 out = shape.exitNormal(from, false);
		return from.add(out.scale(shape.depth(from, out) + 3.0));
	}
}
