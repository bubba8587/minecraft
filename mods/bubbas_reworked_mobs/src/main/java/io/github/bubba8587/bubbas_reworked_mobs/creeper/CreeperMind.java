// dte:C1,B17,B18,B19
package io.github.bubba8587.bubbas_reworked_mobs.creeper;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorMobs;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One creeper's mind (specs/creepers/minds.md): what it is doing (a {@link Phases}), its senses and the startle meter.
 * Server side only, not saved. Ticked from {@code CreeperMixin}; its goals ({@link CreeperFuseGoal},
 * {@link CreeperWatchGoal}) act on its state.
 */
public final class CreeperMind {
	/** What the creeper is doing. */
	public enum State {
		/** Nothing to watch: vanilla's strolling and looking around. */
		IDLE,
		/** At its peek spot, or looking for one. */
		WATCH,
		/** Walking to a peek spot. */
		SEEK,
		/** Creeping to closer cover. */
		APPROACH,
		/** Running from a player. */
		FLEE,
		/** Backing behind cover from a sneaking player. */
		HIDE,
		/** No cover anywhere: holding its distance in the open. */
		OPEN,
		/** In the open: a step back from its target. */
		BACK_OFF,
		/** In the open: walking toward its target to see it again. */
		CLOSE_IN,
		/** Building its own cover (CreeperPillar). */
		BUILD,
		/** By day: heading out of sight to go. */
		LEAVE,
		/** The hiss: vanilla's swell. */
		HISS
	}

	/** What catches a creeper's eye: vanilla's non-combat test (no spectators; sneaking, invisible or creeper-headed players closer), never another creeper. */
	private static final TargetingConditions NOTICE = TargetingConditions.forNonCombat().range(CreeperTuning.WATCH_RANGE).ignoreLineOfSight()
			.selector(CreeperMind::creeperCares);
	/** What it keeps watching (and turns to when hit): the same test over WATCH_KEEP_RANGE, so a sneaking player stays watched to WATCH_RANGE. */
	private static final TargetingConditions KEEP = TargetingConditions.forNonCombat().range(CreeperTuning.WATCH_KEEP_RANGE).ignoreLineOfSight()
			.selector(CreeperMind::creeperCares);
	/** Players who could see it vanish (no spectators). */
	private static final TargetingConditions SEES_IT = TargetingConditions.forNonCombat().range(CreeperTuning.LEAVE_SEEN_RANGE)
			.ignoreLineOfSight().ignoreInvisibilityTesting();

	private final Creeper creeper;
	private final Phases<State> phases;
	private @Nullable Listener listener;
	private float meter;
	/** Who shot it last, until the watch goal sends it running; and whether it was hurt since the watch goal last looked. */
	private @Nullable LivingEntity shotBy;
	private boolean hit;
	/** Game time it was last running from a player. */
	private long chasedAt = Long.MIN_VALUE / 2;
	private boolean hitDuringHiss;
	private @Nullable LivingEntity hissTarget;
	private @Nullable LivingEntity watched;
	private long watchedSince;
	private @Nullable LivingEntity startler;
	/** Positions at the last motion scan, by entity id (speeds are measured across one scan). */
	private Int2ObjectMap<Vec3> lastPositions = new Int2ObjectOpenHashMap<>();
	/** Projectiles already counted (a near-miss or a hit), by id, with the game time they were counted. */
	private final Int2LongMap countedProjectiles = new Int2LongOpenHashMap();
	/** The watch spot, kept here so a spawner can hand a fresh creeper its spot. */
	CoverFinder.@Nullable PeekSpot spot;
	boolean spotReached;
	/** Pillar creeper: game time it may plan its next pillar, and the base of the last one it built. */
	long nextPillarTime = Long.MIN_VALUE;
	@Nullable BlockPos pillar;
	private long lastNoticedApproach = -1L;
	/** Game time its watched player last looked toward it (never: Long.MIN_VALUE). */
	private long lastLookedAt = Long.MIN_VALUE;
	/** Leaving by day (watchers only): ticks until it is due to leave (-1: not counting, 0: due). */
	private int leaveCountdown = -1;

