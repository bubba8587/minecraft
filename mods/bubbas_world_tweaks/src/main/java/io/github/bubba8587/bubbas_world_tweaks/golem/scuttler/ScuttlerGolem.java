// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import java.util.EnumSet;
import java.util.Set;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.shared.ai.Attempts;
import io.github.bubba8587.bubbas_world_tweaks.shared.ai.Phases;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Scuttler Golem: carries a whole barrel from its pickup to its drop-off, travelling underground. */
public class ScuttlerGolem extends AbstractGolem {
	/** The mind's states (specs/world-tweaks/scuttler-golem.md "Mind"); synced by ordinal for the client's animations. */
	public enum State { IDLE, SINKING, SURFACING, WAITING, SETTING_DOWN, GOING, STARTLED, HELD }

	/** What it does next: after a walk or a beat, or what it retries while waiting (saved by ordinal). */
	private enum Then { SINK, DELIVER, GO_SINK, GO_STATION, IDLE, PUT_BACK }

	/** Steps toward a patch's middle once on it: close enough (squared), or this many ticks at most. */
	private static final double CENTRED_SQ = 0.04;
	private static final int CENTRE_TICKS = 20;
	/** How far from its drop-off (across) it counts as being there, to head home underground when it can't walk home. */

	private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> DATA_PHASE_START = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Boolean> DATA_CARRYING = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.BOOLEAN);
	private static final BlockState SCULK = Blocks.SCULK.defaultBlockState();
	private static final State[] STATES = State.values();
	private static final Then[] THENS = Then.values();

	private final Phases<State> mind = Phases.of("scuttler", State.class)
			.openEnded(State.IDLE, "waits by its pickup for a ready barrel")
			.limit(State.GOING, WorldTweaksTuning.SCUTTLER_PAUSE_TICKS + WorldTweaksTuning.SCUTTLER_WALK_TICKS, State.WAITING)
			.limit(State.SINKING, WorldTweaksTuning.SCUTTLER_PAUSE_TICKS + WorldTweaksTuning.SCUTTLER_SINK_TICKS + WorldTweaksTuning.SCUTTLER_CHECK_TICKS,
					State.SURFACING)
			.limit(State.SURFACING, WorldTweaksTuning.SCUTTLER_SURFACE_TICKS + WorldTweaksTuning.SCUTTLER_CHECK_TICKS, State.WAITING)
			.limit(State.SETTING_DOWN, WorldTweaksTuning.SCUTTLER_PAUSE_TICKS + WorldTweaksTuning.SCUTTLER_CHECK_TICKS, State.WAITING)
			.limit(State.WAITING, WorldTweaksTuning.SCUTTLER_RETURN_TICKS, State.IDLE)
			.limit(State.STARTLED, WorldTweaksTuning.GOLEM_STARTLED_TICKS, State.WAITING)
			.openEnded(State.HELD, "on a lead or riding: a player is moving it")
			.beat(State.IDLE, WorldTweaksTuning.SCUTTLER_PAUSE_TICKS)
			.beat(State.GOING, WorldTweaksTuning.SCUTTLER_PAUSE_TICKS)
			.beat(State.SINKING, WorldTweaksTuning.SCUTTLER_PAUSE_TICKS)
			.beat(State.SETTING_DOWN, WorldTweaksTuning.SCUTTLER_PAUSE_TICKS)
			.beat(State.WAITING, WorldTweaksTuning.SCUTTLER_CHECK_TICKS)
			.beat(State.STARTLED, WorldTweaksTuning.GOLEM_STARTLE_BEAT_TICKS)
			.start(State.IDLE);

	private @Nullable BlockPos pickup;
	private @Nullable BlockPos dropoff;
	private ItemStack carried = ItemStack.EMPTY;
	private Then next = Then.GO_SINK;
	/** The patch it is walking to (its corner sculk), or null while walking to a station. */
	private @Nullable BlockPos patch;
	/** Bringing the barrel back to the pickup after the drop-off stayed blocked. */
	private boolean returning;
	private int centring;
	private @Nullable Entity startledBy;
	private final Attempts<BlockPos> patchWalks = new Attempts<>(WorldTweaksTuning.SCUTTLER_WALK_FAILS, WorldTweaksTuning.SCUTTLER_BAD_PATCH_TICKS);
	private final Attempts<BlockPos> stationWalks = new Attempts<>(WorldTweaksTuning.SCUTTLER_WALK_FAILS, WorldTweaksTuning.SCUTTLER_BAD_PATCH_TICKS);
	private final Attempts<BlockPos> homeWalks = new Attempts<>(WorldTweaksTuning.SCUTTLER_WALK_FAILS, WorldTweaksTuning.SCUTTLER_BAD_PATCH_TICKS);

	public ScuttlerGolem(EntityType<? extends ScuttlerGolem> type, Level level) {
		super(type, level);
		if (!level.isClientSide()) {
			this.mind.track(this);
		}
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.25F).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.MAX_HEALTH, 20.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PHASE, State.IDLE.ordinal());
		builder.define(DATA_PHASE_START, 0L);
		builder.define(DATA_CARRYING, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new StartledGoal());
		this.goalSelector.addGoal(2, new HoldStillGoal());
		this.goalSelector.addGoal(3, new GoToPickupGoal());
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	// --- State ---

	/** The mind's state (synced: right on the client too). */
	public State phase() {
		int i = this.entityData.get(DATA_PHASE);
		return i >= 0 && i < STATES.length ? STATES[i] : State.IDLE;
	}

	private void go(State state, String reason) {
		if (this.mind.is(state)) {
			return;
		}
		this.mind.go(state, reason);
		this.sync();
	}

	/** Tells clients the state and when its animation starts (sinking starts after its beat). */
	private void sync() {
		State state = this.mind.state();
		long start = this.level().getGameTime() + (state == State.SINKING ? WorldTweaksTuning.SCUTTLER_PAUSE_TICKS : 0);
		this.entityData.set(DATA_PHASE, state.ordinal());
		this.entityData.set(DATA_PHASE_START, start);
	}

	/** Bringing its barrel back to the pickup because the drop-off stayed blocked. */
	public boolean isReturning() {
		return this.returning;
	}

	public boolean isCarrying() {
		return this.entityData.get(DATA_CARRYING);
	}

	/** The carried barrel as an item, contents in its container component (empty when not carrying). */
	public ItemStack carried() {
		return this.carried;
	}

	public void setCarried(ItemStack stack) {
		this.carried = stack;
		this.entityData.set(DATA_CARRYING, !stack.isEmpty());
	}

	public @Nullable BlockPos pickup() {
		return this.pickup;
	}

	public @Nullable BlockPos dropoff() {
		return this.dropoff;
	}

	/** A new route; refused while it carries a barrel (it finishes the trip it is on). */
	public boolean setRoute(BlockPos pickup, BlockPos dropoff) {
		if (this.isCarrying()) {
			return false;
		}
		this.pickup = pickup.immutable();
		this.dropoff = dropoff.immutable();
		this.patch = null;
		this.next = Then.IDLE;
		State state = this.mind.state();
		if (state == State.SETTING_DOWN || state == State.GOING || state == State.WAITING) {
			this.getNavigation().stop();
			this.go(State.IDLE, "new route");
		}
		return true;
	}

	/** Client: how far into the ground it is (0 standing, 1 fully under). */
	public float sunk(float partialTicks) {
		State phase = this.phase();
		if (phase != State.SINKING && phase != State.SURFACING) {
			return 0.0F;
		}
		float ticks = this.level().getGameTime() - this.entityData.get(DATA_PHASE_START) + partialTicks;
		if (phase == State.SINKING) {
			return Math.clamp(ticks / WorldTweaksTuning.SCUTTLER_SINK_TICKS, 0.0F, 1.0F);
		}
		return 1.0F - Math.clamp(ticks / WorldTweaksTuning.SCUTTLER_SURFACE_TICKS, 0.0F, 1.0F);
	}

	// --- Ticking ---

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level && this.isAlive()) {
			this.tickMind(level);
		}
	}

	private boolean held() {
		return this.isLeashed() || this.isPassenger();
	}

	private void tickMind(ServerLevel level) {
		State before = this.mind.state();
		this.mind.tick();
		if (!this.mind.is(before)) {
			this.sync();
			this.timedOut(level, before);
		}
		State state = this.mind.state();
		int ticks = this.mind.ticksIn();
		if (this.held() && state != State.HELD && state != State.STARTLED && state != State.SURFACING) {
			if (state == State.SINKING && ticks > WorldTweaksTuning.SCUTTLER_PAUSE_TICKS) {
				this.surfaceEarly(level, ticks - WorldTweaksTuning.SCUTTLER_PAUSE_TICKS);
			} else {
				this.hold(state);
			}
			return;
		}
		switch (state) {
			case IDLE -> {
				if (!this.mind.settling() && (this.tickCount + this.getId()) % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0) {
					this.checkPickup(level);
				}
			}
			case GOING -> this.tickWalk(level);
			case SINKING -> this.tickSinking(level, ticks);
			case SURFACING -> {
				if (ticks % 3 == 0) {
					this.groundEffects(level, 6, ticks);
				}
				if (ticks >= WorldTweaksTuning.SCUTTLER_SURFACE_TICKS) {
					this.act(level, this.next);
				}
			}
			case SETTING_DOWN -> {
				if (ticks == WorldTweaksTuning.SCUTTLER_PAUSE_TICKS) {
					this.act(level, this.next);
				}
			}
			case WAITING -> {
				if (!this.mind.settling() && ticks % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0) {
					if (this.next == Then.PUT_BACK && this.canSetOff(level)) {
						this.returning = false;
						this.act(level, Then.GO_SINK);
					} else {
						this.act(level, this.next);
					}
				}
			}
			case STARTLED -> {
				if (this.mind.settling()) {
					this.getNavigation().stop();
					if (this.startledBy != null && this.startledBy.isAlive()) {
						this.getLookControl().setLookAt(this.startledBy, 30.0F, 30.0F);
					}
				}
			}
			case HELD -> {
				if (!this.held()) {
					this.go(State.WAITING, "let go");
				}
			}
		}
	}

	/** A state ran out of time: the mind is already in that state's fallback; this finishes the job. */
	private void timedOut(ServerLevel level, State from) {
		switch (from) {
			case GOING -> this.walkFailed(level, true);
			case WAITING -> this.waitedTooLong(level);
			case SINKING -> this.next = Then.GO_SINK;
			default -> {
			}
		}
	}

	/** On a lead or in a boat: it stops what it was doing and waits to be let go (keeping its barrel). */
	private void hold(State from) {
		if (from == State.IDLE || from == State.STARTLED) {
			this.next = Then.IDLE;
		} else if (from == State.SINKING) {
			this.next = Then.SINK;
		}
		this.getNavigation().stop();
		this.go(State.HELD, this.isLeashed() ? "leashed" : "riding");
	}

	/** Pulled out of the ground mid-dig: it comes back up from as far down as it got. */
	private void surfaceEarly(ServerLevel level, int dug) {
		float sunk = Math.clamp((float) dug / WorldTweaksTuning.SCUTTLER_SINK_TICKS, 0.0F, 1.0F);
		this.next = Then.GO_SINK;
		this.go(State.SURFACING, this.isLeashed() ? "pulled up on a lead" : "pulled up");
		this.entityData.set(DATA_PHASE_START, level.getGameTime() - Math.round((1.0F - sunk) * WorldTweaksTuning.SCUTTLER_SURFACE_TICKS));
	}

	/** Where it is heading: the drop-off with a barrel, the pickup without or when bringing the barrel back. */
	private @Nullable BlockPos destination() {
		return this.isCarrying() && !this.returning ? this.dropoff : this.pickup;
	}

	/** Where it sets off from: the other end. */
	private @Nullable BlockPos origin() {
		return this.isCarrying() && !this.returning ? this.pickup : this.dropoff;
	}

	/**
	 * It can take a barrel from the pickup to the drop-off now: a patch by the pickup, and the drop-off clear with a patch by it (or
	 * too far away to tell, unloaded).
	 */
	private boolean canSetOff(ServerLevel level) {
		if (this.pickup == null || this.dropoff == null || this.patchNear(level, this.pickup) == null) {
			return false;
		}
		return !level.isLoaded(this.dropoff) || ScuttlerStations.isDropoff(level, this.dropoff) && this.patchNear(level, this.dropoff) != null;
	}

	/** The nearest usable patch by a station, skipping patches it recently failed to reach; null when the station's area isn't loaded. */
	private @Nullable BlockPos patchNear(ServerLevel level, @Nullable BlockPos station) {
		if (station == null || this.pickup == null || this.dropoff == null || !areaLoaded(level, station, WorldTweaksTuning.SCUTTLER_PATCH_RADIUS)) {
			return null;
		}
		long now = level.getGameTime();
		return ScuttlerStations.patchNear(level, station, this.pickup, this.dropoff, pos -> this.patchWalks.skipped(pos, now));
	}

	/** Every chunk within {@code radius} of pos is loaded, so looking there loads nothing. */
	static boolean areaLoaded(ServerLevel level, BlockPos pos, int radius) {
		return level.hasChunksAt(pos.offset(-radius, 0, -radius), pos.offset(radius, 0, radius));
	}

	/** A patch to come up on at the other end, or the other end unloaded and too far to tell (it is checked again on arrival). */
	private boolean patchAtOtherEnd(ServerLevel level) {
		BlockPos to = this.destination();
		return to != null && (!areaLoaded(level, to, WorldTweaksTuning.SCUTTLER_PATCH_RADIUS) || this.patchNear(level, to) != null);
	}

	/** Where it comes up at the end of a trip: a clear patch by its destination, or null to stay under a while longer. */
	public @Nullable BlockPos arrivalPatch(ServerLevel level) {
		return this.patchNear(level, this.destination());
	}

	/** One step of the job: walk to a patch, sink, walk to its station, or set the barrel down. */
	private void act(ServerLevel level, Then what) {
		if (this.pickup == null || this.dropoff == null) {
			this.go(State.IDLE, "no route");
			return;
		}
		switch (what) {
			case GO_SINK -> {
				BlockPos found = this.patchNear(level, this.origin());
				if (found == null) {
					this.waitFor(Then.GO_SINK, "no patch by " + (this.origin() == this.pickup ? "the pickup" : "the drop-off"));
				} else {
					this.walkTo(found, Then.SINK);
				}
			}
			case SINK -> {
				if (this.patch == null || !this.onPatch(this.patch) || !ScuttlerStations.isPatch(level, this.patch, this.pickup, this.dropoff)) {
					this.act(level, Then.GO_SINK);
				} else if (!this.patchAtOtherEnd(level)) {
					this.waitFor(Then.SINK, "no patch at the other end");
				} else {
					this.next = Then.SINK;
					this.go(State.SINKING, "on the patch");
				}
			}
			case GO_STATION -> this.walkTo(null, !this.isCarrying() ? Then.IDLE : this.returning ? Then.PUT_BACK : Then.DELIVER);
			case DELIVER -> this.tryDeliver(level);
			case PUT_BACK -> this.tryPutBack(level);
			default -> this.go(State.IDLE, "back to idle");
		}
	}

	private void waitFor(Then what, String reason) {
		this.next = what;
		if (!this.mind.is(State.WAITING)) {
			this.getNavigation().stop();
			this.go(State.WAITING, reason);
		}
	}

	/** Walks onto a patch, or within reach of its destination station when {@code to} is null; then sinks or sets down. */
	private void walkTo(@Nullable BlockPos to, Then then) {
		this.patch = to;
		this.next = then;
		this.centring = 0;
		this.getNavigation().stop();
		this.go(State.GOING, to != null ? "to a patch" : "to the station");
	}

	/** The four blocks a golem stands in on a patch (above its sculk). */
	private static Set<BlockPos> patchCells(BlockPos corner) {
		return Set.of(corner.offset(0, 1, 0), corner.offset(1, 1, 0), corner.offset(0, 1, 1), corner.offset(1, 1, 1));
	}

	private static Vec3 patchMiddle(BlockPos corner) {
		return new Vec3(corner.getX() + 1.0, corner.getY() + 1.0, corner.getZ() + 1.0);
	}

	/** Standing on the patch: the block under its feet is one of the patch's four sculk blocks. */
	private boolean onPatch(BlockPos corner) {
		BlockPos feet = BlockPos.containing(this.getX(), this.getY() + 0.01, this.getZ());
		return patchCells(corner).contains(feet);
	}

	private @Nullable BlockPos stationSpot() {
		BlockPos station = this.destination();
		return station == null ? null : this.isCarrying() && !this.returning ? ScuttlerStations.barrelSpot(station) : station;
	}

	/** Within reach of the station, and (with a barrel) clear of the spot the barrel goes. */
	private boolean atStation() {
		BlockPos spot = this.stationSpot();
		if (spot == null) {
			return true;
		}
		double reach = WorldTweaksTuning.SCUTTLER_REACH;
		return this.distanceToSqr(Vec3.atCenterOf(spot)) <= reach * reach
				&& !(this.isCarrying() && this.getBoundingBox().intersects(new AABB(spot)));
	}

	private void tickWalk(ServerLevel level) {
		if (this.mind.settling()) {
			this.getNavigation().stop();
			return;
		}
		int ticks = this.mind.ticksIn() - WorldTweaksTuning.SCUTTLER_PAUSE_TICKS;
		if (this.patch != null) {
			if (this.onPatch(this.patch)) {
				Vec3 middle = patchMiddle(this.patch);
				double dx = middle.x - this.getX();
				double dz = middle.z - this.getZ();
				if (dx * dx + dz * dz > CENTRED_SQ && this.centring++ < CENTRE_TICKS) {
					this.getNavigation().stop();
					this.getMoveControl().setWantedPosition(middle.x, middle.y, middle.z, 0.6);
					return;
				}
				this.centring = 0;
				this.patchWalks.succeed();
				this.getNavigation().stop();
				this.next = Then.SINK;
				this.go(State.SINKING, "on the patch");
				return;
			}
			if (ticks % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0 && this.pickup != null && this.dropoff != null
					&& !ScuttlerStations.isPatch(level, this.patch, this.pickup, this.dropoff)) {
				this.act(level, Then.GO_SINK);
				return;
			}
		} else if (this.atStation()) {
			this.stationWalks.succeed();
			this.getNavigation().stop();
			if (this.isCarrying()) {
				this.next = this.returning ? Then.PUT_BACK : Then.DELIVER;
				this.go(State.SETTING_DOWN, "at the station");
			} else {
				this.go(State.IDLE, "home");
			}
			return;
		}
		if (ticks == 0 || this.getNavigation().isDone() && ticks % 10 == 0 || ticks % 40 == 0) {
			Path path = this.patch != null ? this.getNavigation().createPath(patchCells(this.patch), 0) : this.pathToStation(level);
			if (path == null || !path.canReach()) {
				if (this.walks().fail(this.walkTarget(), level.getGameTime())) {
					this.walkFailed(level, false);
					return;
				}
				Vec3 at = this.patch != null ? patchMiddle(this.patch) : this.stationSpot() == null ? this.position() : Vec3.atBottomCenterOf(this.stationSpot());
				if (this.distanceToSqr(at) < 9.0) {
					this.getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.8);
				} else if (path != null) {
					this.getNavigation().moveTo(path, 1.0);
				}
			} else {
				this.getNavigation().moveTo(path, 1.0);
			}
		}
	}

	private Attempts<BlockPos> walks() {
		return this.patch != null ? this.patchWalks : this.stationWalks;
	}

	private BlockPos walkTarget() {
		BlockPos spot = this.stationSpot();
		return this.patch != null ? this.patch : spot != null ? spot : this.blockPosition();
	}

	private @Nullable Path pathToStation(ServerLevel level) {
		BlockPos spot = this.stationSpot();
		if (spot == null) {
			return null;
		}
		Set<BlockPos> spots = ScuttlerStations.standSpots(level, spot);
		return spots.isEmpty() ? null : this.getNavigation().createPath(spots, 0);
	}

	/**
	 * A walk didn't get there (its paths can't reach, or it ran out of time): a patch is tried again or skipped for the next nearest;
	 * a station it can't reach counts as blocked.
	 */
	private void walkFailed(ServerLevel level, boolean timedOut) {
		this.getNavigation().stop();
		boolean givenUp = !timedOut || this.walks().fail(this.walkTarget(), level.getGameTime());
		if (this.patch != null) {
			this.patch = null;
			this.waitFor(Then.GO_SINK, givenUp ? "can't reach the patch: skipping it" : "walk to the patch ran out of time");
		} else if (!this.isCarrying()) {
			this.go(State.IDLE, "can't reach the pickup");
		} else if (givenUp) {
			this.stationBlocked(level);
		} else {
			this.waitFor(Then.GO_STATION, "walk to the station ran out of time");
		}
	}

	/** Carrying, and the station it heads for stays out of reach: it brings the barrel back, or (already bringing it back) sets it down. */
	private void stationBlocked(ServerLevel level) {
		if (!this.returning) {
			this.returning = true;
			this.act(level, Then.GO_SINK);
		} else if (!this.setDownBeside(level)) {
			this.waitFor(Then.GO_STATION, "nowhere to set it down");
		}
	}

	/**
	 * Waited out its limit (the mind is in IDLE): with a barrel it brings it back (or puts it back if it never left the pickup), or,
	 * already bringing it back, sets it down beside itself.
	 */
	private void waitedTooLong(ServerLevel level) {
		if (!this.isCarrying()) {
			return;
		}
		boolean atOrigin = this.next == Then.GO_SINK || this.next == Then.SINK;
		if (!this.returning) {
			this.returning = true;
			this.act(level, atOrigin ? Then.GO_STATION : Then.GO_SINK);
		} else if (!this.setDownBeside(level)) {
			this.waitFor(this.next, "nowhere to set it down");
		}
	}

	/** Sets the barrel down: on a station in reach that takes it, else on the nearest free spot beside itself (off sculk if it can); then rests. */
	private boolean setDownBeside(ServerLevel level) {
		double reach = WorldTweaksTuning.SCUTTLER_REACH * WorldTweaksTuning.SCUTTLER_REACH;
		BlockPos spot = null;
		if (this.dropoff != null && ScuttlerStations.isDropoff(level, this.dropoff)
				&& this.distanceToSqr(Vec3.atCenterOf(ScuttlerStations.barrelSpot(this.dropoff))) <= reach) {
			spot = ScuttlerStations.barrelSpot(this.dropoff);
		} else if (this.pickup != null && level.getBlockState(this.pickup).isAir() && level.getBlockState(this.pickup.below()).is(Blocks.SCULK)
				&& this.distanceToSqr(Vec3.atCenterOf(this.pickup)) <= reach) {
			spot = this.pickup;
		}
		if (spot == null) {
			spot = this.freeSpot(level, false);
		}
		if (spot == null) {
			spot = this.freeSpot(level, true);
		}
		if (spot == null) {
			return false;
		}
		this.getNavigation().stop();
		if (!this.setDown(level, spot, false)) {
			return false;
		}
		this.returning = false;
		this.go(State.IDLE, "set it down beside itself");
		return true;
	}

	private @Nullable BlockPos freeSpot(ServerLevel level, boolean onSculk) {
		return level.findBlocksInBoxByManhattanDistance(this.blockPosition(), 2, 1)
				.findFirst((pos, state) -> this.canSetDown(level, pos, state, onSculk))
				.map(BlockPos::immutable)
				.orElse(null);
	}

	private boolean canSetDown(ServerLevel level, BlockPos pos, BlockState state, boolean onSculk) {
		BlockPos below = pos.below();
		BlockState under = level.getBlockState(below);
		if (!state.canBeReplaced() || !state.getFluidState().isEmpty() || !under.isFaceSturdy(level, below, Direction.UP)) {
			return false;
		}
		if (under.is(Blocks.SCULK) && !onSculk) {
			return false;
		}
		AABB box = new AABB(pos);
		return !this.getBoundingBox().intersects(box) && level.getEntitiesOfClass(LivingEntity.class, box).isEmpty();
	}

	/** At home: takes a ready barrel it can take somewhere; carrying already, heads for a patch; away and stuck, heads home underground. */
	private void checkPickup(ServerLevel level) {
		if (this.pickup == null || this.dropoff == null) {
			return;
		}
		if (this.isCarrying()) {
			this.act(level, Then.GO_SINK);
			return;
		}
		double reach = WorldTweaksTuning.SCUTTLER_REACH;
		if (this.distanceToSqr(Vec3.atCenterOf(this.pickup)) > reach * reach) {
			if (this.homeWalks.skipped(this.pickup, level.getGameTime()) || !areaLoaded(level, this.pickup, 1)) {
				// It can't walk home: it goes home underground from a patch by its drop-off
				this.act(level, Then.GO_SINK);
			}
			return;
		}
		this.homeWalks.succeed();
		if (ScuttlerStations.isPickup(level, this.pickup) && ScuttlerStations.isReady(level, this.pickup) && this.canSetOff(level)) {
			this.takeBarrel(level, this.pickup);
			this.act(level, Then.GO_SINK);
		}
	}

	/** Lifts the barrel off the pickup with everything in it. */
	public void takeBarrel(ServerLevel level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) {
			return;
		}
		ItemStack stack = new ItemStack(Items.BARREL);
		stack.applyComponents(barrel.collectComponents());
		barrel.clearContent();
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.gameEvent(this, GameEvent.BLOCK_DESTROY, pos);
		this.playSound(SoundEvents.BARREL_CLOSE, 1.0F, 0.8F);
		this.setCarried(stack);
	}

	/** Sets the barrel down on the drop-off; waits while it is occupied, steps up if it is out of reach. */
	private void tryDeliver(ServerLevel level) {
		if (this.dropoff == null || !ScuttlerStations.isDropoff(level, this.dropoff)) {
			this.waitFor(Then.DELIVER, "drop-off blocked");
			return;
		}
		if (!this.atStation()) {
			this.act(level, Then.GO_STATION);
			return;
		}
		if (!this.setDown(level, ScuttlerStations.barrelSpot(this.dropoff), true)) {
			this.waitFor(Then.DELIVER, "the barrel can't be placed");
			return;
		}
		io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.awardNear(level, this.position(),
				WorldTweaksTuning.ADVANCEMENT_WITNESS_RADIUS, "scuttler_delivered");
		this.act(level, Then.GO_SINK);
	}

	/** Back at the pickup with the barrel: sets it back on its sculk, or waits while the spot is taken (or the drop-off frees up). */
	private void tryPutBack(ServerLevel level) {
		if (this.pickup == null || !level.getBlockState(this.pickup).isAir() || !level.getBlockState(this.pickup.below()).is(Blocks.SCULK)) {
			this.waitFor(Then.PUT_BACK, "can't put it back");
			return;
		}
		if (!this.atStation()) {
			this.act(level, Then.GO_STATION);
			return;
		}
		if (!this.setDown(level, this.pickup, false)) {
			this.waitFor(Then.PUT_BACK, "the barrel can't be placed");
			return;
		}
		this.returning = false;
		this.go(State.IDLE, "put it back");
	}

	private boolean setDown(ServerLevel level, BlockPos spot, boolean delivered) {
		level.setBlock(spot, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), Block.UPDATE_ALL);
		if (!(level.getBlockEntity(spot) instanceof BarrelBlockEntity barrel)) {
			return false;
		}
		barrel.applyComponentsFromItemStack(this.carried);
		ScuttlerStations.markDelivered(level, spot, barrel, delivered);
		level.gameEvent(this, GameEvent.BLOCK_PLACE, spot);
		this.playSound(SoundEvents.BARREL_OPEN, 1.0F, 0.8F);
		this.setCarried(ItemStack.EMPTY);
		return true;
	}

	/** After its beat on the patch: digs in (checking the patch and the other end first), and once under, travels. */
	private void tickSinking(ServerLevel level, int ticks) {
		int pause = WorldTweaksTuning.SCUTTLER_PAUSE_TICKS;
		if (ticks < pause) {
			this.getNavigation().stop();
			return;
		}
		if (ticks == pause) {
			if (this.pickup == null || this.dropoff == null || this.patch == null || !this.onPatch(this.patch)
					|| !ScuttlerStations.isPatch(level, this.patch, this.pickup, this.dropoff)) {
				this.act(level, Then.GO_SINK);
				return;
			}
			if (!this.patchAtOtherEnd(level)) {
				this.waitFor(Then.SINK, "no patch at the other end");
				return;
			}
			this.playSound(SoundEvents.SCULK_BLOCK_SPREAD, 1.0F, 0.9F);
			this.gameEvent(GameEvent.ENTITY_ACTION);
		}
		if (ticks % 3 == 0) {
			this.groundEffects(level, 6, ticks);
		}
		if (ticks >= pause + WorldTweaksTuning.SCUTTLER_SINK_TICKS) {
			this.travel(level);
		}
	}

	/** Fully under: into transit to the patch by its destination; with none there any more, it comes back up where it is. */
	private void travel(ServerLevel level) {
		BlockPos to = this.destination();
		BlockPos target = to != null && !areaLoaded(level, to, WorldTweaksTuning.SCUTTLER_PATCH_RADIUS) ? to : this.arrivalPatch(level);
		if (target == null || !ScuttlerTransit.send(level, this, target)) {
			this.next = Then.GO_SINK;
			this.go(State.SURFACING, "nowhere to come up");
		}
	}

	/** Called on the reloaded golem just before it is added back on the patch by its destination. */
	public void surfacing(ServerLevel level) {
		this.next = Then.GO_STATION;
		this.patch = null;
		this.go(State.SURFACING, "arrived");
		BlockPos to = this.destination();
		if (to != null) {
			this.lookAt(EntityAnchorArgument.Anchor.FEET, Vec3.atCenterOf(to));
		}
		this.yBodyRot = this.getYRot();
		this.yHeadRot = this.getYRot();
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.NEUTRAL, 1.0F, 1.0F);
		level.gameEvent(null, GameEvent.ENTITY_PLACE, this.blockPosition());
	}

	private void groundEffects(ServerLevel level, int count, int ticks) {
		double x = this.getX();
		double y = this.getY() + 0.1;
		double z = this.getZ();
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, SCULK), x, y, z, count, 0.35, 0.05, 0.35, 0.1);
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, x, y, z, 2, 0.4, 0.05, 0.4, 0.01);
		if (ticks % 9 == 0) {
			level.sendParticles(ParticleTypes.SCULK_SOUL, x, y + 0.2, z, 1, 0.2, 0.0, 0.2, 0.02);
			this.playSound(SoundEvents.SCULK_BLOCK_SPREAD, 0.6F, 0.8F + this.random.nextFloat() * 0.4F);
		}
	}

	// --- Being hit ---

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive() && source.is(DamageTypeTags.PANIC_CAUSES)) {
			this.startle(source.getEntity());
		}
		return hurt;
	}

	/** Hit: it stops, looks at whoever hit it, and runs; then picks up where it left off. Sinking and surfacing finish first. */
	private void startle(@Nullable Entity by) {
		State state = this.mind.state();
		if (state == State.SURFACING || state == State.SINKING && this.mind.ticksIn() >= WorldTweaksTuning.SCUTTLER_PAUSE_TICKS) {
			return;
		}
		if (state == State.IDLE || state == State.HELD) {
			this.next = Then.IDLE;
		} else if (state == State.SINKING) {
			this.next = Then.SINK;
		}
		this.startledBy = by;
		this.getNavigation().stop();
		this.go(State.STARTLED, "hit");
	}

	// --- Interaction ---

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()) {
			if (this.level() instanceof ServerLevel level) {
				ScuttlerStations.startLink(level, player, this);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	@Override
	public boolean isPushable() {
		return this.phase() == State.IDLE && super.isPushable();
	}

	// --- Sounds ---

	@Override
	protected void playStepSound(BlockPos pos, BlockState blockState) {
		this.playSound(SoundEvents.SCULK.stepSound().orElseThrow().value(), 0.3F, 1.2F);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.SCULK.hitSound().orElseThrow().value();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SCULK.breakSound().orElseThrow().value();
	}

	// --- Death ---

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		if (!this.carried.isEmpty()) {
			this.spawnAtLocation(level, this.carried);
			this.setCarried(ItemStack.EMPTY);
		}
	}

	// --- Goals ---

	/** Startled, after its beat: vanilla's panic run. */
	private class StartledGoal extends PanicGoal {
		StartledGoal() {
			super(ScuttlerGolem.this, WorldTweaksTuning.GOLEM_PANIC_SPEED);
		}

		@Override
		public boolean canUse() {
			return ScuttlerGolem.this.mind.is(State.STARTLED) && !ScuttlerGolem.this.mind.settling() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return ScuttlerGolem.this.mind.is(State.STARTLED) && super.canContinueToUse();
		}
	}

	/** Holds the body for the mind while it works: walking, digging, waiting, setting down. */
	private class HoldStillGoal extends Goal {
		HoldStillGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			State state = ScuttlerGolem.this.mind.state();
			return state != State.IDLE && state != State.STARTLED && state != State.HELD;
		}

		@Override
		public void start() {
			if (!ScuttlerGolem.this.mind.is(State.GOING)) {
				ScuttlerGolem.this.getNavigation().stop();
			}
		}
	}

	/** With a route, walks back beside its pickup; a pickup it can't path to is left a while. */
	private class GoToPickupGoal extends Goal {
		private int repath;

		GoToPickupGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			ScuttlerGolem golem = ScuttlerGolem.this;
			return golem.pickup != null && golem.mind.is(State.IDLE) && !golem.mind.settling()
					&& golem.level() instanceof ServerLevel level && areaLoaded(level, golem.pickup, 1)
					&& golem.distanceToSqr(Vec3.atCenterOf(golem.pickup)) > WorldTweaksTuning.SCUTTLER_REACH * WorldTweaksTuning.SCUTTLER_REACH
					&& !golem.homeWalks.skipped(golem.pickup, golem.level().getGameTime());
		}

		@Override
		public void start() {
			this.repath = 0;
		}

		@Override
		public void tick() {
			ScuttlerGolem golem = ScuttlerGolem.this;
			if (golem.pickup == null || --this.repath > 0) {
				return;
			}
			this.repath = 20;
			BlockPos spot = ScuttlerStations.standSpot(golem.level(), golem.pickup);
			Path path = golem.getNavigation().createPath(spot, 0);
			if ((path == null || !path.canReach()) && golem.homeWalks.fail(golem.pickup, golem.level().getGameTime())) {
				golem.getNavigation().stop();
				return;
			}
			if (path != null) {
				golem.getNavigation().moveTo(path, 1.0);
			}
		}
	}

	// --- Saving ---

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("pickup", BlockPos.CODEC, this.pickup);
		output.storeNullable("dropoff", BlockPos.CODEC, this.dropoff);
		if (!this.carried.isEmpty()) {
			output.store("carried", ItemStack.CODEC, this.carried);
		}
		output.putInt("phase", this.mind.state().ordinal());
		output.putInt("phase_ticks", this.mind.ticksIn());
		output.putLong("phase_age", this.level().getGameTime() - this.entityData.get(DATA_PHASE_START));
		output.putInt("next", this.next.ordinal());
		output.putBoolean("returning", this.returning);
		output.storeNullable("patch", BlockPos.CODEC, this.patch);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.pickup = input.read("pickup", BlockPos.CODEC).orElse(null);
		this.dropoff = input.read("dropoff", BlockPos.CODEC).orElse(null);
		this.setCarried(input.read("carried", ItemStack.CODEC).orElse(ItemStack.EMPTY));
		int phase = input.getIntOr("phase", 0);
		int then = input.getIntOr("next", Then.GO_SINK.ordinal());
		this.next = then >= 0 && then < THENS.length ? THENS[then] : Then.GO_SINK;
		this.returning = input.getBooleanOr("returning", false);
		this.patch = input.read("patch", BlockPos.CODEC).orElse(null);
		State state = phase >= 0 && phase < STATES.length ? STATES[phase] : State.IDLE;
		if (state == State.SINKING || state == State.SURFACING) {
			this.resume(state, input.getIntOr("phase_ticks", 0), input.getLongOr("phase_age", 0L));
		} else {
			this.go(state, "loaded");
		}
	}

	/** Loaded mid-dig: carries on from as far as it had got, on the server and in the synced animation. */
	private void resume(State state, int ticks, long age) {
		this.mind.resume(state, ticks, "loaded");
		this.entityData.set(DATA_PHASE, state.ordinal());
		this.entityData.set(DATA_PHASE_START, this.level().getGameTime() - age);
	}
}
