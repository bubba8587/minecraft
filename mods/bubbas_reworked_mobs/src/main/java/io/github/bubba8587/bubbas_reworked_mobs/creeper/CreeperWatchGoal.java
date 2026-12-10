// dte:C1,B17
package io.github.bubba8587.bubbas_reworked_mobs.creeper;

import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperMind.State;
import io.github.bubba8587.bubbas_reworked_mobs.sense.Gaze;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Travel;
import net.minecraft.core.BlockPos;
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

/** The nervous watcher: acts out the mind's watching states, in the melee slot (specs/creepers/watching.md). */
public final class CreeperWatchGoal extends Goal implements CreeperMind.Listener, io.github.bubba8587.bubbas_reworked_mobs.undead.FireWard.MindAtWork {
	/** A step away from (or toward) the target; it fails with no away spot (cornered) or when the walk gives up. */
	private enum StepResult {
		MOVING, REACHED, NO_SPOT, GAVE_UP;

		boolean failed() {
			return this == NO_SPOT || this == GAVE_UP;
		}
	}

	private final Creeper creeper;
	private final CreeperPillar pillar;
	/** Walking to peek spots; one it can't reach is skipped by searches for a while. */
	private final Travel<BlockPos> toSpot = new Travel<>(CreeperTuning.SPOT_TRIES, CreeperTuning.FAILED_SPOT_TICKS, CreeperTuning.PATH_PAUSE_TICKS);
	/** Walking a step away from (or toward) the target, picked once and kept until reached or given up. */
	private final Travel<BlockPos> toStep = new Travel<>(CreeperTuning.STEP_TRIES, CreeperTuning.STEP_FORGET_TICKS, CreeperTuning.PATH_PAUSE_TICKS);
	private @Nullable Vec3 step;
	private @Nullable BlockPos stepKey;
	private double stepSpeed = CreeperTuning.WATCH_SPEED;
	/** Backing off ends once it is this far from its target, or its step is reached. */
	private double stepUntil;
	private CoverFinder.@Nullable PeekSpot walkingTo;
	private int ticks;
	private int nextSearch;
	private int lastSeen;
	private int lastLooked;
	private int nextApproach;
	/** Open ground: no walking back toward the target before this (the pause after a flee). */
	private int returnAfter;
	private int emptySearches;
	private double fleeFrom;
	private CoverFinder.@Nullable PeekSpot previous;
	private @Nullable Vec3 targetBefore;
	private @Nullable Vec3 targetNow;
	private @Nullable LivingEntity spotFor;

	public CreeperWatchGoal(Creeper creeper) {
		this.creeper = creeper;
		this.pillar = new CreeperPillar(creeper);
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		mind().listen(this);
	}

	private CreeperMind mind() {
		return CreeperAccess.mind(creeper);
	}

	/** Its pillar job's stage (IDLE: no job). */
	public CreeperPillar.Stage pillarStage() {
		return pillar.stage();
	}

	private EntityDimensions body() {
		return creeper.getType().getDimensions();
	}

	@Override
	public boolean canUse() {
		CreeperMind mind = mind();
		return CreeperMind.active(creeper) && mind.watched() != null && !mind.is(State.IDLE) && !mind.is(State.HISS);
	}

	@Override
	public boolean atWork() {
		return canUse() || pillar.stage() != CreeperPillar.Stage.IDLE;
	}

	@Override
	public void start() {
		creeper.getNavigation().setRequiredPathLength(CreeperTuning.WATCH_PATH_LENGTH);
		ticks = 0;
		nextSearch = 0;
		lastSeen = 0;
		lastLooked = 0;
		nextApproach = CreeperTuning.APPROACH_INTERVAL;
		returnAfter = 0;
		emptySearches = 0;
		previous = null;
		targetBefore = null;
		targetNow = null;
		step = null;
		walkingTo = null;
		toSpot.startNew();
		toStep.startNew();
		CreeperMind mind = mind();
		if (mind.is(State.BUILD)) {
			go(mind, State.WATCH, "back to watching");
		}
	}