	/** The watch goal's tidy-up when the mind leaves or enters a state, however it ends (timeouts included). */
	interface Listener {
		void left(State from, String why);

		void entered(State to, String why);
	}

	public CreeperMind(Creeper creeper) {
		this.creeper = creeper;
		Phases.Builder<State> builder = Phases.of("creeper", State.class)
				.openEnded(State.IDLE, "nothing to watch: vanilla's strolling and looking around run")
				.openEnded(State.WATCH, "stands guard at its peek spot, or looks for one once a second; re-checks the spot every 10 ticks")
				.limit(State.SEEK, CreeperTuning.SEEK_TICKS, State.WATCH)
				.beat(State.SEEK, CreeperTuning.NOTICE_BEAT)
				.limit(State.APPROACH, CreeperTuning.APPROACH_TICKS, State.WATCH)
				.limit(State.FLEE, CreeperTuning.FLEE_TICKS, State.WATCH)
				.beat(State.FLEE, CreeperTuning.NOTICE_BEAT)
				.limit(State.HIDE, CreeperTuning.HIDE_TICKS, State.WATCH)
				.beat(State.HIDE, CreeperTuning.NOTICE_BEAT)
				.openEnded(State.OPEN, "stands guard in the open at its distance; looks for cover once a second")
				.limit(State.BACK_OFF, CreeperTuning.BACK_OFF_TICKS, State.OPEN)
				.beat(State.BACK_OFF, CreeperTuning.NOTICE_BEAT)
				.limit(State.CLOSE_IN, CreeperTuning.CLOSE_IN_TICKS, State.OPEN)
				.beat(State.CLOSE_IN, CreeperTuning.NOTICE_BEAT)
				.limit(State.BUILD, CreeperTuning.BUILD_TICKS, State.WATCH)
				.limit(State.LEAVE, CreeperTuning.LEAVE_TICKS, State.WATCH)
				.beat(State.LEAVE, CreeperTuning.LEAVE_BEAT)
				.limit(State.HISS, CreeperTuning.HISS_TICKS, State.WATCH)
				.onExit(State.HISS, why -> calmDown());
		for (State state : State.values()) {
			builder.onExit(state, why -> {
				if (listener != null) {
					listener.left(state, why);
				}
			}).onEnter(state, why -> {
				if (listener != null) {
					listener.entered(state, why);
				}
			});
		}
		this.phases = builder.start(State.IDLE);
		if (!creeper.level().isClientSide()) {
			phases.track(creeper);
		}
	}

	/** Whether this creeper behaves as a watcher at all: charged creepers stay vanilla, blinded ones can't see motion, a Fabricator's switched-off one has no mind running. */
	public static boolean active(Creeper creeper) {
		return !creeper.isPowered() && !creeper.hasEffect(MobEffects.BLINDNESS) && !FabricatorMobs.isDeactivated(creeper);
	}

	// --- state ---------------------------------------------------------------------------------

	public State state() {
		return phases.state();
	}

	public boolean is(State state) {
		return phases.is(state);
	}

	/** In its entry beat: it stands still and stares, and doesn't act yet. */
	public boolean settling() {
		return phases.settling();
	}

	public Phases<State> phases() {
		return phases;
	}

	void go(State next, String why) {
		phases.go(next, why);
	}

	void listen(Listener listener) {
		this.listener = listener;
	}

	public float meter() {
		return meter;
	}

	public boolean isFusing() {
		return phases.is(State.HISS);
	}


	public boolean wasHitDuringFuse() {
		return hitDuringHiss;
	}

	public @Nullable LivingEntity watched() {
		return watched;
	}

	/** Who set the hiss off (fixed for the hiss), else who startled it last, else what it watches. */
	public @Nullable LivingEntity startler() {
		if (phases.is(State.HISS)) {
			return hissTarget;
		}
		return startler != null ? startler : watched;
	}

	public void watch(LivingEntity entity, long gameTime) {
		if (watched != entity) {
			watched = entity;
			watchedSince = gameTime;
			spot = null;
			spotReached = false;
			if (!phases.is(State.HISS) && !phases.is(State.LEAVE)) {
				phases.go(State.WATCH, "watches " + entity.getName().getString());
			}
		}
	}

