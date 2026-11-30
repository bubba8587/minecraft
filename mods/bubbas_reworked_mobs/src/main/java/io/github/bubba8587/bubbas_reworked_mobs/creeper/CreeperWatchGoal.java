// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.creeper;

import java.util.EnumSet;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.sense.Gaze;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The nervous watcher (specs/creepers/README.md): holds a spot half behind cover where it can see what it watches and
 * stares; peekaboo; creeps to closer cover while not looked at; runs to farther cover when the player comes at it;
 * backs behind cover from a sneaking player; by day a watcher heads out of sight to leave; watching a player with no cover at all it
 * stacks its own pillar (mobGriefing on, {@link CreeperPillar}), else holds open ground. Replaces vanilla's MeleeAttackGoal slot (priority 4) for uncharged creepers; vanilla's strolling and
 * looking around run when it has nothing to watch.
 */
public final class CreeperWatchGoal extends Goal {
	/** What it is doing with its spot. */
	private enum Plan {
		WATCH, APPROACH, FLEE, HIDE, LEAVE
	}

	private final Creeper creeper;
	private int ticks;
	private int nextSearch;
	private int lastSeen;
	private int lastLooked;
	private int nextApproach;
	/** Open ground: no walking back toward the target before this (the pause after a flee). */
	private int returnAfter;
	private int failedSearches;
	private double fleeFrom;
	private Plan plan = Plan.WATCH;
	private CoverFinder.@Nullable PeekSpot previous;
	private @Nullable Vec3 targetBefore;
	private @Nullable Vec3 targetNow;
	private @Nullable LivingEntity spotFor;
	private final CreeperPillar pillar;
	/** Spots it couldn't walk to, by cell, with the game time they may be picked again. */
	private final Long2LongMap failedSpots = new Long2LongOpenHashMap();

	public CreeperWatchGoal(Creeper creeper) {
		this.creeper = creeper;
		this.pillar = new CreeperPillar(creeper);
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		creeper.getNavigation().setRequiredPathLength(CreeperTuning.WATCH_PATH_LENGTH);
	}

	private CreeperMind mind() {
		return CreeperAccess.mind(creeper);
	}

	private EntityDimensions body() {
		return creeper.getType().getDimensions();
	}

	@Override
	public boolean canUse() {
		return CreeperMind.active(creeper) && !mind().isFusing() && mind().watched() != null;
	}

	@Override
	public void start() {
		ticks = 0;
		nextSearch = 0;
		lastSeen = 0;
		lastLooked = 0;
		nextApproach = CreeperTuning.APPROACH_INTERVAL;
		returnAfter = 0;
		failedSearches = 0;
		plan = Plan.WATCH;
		previous = null;
		targetBefore = null;
		targetNow = null;
	}

