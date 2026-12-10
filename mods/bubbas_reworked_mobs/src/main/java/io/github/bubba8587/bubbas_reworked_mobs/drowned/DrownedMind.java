// dte:C1,B18,B19,A4
package io.github.bubba8587.bubbas_reworked_mobs.drowned;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.meter.Meters;
import io.github.bubba8587.bubbas_reworked_mobs.sense.Gaze;
import io.github.bubba8587.bubbas_reworked_mobs.sense.Warded;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Attempts;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Every;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Travel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The lurker's states and senses, one per drowned, server only (specs/drowned/README.md). */
public final class DrownedMind {
	public enum State {
		/** Vanilla: wandering (and vanilla's daytime "go back to water"). */
		IDLE,
		/** Swimming to its lurk spot. */
		TRAVEL,
		/** At its spot, upright, head above water (or sunk, while stared at). */
		LURK,
		/** Winding up, then lunging at a victim at the edge. */
		SURGE,
		/** Swimming after a victim that is in the water with it, or in a boat on it, to grab them. */
		HUNT,
		/** Holding a victim, moving backwards toward the deepest water. */
		DRAG,
		/** Swimming over to grab the other leg of a victim another drowned drags. */
		JOIN,
		/** Holding a victim's other leg beside the one that drags it (not ridden: it follows the victim). */
		HELP,
		/** Backing off after letting go, a failed lunge or a hit: a pause, then away under the water. */
		RETREAT,
		/** Warded off: it lets go and leaves its legs to the ward's goal until the scare wears off. */
		WARDED
	}

	private static final Identifier CRAWL_MODIFIER = BubbasReworkedMobs.id("drowned_land_crawl");
	/** Who wakes it and whom it lurks near: anyone but spectators, at vanilla's sneaking and invisibility ranges. */
	private static final TargetingConditions NOTICE = TargetingConditions.forNonCombat().range(DrownedTuning.ACTIVATE_RANGE).ignoreLineOfSight();
	/** Whom its head turns to while it lurks. */
	private static final TargetingConditions LOOK = TargetingConditions.forNonCombat().range(DrownedTuning.SENSE_RANGE).ignoreLineOfSight();
	/** What it may grab and keep holding: vanilla's combat rules (no creative or spectator players, nothing invulnerable, not on Peaceful). */
	private static final TargetingConditions GRAB = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
	/** Whose stare counts. */
	private static final TargetingConditions WATCH = TargetingConditions.forNonCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
	/** Whom it hunts in the water: vanilla's combat rules, in its line of sight. */
	private static final TargetingConditions HUNT = TargetingConditions.forCombat().range(DrownedTuning.HUNT_RANGE);
	private static final TargetingConditions HUNT_MOB = TargetingConditions.forCombat().range(DrownedTuning.HUNT_MOB_RANGE);

	private final Phases<State> phases;
	private final Every huntScan;
	/** Hunting: ticks its victim has been out of the water. */
	private int dryTicks;
	/** Hunting a boat: the game time of its next blow on the hull. */
	private long boatHitAt;
	/** Hunting: no grab before this game time (the beat after a boat breaks). */
	private long grabAt;
	/** Hunting a boat: no new path to the hull before this game time, nor while the hull is within a block of where the last path went. */
	private long boatPathAt;
	private @Nullable Vec3 boatPathedTo;
	/** Hunting a rider: the boat they sat in last tick. */
	private @Nullable AbstractBoat riderBoat;
	private boolean huntingBoat;
	private boolean inBreakBeat;
	private final Travel<BlockPos> travel = new Travel<>(DrownedTuning.PATH_TRIES, DrownedTuning.SPOT_FORGET_TICKS, DrownedTuning.PATH_PAUSE_TICKS);
	private final Attempts<UUID> victims = new Attempts<>(DrownedTuning.LUNGE_TRIES, DrownedTuning.VICTIM_FORGET_TICKS);
	private LurkSpots.@Nullable Spot spot;
	private @Nullable BlockPos avoid;
	private @Nullable LivingEntity victim;
	private @Nullable Vec3 deepTarget;
	private long nextDeepSearch;
	/** Backing off: what it backs away from, and whether it has set off yet. */
	private @Nullable Vec3 retreatFrom;
	private boolean retreating;
	private boolean stared;
	/** Something looks roughly its way (UNSEEN_HALF_ANGLE): it doesn't move spots while seen. */
	private boolean seen;
	private boolean sunk;
	/** Ticks left of a moment's dip under the surface. */
	private int dip;
	/** Holds its spot exactly (tests: no shifting, swaying or dipping). */
	private boolean still;
	private float grip;
	/** Keeps to this spot with no player near and goes back to it (client test screenshots, a test world station). */
	private LurkSpots.@Nullable Spot pinnedSpot;
	private boolean pinned;
	/** Dragging: the drowned that joined in (JOIN or HELP). */
	private final List<Drowned> helpers = new ArrayList<>();
	/** Joining or helping: the drowned that drags the victim, and the angle round from its grip that this one holds from. */
	private @Nullable Drowned leader;
	private float sideAngle;
	/** The grip value last sent to clients (show_meters). */
	private int sentGrip;

	public DrownedMind(Drowned drowned) {
		SplittableRandom random = new SplittableRandom(drowned.getRandom().nextLong());
		huntScan = new Every(DrownedTuning.HUNT_SCAN_INTERVAL, random);
		phases = Phases.of("drowned", State.class)
				.random(random)
				.limit(State.HUNT, DrownedTuning.HUNT_LIMIT, State.IDLE)
				.beat(State.HUNT, DrownedTuning.HUNT_BEAT)
				.cooldown(State.HUNT, DrownedTuning.HUNT_COOLDOWN_MIN, DrownedTuning.HUNT_COOLDOWN_MAX)
				.onExit(State.HUNT, reason -> drowned.setTarget(null))
				.openEnded(State.IDLE, "vanilla wanders until a player comes within 32 blocks")
				.limit(State.TRAVEL, DrownedTuning.TRAVEL_LIMIT, State.IDLE)
				.beat(State.TRAVEL, DrownedTuning.TRAVEL_BEAT)
				.openEnded(State.LURK, "stands guard at its spot; re-checks the player and the water every tick and moves on while unseen")
				.limit(State.SURGE, DrownedTuning.SURGE_LIMIT, State.RETREAT)
				.beat(State.SURGE, DrownedTuning.SURGE_WIND_UP)
				.limit(State.DRAG, DrownedTuning.DRAG_LIMIT, State.RETREAT)
				.limit(State.JOIN, DrownedTuning.JOIN_LIMIT, State.RETREAT)
				.beat(State.JOIN, DrownedTuning.JOIN_BEAT)
				.limit(State.HELP, DrownedTuning.DRAG_LIMIT, State.RETREAT)
				.limit(State.RETREAT, DrownedTuning.RETREAT_LIMIT, State.IDLE)
				.beat(State.RETREAT, DrownedTuning.RETREAT_BEAT)
				.limit(State.WARDED, DrownedTuning.WARDED_TICKS, State.IDLE)
				.beat(State.WARDED, DrownedTuning.WARDED_BEAT)
				.start(State.IDLE);
		if (!drowned.level().isClientSide()) {
			phases.track(drowned);
		}
	}

	public State state() {
		return phases.state();
	}

	/** The state machine itself: time in the state, the beat, recent transitions (tests, traces). */
	public Phases<State> phases() {
		return phases;
	}

	public LurkSpots.@Nullable Spot spot() {
		return spot;
	}

	public boolean isStared() {
		return stared;
	}

	/** Sunk below the surface (being stared at). */
	public boolean isSunk() {
		return sunk;
	}

	public float grip() {
		return grip;
	}

	public @Nullable LivingEntity victim() {
		return phases.is(State.DRAG) || phases.is(State.JOIN) || phases.is(State.HELP) ? victim : null;
	}

