// dte:A4
package io.github.bubba8587.shared.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Pathing to a place with can't-get-there memory (specs/mob-behavior.md rule 4): one path per try, a partial path only
 * while it gets closer, the last stretch from a full path's end walked straight, a pause after a failed try, and the
 * place skipped for a while once the tries run out.
 */
public final class Travel<K> {
	public enum Step {
		/** Following a path. */
		MOVING,
		/** A try failed; the next one comes after the pause. */
		WAITING,
		/** Out of tries: the place is skipped for a while. */
		GAVE_UP
	}

	/** A partial path is taken only if it ends at least this much closer (Manhattan blocks). */
	private static final float MIN_PROGRESS = 2.0F;
	/** Following a path but not reaching its next node for this long counts as a failed try (pressed against a wall). */
	private static final int STALL_TICKS = 40;
	/** A full path that ends this close to the target (horizontal, beyond its accuracy) is finished by walking straight. */
	private static final double FINISH_REACH = 1.0;
	/** ... and as close in height. */
	private static final double FINISH_HEIGHT = 1.5;

	private final Attempts<K> attempts;
	private final int pauseTicks;
	private boolean pathing;
	private boolean fullPath;
	private long nextTry;
	private int lastNode;
	private long nodeSince;
	private long finishingSince = -1;

	/** Gives up after {@code tries} failed tries in a row, pausing {@code pauseTicks} between them; skips the place for {@code forgetTicks}. */
	public Travel(int tries, int forgetTicks, int pauseTicks) {
		this.attempts = new Attempts<>(tries, forgetTicks);
		this.pauseTicks = pauseTicks;
	}

	/** Starts afresh toward a new place (the failure count stays until an arrival). */
	public void restart() {
		pathing = false;
		finishingSince = -1;
		nextTry = 0;
	}

	/** Starts toward a new place with tries of its own (a place picked afresh, not another try at the last one). */
	public void startNew() {
		attempts.succeed();
		pathing = false;
		finishingSince = -1;
		nextTry = 0;
	}

	public boolean skipped(K place, long now) {
		return attempts.skipped(place, now);
	}

	public void arrived() {
		attempts.succeed();
		pathing = false;
		finishingSince = -1;
	}

	/** A time limit ran out: skip the place now. */
	public void giveUp(K place, long now) {
		attempts.giveUp(place, now);
		pathing = false;
		finishingSince = -1;
	}

	public int failures() {
		return attempts.failures();
	}

	/** A try at the place failed for a reason of its own (someone standing in it); counts like a failed path. */
	public Step fail(K place, long now) {
		pathing = false;
		finishingSince = -1;
		return failTry(place, now);
	}

	/** Whether the pause after a failed try is still running. */
	public boolean pausing(long now) {
		return now < nextTry;
	}

	/** One tick toward {@code place} at {@code target}; call it only while the mob hasn't arrived. */
	public Step tick(Mob mob, K place, Vec3 target, double speed, long now) {
		return tick(mob, place, target, speed, now, 1);
	}

	/** Starts a try along a path the caller already made (it compared several); later tries make their own. */
	public void follow(Mob mob, Path path, double speed, long now) {
		mob.getNavigation().moveTo(path, speed);
		pathing = true;
		finishingSince = -1;
		fullPath = path.canReach();
		lastNode = path.getNextNodeIndex();
		nodeSince = now;
	}

	/** As above, with the path's accuracy: 0 ends in the target's own block, 1 next to it. */
	public Step tick(Mob mob, K place, Vec3 target, double speed, long now, int accuracy) {
		PathNavigation navigation = mob.getNavigation();
		if (pathing) {
			Path following = navigation.getPath();
			if (!navigation.isDone() && following != null) {
				if (following.getNextNodeIndex() != lastNode) {
					lastNode = following.getNextNodeIndex();
					nodeSince = now;
				} else if (now - nodeSince > STALL_TICKS) {
					navigation.stop();
					pathing = false;
					return failTry(place, now);
				}
				return Step.MOVING;
			}
			pathing = false;
			if (fullPath) {
				if (!nearEnd(mob, target, accuracy)) {
					return failTry(place, now);
				}
				finishingSince = now;
			}
		}
		if (finishingSince >= 0) {
			if (now - finishingSince > STALL_TICKS) {
				finishingSince = -1;
				return failTry(place, now);
			}
			mob.getMoveControl().setWantedPosition(target.x, target.y, target.z, speed);
			return Step.MOVING;
		}
		if (now < nextTry) {
			return Step.WAITING;
		}
		Path path = navigation.createPath(target.x, target.y, target.z, accuracy);
		BlockPos goal = BlockPos.containing(target);
		if (path == null || !path.canReach() && path.getDistToTarget() > mob.blockPosition().distManhattan(goal) - MIN_PROGRESS) {
			return failTry(place, now);
		}
		if (!navigation.moveTo(path, speed)) {
			return failTry(place, now);
		}
		pathing = true;
		fullPath = path.canReach();
		lastNode = path.getNextNodeIndex();
		nodeSince = now;
		return Step.MOVING;
	}

	/** At a full path's end, which stops up to {@code accuracy} blocks short plus the navigation's waypoint slack. */
	private static boolean nearEnd(Mob mob, Vec3 target, int accuracy) {
		double dx = target.x - mob.getX();
		double dz = target.z - mob.getZ();
		double reach = accuracy + FINISH_REACH;
		return dx * dx + dz * dz <= reach * reach && Math.abs(target.y - mob.getY()) < FINISH_HEIGHT;
	}

	private Step failTry(K place, long now) {
		nextTry = now + pauseTicks;
		if (attempts.fail(place, now)) {
			pathing = false;
			return Step.GAVE_UP;
		}
		return Step.WAITING;
	}
}
