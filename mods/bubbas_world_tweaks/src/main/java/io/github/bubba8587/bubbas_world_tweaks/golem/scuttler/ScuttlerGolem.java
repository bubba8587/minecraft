// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import java.util.EnumSet;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Scuttler Golem: carries a whole barrel from its pickup to its drop-off, travelling underground. */
public class ScuttlerGolem extends AbstractGolem {
	public static final int IDLE = 0;
	public static final int SINKING = 1;
	public static final int SURFACING = 2;
	public static final int WAITING = 3;
	public static final int PAUSED = 4;
	/** What it does when a pause ends. */
	private static final int THEN_SINK = 0;
	private static final int THEN_DELIVER = 1;

	private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> DATA_PHASE_START = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Boolean> DATA_CARRYING = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.BOOLEAN);
	private static final BlockState SCULK = Blocks.SCULK.defaultBlockState();

	private @Nullable BlockPos pickup;
	private @Nullable BlockPos dropoff;
	private ItemStack carried = ItemStack.EMPTY;
	private int phaseTicks;
	private int pauseThen = THEN_SINK;

	public ScuttlerGolem(EntityType<? extends ScuttlerGolem> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.25F).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.MAX_HEALTH, 20.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PHASE, IDLE);
		builder.define(DATA_PHASE_START, 0L);
		builder.define(DATA_CARRYING, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new HoldStillGoal());
		this.goalSelector.addGoal(2, new GoToPickupGoal());
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	// --- State ---

	public int phase() {
		return this.entityData.get(DATA_PHASE);
	}

	private void setPhase(int phase) {
		this.phaseTicks = 0;
		this.entityData.set(DATA_PHASE, phase);
		this.entityData.set(DATA_PHASE_START, this.level().getGameTime());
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

	public void setRoute(BlockPos pickup, BlockPos dropoff) {
		this.pickup = pickup.immutable();
		this.dropoff = dropoff.immutable();
	}

	/** Client: how far into the ground it is (0 standing, 1 fully under). */
	public float sunk(float partialTicks) {
		int phase = this.phase();
		if (phase != SINKING && phase != SURFACING) {
			return 0.0F;
		}
		float ticks = this.level().getGameTime() - this.entityData.get(DATA_PHASE_START) + partialTicks;
		if (phase == SINKING) {
			return Math.clamp(ticks / WorldTweaksTuning.SCUTTLER_SINK_TICKS, 0.0F, 1.0F);
		}
		return 1.0F - Math.clamp(ticks / WorldTweaksTuning.SCUTTLER_SURFACE_TICKS, 0.0F, 1.0F);
	}

	// --- Ticking ---

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level && this.isAlive()) {
			this.tickJob(level);
		}
	}

	private void tickJob(ServerLevel level) {
		this.phaseTicks++;
		switch (this.phase()) {
			case SINKING -> {
				if (this.phaseTicks % 3 == 0) {
					this.groundEffects(level, 6);
				}
				if (this.phaseTicks >= WorldTweaksTuning.SCUTTLER_SINK_TICKS) {
					this.travel(level);
				}
			}
			case SURFACING -> {
				if (this.phaseTicks % 3 == 0) {
					this.groundEffects(level, 6);
				}
				if (this.phaseTicks >= WorldTweaksTuning.SCUTTLER_SURFACE_TICKS) {
					if (this.isCarrying()) {
						this.pause(THEN_DELIVER);
					} else {
						this.setPhase(IDLE);
					}
				}
			}
			case PAUSED -> {
				if (this.phaseTicks >= WorldTweaksTuning.SCUTTLER_PAUSE_TICKS) {
					if (this.pauseThen == THEN_DELIVER) {
						this.tryDeliver(level);
					} else {
						this.startSinking(level);
					}
				}
			}
			case WAITING -> {
				if (this.phaseTicks % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0) {
					this.tryDeliver(level);
				}
			}
			default -> {
				if ((this.tickCount + this.getId()) % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0) {
					this.checkPickup(level);
				}
			}
		}
	}

	/** At home: takes a ready barrel, or heads off when carrying or too far from the pickup to walk. */
	private void checkPickup(ServerLevel level) {
		if (this.pickup == null || this.dropoff == null) {
			return;
		}
		if (this.isCarrying()) {
			this.startSinking(level);
			return;
		}
		double distSq = this.distanceToSqr(Vec3.atCenterOf(this.pickup));
		double reach = WorldTweaksTuning.SCUTTLER_REACH;
		if (distSq <= reach * reach) {
			if (ScuttlerStations.isPickup(level, this.pickup) && ScuttlerStations.isReady(level, this.pickup)) {
				this.takeBarrel(level, this.pickup);
				this.pause(THEN_SINK);
			}
		} else if (distSq > WorldTweaksTuning.SCUTTLER_WALK_LIMIT * WorldTweaksTuning.SCUTTLER_WALK_LIMIT) {
			this.startSinking(level);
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

	/** Sets the barrel down on the drop-off, or waits there while it's occupied. */
	private void tryDeliver(ServerLevel level) {
		if (this.dropoff == null || !ScuttlerStations.isDropoff(level, this.dropoff)) {
			if (this.phase() != WAITING) {
				this.setPhase(WAITING);
			}
			return;
		}
		BlockPos spot = ScuttlerStations.barrelSpot(this.dropoff);
		level.setBlock(spot, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), Block.UPDATE_ALL);
		if (level.getBlockEntity(spot) instanceof BarrelBlockEntity barrel) {
			barrel.applyComponentsFromItemStack(this.carried);
			barrel.setChanged();
		}
		level.gameEvent(this, GameEvent.BLOCK_PLACE, spot);
		this.playSound(SoundEvents.BARREL_OPEN, 1.0F, 0.8F);
		this.setCarried(ItemStack.EMPTY);
		this.pause(THEN_SINK);
	}

	/** Stands still a beat, then sinks or sets the barrel down. */
	private void pause(int then) {
		this.getNavigation().stop();
		this.pauseThen = then;
		this.setPhase(PAUSED);
	}

	public void startSinking(ServerLevel level) {
		this.getNavigation().stop();
		this.setPhase(SINKING);
		this.playSound(SoundEvents.SCULK_BLOCK_SPREAD, 1.0F, 0.9F);
		this.gameEvent(GameEvent.ENTITY_ACTION);
	}

	/** Fully under: into transit, toward the drop-off with a barrel, home to the pickup without. */
	private void travel(ServerLevel level) {
		BlockPos target = this.isCarrying() && this.dropoff != null ? ScuttlerStations.barrelSpot(this.dropoff) : this.pickup;
		if (target == null || !ScuttlerTransit.send(level, this, target)) {
			this.setPhase(IDLE);
		}
	}

	/** Called on the reloaded golem just before it is added back at a station. */
	public void surfacing(ServerLevel level, BlockPos station) {
		this.setPhase(SURFACING);
		this.lookAt(EntityAnchorArgument.Anchor.FEET, Vec3.atCenterOf(station));
		this.yBodyRot = this.getYRot();
		this.yHeadRot = this.getYRot();
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.NEUTRAL, 1.0F, 1.0F);
		level.gameEvent(null, GameEvent.ENTITY_PLACE, this.blockPosition());
	}

	private void groundEffects(ServerLevel level, int count) {
		double x = this.getX();
		double y = this.getY() + 0.1;
		double z = this.getZ();
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, SCULK), x, y, z, count, 0.35, 0.05, 0.35, 0.1);
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, x, y, z, 2, 0.4, 0.05, 0.4, 0.01);
		if (this.phaseTicks % 9 == 0) {
			level.sendParticles(ParticleTypes.SCULK_SOUL, x, y + 0.2, z, 1, 0.2, 0.0, 0.2, 0.02);
			this.playSound(SoundEvents.SCULK_BLOCK_SPREAD, 0.6F, 0.8F + this.random.nextFloat() * 0.4F);
		}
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
		return this.phase() == IDLE && super.isPushable();
	}

	// --- Sounds ---

	@Override
	protected void playStepSound(BlockPos pos, BlockState blockState) {
		this.playSound(SoundEvents.SCULK_BLOCK_STEP, 0.3F, 1.2F);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.SCULK_BLOCK_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SCULK_BLOCK_BREAK;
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

	/** Holds still while sinking, surfacing or waiting at the drop-off. */
	private class HoldStillGoal extends Goal {
		HoldStillGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return ScuttlerGolem.this.phase() != IDLE;
		}

		@Override
		public void start() {
			ScuttlerGolem.this.getNavigation().stop();
		}
	}

	/** With a route, walks back beside its pickup. */
	private class GoToPickupGoal extends Goal {
		private int repath;

		GoToPickupGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			ScuttlerGolem golem = ScuttlerGolem.this;
			return golem.pickup != null && golem.phase() == IDLE
					&& golem.distanceToSqr(Vec3.atCenterOf(golem.pickup)) > WorldTweaksTuning.SCUTTLER_REACH * WorldTweaksTuning.SCUTTLER_REACH;
		}

		@Override
		public void start() {
			this.repath = 0;
		}

		@Override
		public void tick() {
			ScuttlerGolem golem = ScuttlerGolem.this;
			if (golem.pickup != null && --this.repath <= 0) {
				this.repath = 20;
				BlockPos spot = ScuttlerStations.standSpot(golem.level(), golem.pickup);
				golem.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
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
		output.putInt("phase", this.phase());
		output.putInt("phase_ticks", this.phaseTicks);
		output.putInt("pause_then", this.pauseThen);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.pickup = input.read("pickup", BlockPos.CODEC).orElse(null);
		this.dropoff = input.read("dropoff", BlockPos.CODEC).orElse(null);
		this.setCarried(input.read("carried", ItemStack.CODEC).orElse(ItemStack.EMPTY));
		int phase = input.getIntOr("phase", IDLE);
		this.entityData.set(DATA_PHASE, phase >= IDLE && phase <= PAUSED ? phase : IDLE);
		this.pauseThen = input.getIntOr("pause_then", THEN_SINK);
		this.phaseTicks = input.getIntOr("phase_ticks", 0);
	}
}