	@Override
	public void stop() {
		pillar.abort();
		creeper.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		CreeperMind mind = mind();
		LivingEntity target = mind.watched();
		if (target == null) {
			return;
		}
		ticks++;
		if (spotFor != target) {
			pillar.abort();
			spotFor = target;
			plan = Plan.WATCH;
			previous = null;
			targetBefore = null;
			targetNow = null;
			failedSearches = 0;
			mind.setOpenGround(false);
		}
		creeper.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = Math.sqrt(creeper.distanceToSqr(target));
		boolean sees = creeper.getSensing().hasLineOfSight(target);
		if (sees) {
			lastSeen = ticks;
		}
		boolean looked = lookedAtBy(target);
		if (looked) {
			lastLooked = ticks;
			mind.lookedAt(creeper.level().getGameTime());
		}
		if (mind.leaving() && plan != Plan.LEAVE && plan != Plan.FLEE) {
			startLeaving(mind, target);
		} else if (!mind.leaving() && plan == Plan.LEAVE) {
			plan = Plan.WATCH;
		}
		if (plan == Plan.FLEE && (mind.spot == null || !mind.spotReached)) {
			mind.chased(target, creeper.level().getGameTime());
		}
		if (mind.takeShot() == target && plan != Plan.LEAVE) {
			flee(mind, distance);
		} else if (ticks % (CreeperTuning.APPROACH_WINDOW / 2) == 0) {
			noticeApproach(mind, target, distance);
		}

		if (pillar.active()) {
			if (plan != Plan.WATCH || mind.spot != null) {
				pillar.abort();
			} else {
				if (pillar.tick(mind, target, looked)) {
					nextSearch = ticks;
					failedSearches = 0;
				}
				return;
			}
		} else if (creeper.hasAttached(CreeperPillar.CARRIED)) {
			CreeperPillar.putDown(creeper, null);
		}

		CoverFinder.PeekSpot spot = mind.spot;
		if (spot != null) {
			tickSpot(mind, spot, target, distance, looked);
			return;
		}
		if (ticks >= nextSearch) {
			nextSearch = ticks + CreeperTuning.SPOT_SEARCH_INTERVAL;
			CoverFinder.PeekSpot found = search(target, distance);
			if (found != null && creeper.getNavigation().moveTo(found.cell().getX() + 0.5, found.cell().getY(), found.cell().getZ() + 0.5, 0, speed())) {
				mind.setSpot(found, false);
				failedSearches = 0;
				mind.setOpenGround(false);
				return;
			}
			if (found != null) {
				spotFailed(found);
			}
			failedSearches++;
			if (plan == Plan.APPROACH) {
				plan = Plan.WATCH;
			}
			if (plan == Plan.WATCH && failedSearches >= CreeperTuning.OPEN_GROUND_AFTER_FAILED_SEARCHES && target instanceof Player) {
				if (pillar.tryStart(mind, target, distance)) {
					mind.setOpenGround(false);
					return;
				}
				mind.setOpenGround(true);
			}
		}
		// No spot.
		switch (plan) {
			case FLEE -> {
				if (distance >= Math.max(fleeFrom + CreeperTuning.FLEE_MIN_GAIN, CreeperTuning.FLEE_ESCAPE_DISTANCE)
						|| creeper.getNavigation().isDone() && !walkAway(target, 10, CreeperTuning.FLEE_SPEED)) {
					plan = Plan.WATCH;
					fled();
				}
			}
			case HIDE -> {
				// No cover: back off to the escape distance, then hold and watch.
				if (distance >= CreeperTuning.FLEE_ESCAPE_DISTANCE) {
					creeper.getNavigation().stop();
				} else if (creeper.getNavigation().isDone()) {
					walkAway(target, 8, CreeperTuning.WATCH_SPEED);
				}
			}
			case LEAVE -> {
				// No hidden spot: walk away until out of sight (the mind takes it once no one sees it).
				if (creeper.getNavigation().isDone()) {
					walkAway(target, 16, CreeperTuning.WATCH_SPEED);
				}
			}
			default -> {
				if (mind.openGround()) {
					tickOpenGround(target, distance, sees, looked);
				}
			}
		}
	}

	/** Open ground with no cover at all (owner C5): holds the uncomfortable distance, backs off when you come closer. */
	private void tickOpenGround(LivingEntity target, double distance, boolean sees, boolean looked) {
		if (distance < CreeperTuning.COMFORT_DISTANCE - CreeperTuning.BACKOFF_MARGIN) {
			if (creeper.getNavigation().isDone() || ticks % 10 == 0) {
				walkAway(target, 6, CreeperTuning.BACKOFF_SPEED);
			}
		} else if (sees && looked) {
			if (distance < CreeperTuning.COMFORT_DISTANCE + CreeperTuning.OPEN_LOOKED_AT_EXTRA) {
				if (creeper.getNavigation().isDone()) {
					walkAway(target, 5, CreeperTuning.WATCH_SPEED);
				}
			} else {
				creeper.getNavigation().stop();
			}
		} else if (ticks >= returnAfter && (ticks - lastSeen > CreeperTuning.LOST_VIEW_TICKS || distance > CreeperTuning.COMFORT_DISTANCE + 1.5)) {
			if (creeper.getNavigation().isDone() || ticks % 20 == 0) {
				creeper.getNavigation().moveTo(target, CreeperTuning.WATCH_SPEED);
			}
		} else if (distance <= CreeperTuning.COMFORT_DISTANCE + 0.5) {
			creeper.getNavigation().stop();
		}
	}

	/** A flee is over: the pause before creeping closer or walking back. */
	private void fled() {
		nextApproach = ticks + CreeperTuning.APPROACH_AFTER_FLEE;
		returnAfter = nextApproach;
	}