	@Override
	public void stop() {
		pillar.abort();
		creeper.getNavigation().stop();
		creeper.getNavigation().setRequiredPathLength(CreeperTuning.VANILLA_PATH_LENGTH);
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
		long now = creeper.level().getGameTime();
		if (spotFor != target) {
			spotFor = target;
			previous = null;
			targetBefore = null;
			targetNow = null;
			emptySearches = 0;
		}
		creeper.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = Math.sqrt(creeper.distanceToSqr(target));
		boolean sees = creeper.getSensing().hasLineOfSight(target);
		if (sees) {
			lastSeen = ticks;
		}
		boolean looked = lookedAtBy(target);
		if (looked && ticks - lastLooked > 1 && mind.is(State.WATCH) && mind.spot != null && !mind.settling()
				&& target instanceof net.minecraft.server.level.ServerPlayer player) {
			io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(player, "creeper_hid");
		}
		if (looked) {
			lastLooked = ticks;
			mind.lookedAt(now);
		}
		if (mind.is(State.FLEE) && !mind.settling()) {
			mind.chased(target, now);
		}
		LivingEntity shooter = mind.takeShot();
		if (shooter == target && !mind.is(State.LEAVE)) {
			flee(mind, distance, "shot by " + shooter.getName().getString());
		} else if (ticks % (CreeperTuning.APPROACH_WINDOW / 2) == 0) {
			noticeApproach(mind, target, distance);
		}
		if (mind.takeHit() && mind.is(State.BUILD)) {
			go(mind, State.WATCH, "hit mid-build");
		}
		if (!mind.is(State.BUILD) && creeper.hasAttached(CreeperPillar.CARRIED)) {
			CreeperPillar.putDown(creeper, null);
		}
		if (mind.settling() || creeper.isPassenger()) {
			creeper.getNavigation().stop();
			return;
		}
		switch (mind.state()) {
			case WATCH -> tickWatch(mind, target, distance, looked, now);
			case SEEK, APPROACH, FLEE, HIDE, LEAVE -> tickSpotWalk(mind, target, distance, looked, now);
			case OPEN -> tickOpen(mind, target, distance, sees, looked, now);
			case BACK_OFF -> {
				StepResult result = distance >= stepUntil ? StepResult.REACHED : stepAway(target, 6, stepSpeed, now);
				if (result != StepResult.MOVING) {
					go(mind, State.OPEN, result == StepResult.REACHED ? "stepped back" : result == StepResult.NO_SPOT ? "nowhere to step back" : "can't reach its step back");
				}
			}
			case CLOSE_IN -> tickCloseIn(mind, target, distance, sees, looked, now);
			case BUILD -> tickBuild(mind, target, looked);
			default -> {
			}
		}
	}

	// --- moving between states ---------------------------------------------------------------------

	private void go(CreeperMind mind, State next, String why) {
		mind.go(next, why);
	}

	/** Leaving any state (here, by the mind's own tick, or by a time limit): the step and the job end; a timed-out walk skips its spot a while. */
	@Override
	public void left(State from, String why) {
		step = null;
		walkingTo = null;
		toStep.startNew();
		if (from == State.BUILD) {
			pillar.abort();
		}
		if (!why.startsWith("timed out")) {
			return;
		}
		CreeperMind mind = mind();
		CoverFinder.PeekSpot spot = mind.spot;
		if (spot != null && !mind.spotReached) {
			toSpot.giveUp(spot.cell(), creeper.level().getGameTime());
			mind.spot = null;
		}
		if (from == State.FLEE) {
			fled();
		}
	}

	@Override
	public void entered(State to, String why) {
		if (to == State.LEAVE) {
			startLeaving(mind());
		}
	}

	private void seek(CreeperMind mind, CoverFinder.PeekSpot spot, State state, String why) {
		mind.setSpot(spot, false);
		walkingTo = null;
		go(mind, state, why);
	}

	/** A flee is over: the pause before creeping closer or walking back. */
	private void fled() {
		nextApproach = ticks + CreeperTuning.APPROACH_AFTER_FLEE;
		returnAfter = nextApproach;
	}

