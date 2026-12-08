// dte:B15,B17,B21,C1
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Every;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A camp patrol on the move, vanilla's long-distance patrol logic for our mobs (specs/monster-camps/patrols.md). */
public final class CampPatrolGoal extends Goal {
	public enum State {
		PATROLLING, STUCK, ALONE
	}

	/** Each patrol member's current target (goals aren't saved; a reloaded leader picks a new one). */
	private static final Map<Mob, BlockPos> TARGETS = Collections.synchronizedMap(new WeakHashMap<>());

	private final Mob mob;
	private final String patrol;
	private final Phases<State> phases;
	private final Every regroupScan;

	public CampPatrolGoal(Mob mob, String patrol) {
		this.mob = mob;
		this.patrol = patrol;
		this.phases = Phases.of("camp patrol", State.class)
				.openEnded(State.PATROLLING, "on patrol: each step ends when vanilla's navigation arrives or gives up; a failed step goes STUCK, no companion goes ALONE")
				.limit(State.STUCK, CampTuning.PATROL_STUCK_COOLDOWN, State.PATROLLING)
				.limit(State.ALONE, CampTuning.PATROL_ALONE_TICKS, State.PATROLLING)
				.start(State.PATROLLING)
				.track(mob);
		this.regroupScan = new Every(CampTuning.PATROL_REGROUP_SCAN, new SplittableRandom(mob.getRandom().nextLong()));
		setFlags(EnumSet.of(Goal.Flag.MOVE));
	}

	/** Once per mob tick (mixin/CampMemberMixin), whether or not the goal runs. */
	public void tickMind() {
		phases.tick();
	}

	public State state() {
		return phases.state();
	}

	/** The patrol tag ({@code PATROL_TAG:<camp id>}) a mob carries, or null. */
	public static @Nullable String patrolOf(Mob mob) {
		for (String tag : mob.entityTags()) {
			if (tag.startsWith(CampTuning.PATROL_TAG + ":")) {
				return tag;
			}
		}
		return null;
	}

	/** Gives a patrol member its target. */
	public static void setTarget(Mob mob, BlockPos target) {
		TARGETS.put(mob, target.immutable());
	}

	public static @Nullable BlockPos target(Mob mob) {
		return TARGETS.get(mob);
	}

	private boolean leader() {
		return mob.entityTags().contains(CampTuning.PATROL_LEADER_TAG);
	}

	@Override
	public boolean canUse() {
		if (!phases.is(State.PATROLLING) || mob.getTarget() != null || mob.hasControllingPassenger()) {
			return false;
		}
		if (leader() && target(mob) == null) {
			newTarget();
		} else if (!leader() && target(mob) == null && regroupScan.due(mob.level().getGameTime())) {
			regroup();
		}
		return target(mob) != null;
	}