	/** A spot it couldn't walk to: skipped by searches for a while. */
	private void spotFailed(CoverFinder.PeekSpot spot) {
		failedSpots.put(spot.cell().asLong(), creeper.level().getGameTime() + CreeperTuning.FAILED_SPOT_TICKS);
	}

	private boolean walkAway(LivingEntity target, int range, double speed) {
		for (int i = 0; i < CreeperTuning.WALK_AWAY_TRIES; i++) {
			Vec3 away = DefaultRandomPos.getPosAway(creeper, range, Math.max(2, range / 2), target.position());
			if (away != null && creeper.getNavigation().moveTo(away.x, away.y, away.z, speed)) {
				return true;
			}
		}
		return false;
	}

	private double speed() {
		return plan == Plan.FLEE ? CreeperTuning.FLEE_SPEED : CreeperTuning.WATCH_SPEED;
	}

	/** The player's own movement toward it over the last APPROACH_WINDOW ticks (its own movement doesn't count). */
	private void noticeApproach(CreeperMind mind, LivingEntity target, double distance) {
		Vec3 now = target.position();
		Vec3 before = targetBefore;
		targetBefore = targetNow;
		targetNow = now;
		if (before == null || !(target instanceof Player)) {
			return;
		}
		Vec3 here = creeper.position();
		double closing = before.subtract(here).horizontalDistance() - now.subtract(here).horizontalDistance();
		boolean seen = seesThroughGlass(target);
		if (target.isShiftKeyDown()) {
			if (seen && closing > CreeperTuning.SNEAK_CLOSING && distance < CreeperTuning.SNEAK_NOTICE_RANGE && plan != Plan.HIDE && plan != Plan.FLEE && plan != Plan.LEAVE) {
				plan = Plan.HIDE;
				mind.noticedApproach(creeper.level().getGameTime());
				mind.spot = null;
				nextSearch = ticks;
			}
			return;
		}
		if (plan == Plan.HIDE) {
			plan = Plan.WATCH;
		}
		boolean running = plan == Plan.FLEE && (mind.spot == null || !mind.spotReached);
		if (seen && closing >= CreeperTuning.FLEE_CLOSING && distance < CreeperTuning.FLEE_NOTICE_RANGE && !running) {
			flee(mind, distance);
		}
	}

	/** Runs to farther cover (walked at, or shot). */
	private void flee(CreeperMind mind, double distance) {
		plan = Plan.FLEE;
		mind.noticedApproach(creeper.level().getGameTime());
		fleeFrom = distance;
		previous = null;
		mind.spot = null;
		nextSearch = ticks;
		failedSearches = 0;
	}

	/** Line of sight from its eyes to the target's eyes or middle; glass, panes and bars don't block it. */
	private boolean seesThroughGlass(LivingEntity target) {
		return creeper.hasLineOfSight(target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, target.getEyeY())
				|| creeper.hasLineOfSight(target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, target.getY(0.5));
	}

	private void startLeaving(CreeperMind mind, LivingEntity target) {
		plan = Plan.LEAVE;
		previous = null;
		CoverFinder.PeekSpot spot = mind.spot;
		if (spot == null || !mind.spotReached || !CoverFinder.hiddenOutOfSight(creeper.level(), body(), spot, target.getEyePosition())) {
			mind.spot = null;
			nextSearch = ticks;
		}
	}

