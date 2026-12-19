// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.glimmer;

import java.util.Objects;
import net.minecraft.world.phys.AABB;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.shared.ai.Phases;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/** The Glimmer: a yellow Allay that follows its owner and settles as a light where they stop in the dark. */
public class GlimmerEntity extends PathfinderMob {
	public enum State {
		FOLLOWING,
		SEARCHING,
		SETTLED,
		PARKED,
		APPROACHING
	}

	private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(GlimmerEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_STAGE = SynchedEntityData.defineId(GlimmerEntity.class, EntityDataSerializers.BYTE);

	private final Phases<State> mind = Phases.of("glimmer", State.class)
			.random(new SplittableRandom(this.random.nextLong()))
			.openEnded(State.FOLLOWING, "follows its owner until they stop somewhere dark; a wild one settles by itself")
			.limit(State.APPROACHING, WorldTweaksTuning.GLIMMER_APPROACH_MAX_TICKS, State.FOLLOWING)
			.then(State.SEARCHING, WorldTweaksTuning.GLIMMER_FLIT_MIN_TICKS, WorldTweaksTuning.GLIMMER_FLIT_MAX_TICKS, State.SETTLED)
			.openEnded(State.SETTLED, "lights its spot until its owner leaves; a wild one rests, then drifts on")
			.openEnded(State.PARKED, "parked by right-click until right-clicked again")
			.start(State.FOLLOWING);

	private @Nullable UUID ownerUuid;
	/** A wild Glimmer's home: it drifts between spots near where it first appeared. */
	private @Nullable BlockPos wildHome;
	/** Game time a resting wild Glimmer drifts on (0: not resting yet). */
	private long restUntil;
	/** Where a drifting wild Glimmer looks for its next spot. */
	private @Nullable Vec3 wanderOrigin;
	private @Nullable BlockPos targetPos;
	private @Nullable BlockPos litPos;
	private @Nullable Vec3 ownerLastPos;
	private int ownerStillTicks;
	private boolean closing;
	private int stageTicks;
	private int searchCooldown;
	private int flitTicks;
	private int lookTicks;
	private int lookCooldown;
	private boolean wild;

	public GlimmerEntity(EntityType<? extends GlimmerEntity> type, Level level) {
		super(type, level);
		this.moveControl = new FlyingMoveControl<>(this, 20, true);
		if (!level.isClientSide()) {
			this.mind.track(this);
		}
		this.setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.FLYING_SPEED, 0.1)
				.add(Attributes.MOVEMENT_SPEED, 0.1);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		navigation.setRequiredPathLength(48.0F);
		return navigation;
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	@Override
	public void travel(Vec3 input) {
		this.travelFlying(input, this.getSpeed());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_STATE, (byte) State.FOLLOWING.ordinal());
		builder.define(DATA_STAGE, (byte) 0);
	}

	public State state() {
		if (!this.level().isClientSide()) {
			return this.mind.state();
		}
		int ord = this.entityData.get(DATA_STATE);
		State[] values = State.values();
		return ord >= 0 && ord < values.length ? values[ord] : State.FOLLOWING;
	}

	public void setState(State next) {
		setState(next, "direct");
	}

	private void setState(State next, String reason) {
		if (this.mind.state() == next) {
			return;
		}
		boolean wasLit = isLitState(this.mind.state());
		this.mind.go(next, reason);
		if (wasLit && !isLitState(this.mind.state())) {
			clearLightAndStage();
		}
		this.entityData.set(DATA_STATE, (byte) this.mind.state().ordinal());
		this.getNavigation().stop();
		this.flitTicks = 0;
		this.closing = false;
	}

	private static boolean isLitState(State state) {
		return state == State.SETTLED || state == State.PARKED;
	}

	private void clearLightAndStage() {
		this.clearLightBlock();
		this.setLightStage(0);
		this.stageTicks = 0;
	}

	/** Current illumination stage: 0 = pale yellow-white (moving), 1 = light 5, 2 = light 10, 3 = light 15 (strong yellow). */
	public int lightStage() {
		return this.entityData.get(DATA_STAGE);
	}

	private void setLightStage(int stage) {
		int clamped = Math.clamp(stage, 0, 3);
		if (this.lightStage() != clamped) {
			this.entityData.set(DATA_STAGE, (byte) clamped);
		}
	}

	public @Nullable UUID ownerUuid() {
		return this.ownerUuid;
	}

	public void setOwner(@Nullable UUID uuid) {
		this.ownerUuid = uuid;
	}

