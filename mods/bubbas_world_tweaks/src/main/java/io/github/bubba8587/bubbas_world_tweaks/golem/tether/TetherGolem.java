// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.tether;

import java.util.ArrayList;
import java.util.SplittableRandom;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.shared.ai.Phases;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Tether Golem (cave diver): trails a tidy return line and cycles between remembered Lodestone stations when leashed. */
public class TetherGolem extends AbstractGolem {
	/** The mind's states (specs/world-tweaks/tether-golem.md "Mind"). */
	public enum State { PARKED, FOLLOWING, COUNTDOWN, REELING, FLINCH, LANDING, GIVING_UP, STARTLED }

	private static final EntityDataAccessor<Boolean> DATA_FOLLOWING = SynchedEntityData.defineId(TetherGolem.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_REELING = SynchedEntityData.defineId(TetherGolem.class, EntityDataSerializers.BOOLEAN);
	private static final float GLOW_STEP = 0.12F;

	/** Remembered Lodestone stations in order of addition; legs[i] connects stations[i] -> stations[i+1]. */
	private final List<BlockPos> stations = new ArrayList<>();
	private final List<TetherPath> legs = new ArrayList<>();
	private @Nullable TetherPath closingLeg;
	private int stationIndex;

	/** Live breadcrumb path from stations[stationIndex] while following, or active transit path while reeling. */
	private final TetherPath path = new TetherPath();
	private int transitTargetIndex = -1;
	/** The station a trip was heading for when its lead was cut: leashed again, it carries on there. */
	private int resumeIndex = -1;

	private final Phases<State> mind;
	private @Nullable UUID ownerUuid;
	private @Nullable Direction moveDirection;
	private int flightSteps;
	private boolean closing;
	private double targetDeltaX;
	private double targetDeltaY;
	private double targetDeltaZ;
	private int cargoWaitTicks;
	private int reelStuckTicks;
	private @Nullable Vec3 reelLastPos;
	private boolean reelSuppressed;
	private @Nullable Entity startledBy;
	private @Nullable Entity lookAt;

	private float glow;
	private float glowO;

	public TetherGolem(EntityType<? extends TetherGolem> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
		this.mind = Phases.of("tether golem", State.class)
				.random(new SplittableRandom(this.getRandom().nextLong()))
				.openEnded(State.PARKED, "the player's stay: waits where it was left")
				.openEnded(State.FOLLOWING, "the player's follow order, as a tamed pet's; with its player away it only hovers")
				.then(State.COUNTDOWN, WorldTweaksTuning.TETHER_REEL_PAUSE_TICKS, State.REELING)
				.limit(State.REELING, WorldTweaksTuning.TETHER_REEL_MAX_TICKS, State.PARKED)
				.then(State.FLINCH, WorldTweaksTuning.TETHER_FLINCH_TICKS, State.REELING)
				.then(State.LANDING, WorldTweaksTuning.TETHER_ARRIVE_HOLD_TICKS, State.PARKED)
				.then(State.GIVING_UP, WorldTweaksTuning.TETHER_GIVE_UP_TICKS, State.PARKED)
				.limit(State.STARTLED, WorldTweaksTuning.GOLEM_STARTLED_TICKS, State.PARKED)
				.beat(State.FOLLOWING, WorldTweaksTuning.TETHER_FOLLOW_BEAT_TICKS)
				.beat(State.COUNTDOWN, WorldTweaksTuning.TETHER_COUNTDOWN_BEAT_TICKS)
				.beat(State.FLINCH, WorldTweaksTuning.TETHER_FLINCH_TICKS)
				.beat(State.GIVING_UP, WorldTweaksTuning.TETHER_GIVE_UP_TICKS)
				.beat(State.STARTLED, WorldTweaksTuning.GOLEM_STARTLE_BEAT_TICKS)
				.onEnter(State.PARKED, r -> this.cancelReel())
				.onEnter(State.FOLLOWING, r -> this.cancelReel())
				.onEnter(State.GIVING_UP, r -> this.cancelReel())
				.onEnter(State.STARTLED, r -> this.cancelReel())
				.onEnter(State.COUNTDOWN, r -> this.setFollowing(false))
				.start(State.PARKED);
		if (!level.isClientSide()) {
			this.mind.track(this);
		}
	}

	public State state() {
		return this.mind.state();
	}

	/** On a trip: counting down, reeling, flinching or landing. */
	private boolean onTrip() {
		if (this.level().isClientSide()) {
			return this.isReeling();
		}
		State s = this.mind.state();
		return s == State.COUNTDOWN || this.carrying();
	}

	/** Carrying its cargo along: reeling, flinching or landing (a player on the lead hangs from it). */
	private boolean carrying() {
		State s = this.mind.state();
		return s == State.REELING || s == State.FLINCH || s == State.LANDING;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_FOLLOWING, false);
		builder.define(DATA_REELING, false);
	}

	public boolean isFollowing() {
		return this.entityData.get(DATA_FOLLOWING);
	}

	public void setFollowing(boolean following) {
		this.entityData.set(DATA_FOLLOWING, following);
		if (!following) {
			this.moveDirection = null;
			this.flightSteps = 0;
			this.closing = false;
		}
	}

	public boolean isReeling() {
		return this.entityData.get(DATA_REELING);
	}

	private void setReeling(boolean reeling) {
		this.entityData.set(DATA_REELING, reeling);
	}

	/** Ticks left of the countdown before a trip, or 0. */
	public int reelPauseTicks() {
		return this.mind.is(State.COUNTDOWN) ? Math.max(1, WorldTweaksTuning.TETHER_REEL_PAUSE_TICKS - this.mind.ticksIn()) : 0;
	}