	private CoverFinder.@Nullable PeekSpot search(LivingEntity target, double distance) {
		Vec3 eye = target.getEyePosition();
		long now = creeper.level().getGameTime();
		failedSpots.long2LongEntrySet().removeIf(e -> e.getLongValue() <= now);
		double far = CreeperTuning.WATCH_RANGE - 1.0;
		return switch (plan) {
			case HIDE -> find(eye, distance + 1.5, distance + 8.0, distance + 4.0);
			case FLEE -> {
				double max = Math.min(far, Math.max(CreeperTuning.PEEK_MAX_DISTANCE, distance + CreeperTuning.FLEE_MAX_GAIN));
				yield find(eye, distance + CreeperTuning.FLEE_MIN_GAIN, max, Math.min(max, distance + CreeperTuning.FLEE_PREFERRED_GAIN));
			}
			case LEAVE -> {
				for (CoverFinder.PeekSpot spot : CoverFinder.findAll(creeper.level(), body(), creeper.blockPosition(), eye,
						CreeperTuning.APPROACH_MIN_DISTANCE, far, Math.min(far, distance + CreeperTuning.FLEE_PREFERRED_GAIN), CreeperTuning.APPROACH_CANDIDATES, failedSpots.keySet())) {
					if (CoverFinder.hiddenOutOfSight(creeper.level(), body(), spot, eye)) {
						yield spot;
					}
				}
				yield null;
			}
			default -> find(eye, ticks < nextApproach ? Math.clamp(distance - 1.0, CreeperTuning.APPROACH_MIN_DISTANCE, CreeperTuning.PEEK_MAX_DISTANCE - 1.0) : CreeperTuning.APPROACH_MIN_DISTANCE,
					CreeperTuning.PEEK_MAX_DISTANCE,
					Math.clamp(distance, CreeperTuning.APPROACH_MIN_DISTANCE + 1.0, CreeperTuning.PEEK_PREFERRED_DISTANCE));
		};
	}

	private CoverFinder.@Nullable PeekSpot find(Vec3 eye, double min, double max, double preferred) {
		List<CoverFinder.PeekSpot> spots = CoverFinder.findAll(creeper.level(), body(), creeper.blockPosition(), eye, min, max, preferred, 1, failedSpots.keySet());
		return spots.isEmpty() ? null : spots.getFirst();
	}

	private void tickSpot(CreeperMind mind, CoverFinder.PeekSpot spot, LivingEntity target, double distance, boolean looked) {
		if (!mind.spotReached) {
			Vec3 centre = Vec3.atBottomCenterOf(spot.cell());
			double dx = creeper.getX() - centre.x;
			double dz = creeper.getZ() - centre.z;
			if (dx * dx + dz * dz < 0.8 * 0.8 && Math.abs(creeper.getY() - centre.y) < 1.0) {
				mind.spotReached = true;
				creeper.getNavigation().stop();
				arrived(mind);
			} else if (creeper.getNavigation().isDone()) {
				spotFailed(spot);
				mind.spot = null;
				if (plan == Plan.APPROACH) {
					plan = Plan.WATCH;
				}
				return;
			} else {
				if (plan == Plan.APPROACH && looked && CoverFinder.clear(creeper.level(), target.getEyePosition(), creeper.getEyePosition())) {
					abortApproach(mind);
				}
				return;
			}
		}
		// The target moves: re-check the spot still half-hides us from it.
		if (ticks % CreeperTuning.SPOT_RECHECK_INTERVAL == 0) {
			boolean inRange = plan == Plan.WATCH
					? distance >= CreeperTuning.APPROACH_MIN_DISTANCE - 1.0 && distance <= CreeperTuning.PEEK_MAX_DISTANCE + 2.0
					: distance <= CreeperTuning.WATCH_RANGE;
			Vec3 eye = target.getEyePosition();
			CoverFinder.PeekSpot fresh = inRange ? CoverFinder.evaluate(creeper.level(), body(), spot.cell(), eye) : null;
			if (fresh != null && plan == Plan.LEAVE && !CoverFinder.hiddenOutOfSight(creeper.level(), body(), fresh, eye)) {
				fresh = null;
			}
			if (fresh == null) {
				mind.spot = null;
				nextSearch = ticks;
				return;
			}
			mind.spot = fresh;
			spot = fresh;
		}
		Vec3 wanted = plan == Plan.HIDE || plan == Plan.LEAVE || looked ? spot.hidden() : spot.half();
		Vec3 offset = new Vec3(wanted.x - creeper.getX(), 0.0, wanted.z - creeper.getZ());
		double length = offset.length();
		if (length > 0.01) {
			creeper.move(MoverType.SELF, offset.scale(Math.min(1.0, CreeperTuning.SLIDE_SPEED / length)));
		}
		if (plan == Plan.WATCH && ticks >= nextApproach && ticks - lastLooked >= CreeperTuning.APPROACH_UNSEEN_TICKS
				&& distance > CreeperTuning.APPROACH_MIN_DISTANCE + CreeperTuning.APPROACH_STEP) {
			tryApproach(mind, spot, target, distance);
		}
	}

