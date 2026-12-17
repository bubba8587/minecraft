// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import java.util.EnumSet;
import java.util.Set;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes;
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

/**
 * The Scuttler Golem: tends a rune-addressed 2x2 sculk patch and carries ready barrels under ceiling runes
 * (up to 8 spots within 5 blocks) underground to matching-address partner patches.
 */
public class ScuttlerGolem extends AbstractGolem {
	/** The mind's states (specs/world-tweaks/scuttler-golem.md "Mind"); synced by ordinal for the client's animations. */
	public enum State { IDLE, SINKING, SURFACING, WAITING, SETTING_DOWN, GOING, STARTLED, HELD }

	/** What it does next: after a walk or a beat, or what it retries while waiting (saved by ordinal). */
	private enum Then { SINK, PICK_UP, DELIVER, GO_SINK, GO_STATION, IDLE, PUT_BACK }

	private static final double CENTRED_SQ = 0.04;
	private static final int CENTRE_TICKS = 20;

	private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> DATA_PHASE_START = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Boolean> DATA_CARRYING = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.BOOLEAN);
	private static final BlockState SCULK = Blocks.SCULK.defaultBlockState();
	private static final State[] STATES = State.values();
	private static final Then[] THENS = Then.values();

	private final Phases<State> mind = Phases.of("scuttler", State.class)
			.openEnded(State.IDLE, "tends its home 2x2 sculk patch for ready barrels")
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

	/** Home 2x2 sculk patch (NW corner) this Scuttler tends. */
	private @Nullable BlockPos homePatch;
	/** Active delivery job: destination patch corner, barrel rune, and floor/ceiling spots. */
	private @Nullable BlockPos jobDestPatch;
	private int jobRune = ScuttlerRunes.BLANK;
	private @Nullable BlockPos jobPickupSpot;
	private @Nullable BlockPos jobPickupCeiling;
	private @Nullable BlockPos jobDropoffSpot;
	private @Nullable BlockPos jobDropoffCeiling;

	private ItemStack carried = ItemStack.EMPTY;
	private Then next = Then.IDLE;
	/** The patch it is currently walking to or sinking into (NW corner), or null while walking to a barrel spot. */
	private @Nullable BlockPos patch;
	/** Bringing the barrel back to its pickup spot after the drop-off stayed blocked. */
	private boolean returning;
	/** The barrel it carries was lifted at the far patch and goes home (the return trip). */
	private boolean homeward;
	private int centring;
	private @Nullable Entity startledBy;
	/** The patch and ceiling rune it keeps lit. */
	private @Nullable BlockPos litPatch;
	private @Nullable BlockPos litCeiling;
	private boolean enteringTransit;
	/** Loaded while digging in or coming up: its patch glow is put back on the next tick. */
	private boolean relightPatch;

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
		this.goalSelector.addGoal(3, new GoToHomePatchGoal());
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	// --- State & accessors ---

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

	private void sync() {
		State state = this.mind.state();
		long start = this.level().getGameTime() + (state == State.SINKING ? WorldTweaksTuning.SCUTTLER_PAUSE_TICKS : 0);
		this.entityData.set(DATA_PHASE, state.ordinal());
		this.entityData.set(DATA_PHASE_START, start);
	}

	public boolean isReturning() {
		return this.returning;
	}

	public boolean isCarrying() {
		return this.entityData.get(DATA_CARRYING);
	}

	public ItemStack carried() {
		return this.carried;
	}

	public void setCarried(ItemStack stack) {
		this.carried = stack;
		this.entityData.set(DATA_CARRYING, !stack.isEmpty());
	}

	public @Nullable BlockPos homePatch() {
		return this.homePatch;
	}

	/** Assigns this Scuttler to a 2x2 sculk patch (NW corner) and updates patch glow; left homeless if another Scuttler holds it. */
	public void assignHomePatch(ServerLevel level, @Nullable BlockPos corner) {
		BlockPos nextHome = corner == null ? null : corner.immutable();
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		if (!java.util.Objects.equals(this.homePatch, nextHome)) {
			net.unassignScuttler(level, this.homePatch, this.getUUID());
			this.homePatch = nextHome;
		}
		if (this.homePatch != null && !net.assignScuttler(level, this.homePatch, this.getUUID())) {
			this.homePatch = null;
		}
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

	// --- Glow tracking helpers ---

	private void setLitPatch(ServerLevel level, @Nullable BlockPos corner) {
		BlockPos nextLit = corner == null ? null : corner.immutable();
		if (java.util.Objects.equals(this.litPatch, nextLit)) {
			return;
		}
		if (this.litPatch != null) {
			ScuttlerNetwork.setPatchTraversing(level, this.litPatch, this.getUUID(), false);
		}
		this.litPatch = nextLit;
		if (this.litPatch != null) {
			ScuttlerNetwork.setPatchTraversing(level, this.litPatch, this.getUUID(), true);
		}
	}

	private void setLitCeiling(ServerLevel level, @Nullable BlockPos ceiling, @Nullable BlockPos spot) {
		BlockPos nextLit = ceiling == null ? null : ceiling.immutable();
		if (java.util.Objects.equals(this.litCeiling, nextLit)) {
			return;
		}
		if (this.litCeiling != null) {
			ScuttlerNetwork.setCeilingActive(level, this.litCeiling, null, this.getUUID(), false);
		}
		this.litCeiling = nextLit;
		if (this.litCeiling != null) {
			ScuttlerNetwork.setCeilingActive(level, this.litCeiling, spot, this.getUUID(), true);
		}
	}

	private void clearJob(ServerLevel level) {
		this.setLitCeiling(level, null, null);
		this.jobDestPatch = null;
		this.jobRune = ScuttlerRunes.BLANK;
		this.jobPickupSpot = null;
		this.jobPickupCeiling = null;
		this.jobDropoffSpot = null;
		this.jobDropoffCeiling = null;
		this.returning = false;
		this.homeward = false;
		this.patch = null;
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
		if (this.relightPatch) {
			this.relightPatch = false;
			if (state == State.SINKING || state == State.SURFACING) {
				this.setLitPatch(level, this.patch != null ? this.patch : ScuttlerStations.findPatchContaining(level, this.blockPosition().below()));
			}
		}
		if (this.held() && state != State.HELD && state != State.STARTLED && state != State.SURFACING) {
			if (state == State.SINKING && ticks > WorldTweaksTuning.SCUTTLER_PAUSE_TICKS) {
				this.surfaceEarly(level, ticks - WorldTweaksTuning.SCUTTLER_PAUSE_TICKS);
			} else {
				this.hold(level, state);
			}
			return;
		}
		switch (state) {
			case IDLE -> {
				this.setLitPatch(level, null);
				if (!this.mind.settling() && (this.tickCount + this.getId()) % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0) {
					this.checkStations(level);
				}
			}
			case GOING -> this.tickWalk(level);
			case SINKING -> this.tickSinking(level, ticks);
			case SURFACING -> {
				if (ticks % 3 == 0) {
					this.groundEffects(level, 6, ticks);
				}
				if (ticks >= WorldTweaksTuning.SCUTTLER_SURFACE_TICKS) {
					this.setLitPatch(level, null);
					this.afterSurfacing(level);
				}
			}
			case SETTING_DOWN -> {
				if (ticks == WorldTweaksTuning.SCUTTLER_PAUSE_TICKS) {
					this.act(level, this.next);
				}
			}
			case WAITING -> {
				if (!this.mind.settling() && ticks % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0) {
					if (this.next == Then.PUT_BACK && this.canRedeliver(level)) {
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
					this.afterReleased(level);
				}
			}
		}
	}

	private void timedOut(ServerLevel level, State from) {
		switch (from) {
			case GOING -> this.walkFailed(level, true);
			case WAITING -> this.waitedTooLong(level);
			case SINKING -> {
				this.setLitPatch(level, null);
				this.next = Then.GO_SINK;
			}
			default -> {
			}
		}
	}

	private void hold(ServerLevel level, State from) {
		this.setLitPatch(level, null);
		if (from == State.IDLE || from == State.STARTLED) {
			this.next = Then.IDLE;
		} else if (from == State.SINKING) {
			this.next = Then.SINK;
		}
		this.getNavigation().stop();
		this.go(State.HELD, this.isLeashed() ? "leashed" : "riding");
	}

	/** Released from a lead or boat: if empty near a new carved patch, adopt it; otherwise resume. */
	private void afterReleased(ServerLevel level) {
		if (!this.isCarrying()) {
			BlockPos near = ScuttlerStations.findNearestPatch(level, this.blockPosition(), WorldTweaksTuning.SCUTTLER_STATION_RADIUS, true, p -> false);
			if (near != null && !near.equals(this.homePatch) && ScuttlerNetwork.get(level).canClaim(level, near, this.getUUID())) {
				this.clearJob(level);
				this.assignHomePatch(level, near);
				this.go(State.IDLE, "adopted new patch");
				return;
			}
		}
		this.go(State.WAITING, "let go");
	}

	private void surfaceEarly(ServerLevel level, int dug) {
		float sunk = Math.clamp((float) dug / WorldTweaksTuning.SCUTTLER_SINK_TICKS, 0.0F, 1.0F);
		this.next = Then.GO_SINK;
		this.go(State.SURFACING, this.isLeashed() ? "pulled up on a lead" : "pulled up");
		this.entityData.set(DATA_PHASE_START, level.getGameTime() - Math.round((1.0F - sunk) * WorldTweaksTuning.SCUTTLER_SURFACE_TICKS));
	}

	// --- Patch & destination helpers ---

	/** The patch by the carried barrel's pickup spot. */
	private @Nullable BlockPos barrelFrom() {
		return this.homeward ? this.jobDestPatch : this.homePatch;
	}

	/** The patch by the carried barrel's drop-off spot. */
	private @Nullable BlockPos barrelTo() {
		return this.homeward ? this.homePatch : this.jobDestPatch;
	}

	/** Which 2x2 patch this leg is heading to underground. */
	private @Nullable BlockPos targetPatch() {
		if (!this.isCarrying()) {
			return this.homePatch;
		}
		return this.returning ? this.barrelFrom() : this.barrelTo();
	}

	/** Which 2x2 patch this leg is departing from. */
	private @Nullable BlockPos originPatch() {
		if (!this.isCarrying()) {
			return this.jobDestPatch;
		}
		return this.returning ? this.barrelTo() : this.barrelFrom();
	}

	/** Every chunk within {@code radius} of pos is loaded, so looking there loads nothing. */
	static boolean areaLoaded(ServerLevel level, BlockPos pos, int radius) {
		return level.hasChunksAt(pos.offset(-radius, 0, -radius), pos.offset(radius, 0, radius));
	}

	private boolean patchAtOtherEnd(ServerLevel level) {
		BlockPos to = this.targetPatch();
		return to != null && (!areaLoaded(level, to, 2) || this.arrivalPatch(level) != null);
	}

	/** Where it comes up at the end of a trip: the target 2x2 patch if intact and clear, else the nearest other clear one by it (not the one it left), else null. */
	public @Nullable BlockPos arrivalPatch(ServerLevel level) {
		BlockPos to = this.targetPatch();
		if (to == null || !areaLoaded(level, to, 2)) {
			return null;
		}
		if (ScuttlerStations.isPatch(level, to)) {
			return to;
		}
		BlockPos from = this.originPatch();
		return ScuttlerStations.findNearestPatch(level, to, WorldTweaksTuning.SCUTTLER_STATION_RADIUS, false, p -> p.equals(from));
	}

	/** The patch it digs in through: the leg's origin if intact and reachable, else the nearest other clear patch by it. */
	private @Nullable BlockPos sinkPatch(ServerLevel level) {
		BlockPos origin = this.originPatch();
		long now = level.getGameTime();
		if (origin != null && areaLoaded(level, origin, 2) && ScuttlerStations.isPatch(level, origin) && !this.patchWalks.skipped(origin, now)) {
			return origin;
		}
		return ScuttlerStations.findNearestPatch(level, this.blockPosition(), WorldTweaksTuning.SCUTTLER_STATION_RADIUS, false,
				p -> p.equals(origin) || this.patchWalks.skipped(p, now));
	}

	private boolean canRedeliver(ServerLevel level) {
		BlockPos from = this.barrelFrom();
		BlockPos to = this.barrelTo();
		if (from == null || to == null || this.jobRune < 0 || !ScuttlerStations.isPatch(level, from)) {
			return false;
		}
		if (!areaLoaded(level, to, WorldTweaksTuning.SCUTTLER_STATION_RADIUS + 2)) {
			return true;
		}
		if (!ScuttlerStations.isPatch(level, to)) {
			return false;
		}
		return this.findMatchingEmptyAt(level, to, this.jobRune) != null;
	}

	private ScuttlerStations.@Nullable BarrelStation findMatchingEmptyAt(ServerLevel level, BlockPos patchCorner, int rune) {
		for (ScuttlerStations.BarrelStation s : ScuttlerStations.barrelStations(level, patchCorner)) {
			if (s.rune() == rune && !s.spot().equals(this.jobPickupSpot) && ScuttlerStations.isEmptySpot(level, s.spot())) {
				return s;
			}
		}
		return null;
	}

	// --- Main action dispatch ---

	private void afterSurfacing(ServerLevel level) {
		if (this.next == Then.GO_SINK) {
			this.act(level, Then.GO_SINK);
			return;
		}
		if (!this.isCarrying()) {
			this.clearJob(level);
			this.go(State.IDLE, "home from delivery");
			return;
		}
		if (!this.returning) {
			if (this.barrelTo() != null && this.jobRune >= 0) {
				ScuttlerStations.BarrelStation match = this.findMatchingEmptyAt(level, this.barrelTo(), this.jobRune);
				if (match != null) {
					this.jobDropoffSpot = match.spot();
					this.jobDropoffCeiling = match.ceiling();
				}
			}
			if (this.jobDropoffSpot == null) {
				this.waitFor(Then.DELIVER, "no empty matching drop-off spot");
				return;
			}
			this.setLitCeiling(level, this.jobDropoffCeiling, this.jobDropoffSpot);
			this.walkTo(null, Then.DELIVER);
		} else {
			this.walkTo(null, Then.PUT_BACK);
		}
	}

	private void act(ServerLevel level, Then what) {
		switch (what) {
			case PICK_UP -> this.tryPickUp(level);
			case GO_SINK -> {
				BlockPos through = this.sinkPatch(level);
				if (through == null) {
					this.waitFor(Then.GO_SINK, "no intact patch to dig in through");
				} else {
					this.walkTo(through, Then.SINK);
				}
			}
			case SINK -> {
				if (this.patch == null || !this.onPatch(this.patch) || !ScuttlerStations.isPatch(level, this.patch)) {
					this.act(level, Then.GO_SINK);
				} else if (!this.patchAtOtherEnd(level)) {
					this.waitFor(Then.SINK, "no patch at the other end");
				} else {
					this.next = Then.SINK;
					this.setLitPatch(level, this.patch);
					this.go(State.SINKING, "on the patch");
				}
			}
			case GO_STATION -> {
				if (!this.isCarrying()) {
					this.clearJob(level);
					this.go(State.IDLE, "idle");
				} else {
					this.walkTo(null, this.returning ? Then.PUT_BACK : Then.DELIVER);
				}
			}
			case DELIVER -> this.tryDeliver(level);
			case PUT_BACK -> this.tryPutBack(level);
			default -> {
				if (!this.isCarrying()) {
					this.clearJob(level);
				}
				this.go(State.IDLE, "back to idle");
			}
		}
	}

	private void waitFor(Then what, String reason) {
		this.next = what;
		if (!this.mind.is(State.WAITING)) {
			this.getNavigation().stop();
			this.go(State.WAITING, reason);
		}
	}

	private void walkTo(@Nullable BlockPos toPatch, Then then) {
		this.patch = toPatch == null ? null : toPatch.immutable();
		this.next = then;
		this.centring = 0;
		this.getNavigation().stop();
		this.go(State.GOING, toPatch != null ? "to a patch" : "to a barrel spot");
	}

	private static Set<BlockPos> patchCells(BlockPos corner) {
		return Set.of(corner.offset(0, 1, 0), corner.offset(1, 1, 0), corner.offset(0, 1, 1), corner.offset(1, 1, 1));
	}

	private static Vec3 patchMiddle(BlockPos corner) {
		return new Vec3(corner.getX() + 1.0, corner.getY() + 1.0, corner.getZ() + 1.0);
	}

	private boolean onPatch(BlockPos corner) {
		BlockPos feet = BlockPos.containing(this.getX(), this.getY() + 0.01, this.getZ());
		return patchCells(corner).contains(feet);
	}

	/** Current barrel spot it is walking to (pickup, dropoff, or put-back). */
	private @Nullable BlockPos currentBarrelSpot() {
		if (this.next == Then.PICK_UP || this.returning) {
			return this.jobPickupSpot;
		}
		if (this.isCarrying()) {
			return this.jobDropoffSpot;
		}
		return null;
	}

	private boolean atBarrelSpot() {
		BlockPos spot = this.currentBarrelSpot();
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
				this.setLitPatch(level, this.patch);
				this.go(State.SINKING, "on the patch");
				return;
			}
			if (ticks % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0 && !ScuttlerStations.isPatch(level, this.patch)) {
				this.act(level, Then.GO_SINK);
				return;
			}
		} else if (this.atBarrelSpot()) {
			this.stationWalks.succeed();
			this.getNavigation().stop();
			if (this.next == Then.PICK_UP) {
				this.go(State.SETTING_DOWN, "at barrel to lift");
			} else if (this.isCarrying()) {
				this.next = this.returning ? Then.PUT_BACK : Then.DELIVER;
				this.go(State.SETTING_DOWN, "at barrel spot");
			} else {
				this.clearJob(level);
				this.go(State.IDLE, "home");
			}
			return;
		}
		if (ticks == 0 || this.getNavigation().isDone() && ticks % 10 == 0 || ticks % 40 == 0) {
			Path path = this.patch != null ? this.getNavigation().createPath(patchCells(this.patch), 0) : this.pathToBarrel(level);
			if (path == null || !path.canReach()) {
				if (this.walks().fail(this.walkTarget(), level.getGameTime())) {
					this.walkFailed(level, false);
					return;
				}
				BlockPos spot = this.currentBarrelSpot();
				Vec3 at = this.patch != null ? patchMiddle(this.patch) : spot == null ? this.position() : Vec3.atBottomCenterOf(spot);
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
		BlockPos spot = this.currentBarrelSpot();
		return this.patch != null ? this.patch : spot != null ? spot : this.blockPosition();
	}

	private @Nullable Path pathToBarrel(ServerLevel level) {
		BlockPos spot = this.currentBarrelSpot();
		if (spot == null) {
			return null;
		}
		Set<BlockPos> spots = ScuttlerStations.standSpots(level, spot);
		return spots.isEmpty() ? null : this.getNavigation().createPath(spots, 0);
	}

	private void walkFailed(ServerLevel level, boolean timedOut) {
		this.getNavigation().stop();
		boolean givenUp = !timedOut || this.walks().fail(this.walkTarget(), level.getGameTime());
		if (this.patch != null) {
			this.patch = null;
			this.waitFor(Then.GO_SINK, givenUp ? "can't reach the patch" : "walk to the patch ran out of time");
		} else if (!this.isCarrying()) {
			this.dropPickup(level, "can't reach the barrel");
		} else if (givenUp) {
			this.stationBlocked(level);
		} else {
			this.waitFor(Then.GO_STATION, "walk to the barrel spot ran out of time");
		}
	}

	private void stationBlocked(ServerLevel level) {
		this.setLitCeiling(level, null, null);
		if (!this.returning) {
			this.returning = true;
			this.act(level, Then.GO_SINK);
		} else if (!this.setDownBeside(level)) {
			this.waitFor(Then.GO_STATION, "nowhere to set it down");
		}
	}

	private void waitedTooLong(ServerLevel level) {
		if (!this.isCarrying()) {
			this.clearJob(level);
			return;
		}
		this.setLitCeiling(level, null, null);
		boolean atOrigin = this.next == Then.GO_SINK || this.next == Then.SINK;
		if (!this.returning) {
			this.returning = true;
			this.act(level, atOrigin ? Then.GO_STATION : Then.GO_SINK);
		} else if (!this.setDownBeside(level)) {
			this.waitFor(this.next, "nowhere to set it down");
		}
	}

	private boolean setDownBeside(ServerLevel level) {
		double reach = WorldTweaksTuning.SCUTTLER_REACH * WorldTweaksTuning.SCUTTLER_REACH;
		BlockPos spot = null;
		if (this.jobDropoffSpot != null && ScuttlerStations.isEmptySpot(level, this.jobDropoffSpot)
				&& this.distanceToSqr(Vec3.atCenterOf(this.jobDropoffSpot)) <= reach) {
			spot = this.jobDropoffSpot;
		} else if (this.jobPickupSpot != null && ScuttlerStations.isEmptySpot(level, this.jobPickupSpot)
				&& this.distanceToSqr(Vec3.atCenterOf(this.jobPickupSpot)) <= reach) {
			spot = this.jobPickupSpot;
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
		this.clearJob(level);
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

	// --- Idle station scanning & lifting ---

	private void checkStations(ServerLevel level) {
		if (this.isCarrying()) {
			this.act(level, Then.GO_SINK);
			return;
		}
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		if (this.homePatch == null) {
			BlockPos near = ScuttlerStations.findNearestPatch(level, this.blockPosition(), WorldTweaksTuning.SCUTTLER_STATION_RADIUS, true,
					p -> !net.canClaim(level, p, this.getUUID()));
			if (near == null) {
				return;
			}
			this.assignHomePatch(level, near);
			if (this.homePatch == null) {
				return;
			}
		}
		if (!areaLoaded(level, this.homePatch, WorldTweaksTuning.SCUTTLER_STATION_RADIUS + 2)) {
			this.sinkHome(level);
			return;
		}
		if (!ScuttlerStations.isPatch(level, this.homePatch) || ScuttlerStations.patchAddress(level, this.homePatch).isEmpty()) {
			this.assignHomePatch(level, null);
			return;
		}
		this.assignHomePatch(level, this.homePatch);
		if (this.homePatch == null) {
			return;
		}

		double homeRange = WorldTweaksTuning.SCUTTLER_STATION_RADIUS + 2.0;
		if (this.distanceToSqr(patchMiddle(this.homePatch)) > homeRange * homeRange) {
			if (this.homeWalks.skipped(this.homePatch, level.getGameTime())) {
				this.sinkHome(level);
			}
			return;
		}
		this.homeWalks.succeed();

		for (ScuttlerStations.BarrelStation station : ScuttlerStations.barrelStations(level, this.homePatch)) {
			if (!ScuttlerStations.hasBarrel(level, station.spot()) || !ScuttlerStations.isReady(level, station.spot())) {
				continue;
			}
			ScuttlerNetwork.Destination dest = net.findDestination(level, this.homePatch, station.rune());
			if (dest == null) {
				continue;
			}
			this.jobRune = station.rune();
			this.jobPickupSpot = station.spot();
			this.jobPickupCeiling = station.ceiling();
			this.jobDestPatch = dest.patchCorner();
			this.jobDropoffSpot = dest.spot();
			this.jobDropoffCeiling = dest.ceiling();
			this.returning = false;
			this.homeward = false;
			this.setLitCeiling(level, this.jobPickupCeiling, this.jobPickupSpot);
			if (this.atBarrelSpot()) {
				this.next = Then.PICK_UP;
				this.go(State.SETTING_DOWN, "at ready barrel");
			} else {
				this.walkTo(null, Then.PICK_UP);
			}
			return;
		}
	}

	/** Empty and away from a home it can't walk to (or whose chunks aren't loaded): digs in through a clear patch by it and comes up at home. */
	private void sinkHome(ServerLevel level) {
		long now = level.getGameTime();
		BlockPos through = ScuttlerStations.findNearestPatch(level, this.blockPosition(), WorldTweaksTuning.SCUTTLER_STATION_RADIUS, false,
				p -> p.equals(this.homePatch) || this.patchWalks.skipped(p, now));
		if (through != null) {
			this.clearJob(level);
			this.walkTo(through, Then.SINK);
		}
	}

	private void tryPickUp(ServerLevel level) {
		BlockPos from = this.barrelFrom();
		if (this.homePatch == null || this.jobPickupSpot == null || this.jobDestPatch == null || this.jobRune < 0
				|| !ScuttlerStations.hasBarrel(level, this.jobPickupSpot) || !ScuttlerStations.isReady(level, this.jobPickupSpot)
				|| from == null || !ScuttlerStations.isPatch(level, from)) {
			this.dropPickup(level, "barrel no longer ready");
			return;
		}
		if (!this.atBarrelSpot()) {
			this.walkTo(null, Then.PICK_UP);
			return;
		}
		ScuttlerNetwork.Destination dest = ScuttlerNetwork.get(level).findDestination(level, from, this.jobRune);
		if (dest == null || this.homeward && !dest.patchCorner().equals(this.homePatch)) {
			this.dropPickup(level, "destination no longer available");
			return;
		}
		if (!this.homeward) {
			this.jobDestPatch = dest.patchCorner();
		}
		this.jobDropoffSpot = dest.spot();
		this.jobDropoffCeiling = dest.ceiling();
		this.takeBarrel(level, this.jobPickupSpot);
		this.setLitCeiling(level, null, null);
		this.act(level, Then.GO_SINK);
	}

	/** Gives up lifting: at home it rests; at the far patch it heads home empty. */
	private void dropPickup(ServerLevel level, String reason) {
		if (!this.homeward) {
			this.clearJob(level);
			this.go(State.IDLE, reason);
			return;
		}
		this.setLitCeiling(level, null, null);
		this.homeward = false;
		this.jobRune = ScuttlerRunes.BLANK;
		this.jobPickupSpot = null;
		this.jobPickupCeiling = null;
		this.jobDropoffSpot = null;
		this.jobDropoffCeiling = null;
		this.act(level, Then.GO_SINK);
	}

	/** Just delivered at the far patch: a ready barrel there whose rune has a spot at home rides back with it; true if it found one. */
	private boolean takeReturnLoad(ServerLevel level) {
		BlockPos far = this.jobDestPatch;
		if (far == null || this.homePatch == null || !ScuttlerStations.isPatch(level, far)) {
			return false;
		}
		ScuttlerNetwork net = ScuttlerNetwork.get(level);
		for (ScuttlerStations.BarrelStation station : ScuttlerStations.barrelStations(level, far)) {
			if (!ScuttlerStations.hasBarrel(level, station.spot()) || !ScuttlerStations.isReady(level, station.spot())) {
				continue;
			}
			ScuttlerNetwork.Destination dest = net.findDestination(level, far, station.rune());
			if (dest == null || !dest.patchCorner().equals(this.homePatch)) {
				continue;
			}
			this.homeward = true;
			this.returning = false;
			this.jobRune = station.rune();
			this.jobPickupSpot = station.spot();
			this.jobPickupCeiling = station.ceiling();
			this.jobDropoffSpot = dest.spot();
			this.jobDropoffCeiling = dest.ceiling();
			this.setLitCeiling(level, this.jobPickupCeiling, this.jobPickupSpot);
			if (this.atBarrelSpot()) {
				this.next = Then.PICK_UP;
				this.go(State.SETTING_DOWN, "at a ready barrel for the trip home");
			} else {
				this.walkTo(null, Then.PICK_UP);
			}
			return true;
		}
		return false;
	}

	/** Lifts the barrel at {@code pos} with everything in it. */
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

	/** Sets the barrel down on the matching empty drop-off spot; waits if occupied. */
	private void tryDeliver(ServerLevel level) {
		if (this.barrelTo() != null && this.jobRune >= 0
				&& (this.jobDropoffSpot == null || !ScuttlerStations.isEmptySpot(level, this.jobDropoffSpot))) {
			ScuttlerStations.BarrelStation fresh = this.findMatchingEmptyAt(level, this.barrelTo(), this.jobRune);
			if (fresh != null) {
				this.jobDropoffSpot = fresh.spot();
				this.jobDropoffCeiling = fresh.ceiling();
				this.setLitCeiling(level, this.jobDropoffCeiling, this.jobDropoffSpot);
			}
		}
		if (this.jobDropoffSpot == null || !ScuttlerStations.isEmptySpot(level, this.jobDropoffSpot)) {
			this.waitFor(Then.DELIVER, "drop-off blocked");
			return;
		}
		if (!this.atBarrelSpot()) {
			this.act(level, Then.GO_STATION);
			return;
		}
		if (!this.setDown(level, this.jobDropoffSpot, true)) {
			this.waitFor(Then.DELIVER, "the barrel can't be placed");
			return;
		}
		this.setLitCeiling(level, null, null);
		io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.awardNear(level, this.position(),
				WorldTweaksTuning.ADVANCEMENT_WITNESS_RADIUS, "scuttler_delivered");
		if (this.homeward) {
			this.clearJob(level);
			this.go(State.IDLE, "brought a barrel home");
		} else if (!this.takeReturnLoad(level)) {
			this.act(level, Then.GO_SINK);
		}
	}

	/** Back at the home patch with an undelivered barrel: puts it back at its original floor spot, or waits. */
	private void tryPutBack(ServerLevel level) {
		if (this.jobPickupSpot == null || !ScuttlerStations.isEmptySpot(level, this.jobPickupSpot)) {
			this.waitFor(Then.PUT_BACK, "can't put it back");
			return;
		}
		if (!this.atBarrelSpot()) {
			this.act(level, Then.GO_STATION);
			return;
		}
		if (!this.setDown(level, this.jobPickupSpot, false)) {
			this.waitFor(Then.PUT_BACK, "the barrel can't be placed");
			return;
		}
		this.returning = false;
		this.dropPickup(level, "put it back");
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

	// --- Sinking, transit & surfacing ---

	private void tickSinking(ServerLevel level, int ticks) {
		int pause = WorldTweaksTuning.SCUTTLER_PAUSE_TICKS;
		if (ticks < pause) {
			this.getNavigation().stop();
			return;
		}
		if (ticks == pause) {
			if (this.patch == null || !this.onPatch(this.patch) || !ScuttlerStations.isPatch(level, this.patch)) {
				this.setLitPatch(level, null);
				this.act(level, Then.GO_SINK);
				return;
			}
			if (!this.patchAtOtherEnd(level)) {
				this.setLitPatch(level, null);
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

	private void travel(ServerLevel level) {
		BlockPos to = this.targetPatch();
		BlockPos target = to != null && !areaLoaded(level, to, 2) ? to : this.arrivalPatch(level);
		if (target == null) {
			this.setLitPatch(level, null);
			this.next = Then.GO_SINK;
			this.go(State.SURFACING, "nowhere to come up");
			return;
		}
		this.setLitPatch(level, null);
		this.setLitCeiling(level, null, null);
		this.enteringTransit = true;
		boolean sent = ScuttlerTransit.send(level, this, target);
		if (!sent) {
			this.enteringTransit = false;
			this.next = Then.GO_SINK;
			this.go(State.SURFACING, "transit send failed");
		}
	}

	/** Called on the reloaded golem just before it is added back, on {@code corner} (null: stranded beside its dead patch). */
	public void surfacing(ServerLevel level, @Nullable BlockPos corner) {
		this.next = Then.GO_STATION;
		this.patch = null;
		this.go(State.SURFACING, corner != null ? "arrived" : "stranded: came up beside the patch");
		this.setLitPatch(level, corner);
		BlockPos look = this.isCarrying() && !this.returning ? this.jobDropoffSpot : this.jobPickupSpot;
		if (look != null) {
			this.lookAt(EntityAnchorArgument.Anchor.FEET, Vec3.atCenterOf(look));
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

	// --- Being hit & removal ---

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive() && source.is(DamageTypeTags.PANIC_CAUSES)) {
			this.startle(level, source.getEntity());
		}
		return hurt;
	}

	private void startle(ServerLevel level, @Nullable Entity by) {
		State state = this.mind.state();
		if (state == State.SURFACING || state == State.SINKING && this.mind.ticksIn() >= WorldTweaksTuning.SCUTTLER_PAUSE_TICKS) {
			return;
		}
		this.setLitPatch(level, null);
		if (state == State.IDLE || state == State.HELD) {
			this.next = Then.IDLE;
		} else if (state == State.SINKING) {
			this.next = Then.SINK;
		}
		this.startledBy = by;
		this.getNavigation().stop();
		this.go(State.STARTLED, "hit");
	}

	@Override
	public void remove(RemovalReason reason) {
		if (this.level() instanceof ServerLevel level) {
			this.setLitPatch(level, null);
			this.setLitCeiling(level, null, null);
			if (!this.enteringTransit && (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION)) {
				ScuttlerNetwork.get(level).unassignScuttler(level, this.homePatch, this.getUUID());
			}
		}
		super.remove(reason);
	}

	/** Through a portal: drops its home patch and job. */
	@Override
	public void restoreFrom(Entity old) {
		super.restoreFrom(old);
		if (!old.level().dimension().equals(this.level().dimension())) {
			this.homePatch = null;
			this.jobDestPatch = null;
			this.jobRune = ScuttlerRunes.BLANK;
			this.jobPickupSpot = null;
			this.jobPickupCeiling = null;
			this.jobDropoffSpot = null;
			this.jobDropoffCeiling = null;
			this.returning = false;
			this.homeward = false;
			this.patch = null;
			this.next = Then.IDLE;
		}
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

	/** When idle, stays near its home 2x2 sculk patch. */
	private class GoToHomePatchGoal extends Goal {
		private int repath;

		GoToHomePatchGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			ScuttlerGolem golem = ScuttlerGolem.this;
			double range = WorldTweaksTuning.SCUTTLER_STATION_RADIUS;
			return golem.homePatch != null && golem.mind.is(State.IDLE) && !golem.mind.settling()
					&& golem.level() instanceof ServerLevel level && areaLoaded(level, golem.homePatch, 2)
					&& golem.distanceToSqr(patchMiddle(golem.homePatch)) > range * range
					&& !golem.homeWalks.skipped(golem.homePatch, golem.level().getGameTime());
		}

		@Override
		public void start() {
			this.repath = 0;
		}

		@Override
		public void tick() {
			ScuttlerGolem golem = ScuttlerGolem.this;
			if (golem.homePatch == null || --this.repath > 0) {
				return;
			}
			this.repath = 20;
			Path path = golem.getNavigation().createPath(patchCells(golem.homePatch), 0);
			if ((path == null || !path.canReach()) && golem.homeWalks.fail(golem.homePatch, golem.level().getGameTime())) {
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
		output.storeNullable("home_patch", BlockPos.CODEC, this.homePatch);
		output.storeNullable("job_dest_patch", BlockPos.CODEC, this.jobDestPatch);
		output.putInt("job_rune", this.jobRune);
		output.storeNullable("job_pickup_spot", BlockPos.CODEC, this.jobPickupSpot);
		output.storeNullable("job_pickup_ceiling", BlockPos.CODEC, this.jobPickupCeiling);
		output.storeNullable("job_dropoff_spot", BlockPos.CODEC, this.jobDropoffSpot);
		output.storeNullable("job_dropoff_ceiling", BlockPos.CODEC, this.jobDropoffCeiling);
		if (!this.carried.isEmpty()) {
			output.store("carried", ItemStack.CODEC, this.carried);
		}
		output.putInt("phase", this.mind.state().ordinal());
		output.putInt("phase_ticks", this.mind.ticksIn());
		output.putLong("phase_age", this.level().getGameTime() - this.entityData.get(DATA_PHASE_START));
		output.putInt("next", this.next.ordinal());
		output.putBoolean("returning", this.returning);
		output.putBoolean("homeward", this.homeward);
		output.storeNullable("patch", BlockPos.CODEC, this.patch);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.homePatch = input.read("home_patch", BlockPos.CODEC).orElse(null);
		this.jobDestPatch = input.read("job_dest_patch", BlockPos.CODEC).orElse(null);
		this.jobRune = input.getIntOr("job_rune", ScuttlerRunes.BLANK);
		this.jobPickupSpot = input.read("job_pickup_spot", BlockPos.CODEC).orElse(null);
		this.jobPickupCeiling = input.read("job_pickup_ceiling", BlockPos.CODEC).orElse(null);
		this.jobDropoffSpot = input.read("job_dropoff_spot", BlockPos.CODEC).orElse(null);
		this.jobDropoffCeiling = input.read("job_dropoff_ceiling", BlockPos.CODEC).orElse(null);
		this.setCarried(input.read("carried", ItemStack.CODEC).orElse(ItemStack.EMPTY));
		int phase = input.getIntOr("phase", 0);
		int then = input.getIntOr("next", Then.IDLE.ordinal());
		this.next = then >= 0 && then < THENS.length ? THENS[then] : Then.IDLE;
		this.returning = input.getBooleanOr("returning", false);
		this.homeward = input.getBooleanOr("homeward", false);
		this.patch = input.read("patch", BlockPos.CODEC).orElse(null);
		State state = phase >= 0 && phase < STATES.length ? STATES[phase] : State.IDLE;
		if (state == State.SINKING || state == State.SURFACING) {
			this.resume(state, input.getIntOr("phase_ticks", 0), input.getLongOr("phase_age", 0L));
		} else {
			this.go(state, "loaded");
		}
	}

	private void resume(State state, int ticks, long age) {
		this.relightPatch = true;
		this.mind.resume(state, ticks, "loaded");
		this.entityData.set(DATA_PHASE, state.ordinal());
		this.entityData.set(DATA_PHASE_START, this.level().getGameTime() - age);
	}
}
