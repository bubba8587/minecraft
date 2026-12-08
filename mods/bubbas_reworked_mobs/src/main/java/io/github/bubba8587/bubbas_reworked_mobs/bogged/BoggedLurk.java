// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.bogged;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_reworked_mobs.sense.Gaze;
import io.github.bubba8587.bubbas_reworked_mobs.sense.Warded;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Travel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The bogged's lurking mind: hide in swamp water or mud near a player and ambush (specs/undead/variants.md "Bogged").
 */
public final class BoggedLurk {
	enum State {
		/** Vanilla AI; looks for a hiding spot near a survival player. */
		IDLE,
		/** Walking to its hiding spot. */
		TRAVEL,
		/** Crouched in hiding, holding its fire. */
		LURK,
		/** Ambushed: vanilla's bow fight, then back to hiding. */
		HUNT
	}

	/** Whom it hides from and ambushes: vanilla's combat rules (no creative or spectator players), at vanilla's sneaking and invisibility ranges. */
	private static final TargetingConditions NOTICE = TargetingConditions.forCombat().range(BoggedTuning.NOTICE_RANGE).ignoreLineOfSight();
	private static final TargetingConditions FOE = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();

	private static final class Mind {
		final Phases<State> phases;
		final Travel<BlockPos> travel = new Travel<>(BoggedTuning.PATH_TRIES, BoggedTuning.SPOT_FORGET_TICKS, BoggedTuning.PATH_PAUSE_TICKS);
		@Nullable BlockPos spot;
		long lastTarget;
		int hurtSeen;
		boolean judging;

		Mind(Bogged bogged) {
			hurtSeen = bogged.getLastHurtByMobTimestamp();
			phases = Phases.of("bogged", State.class)
					.openEnded(State.IDLE, "vanilla AI; looks for a hiding spot once a second near a survival player")
					.limit(State.TRAVEL, BoggedTuning.TRAVEL_TIMEOUT, State.IDLE)
					.beat(State.TRAVEL, BoggedTuning.TRAVEL_BEAT)
					.openEnded(State.LURK, "crouched in hiding, waits for a turned back; checks who looks every 4 ticks")
					.limit(State.HUNT, BoggedTuning.HUNT_LIMIT, State.IDLE)
					.beat(State.HUNT, BoggedTuning.AMBUSH_BEAT)
					.start(State.IDLE)
					.track(bogged);
		}
	}

	private static final Map<Bogged, Mind> MINDS = new WeakHashMap<>();

	private BoggedLurk() {
	}

	private static Mind mind(Bogged bogged) {
		return MINDS.computeIfAbsent(bogged, Mind::new);
	}

	/** Refuses vanilla targeting while walking to or crouched in a hiding spot. */
	public static boolean mayTarget(Bogged bogged) {
		Mind mind = MINDS.get(bogged);
		if (mind == null || mind.judging) {
			return true;
		}
		return !mind.phases.is(State.TRAVEL) && !mind.phases.is(State.LURK);
	}

	/** Walking to or crouched in its hiding spot: the fire ward waits. */
	public static boolean atWork(Bogged bogged) {
		Mind mind = MINDS.get(bogged);
		return mind != null && (mind.phases.is(State.TRAVEL) || mind.phases.is(State.LURK));
	}

	/** Whether this bogged is lurking right now (tests). */
	public static boolean isLurking(Bogged bogged) {
		Mind mind = MINDS.get(bogged);
		return mind != null && mind.phases.is(State.LURK);
	}

	/** Its mind's state name, or "none" (tests). */
	public static String state(Bogged bogged) {
		Mind mind = MINDS.get(bogged);
		return mind == null ? "none" : mind.phases.state().name();
	}

	/** Its hiding spot, or null (tests). */
	public static @Nullable BlockPos spot(Bogged bogged) {
		Mind mind = MINDS.get(bogged);
		return mind == null ? null : mind.spot;
	}