	/** Runs to farther cover (walked at, or shot). */
	private void flee(CreeperMind mind, double distance, String why) {
		mind.noticedApproach(creeper.level().getGameTime());
		fleeFrom = distance;
		previous = null;
		mind.spot = null;
		walkingTo = null;
		step = null;
		nextSearch = ticks;
		go(mind, State.FLEE, why);
	}

	private void startLeaving(CreeperMind mind) {
		previous = null;
		LivingEntity target = mind.watched();
		CoverFinder.PeekSpot spot = mind.spot;
		if (target == null || spot == null || !mind.spotReached || !CoverFinder.hiddenOutOfSight(creeper.level(), body(), spot, target.getEyePosition())) {
			mind.spot = null;
			nextSearch = ticks;
		}
	}

	// --- the states ---------------------------------------------------------------------------------

	/** At its peek spot, or looking for one once a second; three empty searches and (players only) it builds or holds the open. */
	private void tickWatch(CreeperMind mind, LivingEntity target, double distance, boolean looked, long now) {
		CoverFinder.PeekSpot spot = mind.spot;
		if (spot != null && !mind.spotReached) {
			seek(mind, spot, State.SEEK, "walks to its spot");
			return;
		}
		if (spot != null) {
			holdSpot(mind, spot, target, distance, looked, now);
			return;
		}
		if (ticks < nextSearch) {
			return;
		}
		nextSearch = ticks + CreeperTuning.SPOT_SEARCH_INTERVAL;
		CoverFinder.PeekSpot found = search(mind, target, distance, now);
		if (found != null) {
			emptySearches = 0;
			seek(mind, found, State.SEEK, "found cover");
			return;
		}
		emptySearches++;
		if (emptySearches >= CreeperTuning.OPEN_GROUND_AFTER_FAILED_SEARCHES && target instanceof Player) {
			if (pillar.tryStart(mind, target, distance, looked)) {
				go(mind, State.BUILD, "no cover: builds its own");
			} else {
				go(mind, State.OPEN, "no cover anywhere");
			}
		}
	}

	/** Walking to a spot (SEEK, APPROACH, FLEE, HIDE, LEAVE), or sitting hidden at one (HIDE, LEAVE); with none, what each does instead. */
	private void tickSpotWalk(CreeperMind mind, LivingEntity target, double distance, boolean looked, long now) {
		CoverFinder.PeekSpot spot = mind.spot;
		if (spot != null && mind.spotReached) {
			holdSpot(mind, spot, target, distance, looked, now);
			return;
		}
		if (spot != null) {
			if (at(spot)) {
				arrive(mind);
				return;
			}
			if (mind.is(State.APPROACH) && looked && CoverFinder.clear(creeper.level(), target.getEyePosition(), creeper.getEyePosition())) {
				abortApproach(mind);
				return;
			}
			if (walkingTo != spot) {
				walkingTo = spot;
				toSpot.startNew();
			}
			double speed = mind.is(State.FLEE) || mind.is(State.HIDE) && distance < CreeperTuning.HIDE_HURRY_DISTANCE ? CreeperTuning.FLEE_SPEED : CreeperTuning.WATCH_SPEED;
			if (toSpot.tick(creeper, spot.cell(), Vec3.atBottomCenterOf(spot.cell()), speed, now, 0) == Travel.Step.GAVE_UP) {
				mind.spot = null;
				walkingTo = null;
				nextSearch = ticks;
				if (mind.is(State.SEEK) || mind.is(State.APPROACH)) {
					go(mind, State.WATCH, "can't reach its spot");
				}
			}
			return;
		}
		switch (mind.state()) {
			case FLEE -> {
				if (distance >= Math.max(fleeFrom + CreeperTuning.FLEE_MIN_GAIN, CreeperTuning.FLEE_ESCAPE_DISTANCE)) {
					go(mind, emptySearches >= CreeperTuning.OPEN_GROUND_AFTER_FAILED_SEARCHES && target instanceof Player ? State.OPEN : State.WATCH, "got away");
					fled();
				} else if (!searchWhileMoving(mind, target, distance, now)) {
					StepResult result = stepAway(target, 10, CreeperTuning.FLEE_SPEED, now);
					if (result.failed()) {
						go(mind, State.WATCH, result == StepResult.NO_SPOT ? "nowhere to run" : "can't reach its step away");
						fled();
					}
				}
			}
			case HIDE -> {
				// No cover: back off to the escape distance, then hold and watch.
				if (searchWhileMoving(mind, target, distance, now)) {
					return;
				}
				if (distance >= CreeperTuning.FLEE_ESCAPE_DISTANCE) {
					creeper.getNavigation().stop();
					step = null;
				} else if (stepAway(target, 8, distance < CreeperTuning.HIDE_HURRY_DISTANCE ? CreeperTuning.FLEE_SPEED : CreeperTuning.WATCH_SPEED, now).failed()) {
					creeper.getNavigation().stop();
				}
			}
			case LEAVE -> {
				// No hidden spot: walk away until out of sight (the mind takes it once no one sees it).
				if (!searchWhileMoving(mind, target, distance, now)) {
					stepAway(target, 16, CreeperTuning.WATCH_SPEED, now);
				}
			}
			default -> go(mind, State.WATCH, "no spot");
		}
	}

