// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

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
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Scuttler Golem: carries a whole barrel from its pickup to its drop-off, travelling underground. */
public class ScuttlerGolem extends AbstractGolem {
	public static final int IDLE = 0;
	public static final int SINKING = 1;
	public static final int SURFACING = 2;
	public static final int WAITING = 3;
	public static final int PAUSED = 4;
	public static final int GOING = 5;
	/** What it does next, after a pause or a walk, or what it retries while waiting. */
	private static final int NEXT_SINK = 0;
	private static final int NEXT_DELIVER = 1;
	private static final int NEXT_GO_SINK = 2;
	private static final int NEXT_GO_STATION = 3;
	private static final int NEXT_IDLE = 4;
	private static final int NEXT_PUT_BACK = 5;
	/** Gives up a walk after this long, or after this many paths that don't get there. */
	private static final int WALK_TICKS = 400;
	private static final int WALK_FAILS = 4;
	/** A patch it couldn't reach is skipped this long. */
	private static final int BAD_PATCH_TICKS = 1200;
	/** Steps toward a patch's middle once on it: close enough (squared), or this many ticks at most. */
	private static final double CENTRED_SQ = 0.04;
	private static final int CENTRE_TICKS = 20;

	private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> DATA_PHASE_START = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Boolean> DATA_CARRYING = SynchedEntityData.defineId(ScuttlerGolem.class, EntityDataSerializers.BOOLEAN);
	private static final BlockState SCULK = Blocks.SCULK.defaultBlockState();