	/** Makes this a wild Glimmer: no owner, settles by itself, ignores players. */
	public void makeWild() {
		this.wild = true;
		this.wildHome = this.blockPosition();
		this.ownerUuid = null;
		this.setPermanentlyInvulnerable(true);
	}

	public boolean isWild() {
		return this.wild;
	}

	@Override
	public boolean isPushable() {
		return !isWild() && super.isPushable();
	}

	@Override
	public boolean canBeLeashed() {
		return !isWild() && super.canBeLeashed();
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return !isWild() && super.canUsePortal(ignorePassenger);
	}

	public @Nullable BlockPos litPos() {
		return this.litPos;
	}

	public @Nullable BlockPos targetPos() {
		return this.targetPos;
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

	/** Silent when wild (The Beginning's); an owned one chirps now and then, softly. */
	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.wild ? null : SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
	}

	@Override
	public int getAmbientSoundInterval() {
		return WorldTweaksTuning.GLIMMER_AMBIENT_INTERVAL_TICKS;
	}

	@Override
	protected float getSoundVolume() {
		return WorldTweaksTuning.GLIMMER_SOUND_VOLUME;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ALLAY_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return SoundEvents.ALLAY_DEATH;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || isWild()) {
			return InteractionResult.PASS;
		}
		if (this.level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (this.ownerUuid == null) {
			this.ownerUuid = player.getUUID();
		}
		ServerLevel server = (ServerLevel) this.level();
		if (this.state() == State.PARKED) {
			this.setState(State.FOLLOWING, "unparked");
			this.targetPos = null;
			this.playSound(SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.8F, 1.3F);
		} else {
			BlockPos spot = this.state() == State.SETTLED && this.targetPos != null ? this.targetPos : this.blockPosition();
			this.setState(State.PARKED, "parked");
			this.targetPos = spot;
			this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.25F);
		}
		server.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.35, this.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			return;
		}
		ServerLevel server = (ServerLevel) this.level();
		this.mind.tick();
		if (this.mind.state() == State.FOLLOWING && this.targetPos != null) {
			this.targetPos = null;
		}
		if (this.entityData.get(DATA_STATE) != (byte) this.mind.state().ordinal()) {
			this.entityData.set(DATA_STATE, (byte) this.mind.state().ordinal());
		}
		Player owner = this.ownerUuid == null ? null : server.getPlayerByUUID(this.ownerUuid);
		if (owner != null && !(owner.isAlive() && EntitySelector.NO_SPECTATORS.test(owner))) {
			owner = null;
		}
		trackOwnerStillness(owner);

		switch (this.mind.state()) {
			case PARKED -> tickIlluminating(server);
			case SETTLED -> tickSettled(server, owner);
			case APPROACHING -> tickApproaching(server, owner);
			case SEARCHING -> tickSearching(server, owner);
			case FOLLOWING -> tickFollowing(server, owner);
		}
	}

	private void trackOwnerStillness(@Nullable Player owner) {
		if (owner == null) {
			this.ownerLastPos = null;
			this.ownerStillTicks = 0;
			return;
		}
		Vec3 pos = owner.position();
		double still = WorldTweaksTuning.GLIMMER_OWNER_STILL_SPEED;
		if (this.ownerLastPos != null && pos.distanceToSqr(this.ownerLastPos) <= still * still) {
			this.ownerStillTicks++;
		} else {
			this.ownerStillTicks = 0;
		}
		this.ownerLastPos = pos;
	}

	private void flyTo(Vec3 goal, double speed) {
		if (this.tickCount % WorldTweaksTuning.GLIMMER_REPATH_TICKS == 0 || this.getNavigation().isDone()) {
			this.getNavigation().moveTo(goal.x, goal.y, goal.z, speed);
		}
	}

	/** Hover spot beside the owner's head, on whichever side the Glimmer already is. */
	private Vec3 hoverSpot(Player owner) {
		Vec3 flat = new Vec3(this.getX() - owner.getX(), 0.0, this.getZ() - owner.getZ());
		Vec3 side = flat.lengthSqr() > 1e-4 ? flat.normalize().scale(WorldTweaksTuning.GLIMMER_FOLLOW_STOP) : Vec3.ZERO;
		return new Vec3(owner.getX() + side.x, owner.getEyeY() + 0.3, owner.getZ() + side.z);
	}

	/** A wild Glimmer's rest on its spot is over (starting the rest on its first settled tick). */
	private boolean rested(ServerLevel server) {
		long now = server.getGameTime();
		if (this.restUntil == 0L) {
			this.restUntil = now + WorldTweaksTuning.WILD_GLIMMER_REST_MIN_TICKS
					+ this.random.nextInt(WorldTweaksTuning.WILD_GLIMMER_REST_MAX_TICKS - WorldTweaksTuning.WILD_GLIMMER_REST_MIN_TICKS + 1);
			return false;
		}
		if (now < this.restUntil) {
			return false;
		}
		this.restUntil = 0L;
		return true;
	}

	/** Picks where a wild Glimmer looks next: a random spot round its home. */
	private void drift() {
		BlockPos home = this.wildHome != null ? this.wildHome : this.blockPosition();
		double angle = this.random.nextDouble() * Math.PI * 2.0;
		double reach = WorldTweaksTuning.WILD_GLIMMER_WANDER_MIN
				+ this.random.nextDouble() * (WorldTweaksTuning.WILD_GLIMMER_WANDER_MAX - WorldTweaksTuning.WILD_GLIMMER_WANDER_MIN);
		this.wanderOrigin = Vec3.atCenterOf(home).add(Math.cos(angle) * reach, 0.0, Math.sin(angle) * reach);
	}

	private void tickFollowing(ServerLevel server, @Nullable Player owner) {
		if (this.searchCooldown > 0) {
			this.searchCooldown--;
		}
		Vec3 origin;
		boolean still;
		if (owner != null) {
			double dist = this.distanceTo(owner);
			if (dist > WorldTweaksTuning.GLIMMER_FOLLOW_START) {
				this.closing = true;
			} else if (dist < WorldTweaksTuning.GLIMMER_FOLLOW_STOP + 0.5) {
				this.closing = false;
			}
			if (this.closing) {
				flyTo(hoverSpot(owner), dist > WorldTweaksTuning.GLIMMER_CATCHUP_DISTANCE
						? WorldTweaksTuning.GLIMMER_CATCHUP_SPEED : WorldTweaksTuning.GLIMMER_FOLLOW_SPEED);
			} else {
				this.getNavigation().stop();
				this.getLookControl().setLookAt(owner, 10.0F, 40.0F);
			}
			origin = owner.getEyePosition();
			still = this.ownerStillTicks >= WorldTweaksTuning.GLIMMER_OWNER_STILL_TICKS && dist <= WorldTweaksTuning.GLIMMER_REFOLLOW_DISTANCE;
		} else {
			origin = this.wanderOrigin != null ? this.wanderOrigin : this.position();
			still = true;
		}
		if (still && this.searchCooldown <= 0) {
			this.searchCooldown = WorldTweaksTuning.GLIMMER_SEARCH_GAP_TICKS;
			if (this.wild || server.getMaxLocalRawBrightness(BlockPos.containing(origin)) <= WorldTweaksTuning.GLIMMER_DARK_LIGHT || litByAGlimmer(server, origin)) {
				this.targetPos = findBestSettleSpot(server, origin);
				if (this.targetPos != null) {
					this.wanderOrigin = null;
					this.setState(State.APPROACHING, "owner stopped in the dark");
				}
			}
		}
	}

	/** Whether another Glimmer's light reaches this place while sky light is dark. */
	private boolean litByAGlimmer(ServerLevel server, Vec3 origin) {
		BlockPos at = BlockPos.containing(origin);
		if (server.getBrightness(LightLayer.SKY, at) - server.getSkyDarken() > WorldTweaksTuning.GLIMMER_DARK_LIGHT) {
			return false;
		}
		double reach = WorldTweaksTuning.GLIMMER_LIGHT_REACH;
		return !server.getEntitiesOfClass(GlimmerEntity.class, AABB.ofSize(origin, reach * 2.0, reach * 2.0, reach * 2.0),
				g -> g != this && g.isAlive() && g.litPos != null && g.litPos.distToCenterSqr(origin) <= reach * reach
						&& hasLineOfSight(server, origin, Vec3.atCenterOf(g.litPos))).isEmpty();
	}

	/** Sends it to a spot, to search round it and settle there. */
	public void settleAt(BlockPos spot) {
		this.targetPos = spot.immutable();
		this.setState(State.APPROACHING, "sent to a spot");
	}

	private static Vec3 spotCenter(BlockPos pos) {
		return new Vec3(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5);
	}

	/** Air or a light, in a loaded chunk (a spot in an unloaded chunk is lost, never loaded to look). */
	private boolean spotOpen(ServerLevel server, BlockPos pos) {
		if (!server.isLoaded(pos)) {
			return false;
		}
		BlockState state = server.getBlockState(pos);
		return state.isAir() || state.is(Blocks.LIGHT);
	}

	private boolean ownerLeft(@Nullable Player owner) {
		double max = WorldTweaksTuning.GLIMMER_REFOLLOW_DISTANCE;
		return owner != null && this.distanceToSqr(owner) > max * max;
	}

	/** Flies to the chosen spot; the search starts once it is there. */
	private void tickApproaching(ServerLevel server, @Nullable Player owner) {
		if (this.targetPos == null || !spotOpen(server, this.targetPos) || ownerLeft(owner)) {
			this.targetPos = null;
			this.setState(State.FOLLOWING, "spot lost");
			return;
		}
		Vec3 center = spotCenter(this.targetPos);
		double reach = WorldTweaksTuning.GLIMMER_FLIT_RADIUS;
		if (this.position().distanceToSqr(center) <= reach * reach && hasLineOfSight(server, center, this.position())) {
			this.setState(State.SEARCHING, "reached its spot");
			return;
		}
		flyTo(center, WorldTweaksTuning.GLIMMER_FOLLOW_SPEED);
	}

	/** Flits between open points around the chosen spot before settling on it. */
	private void tickSearching(ServerLevel server, @Nullable Player owner) {
		if (this.targetPos == null || !spotOpen(server, this.targetPos) || ownerLeft(owner)) {
			this.targetPos = null;
			this.setState(State.FOLLOWING, "spot lost");
			return;
		}
		Vec3 center = spotCenter(this.targetPos);
		if (--this.flitTicks <= 0 || this.getNavigation().isDone()) {
			this.flitTicks = WorldTweaksTuning.GLIMMER_FLIT_HOP_TICKS + this.random.nextInt(WorldTweaksTuning.GLIMMER_FLIT_HOP_TICKS);
			double reach = WorldTweaksTuning.GLIMMER_FLIT_RADIUS;
			for (int attempt = 0; attempt < 4; attempt++) {
				Vec3 point = center.add((this.random.nextDouble() * 2.0 - 1.0) * reach, (this.random.nextDouble() - 0.3) * reach * 0.6,
						(this.random.nextDouble() * 2.0 - 1.0) * reach);
				BlockPos block = BlockPos.containing(point);
				if (server.getBlockState(block).getCollisionShape(server, block).isEmpty() && hasLineOfSight(server, center, point)) {
					this.getNavigation().moveTo(point.x, point.y, point.z, WorldTweaksTuning.GLIMMER_FLIT_SPEED);
					break;
				}
			}
		}
	}

	private void tickSettled(ServerLevel server, @Nullable Player owner) {
		if (this.targetPos == null || !spotOpen(server, this.targetPos) || ownerLeft(owner)) {
			this.targetPos = null;
			this.setState(State.FOLLOWING, "owner left");
			return;
		}
		if (this.wild && rested(server)) {
			drift();
			this.targetPos = null;
			this.setState(State.FOLLOWING, "drifts on");
			return;
		}
		tickIlluminating(server);
	}

	private @Nullable BlockPos findAdjacentOpen(ServerLevel server, BlockPos origin) {
		if (spotOpen(server, origin)) {
			return origin.immutable();
		}
		for (Direction dir : Direction.values()) {
			BlockPos n = origin.relative(dir);
			if (spotOpen(server, n)) {
				return n.immutable();
			}
		}
		return null;
	}

	private void tickIlluminating(ServerLevel server) {
		BlockPos pos = this.targetPos != null ? this.targetPos : this.blockPosition();
		if (!spotOpen(server, pos)) {
			this.clearLightBlock();
			BlockPos open = findAdjacentOpen(server, this.blockPosition());
			if (open == null) {
				open = findAdjacentOpen(server, pos);
			}
			if (open == null) {
				this.getNavigation().stop();
				this.setDeltaMovement(Vec3.ZERO);
				return;
			}
			pos = open;
		}
		this.targetPos = pos;
		Vec3 center = spotCenter(pos);
		double distSqr = this.position().distanceToSqr(center);
		double direct = WorldTweaksTuning.GLIMMER_DIRECT_DISTANCE;
		if (distSqr > direct * direct || distSqr > 0.35 * 0.35 && !hasLineOfSight(server, center, this.position())) {
			flyTo(center, WorldTweaksTuning.GLIMMER_SETTLE_SPEED);
			if (distSqr > direct * direct) {
				return;
			}
		} else if (distSqr > 0.35 * 0.35) {
			// The last stretch: straight to the spot, no path
			this.getNavigation().stop();
			this.getMoveControl().setWantedPosition(center.x, center.y, center.z, WorldTweaksTuning.GLIMMER_SETTLE_SPEED);
		} else {
			this.getNavigation().stop();
			this.setDeltaMovement(center.subtract(this.position()).scale(0.2));
			lookAround(server);
		}
		int stage = this.lightStage();
		if (stage < 3) {
			this.stageTicks++;
			if (stage == 0 || this.stageTicks >= WorldTweaksTuning.GLIMMER_STAGE_TICKS) {
				this.stageTicks = 0;
				stage++;
				this.setLightStage(stage);
				if (stage == 3 && this.ownerUuid != null && server.getPlayerByUUID(this.ownerUuid) instanceof net.minecraft.server.level.ServerPlayer lit) {
					io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(lit, "glimmer_lit");
				}
				placeLightBlock(server, pos, stage * 5);
				server.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.2, center.z, 3, 0.15, 0.15, 0.15, 0.01);
			}
		} else if (!server.getBlockState(pos).is(Blocks.LIGHT)) {
			placeLightBlock(server, pos, 15);
		}
		if (stage == 3 && this.tickCount % 16 == 0) {
			server.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.25, center.z, 1, 0.18, 0.18, 0.18, 0.0);
		}
	}

	/** Now and then turns to look at the nearest player for a moment. */
	private void lookAround(ServerLevel server) {
		if (this.lookTicks > 0) {
			this.lookTicks--;
			Player watched = server.getNearestPlayer(this, WorldTweaksTuning.GLIMMER_LOOK_RANGE);
			if (watched != null) {
				this.getLookControl().setLookAt(watched, 10.0F, 40.0F);
			}
		} else if (--this.lookCooldown <= 0) {
			this.lookTicks = WorldTweaksTuning.GLIMMER_LOOK_TICKS;
			this.lookCooldown = WorldTweaksTuning.GLIMMER_LOOK_GAP_MIN_TICKS
					+ this.random.nextInt(WorldTweaksTuning.GLIMMER_LOOK_GAP_MAX_TICKS - WorldTweaksTuning.GLIMMER_LOOK_GAP_MIN_TICKS + 1);
		}
	}

	/** Picks an open, dark air block near {@code origin}: open space wins over corners. */
	public @Nullable BlockPos findBestSettleSpot(ServerLevel server, Vec3 origin) {
		BlockPos base = BlockPos.containing(origin);
		int r = WorldTweaksTuning.GLIMMER_SEARCH_RADIUS;
		BlockPos best = null;
		double bestScore = Double.NEGATIVE_INFINITY;
		double spacing = WorldTweaksTuning.GLIMMER_SPOT_SPACING;
		List<BlockPos> claimed = server.getEntitiesOfClass(GlimmerEntity.class, new AABB(base).inflate(r + spacing), g -> g != this && g.isAlive())
				.stream().map(GlimmerEntity::claimedSpot).filter(Objects::nonNull).toList();
		for (BlockPos p : BlockPos.betweenClosed(base.offset(-r, -1, -r), base.offset(r, 2, r))) {
			if (((p.getX() - base.getX()) & 1) != 0 || ((p.getZ() - base.getZ()) & 1) != 0) {
				continue;
			}
			if (!spotOpen(server, p) || taken(claimed, p) || !hasLineOfSight(server, origin, Vec3.atCenterOf(p))) {
				continue;
			}
			double score = scoreSpot(server, p, origin);
			if (score > bestScore) {
				bestScore = score;
				best = p.immutable();
			}
		}
		return best;
	}

	/** The spot this Glimmer holds or is heading for, which no other Glimmer picks or crowds. */
	private @Nullable BlockPos claimedSpot() {
		return this.targetPos != null ? this.targetPos : this.litPos;
	}

	private static boolean taken(List<BlockPos> claimed, BlockPos pos) {
		double spacing = WorldTweaksTuning.GLIMMER_SPOT_SPACING;
		for (BlockPos other : claimed) {
			if (other.distSqr(pos) < spacing * spacing) {
				return true;
			}
		}
		return false;
	}

	/** Scores a candidate air block: dark + open cardinal LOS clearance wins over bright spots or tight corners. */
	public double scoreSpot(ServerLevel server, BlockPos pos, Vec3 origin) {
		int blockLight = pos.equals(this.litPos) ? 0 : server.getBrightness(LightLayer.BLOCK, pos);
		double darkness = (15 - blockLight) * 3.0;

		int clearance = 0;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			for (int step = 1; step <= 5; step++) {
				BlockPos probe = pos.relative(dir, step);
				if (!server.getBlockState(probe).getCollisionShape(server, probe).isEmpty()) {
					break;
				}
				clearance++;
			}
		}
		for (int up = 1; up <= 3; up++) {
			BlockPos probe = pos.above(up);
			if (!server.getBlockState(probe).getCollisionShape(server, probe).isEmpty()) {
				break;
			}
			clearance++;
		}
		double openness = clearance * 1.4;

		double dist = Vec3.atCenterOf(pos).distanceTo(origin);
		double distPenalty = dist < 1.8 ? (1.8 - dist) * 2.5 : (dist > 5.5 ? (dist - 5.5) * 1.5 : 0.0);
		return darkness + openness - distPenalty;
	}

	private static boolean hasLineOfSight(Level level, Vec3 a, Vec3 b) {
		HitResult hit = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		return hit.getType() == HitResult.Type.MISS;
	}

	private void placeLightBlock(ServerLevel server, BlockPos pos, int level) {
		if (this.litPos != null && !this.litPos.equals(pos)) {
			this.clearLightBlock();
		}
		BlockState cur = server.getBlockState(pos);
		boolean own = cur.is(Blocks.LIGHT) && pos.equals(this.litPos);
		if (cur.isAir() || own) {
			BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, Math.clamp(level, 1, 15))
					.setValue(LightBlock.WATERLOGGED, own && cur.getValue(LightBlock.WATERLOGGED));
			server.setBlock(pos, light, Block.UPDATE_ALL);
			this.litPos = pos.immutable();
		}
	}

	/** Its light goes out: now, or when its chunk next loads. */
	private void clearLightBlock() {
		BlockPos lit = this.litPos;
		this.litPos = null;
		if (lit != null && this.level() instanceof ServerLevel server) {
			GlimmerLights.putOut(server, lit);
		}
	}

	@Override
	public void die(DamageSource source) {
		this.clearLightBlock();
		super.die(source);
	}

	@Override
	public void remove(RemovalReason reason) {
		if (reason.shouldDestroy()) {
			this.clearLightBlock();
		}
		super.remove(reason);
	}

	/** Old copy after a dimension change: its light goes out in the dimension it left. */
	@Override
	protected void removeAfterChangingDimensions() {
		this.clearLightBlock();
		super.removeAfterChangingDimensions();
	}

	/** New copy after a dimension change: the old dimension's spots mean nothing here. */
	@Override
	public void restoreFrom(Entity oldEntity) {
		super.restoreFrom(oldEntity);
		this.litPos = null;
		this.targetPos = null;
		if (!this.level().isClientSide()) {
			this.mind.go(State.FOLLOWING, "changed dimension");
			this.entityData.set(DATA_STATE, (byte) State.FOLLOWING.ordinal());
		}
		this.setLightStage(0);
		this.stageTicks = 0;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("GlimmerState", this.state().name());
		output.putByte("LightStage", (byte) this.lightStage());
		if (this.ownerUuid != null) {
			output.store("Owner", UUIDUtil.CODEC, this.ownerUuid);
		}
		if (this.litPos != null) {
			output.store("LitPos", BlockPos.CODEC, this.litPos);
		}
		if (this.targetPos != null) {
			output.store("TargetPos", BlockPos.CODEC, this.targetPos);
		}
		if (this.wild) {
			output.putBoolean("Wild", true);
		}
		if (this.wildHome != null) {
			output.store("WildHome", BlockPos.CODEC, this.wildHome);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		State loaded = State.FOLLOWING;
		String name = input.getStringOr("GlimmerState", State.FOLLOWING.name());
		for (State value : State.values()) {
			if (value.name().equals(name)) {
				loaded = value;
			}
		}
		this.mind.go(loaded, "loaded");
		this.entityData.set(DATA_STATE, (byte) this.mind.state().ordinal());
		this.entityData.set(DATA_STAGE, input.getByteOr("LightStage", (byte) 0));
		this.ownerUuid = input.read("Owner", UUIDUtil.CODEC).orElse(null);
		this.litPos = input.read("LitPos", BlockPos.CODEC).orElse(null);
		this.targetPos = input.read("TargetPos", BlockPos.CODEC).orElse(null);
		this.wild = input.getBooleanOr("Wild", false);
		this.wildHome = input.read("WildHome", BlockPos.CODEC).orElse(null);
	}
}