	/** A cover search once a second while it moves; true when it found a spot to walk to. */
	private boolean searchWhileMoving(CreeperMind mind, LivingEntity target, double distance, long now) {
		if (ticks < nextSearch) {
			return false;
		}
		nextSearch = ticks + CreeperTuning.SPOT_SEARCH_INTERVAL;
		CoverFinder.PeekSpot found = search(mind, target, distance, now);
		if (found == null) {
			emptySearches++;
			return false;
		}
		emptySearches = 0;
		step = null;
		seek(mind, found, mind.state(), "found cover");
		return true;
	}

	private boolean at(CoverFinder.PeekSpot spot) {
		Vec3 centre = Vec3.atBottomCenterOf(spot.cell());
		double dx = creeper.getX() - centre.x;
		double dz = creeper.getZ() - centre.z;
		return dx * dx + dz * dz < 0.8 * 0.8 && Math.abs(creeper.getY() - centre.y) < 1.0;
	}

	private void arrive(CreeperMind mind) {
		mind.spotReached = true;
		creeper.getNavigation().stop();
		toSpot.arrived();
		walkingTo = null;
		switch (mind.state()) {
			case SEEK -> go(mind, State.WATCH, "at its peek spot");
			case APPROACH -> {
				previous = null;
				go(mind, State.WATCH, "crept closer");
			}
			case FLEE -> {
				go(mind, State.WATCH, "ran to farther cover");
				fled();
			}
			default -> {
			}
		}
	}

