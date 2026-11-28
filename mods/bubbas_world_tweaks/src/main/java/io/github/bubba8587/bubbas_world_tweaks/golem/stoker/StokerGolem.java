// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.stoker;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerWork.Step;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerWork.Task;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Stoker Golem: cooks everything cookable from the chests near it in the furnaces, smokers and blast furnaces near it. */
public class StokerGolem extends AbstractGolem implements ContainerUser {
	private static final EntityDataAccessor<Boolean> DATA_LIT = SynchedEntityData.defineId(StokerGolem.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(StokerGolem.class, EntityDataSerializers.BYTE);
	/** {@link #action()} values. */
	public static final byte ACTION_NONE = 0;
	public static final byte ACTION_STOKING = 1;
	public static final byte ACTION_RUMMAGING = 2;
	/** How close it must be to a chest or furnace to work it (vanilla's transport reach once a path is done). */
	private static final double REACH = 1.0;
	private static final int REPATH_TICKS = 20;
	/** Per-tick step of the client's pose and glow blends. */
	private static final float BLEND_STEP = 0.15F;

	private @Nullable Task task;
	private int tripTicks;
	private int workTicks;
	private int repath;
	private long nextLook;
	private @Nullable Item lastInput;
	private long litUntil;
	private final Map<BlockPos, Long> unreachable = new HashMap<>();
	private @Nullable BlockPos openedPos;
	private @Nullable Container opened;
	private int loads;
	private int workRange = WorldTweaksTuning.STOKER_SEARCH_RADIUS;

	private float stoke;
	private float stokeO;
	private float rummage;
	private float rummageO;
	private float glow;
	private float glowO;

	public StokerGolem(EntityType<? extends StokerGolem> type, Level level) {
		super(type, level);
		this.getNavigation().setRequiredPathLength(48.0F);
		this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
		this.setPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR, 8.0F);
		this.setPathfindingMalus(PathType.FIRE, 0.0F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.2F).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_LIT, false);
		builder.define(DATA_ACTION, ACTION_NONE);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new StokeGoal());
		this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	// --- State ---

	/** Worked a furnace recently: its belly glows. */
	public boolean isLit() {
		return this.entityData.get(DATA_LIT);
	}

	/** {@link #ACTION_NONE}, {@link #ACTION_STOKING} (at a furnace) or {@link #ACTION_RUMMAGING} (at a chest). */
	public byte action() {
		return this.entityData.get(DATA_ACTION);
	}

	public @Nullable Task task() {
		return this.task;
	}

	/** The cooking input it loaded last; the next load prefers a different one. */
	public @Nullable Item lastInput() {
		return this.lastInput;
	}

	/** How far across it looks for chests and furnaces. */
	public int workRange() {
		return this.workRange;
	}

	/** Narrows its search (tests, so neighbouring test setups don't share golems). */
	public void setWorkRange(int range) {
		this.workRange = range;
	}

	/** Furnace loads (input or fuel) so far. */
	public int loads() {
		return this.loads;
	}

	/** Client: stoking pose blend (0-1). */
	public float stoking(float partialTicks) {
		return this.stokeO + (this.stoke - this.stokeO) * partialTicks;
	}

	/** Client: rummaging pose blend (0-1). */
	public float rummaging(float partialTicks) {
		return this.rummageO + (this.rummage - this.rummageO) * partialTicks;
	}

	/** Client: belly glow blend (0-1). */
	public float glow(float partialTicks) {
		return this.glowO + (this.glow - this.glowO) * partialTicks;
	}

	/** Lights it as if it just worked a furnace (tests and screenshots). */
	public void kindle(ServerLevel level) {
		this.litUntil = level.getGameTime() + WorldTweaksTuning.STOKER_LIT_TICKS;
		this.entityData.set(DATA_LIT, true);
	}

	/** Holds this action pose (tests and screenshots, with no AI). */
	public void showAction(byte action) {
		this.entityData.set(DATA_ACTION, action);
	}

	// --- Ticking ---

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			this.stokeO = this.stoke;
			this.rummageO = this.rummage;
			this.glowO = this.glow;
			byte action = this.action();
			this.stoke = approach(this.stoke, action == ACTION_STOKING);
			this.rummage = approach(this.rummage, action == ACTION_RUMMAGING);
			this.glow = approach(this.glow, this.isLit());
			if (this.isLit() && this.random.nextInt(12) == 0) {
				// chimney top, 22 px up, half a pixel behind the middle
				Vec3 back = Vec3.directionFromRotation(0.0F, this.yBodyRot).scale(-0.03);
				this.level().addParticle(ParticleTypes.SMOKE, this.getX() + back.x, this.getY() + 1.4, this.getZ() + back.z, 0.0, 0.04, 0.0);
			}
		} else if (this.level() instanceof ServerLevel level && this.isAlive()) {
			if (!this.hasHome()) {
				this.setHomeTo(this.blockPosition(), WorldTweaksTuning.STOKER_HOME_RADIUS);
			}
			boolean lit = level.getGameTime() < this.litUntil;
			if (lit != this.isLit()) {
				this.entityData.set(DATA_LIT, lit);
			}
		}
	}

	private static float approach(float value, boolean on) {
		return on ? Math.min(1.0F, value + BLEND_STEP) : Math.max(0.0F, value - BLEND_STEP);
	}

	// --- Work ---

	private boolean unreachable(ServerLevel level, BlockPos pos) {
		Long until = this.unreachable.get(pos);
		return until != null && until > level.getGameTime();
	}

	private void markUnreachable(ServerLevel level, BlockPos pos) {
		this.unreachable.values().removeIf(until -> until <= level.getGameTime());
		this.unreachable.put(pos.immutable(), level.getGameTime() + WorldTweaksTuning.STOKER_UNREACHABLE_TICKS);
	}

	/** Looks for its next trip (after a finished one, or once the cooldown is up). */
	public boolean planWork(ServerLevel level) {
		StokerWork.Site site = StokerWork.scan(level, this, pos -> this.unreachable(level, pos));
		this.setTask(StokerWork.plan(level, this, site));
		if (this.task == null) {
			this.nextLook = level.getGameTime()
					+ (site.anyBurning() ? WorldTweaksTuning.STOKER_BUSY_COOLDOWN : WorldTweaksTuning.STOKER_IDLE_COOLDOWN);
		}
		return this.task != null;
	}

	private void setTask(@Nullable Task task) {
		this.task = task;
		this.tripTicks = 0;
		this.workTicks = 0;
		this.repath = 0;
	}

	private boolean inReach(BlockPos pos, Vec3 at) {
		AABB box = this.getBoundingBox().move(at.subtract(this.position()));
		return new AABB(pos).inflate(REACH, 0.5, REACH).intersects(box);
	}

	/** One tick of the current trip: walk there, work a moment, move the items. */
	private void tickTask(ServerLevel level) {
		Task task = this.task;
		if (task == null) {
			return;
		}
		if (++this.tripTicks > WorldTweaksTuning.STOKER_TRIP_TICKS) {
			this.markUnreachable(level, task.pos());
			this.endWork();
			this.setTask(null);
			return;
		}
		if (!this.inReach(task.pos(), this.position())) {
			if (this.workTicks > 0) {
				this.endWork();
				this.workTicks = 0;
			}
			if (!this.onGround() && !this.isInLiquid()) {
				return;
			}
			if (--this.repath <= 0) {
				this.repath = REPATH_TICKS;
				Path path = this.getNavigation().createPath(task.pos(), 1);
				Node end = path == null ? null : path.getEndNode();
				if (end == null || !path.canReach() && !this.inReach(task.pos(), Vec3.atBottomCenterOf(end.asBlockPos()))) {
					this.markUnreachable(level, task.pos());
					this.setTask(null);
					return;
				}
				this.getNavigation().moveTo(path, 1.0);
			}
			return;
		}
		this.getNavigation().stop();
		this.getLookControl().setLookAt(Vec3.atCenterOf(task.pos()));
		if (this.workTicks++ == 0) {
			this.startWork(level, task);
		}
		if (this.workTicks >= WorldTweaksTuning.STOKER_WORK_TICKS) {
			this.endWork();
			this.finish(level, task);
		}
	}

	private void startWork(ServerLevel level, Task task) {
		this.entityData.set(DATA_ACTION, task.step().atFurnace ? ACTION_STOKING : ACTION_RUMMAGING);
		if (!task.step().atFurnace) {
			StokerWork.Chest chest = this.chestAt(level, task.pos());
			if (chest != null) {
				chest.container().startOpen(this);
				this.opened = chest.container();
				this.openedPos = task.pos();
			}
		}
	}

	private void endWork() {
		this.entityData.set(DATA_ACTION, ACTION_NONE);
		if (this.opened != null && this.opened.getEntitiesWithContainerOpen().contains(this)) {
			this.opened.stopOpen(this);
		}
		this.opened = null;
		this.openedPos = null;
	}

	private StokerWork.@Nullable Chest chestAt(ServerLevel level, BlockPos pos) {
		TransportItemsBetweenContainers.TransportItemTarget target = TransportItemsBetweenContainers.TransportItemTarget.tryCreatePossibleTarget(pos, level);
		return target == null || !(target.state().getBlock() instanceof ChestBlock) ? null : new StokerWork.Chest(pos, target.container());
	}

	private StokerWork.@Nullable Furnace furnaceAt(ServerLevel level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace
				? new StokerWork.Furnace(pos, furnace, StokerCooking.typeOf(furnace)) : null;
	}

	/** The end of a trip: items move, and the next trip is planned at once. */
	private void finish(ServerLevel level, Task task) {
		ItemStack held = this.getMainHandItem();
		Task next = null;
		boolean replan = true;
		switch (task.step()) {
			case TAKE_INPUT, TAKE_FUEL -> {
				StokerWork.Chest chest = this.chestAt(level, task.pos());
				ItemStack taken = chest == null || !held.isEmpty() ? ItemStack.EMPTY
						: StokerWork.take(chest.container(), task.slot(), task.item(), task.count());
				if (!taken.isEmpty()) {
					this.hold(taken);
					this.playSound(SoundEvents.COPPER_GOLEM_ITEM_GET);
					if (task.then() != null) {
						next = new Task(task.step() == Step.TAKE_INPUT ? Step.LOAD : Step.FUEL, task.then(),
								task.step() == Step.TAKE_INPUT ? StokerWork.SLOT_INPUT : StokerWork.SLOT_FUEL, taken.getItem(), taken.getCount(), null);
						replan = false;
					}
				}
			}
			case TAKE_OUTPUT -> {
				StokerWork.Furnace furnace = this.furnaceAt(level, task.pos());
				if (furnace != null && held.isEmpty()) {
					ItemStack taken = StokerWork.take(furnace.entity(), task.slot(), task.item(), task.count());
					if (!taken.isEmpty()) {
						this.hold(taken);
						this.kindle(level);
						this.settleAt(task.pos());
						this.playSound(SoundEvents.COPPER_GOLEM_ITEM_GET);
						next = StokerWork.store(StokerWork.scan(level, this, pos -> this.unreachable(level, pos)), taken);
						replan = next == null;
					}
				}
			}
			case LOAD, FUEL -> {
				StokerWork.Furnace furnace = this.furnaceAt(level, task.pos());
				if (furnace != null && !held.isEmpty()) {
					int before = held.getCount();
					boolean fits = task.step() == Step.LOAD ? StokerCooking.cooksIn(level, furnace.type(), held) : StokerCooking.fuel(level, held);
					ItemStack left = fits ? StokerWork.putInto(furnace.entity(), task.slot(), held) : held;
					if (left.getCount() < before) {
						if (task.step() == Step.LOAD) {
							this.lastInput = held.getItem();
						}
						this.loads++;
						this.kindle(level);
						this.settleAt(task.pos());
						level.playSound(null, task.pos(), SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F);
						level.sendParticles(ParticleTypes.FLAME, task.pos().getX() + 0.5, task.pos().getY() + 0.6, task.pos().getZ() + 0.5, 4, 0.25,
								0.15, 0.25, 0.01);
					}
					this.hold(left);
				}
			}
			case STORE -> {
				StokerWork.Chest chest = this.chestAt(level, task.pos());
				if (chest != null && !held.isEmpty()) {
					int before = held.getCount();
					ItemStack left = StokerWork.store(chest.container(), held);
					if (left.getCount() < before) {
						this.playSound(SoundEvents.COPPER_GOLEM_ITEM_DROP);
					}
					this.hold(left);
				}
			}
		}
		this.setTask(next);
		if (replan) {
			this.planWork(level);
		}
	}

	/** Its home moves to the furnace it just worked, unless leashed. */
	private void settleAt(BlockPos furnace) {
		if (!this.isLeashed()) {
			this.setHomeTo(furnace.immutable(), WorldTweaksTuning.STOKER_HOME_RADIUS);
		}
	}

	private void hold(ItemStack stack) {
		this.setItemSlot(EquipmentSlot.MAINHAND, stack.isEmpty() ? ItemStack.EMPTY : stack);
		if (!stack.isEmpty()) {
			this.setGuaranteedDrop(EquipmentSlot.MAINHAND);
		}
	}

	// --- Containers ---

	@Override
	public boolean hasContainerOpen(ContainerOpenersCounter container, BlockPos blockPos) {
		if (this.openedPos == null) {
			return false;
		}
		BlockState state = this.level().getBlockState(this.openedPos);
		return this.openedPos.equals(blockPos) || state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
				&& ChestBlock.getConnectedBlockPos(this.openedPos, state).equals(blockPos);
	}

	@Override
	public double getContainerInteractionRange() {
		return 3.0;
	}

	@Override
	public void remove(Entity.RemovalReason reason) {
		this.endWork();
		super.remove(reason);
	}

	// --- Sounds ---

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.IRON_GOLEM_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(SoundEvents.BASALT_STEP, 0.6F, 0.9F);
	}

	// --- Goals ---

	/** Trips between its chests and furnaces, planned when it's free and its look cooldown is up. */
	private class StokeGoal extends Goal {
		StokeGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			StokerGolem golem = StokerGolem.this;
			if (!(golem.level() instanceof ServerLevel level) || golem.isLeashed() || golem.isPassenger()) {
				return false;
			}
			if (golem.task != null) {
				return true;
			}
			return level.getGameTime() >= golem.nextLook && golem.planWork(level);
		}

		@Override
		public boolean canContinueToUse() {
			return StokerGolem.this.task != null && !StokerGolem.this.isLeashed();
		}

		@Override
		public void tick() {
			if (StokerGolem.this.level() instanceof ServerLevel level) {
				StokerGolem.this.tickTask(level);
			}
		}

		@Override
		public void stop() {
			StokerGolem.this.endWork();
			StokerGolem.this.getNavigation().stop();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}
	}
}