	@Override
	public void tick() {
		PathNavigation navigation = mob.getNavigation();
		// Walking, or can't path yet (not on the ground, in water or riding).
		if (!navigation.isDone() || !mob.onGround() && !mob.isInLiquid() && !mob.isPassenger()) {
			return;
		}
		boolean leader = leader();
		List<Mob> companions = companions();
		BlockPos target = target(mob);
		if (companions.isEmpty()) {
			phases.go(State.ALONE, "no companion within " + (int) CampTuning.PATROL_COMPANION_RANGE);
			return;
		}
		if (target == null) {
			return;
		}
		if (leader && target.closerToCenterThan(mob.position(), CampTuning.PATROL_ARRIVE)) {
			newTarget();
			return;
		}
		// A follower: to the leader's step itself, then waits for the next one.
		if (!leader) {
			if (target.closerToCenterThan(mob.position(), CampTuning.PATROL_FOLLOWER_ARRIVE)) {
				TARGETS.remove(mob);
			} else if (!navigation.moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, CampTuning.PATROL_SPEED)) {
				stuck("no path to the leader's step");
			}
			return;
		}
		// Vanilla's step: aim a little to the side of the target, a step at a time.
		Vec3 longTarget = Vec3.atBottomCenterOf(target);
		Vec3 self = mob.position();
		longTarget = self.subtract(longTarget).yRot(90.0F).scale(0.4).add(longTarget);
		Vec3 step = null;
		if (mob instanceof PathfinderMob walker) {
			step = LandRandomPos.getPosTowards(walker, (int) CampTuning.PATROL_STEP, CampTuning.PATROL_OVERHANG, longTarget);
			if (step == null) {
				step = LandRandomPos.getPosTowards(walker, (int) CampTuning.PATROL_STEP, CampTuning.PATROL_OVERHANG, Vec3.atBottomCenterOf(target));
			}
		}
		if (step == null) {
			stuck("no step toward its target");
			return;
		}
		BlockPos pathTarget = BlockPos.containing(step);
		double speed = CampTuning.PATROL_LEADER_SPEED;
		if (!navigation.moveTo(pathTarget.getX(), pathTarget.getY(), pathTarget.getZ(), speed)
				&& !navigation.moveTo(target.getX(), mob.getBlockY(), target.getZ(), speed)) {
			stuck("no path to its step");
		} else {
			for (Mob companion : companions) {
				setTarget(companion, pathTarget);
			}
		}
	}

	/** The leader's next target: a leg off, pulled back toward the camp when it would leave the territory. */
	private void newTarget() {
		// Vanilla's patrol target (PatrollingMonster.findPatrolTarget): a random offset in a square, here at least a leg's minimum off.
		RandomSource random = mob.getRandom();
		int max = CampTuning.PATROL_LEG_MAX;
		int ox = -max + random.nextInt(2 * max + 1);
		int oz = -max + random.nextInt(2 * max + 1);
		double length = Math.sqrt(ox * ox + oz * oz);
		if (length < CampTuning.PATROL_LEG_MIN) {
			ox = length == 0.0 ? CampTuning.PATROL_LEG_MIN : (int) Math.round(ox / length * CampTuning.PATROL_LEG_MIN);
			oz = length == 0.0 ? 0 : (int) Math.round(oz / length * CampTuning.PATROL_LEG_MIN);
		}
		BlockPos next = mob.blockPosition().offset(ox, 0, oz);
		BlockPos centre = CampPatrols.campCentre(mob);
		if (centre != null) {
			double dx = next.getX() - centre.getX();
			double dz = next.getZ() - centre.getZ();
			double far = Math.sqrt(dx * dx + dz * dz);
			double reach = CampTuning.PATROL_TERRITORY - CampTuning.PATROL_LEG_MIN;
			if (far > reach) {
				next = new BlockPos(centre.getX() + (int) (dx / far * reach), next.getY(), centre.getZ() + (int) (dz / far * reach));
			}
		}
		setTarget(mob, next);
	}

	private List<Mob> companions() {
		return mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(CampTuning.PATROL_COMPANION_RANGE),
				other -> other != mob && other.isAlive() && other.entityTags().contains(patrol));
	}

	/** Regroup: a follower with no step that has drifted from its leader walks back to it. */
	private void regroup() {
		Mob nearest = null;
		double best = Double.MAX_VALUE;
		for (Mob other : mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(CampTuning.PATROL_REGROUP_RANGE),
				o -> o != mob && o.isAlive() && o.entityTags().contains(patrol) && o.entityTags().contains(CampTuning.PATROL_LEADER_TAG))) {
			double d = other.distanceToSqr(mob);
			if (d < best) {
				best = d;
				nearest = other;
			}
		}
		if (nearest != null && best > CampTuning.PATROL_REGROUP_DISTANCE * CampTuning.PATROL_REGROUP_DISTANCE) {
			setTarget(mob, nearest.blockPosition());
		}
	}

	/** Vanilla's stuck branch: a random step, then a wait. */
	private void stuck(String reason) {
		moveRandomly();
		phases.go(State.STUCK, reason);
	}

	private void moveRandomly() {
		Vec3 to = mob instanceof PathfinderMob walker ? LandRandomPos.getPos(walker, 8, CampTuning.PATROL_OVERHANG) : null;
		if (to != null) {
			mob.getNavigation().moveTo(to.x, to.y, to.z, CampTuning.PATROL_SPEED);
		}
	}
}