	/** Its current watch spot, if any. */
	public CoverFinder.@Nullable PeekSpot spot() {
		return spot;
	}

	/** Whether it has walked to its spot (and now only slides between half-hidden and hidden). */
	public boolean spotReached() {
		return spot != null && spotReached;
	}

	public void setSpot(CoverFinder.PeekSpot spot, boolean reached) {
		this.spot = spot;
		this.spotReached = reached;
	}

	/** Whether it found no cover at all and holds the open-ground stance (C5). */
	public boolean openGround() {
		return phases.is(State.OPEN) || phases.is(State.BACK_OFF) || phases.is(State.CLOSE_IN);
	}

	/** The bottom block of the last pillar it built (null: none). */
	public @Nullable BlockPos pillar() {
		return pillar;
	}

	/** Game time it last noticed a player coming at it (ran off or backed behind cover); -1 if never. */
	public long lastNoticedApproach() {
		return lastNoticedApproach;
	}

	void noticedApproach(long gameTime) {
		lastNoticedApproach = gameTime;
	}

	/** Its watched player looked toward it now. */
	void lookedAt(long gameTime) {
		lastLookedAt = gameTime;
	}

	/** Whether it is leaving (a mod-spawned watcher by day): it heads out of sight and is gone once no one can see it. */
	public boolean leaving() {
		return phases.is(State.LEAVE);
	}

	/** Makes it due to leave in {@code ticks} (by day it otherwise picks a random moment itself). */
	public void leaveIn(int ticks) {
		leaveCountdown = Math.max(0, ticks);
	}

	// --- the startle meter -----------------------------------------------------------------------

	/** Adds startle points from {@code source} (null for unknown); a full meter lights the hiss. */
	public void startle(float points, @Nullable Entity source) {
		if (phases.is(State.HISS)) {
			return;
		}
		if (source instanceof LivingEntity living) {
			startler = living;
		}
		meter = Math.clamp(meter + points, 0.0F, CreeperTuning.METER_FULL);
		if (meter >= CreeperTuning.METER_FULL) {
			hissTarget = startler != null ? startler : watched;
			hitDuringHiss = false;
			phases.go(State.HISS, "startled by " + (hissTarget == null ? "something" : hissTarget.getName().getString()));
		}
	}

	/**
	 * Something hurt it, {@code attacker} behind it ({@code direct}: what struck it, a projectile when shot). A creeper's
	 * blast never startles another creeper; a projectile counts once, whether it struck or flew past first.
	 */
	public void attacked(Entity attacker, @Nullable Entity direct, long gameTime) {
		if (attacker instanceof Creeper) {
			return;
		}
		hit = true;
		float points = CreeperTuning.ATTACK_POINTS;
		boolean shot = direct instanceof Projectile;
		if (shot) {
			if (countedProjectiles.containsKey(direct.getId())) {
				points -= CreeperTuning.NEAR_MISS_POINTS;
			}
			countedProjectiles.put(direct.getId(), gameTime);
		}
		boolean hissing = phases.is(State.HISS);
		if (hissing) {
			hitDuringHiss = true;
		}
		startle(points, attacker);
		if (!hissing && phases.is(State.HISS) && attacker.distanceToSqr(creeper) <= CreeperTuning.DEFUSE_RANGE * CreeperTuning.DEFUSE_RANGE) {
			hitDuringHiss = true;
		}
		if (attacker instanceof LivingEntity living && creeper.level() instanceof ServerLevel level && inWatch(level, living)) {
			watch(living, gameTime);
			shotBy = shot && !phases.is(State.HISS) ? living : null;
		}
	}

	/** Whether it was hurt by an attacker since the last call. */
	boolean takeHit() {
		boolean was = hit;
		hit = false;
		return was;
	}

	/** The shooter it should run from, once; null if it wasn't shot since the last call. */
	@Nullable LivingEntity takeShot() {
		LivingEntity by = shotBy;
		shotBy = null;
		return by;
	}

