// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.enderman;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_reworked_mobs.enderman.EndermanMind.State;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Travel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The caretaker's job goal, in place of vanilla's random take-block and leave-block goals: finds a job for its mind
 * ({@link EndermanMind}) and carries it out (specs/endermen/minds.md).
 */
public final class EndermanJobGoal extends Goal {
	private final Enderman enderman;
	private final EndermanMind mind;
	private int nextSearch;
	/** What a vigil stares at: the middle of its cairn. */
	private BlockPos vigilCentre = BlockPos.ZERO;
	/** Where a vigil's gaze rests now (drifts over the cairn). */
	private Vec3 vigilGaze = Vec3.ZERO;
	private int nextGaze;
	/** Leaving: it has teleported away. */
	private boolean leftCairn;
	/** Trampling: since when it has been stepping onto the farmland. */
	private long stepSince;

	public EndermanJobGoal(Enderman enderman, EndermanMind mind) {
		this.enderman = enderman;
		this.mind = mind;
		this.nextSearch = (enderman.getId() & 15);
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (!(enderman.level() instanceof ServerLevel level) || mind.cannot(level) != null) {
			return false;
		}
		if (mind.acting()) {
			return true;
		}
		if (enderman.tickCount < nextSearch) {
			return false;
		}
		nextSearch = enderman.tickCount + EndermanTuning.JOB_SCAN_INTERVAL + enderman.getRandom().nextInt(10);
		return plan(level);
	}

	@Override
	public boolean canContinueToUse() {
		return enderman.level() instanceof ServerLevel level && mind.cannot(level) == null
				&& (mind.acting() || mind.is(State.IDLE) && mind.settling());
	}

	@Override
	public void start() {
		enderman.getNavigation().stop();
		leftCairn = false;
	}