	private @Nullable BlockPos pickup;
	private @Nullable BlockPos dropoff;
	private ItemStack carried = ItemStack.EMPTY;
	private int phaseTicks;
	private int next = NEXT_GO_SINK;
	/** The patch it is walking to (its corner sculk), or null while walking to a station. */
	private @Nullable BlockPos patch;
	/** Bringing the barrel back to the pickup after the drop-off stayed blocked. */
	private boolean returning;
	private int walkFails;
	private int centring;
	private final Map<BlockPos, Long> badPatches = new HashMap<>();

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
		this.badPatches.clear();
		int phase = this.phase();
		if (phase == PAUSED || phase == GOING || phase == WAITING) {
			this.getNavigation().stop();
			this.setPhase(IDLE);
		}
		return true;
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
					this.pause(this.next);
				}
			}
			case PAUSED -> {
				if (this.phaseTicks >= WorldTweaksTuning.SCUTTLER_PAUSE_TICKS) {
					this.act(level, this.next);
				}
			}
			case GOING -> this.tickWalk(level);
			case WAITING -> {
				if (this.phaseTicks % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0) {
					if (this.next == NEXT_DELIVER && this.phaseTicks >= WorldTweaksTuning.SCUTTLER_RETURN_TICKS) {
						this.returning = true;
						this.pause(NEXT_GO_SINK);
					} else if (this.next == NEXT_PUT_BACK && this.dropoffFree(level)) {
						this.returning = false;
						this.pause(NEXT_GO_SINK);
					} else {
						this.act(level, this.next);
					}
				}
			}
			default -> {
				if ((this.tickCount + this.getId()) % WorldTweaksTuning.SCUTTLER_CHECK_TICKS == 0) {
					this.checkPickup(level);
				}
			}
		}
	}

	/** Where it is heading: the drop-off with a barrel, the pickup without or when bringing the barrel back. */
	private @Nullable BlockPos destination() {
		return this.isCarrying() && !this.returning ? this.dropoff : this.pickup;
	}

	/** Where it sets off from: the other end. */
	private @Nullable BlockPos origin() {
		return this.isCarrying() && !this.returning ? this.pickup : this.dropoff;
	}

	/** The drop-off is ready for a barrel, or too far away to tell (unloaded). */
	private boolean dropoffFree(ServerLevel level) {
		return this.dropoff != null && (!level.isLoaded(this.dropoff) || ScuttlerStations.isDropoff(level, this.dropoff));
	}

	/** The nearest usable patch by a station, skipping patches it recently failed to reach. */
	private @Nullable BlockPos patchNear(ServerLevel level, @Nullable BlockPos station) {
		if (station == null || this.pickup == null || this.dropoff == null) {
			return null;
		}
		long now = level.getGameTime();
		this.badPatches.values().removeIf(until -> until <= now);
		return ScuttlerStations.patchNear(level, station, this.pickup, this.dropoff, this.badPatches::containsKey);
	}

	/** Where it comes up at the end of a trip: a clear patch by its destination, or null to stay under a while longer. */
	public @Nullable BlockPos arrivalPatch(ServerLevel level) {
		return this.patchNear(level, this.destination());
	}

	/** One step of the job: walk to a patch, sink, walk to its station, or set the barrel down. */
	private void act(ServerLevel level, int what) {
		if (this.pickup == null || this.dropoff == null) {
			this.setPhase(IDLE);
			return;
		}
		switch (what) {
			case NEXT_GO_SINK -> {
				BlockPos found = this.patchNear(level, this.origin());
				if (found == null) {
					this.waitFor(NEXT_GO_SINK);
				} else {
					this.walkTo(found, NEXT_SINK);
				}
			}
			case NEXT_SINK -> {
				if (this.patch == null || !this.onPatch(this.patch) || !ScuttlerStations.isPatch(level, this.patch, this.pickup, this.dropoff)) {
					this.act(level, NEXT_GO_SINK);
				} else if (this.patchNear(level, this.destination()) == null) {
					this.waitFor(NEXT_SINK);
				} else {
					this.startSinking(level);
				}
			}
			case NEXT_GO_STATION -> this.walkTo(null, !this.isCarrying() ? NEXT_IDLE : this.returning ? NEXT_PUT_BACK : NEXT_DELIVER);
			case NEXT_DELIVER -> this.tryDeliver(level);
			case NEXT_PUT_BACK -> this.tryPutBack(level);
			default -> this.setPhase(IDLE);
		}
	}

	private void waitFor(int what) {
		this.next = what;
		if (this.phase() != WAITING) {
			this.getNavigation().stop();
			this.setPhase(WAITING);
		}
	}

	/** Walks onto a patch, or within reach of its destination station when {@code to} is null; then pauses and does {@code then}. */
	private void walkTo(@Nullable BlockPos to, int then) {
		this.patch = to;
		this.next = then;
		this.walkFails = 0;
		this.getNavigation().stop();
		this.setPhase(GOING);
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
				this.pause(this.next);
				return;
			}
		} else if (this.atStation()) {
			this.pause(this.next);
			return;
		}
		if (this.phaseTicks > WALK_TICKS) {
			this.giveUpWalk(level);
			return;
		}
		if (this.phaseTicks == 1 || this.getNavigation().isDone() && this.phaseTicks % 10 == 0 || this.phaseTicks % 40 == 0) {
			Path path = this.patch != null ? this.getNavigation().createPath(patchCells(this.patch), 0) : this.pathToStation(level);
			if (path == null || !path.canReach()) {
				if (++this.walkFails >= WALK_FAILS) {
					this.giveUpWalk(level);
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

	private @Nullable Path pathToStation(ServerLevel level) {
		BlockPos spot = this.stationSpot();
		if (spot == null) {
			return null;
		}
		Set<BlockPos> spots = ScuttlerStations.standSpots(level, spot);
		return spots.isEmpty() ? null : this.getNavigation().createPath(spots, 0);
	}

	/** Couldn't get there: skip that patch a while and look again, or wait at the station walk and retry. */
	private void giveUpWalk(ServerLevel level) {
		this.getNavigation().stop();
		if (this.patch != null) {
			this.badPatches.put(this.patch, level.getGameTime() + BAD_PATCH_TICKS);
			this.patch = null;
			this.waitFor(NEXT_GO_SINK);
		} else if (this.isCarrying()) {
			this.waitFor(NEXT_GO_STATION);
		} else {
			this.setPhase(IDLE);
		}
	}

	/** At home: takes a ready barrel; carrying already, heads for a patch. */
	private void checkPickup(ServerLevel level) {
		if (this.pickup == null || this.dropoff == null) {
			return;
		}
		if (this.isCarrying()) {
			this.act(level, NEXT_GO_SINK);
			return;
		}
		double distSq = this.distanceToSqr(Vec3.atCenterOf(this.pickup));
		double reach = WorldTweaksTuning.SCUTTLER_REACH;
		if (distSq <= reach * reach && ScuttlerStations.isPickup(level, this.pickup) && ScuttlerStations.isReady(level, this.pickup)
				&& this.dropoffFree(level)) {
			this.takeBarrel(level, this.pickup);
			this.pause(NEXT_GO_SINK);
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

	/** Sets the barrel down on the drop-off; waits while it is occupied, steps aside if it stands in the way. */
	private void tryDeliver(ServerLevel level) {
		if (this.dropoff == null || !ScuttlerStations.isDropoff(level, this.dropoff)) {
			this.waitFor(NEXT_DELIVER);
			return;
		}
		if (!this.atStation()) {
			this.act(level, NEXT_GO_STATION);
			return;
		}
		if (!this.setDown(level, ScuttlerStations.barrelSpot(this.dropoff))) {
			this.waitFor(NEXT_DELIVER);
			return;
		}
		this.pause(NEXT_GO_SINK);
	}

	/** Back at the pickup with the barrel: sets it back on its sculk, or waits while the spot is taken (or the drop-off frees up). */
	private void tryPutBack(ServerLevel level) {
		if (this.pickup == null || !level.getBlockState(this.pickup).isAir() || !level.getBlockState(this.pickup.below()).is(Blocks.SCULK)) {
			this.waitFor(NEXT_PUT_BACK);
			return;
		}
		if (!this.atStation()) {
			this.act(level, NEXT_GO_STATION);
			return;
		}
		if (!this.setDown(level, this.pickup)) {
			this.waitFor(NEXT_PUT_BACK);
			return;
		}
		this.returning = false;
		this.pause(NEXT_IDLE);
	}

	private boolean setDown(ServerLevel level, BlockPos spot) {
		level.setBlock(spot, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), Block.UPDATE_ALL);
		if (!(level.getBlockEntity(spot) instanceof BarrelBlockEntity barrel)) {
			return false;
		}
		barrel.applyComponentsFromItemStack(this.carried);
		barrel.setChanged();
		level.gameEvent(this, GameEvent.BLOCK_PLACE, spot);
		this.playSound(SoundEvents.BARREL_OPEN, 1.0F, 0.8F);
		this.setCarried(ItemStack.EMPTY);
		return true;
	}

	/** Stands still a beat, then does {@code then}. */
	private void pause(int then) {
		this.getNavigation().stop();
		this.next = then;
		this.setPhase(PAUSED);
	}

	public void startSinking(ServerLevel level) {
		this.getNavigation().stop();
		this.setPhase(SINKING);
		this.playSound(SoundEvents.SCULK_BLOCK_SPREAD, 1.0F, 0.9F);
		this.gameEvent(GameEvent.ENTITY_ACTION);
	}

	/** Fully under: into transit to the patch by its destination; with none there any more, it comes back up where it is. */
	private void travel(ServerLevel level) {
		BlockPos target = this.arrivalPatch(level);
		if (target == null || !ScuttlerTransit.send(level, this, target)) {
			this.next = NEXT_GO_SINK;
			this.setPhase(SURFACING);
		}
	}

	/** Called on the reloaded golem just before it is added back on the patch by its destination. */
	public void surfacing(ServerLevel level) {
		this.next = NEXT_GO_STATION;
		this.patch = null;
		this.setPhase(SURFACING);
		BlockPos to = this.destination();
		if (to != null) {
			this.lookAt(EntityAnchorArgument.Anchor.FEET, Vec3.atCenterOf(to));
		}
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
			if (ScuttlerGolem.this.phase() != GOING) {
				ScuttlerGolem.this.getNavigation().stop();
			}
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
		output.putInt("next", this.next);
		output.putBoolean("returning", this.returning);
		output.storeNullable("patch", BlockPos.CODEC, this.patch);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.pickup = input.read("pickup", BlockPos.CODEC).orElse(null);
		this.dropoff = input.read("dropoff", BlockPos.CODEC).orElse(null);
		this.setCarried(input.read("carried", ItemStack.CODEC).orElse(ItemStack.EMPTY));
		int phase = input.getIntOr("phase", IDLE);
		this.entityData.set(DATA_PHASE, phase >= IDLE && phase <= GOING ? phase : IDLE);
		this.next = input.getIntOr("next", NEXT_GO_SINK);
		this.returning = input.getBooleanOr("returning", false);
		this.patch = input.read("patch", BlockPos.CODEC).orElse(null);
		this.phaseTicks = input.getIntOr("phase_ticks", 0);
	}
}