	/** At its spot: re-checks it still half-hides it from the target, slides between half-hidden and hidden, creeps closer while unseen. */
	private void holdSpot(CreeperMind mind, CoverFinder.PeekSpot spot, LivingEntity target, double distance, boolean looked, long now) {
		if (ticks % CreeperTuning.SPOT_RECHECK_INTERVAL == 0) {
			boolean inRange = mind.is(State.WATCH)
					? distance >= CreeperTuning.APPROACH_MIN_DISTANCE - 1.0 && distance <= CreeperTuning.PEEK_MAX_DISTANCE + 2.0
					: distance <= CreeperTuning.WATCH_RANGE;
			Vec3 eye = target.getEyePosition();
			CoverFinder.PeekSpot fresh = inRange ? CoverFinder.evaluate(creeper.level(), body(), spot.cell(), eye) : null;
			if (fresh != null && mind.is(State.LEAVE) && !CoverFinder.hiddenOutOfSight(creeper.level(), body(), fresh, eye)) {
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
		Vec3 wanted = mind.is(State.HIDE) || mind.is(State.LEAVE) || looked ? spot.hidden() : spot.half();
		Vec3 offset = new Vec3(wanted.x - creeper.getX(), 0.0, wanted.z - creeper.getZ());
		double length = offset.length();
		if (length > 0.01) {
			creeper.move(MoverType.SELF, offset.scale(Math.min(1.0, CreeperTuning.SLIDE_SPEED / length)));
		}
		if (mind.is(State.WATCH) && ticks >= nextApproach && ticks - lastLooked >= CreeperTuning.APPROACH_UNSEEN_TICKS
				&& distance > CreeperTuning.APPROACH_MIN_DISTANCE + CreeperTuning.APPROACH_STEP) {
			tryApproach(mind, spot, target, distance, now);
		}
	}

	/** Open ground with no cover at all (owner C5): holds the uncomfortable distance; steps back when you come closer or look at it. */
	private void tickOpen(CreeperMind mind, LivingEntity target, double distance, boolean sees, boolean looked, long now) {
		if (ticks >= nextSearch) {
			nextSearch = ticks + CreeperTuning.SPOT_SEARCH_INTERVAL;
			CoverFinder.PeekSpot found = search(mind, target, distance, now);
			if (found != null) {
				emptySearches = 0;
				seek(mind, found, State.SEEK, "found cover");
				return;
			}
			if (pillar.tryStart(mind, target, distance, looked)) {
				go(mind, State.BUILD, "no cover: builds its own");
				return;
			}
		}
		if (distance < CreeperTuning.COMFORT_DISTANCE - CreeperTuning.BACKOFF_MARGIN) {
			backOff(mind, CreeperTuning.BACKOFF_SPEED, CreeperTuning.COMFORT_DISTANCE, "too close");
		} else if (sees && looked) {
			if (distance < CreeperTuning.COMFORT_DISTANCE + CreeperTuning.OPEN_LOOKED_AT_EXTRA) {
				backOff(mind, CreeperTuning.WATCH_SPEED, CreeperTuning.COMFORT_DISTANCE + CreeperTuning.OPEN_LOOKED_AT_EXTRA, "looked at");
			} else {
				creeper.getNavigation().stop();
			}
		} else if (ticks >= returnAfter && (ticks - lastSeen > CreeperTuning.LOST_VIEW_TICKS || distance > CreeperTuning.COMFORT_DISTANCE + 1.5)) {
			go(mind, State.CLOSE_IN, ticks - lastSeen > CreeperTuning.LOST_VIEW_TICKS ? "lost sight of its target" : "too far");
		} else {
			creeper.getNavigation().stop();
		}
	}

	/** Open ground: walks toward the target until it sees it from the open-ground distance (never while looked at). */
	private void tickCloseIn(CreeperMind mind, LivingEntity target, double distance, boolean sees, boolean looked, long now) {
		if (distance < CreeperTuning.COMFORT_DISTANCE - CreeperTuning.BACKOFF_MARGIN) {
			backOff(mind, CreeperTuning.BACKOFF_SPEED, CreeperTuning.COMFORT_DISTANCE, "too close");
			return;
		}
		if (sees && (looked || distance <= CreeperTuning.COMFORT_DISTANCE + 0.5)) {
			go(mind, State.OPEN, looked ? "looked at" : "in view again");
			return;
		}
		if (step == null) {
			step = target.position();
			stepKey = target.blockPosition();
			toStep.startNew();
		}
		if (toStep.tick(creeper, stepKey, target.position(), CreeperTuning.WATCH_SPEED, now) == Travel.Step.GAVE_UP) {
			go(mind, State.OPEN, "can't get closer");
		}
	}

	private void tickBuild(CreeperMind mind, LivingEntity target, boolean looked) {
		if (!pillar.active()) {
			go(mind, State.WATCH, "no job");
			return;
		}
		switch (pillar.tick(mind, target, looked)) {
			case BUILT -> {
				nextSearch = ticks;
				emptySearches = 0;
				go(mind, State.WATCH, "built its pillar");
			}
			case GAVE_UP -> {
				nextSearch = ticks;
				emptySearches = 0;
				go(mind, State.WATCH, "gave up its pillar");
			}
			case CAUGHT_OUT -> backOff(mind, CreeperTuning.WATCH_SPEED, CreeperTuning.COMFORT_DISTANCE + CreeperTuning.OPEN_LOOKED_AT_EXTRA, "caught building");
			default -> {
			}
		}
	}

	/** Open ground: a step back from the target, at {@code speed}, until {@code until} blocks off or the step is reached. */
	private void backOff(CreeperMind mind, double speed, double until, String why) {
		stepSpeed = speed;
		stepUntil = until;
		go(mind, State.BACK_OFF, why);
	}

	// --- steps and searches ---------------------------------------------------------------------------

	private int emptyAway;

	/** A step away from the target: the most directly away of a few vanilla away-spots, kept until reached or given up. */
	private StepResult stepAway(LivingEntity target, int range, double speed, long now) {
		if (step != null && step.subtract(creeper.position()).horizontalDistance() < CreeperTuning.STEP_REACHED) {
			step = null;
			return StepResult.REACHED;
		}
		if (step == null) {
			step = awaySpot(target, range, now);
			if (step == null) {
				// a random search: an empty roll is tried again for a moment before it counts
				if (++emptyAway < CreeperTuning.AWAY_RETRY_TICKS) {
					return StepResult.MOVING;
				}
				emptyAway = 0;
				return StepResult.NO_SPOT;
			}
			emptyAway = 0;
			stepKey = BlockPos.containing(step);
			toStep.startNew();
		}
		if (toStep.tick(creeper, stepKey, step, speed, now) == Travel.Step.GAVE_UP) {
			step = null;
			return StepResult.GAVE_UP;
		}
		return StepResult.MOVING;
	}

	private @Nullable Vec3 awaySpot(LivingEntity target, int range, long now) {
		Vec3 from = target.position();
		Vec3 best = null;
		double bestDistance = -1.0;
		for (int i = 0; i < CreeperTuning.AWAY_CANDIDATES; i++) {
			Vec3 away = DefaultRandomPos.getPosAway(creeper, range, Math.max(2, range / 2), from);
			if (away == null || toStep.skipped(BlockPos.containing(away), now)) {
				continue;
			}
			double d = away.distanceToSqr(from);
			if (d > bestDistance) {
				best = away;
				bestDistance = d;
			}
		}
		return best;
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
		boolean seenIt = seesThroughGlass(target);
		if (target.isShiftKeyDown()) {
			if (seenIt && closing > CreeperTuning.SNEAK_CLOSING && distance < CreeperTuning.SNEAK_NOTICE_RANGE
					&& !mind.is(State.HIDE) && !mind.is(State.FLEE) && !mind.is(State.LEAVE)) {
				mind.noticedApproach(creeper.level().getGameTime());
				mind.spot = null;
				nextSearch = ticks;
				go(mind, State.HIDE, "sneaked up on");
			}
			return;
		}
		if (mind.is(State.HIDE)) {
			go(mind, State.WATCH, "stopped sneaking");
		}
		if (seenIt && closing >= CreeperTuning.FLEE_CLOSING && distance < CreeperTuning.FLEE_NOTICE_RANGE && !mind.is(State.FLEE)) {
			flee(mind, distance, "walked at");
		}
	}

	/** Line of sight from its eyes to the target's eyes or middle; glass, panes and bars don't block it. */
	private boolean seesThroughGlass(LivingEntity target) {
		return creeper.hasLineOfSight(target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, target.getEyeY())
				|| creeper.hasLineOfSight(target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, target.getY(0.5));
	}

	private CoverFinder.@Nullable PeekSpot search(CreeperMind mind, LivingEntity target, double distance, long now) {
		Vec3 eye = target.getEyePosition();
		Predicate<BlockPos> skip = cell -> toSpot.skipped(cell, now);
		double far = CreeperTuning.WATCH_RANGE - 1.0;
		return switch (mind.state()) {
			case HIDE -> {
				double min = Math.max(distance + 1.5, CreeperTuning.COVER_MIN_FROM_PLAYER);
				yield find(eye, min, min + 6.5, min + 2.5, skip, now);
			}
			case FLEE -> {
				double min = Math.max(distance + CreeperTuning.FLEE_MIN_GAIN, CreeperTuning.COVER_MIN_FROM_PLAYER);
				double max = Math.min(far, Math.max(Math.max(CreeperTuning.PEEK_MAX_DISTANCE, distance + CreeperTuning.FLEE_MAX_GAIN), min + 4.0));
				yield find(eye, min, max, Math.clamp(distance + CreeperTuning.FLEE_PREFERRED_GAIN, min, max), skip, now);
			}
			case LEAVE -> {
				for (CoverFinder.PeekSpot spot : CoverFinder.findAll(creeper.level(), body(), creeper.blockPosition(), eye,
						CreeperTuning.APPROACH_MIN_DISTANCE, far, Math.min(far, distance + CreeperTuning.FLEE_PREFERRED_GAIN), CreeperTuning.APPROACH_CANDIDATES, skip)) {
					if (CoverFinder.hiddenOutOfSight(creeper.level(), body(), spot, eye) && reachable(spot, now)) {
						yield spot;
					}
				}
				yield null;
			}
			default -> find(eye, ticks < nextApproach ? Math.clamp(distance - 1.0, CreeperTuning.APPROACH_MIN_DISTANCE, CreeperTuning.PEEK_MAX_DISTANCE - 1.0) : CreeperTuning.APPROACH_MIN_DISTANCE,
					CreeperTuning.PEEK_MAX_DISTANCE,
					Math.clamp(distance, CreeperTuning.APPROACH_MIN_DISTANCE + 1.0, CreeperTuning.PEEK_PREFERRED_DISTANCE), skip, now);
		};
	}

	/**
	 * The best of a few spots vanilla's pathfinder reaches; one it can't (behind a wall it can't get round) is skipped as
	 * a walk that gave up would be, so the next search looks past it.
	 */
	private CoverFinder.@Nullable PeekSpot find(Vec3 eye, double min, double max, double preferred, Predicate<BlockPos> skip, long now) {
		for (CoverFinder.PeekSpot spot : CoverFinder.findAll(creeper.level(), body(), creeper.blockPosition(), eye, min, max, preferred,
				CreeperTuning.APPROACH_CANDIDATES, skip)) {
			if (reachable(spot, now)) {
				return spot;
			}
		}
		return null;
	}

	private boolean reachable(CoverFinder.PeekSpot spot, long now) {
		Path path = creeper.getNavigation().createPath(spot.cell(), 0);
		if (path != null && path.canReach()) {
			return true;
		}
		toSpot.giveUp(spot.cell(), now);
		return false;
	}

	/** Caught walking up in the open: back to the spot it came from. */
	private void abortApproach(CreeperMind mind) {
		nextApproach = ticks + CreeperTuning.APPROACH_INTERVAL;
		CoverFinder.PeekSpot back = previous;
		previous = null;
		if (back != null) {
			seek(mind, back, State.SEEK, "caught creeping closer");
		} else {
			creeper.getNavigation().stop();
			mind.spot = null;
			go(mind, State.WATCH, "caught creeping closer");
		}
	}

	/** Creeping closer: a peek spot nearer the target, the one whose route and hidden place are least in its view. */
	private void tryApproach(CreeperMind mind, CoverFinder.PeekSpot current, LivingEntity target, double distance, long now) {
		nextApproach = ticks + CreeperTuning.APPROACH_INTERVAL + creeper.getRandom().nextInt(CreeperTuning.APPROACH_JITTER + 1);
		Vec3 eye = target.getEyePosition();
		List<CoverFinder.PeekSpot> spots = CoverFinder.findAll(creeper.level(), body(), creeper.blockPosition(), eye,
				CreeperTuning.APPROACH_MIN_DISTANCE, distance - CreeperTuning.APPROACH_STEP,
				Math.max(CreeperTuning.APPROACH_MIN_DISTANCE, distance - CreeperTuning.APPROACH_STRIDE), CreeperTuning.APPROACH_CANDIDATES,
				cell -> toSpot.skipped(cell, now));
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
		if (best != null) {
			previous = current;
			mind.setSpot(best, false);
			go(mind, State.APPROACH, "creeps closer");
			walkingTo = best;
			toSpot.startNew();
			toSpot.follow(creeper, bestPath, CreeperTuning.WATCH_SPEED, now);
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