	@Override
	public void stop() {
		if (mind.acting()) {
			mind.go(State.IDLE, mind.target(), "interrupted");
		}
		enderman.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	// planning

	/** Looks for a job; true when it found one the goal carries out. */
	boolean plan(ServerLevel level) {
		long now = level.getGameTime();
		BlockPos here = enderman.blockPosition();
		BlockState carried = enderman.getCarriedBlock();
		RandomSource random = enderman.getRandom();
		Predicate<BlockPos> skip = pos -> mind.skipped(pos, now);
		if (carried == null && mind.is(State.HOLD)) {
			mind.go(State.IDLE, null, "nothing in its hands");
		}
		if (carried != null) {
			CairnSite home = homeSite(level);
			BlockPos spot = EndermanWork.destination(level, here, home, carried, random, skip);
			if (spot != null) {
				mind.go(State.DELIVER, spot, "carries " + name(carried) + " to where it belongs");
				return true;
			}
			CairnSite waitingFor = siteWanting(level, here, home, carried);
			if (waitingFor == null && !TerrainKinds.isNatural(carried)) {
				CairnSite nearest = home != null ? home : CairnSites.nearest(level, here, EndermanTuning.SITE_WORK_RADIUS);
				waitingFor = nearest != null && nearest.uses(carried.getBlock()) ? nearest : null;
			}
			if (waitingFor != null) {
				BlockPos ground = setDownSpot(level, waitingFor, carried, skip);
				if (ground != null) {
					mind.go(State.SET_DOWN, ground, "sets " + name(carried) + " down by its cairn");
					return true;
				}
			}
			if (!kept() && !mind.is(State.HOLD)) {
				mind.go(State.HOLD, null, waitingFor == null ? "nothing needs its " + name(carried) : "no room by its cairn for its " + name(carried));
			}
			return false;
		}
		EndermanWork.Found found = EndermanWork.findWork(level, here, random, EndermanWork.wanted(level, here), skip);
		if (found != null) {
			take(found, "found");
			return true;
		}
		if (random.nextFloat() < EndermanTuning.ERRAND_CHANCE && errand(level, here, skip)) {
			return true;
		}
		CairnSite site = homeSite(level);
		if (site == null || !site.complete(level)) {
			site = CairnSites.nearest(level, here, EndermanTuning.SITE_RADIUS);
		}
		if (site != null && site.complete(level)) {
			BlockPos place = vigilPlace(level, site);
			if (place != null && !skip.test(place)) {
				mind.go(State.VIGIL, place, "keeps vigil at its cairn");
				return true;
			}
		}
		return false;
	}

	private void take(EndermanWork.Found found, String how) {
		if (found.kind() == EndermanWork.Kind.TRAMPLE) {
			mind.go(State.TRAMPLE, found.pos(), how + " farmland that should be dirt");
		} else {
			mind.go(State.TAKE, found.pos(), how + " " + name(enderman.level().getBlockState(found.pos())) + " out of place");
		}
	}

	/** Looks for a block to take or farmland to trample round a random land spot a way off; true when it found one. */
	private boolean errand(ServerLevel level, BlockPos here, Predicate<BlockPos> skip) {
		Vec3 spot = LandRandomPos.getPos(enderman, EndermanTuning.ERRAND_MAX, EndermanTuning.ERRAND_HEIGHT);
		if (spot == null || Mth.lengthSquared(spot.x - enderman.getX(), spot.z - enderman.getZ()) < EndermanTuning.ERRAND_MIN * EndermanTuning.ERRAND_MIN) {
			return false;
		}
		BlockPos there = BlockPos.containing(spot);
		EndermanWork.Found found = EndermanWork.findWork(level, there, enderman.getRandom(), EndermanWork.wanted(level, there), skip);
		if (found == null) {
			return false;
		}
		take(found, "on an errand:");
		return true;
	}

	/** Named, leashed or ridden: it keeps what it holds rather than leave with it. */
	private boolean kept() {
		return enderman.hasCustomName() || enderman.isLeashed() || enderman.isPassenger();
	}

	/** Its home site, if it has one and it is loaded. */
	private @Nullable CairnSite homeSite(ServerLevel level) {
		BlockPos home = enderman instanceof EndermanAccess access ? access.brm$home() : null;
		return home == null || !level.isLoaded(home) ? null : CairnSites.covering(level, home);
	}

	/** The nearest unfinished cairn (its home, or one within SITE_WORK_RADIUS) missing {@code carried}'s block, or null. */
	private static @Nullable CairnSite siteWanting(ServerLevel level, BlockPos here, @Nullable CairnSite home, BlockState carried) {
		if (home != null && home.wants(level, carried.getBlock())) {
			return home;
		}
		CairnSite best = null;
		for (CairnSite site : CairnSites.near(level, here, EndermanTuning.SITE_WORK_RADIUS)) {
			if (site.wants(level, carried.getBlock()) && (best == null || CairnSites.horizontalDistSqr(site.origin(), here) < CairnSites.horizontalDistSqr(best.origin(), here))) {
				best = site;
			}
		}
		return best;
	}

	// carrying it out

	@Override
	public void tick() {
		if (!(enderman.level() instanceof ServerLevel level)) {
			return;
		}
		if (!mind.is(State.LEAVE)) {
			leftCairn = false;
		}
		BlockPos target = mind.target();
		if (mind.settling()) {
			stepSince = level.getGameTime();
			holdStill();
			if (target != null) {
				enderman.getLookControl().setLookAt(Vec3.atCenterOf(target));
			}
			return;
		}
		if (target == null && mind.state() != State.LEAVE) {
			return;
		}
		long now = level.getGameTime();
		switch (mind.state()) {
			case DELIVER, TAKE, SET_DOWN -> {
				Vec3 centre = Vec3.atCenterOf(target);
				if (enderman.getEyePosition().distanceTo(centre) <= EndermanTuning.REACH) {
					holdStill();
					enderman.getLookControl().setLookAt(centre);
					if (mind.travel().pausing(now)) {
						return;
					}
					switch (mind.state()) {
						case DELIVER -> deliver(level, target);
						case SET_DOWN -> setDown(level, target);
						default -> takeBlock(level, target);
					}
				} else {
					approach(level, target, Vec3.atBottomCenterOf(target));
				}
			}
			case TRAMPLE -> {
				if (!level.getBlockState(target).is(Blocks.FARMLAND)) {
					mind.done("the farmland is dirt again");
					return;
				}
				Vec3 on = Vec3.atBottomCenterOf(target.above());
				double across = Mth.length(enderman.getX() - on.x, enderman.getZ() - on.z);
				if (enderman.getBlockX() == target.getX() && enderman.getBlockZ() == target.getZ()) {
					enderman.getNavigation().stop();
					if (enderman.onGround()) {
						enderman.getJumpControl().jump();
					}
					stepSince = now;
				} else if (!enderman.onGround()) {
					stepSince = now;
				} else if (across < 1.6 && Math.abs(enderman.getY() - on.y) < 1.0) {
					// the last step onto it
					enderman.getNavigation().stop();
					enderman.getMoveControl().setWantedPosition(on.x, on.y, on.z, 1.0);
					if (now - stepSince > EndermanTuning.TRAMPLE_STEP_TICKS) {
						stepSince = now;
						blocked(level, "can't step onto the farmland");
					}
				} else {
					stepSince = now;
					approach(level, target.above(), on);
				}
			}
			case LEAVE -> leave(level);
			case VIGIL -> vigil(level, target);
			case TRADE -> {
				holdStill();
				enderman.getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.1, target.getZ() + 0.5);
				if (enderman.position().distanceTo(Vec3.atBottomCenterOf(target)) > EndermanTuning.TRADE_STARE_RANGE) {
					mind.done("broke off its stare");
				}
			}
			default -> {
			}
		}
	}

