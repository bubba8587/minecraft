// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.spool;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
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

/** Spool Golem (cave diver): hovers via cardinal steps, trails a tidy return line, and reels leashed cargo back to its Lodestone. */
public class SpoolGolem extends AbstractGolem {
	private static final EntityDataAccessor<Boolean> DATA_FOLLOWING = SynchedEntityData.defineId(SpoolGolem.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_REELING = SynchedEntityData.defineId(SpoolGolem.class, EntityDataSerializers.BOOLEAN);
	private static final float GLOW_STEP = 0.12F;

	private final SpoolPath path = new SpoolPath();
	private @Nullable BlockPos basePos;
	private @Nullable UUID ownerUuid;
	private @Nullable Direction moveDirection;
	private int flightSteps;
	private double targetDeltaX;
	private double targetDeltaY;
	private double targetDeltaZ;
	private int reelPauseTicks;
	private boolean reelSuppressed;

	private float glow;
	private float glowO;

	public SpoolGolem(EntityType<? extends SpoolGolem> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
		this.noPhysics = false;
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
		}
	}

	public boolean isReeling() {
		return this.entityData.get(DATA_REELING);
	}

	private void setReeling(boolean reeling) {
		this.entityData.set(DATA_REELING, reeling);
	}

	public int reelPauseTicks() {
		return this.reelPauseTicks;
	}

	public @Nullable BlockPos basePos() {
		return this.basePos;
	}

	public void setBasePos(@Nullable BlockPos pos) {
		this.basePos = pos == null ? null : pos.immutable();
		if (this.basePos != null) {
			this.path.anchor(this.basePos);
		} else {
			this.path.clear();
		}
		this.cancelReel();
	}