	/** Dragging: how dangerous its hits are, from the grip: 0 at GRIP_START or less, 1 at GRIP_FULL. */
	public float escalation() {
		return Math.clamp((grip - DrownedTuning.GRIP_START) / (DrownedTuning.GRIP_FULL - DrownedTuning.GRIP_START), 0.0F, 1.0F);
	}

	/** For tests and the client test: set the grip meter (dragging only). */
	public void setGrip(float value) {
		grip = Math.clamp(value, 0.0F, DrownedTuning.GRIP_FULL);
	}

	/** Dragging: the extra drowned holding on now (HELP, not still swimming over). */
	public int holdingHelpers() {
		int n = 0;
		for (Drowned helper : helpers) {
			if (DrownedAccess.mind(helper).phases.is(State.HELP)) {
				n++;
			}
		}
		return n;
	}

	public List<Drowned> helpers() {
		return List.copyOf(helpers);
	}

	public @Nullable Drowned leader() {
		return phases.is(State.JOIN) || phases.is(State.HELP) ? leader : null;
	}

	/** Whether our goal holds the drowned's movement (anything but IDLE and the hunt's chase, which is vanilla's). */
	public boolean steering() {
		return !phases.is(State.IDLE) && !hunting();
	}

	/** Chasing a swimmer: vanilla's melee chase goal runs (its beat is over, and not pounding a boat or waiting out a break beat). */
	public boolean hunting() {
		return phases.is(State.HUNT) && !phases.settling() && !huntingBoat && !inBreakBeat;
	}

	/** Vanilla's swim control should swim (not walk the floor): travelling, joining, backing off, warded off. */
	public boolean wantsToSwim() {
		return phases.is(State.TRAVEL) || phases.is(State.JOIN) || phases.is(State.RETREAT) || phases.is(State.WARDED);
	}

	/** Lying down (swimming, crawling on land) or upright (lurking, winding up a lunge, dragging in water). */
	public boolean lying(Drowned drowned) {
		if (phases.is(State.LURK) || (phases.is(State.SURGE) || phases.is(State.HUNT)) && phases.settling()) {
			return false;
		}
		return !((phases.is(State.DRAG) || phases.is(State.HELP)) && drowned.isInWater());
	}

	// --- who counts ------------------------------------------------------------------------------

	/** Players and passive mobs (animals, villagers) that can drown, by vanilla's combat rules: the same for both (B18). */
	public static boolean grabbable(ServerLevel level, Drowned drowned, LivingEntity entity) {
		if (entity.isInvisible() || entity.isPassenger() || entity.isVehicle()) {
			return false;
		}
		return canHold(level, drowned, entity);
	}

	/** Still holdable once grabbed (riding it): alive, can drown, and a fair target (a player who goes creative is let go). */
	private static boolean canHold(ServerLevel level, Drowned drowned, LivingEntity entity) {
		if (entity.canBreatheUnderwater() || !(entity instanceof Player || entity instanceof Animal || entity instanceof AbstractVillager)) {
			return false;
		}
		return GRAB.test(level, drowned, entity);
	}

	/** Anything whose stare makes it sink: what it could grab, plus creative players. */
	public static boolean watcher(ServerLevel level, Drowned drowned, LivingEntity entity) {
		if (entity.isInvisible() || !WATCH.test(level, drowned, entity)) {
			return false;
		}
		return entity instanceof Player || (entity instanceof Animal || entity instanceof AbstractVillager) && !entity.canBreatheUnderwater();
	}

	private static @Nullable Player nearestPlayer(ServerLevel level, Drowned drowned) {
		return level.getNearestPlayer(NOTICE, drowned);
	}

	// --- the tick --------------------------------------------------------------------------------

	public void tick(Drowned drowned) {
		ServerLevel level = (ServerLevel) drowned.level();
		long time = level.getGameTime();
		Warded.tickMemories(level, drowned);
		updateCrawlSpeed(drowned);
		// Visible meter (game rule show_meters): its grip, blue above its head and on the held player's screen.
		sentGrip = Meters.sync(drowned, Meters.GRIP, phases.is(State.DRAG) ? grip : 0.0F, sentGrip, DrownedTuning.GRIP_FULL);
		if (!phases.is(State.DRAG) && drowned.isVehicle()) {
			// A passenger we don't hold (loaded from a save): let go.
			drowned.ejectPassengers();
		}
		if (drowned.isNoAi()) {
			return;
		}
		State before = phases.state();
		phases.tick();
		if (!phases.is(before)) {
			timedOut(drowned, before, time);
		}
		if (drowned.isPassenger() && !phases.is(State.IDLE)) {
			// In a boat or a minecart: vanilla until it's out.
			release(drowned, false, "it's riding something");
			toIdle(drowned, "it's riding something");
			return;
		}
		if (!phases.is(State.IDLE) && !phases.is(State.WARDED)) {
			String warded = Warded.why(drowned, 0);
			if (warded != null) {
				toWarded(drowned, warded);
			}
		}
		if (available(phases.state()) && !phases.is(State.HUNT) && !pinned && !still && phases.ready(State.HUNT) && huntScan.due(time)
				&& Warded.why(drowned, 0) == null) {
			LivingEntity swimmer = swimmer(drowned, level, time);
			if (swimmer != null) {
				startHunt(drowned, swimmer, boatOf(level, swimmer) != null ? "someone is in a boat" : "someone is in the water");
			}
		}
		switch (phases.state()) {
			case IDLE -> tickIdle(drowned, level, time);
			case TRAVEL -> tickTravel(drowned, level, time);
			case LURK -> tickLurk(drowned, level, time);
			case SURGE -> tickSurge(drowned, level, time);
			case HUNT -> tickHunt(drowned, level);
			case DRAG -> tickDrag(drowned, level);
			case JOIN, HELP -> tickHelper(drowned, level);
			case RETREAT -> tickRetreat(drowned);
			case WARDED -> tickWarded(drowned);
		}
	}

	/** A state's time limit ran out (Phases moved it to the fallback): tidy up after the state it left. */
	private void timedOut(Drowned drowned, State left, long time) {
		switch (left) {
			case TRAVEL -> {
				if (spot != null) {
					travel.giveUp(spot.floor(), time);
					avoid = spot.floor();
				}
				toIdle(drowned, "travel timed out");
			}
			case SURGE -> {
				if (victim != null) {
					victims.fail(victim.getUUID(), time);
				}
				toRetreat(drowned, victim != null ? victim.position() : null, true, "lunge timed out");
				victim = null;
			}
			case HUNT -> {
				if (victim != null) {
					victims.fail(victim.getUUID(), time);
				}
				toIdle(drowned, "hunt timed out");
			}
			case DRAG -> release(drowned, false, "held on too long");
			case JOIN, HELP -> letGo(drowned, false, left == State.JOIN ? "gave up joining" : "held on too long");
			case RETREAT -> toIdle(drowned, "backed off");
			default -> {
			}
		}
	}