	/** Running from {@code by} this tick: the meter climbs toward CHASE_CAP and doesn't drain. */
	public void chased(LivingEntity by, long gameTime) {
		chasedAt = gameTime;
		if (!phases.is(State.HISS) && meter < CreeperTuning.CHASE_CAP) {
			startler = by;
			meter = Math.min(CreeperTuning.CHASE_CAP, meter + CreeperTuning.CHASE_POINTS_PER_TICK);
		}
	}

	/** The hiss is called off (leaving HISS calms it down). */
	public void defuse(String why) {
		phases.go(watched != null ? State.WATCH : State.IDLE, why);
	}

	/** After the hiss, however it ends: the meter drops to DEFUSED_METER and vanilla's swell runs back down. */
	private void calmDown() {
		hitDuringHiss = false;
		hissTarget = null;
		meter = Math.min(meter, CreeperTuning.DEFUSED_METER);
		creeper.setSwellDir(-1);
	}

	// --- ticking ---------------------------------------------------------------------------------

	public void tick(Creeper creeper) {
		if (!(creeper.level() instanceof ServerLevel level)) {
			return;
		}
		long time = level.getGameTime();
		phases.tick();
		if (!active(creeper)) {
			phases.go(State.IDLE, creeper.isPowered() ? "charged" : creeper.hasEffect(MobEffects.BLINDNESS) ? "blinded" : "switched off");
			meter = Math.max(0.0F, meter - CreeperTuning.METER_DECAY_PER_TICK);
			watched = null;
			startler = null;
			spot = null;
			lastPositions.clear();
			return;
		}
		if (!phases.is(State.HISS) && time - chasedAt > CreeperTuning.CHASE_GRACE_TICKS) {
			meter = Math.max(0.0F, meter - CreeperTuning.METER_DECAY_PER_TICK);
		}
		if (startler != null && (!startler.isAlive() || startler.distanceToSqr(creeper) > CreeperTuning.WATCH_RANGE * CreeperTuning.WATCH_RANGE)) {
			startler = null;
		}
		if (watched != null && !stillWatching(level, watched, time)) {
			LivingEntity lost = watched;
			watched = null;
			spot = null;
			if (!phases.is(State.HISS) && !phases.is(State.LEAVE)) {
				phases.go(State.IDLE, "lost sight of " + lost.getName().getString());
			}
		} else if (watched == null && !phases.is(State.IDLE) && !phases.is(State.HISS) && !phases.is(State.LEAVE)) {
			phases.go(State.IDLE, "nothing to watch");
		}
		int phase = creeper.getId() + (int) time;
		if (Math.floorMod(phase, CreeperTuning.MOTION_SCAN_INTERVAL) == 0) {
			scanMotion(level, time);
		}
		if (Math.floorMod(phase, CreeperTuning.PROJECTILE_SCAN_INTERVAL) == 0) {
			scanProjectiles(time);
		}
		if (Math.floorMod(phase, 20) == 0) {
			tickLeaving(level, time);
		}
	}

	/** Leaving by day (mod-spawned watchers under the sky only), once a second: the countdown, then the despawn roll while unseen. */
	private void tickLeaving(ServerLevel level, long time) {
		if (!creeper.hasAttached(WatcherSpawning.WATCHER_FOR)) {
			return;
		}
		if (!level.isBrightOutside() || !level.canSeeSky(creeper.blockPosition())) {
			leaveCountdown = -1;
			if (phases.is(State.LEAVE)) {
				phases.go(watched != null ? State.WATCH : State.IDLE, level.isBrightOutside() ? "under cover" : "night");
			}
			return;
		}
		long unseen = lastLookedAt == Long.MIN_VALUE ? Long.MAX_VALUE / 2 : time - lastLookedAt;
		if (leaveCountdown != 0) {
			if (leaveCountdown < 0) {
				leaveCountdown = Mth.nextInt(creeper.getRandom(), CreeperTuning.LEAVE_DELAY_MIN, CreeperTuning.LEAVE_DELAY_MAX);
			}
			leaveCountdown = Math.max(0, leaveCountdown - (unseen >= CreeperTuning.LEAVE_UNSEEN_TICKS ? 40 : 20));
			if (leaveCountdown > 0) {
				return;
			}
		}
		if (!phases.is(State.LEAVE) && !phases.is(State.HISS) && !phases.is(State.FLEE)) {
			phases.go(State.LEAVE, "day: time to go");
		}
		if (!phases.is(State.LEAVE) || seenByAnyPlayer(creeper)) {
			return;
		}
		double chance = CreeperTuning.LEAVE_CHANCE + CreeperTuning.LEAVE_CHANCE_PER_UNSEEN_SECOND * Math.min(unseen / 20.0, 1000.0);
		if (creeper.getRandom().nextDouble() < chance) {
			creeper.discard();
		}
	}