	public SpoolPath spoolPath() {
		return this.path;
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
	protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	@Override
	public double leashSnapDistance() {
		return this.isReeling() || this.reelPauseTicks > 0 ? 18.0 : super.leashSnapDistance();
	}

	@Override
	public boolean checkElasticInteractions(Entity holder, Leashable.LeashData data) {
		// While reeling back to the Lodestone, the golem tows its holder instead of being yanked backward.
		if (this.isReeling() || this.reelPauseTicks > 0) {
			return false;
		}
		return super.checkElasticInteractions(holder, data);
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
			BlockPos nearby = findNearestLodestone(server, this.blockPosition(), WorldTweaksTuning.SPOOL_REBIND_RADIUS);
			if (nearby != null) {
				this.setBasePos(nearby);
				this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 1.0F, 1.0F);
				server.sendParticles(ParticleTypes.END_ROD, nearby.getX() + 0.5, nearby.getY() + 1.2, nearby.getZ() + 0.5, 10, 0.25, 0.25, 0.25, 0.03);
			} else if (!this.path.isEmpty()) {
				this.path.emitParticles(server, this.centerPos(), server.getGameTime(), true);
				this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.15F);
			}
			return InteractionResult.SUCCESS;
		}
		if (this.isReeling() || this.reelPauseTicks > 0) {
			this.cancelReel();
			this.reelSuppressed = true;
			this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 0.9F, 0.7F);
			return InteractionResult.SUCCESS;
		}
		boolean next = !this.isFollowing();
		this.setFollowing(next);
		this.ownerUuid = next ? player.getUUID() : this.ownerUuid;
		if (next && this.basePos == null) {
			BlockPos nearby = findNearestLodestone(server, this.blockPosition(), WorldTweaksTuning.SPOOL_REBIND_RADIUS);
			if (nearby != null) {
				this.setBasePos(nearby);
			}
		}
		this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 0.9F, next ? 1.25F : 0.75F);
		Vec3 center = this.centerPos();
		server.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 8, 0.22, 0.22, 0.22, 0.02);
		return InteractionResult.SUCCESS;
	}

	private void cancelReel() {
		this.reelPauseTicks = 0;
		this.setReeling(false);
	}

	@Override
	public void tick() {
		super.tick();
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
		if (this.basePos != null && server.isLoaded(this.basePos) && !server.getBlockState(this.basePos).is(Blocks.LODESTONE)) {
			this.basePos = null;
			this.path.clear();
			this.cancelReel();
		}
		List<Entity> cargo = collectLeashedCargo(server);
		if (cargo.isEmpty()) {
			this.reelSuppressed = false;
			if (this.isReeling() || this.reelPauseTicks > 0) {
				this.cancelReel();
			}
		} else if (!this.reelSuppressed && this.basePos != null && !this.isReeling() && this.reelPauseTicks <= 0 && !atBase()) {
			// Something was leashed to the golem away from base: pause briefly, then backtrack to the Lodestone.
			this.setFollowing(false);
			this.reelPauseTicks = WorldTweaksTuning.SPOOL_REEL_PAUSE_TICKS;
			this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 0.9F, 1.35F);
		}

		if (this.reelPauseTicks > 0) {
			this.reelPauseTicks--;
			this.setDeltaMovement(this.getDeltaMovement().scale(0.75));
			if (this.reelPauseTicks % 15 == 0) {
				Vec3 c = this.centerPos();
				server.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 5, 0.25, 0.25, 0.25, 0.02);
				this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 1.0F + 0.1F * (3 - this.reelPauseTicks / 20));
			}
			if (this.reelPauseTicks == 0) {
				this.setReeling(true);
				this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 1.0F, 1.5F);
			}
		} else if (this.isReeling()) {
			tickReel(server, cargo);
		} else if (this.isFollowing()) {
			tickFollow(server);
		} else {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
		}

		Vec3 vel = this.getDeltaMovement();
		if (vel.lengthSqr() > 1e-5) {
			this.move(MoverType.SELF, vel);
			if (this.horizontalCollision || this.verticalCollision) {
				this.flightSteps = 0;
			}
			double yaw = Math.atan2(-vel.x, vel.z) * Mth.RAD_TO_DEG;
			this.setYRot((float) yaw);
			this.yBodyRot = this.getYRot();
			this.yHeadRot = this.getYRot();
		}
		if (this.basePos != null) {
			if (this.path.isEmpty()) {
				this.path.anchor(this.basePos);
			}
			if (this.isFollowing() && !this.isReeling()) {
				this.path.record(server, this.centerPos());
			}
			if (server.getGameTime() % WorldTweaksTuning.SPOOL_PARTICLE_INTERVAL == 0) {
				this.path.emitParticles(server, this.centerPos(), server.getGameTime(), false);
			}
		}
	}

	private boolean atBase() {
		return this.basePos != null && this.path.size() <= 1 && this.centerPos().distanceToSqr(SpoolPath.anchorPoint(this.basePos)) <= 2.25;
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
		for (Entity other : server.getEntities(this, this.getBoundingBox().inflate(14.0), e -> e instanceof Leashable l && l.getLeashHolder() == this)) {
			if (other.isAlive()) {
				cargo.add(other);
			}
		}
		return cargo;
	}

	/** Backtracks along {@link #path} toward the Lodestone while towing all leashed cargo. */
	private void tickReel(ServerLevel server, List<Entity> cargo) {
		if (this.basePos == null || cargo.isEmpty()) {
			this.cancelReel();
			return;
		}
		if (this.path.isEmpty()) {
			this.path.anchor(this.basePos);
		}
		Vec3 target = this.path.lastNode();
		Vec3 here = this.centerPos();
		while (this.path.size() > 1 && here.distanceToSqr(target) <= 1.25 * 1.25) {
			this.path.popLast();
			target = this.path.lastNode();
		}
		if (this.path.size() <= 1 && here.distanceToSqr(target) <= 0.85 * 0.85) {
			this.setDeltaMovement(Vec3.ZERO);
			this.cancelReel();
			this.reelSuppressed = true;
			this.playSound(SoundEvents.LODESTONE_COMPASS_LOCK, 1.0F, 1.0F);
			server.sendParticles(ParticleTypes.END_ROD, here.x, here.y, here.z, 12, 0.3, 0.3, 0.3, 0.03);
			return;
		}

		// Wait if any towed entity fell far behind so vanilla's lead doesn't snap around corners;
		// vanilla Leashable drags leashed mobs/boats itself, so only pull a Player holding our lead.
		boolean waitingForCargo = false;
		for (Entity e : cargo) {
			double dist = e.position().distanceTo(here);
			if (e instanceof Player && dist > 3.2) {
				Vec3 pullDir = here.subtract(e.position().add(0.0, e.getBbHeight() * 0.5, 0.0));
				double len = pullDir.length();
				if (len > 1e-3) {
					double strength = Math.min(0.42, 0.14 + (dist - 3.2) * 0.05);
					Vec3 pull = pullDir.scale(strength / len);
					if (here.y > e.getY() + 0.6) {
						pull = new Vec3(pull.x, Math.max(pull.y, 0.16), pull.z);
					}
					e.setDeltaMovement(e.getDeltaMovement().scale(0.65).add(pull));
					e.needsSync = true;
					e.resetFallDistance();
				}
			}
			if (dist > 7.0) {
				waitingForCargo = true;
			}
		}
		if (waitingForCargo) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.7));
			return;
		}

		Vec3 step = target.subtract(here);
		double dist = step.length();
		if (dist > 1e-3) {
			Vec3 desired = step.scale(Math.min(WorldTweaksTuning.SPOOL_REEL_SPEED, dist) / dist);
			Vec3 cur = this.getDeltaMovement();
			this.setDeltaMovement(cur.add(desired.subtract(cur).scale(0.35)));
		}
		if (this.tickCount % 3 == 0) {
			server.sendParticles(ParticleTypes.END_ROD, here.x, here.y, here.z, 1, 0.05, 0.05, 0.05, 0.0);
		}
	}

	/** Shulker-bullet-style cardinal gliding toward a hover spot behind/above the player. */
	private void tickFollow(ServerLevel server) {
		Player owner = this.ownerUuid == null ? null : server.getPlayerByUUID(this.ownerUuid);
		if (owner == null || !owner.isAlive() || owner.isSpectator()) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
			return;
		}
		double maxRangeSqr = WorldTweaksTuning.SPOOL_MAX_FOLLOW_RANGE * WorldTweaksTuning.SPOOL_MAX_FOLLOW_RANGE;
		if (this.distanceToSqr(owner) > maxRangeSqr) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
			return;
		}
		Vec3 goal = followGoal(owner);
		double dist = this.centerPos().distanceTo(goal);
		if (dist < 0.8) {
			this.setDeltaMovement(this.getDeltaMovement().scale(0.75));
			this.flightSteps = 0;
			return;
		}
		if (this.flightSteps <= 0 || this.moveDirection == null) {
			selectNextMoveDirection(server, goal);
		} else {
			this.flightSteps--;
		}
		double speed = dist > WorldTweaksTuning.SPOOL_CATCHUP_DISTANCE ? WorldTweaksTuning.SPOOL_CATCHUP_SPEED : WorldTweaksTuning.SPOOL_GLIDE_SPEED;
		Vec3 cur = this.getDeltaMovement();
		Vec3 desired = new Vec3(this.targetDeltaX, this.targetDeltaY, this.targetDeltaZ).scale(speed);
		this.setDeltaMovement(cur.add(desired.subtract(cur).scale(0.25)));
		if (this.tickCount % 3 == 0 && this.getDeltaMovement().lengthSqr() > 0.004) {
			Vec3 c = this.centerPos();
			server.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 1, 0.05, 0.05, 0.05, 0.0);
		}
	}

	private Vec3 followGoal(Player owner) {
		Vec3 look = owner.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0.0, look.z);
		Vec3 behind = flat.lengthSqr() > 1e-4 ? flat.normalize().scale(-WorldTweaksTuning.SPOOL_FOLLOW_DISTANCE) : Vec3.ZERO;
		return new Vec3(owner.getX() + behind.x, owner.getEyeY() + 0.45, owner.getZ() + behind.z);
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

	private static boolean isOpen(ServerLevel server, BlockPos pos) {
		return server.getBlockState(pos).getCollisionShape(server, pos).isEmpty();
	}

	public Vec3 centerPos() {
		return new Vec3(this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ());
	}

	public static @Nullable BlockPos findNearestLodestone(Level level, BlockPos around, int radius) {
		BlockPos best = null;
		double bestSqr = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(around.offset(-radius, -radius, -radius), around.offset(radius, radius, radius))) {
			if (level.getBlockState(pos).is(Blocks.LODESTONE)) {
				double d = pos.distSqr(around);
				if (d < bestSqr) {
					bestSqr = d;
					best = pos.immutable();
				}
			}
		}
		return best;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("base", BlockPos.CODEC, this.basePos);
		output.storeNullable("owner", UUIDUtil.CODEC, this.ownerUuid);
		output.putBoolean("following", this.isFollowing());
		output.putBoolean("reeling", this.isReeling());
		output.putInt("reel_pause", this.reelPauseTicks);
		if (!this.path.isEmpty()) {
			output.putIntArray("path", this.path.encode());
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.basePos = input.read("base", BlockPos.CODEC).orElse(null);
		this.ownerUuid = input.read("owner", UUIDUtil.CODEC).orElse(null);
		this.setFollowing(input.getBooleanOr("following", false));
		this.setReeling(input.getBooleanOr("reeling", false));
		this.reelPauseTicks = input.getIntOr("reel_pause", 0);
		input.getIntArray("path").ifPresent(this.path::decode);
		if (this.basePos != null && this.path.isEmpty()) {
			this.path.anchor(this.basePos);
		}
	}
}