	/** Puts it straight into hiding at {@code spot} (tests, previews). */
	public static void lurkAt(Bogged bogged, BlockPos spot) {
		Mind mind = mind(bogged);
		mind.spot = spot.immutable();
		mind.hurtSeen = bogged.getLastHurtByMobTimestamp();
		mind.phases.go(State.LURK, "set lurking (test)");
		bogged.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, bogged.getYRot(), 0.0F);
	}

	/** Sends it walking to {@code spot} (tests). */
	public static void travelTo(Bogged bogged, BlockPos spot) {
		Mind mind = mind(bogged);
		mind.spot = spot.immutable();
		mind.hurtSeen = bogged.getLastHurtByMobTimestamp();
		mind.travel.restart();
		mind.phases.go(State.TRAVEL, "sent to a spot (test)");
	}

	public static void tick(ServerLevel level, Bogged bogged) {
		if (bogged.isNoAi() || bogged.entityTags().contains(BoggedTuning.VANILLA_TAG)
				|| bogged.entityTags().contains(io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning.CAMP_TAG)) {
			return;
		}
		Mind mind = mind(bogged);
		long now = level.getGameTime();
		if (bogged.isPassenger()) {
			if (!mind.phases.is(State.IDLE)) {
				toIdle(bogged, mind, "it's riding something");
			}
			return;
		}
		State before = mind.phases.state();
		mind.phases.tick();
		if (before == State.TRAVEL && !mind.phases.is(State.TRAVEL) && mind.spot != null) {
			// Travel timed out: skip that spot for a while.
			mind.travel.giveUp(mind.spot, now);
			mind.spot = null;
		}
		if (!mind.phases.is(State.IDLE) && Warded.mover(bogged, 0) != null) {
			posture(bogged, Pose.STANDING);
			mind.spot = null;
			mind.phases.go(State.IDLE, "warded off: the ward's goal has its legs");
		}
		switch (mind.phases.state()) {
			case IDLE -> idle(level, bogged, mind, now);
			case TRAVEL -> travel(level, bogged, mind, now);
			case LURK -> lurk(level, bogged, mind, now);
			case HUNT -> hunt(bogged, mind, now);
		}
	}

	private static void toIdle(Bogged bogged, Mind mind, String why) {
		posture(bogged, Pose.STANDING);
		mind.spot = null;
		bogged.getNavigation().stop();
		mind.phases.go(State.IDLE, why);
	}

	private static void idle(ServerLevel level, Bogged bogged, Mind mind, long now) {
		posture(bogged, Pose.STANDING);
		mind.hurtSeen = bogged.getLastHurtByMobTimestamp();
		if ((now + bogged.getId()) % BoggedTuning.SEARCH_INTERVAL != 0 || bogged.getTarget() != null || Warded.mover(bogged, 0) != null) {
			return;
		}
		Player player = nearestSurvival(level, bogged);
		if (player == null) {
			return;
		}
		BlockPos spot = findSpot(level, bogged, player, null, pos -> mind.travel.skipped(pos, now), bogged.getRandom());
		if (spot != null) {
			mind.spot = spot;
			mind.travel.restart();
			mind.phases.go(State.TRAVEL, "a player is near");
		}
	}

	private static void travel(ServerLevel level, Bogged bogged, Mind mind, long now) {
		posture(bogged, Pose.STANDING);
		LivingEntity attacker = hitBy(level, bogged, mind);
		if (attacker != null) {
			ambush(bogged, mind, attacker, now, "hit on its way");
			return;
		}
		bogged.setTarget(null);
		BlockPos spot = mind.spot;
		Player player = nearestSurvival(level, bogged);
		if (spot == null || player == null) {
			toIdle(bogged, mind, spot == null ? "no spot" : "no player near");
			return;
		}
		if (mind.phases.settling()) {
			bogged.getNavigation().stop();
			bogged.getLookControl().setLookAt(player, 30.0F, 30.0F);
			return;
		}
		Vec3 centre = Vec3.atBottomCenterOf(spot);
		double dx = centre.x - bogged.getX();
		double dz = centre.z - bogged.getZ();
		if (dx * dx + dz * dz < BoggedTuning.ARRIVE_DISTANCE * BoggedTuning.ARRIVE_DISTANCE && Math.abs(centre.y - bogged.getY()) < 1.5) {
			mind.travel.arrived();
			bogged.getNavigation().stop();
			mind.phases.go(State.LURK, "arrived");
			return;
		}
		if (mind.travel.tick(bogged, spot, centre, BoggedTuning.TRAVEL_SPEED, now) == Travel.Step.GAVE_UP) {
			toIdle(bogged, mind, "can't reach its spot");
		}
	}

	private static void lurk(ServerLevel level, Bogged bogged, Mind mind, long now) {
		BlockPos spot = mind.spot;
		if (spot == null) {
			toIdle(bogged, mind, "no spot");
			return;
		}
		LivingEntity attacker = hitBy(level, bogged, mind);
		if (attacker != null) {
			ambush(bogged, mind, attacker, now, "hit in hiding");
			return;
		}
		bogged.getNavigation().stop();
		bogged.setTarget(null);
		posture(bogged, Pose.CROUCHING);
		Vec3 centre = Vec3.atBottomCenterOf(spot);
		if (bogged.position().distanceToSqr(centre.x, bogged.getY(), centre.z) > BoggedTuning.PUSHED_OFF_DISTANCE * BoggedTuning.PUSHED_OFF_DISTANCE) {
			mind.travel.restart();
			mind.phases.go(State.TRAVEL, "pushed off its spot");
			return;
		}
		if ((now + bogged.getId()) % BoggedTuning.SEARCH_INTERVAL == 0 && !spot.equals(hideAt(level, spot.getX(), spot.getZ(), spot.getY()))) {
			toIdle(bogged, mind, "its spot is no longer a hiding place");
			return;
		}
		// Held at its spot (a gentle spring, so pushes and water don't carry it off).
		Vec3 pull = centre.subtract(bogged.position()).multiply(0.15, 0.0, 0.15);
		bogged.setDeltaMovement(bogged.getDeltaMovement().multiply(0.5, 1.0, 0.5).add(pull));
		if ((now + bogged.getId()) % BoggedTuning.WATCH_INTERVAL != 0) {
			return;
		}
		Player nearest = nearestSurvival(level, bogged);
		if (nearest == null) {
			return;
		}
		boolean seen = false;
		for (Player player : nearbySurvival(level, bogged, mind)) {
			// Its edges as this player sees them.
			Vec3[] points = Gaze.bodyPoints(bogged.position(), bogged.getBbWidth(), bogged.getBbHeight(), bogged.getEyeHeight(), player.getEyePosition());
			double d = Math.sqrt(player.distanceToSqr(bogged));
			boolean faces = Gaze.looksAt(level, player, BoggedTuning.BACK_TURNED_HALF_ANGLE, false, points);
			if (d < BoggedTuning.TOO_CLOSE || (d < BoggedTuning.AMBUSH_RANGE && !faces && bogged.hasLineOfSight(player))) {
				ambush(bogged, mind, player, now, d < BoggedTuning.TOO_CLOSE ? "someone came too close" : "a back turned");
				return;
			}
			seen |= Gaze.looksAt(level, player, BoggedTuning.UNSEEN_HALF_ANGLE, true, points);
		}
		// Unseen, it slips away to another spot periodically (often once its player has moved off).
		double fromSpot = Math.sqrt(nearest.distanceToSqr(centre));
		int oneIn = fromSpot > BoggedTuning.FOLLOW_DISTANCE ? BoggedTuning.MOVE_ONE_IN_FOLLOWING : BoggedTuning.MOVE_ONE_IN;
		if (!seen && bogged.getRandom().nextInt(oneIn) == 0) {
			BlockPos next = findSpot(level, bogged, nearest, spot, pos -> mind.travel.skipped(pos, now), bogged.getRandom());
			if (next != null) {
				mind.spot = next;
				mind.travel.restart();
				mind.phases.go(State.TRAVEL, "moves on unseen");
			}
		}
	}

	private static void hunt(Bogged bogged, Mind mind, long now) {
		posture(bogged, Pose.STANDING);
		mind.hurtSeen = bogged.getLastHurtByMobTimestamp();
		LivingEntity target = bogged.getTarget();
		if (mind.phases.settling()) {
			// The ambush: it stands and turns on its target before vanilla's bow fight moves it.
			bogged.getNavigation().stop();
			if (target != null) {
				bogged.getLookControl().setLookAt(target, 30.0F, 30.0F);
			}
			return;
		}
		if (target != null) {
			mind.lastTarget = now;
		} else if (now - mind.lastTarget > BoggedTuning.HUNT_LINGER) {
			toIdle(bogged, mind, "lost its target");
		}
	}

	private static @Nullable LivingEntity hitBy(ServerLevel level, Bogged bogged, Mind mind) {
		int stamp = bogged.getLastHurtByMobTimestamp();
		if (stamp == mind.hurtSeen) {
			return null;
		}
		mind.hurtSeen = stamp;
		LivingEntity attacker = bogged.getLastHurtByMob();
		if (attacker == null || !attacker.isAlive()) {
			return null;
		}
		mind.judging = true;
		try {
			return FOE.test(level, bogged, attacker) ? attacker : null;
		} finally {
			mind.judging = false;
		}
	}

	private static @Nullable Player nearestSurvival(ServerLevel level, Bogged bogged) {
		Mind mind = MINDS.get(bogged);
		if (mind != null) {
			mind.judging = true;
		}
		try {
			return level.getNearestPlayer(NOTICE, bogged);
		} finally {
			if (mind != null) {
				mind.judging = false;
			}
		}
	}

	private static java.util.List<Player> nearbySurvival(ServerLevel level, Bogged bogged, Mind mind) {
		mind.judging = true;
		try {
			return level.getNearbyPlayers(NOTICE, bogged, bogged.getBoundingBox().inflate(BoggedTuning.NOTICE_RANGE));
		} finally {
			mind.judging = false;
		}
	}

	private static void ambush(Bogged bogged, Mind mind, LivingEntity target, long now, String why) {
		if (mind.phases.is(State.LURK) && target instanceof net.minecraft.server.level.ServerPlayer player) {
			io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(player, "bogged_ambush");
		}
		posture(bogged, Pose.STANDING);
		mind.lastTarget = now;
		mind.phases.go(State.HUNT, why);
		bogged.setTarget(target);
		bogged.playAmbientSound();
	}

	private static void posture(Bogged bogged, Pose pose) {
		if (bogged.getPose() != pose) {
			bogged.setPose(pose);
		}
	}

	/**
	 * A hiding spot near {@code player} within reach of the bogged, skipping {@code skipped}; the feet block, or null.
	 */
	public static @Nullable BlockPos findSpot(Level level, Bogged bogged, Player player, @Nullable BlockPos avoid, Predicate<BlockPos> skipped,
			RandomSource random) {
		BlockPos best = null;
		int bestScore = Integer.MAX_VALUE;
		for (int i = 0; i < BoggedTuning.SPOT_COLUMNS; i++) {
			double a = random.nextDouble() * Math.PI * 2.0;
			double r = BoggedTuning.SPOT_MIN + random.nextDouble() * (BoggedTuning.SPOT_MAX - BoggedTuning.SPOT_MIN);
			int x = (int) Math.floor(player.getX() + Math.cos(a) * r);
			int z = (int) Math.floor(player.getZ() + Math.sin(a) * r);
			if (!level.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			BlockPos feet = hideAt(level, x, z, player.getBlockY());
			if (feet == null || (avoid != null && feet.distManhattan(avoid) < 4) || skipped.test(feet)
					|| feet.distToCenterSqr(bogged.position()) > BoggedTuning.SPOT_TRAVEL * BoggedTuning.SPOT_TRAVEL) {
				continue;
			}
			int score = (level.getBlockState(feet.above()).getFluidState().isEmpty() ? 2 : 0) + (int) Math.abs(r - BoggedTuning.SPOT_BEST);
			if (score < bestScore) {
				bestScore = score;
				best = feet;
			}
		}
		return best;
	}

	/** The feet block of a hiding spot in this column near {@code aroundY}, or null. */
	public static @Nullable BlockPos hideAt(Level level, int x, int z, int aroundY) {
		int top = Math.min(level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, aroundY + BoggedTuning.SPOT_HEIGHT);
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, top, z);
		for (int y = top; y >= aroundY - BoggedTuning.SPOT_HEIGHT; y--) {
			at.setY(y);
			BlockState state = level.getBlockState(at);
			BlockState above = level.getBlockState(at.above());
			if (!above.getFluidState().isEmpty() || !above.getCollisionShape(level, at.above()).isEmpty()) {
				continue; // not a surface open to the air
			}
			BlockPos surface = at.immutable();
			if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
				// Water: the floor 1 or 2 below the surface.
				for (int depth = 1; depth <= 2; depth++) {
					BlockPos floor = surface.below(depth);
					BlockState f = level.getBlockState(floor);
					if (!f.getFluidState().isEmpty()) {
						continue;
					}
					return f.isFaceSturdy(level, floor, net.minecraft.core.Direction.UP) || f.is(Blocks.MUD) ? floor.above() : null;
				}
				return null;
			}
			if (state.is(Blocks.MUD) && level.getBlockState(surface.above(2)).getCollisionShape(level, surface.above(2)).isEmpty()) {
				for (BlockPos n : new BlockPos[] { surface.above().north(), surface.above().south(), surface.above().east(), surface.above().west() }) {
					BlockState plant = level.getBlockState(n);
					if (plant.is(Blocks.SUGAR_CANE) || plant.is(Blocks.TALL_GRASS) || plant.is(Blocks.LARGE_FERN)
							|| plant.is(BlockTags.REPLACEABLE) && !plant.isAir() && plant.getFluidState().isEmpty()) {
						return surface.above();
					}
				}
				return null;
			}
		}
		return null;
	}
}
