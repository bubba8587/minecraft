// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.glimmer;

import java.util.List;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.warden.Warden;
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

/**
 * The Glimmer: yellow-transformed Allay with a 4-state light-settling state machine.
 * Note: vanilla light uses temporary {@link Blocks#LIGHT} blocks (5 -> 10 -> 15) when settled;
 * add shader dynamic-light mod compat (e.g. LambDynamicLights) later for moving glow.
 */
public class GlimmerEntity extends PathfinderMob {
	public enum State {
		FOLLOWING,
		SETTLED,
		PARKED,
		SPOOKED
	}

	private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(GlimmerEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> DATA_STAGE = SynchedEntityData.defineId(GlimmerEntity.class, EntityDataSerializers.BYTE);

	private final Phases<State> mind = Phases.of("glimmer", State.class)
			.openEnded(State.FOLLOWING, "follows owner and searches for open dark spots")
			.openEnded(State.SETTLED, "illuminates chosen open spot until owner leaves or threat arrives")
			.openEnded(State.PARKED, "parked in place by right-click at max light")
			.limit(State.SPOOKED, WorldTweaksTuning.GLIMMER_SPOOK_TICKS, State.FOLLOWING)
			.onExit(State.SETTLED, reason -> clearLightAndStage())
			.onExit(State.PARKED, reason -> clearLightAndStage())
			.start(State.FOLLOWING);

	private @Nullable UUID ownerUuid;
	private @Nullable BlockPos targetPos;
	private @Nullable BlockPos litPos;
	private int stageTicks;
	private int searchCooldown;

	public GlimmerEntity(EntityType<? extends GlimmerEntity> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.FLYING_SPEED, 0.25)
				.add(Attributes.MOVEMENT_SPEED, 0.2);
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
		this.mind.go(next, reason);
		this.entityData.set(DATA_STATE, (byte) next.ordinal());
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
		int clamped = Mth.clamp(stage, 0, 3);
		this.entityData.set(DATA_STAGE, (byte) clamped);
	}

	public @Nullable UUID ownerUuid() {
		return this.ownerUuid;
	}

	public void setOwner(@Nullable UUID uuid) {
		this.ownerUuid = uuid;
	}