	/** Current active Lodestone station, or null if none is bound. */
	public @Nullable BlockPos basePos() {
		return this.stations.isEmpty() ? null : this.stations.get(this.stationIndex);
	}

	/** All remembered Lodestone stations in order of addition. */
	public List<BlockPos> stations() {
		return Collections.unmodifiableList(this.stations);
	}

	public int stationIndex() {
		return this.stationIndex;
	}

	/** Resets memory to a single Lodestone station (used when freshly built). */
	public void setBasePos(@Nullable BlockPos pos) {
		this.stations.clear();
		this.legs.clear();
		this.closingLeg = null;
		this.stationIndex = 0;
		this.endTrip("rebuilt");
		if (pos != null) {
			BlockPos imm = pos.immutable();
			this.stations.add(imm);
			this.path.anchor(imm);
		} else {
			this.path.clear();
		}
	}

	/** Adds a Lodestone station and its leg, closes the loop at station 0, or re-records a neighbouring station's leg. True if memory changed. */
	public boolean addStation(BlockPos lodestone) {
		BlockPos imm = lodestone.immutable();
		if (this.level() != null && !isValidStation(this.level(), imm)) {
			return false;
		}
		if (this.stations.isEmpty()) {
			this.setBasePos(imm);
			return true;
		}
		int existing = this.stations.indexOf(imm);
		if (existing == 0 && this.stations.size() >= 3 && this.stationIndex == this.stations.size() - 1) {
			TetherPath leg = this.path.copy();
			leg.addNode(TetherPath.anchorPoint(imm));
			this.closingLeg = leg;
			this.stationIndex = 0;
			this.path.anchor(imm);
			this.endTrip("linked a Lodestone");
			return true;
		}
		if (existing >= 0 && existing != this.stationIndex && this.path.size() >= 2) {
			// Led again between two neighbouring stations: the path just laid replaces their remembered leg
			TetherPath walked = this.path.copy();
			walked.addNode(TetherPath.anchorPoint(imm));
			int last = this.stations.size() - 1;
			if (existing == this.stationIndex + 1) {
				this.legs.set(this.stationIndex, walked);
			} else if (existing == this.stationIndex - 1) {
				this.legs.set(existing, walked.reversed());
			} else if (this.closingLeg != null && existing == last && this.stationIndex == 0) {
				this.closingLeg = walked.reversed();
			} else {
				return false;
			}
			this.stationIndex = existing;
			this.path.anchor(imm);
			this.endTrip("linked a Lodestone");
			return true;
		}
		if (existing >= 0 || this.stations.size() >= WorldTweaksTuning.TETHER_MAX_STATIONS) {
			return false;
		}
		if (this.atMiddleStation()) {
			return false;
		}
		TetherPath leg = this.path.copy();
		if (leg.isEmpty()) {
			leg.anchor(this.stations.get(this.stationIndex));
		}
		leg.addNode(TetherPath.anchorPoint(imm));
		this.closingLeg = null;
		if (this.stationIndex == this.stations.size() - 1) {
			this.legs.add(leg);
			this.stations.add(imm);
			this.stationIndex = this.stations.size() - 1;
		} else {
			this.legs.addFirst(leg.reversed());
			this.stations.addFirst(imm);
			this.stationIndex = 0;
		}
		this.path.anchor(imm);
		this.endTrip("linked a Lodestone");
		return true;
	}

	/** Parked at a Lodestone that is neither the first nor the last of its cycle: no new one can be added here. */
	private boolean atMiddleStation() {
		return this.stationIndex != 0 && this.stationIndex != this.stations.size() - 1;
	}

	public TetherPath tetherPath() {
		return this.path;
	}

	public List<TetherPath> legs() {
		return Collections.unmodifiableList(this.legs);
	}

	public float glow(float partialTicks) {
		return Mth.lerp(partialTicks, this.glowO, this.glow);
	}