	/** Walks toward {@code goal} (one path per try); teleports next to the job when far off or stuck, and gives the spot up when it can't. */
	private void approach(ServerLevel level, BlockPos job, Vec3 goal) {
		if (!enderman.onGround() && !enderman.isInLiquid()) {
			return;
		}
		if (enderman.position().distanceTo(goal) > EndermanTuning.TELEPORT_DISTANCE) {
			teleportOrGiveUp(level, job, "far off");
			return;
		}
		Travel.Step step = mind.travel().tick(enderman, job, goal, 1.0, level.getGameTime());
		if (step == Travel.Step.GAVE_UP) {
			mind.giveUp(level, "can't get to its job");
		} else if (step == Travel.Step.WAITING) {
			teleportOrGiveUp(level, job, "stuck");
		}
	}

	private void teleportOrGiveUp(ServerLevel level, BlockPos job, String why) {
		if (teleportWithinReach(level, enderman, job)) {
			mind.travel().restart();
			enderman.getNavigation().stop();
		} else {
			mind.giveUp(level, "nowhere to stand within reach (" + why + ")");
		}
	}

	/** A try at the spot failed (someone in the way): after JOB_TRIES of them it gives the spot up. */
	private void blocked(ServerLevel level, String why) {
		if (mind.travel().fail(mind.target(), level.getGameTime()) == Travel.Step.GAVE_UP) {
			mind.giveUp(level, why);
		}
	}

	/** The beat: no path and no step toward the last one. */
	private void holdStill() {
		enderman.getNavigation().stop();
		enderman.getMoveControl().setWait();
	}

	/** Steps aside from {@code job}: a standing spot within reach, else a random land spot close by. */
	private static void teleportNear(ServerLevel level, Enderman enderman, BlockPos job) {
		if (!teleportWithinReach(level, enderman, job)) {
			Vec3 aside = LandRandomPos.getPos(enderman, 4, 3);
			if (aside != null) {
				enderman.teleport(aside.x, aside.y, aside.z);
			}
		}
	}

	/** Teleports to a free standing spot within reach of {@code job} (on the cairn or a tree's canopy for high blocks); false if there is none. */
	private static boolean teleportWithinReach(ServerLevel level, Enderman enderman, BlockPos job) {
		List<BlockPos> spots = new ArrayList<>();
		Vec3 centre = Vec3.atCenterOf(job);
		double eye = enderman.getEyeHeight();
		AABB jobCell = new AABB(job);
		int s = EndermanTuning.STAND_SEARCH;
		for (BlockPos at : BlockPos.betweenClosed(job.offset(-s, -6, -s), job.offset(s, s, s))) {
			if (at.equals(job) || at.getX() == job.getX() && at.getZ() == job.getZ() && at.getY() < job.getY() && at.getY() >= job.getY() - 3) {
				continue;
			}
			Vec3 feet = Vec3.atBottomCenterOf(at);
			if (feet.add(0.0, eye, 0.0).distanceTo(centre) <= EndermanTuning.REACH && standable(level, enderman, at)
					&& !jobCell.intersects(enderman.getType().getDimensions().makeBoundingBox(feet))) {
				spots.add(at.immutable());
			}
		}
		while (!spots.isEmpty()) {
			BlockPos spot = spots.remove(enderman.getRandom().nextInt(spots.size()));
			if (enderman.teleport(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5)) {
				return true;
			}
		}
		return false;
	}