	private void updateCrawlSpeed(Drowned drowned) {
		AttributeInstance speed = drowned.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		boolean crawling = !drowned.isInWater();
		if (crawling != speed.hasModifier(CRAWL_MODIFIER)) {
			if (crawling) {
				speed.addTransientModifier(new AttributeModifier(CRAWL_MODIFIER, DrownedTuning.LAND_CRAWL_SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			} else {
				speed.removeModifier(CRAWL_MODIFIER);
			}
		}
	}

	// --- entering states ---------------------------------------------------------------------------

	private static void posture(Drowned drowned, Pose pose) {
		if (drowned.getPose() != pose) {
			drowned.setPose(pose);
		}
	}

	private void calm(Drowned drowned) {
		posture(drowned, Pose.STANDING);
		sunk = false;
		stared = false;
		seen = false;
		dip = 0;
		drowned.setNoGravity(false);
	}

	private void toIdle(Drowned drowned, String why) {
		leader = null;
		victim = null;
		spot = null;
		calm(drowned);
		drowned.getNavigation().stop();
		phases.go(State.IDLE, why);
	}

	private void toTravel(Drowned drowned, LurkSpots.Spot to, String why) {
		spot = to;
		calm(drowned);
		travel.restart();
		drowned.getNavigation().stop();
		phases.go(State.TRAVEL, why);
	}

	private void toLurk(Drowned drowned, String why) {
		drowned.getNavigation().stop();
		drowned.setNoGravity(true);
		phases.go(State.LURK, why);
	}

	/** Backs off from {@code from}: a pause looking at it (with a gurgle when {@code tell}), then away under the water. */
	private void toRetreat(Drowned drowned, @Nullable Vec3 from, boolean tell, String why) {
		leader = null;
		spot = null;
		retreatFrom = from;
		retreating = false;
		calm(drowned);
		drowned.getNavigation().stop();
		if (tell && drowned.isAlive()) {
			drowned.playSound(SoundEvents.DROWNED_AMBIENT_WATER, 1.0F, 0.8F);
		}
		phases.go(State.RETREAT, why);
	}

	// --- seeking a spot ----------------------------------------------------------------------------

	private void tickIdle(Drowned drowned, ServerLevel level, long time) {
		if (pinnedSpot != null) {
			toTravel(drowned, pinnedSpot, "back to its pinned spot");
			return;
		}
		if ((time + drowned.getId()) % DrownedTuning.SPOT_SEARCH_INTERVAL != 0 || Warded.why(drowned, 0) != null) {
			return;
		}
		Player player = nearestPlayer(level, drowned);
		if (player == null) {
			return;
		}
		LurkSpots.Spot found = LurkSpots.find(level, drowned, player, avoid, floor -> travel.skipped(floor, time), drowned.getRandom());
		if (found != null) {
			toTravel(drowned, found, "a player is near");
		}
	}

	private void tickTravel(Drowned drowned, ServerLevel level, long time) {
		LurkSpots.Spot s = spot;
		Player player = nearestPlayer(level, drowned);
		if (s == null) {
			toIdle(drowned, "no spot");
			return;
		}
		if (!pinned) {
			if (player == null) {
				toIdle(drowned, "no player near");
				return;
			}
			if (s.horizontalDistanceSqr(player) > DrownedTuning.SPOT_RELEASE_DISTANCE * DrownedTuning.SPOT_RELEASE_DISTANCE) {
				toIdle(drowned, "its player moved off");
				return;
			}
		}
		if (!LurkSpots.isOpenWater(level, s.floor().above())) {
			avoid = s.floor();
			toIdle(drowned, "its spot is no longer water");
			return;
		}
		if (phases.settling()) {
			drowned.getNavigation().stop();
			if (player != null) {
				drowned.getLookControl().setLookAt(player, 30.0F, 30.0F);
			}
			return;
		}
		if (s.horizontalDistanceSqr(drowned) <= DrownedTuning.ARRIVE_DISTANCE * DrownedTuning.ARRIVE_DISTANCE
				&& Math.abs(drowned.getY() - s.floorTop()) < 2.0) {
			travel.arrived();
			toLurk(drowned, "arrived");
			return;
		}
		if (travel.tick(drowned, s.floor(), s.centre(), DrownedTuning.TRAVEL_SPEED, time) == Travel.Step.GAVE_UP) {
			avoid = s.floor();
			toIdle(drowned, "can't reach its spot");
		}
	}

	// --- lurking ---------------------------------------------------------------------------------

	private void tickLurk(Drowned drowned, ServerLevel level, long time) {
		LurkSpots.Spot s = spot;
		if (s == null || !LurkSpots.isOpenWater(level, s.floor().above())) {
			toIdle(drowned, "its spot is gone");
			return;
		}
		if (!still && !pinned && s.horizontalDistanceSqr(drowned) > DrownedTuning.PUSHED_OFF_DISTANCE * DrownedTuning.PUSHED_OFF_DISTANCE) {
			toTravel(drowned, s, "pushed off its spot");
			return;
		}
		LivingEntity surgeAt = null;
		if ((time + drowned.getId()) % DrownedTuning.SCAN_INTERVAL == 0) {
			surgeAt = scan(drowned, level, s, time);
			if (!phases.is(State.LURK)) {
				return;
			}
		}
		if (surgeAt == null && !still && !pinned && shift(drowned, level, s)) {
			return;
		}
		if (dip > 0) {
			dip--;
		} else if (!still && drowned.getRandom().nextInt(DrownedTuning.DIP_ONE_IN) == 0) {
			dip = DrownedTuning.DIP_TICKS + drowned.getRandom().nextInt(DrownedTuning.DIP_TICKS_EXTRA + 1);
		}
		sunk = stared || dip > 0;
		// Sunk: it also crouches (the synced vanilla pose; the model drops its head about a quarter block), since in
		// 2-deep water the floor stops a standing drowned with the top of its head level with the surface.
		posture(drowned, sunk ? Pose.CROUCHING : Pose.STANDING);
		if (surgeAt != null) {
			startSurge(drowned, surgeAt);
			return;
		}
		hold(drowned, s, time, sunk);
		turn(drowned, s.shoreYaw());
		Player nearest = level.getNearestPlayer(LOOK, drowned);
		if (nearest != null) {
			drowned.getLookControl().setLookAt(nearest, 30.0F, 30.0F);
		}
	}

	/** Holds the spot: a spring toward the centre (with a slow drift) and the lurk or sunk height. */
	private void hold(Drowned drowned, LurkSpots.Spot s, long time, boolean low) {
		double targetFeet = low
				? Math.max(s.floorTop(), s.surfaceY() - drowned.getBbHeight() - DrownedTuning.SUNK_HEAD_BELOW_SURFACE)
				: Math.max(s.floorTop(), s.surfaceY() - drowned.getEyeHeight() + DrownedTuning.LURK_EYES_ABOVE_SURFACE);
		Vec3 c = s.centre();
		if (!still) {
			// A slow drift round the centre (two unrelated slow waves, phase from its id).
			double t = time * 0.02 + drowned.getId();
			c = c.add(Math.sin(t) * DrownedTuning.SWAY, 0.0, Math.cos(t * 0.73) * DrownedTuning.SWAY);
		}
		double vx = Math.clamp((c.x - drowned.getX()) * 0.2, -0.05, 0.05);
		double vz = Math.clamp((c.z - drowned.getZ()) * 0.2, -0.05, 0.05);
		double vy = Math.clamp((targetFeet - drowned.getY()) * 0.25, -DrownedTuning.BOB_SPEED, DrownedTuning.BOB_SPEED);
		drowned.setDeltaMovement(vx, vy, vz);
	}

	/** Restless lurking: moves to another spot unseen (specs/drowned/README.md "Restless lurking"). True when it set off. */
	private boolean shift(Drowned drowned, ServerLevel level, LurkSpots.Spot s) {
		if (seen || stared) {
			return false;
		}
		Player player = nearestPlayer(level, drowned);
		if (player == null) {
			return false;
		}
		boolean behind = s.horizontalDistanceSqr(player) > DrownedTuning.SHIFT_FOLLOW_DISTANCE * DrownedTuning.SHIFT_FOLLOW_DISTANCE;
		if (drowned.getRandom().nextInt(behind ? DrownedTuning.SHIFT_FOLLOW_ONE_IN : DrownedTuning.SHIFT_ONE_IN) != 0) {
			return false;
		}
		long time = level.getGameTime();
		LurkSpots.Spot next = LurkSpots.find(level, drowned, player, s.floor(), floor -> travel.skipped(floor, time), drowned.getRandom());
		if (next == null || next.centre().distanceToSqr(drowned.position()) > DrownedTuning.SHIFT_MAX_DISTANCE * DrownedTuning.SHIFT_MAX_DISTANCE) {
			return false;
		}
		avoid = s.floor();
		toTravel(drowned, next, "moves on unseen");
		drowned.setDeltaMovement(drowned.getDeltaMovement().add(0.0, -0.08, 0.0));
		return true;
	}

	/** One senses scan at its spot: is it stared at, and is someone at the edge with their back turned? */
	private @Nullable LivingEntity scan(Drowned drowned, ServerLevel level, LurkSpots.Spot s, long time) {
		if (!pinned && nearestPlayer(level, drowned) == null) {
			toIdle(drowned, "no player near");
			return null;
		}
		AABB box = drowned.getBoundingBox().inflate(DrownedTuning.SENSE_RANGE);
		List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box, e -> e != drowned && watcher(level, drowned, e));
		// Where its head shows when lurking: looking there is staring at it, sunk or not (so it doesn't bob in and
		// out of a watcher's sight at the edge of the bank).
		Vec3 head = lurkPoint(s);
		// A cone round several points (its head, the top of it, the water either side), not one direct line (Gaze).
		Vec3[] points = {head, head.add(0.0, 0.4, 0.0), head.add(0.3, 0.0, 0.0), head.add(-0.3, 0.0, 0.0), head.add(0.0, 0.0, 0.3), head.add(0.0, 0.0, -0.3)};
		boolean anyStare = false;
		boolean anySeen = false;
		LivingEntity best = null;
		double bestDistance = Double.MAX_VALUE;
		double surgeSqr = DrownedTuning.SURGE_RANGE * DrownedTuning.SURGE_RANGE;
		for (LivingEntity e : nearby) {
			Vec3 eye = e.getEyePosition();
			if (head.subtract(eye).lengthSqr() < 1.0E-8) {
				continue;
			}
			if (!anyStare && Gaze.looksAt(level, e, DrownedTuning.STARE_HALF_ANGLE, true, points)) {
				anyStare = true;
			}
			if (!anySeen && (anyStare || Gaze.looksAt(level, e, DrownedTuning.UNSEEN_HALF_ANGLE, true, points))) {
				anySeen = true;
			}
			if (!grabbable(level, drowned, e) || victims.skipped(e.getUUID(), time)) {
				continue;
			}
			double dx = e.getX() - drowned.getX();
			double dz = e.getZ() - drowned.getZ();
			double horizontal = dx * dx + dz * dz;
			if (horizontal > surgeSqr || horizontal >= bestDistance) {
				continue;
			}
			if (e.getY() < s.surfaceY() - DrownedTuning.SURGE_BELOW_SURFACE || e.getY() > s.surfaceY() + DrownedTuning.SURGE_ABOVE_SURFACE || e.isUnderWater()) {
				continue;
			}
			if (!backTurned(e, drowned) || !drowned.getSensing().hasLineOfSight(e)) {
				continue;
			}
			best = e;
			bestDistance = horizontal;
		}
		stared = anyStare;
		seen = anySeen;
		if (anyStare && DrownedTuning.WATCHED_BLOCKS_SURGE) {
			return null;
		}
		return best;
	}

	/** The point a watcher has to look at: the middle of the spot, just above the water's surface. */
	public static Vec3 lurkPoint(LurkSpots.Spot s) {
		Vec3 c = s.centre();
		return new Vec3(c.x, s.surfaceY() + 0.1, c.z);
	}

	/** The drowned is more than BACK_TURNED_ANGLE degrees (horizontally) from where {@code e} faces. */
	public static boolean backTurned(LivingEntity e, Entity drowned) {
		double dx = drowned.getX() - e.getX();
		double dz = drowned.getZ() - e.getZ();
		double length = Math.sqrt(dx * dx + dz * dz);
		if (length < 1.0E-4) {
			return false;
		}
		float yaw = e.getYHeadRot() * Mth.DEG_TO_RAD;
		double fx = -Mth.sin(yaw);
		double fz = Mth.cos(yaw);
		double cos = (fx * dx + fz * dz) / length;
		return cos < Math.cos(Math.toRadians(DrownedTuning.BACK_TURNED_ANGLE));
	}

	// --- the lunge -----------------------------------------------------------------------------------

	private void startSurge(Drowned drowned, LivingEntity target) {
		victim = target;
		sunk = false;
		posture(drowned, Pose.STANDING);
		phases.go(State.SURGE, "a back turned at the edge");
		drowned.playSound(SoundEvents.DROWNED_SWIM, 1.0F, 0.8F);
	}

	private void tickSurge(Drowned drowned, ServerLevel level, long time) {
		LivingEntity target = victim;
		LurkSpots.Spot s = spot;
		if (target == null || s == null || !grabbable(level, drowned, target)) {
			toRetreat(drowned, target != null ? target.position() : null, true, "lost its victim");
			victim = null;
			return;
		}
		double dx = target.getX() - drowned.getX();
		double dz = target.getZ() - drowned.getZ();
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		float toward = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
		drowned.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (phases.settling()) {
			// The wind-up: it comes up at its spot and turns to the victim; caught by a stare, it sinks back.
			if ((time + drowned.getId()) % DrownedTuning.SCAN_INTERVAL == 0) {
				scan(drowned, level, s, time);
				if (!phases.is(State.SURGE)) {
					return;
				}
				if (stared) {
					victim = null;
					toLurk(drowned, "caught winding up");
					return;
				}
			}
			drowned.setNoGravity(true);
			hold(drowned, s, time, false);
			turn(drowned, toward);
			return;
		}
		drowned.setNoGravity(false);
		if (horizontal > DrownedTuning.SURGE_GIVE_UP || Math.sqrt(s.horizontalDistanceSqr(drowned)) > DrownedTuning.LAND_REACH + 1.0) {
			toRetreat(drowned, target.position(), true, "its victim got away");
			victim = null;
			return;
		}
		if (drowned.getBoundingBox().inflate(DrownedTuning.GRAB_REACH).intersects(target.getBoundingBox())) {
			grab(drowned, level, target);
			return;
		}
		double speed = DrownedTuning.SURGE_SPEED;
		double vx = horizontal > 1.0E-4 ? dx / horizontal * speed : 0.0;
		double vz = horizontal > 1.0E-4 ? dz / horizontal * speed : 0.0;
		double vy = drowned.getDeltaMovement().y;
		boolean higher = target.getY() > drowned.getY() + 0.3;
		if (drowned.isInWater() && higher) {
			vy = 0.2;
		} else if (drowned.horizontalCollision && (drowned.onGround() || drowned.isInWater())) {
			vy = DrownedTuning.SURGE_CLIMB;
		}
		drowned.setDeltaMovement(vx, vy, vz);
		turn(drowned, toward);
	}

	// --- hunting swimmers ------------------------------------------------------------------------------

	/** In the water with it: afloat or under water, not wading on the floor with its head out. */
	public static boolean afloat(LivingEntity entity) {
		return entity.isInWater() && (!entity.onGround() || entity.isUnderWater());
	}

	/** The nearest swimmer it may hunt: players first, then passive mobs close by. */
	private @Nullable LivingEntity swimmer(Drowned drowned, ServerLevel level, long time) {
		if (nearestPlayer(level, drowned) == null) {
			return null;
		}
		List<Player> players = new ArrayList<>(level.getNearbyPlayers(HUNT, drowned, drowned.getBoundingBox().inflate(DrownedTuning.HUNT_RANGE)));
		players.removeIf(player -> !huntable(drowned, level, player, time));
		LivingEntity best = level.getNearestEntity(players, drowned.getX(), drowned.getY(), drowned.getZ());
		if (best != null) {
			return best;
		}
		List<LivingEntity> mobs = new ArrayList<>(level.getNearbyEntities(LivingEntity.class, HUNT_MOB, drowned,
				drowned.getBoundingBox().inflate(DrownedTuning.HUNT_MOB_RANGE)));
		mobs.removeIf(mob -> mob instanceof Player || !huntable(drowned, level, mob, time));
		return level.getNearestEntity(mobs, drowned.getX(), drowned.getY(), drowned.getZ());
	}

	private boolean huntable(Drowned drowned, ServerLevel level, LivingEntity entity, long time) {
		return (afloat(entity) && grabbable(level, drowned, entity) || boated(level, drowned, entity)) && !victims.skipped(entity.getUUID(), time);
	}

	/** The boat a player rides on the water, while mobs may break things; else null. */
	public static @Nullable AbstractBoat boatOf(ServerLevel level, LivingEntity entity) {
		if (!(entity instanceof Player) || !(entity.getVehicle() instanceof AbstractBoat boat) || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return null;
		}
		boolean onWater = boat.isInWater() || level.getFluidState(BlockPos.containing(boat.getX(), boat.getY() - 0.1, boat.getZ())).is(FluidTags.WATER);
		return onWater ? boat : null;
	}

	/** A player it could hold, riding a boat on the water: hunted through the boat. */
	private static boolean boated(ServerLevel level, Drowned drowned, LivingEntity entity) {
		return !entity.isInvisible() && boatOf(level, entity) != null && canHold(level, drowned, entity);
	}

	private boolean startHunt(Drowned drowned, LivingEntity target, String why) {
		if (!phases.ready(State.HUNT)) {
			return false;
		}
		if (spot != null) {
			avoid = spot.floor();
		}
		leader = null;
		spot = null;
		calm(drowned);
		drowned.getNavigation().stop();
		victim = target;
		dryTicks = 0;
		boatHitAt = 0L;
		boatPathAt = 0L;
		boatPathedTo = null;
		riderBoat = null;
		grabAt = 0L;
		huntingBoat = false;
		inBreakBeat = false;
		phases.go(State.HUNT, why);
		drowned.playSound(SoundEvents.DROWNED_AMBIENT_WATER, 1.0F, 1.2F);
		return true;
	}

	private void tickHunt(Drowned drowned, ServerLevel level) {
		LivingEntity target = victim;
		if (target == null || !target.isAlive() || target.level() != level) {
			huntingBoat = false;
			inBreakBeat = false;
			toIdle(drowned, "lost its victim");
			return;
		}
		AbstractBoat boat = boatOf(level, target);
		if (boat != null ? !boated(level, drowned, target) : !grabbable(level, drowned, target)) {
			huntingBoat = false;
			inBreakBeat = false;
			toIdle(drowned, "lost its victim");
			return;
		}
		if (drowned.distanceToSqr(target) > DrownedTuning.HUNT_GIVE_UP * DrownedTuning.HUNT_GIVE_UP) {
			huntingBoat = false;
			inBreakBeat = false;
			toIdle(drowned, "its victim got away");
			return;
		}
		dryTicks = boat != null || afloat(target) ? 0 : dryTicks + 1;
		if (dryTicks > DrownedTuning.HUNT_DRY_TICKS) {
			huntingBoat = false;
			inBreakBeat = false;
			toIdle(drowned, "its victim left the water");
			return;
		}
		if (phases.settling()) {
			drowned.getNavigation().stop();
			drowned.getLookControl().setLookAt(target, 30.0F, 30.0F);
			double dx = target.getX() - drowned.getX();
			double dz = target.getZ() - drowned.getZ();
			turn(drowned, (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F);
			return;
		}
		long time = level.getGameTime();
		if (boat != null) {
			huntingBoat = true;
			inBreakBeat = false;
			riderBoat = boat;
			tickBoat(drowned, level, target, boat, time);
			return;
		}
		huntingBoat = false;
		if (riderBoat != null) {
			if (riderBoat.isRemoved()) {
				// Their boat broke: the break beat.
				grabAt = Math.max(grabAt, time + DrownedTuning.BOAT_BREAK_BEAT);
			}
			riderBoat = null;
		}
		if (time < grabAt) {
			inBreakBeat = true;
			if (drowned.getTarget() != null) {
				drowned.setTarget(null);
			}
			drowned.getNavigation().stop();
			drowned.getLookControl().setLookAt(target, 30.0F, 30.0F);
			return;
		}
		inBreakBeat = false;
		if (drowned.getBoundingBox().inflate(DrownedTuning.HUNT_GRAB_REACH).intersects(target.getBoundingBox())) {
			grab(drowned, level, target);
			return;
		}
		if (drowned.getTarget() != target) {
			drowned.setTarget(target);
		}
		if (drowned.isInWater()) {
			swimAfter(drowned, target, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0));
		}
	}

	/** Its victim rides a boat: it swims up under the hull and pounds it until it breaks. */
	private void tickBoat(Drowned drowned, ServerLevel level, LivingEntity rider, AbstractBoat boat, long time) {
		if (drowned.getTarget() != null) {
			drowned.setTarget(null);
		}
		drowned.getLookControl().setLookAt(boat, 30.0F, 30.0F);
		boolean inReach = drowned.getBoundingBox().inflate(DrownedTuning.HUNT_GRAB_REACH).intersects(boat.getBoundingBox());
		if (!inReach) {
			boatHitAt = Math.max(boatHitAt, time + DrownedTuning.BOAT_REACH_BEAT);
		} else if (time >= boatHitAt) {
			boatHitAt = time + DrownedTuning.BOAT_HIT_INTERVAL;
			drowned.swingForAttack(InteractionHand.MAIN_HAND);
			level.playSound(null, boat.getX(), boat.getY(), boat.getZ(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, drowned.getSoundSource(), 1.0F,
					0.8F + drowned.getRandom().nextFloat() * 0.2F);
			boat.hurtServer(level, drowned.damageSources().mobAttack(drowned), DrownedTuning.BOAT_HIT_DAMAGE);
			if (boat.isRemoved()) {
				level.playSound(null, boat.getX(), boat.getY(), boat.getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, drowned.getSoundSource(), 1.0F, 1.0F);
				huntingBoat = false;
				inBreakBeat = true;
				riderBoat = null;
				grabAt = time + DrownedTuning.BOAT_BREAK_BEAT;
				return;
			}
		}
		if (inReach) {
			drowned.getNavigation().stop();
		} else if (!drowned.isInWater() || !drowned.getSensing().hasLineOfSight(rider)) {
			pathToBoat(drowned, boat, time);
		} else {
			drowned.getNavigation().stop();
		}
		if (drowned.isInWater()) {
			swimAfter(drowned, rider, boat.position());
		}
	}

	/** A path to the hull on vanilla MeleeAttackGoal's interval: after the wait, and only if there is none or the boat moved a block. */
	private void pathToBoat(Drowned drowned, AbstractBoat boat, long time) {
		boolean moved = boatPathedTo == null || boat.distanceToSqr(boatPathedTo) >= 1.0;
		if (time < boatPathAt || !moved && !drowned.getNavigation().isDone()) {
			return;
		}
		drowned.getNavigation().moveTo(boat, DrownedTuning.TRAVEL_SPEED);
		boatPathedTo = boat.position();
		boatPathAt = time + DrownedTuning.BOAT_REPATH_TICKS + drowned.getRandom().nextInt(DrownedTuning.BOAT_REPATH_SPREAD);
	}

	/** In water: straight at {@code aim} while it can see its victim, else along vanilla's path, at the hunt's speed. */
	private void swimAfter(Drowned drowned, LivingEntity target, Vec3 aim) {
		if (!drowned.getSensing().hasLineOfSight(target)) {
			Path path = drowned.getNavigation().getPath();
			if (path == null || path.isDone()) {
				return;
			}
			aim = path.getNextEntityPos(drowned).add(0.0, drowned.getBbHeight() * 0.5, 0.0);
		}
		Vec3 to = aim.subtract(drowned.position().add(0.0, drowned.getBbHeight() * 0.5, 0.0));
		double distance = to.length();
		if (distance < 1.0E-3) {
			return;
		}
		int ramp = phases.ticksIn() - DrownedTuning.HUNT_BEAT;
		double speed = DrownedTuning.HUNT_SPEED * Math.clamp(ramp / (double) DrownedTuning.HUNT_RAMP_TICKS, 0.0, 1.0);
		Vec3 v = to.scale(speed / distance);
		if (drowned.horizontalCollision && v.y > -0.02) {
			v = new Vec3(v.x, Math.max(v.y, 0.2), v.z);
		}
		drowned.setDeltaMovement(v);
	}

	// --- the grab --------------------------------------------------------------------------------

	/** Grabs {@code target}: it rides the drowned (held in front, can't swim or sneak off) until the grip breaks. */
	public void grab(Drowned drowned, ServerLevel level, LivingEntity target) {
		if (!target.startRiding(drowned, true, true)) {
			toRetreat(drowned, target.position(), true, "couldn't take hold");
			victim = null;
			return;
		}
		victim = target;
		victims.succeed();
		grip = DrownedTuning.GRIP_START;
		helpers.clear();
		calm(drowned);
		drowned.getNavigation().stop();
		deepTarget = null;
		phases.go(State.DRAG, "grabbed");
		drowned.swingForAttack(InteractionHand.MAIN_HAND);
		level.playSound(null, drowned.getX(), drowned.getY(), drowned.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, drowned.getSoundSource(), 1.0F, 0.9F);
	}

	private void tickDrag(Drowned drowned, ServerLevel level) {
		LivingEntity held = victim;
		if (held == null || !held.isAlive() || held.getVehicle() != drowned) {
			// Gone (died, ender pearl, a command, logged out).
			release(drowned, false, "its victim is gone");
			return;
		}
		if (!canHold(level, drowned, held)) {
			release(drowned, false, "its victim can't be held (creative, spectator or invulnerable)");
			return;
		}
		// The grip tightens while it drags (faster with others holding on), and with it its hits.
		grip = Math.min(DrownedTuning.GRIP_FULL,
				grip + DrownedTuning.GRIP_RISE_PER_TICK * (1.0F + DrownedTuning.GRIP_RISE_PER_HELPER * holdingHelpers()));
		float tight = escalation();
		helpers.removeIf(h -> !h.isAlive() || DrownedAccess.mind(h).leader != drowned);
		if (helpers.size() < DrownedTuning.MAX_EXTRA_HOLDERS && (level.getGameTime() + drowned.getId()) % DrownedTuning.JOIN_SCAN_INTERVAL == 0) {
			recruit(drowned, level, held);
		}
		// Toward the deepest water nearby, backwards (facing away from it, toward the victim and the shore).
		if ((deepTarget == null || horizontalDistance(drowned.position(), deepTarget) < DrownedTuning.DRAG_ARRIVE)
				&& level.getGameTime() >= nextDeepSearch) {
			Vec3 next = findDeeper(level, drowned);
			if (next != null) {
				deepTarget = next;
			} else {
				nextDeepSearch = level.getGameTime() + DrownedTuning.DEEP_SEARCH_RETRY_TICKS;
				if (deepTarget == null && !drowned.isInWater() && spot != null) {
					deepTarget = spot.centre(); // up the bank: back to its spot first
				}
			}
		}
		Vec3 v = drowned.getDeltaMovement();
		double vx = 0.0;
		double vz = 0.0;
		double vy = v.y;
		if (deepTarget != null) {
			double dx = deepTarget.x - drowned.getX();
			double dz = deepTarget.z - drowned.getZ();
			double h = Math.sqrt(dx * dx + dz * dz);
			if (h > 0.2) {
				double speed = (drowned.isInWater() ? DrownedTuning.DRAG_SPEED : DrownedTuning.DRAG_LAND_SPEED)
						* (1.0 + DrownedTuning.DRAG_SPEED_PER_HELPER * holdingHelpers());
				vx = dx / h * Math.min(speed, h * 0.5);
				vz = dz / h * Math.min(speed, h * 0.5);
				turn(drowned, (float) (Mth.atan2(-dz, -dx) * Mth.RAD_TO_DEG) - 90.0F);
			}
			if (drowned.isInWater()) {
				vy = Math.min(vy, -0.03);
			}
			if (drowned.horizontalCollision && (drowned.onGround() || drowned.isInWater())) {
				vy = 0.3;
			}
		}
		drowned.setDeltaMovement(vx, vy, vz);
		drowned.getLookControl().setLookAt(held, 30.0F, 30.0F);
		squeeze(drowned, level, held, tight);
		// The tightening shows: more bubbles stream off the victim the longer it holds them.
		if (held.isUnderWater() && level.getGameTime() % 2 == 0) {
			level.sendParticles(ParticleTypes.BUBBLE, held.getX(), held.getY() + 0.3, held.getZ(),
					1 + Math.round(tight * DrownedTuning.ESCALATION_BUBBLES), 0.25, 0.3, 0.25, 0.05);
		}
	}

	/** Its hits (a chance each tick, no fixed rhythm: B19), more often and harder as the grip tightens. */
	private static void squeeze(Drowned drowned, ServerLevel level, LivingEntity held, float tight) {
		if (drowned.getRandom().nextFloat() < Mth.lerp(tight, DrownedTuning.HIT_CHANCE_PER_TICK, DrownedTuning.HIT_CHANCE_FULL)) {
			hit(drowned, level, held, tight);
		}
	}

	/** Drowned already near (not dragging, not vanilla) swim over to grab the other leg; no new ones spawn. */
	private void recruit(Drowned drowned, ServerLevel level, LivingEntity held) {
		AABB box = drowned.getBoundingBox().inflate(DrownedTuning.JOIN_RANGE);
		List<Drowned> near = level.getEntitiesOfClass(Drowned.class, box, d -> d != drowned && d.isAlive() && !d.isNoAi() && !d.isVehicle()
				&& !d.isPassenger() && !((DrownedAccess) d).brm$isVanilla() && available(DrownedAccess.mind(d).phases.state()));
		near.sort(java.util.Comparator.comparingDouble(d -> d.distanceToSqr(held)));
		for (Drowned d : near) {
			if (helpers.size() >= DrownedTuning.MAX_EXTRA_HOLDERS) {
				break;
			}
			float side = helpers.isEmpty() ? DrownedTuning.JOIN_SIDE_ANGLE : -DrownedTuning.JOIN_SIDE_ANGLE;
			for (Drowned h : helpers) {
				if (DrownedAccess.mind(h).sideAngle == side) {
					side = -side;
				}
			}
			DrownedAccess.mind(d).join(d, drowned, held, side);
			helpers.add(d);
		}
	}

	private static boolean available(State state) {
		return state == State.IDLE || state == State.TRAVEL || state == State.LURK || state == State.HUNT;
	}

	/** Called on a drowned that will swim over and grab the other leg of {@code held}, which {@code lead} drags. */
	public void join(Drowned drowned, Drowned lead, LivingEntity held, float side) {
		spot = null;
		calm(drowned);
		drowned.getNavigation().stop();
		leader = lead;
		victim = held;
		sideAngle = side;
		phases.go(State.JOIN, "another drowned has someone");
	}

	/** Its grip point: at the victim's feet, from the side (SIDE degrees round from the dragging drowned's grip), level with it. */
	private Vec3 gripPoint(Drowned lead, LivingEntity held) {
		float yaw = (lead.getYRot() + 180.0F + sideAngle) * Mth.DEG_TO_RAD;
		double fx = -Mth.sin(yaw);
		double fz = Mth.cos(yaw);
		return new Vec3(held.getX() + fx * DrownedTuning.HOLD_FORWARD, lead.getY(), held.getZ() + fz * DrownedTuning.HOLD_FORWARD);
	}

	private void tickHelper(Drowned drowned, ServerLevel level) {
		Drowned lead = leader;
		LivingEntity held = victim;
		if (lead == null || held == null || !lead.isAlive() || !held.isAlive() || !DrownedAccess.mind(lead).phases.is(State.DRAG)
				|| DrownedAccess.mind(lead).victim != held || !canHold(level, drowned, held)) {
			letGo(drowned, false, "the drag ended");
			return;
		}
		Vec3 target = gripPoint(lead, held);
		Vec3 to = target.subtract(drowned.position());
		double distance = to.length();
		if (phases.is(State.JOIN) && distance > DrownedTuning.JOIN_GIVE_UP) {
			letGo(drowned, false, "too far to join");
			return;
		}
		drowned.setNoGravity(drowned.isInWater());
		drowned.getLookControl().setLookAt(held, 30.0F, 30.0F);
		if (phases.is(State.JOIN)) {
			if (phases.settling()) {
				turn(drowned, (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F);
				return;
			}
			if (distance <= DrownedTuning.JOIN_REACH) {
				phases.go(State.HELP, "took hold");
				drowned.swingForAttack(InteractionHand.MAIN_HAND);
				level.playSound(null, drowned.getX(), drowned.getY(), drowned.getZ(), SoundEvents.PLAYER_SPLASH, drowned.getSoundSource(), 0.8F, 0.8F);
			} else {
				Vec3 v = to.scale(DrownedTuning.JOIN_SPEED / distance);
				drowned.setDeltaMovement(v.x, drowned.isInWater() ? v.y : drowned.getDeltaMovement().y, v.z);
				if (drowned.horizontalCollision && (drowned.onGround() || drowned.isInWater())) {
					drowned.setDeltaMovement(v.x, 0.3, v.z);
				}
				turn(drowned, (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F);
				return;
			}
		}
		if (distance > DrownedTuning.JOIN_REACH * 3.0) {
			// Shaken loose (pulled round a corner): swim back to it.
			phases.go(State.JOIN, "shaken loose");
			return;
		}
		// Holding on: a spring onto its grip point, facing the victim's feet.
		double k = 0.5;
		drowned.setDeltaMovement(Math.clamp(to.x * k, -0.3, 0.3), drowned.isInWater() ? Math.clamp(to.y * k, -0.3, 0.3) : drowned.getDeltaMovement().y,
				Math.clamp(to.z * k, -0.3, 0.3));
		double dx = held.getX() - drowned.getX();
		double dz = held.getZ() - drowned.getZ();
		turn(drowned, (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F);
		squeeze(drowned, level, held, DrownedAccess.mind(lead).escalation());
	}

	/** A helper lets go (the dragging one let go, or the victim is gone); with {@code recoil} it is pushed back too. */
	private void letGo(Drowned drowned, boolean recoil, String why) {
		LivingEntity held = victim;
		victim = null;
		avoid = drowned.blockPosition();
		toRetreat(drowned, held != null ? held.position() : null, !recoil, why);
		if (recoil && held != null) {
			Vec3 away = drowned.position().subtract(held.position()).multiply(1.0, 0.0, 1.0);
			away = away.lengthSqr() < 1.0E-6 ? Vec3.ZERO : away.normalize().scale(DrownedTuning.RECOIL_SPEED);
			drowned.setDeltaMovement(away.x, 0.1, away.z);
			drowned.needsSync = true;
		}
	}

	private void releaseHelpers(Drowned drowned, boolean recoil) {
		for (Drowned helper : helpers) {
			DrownedMind mind = DrownedAccess.mind(helper);
			if (mind.leader == drowned) {
				mind.letGo(helper, recoil, recoil ? "the grip broke" : "the drag ended");
			}
		}
		helpers.clear();
	}

	private static double horizontalDistance(Vec3 a, Vec3 b) {
		double dx = a.x - b.x;
		double dz = a.z - b.z;
		return Math.sqrt(dx * dx + dz * dz);
	}

	private static @Nullable Vec3 findDeeper(ServerLevel level, Drowned drowned) {
		BlockPos at = drowned.blockPosition();
		// The water's top block above it (or, on land, the spot's level): scan up a few blocks.
		int surface = at.getY();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(at.getX(), at.getY(), at.getZ());
		for (int i = 0; i < DrownedTuning.DEEP_MAX_DEPTH && LurkSpots.isOpenWater(level, pos.set(at.getX(), surface + 1, at.getZ())); i++) {
			surface++;
		}
		if (!LurkSpots.isOpenWater(level, pos.set(at.getX(), surface, at.getZ()))) {
			// On land: the water is a block below its feet at most (it only goes a few blocks up the bank).
			surface = at.getY() - 1;
		}
		int floor = at.getY();
		while (floor > at.getY() - DrownedTuning.DEEP_MAX_DEPTH && LurkSpots.isOpenWater(level, pos.set(at.getX(), floor - 1, at.getZ()))) {
			floor--;
		}
		if (!LurkSpots.isOpenWater(level, pos.set(at.getX(), at.getY(), at.getZ()))) {
			floor = Integer.MAX_VALUE;
		}
		return LurkSpots.deepest(level, at, surface, floor);
	}

	/** One small hit on the held victim: damage, and air knocked out unless it can't lose air (vanilla's Water Breathing, Conduit Power, creative). */
	public static void hit(Drowned drowned, ServerLevel level, LivingEntity held) {
		hit(drowned, level, held, 0.0F);
	}

	/** One hit with the grip {@code tight} (0 just grabbed, 1 at its tightest): harder, more air, a louder, lower squeeze. */
	public static void hit(Drowned drowned, ServerLevel level, LivingEntity held, float tight) {
		if (!held.hurtServer(level, level.damageSources().mobAttack(drowned), Mth.lerp(tight, DrownedTuning.HIT_DAMAGE, DrownedTuning.HIT_DAMAGE_FULL))) {
			return;
		}
		drowned.swingForAttack(InteractionHand.MAIN_HAND);
		level.playSound(null, drowned.getX(), drowned.getY(), drowned.getZ(), SoundEvents.DROWNED_AMBIENT_WATER, drowned.getSoundSource(),
				0.6F + 0.6F * tight, 1.1F - 0.4F * tight);
		if (held.canBreatheUnderwater() || MobEffectUtil.hasWaterBreathing(held)
				|| held instanceof Player player && player.getAbilities().invulnerable) {
			return;
		}
		double oxygen = held.getAttributeValue(Attributes.OXYGEN_BONUS);
		int loss = (int) Math.round(Mth.lerp(tight, DrownedTuning.HIT_AIR_LOSS, DrownedTuning.HIT_AIR_LOSS_FULL) / (1.0 + Math.max(0.0, oxygen)));
		held.setAirSupply(Math.max(0, held.getAirSupply() - loss));
	}

	// --- being hit ------------------------------------------------------------------------------

	/**
	 * A hit on the drowned: feeds the grip meter while holding someone, else it is found out (specs/drowned/README.md
	 * "Breaking free").
	 */
	public void hurt(Drowned drowned, ServerLevel level, Entity attacker, @Nullable Entity direct, @Nullable ItemStack weapon, float damage) {
		if ((phases.is(State.HELP) || phases.is(State.JOIN)) && leader != null && leader.isAlive()) {
			// A hit on a helper counts toward the grip it is part of.
			DrownedAccess.mind(leader).addGrip(leader, gripPoints(level, weapon, damage));
			return;
		}
		if (phases.is(State.DRAG)) {
			addGrip(drowned, gripPoints(level, weapon, damage));
			return;
		}
		if (phases.is(State.RETREAT) || phases.is(State.WARDED) || phases.is(State.HUNT) || phases.is(State.SURGE) && !phases.settling()) {
			return;
		}
		// Hit by someone in the water with it: it goes for them.
		if (attacker instanceof LivingEntity living && !pinned && !still && huntable(drowned, level, living, level.getGameTime())
				&& drowned.distanceToSqr(living) <= DrownedTuning.HUNT_RANGE * DrownedTuning.HUNT_RANGE && startHunt(drowned, living, "hit by a swimmer")) {
			return;
		}
		// Found out: backs off, then another spot.
		avoid = spot != null ? spot.floor() : drowned.blockPosition();
		victim = null;
		toRetreat(drowned, attacker.position(), false, "hit");
	}

	/** A hit loosens the grip by its points, split among the holders (each extra one: GRIP_EXTRA_HOLDER_DIVISOR more). At 0 all let go. */
	public void addGrip(Drowned drowned, float points) {
		if (!phases.is(State.DRAG)) {
			return;
		}
		grip -= points / (1.0F + DrownedTuning.GRIP_EXTRA_HOLDER_DIVISOR * holdingHelpers());
		if (grip <= 0.0F) {
			brokenFree(drowned);
		}
	}

	/** Its victim broke free (the meter ran out, or Riptide): their advancements, then every holder lets go and recoils. */
	public void brokenFree(Drowned drowned) {
		if (phases.is(State.DRAG) && victim instanceof net.minecraft.server.level.ServerPlayer player) {
			io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(player, "grip_broken");
			if (1 + holdingHelpers() >= DrownedTuning.UNDERTOW_HOLDERS) {
				io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(player, "grip_broken_three");
			}
		}
		release(drowned, true);
	}

	/** The meter points for one hit of {@code damage} (before armor) with {@code weapon}. */
	public static float gripPoints(ServerLevel level, @Nullable ItemStack weapon, float damage) {
		float points = DrownedTuning.GRIP_HIT_POINTS + DrownedTuning.GRIP_DAMAGE_POINTS * damage;
		if (weapon != null && !weapon.isEmpty()) {
			if (weapon.is(ItemTags.AXES)) {
				points *= DrownedTuning.GRIP_AXE_MULTIPLIER;
			}
			var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			Holder<Enchantment> impaling = enchantments.getOrThrow(Enchantments.IMPALING);
			Holder<Enchantment> knockback = enchantments.getOrThrow(Enchantments.KNOCKBACK);
			points += DrownedTuning.GRIP_IMPALING_POINTS_PER_LEVEL * EnchantmentHelper.getItemEnchantmentLevel(impaling, weapon);
			points += DrownedTuning.GRIP_KNOCKBACK_POINTS_PER_LEVEL * EnchantmentHelper.getItemEnchantmentLevel(knockback, weapon);
		}
		return points;
	}

	/** Lets go of its victim; with {@code recoil} it is pushed back and the victim nudged up. It then backs off. */
	public void release(Drowned drowned, boolean recoil) {
		release(drowned, recoil, recoil ? "the grip broke" : "let go");
	}

	private void release(Drowned drowned, boolean recoil, String why) {
		if (phases.is(State.JOIN) || phases.is(State.HELP)) {
			letGo(drowned, recoil, why);
			return;
		}
		LivingEntity held = victim;
		victim = null;
		grip = 0.0F;
		deepTarget = null;
		releaseHelpers(drowned, recoil);
		if (held == null && !phases.is(State.DRAG)) {
			return;
		}
		avoid = spot != null ? spot.floor() : drowned.blockPosition();
		if (held != null && held.getVehicle() == drowned) {
			held.stopRiding();
		}
		toRetreat(drowned, held != null ? held.position() : null, !recoil, why);
		if (recoil && held != null) {
			Vec3 away = drowned.position().subtract(held.position()).multiply(1.0, 0.0, 1.0);
			away = away.lengthSqr() < 1.0E-6 ? Vec3.ZERO : away.normalize().scale(DrownedTuning.RECOIL_SPEED);
			drowned.setDeltaMovement(away.x, 0.1, away.z);
			drowned.needsSync = true;
			held.setDeltaMovement(held.getDeltaMovement().add(0.0, DrownedTuning.RELEASE_LIFT, 0.0));
			held.syncVelocity = true;
			drowned.playSound(SoundEvents.DROWNED_HURT_WATER, 1.0F, 0.7F);
		}
	}

	/** Turns the rework off (a drowned made vanilla): lets go and rests, so vanilla's goals run. */
	public void stop(Drowned drowned) {
		release(drowned, false);
		toIdle(drowned, "made vanilla");
	}

	// --- backing off ------------------------------------------------------------------------------

	private void tickRetreat(Drowned drowned) {
		Vec3 from = retreatFrom;
		if (phases.settling()) {
			drowned.getNavigation().stop();
			if (from != null) {
				drowned.getLookControl().setLookAt(from.x, from.y, from.z, 30.0F, 30.0F);
			}
			return;
		}
		if (!retreating) {
			retreating = true;
			Vec3 away = from == null ? null : DefaultRandomPos.getPosAway(drowned, DrownedTuning.RETREAT_RANGE, DrownedTuning.RETREAT_HEIGHT, from);
			if (away != null) {
				drowned.getNavigation().moveTo(away.x, away.y, away.z, DrownedTuning.TRAVEL_SPEED);
			}
		}
	}

	// --- warded off ---------------------------------------------------------------------------------

	/** Warded off: lets go of whoever it holds or helps hold, gurgles, and leaves its legs to the ward's goal. */
	private void toWarded(Drowned drowned, String why) {
		LivingEntity held = victim;
		if (phases.is(State.DRAG)) {
			releaseHelpers(drowned, false);
			if (held != null && held.getVehicle() == drowned) {
				held.stopRiding();
			}
		}
		if (spot != null) {
			avoid = spot.floor();
		}
		victim = null;
		leader = null;
		spot = null;
		grip = 0.0F;
		deepTarget = null;
		calm(drowned);
		if (Warded.mover(drowned, 0) == null) {
			drowned.getNavigation().stop();
		}
		drowned.playSound(SoundEvents.DROWNED_AMBIENT_WATER, 1.0F, 0.8F);
		phases.go(State.WARDED, why);
	}

	private void tickWarded(Drowned drowned) {
		LivingEntity from = Warded.from(drowned);
		if (phases.settling()) {
			if (from != null) {
				drowned.getLookControl().setLookAt(from, 30.0F, 30.0F);
			}
			return;
		}
		if (from == null && Warded.mover(drowned, 0) == null) {
			toIdle(drowned, "the ward let it go");
		}
	}

	// --- turning -----------------------------------------------------------------------------------

	/** Turns its body toward {@code yaw} at most TURN_SPEED a tick (its head follows through the look control). */
	private static void turn(Drowned drowned, float yaw) {
		float next = Mth.approachDegrees(drowned.getYRot(), yaw, DrownedTuning.TURN_SPEED);
		drowned.setYRot(next);
		drowned.setYBodyRot(next);
	}

	// --- tests and previews --------------------------------------------------------------------------

	/** For tests and the client test: put it straight into lurking at {@code spot}. */
	public void lurkAt(Drowned drowned, LurkSpots.Spot spot) {
		this.spot = spot;
		still = true;
		toLurk(drowned, "set lurking (test)");
	}

	/** For the client test and a test world station: swim to {@code spot} and lurk there whether or not a player is near. */
	public void pinTo(Drowned drowned, LurkSpots.Spot spot) {
		pinned = true;
		pinnedSpot = spot;
		toTravel(drowned, spot, "pinned to its spot");
	}
}