	private void arrived(CreeperMind mind) {
		if (plan == Plan.FLEE) {
			plan = mind.leaving() ? Plan.LEAVE : Plan.WATCH;
			fled();
		} else if (plan == Plan.APPROACH) {
			plan = Plan.WATCH;
			previous = null;
		}
	}

	/** Caught walking up in the open: back to the spot it came from. */
	private void abortApproach(CreeperMind mind) {
		plan = Plan.WATCH;
		nextApproach = ticks + CreeperTuning.APPROACH_INTERVAL;
		CoverFinder.PeekSpot back = previous;
		previous = null;
		if (back != null && creeper.getNavigation().moveTo(back.cell().getX() + 0.5, back.cell().getY(), back.cell().getZ() + 0.5, 0, CreeperTuning.WATCH_SPEED)) {
			mind.setSpot(back, false);
		} else {
			creeper.getNavigation().stop();
			mind.spot = null;
		}
	}

	/** Creeping closer: a peek spot nearer the target, the one whose route and hidden place are least in its view. */
	private void tryApproach(CreeperMind mind, CoverFinder.PeekSpot current, LivingEntity target, double distance) {
		nextApproach = ticks + CreeperTuning.APPROACH_INTERVAL + creeper.getRandom().nextInt(CreeperTuning.APPROACH_JITTER + 1);
		Vec3 eye = target.getEyePosition();
		List<CoverFinder.PeekSpot> spots = CoverFinder.findAll(creeper.level(), body(), creeper.blockPosition(), eye,
				CreeperTuning.APPROACH_MIN_DISTANCE, distance - CreeperTuning.APPROACH_STEP,
				Math.max(CreeperTuning.APPROACH_MIN_DISTANCE, distance - CreeperTuning.APPROACH_STRIDE), CreeperTuning.APPROACH_CANDIDATES);
		CoverFinder.PeekSpot best = null;
		Path bestPath = null;
		double bestScore = Double.MAX_VALUE;
		for (CoverFinder.PeekSpot spot : spots) {
			Path path = creeper.getNavigation().createPath(spot.cell(), 0);
			if (path == null || !path.canReach()) {
				continue;
			}
			double score = routeInView(path, eye) + (CoverFinder.hiddenOutOfSight(creeper.level(), body(), spot, eye) ? 0.0 : 1.0);
			if (score < bestScore) {
				best = spot;
				bestPath = path;
				bestScore = score;
				if (score == 0.0) {
					break;
				}
			}
		}
		if (best != null && creeper.getNavigation().moveTo(bestPath, CreeperTuning.WATCH_SPEED)) {
			previous = current;
			mind.setSpot(best, false);
			plan = Plan.APPROACH;
		}
	}

	/** The share of points along a route its target could see the creeper at. */
	private double routeInView(Path path, Vec3 eye) {
		int nodes = path.getNodeCount();
		if (nodes == 0) {
			return 0.0;
		}
		int samples = Math.min(CreeperTuning.ROUTE_SAMPLES, nodes);
		int visible = 0;
		double eyeHeight = body().eyeHeight();
		for (int i = 0; i < samples; i++) {
			Node node = path.getNode((int) ((i + 0.5) * nodes / samples));
			if (CoverFinder.clear(creeper.level(), eye, new Vec3(node.x + 0.5, node.y + eyeHeight, node.z + 0.5))) {
				visible++;
			}
		}
		return visible / (double) samples;
	}

	/**
	 * The watched player is looking toward the creeper: within the look cone of any point of its body, or of where it
	 * peeks from (Gaze). No sight check.
	 */
	private boolean lookedAtBy(LivingEntity target) {
		if (!(target instanceof Player)) {
			return false;
		}
		Vec3 from = target.getEyePosition();
		float width = creeper.getBbWidth();
		float height = creeper.getBbHeight();
		double eye = creeper.getEyeHeight();
		if (Gaze.looksAt(creeper.level(), target, CreeperTuning.PLAYER_LOOK_HALF_ANGLE, false, Gaze.bodyPoints(creeper.position(), width, height, eye, from))) {
			return true;
		}
		CoverFinder.PeekSpot spot = mind().spot();
		return spot != null && Gaze.looksAt(creeper.level(), target, CreeperTuning.PLAYER_LOOK_HALF_ANGLE, false, Gaze.bodyPoints(spot.half(), width, height, eye, from));
	}
}