	/** A sturdy floor, room for an enderman's 2.9-block height, and no water. */
	private static boolean standable(ServerLevel level, Enderman enderman, BlockPos feet) {
		BlockPos below = feet.below();
		if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) || !level.getFluidState(feet).isEmpty()) {
			return false;
		}
		AABB box = enderman.getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(feet));
		return level.noCollision(enderman, box) && !level.containsAnyLiquid(box);
	}

	/** True when it stands in {@code pos} itself and found nowhere within reach to step to. */
	private boolean inTheSpot(ServerLevel level, BlockPos pos) {
		return enderman.getBoundingBox().intersects(new AABB(pos)) && !teleportWithinReach(level, enderman, pos);
	}

	private void deliver(ServerLevel level, BlockPos pos) {
		BlockState carried = enderman.getCarriedBlock();
		if (carried == null) {
			mind.done("has nothing to put in");
			return;
		}
		BlockState placed = EndermanWork.placement(level, pos, carried);
		if (placed == null) {
			mind.done("the spot doesn't need it now");
			nextSearch = enderman.tickCount + EndermanTuning.JOB_BEAT;
			return;
		}
		AABB cell = new AABB(pos);
		List<Entity> inTheWay = level.getEntities(enderman, cell);
		if (!inTheWay.isEmpty() && inTheWay.stream().allMatch(e -> e instanceof Enderman other && EndermanMind.of(other) != null)) {
			inTheWay.forEach(e -> teleportNear(level, (Enderman) e, pos));
			inTheWay = level.getEntities(enderman, cell);
		}
		if (!inTheWay.isEmpty() || inTheSpot(level, pos)) {
			blocked(level, "someone stands where its block goes");
			return;
		}
		placed = Block.updateFromNeighbourShapes(placed, level, pos);
		level.setBlockAndUpdate(pos, placed);
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(enderman, placed));
		enderman.setCarriedBlock(null);
		mind.done("put " + name(placed) + " in");
		nextSearch = enderman.tickCount + EndermanTuning.JOB_BEAT;
	}

	private void takeBlock(ServerLevel level, BlockPos pos) {
		BlockState real = level.getBlockState(pos);
		BlockState target = TargetWorld.target(level, pos);
		if (enderman.getCarriedBlock() != null || real.isAir() || target == null || TerrainKinds.matches(real, target)
				|| !(real.is(Blocks.FARMLAND) || TerrainKinds.clearable(level, pos, real) || EndermanWork.readyCairnBlock(level, pos, real, p -> mind.skipped(p, level.getGameTime())))) {
			mind.done("nothing to take there now");
			return;
		}
		level.removeBlock(pos, false);
		level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(enderman, real));
		enderman.setCarriedBlock(real);
		mind.done("took " + name(real));
		// next look: once the beat is over
		nextSearch = enderman.tickCount + EndermanTuning.JOB_BEAT;
	}

	/** Sets its carried block down at {@code pos} as it is. */
	private void setDown(ServerLevel level, BlockPos pos) {
		BlockState carried = enderman.getCarriedBlock();
		if (carried == null || !groundFor(level, pos, carried)) {
			mind.done("the ground there changed");
			nextSearch = enderman.tickCount + EndermanTuning.JOB_BEAT;
			return;
		}
		if (!level.getEntities(enderman, new AABB(pos)).isEmpty() || inTheSpot(level, pos)) {
			blocked(level, "something lies where it would set its block down");
			return;
		}
		BlockState placed = Block.updateFromNeighbourShapes(carried, level, pos);
		level.setBlockAndUpdate(pos, placed);
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(enderman, placed));
		enderman.setCarriedBlock(null);
		mind.done("set " + name(placed) + " down");
		nextSearch = enderman.tickCount + EndermanTuning.JOB_BEAT;
	}

	/** After its beat it teleports away from its cairn with its block, retrying until a jump lands (its mind vanishes it later); a kept one holds on instead. */
	private void leave(ServerLevel level) {
		holdStill();
		if (!leftCairn) {
			if (kept()) {
				leftCairn = true;
				mind.go(State.IDLE, null, "kept: holds its block");
				return;
			}
			CairnSite from = homeSite(level);
			if (from == null) {
				from = CairnSites.nearest(level, enderman.blockPosition(), EndermanTuning.SITE_WORK_RADIUS);
			}
			Vec3 away = from == null ? enderman.position() : Vec3.atBottomCenterOf(from.origin());
			Vec3 spot = LandRandomPos.getPosAway(enderman, EndermanTuning.LEAVE_DISTANCE_MIN / Mth.SQRT_OF_TWO, EndermanTuning.LEAVE_DISTANCE_MAX,
					EndermanTuning.LEAVE_HEIGHT, away);
			leftCairn = spot != null && enderman.teleport(spot.x, spot.y, spot.z);
		}
	}

	private void vigil(ServerLevel level, BlockPos place) {
		CairnSite site = CairnSites.covering(level, vigilCentre);
		if (site == null || mind.ticksIn() % 20 == 0 && !site.complete(level)) {
			mind.done("its cairn is no longer whole");
			return;
		}
		Vec3 at = Vec3.atBottomCenterOf(place);
		if (enderman.position().distanceToSqr(at) > 1.0) {
			approach(level, place, at);
		} else {
			enderman.getNavigation().stop();
		}
		if (enderman.tickCount >= nextGaze || vigilGaze == Vec3.ZERO) {
			RandomSource random = enderman.getRandom();
			double half = site.box().getYSpan() / 2.0;
			vigilGaze = Vec3.atCenterOf(vigilCentre).add((random.nextDouble() - 0.5) * EndermanTuning.VIGIL_GAZE_SPREAD, (random.nextDouble() - 0.5) * half * 2.0,
					(random.nextDouble() - 0.5) * EndermanTuning.VIGIL_GAZE_SPREAD);
			nextGaze = enderman.tickCount + Mth.nextInt(random, EndermanTuning.VIGIL_GAZE_MIN_TICKS, EndermanTuning.VIGIL_GAZE_MAX_TICKS);
		}
		enderman.getLookControl().setLookAt(vigilGaze.x, vigilGaze.y, vigilGaze.z, 3.0F, 3.0F);
	}

	/** A spot on the ground SET_DOWN_GAP_MIN-MAX outside {@code site}'s footprint where {@code carried} can lie, or null. */
	private @Nullable BlockPos setDownSpot(ServerLevel level, CairnSite site, BlockState carried, Predicate<BlockPos> skip) {
		RandomSource random = enderman.getRandom();
		for (int i = 0; i < 12; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double radius = site.radius() + 0.5 + Mth.nextInt(random, EndermanTuning.SET_DOWN_GAP_MIN, EndermanTuning.SET_DOWN_GAP_MAX);
			int x = Mth.floor(site.origin().getX() + 0.5 + Math.cos(angle) * radius);
			int z = Mth.floor(site.origin().getZ() + 0.5 + Math.sin(angle) * radius);
			if (!level.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			BlockPos pad = site.tradeSpot();
			if (Math.abs(pos.getY() - site.origin().getY()) <= 4 && (pad == null || pad.distSqr(pos) > 9.0) && !skip.test(pos) && groundFor(level, pos, carried)) {
				return pos;
			}
		}
		return null;
	}

	/** Open ground outside every cairn where {@code carried} can lie and later counts as out of place. */
	private static boolean groundFor(ServerLevel level, BlockPos pos, BlockState carried) {
		BlockPos below = pos.below();
		BlockState target = TargetWorld.target(level, pos);
		return level.getBlockState(pos).isAir() && level.getFluidState(pos).isEmpty() && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
				&& carried.canSurvive(level, pos) && target != null && target.isAir() && EndermanWork.offCairn(level, pos);
	}

	/**
	 * Its place in the ring around a complete cairn: VIGIL_GAP outside the footprint, at an angle fixed by its id (so
	 * the ring spreads out and each keeps its place), on the ground there. Also sets what it stares at (the cairn's
	 * middle). Null when no standable spot is found near that angle.
	 */
	private @Nullable BlockPos vigilPlace(ServerLevel level, CairnSite site) {
		double radius = site.radius() + EndermanTuning.VIGIL_GAP + 0.5;
		double base = enderman.getId() * 2.399963; // golden angle
		for (int i = 0; i < 6; i++) {
			double angle = base + i * 0.35;
			int x = Mth.floor(site.origin().getX() + 0.5 + Math.cos(angle) * radius);
			int z = Mth.floor(site.origin().getZ() + 0.5 + Math.sin(angle) * radius);
			if (!level.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			BlockPos feet = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (Math.abs(feet.getY() - site.origin().getY()) <= 4 && standable(level, enderman, feet)) {
				int top = site.box().maxY();
				vigilCentre = new BlockPos(site.origin().getX(), (site.origin().getY() + top) / 2, site.origin().getZ());
				vigilGaze = Vec3.ZERO;
				return feet;
			}
		}
		return null;
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}
}