	public @Nullable BlockPos litPos() {
		return this.litPos;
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
	protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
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
		if (hand != InteractionHand.MAIN_HAND) {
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
			this.setState(State.PARKED, "parked");
			this.targetPos = this.blockPosition();
			this.setDeltaMovement(Vec3.ZERO);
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
		this.entityData.set(DATA_STATE, (byte) this.mind.state().ordinal());
		Player owner = this.ownerUuid == null ? null : server.getPlayerByUUID(this.ownerUuid);

		// Check threats (Warden, Phantom, Enderman, Creeper, or water/rain)
		Entity threat = findNearbyThreat(server);
		boolean wet = this.isInWaterOrRain();
		State cur = this.mind.state();

		if (cur != State.PARKED && (threat != null || wet)) {
			if (cur != State.SPOOKED) {
				this.setState(State.SPOOKED, wet ? "wet" : "threat");
				this.playSound(SoundEvents.ALLAY_HURT, 0.6F, 1.5F);
			}
		}

		switch (this.mind.state()) {
			case SPOOKED -> tickSpooked(server, owner, threat);
			case PARKED -> tickIlluminating(server, true);
			case SETTLED -> tickSettled(server, owner);
			case FOLLOWING -> tickFollowing(server, owner);
		}

		Vec3 vel = this.getDeltaMovement();
		if (vel.lengthSqr() > 1e-5) {
			this.move(MoverType.SELF, vel);
			double yaw = Math.atan2(-vel.x, vel.z) * Mth.RAD_TO_DEG;
			this.setYRot((float) yaw);
			this.yBodyRot = this.getYRot();
			this.yHeadRot = this.getYRot();
		}
	}

	private void tickSpooked(ServerLevel server, @Nullable Player owner, @Nullable Entity threat) {
		this.clearLightAndStage();
		Vec3 fleeGoal;
		if (owner != null && owner.isAlive() && !owner.isSpectator()) {
			fleeGoal = owner.position().add(0.0, 1.8, 0.0);
		} else if (threat != null) {
			Vec3 away = this.position().subtract(threat.position());
			fleeGoal = this.position().add(away.lengthSqr() > 1e-3 ? away.normalize().scale(4.0) : new Vec3(0.0, 2.0, 0.0));
		} else {
			fleeGoal = this.position().add(0.0, 1.2, 0.0);
		}
		steerToward(fleeGoal, 0.28);
	}

	private void tickFollowing(ServerLevel server, @Nullable Player owner) {
		this.clearLightBlock();
		this.setLightStage(0);
		if (this.searchCooldown > 0) {
			this.searchCooldown--;
		}
		if (owner != null && owner.isAlive() && !owner.isSpectator()) {
			double ownerDistSqr = this.distanceToSqr(owner);
			if (ownerDistSqr > WorldTweaksTuning.GLIMMER_REFOLLOW_DISTANCE * WorldTweaksTuning.GLIMMER_REFOLLOW_DISTANCE) {
				this.targetPos = null;
				steerToward(owner.position().add(0.0, 1.6, 0.0), 0.26);
				return;
			}
			if (this.targetPos == null && this.searchCooldown <= 0) {
				this.targetPos = findBestSettleSpot(server, owner.position().add(0.0, 1.2, 0.0));
				this.searchCooldown = 20;
			}
		} else if (this.targetPos == null && this.searchCooldown <= 0) {
			this.targetPos = findBestSettleSpot(server, this.position());
			this.searchCooldown = 20;
		}

		if (this.targetPos != null) {
			Vec3 center = new Vec3(this.targetPos.getX() + 0.5, this.targetPos.getY() + 0.25, this.targetPos.getZ() + 0.5);
			double distSqr = this.position().distanceToSqr(center);
			if (distSqr <= 0.22 * 0.22) {
				this.setPos(center.x, center.y, center.z);
				this.setDeltaMovement(Vec3.ZERO);
				this.stageTicks = 0;
				this.setState(State.SETTLED);
				return;
			}
			steerToward(center, 0.22);
		} else if (owner != null) {
			steerToward(owner.position().add(0.0, 1.6, 0.0), 0.20);
		} else {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
		}
	}

	private void tickSettled(ServerLevel server, @Nullable Player owner) {
		if (owner != null && owner.isAlive() && !owner.isSpectator()) {
			double maxDist = WorldTweaksTuning.GLIMMER_REFOLLOW_DISTANCE;
			if (this.distanceToSqr(owner) > maxDist * maxDist) {
				this.targetPos = null;
				this.setState(State.FOLLOWING);
				return;
			}
		}
		tickIlluminating(server, false);
	}

	private void tickIlluminating(ServerLevel server, boolean parked) {
		this.setDeltaMovement(Vec3.ZERO);
		BlockPos pos = this.targetPos != null ? this.targetPos : this.blockPosition();
		// Stay centered in the chosen block
		Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5);
		if (this.position().distanceToSqr(center) > 0.02) {
			this.setPos(center.x, center.y, center.z);
		}
		int stage = this.lightStage();
		if (stage < 3) {
			this.stageTicks++;
			if (stage == 0 || this.stageTicks >= WorldTweaksTuning.GLIMMER_STAGE_TICKS) {
				this.stageTicks = 0;
				stage++;
				this.setLightStage(stage);
				placeLightBlock(server, pos, stage * 5);
				server.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.2, center.z, 3, 0.15, 0.15, 0.15, 0.01);
			}
		} else if (this.litPos == null || !this.litPos.equals(pos)) {
			placeLightBlock(server, pos, 15);
		}
		// Subtle golden shimmer while glowing at max stage
		if (stage == 3 && this.tickCount % 16 == 0) {
			server.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.25, center.z, 1, 0.18, 0.18, 0.18, 0.0);
		}
	}

	private void steerToward(Vec3 goal, double speed) {
		Vec3 diff = goal.subtract(this.position());
		double dist = diff.length();
		if (dist > 1e-3) {
			Vec3 desired = diff.scale(Math.min(speed, dist) / dist);
			Vec3 cur = this.getDeltaMovement();
			this.setDeltaMovement(cur.add(desired.subtract(cur).scale(0.35)));
		}
	}

	/**
	 * Efficient spatial scorer: picks an open, dark air block near {@code origin} with high cardinal LOS clearance
	 * so the Glimmer settles in open space rather than tucking into corners.
	 */
	public @Nullable BlockPos findBestSettleSpot(ServerLevel server, Vec3 origin) {
		BlockPos base = BlockPos.containing(origin);
		int r = WorldTweaksTuning.GLIMMER_SEARCH_RADIUS;
		BlockPos best = null;
		double bestScore = Double.NEGATIVE_INFINITY;

		for (int dx = -r; dx <= r; dx += 2) {
			for (int dz = -r; dz <= r; dz += 2) {
				for (int dy = -1; dy <= 2; dy++) {
					BlockPos p = base.offset(dx, dy, dz);
					BlockState st = server.getBlockState(p);
					if (!st.isAir() && !(p.equals(this.litPos) && st.is(Blocks.LIGHT))) {
						continue;
					}
					Vec3 pt = Vec3.atCenterOf(p);
					if (!hasLineOfSight(server, origin, pt)) {
						continue;
					}
					double score = scoreSpot(server, p, origin);
					if (score > bestScore) {
						bestScore = score;
						best = p.immutable();
					}
				}
			}
		}
		return best;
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

	private @Nullable Entity findNearbyThreat(ServerLevel server) {
		double r = WorldTweaksTuning.GLIMMER_FEAR_RADIUS;
		List<Entity> threats = server.getEntities(this, this.getBoundingBox().inflate(r),
				e -> e.isAlive() && (e instanceof Warden || e instanceof Phantom || e.getType() == EntityTypes.ENDERMAN || e instanceof Creeper));
		return threats.isEmpty() ? null : threats.getFirst();
	}

	private void placeLightBlock(ServerLevel server, BlockPos pos, int level) {
		if (this.litPos != null && !this.litPos.equals(pos)) {
			this.clearLightBlock();
		}
		BlockState cur = server.getBlockState(pos);
		if (cur.isAir() || cur.is(Blocks.LIGHT)) {
			server.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, Mth.clamp(level, 1, 15)), Block.UPDATE_ALL);
			this.litPos = pos.immutable();
		}
	}

	private void clearLightBlock() {
		if (this.litPos != null && !this.level().isClientSide() && this.level().isLoaded(this.litPos)) {
			if (this.level().getBlockState(this.litPos).is(Blocks.LIGHT)) {
				this.level().setBlock(this.litPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
		this.litPos = null;
	}

	@Override
	public void die(DamageSource source) {
		this.clearLightBlock();
		super.die(source);
	}

	@Override
	public void remove(RemovalReason reason) {
		this.clearLightBlock();
		super.remove(reason);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putByte("GlimmerState", (byte) this.state().ordinal());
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
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		byte ord = input.getByteOr("GlimmerState", (byte) State.FOLLOWING.ordinal());
		State[] values = State.values();
		State loaded = ord >= 0 && ord < values.length ? values[ord] : State.FOLLOWING;
		this.mind.go(loaded, "loaded");
		this.entityData.set(DATA_STATE, (byte) loaded.ordinal());
		this.entityData.set(DATA_STAGE, input.getByteOr("LightStage", (byte) 0));
		this.ownerUuid = input.read("Owner", UUIDUtil.CODEC).orElse(null);
		this.litPos = input.read("LitPos", BlockPos.CODEC).orElse(null);
		this.targetPos = input.read("TargetPos", BlockPos.CODEC).orElse(null);
	}
}