	/** Whether any player (not spectators) within LEAVE_SEEN_RANGE has a clear view of its eyes, middle or top. */
	public static boolean seenByAnyPlayer(Creeper creeper) {
		if (!(creeper.level() instanceof ServerLevel level)) {
			return false;
		}
		Vec3 feet = creeper.position();
		Vec3[] points = {feet.add(0.0, creeper.getEyeHeight(), 0.0), feet.add(0.0, creeper.getBbHeight() * 0.5, 0.0), feet.add(0.0, creeper.getBbHeight(), 0.0)};
		for (Player player : level.getNearbyPlayers(SEES_IT, creeper, creeper.getBoundingBox().inflate(CreeperTuning.LEAVE_SEEN_RANGE))) {
			Vec3 eye = player.getEyePosition();
			for (Vec3 point : points) {
				if (CoverFinder.clear(level, eye, point)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Never another creeper (no chain reactions); creative players count unless tuned otherwise (builder's choice). */
	private static boolean creeperCares(LivingEntity entity, ServerLevel level) {
		return !(entity instanceof Creeper) && (!CreeperTuning.IGNORE_CREATIVE_PLAYERS || EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity));
	}

	/** Whether it can keep {@code entity} watched: the one range test for turning to a hitter and for keeping a watch. */
	private boolean inWatch(ServerLevel level, LivingEntity entity) {
		return !entity.isRemoved() && entity.level() == level && KEEP.test(level, creeper, entity)
				&& entity.distanceToSqr(creeper) <= CreeperTuning.WATCH_RANGE * CreeperTuning.WATCH_RANGE;
	}

	private boolean stillWatching(ServerLevel level, LivingEntity entity, long time) {
		if (!inWatch(level, entity)) {
			return false;
		}
		// Players are watched for as long as they're in range (owner C2); anything else for a while.
		return entity instanceof Player || time - watchedSince < CreeperTuning.NON_PLAYER_WATCH_TICKS;
	}

	/** "Faster than a walk" for this mover: its Speed effect raises the cutoff as it raises its walk. */
	static double fastSpeed(LivingEntity entity) {
		MobEffectInstance speed = entity.getEffect(MobEffects.SPEED);
		return CreeperTuning.FAST_SPEED * (speed == null ? 1.0 : 1.0 + CreeperTuning.SPEED_EFFECT_PER_LEVEL * (speed.getAmplifier() + 1));
	}

	private void scanMotion(ServerLevel level, long time) {
		AABB box = creeper.getBoundingBox().inflate(CreeperTuning.WATCH_RANGE);
		List<LivingEntity> nearby = level.getNearbyEntities(LivingEntity.class, NOTICE, creeper, box);
		Int2ObjectMap<Vec3> positions = new Int2ObjectOpenHashMap<>(nearby.size());
		Vec3 eye = creeper.getEyePosition();
		Vec3 look = creeper.getViewVector(1.0F);
		double cosFov = Math.cos(Math.toRadians(CreeperTuning.FOV_HALF_ANGLE));
		double fastSqr = CreeperTuning.FAST_RANGE * CreeperTuning.FAST_RANGE;
		LivingEntity bestPlayer = null;
		LivingEntity bestOther = null;
		double bestPlayerDistance = Double.MAX_VALUE;
		double bestOtherDistance = Double.MAX_VALUE;
		for (LivingEntity entity : nearby) {
			Vec3 now = entity.position();
			positions.put(entity.getId(), now);
			Vec3 before = lastPositions.get(entity.getId());
			if (before == null) {
				continue;
			}
			// A rider moves with its mount; count the mount (B18: the same rule for everyone, counted once).
			if (entity.getVehicle() instanceof LivingEntity) {
				continue;
			}
			Vec3 moved = now.subtract(before);
			double horizontal = moved.horizontalDistance() / CreeperTuning.MOTION_SCAN_INTERVAL;
			double vertical = Math.abs(moved.y) / CreeperTuning.MOTION_SCAN_INTERVAL;
			double motion = Math.sqrt(horizontal * horizontal + Math.pow(vertical * CreeperTuning.VERTICAL_SPEED_WEIGHT, 2));
			if (motion < CreeperTuning.NOTICE_SPEED) {
				continue;
			}
			double distanceSqr = entity.distanceToSqr(creeper);
			boolean fast = horizontal > fastSpeed(entity) || vertical > CreeperTuning.FAST_VERTICAL_SPEED;
			if (fast && distanceSqr <= fastSqr && creeper.getSensing().hasLineOfSight(entity)) {
				startle(CreeperTuning.FAST_MOVE_POINTS, entity);
			}
			// Motion in its field of view catches its eye (players first).
			Vec3 to = entity.getEyePosition().subtract(eye);
			double toLength = to.horizontalDistance();
			boolean inView = toLength < 1.0E-3 || (look.x * to.x + look.z * to.z) / (look.horizontalDistance() * toLength + 1.0E-9) >= cosFov;
			if (!inView) {
				continue;
			}
			if (entity instanceof Player) {
				if (distanceSqr < bestPlayerDistance && creeper.getSensing().hasLineOfSight(entity)) {
					bestPlayer = entity;
					bestPlayerDistance = distanceSqr;
				}
			} else if (distanceSqr < bestOtherDistance && creeper.getSensing().hasLineOfSight(entity)) {
				bestOther = entity;
				bestOtherDistance = distanceSqr;
			}
		}
		lastPositions = positions;
		if (watched instanceof Player) {
			return;
		}
		if (bestPlayer != null) {
			watch(bestPlayer, time);
		} else if (watched == null && bestOther != null) {
			watch(bestOther, time);
		}
	}

	private void scanProjectiles(long time) {
		countedProjectiles.int2LongEntrySet().removeIf(e -> time - e.getLongValue() > 60);
		AABB box = creeper.getBoundingBox().inflate(CreeperTuning.PROJECTILE_SCAN_RANGE);
		List<Projectile> projectiles = creeper.level().getEntitiesOfClass(Projectile.class, box,
				p -> p.isAlive() && p.getDeltaMovement().lengthSqr() > 0.04);
		if (projectiles.isEmpty()) {
			return;
		}
		Vec3 middle = creeper.position().add(0.0, creeper.getBbHeight() / 2.0, 0.0);
		double radiusSqr = CreeperTuning.NEAR_MISS_RADIUS * CreeperTuning.NEAR_MISS_RADIUS;
		for (Projectile projectile : projectiles) {
			if (countedProjectiles.containsKey(projectile.getId()) || projectile.getOwner() instanceof Creeper) {
				continue;
			}
			// The stretch it flew since the last scan (straight-line estimate from its current velocity).
			Vec3 end = projectile.position();
			Vec3 start = end.subtract(projectile.getDeltaMovement().scale(CreeperTuning.PROJECTILE_SCAN_INTERVAL));
			if (distanceToSegmentSqr(middle, start, end) <= radiusSqr) {
				countedProjectiles.put(projectile.getId(), time);
				startle(CreeperTuning.NEAR_MISS_POINTS, projectile.getOwner() != null ? projectile.getOwner() : projectile);
			}
		}
	}

	static double distanceToSegmentSqr(Vec3 point, Vec3 a, Vec3 b) {
		Vec3 ab = b.subtract(a);
		double lengthSqr = ab.lengthSqr();
		double t = lengthSqr < 1.0E-9 ? 0.0 : Math.clamp(point.subtract(a).dot(ab) / lengthSqr, 0.0, 1.0);
		return point.distanceToSqr(a.add(ab.scale(t)));
	}
}