	@Override
	public boolean isNoGravity() {
		return true;
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float damageMultiplier, DamageSource source) {
		return false;
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState state, BlockPos pos) {
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	@Override
	public double leashSnapDistance() {
		return this.onTrip() ? 18.0 : super.leashSnapDistance();
	}

	@Override
	public boolean checkElasticInteractions(Entity holder, Leashable.LeashData data) {
		if (this.onTrip()) {
			return false;
		}
		return super.checkElasticInteractions(holder, data);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.AMETHYST_BLOCK_RESONATE;
	}

	@Override
	public int getAmbientSoundInterval() {
		return WorldTweaksTuning.TETHER_AMBIENT_SOUND_TICKS;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6F;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return SoundEvents.IRON_GOLEM_DEATH;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (this.level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		ServerLevel server = (ServerLevel) this.level();
		if (player.isShiftKeyDown()) {
			BlockPos nearby = findNearestLodestone(server, this.blockPosition(), WorldTweaksTuning.TETHER_REBIND_RADIUS);
			if (nearby != null && this.addStation(nearby)) {
				float pitch = 1.0F + Math.min(0.5F, (this.stations.size() - 1) * 0.15F);
				this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 1.0F, pitch);
				this.playSound(SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 0.6F, 1.2F);
				if (this.stations.size() >= 2 && player instanceof ServerPlayer linker) {
					io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(linker, "tether_linked");
				}
				server.sendParticles(ParticleTypes.END_ROD, nearby.getX() + 0.5, nearby.getY() + 1.2, nearby.getZ() + 0.5, 12, 0.25, 0.25, 0.25, 0.03);
			} else if (nearby != null && !this.stations.contains(nearby) && this.atMiddleStation()) {
				player.sendOverlayMessage(Component.translatable("message.bubbas_world_tweaks.tether.middle_station"));
				this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 0.9F, 0.7F);
			} else if (!this.path.isEmpty()) {
				this.path.emitParticles(server, this.centerPos(), server.getGameTime(), true, isDestinationClear(server));
				this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.15F);
				this.playSound(SoundEvents.BEACON_POWER_SELECT, 0.7F, 1.4F);
			}
			return InteractionResult.SUCCESS;
		}
		if (this.onTrip()) {
			this.reelSuppressed = true;
			this.mind.go(State.PARKED, "trip called off by its player");
			this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 0.9F, 0.7F);
			return InteractionResult.SUCCESS;
		}
		boolean next = !this.isFollowing();
		this.setFollowing(next);
		this.ownerUuid = next ? player.getUUID() : this.ownerUuid;
		if (next && this.stations.isEmpty()) {
			BlockPos nearby = findNearestLodestone(server, this.blockPosition(), WorldTweaksTuning.TETHER_REBIND_RADIUS);
			if (nearby != null) {
				this.setBasePos(nearby);
			}
		}
		this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 0.9F, next ? 1.25F : 0.75F);
		Vec3 center = this.centerPos();
		server.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 8, 0.22, 0.22, 0.22, 0.02);
		return InteractionResult.SUCCESS;
	}

	public int reelStuckTicks() {
		return this.reelStuckTicks;
	}

	/** The lead came off mid-trip (cut, or its cargo not loaded yet): it parks, remembering where the trip was going. */
	private void leadCut() {
		int heading = this.transitTargetIndex;
		this.mind.go(State.PARKED, "lead cut");
		this.resumeIndex = heading >= 0 && heading < this.stations.size() ? heading : -1;
	}

	private void cancelReel() {
		this.resumeIndex = -1;
		if (this.transitTargetIndex >= 0 && this.transitTargetIndex != this.stationIndex && !this.stations.isEmpty()) {
			restoreReturnPath(this.stationIndex, this.transitTargetIndex);
		}
		this.cargoWaitTicks = 0;
		this.reelStuckTicks = 0;
		this.reelLastPos = null;
		this.transitTargetIndex = -1;
		this.setReeling(false);
	}

	/** Ends a trip now (the mind parks), or tidies the line if it isn't on one. */
	private void endTrip(String reason) {
		if (!this.level().isClientSide() && this.onTrip()) {
			this.mind.go(State.PARKED, reason);
		} else {
			this.cancelReel();
		}
	}

	/** Gives the trip up: holds still with the low lock sound, then parks; {@code holdOff} keeps it from leaving again until the lead comes off. */
	private void giveUp(String reason, boolean holdOff) {
		this.reelSuppressed |= holdOff;
		this.setDeltaMovement(Vec3.ZERO);
		if (this.mind.go(State.GIVING_UP, reason)) {
			this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 0.8F, 0.55F);
		}
	}

	/** Rebuilds {@link #path} for the rest of an interrupted trip: from {@code stations[to]} back along the leg to where it is now. */
	private void restorePathToward(int from, int to) {
		List<Vec3> nodes = forwardLeg(from, to).reversed().nodes();
		Vec3 here = this.centerPos();
		int best = 0;
		double bestDist = Double.MAX_VALUE;
		for (int i = 0; i < nodes.size(); i++) {
			double d = nodes.get(i).distanceToSqr(here);
			if (d < bestDist) {
				bestDist = d;
				best = i;
			}
		}
		this.path.clear();
		for (int i = 0; i <= best; i++) {
			this.path.addNode(nodes.get(i));
		}
		this.path.addNode(here);
	}

	/** Rebuilds {@link #path} anchored at {@code stations[from]} up to our current position after an aborted transit. */
	private void restoreReturnPath(int from, int to) {
		BlockPos home = this.stations.get(from);
		if (atCurrentStation()) {
			this.path.anchor(home);
			return;
		}
		TetherPath forward = forwardLeg(from, to);
		List<Vec3> nodes = forward.nodes();
		Vec3 here = this.centerPos();
		int best = 0;
		double bestDist = Double.MAX_VALUE;
		for (int i = 0; i < nodes.size(); i++) {
			double d = nodes.get(i).distanceToSqr(here);
			if (d < bestDist) {
				bestDist = d;
				best = i;
			}
		}
		this.path.clear();
		for (int i = 0; i <= best; i++) {
			this.path.addNode(nodes.get(i));
		}
		this.path.addNode(here);
	}

	/** Movement is driven from {@link #tick()} alone. */
	@Override
	public void travel(Vec3 input) {
	}

	@Override
	public void tick() {
		super.tick();
		TetherLead.note(this);
		if (this.level().isClientSide()) {
			this.glowO = this.glow;
			float target = (this.isFollowing() || this.isReeling()) ? 1.0F : 0.45F;
			if (this.glow < target) {
				this.glow = Math.min(target, this.glow + GLOW_STEP);
			} else if (this.glow > target) {
				this.glow = Math.max(target, this.glow - GLOW_STEP);
			}
			return;
		}
		ServerLevel server = (ServerLevel) this.level();
		pruneBrokenStations(server);

		List<Entity> cargo = collectLeashedCargo(server);
		if (cargo.isEmpty()) {
			this.reelSuppressed = false;
		}
		this.tickMind(server, cargo);
		this.setReeling(this.carrying());

		Vec3 vel = this.getDeltaMovement();
		if (vel.lengthSqr() > 1e-5) {
			this.move(MoverType.SELF, vel);
			if (this.horizontalCollision || this.verticalCollision) {
				this.flightSteps = 0;
			}
		}
		this.turn(vel);
		if (!this.stations.isEmpty()) {
			if (this.path.isEmpty()) {
				this.path.anchor(this.stations.get(this.stationIndex));
			}
			if (this.isFollowing() && !this.onTrip()) {
				this.path.record(server, this.centerPos());
			}
			if (server.getGameTime() % WorldTweaksTuning.TETHER_PARTICLE_INTERVAL == 0) {
				this.path.emitParticles(server, this.centerPos(), server.getGameTime(), false, isDestinationClear(server));
				if (!this.onTrip() && !this.isFollowing() && !this.legs.isEmpty()) {
					int nextIdx = (this.stationIndex + 1) % this.stations.size();
					boolean legValid = isStationClearOrUnloaded(server, this.stations.get(nextIdx));
					TetherPath shown = this.stationIndex == this.stations.size() - 1 && this.closingLeg != null
							? this.closingLeg
							: this.legs.get(Math.min(this.stationIndex, this.legs.size() - 1));
					shown.emitParticles(server, this.centerPos(), server.getGameTime(), false, legValid);
				}
			}
		}
	}

	private void tickMind(ServerLevel server, List<Entity> cargo) {
		State before = this.mind.state();
		this.mind.tick();
		if (before == State.LANDING && this.mind.is(State.PARKED)) {
			this.arrived(server, cargo);
		} else if (before == State.COUNTDOWN && this.mind.is(State.REELING)) {
			this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 1.0F, 1.5F);
			this.playSound(SoundEvents.BEACON_ACTIVATE, 0.7F, 1.3F);
		}
		this.lookAt = null;
		switch (this.mind.state()) {
			case PARKED -> {
				if (!this.tryDepart(server, cargo) && this.isFollowing()) {
					this.mind.go(State.FOLLOWING, "following its player");
				}
				this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
			}
			case FOLLOWING -> {
				if (!this.isFollowing()) {
					this.mind.go(State.PARKED, "told to stay");
					this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
				} else if (!this.tryDepart(server, cargo)) {
					this.tickFollow(server);
				}
			}
			case COUNTDOWN -> this.tickCountdown(server, cargo);
			case REELING -> this.tickReel(server, cargo);
			case FLINCH -> {
				if (cargo.isEmpty()) {
					this.leadCut();
					return;
				}
				this.setDeltaMovement(Vec3.ZERO);
				this.lookAt = this.startledBy;
				Vec3 here = this.centerPos();
				for (Entity e : cargo) {
					if (e instanceof Player) {
						this.towPlayer(e, here);
					}
				}
			}
			case LANDING -> this.tickLanding(server, cargo);
			case GIVING_UP -> this.setDeltaMovement(this.getDeltaMovement().scale(0.5));
			case STARTLED -> this.tickStartled();
		}
	}

	/** Leashed cargo and somewhere clear to take it: starts the countdown (true), back to its Lodestone or on to the next. */
	private boolean tryDepart(ServerLevel server, List<Entity> cargo) {
		if (cargo.isEmpty() || this.reelSuppressed || this.stations.isEmpty()) {
			return false;
		}
		int resume = this.resumeIndex;
		this.resumeIndex = -1;
		if (!atCurrentStation() && resume >= 0 && resume < this.stations.size() && resume != this.stationIndex) {
			// Its last trip was cut short: on to where it was going, not back
			if (!isStationClearOrUnloaded(server, this.stations.get(resume))) {
				this.resumeIndex = resume;
				return false;
			}
			restorePathToward(this.stationIndex, resume);
			this.transitTargetIndex = resume;
		} else if (!atCurrentStation()) {
			if (!isStationClearOrUnloaded(server, this.stations.get(this.stationIndex))) {
				return false;
			}
			this.transitTargetIndex = this.stationIndex;
		} else if (this.stations.size() >= 2) {
			int nextIndex = (this.stationIndex + 1) % this.stations.size();
			if (!isStationClearOrUnloaded(server, this.stations.get(nextIndex))) {
				return false;
			}
			loadTransitPath(this.stationIndex, nextIndex);
			this.transitTargetIndex = nextIndex;
		} else {
			return false;
		}
		this.lookAt = cargo.getFirst();
		this.mind.go(State.COUNTDOWN, "leashed");
		this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 0.9F, 1.35F);
		return true;
	}

	/** The wait before a trip: rising chimes, the lead still on, the destination still clear. */
	private void tickCountdown(ServerLevel server, List<Entity> cargo) {
		if (cargo.isEmpty() || this.stations.isEmpty()) {
			this.leadCut();
			return;
		}
		if (!isDestinationClear(server)) {
			this.giveUp("destination covered", false);
			return;
		}
		if (this.mind.settling()) {
			this.lookAt = cargo.getFirst();
		}
		this.setDeltaMovement(this.getDeltaMovement().scale(0.75));
		int left = this.reelPauseTicks();
		if (left % 15 == 0) {
			Vec3 c = this.centerPos();
			server.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 5, 0.25, 0.25, 0.25, 0.02);
			this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 1.0F + 0.1F * (3 - left / 20));
		}
	}

	/** Startled: stops and turns to the attacker through its beat, then backs away from them and hovers. */
	private void tickStartled() {
		Entity by = this.startledBy != null && this.startledBy.isAlive() && this.startledBy.level() == this.level() ? this.startledBy : null;
		if (this.mind.settling() || by == null) {
			this.lookAt = by;
			this.setDeltaMovement(this.getDeltaMovement().scale(0.5));
			return;
		}
		if (this.mind.ticksIn() > WorldTweaksTuning.GOLEM_STARTLE_BEAT_TICKS + WorldTweaksTuning.TETHER_STARTLE_DRIFT_TICKS) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
			return;
		}
		Vec3 away = this.centerPos().subtract(by.getEyePosition()).multiply(1.0, 0.0, 1.0);
		away = away.lengthSqr() < 1e-4 ? Vec3.ZERO : away.normalize();
		Vec3 desired = away.add(0.0, 0.25, 0.0).scale(WorldTweaksTuning.TETHER_STARTLE_SPEED);
		Vec3 cur = this.getDeltaMovement();
		this.setDeltaMovement(cur.add(desired.subtract(cur).scale(0.3)));
		this.lookAt = by;
	}

	/** Turns toward what it is reacting to, else toward where it glides, at most {@code TETHER_TURN_DEGREES} a tick. */
	private void turn(Vec3 vel) {
		float target;
		if (this.lookAt != null) {
			double dx = this.lookAt.getX() - this.getX();
			double dz = this.lookAt.getZ() - this.getZ();
			if (dx * dx + dz * dz < 1e-4) {
				return;
			}
			target = (float) (Math.atan2(-dx, dz) * Mth.RAD_TO_DEG);
		} else if (vel.horizontalDistanceSqr() > 1e-5) {
			target = (float) (Math.atan2(-vel.x, vel.z) * Mth.RAD_TO_DEG);
		} else {
			return;
		}
		float yaw = Mth.approachDegrees(this.getYRot(), target, WorldTweaksTuning.TETHER_TURN_DEGREES);
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive() && source.is(DamageTypeTags.PANIC_CAUSES)) {
			this.startledBy = source.getEntity();
			if (this.carrying()) {
				this.mind.go(State.FLINCH, "hit while carrying");
			} else {
				if (this.mind.is(State.COUNTDOWN)) {
					this.reelSuppressed = true;
				}
				this.mind.go(State.STARTLED, "hit");
			}
		}
		return hurt;
	}

	/** Removes any loaded station whose Lodestone was broken, keeping surviving legs intact. */
	private void pruneBrokenStations(ServerLevel server) {
		for (int i = this.stations.size() - 1; i >= 0; i--) {
			BlockPos pos = this.stations.get(i);
			if (server.isLoaded(pos) && !server.getBlockState(pos).is(Blocks.LODESTONE)) {
				this.stations.remove(i);
				this.closingLeg = null;
				if (this.stations.size() < 2) {
					this.legs.clear();
				} else if (i == 0) {
					if (!this.legs.isEmpty()) {
						this.legs.removeFirst();
					}
				} else if (i == this.stations.size()) {
					if (this.legs.size() >= this.stations.size()) {
						this.legs.removeLast();
					}
				} else {
					if (i < this.legs.size()) {
						this.legs.remove(i);
					}
					if (i - 1 < this.legs.size()) {
						TetherPath bridge = new TetherPath();
						bridge.anchor(this.stations.get(i - 1));
						bridge.addNode(TetherPath.anchorPoint(this.stations.get(i)));
						this.legs.set(i - 1, bridge);
					}
				}
				if (this.stations.isEmpty()) {
					this.stationIndex = 0;
				} else if (this.stationIndex > i) {
					this.stationIndex--;
				} else {
					this.stationIndex = Math.min(this.stationIndex, this.stations.size() - 1);
				}
				this.transitTargetIndex = -1;
				this.endTrip("a Lodestone was broken");
				if (!this.stations.isEmpty()) {
					this.path.anchor(this.stations.get(this.stationIndex));
				} else {
					this.path.clear();
				}
				break;
			}
		}
	}

	/** Forward route with {@code from} at index 0 and {@code to} at the end. */
	private TetherPath forwardLeg(int from, int to) {
		TetherPath route = new TetherPath();
		int n = this.stations.size();
		if (to == from + 1 && from < this.legs.size()) {
			route = this.legs.get(from).copy();
		} else if (from == n - 1 && to == 0) {
			if (this.closingLeg != null) {
				route = this.closingLeg.copy();
			} else if (!this.legs.isEmpty()) {
				TetherPath combined = new TetherPath();
				for (TetherPath leg : this.legs) {
					combined.append(leg);
				}
				route = combined.reversed();
			}
		}
		if (route.isEmpty()) {
			route.anchor(this.stations.get(from));
			route.addNode(TetherPath.anchorPoint(this.stations.get(to)));
		}
		return route;
	}

	/** Builds {@link #path} with destination {@code to} at index 0 and {@code from} at the end for {@link #tickReel}. */
	private void loadTransitPath(int from, int to) {
		TetherPath route = forwardLeg(from, to).reversed();
		this.path.clear();
		this.path.append(route);
	}

	private boolean atCurrentStation() {
		if (this.stations.isEmpty()) {
			return false;
		}
		double radius = WorldTweaksTuning.TETHER_STATION_RADIUS;
		return this.centerPos().distanceToSqr(TetherPath.anchorPoint(this.stations.get(this.stationIndex))) <= radius * radius;
	}

	/** Collects the golem's own leash holder (unless a fence knot) and any entities leashed to the golem. */
	private List<Entity> collectLeashedCargo(ServerLevel server) {
		List<Entity> cargo = new ArrayList<>();
		if (this.isLeashed()) {
			Entity holder = this.getLeashHolder();
			if (holder != null && !(holder instanceof LeashFenceKnotEntity) && holder.isAlive()) {
				cargo.add(holder);
			}
		}
		for (Entity other : server.getEntities(this, this.getBoundingBox().inflate(WorldTweaksTuning.TETHER_CARGO_SEARCH_RADIUS), e -> e instanceof Leashable l && l.getLeashHolder() == this)) {
			if (other.isAlive()) {
				cargo.add(other);
			}
		}
		return cargo;
	}

	/** Follows {@link #path} in reverse toward index 0 (destination Lodestone) while towing leashed cargo. */
	private void tickReel(ServerLevel server, List<Entity> cargo) {
		if (this.stations.isEmpty() || cargo.isEmpty()) {
			this.leadCut();
			return;
		}
		if (!isDestinationClear(server)) {
			this.giveUp("destination covered", false);
			return;
		}
		if (this.tickCount % WorldTweaksTuning.TETHER_WINCH_SOUND_TICKS == 0) {
			this.playSound(SoundEvents.CHAIN.stepSound().orElseThrow().value(), 0.5F, 0.8F + this.random.nextFloat() * 0.2F);
		}
		if (this.path.isEmpty()) {
			int dest = this.transitTargetIndex >= 0 && this.transitTargetIndex < this.stations.size() ? this.transitTargetIndex : this.stationIndex;
			this.path.anchor(this.stations.get(dest));
		}
		Vec3 target = this.path.lastNode();
		Vec3 here = this.centerPos();
		while (this.path.size() > 1 && here.distanceToSqr(target) <= 1.25 * 1.25) {
			this.path.popLast();
			target = this.path.lastNode();
		}
		if (this.path.size() <= 1 && here.distanceToSqr(target) <= 0.18 * 0.18) {
			if (this.transitTargetIndex >= 0 && this.transitTargetIndex < this.stations.size()) {
				this.stationIndex = this.transitTargetIndex;
			}
			BlockPos dest = this.stations.get(this.stationIndex);
			this.setPos(dest.getX() + 0.5, dest.getY() + 1.15, dest.getZ() + 0.5);
			this.path.anchor(dest);
			this.setDeltaMovement(Vec3.ZERO);
			this.mind.go(State.LANDING, "arrived");
			return;
		}

		// Vanilla Leashable drags leashed mobs/boats itself; only pull a Player holding our lead.
		boolean waitingForCargo = false;
		for (Entity e : cargo) {
			double dist = e instanceof Player ? this.towPlayer(e, here) : here.distanceTo(e.position().add(0.0, e.getBbHeight() * 0.5, 0.0));
			if (dist > WorldTweaksTuning.TETHER_CARGO_WAIT_DISTANCE) {
				waitingForCargo = true;
			}
		}
		if (waitingForCargo) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.7));
			if (++this.cargoWaitTicks > WorldTweaksTuning.TETHER_CARGO_WAIT_TICKS) {
				this.giveUp("its cargo fell behind", true);
			}
			return;
		}
		this.cargoWaitTicks = 0;
		double moved = this.reelLastPos == null ? 1.0 : this.position().distanceToSqr(this.reelLastPos);
		this.reelLastPos = this.position();
		this.reelStuckTicks = moved < 0.02 * 0.02 ? this.reelStuckTicks + 1 : 0;
		if (this.reelStuckTicks > WorldTweaksTuning.TETHER_STUCK_TICKS) {
			this.giveUp("wedged", true);
			return;
		}

		Vec3 step = target.subtract(here);
		double dist = step.length();
		if (dist > 1e-3) {
			Vec3 desired = step.scale(Math.min(WorldTweaksTuning.TETHER_REEL_SPEED, dist) / dist);
			Vec3 cur = this.getDeltaMovement();
			double blend = this.path.size() <= 1 && dist < 1.2 ? 0.65 : 0.35;
			this.setDeltaMovement(cur.add(desired.subtract(cur).scale(blend)));
		}
		if (this.tickCount % 3 == 0) {
			server.sendParticles(ParticleTypes.END_ROD, here.x, here.y, here.z, 1, 0.05, 0.05, 0.05, 0.0);
		}
	}

	/** Arrived: holds still over its Lodestone with its riders still hanging on the lead, until they have landed (or LANDING's limit). */
	private void tickLanding(ServerLevel server, List<Entity> cargo) {
		if (cargo.isEmpty()) {
			this.leadCut();
			return;
		}
		this.setDeltaMovement(Vec3.ZERO);
		Vec3 here = this.centerPos();
		boolean landed = true;
		for (Entity e : cargo) {
			if (!(e instanceof Player) || e.onGround()) {
				continue;
			}
			landed = false;
			this.towPlayer(e, here);
		}
		if (landed && this.mind.go(State.PARKED, "cargo landed")) {
			this.arrived(server, cargo);
		}
	}

	/** The trip is over: its riders get the advancement, it chimes, and waits for the lead to come off before another. */
	private void arrived(ServerLevel server, List<Entity> cargo) {
		for (Entity e : cargo) {
			if (e instanceof ServerPlayer rider) {
				io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(rider, "tether_carried");
			}
		}
		Vec3 here = this.centerPos();
		this.playSound(SoundEvents.BEACON_DEACTIVATE, 0.7F, 1.3F);
		this.reelSuppressed = true;
		this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 1.0F, 1.0F);
		server.sendParticles(ParticleTypes.END_ROD, here.x, here.y, here.z, 12, 0.3, 0.3, 0.3, 0.03);
	}

	/** A player on its lead swings under it by {@link TetherLead}; here the server only spares them the fall and reports how far away they are. */
	private double towPlayer(Entity player, Vec3 here) {
		player.resetFallDistance();
		return here.distanceTo(player.position().add(0.0, player.getBbHeight() * 0.5, 0.0));
	}

	/** Shulker-bullet-style cardinal gliding toward a hover spot beside/above the player, once the player has moved off. */
	private void tickFollow(ServerLevel server) {
		Player owner = this.ownerUuid == null ? null : server.getPlayerByUUID(this.ownerUuid);
		if (owner == null || !owner.isAlive() || owner.isSpectator() || owner.level() != this.level()) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
			return;
		}
		if (this.mind.settling()) {
			this.lookAt = owner;
			this.setDeltaMovement(this.getDeltaMovement().scale(0.75));
			return;
		}
		double maxRangeSqr = WorldTweaksTuning.TETHER_MAX_FOLLOW_RANGE * WorldTweaksTuning.TETHER_MAX_FOLLOW_RANGE;
		if (this.distanceToSqr(owner) > maxRangeSqr) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
			return;
		}
		Vec3 goal = followGoal(owner);
		double dist = this.centerPos().distanceTo(goal);
		if (dist > WorldTweaksTuning.TETHER_FOLLOW_SLACK) {
			this.closing = true;
		} else if (dist < 0.8) {
			this.closing = false;
		}
		if (!this.closing) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.75));
			this.flightSteps = 0;
			return;
		}
		if (this.flightSteps <= 0 || this.moveDirection == null) {
			selectNextMoveDirection(server, goal);
		} else {
			this.flightSteps--;
		}
		double speed = dist > WorldTweaksTuning.TETHER_CATCHUP_DISTANCE ? WorldTweaksTuning.TETHER_CATCHUP_SPEED : WorldTweaksTuning.TETHER_GLIDE_SPEED;
		Vec3 cur = this.getDeltaMovement();
		Vec3 desired = new Vec3(this.targetDeltaX, this.targetDeltaY, this.targetDeltaZ).scale(speed);
		this.setDeltaMovement(cur.add(desired.subtract(cur).scale(0.25)));
		if (this.tickCount % 3 == 0 && this.getDeltaMovement().lengthSqr() > 0.004) {
			Vec3 c = this.centerPos();
			server.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 1, 0.05, 0.05, 0.05, 0.0);
		}
	}

	/** Hover spot on the golem's own side of the player, whichever way the player faces. */
	private Vec3 followGoal(Player owner) {
		Vec3 flat = new Vec3(this.getX() - owner.getX(), 0.0, this.getZ() - owner.getZ());
		Vec3 side = flat.lengthSqr() > 1e-4 ? flat.normalize().scale(WorldTweaksTuning.TETHER_FOLLOW_DISTANCE) : Vec3.ZERO;
		return new Vec3(owner.getX() + side.x, owner.getEyeY() + 0.45, owner.getZ() + side.z);
	}

	/** Picks an open cardinal direction closing distance to {@code goal}, mirroring ShulkerBullet. */
	private void selectNextMoveDirection(ServerLevel server, Vec3 goal) {
		BlockPos here = this.blockPosition();
		double dx = goal.x - this.getX();
		double dy = goal.y - (this.getY() + this.getBbHeight() * 0.5);
		double dz = goal.z - this.getZ();
		List<Direction> preferred = new ArrayList<>(3);
		if (Math.abs(dx) > 0.5) {
			preferred.add(dx > 0 ? Direction.EAST : Direction.WEST);
		}
		if (Math.abs(dy) > 0.5) {
			preferred.add(dy > 0 ? Direction.UP : Direction.DOWN);
		}
		if (Math.abs(dz) > 0.5) {
			preferred.add(dz > 0 ? Direction.SOUTH : Direction.NORTH);
		}
		Direction chosen = null;
		double bestScore = -1.0;
		for (Direction dir : preferred) {
			if (!isOpen(server, here.relative(dir))) {
				continue;
			}
			double score = switch (dir.getAxis()) {
				case X -> Math.abs(dx);
				case Y -> Math.abs(dy);
				case Z -> Math.abs(dz);
			};
			if (dir == this.moveDirection) {
				score *= 0.85;
			}
			if (score > bestScore) {
				bestScore = score;
				chosen = dir;
			}
		}
		if (chosen == null) {
			List<Direction> open = new ArrayList<>(6);
			for (Direction dir : Direction.values()) {
				if (isOpen(server, here.relative(dir))) {
					open.add(dir);
				}
			}
			if (!open.isEmpty()) {
				chosen = open.get(this.random.nextInt(open.size()));
			}
		}
		if (chosen != null && chosen != this.moveDirection) {
			this.playSound(SoundEvents.COMPARATOR_CLICK, 0.25F, 1.5F);
		}
		this.moveDirection = chosen;
		if (chosen != null) {
			this.targetDeltaX = chosen.getStepX();
			this.targetDeltaY = chosen.getStepY();
			this.targetDeltaZ = chosen.getStepZ();
			this.flightSteps = 6 + this.random.nextInt(5);
		} else {
			this.targetDeltaX = 0.0;
			this.targetDeltaY = 0.0;
			this.targetDeltaZ = 0.0;
			this.flightSteps = 4;
		}
	}

	/** Room to glide into: nothing solid, and not lava (it never leads its player through lava). */
	private static boolean isOpen(ServerLevel server, BlockPos pos) {
		BlockState state = server.getBlockState(pos);
		return state.getCollisionShape(server, pos).isEmpty() && !state.getFluidState().is(FluidTags.LAVA);
	}

	public Vec3 centerPos() {
		return new Vec3(this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ());
	}

	public static boolean isStationClear(Level level, BlockPos lodestone) {
		BlockPos above = lodestone.above();
		return level.getBlockState(above).getCollisionShape(level, above).isEmpty();
	}

	public static boolean isValidStation(Level level, BlockPos lodestone) {
		return level.getBlockState(lodestone).is(Blocks.LODESTONE) && isStationClear(level, lodestone);
	}

	private static boolean isStationClearOrUnloaded(ServerLevel server, BlockPos lodestone) {
		return !server.isLoaded(lodestone) || isStationClear(server, lodestone);
	}

	/** Whether the active destination Lodestone (transit target or current base) has a clear top block. */
	public boolean isDestinationClear(ServerLevel server) {
		if (this.stations.isEmpty()) {
			return false;
		}
		int idx = this.transitTargetIndex >= 0 && this.transitTargetIndex < this.stations.size() ? this.transitTargetIndex : this.stationIndex;
		return isStationClearOrUnloaded(server, this.stations.get(idx));
	}

	public static @Nullable BlockPos findNearestLodestone(Level level, BlockPos around, int radius) {
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(around, radius, radius, radius)) {
			if (isValidStation(level, pos)) {
				return pos.immutable();
			}
		}
		return null;
	}

	private int[] encodeLegs() {
		int total = 1;
		for (TetherPath leg : this.legs) {
			total += 1 + leg.size() * 3;
		}
		int[] out = new int[total];
		out[0] = this.legs.size();
		int idx = 1;
		for (TetherPath leg : this.legs) {
			int[] enc = leg.encode();
			out[idx++] = enc.length;
			System.arraycopy(enc, 0, out, idx, enc.length);
			idx += enc.length;
		}
		return out;
	}

	private void decodeLegs(int[] data) {
		this.legs.clear();
		if (data.length < 1) {
			return;
		}
		int count = Math.min(data[0], WorldTweaksTuning.TETHER_MAX_STATIONS);
		int idx = 1;
		for (int i = 0; i < count && idx < data.length; i++) {
			int len = data[idx++];
			if (len < 0 || idx + len > data.length) {
				break;
			}
			int[] slice = new int[len];
			System.arraycopy(data, idx, slice, 0, len);
			idx += len;
			TetherPath leg = new TetherPath();
			leg.decode(slice);
			this.legs.add(leg);
		}
	}

	/** New copy after a dimension change: its Lodestones and lines are in the dimension it left, so it starts afresh. */
	@Override
	public void restoreFrom(Entity oldEntity) {
		super.restoreFrom(oldEntity);
		this.stations.clear();
		this.legs.clear();
		this.closingLeg = null;
		this.path.clear();
		this.stationIndex = 0;
		this.transitTargetIndex = -1;
		this.resumeIndex = -1;
		if (!this.level().isClientSide() && this.onTrip()) {
			this.mind.go(State.PARKED, "changed dimension");
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (!this.stations.isEmpty()) {
			output.store("stations", BlockPos.CODEC.listOf(), this.stations);
		}
		output.putInt("station_index", this.stationIndex);
		if (!this.legs.isEmpty()) {
			output.putIntArray("legs", encodeLegs());
		}
		if (this.closingLeg != null && !this.closingLeg.isEmpty()) {
			output.putIntArray("closing_leg", this.closingLeg.encode());
		}
		output.storeNullable("owner", UUIDUtil.CODEC, this.ownerUuid);
		output.putBoolean("following", this.isFollowing());
		State saved = switch (this.mind.state()) {
			case FLINCH -> State.REELING;
			case GIVING_UP, STARTLED -> this.isFollowing() ? State.FOLLOWING : State.PARKED;
			default -> this.mind.state();
		};
		output.putString("state", saved.name());
		output.putInt("state_ticks", saved == this.mind.state() ? this.mind.ticksIn() : 0);
		output.putBoolean("reel_suppressed", this.reelSuppressed);
		output.putInt("transit_target", this.transitTargetIndex);
		output.putInt("resume_index", this.resumeIndex);
		if (!this.path.isEmpty()) {
			output.putIntArray("path", this.path.encode());
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.stations.clear();
		input.read("stations", BlockPos.CODEC.listOf()).ifPresent(list -> {
			for (BlockPos p : list) {
				if (this.stations.size() < WorldTweaksTuning.TETHER_MAX_STATIONS) {
					this.stations.add(p.immutable());
				}
			}
		});
		if (this.stations.isEmpty()) {
			input.read("base", BlockPos.CODEC).ifPresent(p -> this.stations.add(p.immutable()));
		}
		this.stationIndex = this.stations.isEmpty() ? 0 : Math.clamp(input.getIntOr("station_index", 0), 0, this.stations.size() - 1);
		this.legs.clear();
		input.getIntArray("legs").ifPresent(this::decodeLegs);
		this.closingLeg = null;
		input.getIntArray("closing_leg").ifPresent(arr -> {
			TetherPath c = new TetherPath();
			c.decode(arr);
			if (!c.isEmpty()) {
				this.closingLeg = c;
			}
		});
		this.ownerUuid = input.read("owner", UUIDUtil.CODEC).orElse(null);
		this.setFollowing(input.getBooleanOr("following", false));
		this.reelSuppressed = input.getBooleanOr("reel_suppressed", false);
		this.transitTargetIndex = input.getIntOr("transit_target", -1);
		this.resumeIndex = input.getIntOr("resume_index", -1);
		State loaded = State.PARKED;
		int ticks = input.getIntOr("state_ticks", 0);
		String name = input.getStringOr("state", "");
		for (State st : State.values()) {
			if (st.name().equals(name)) {
				loaded = st;
			}
		}
		if (name.isEmpty()) {
			// Saved before the mind: the reeling flag and the countdown's ticks left
			int pause = input.getIntOr("reel_pause", 0);
			loaded = input.getBooleanOr("reeling", false) ? State.REELING : pause > 0 ? State.COUNTDOWN : State.PARKED;
			ticks = pause > 0 ? WorldTweaksTuning.TETHER_REEL_PAUSE_TICKS - pause : 0;
		}
		State resumeIn = loaded;
		int resumeTicks = ticks;
		input.getIntArray("path").ifPresent(this.path::decode);
		if (!this.stations.isEmpty() && this.path.isEmpty()) {
			this.path.anchor(this.stations.get(this.stationIndex));
		}
		if (resumeIn != this.mind.state()) {
			this.mind.resume(resumeIn, resumeTicks, "loaded");
		}
		this.setReeling(this.carrying());
	}
}
