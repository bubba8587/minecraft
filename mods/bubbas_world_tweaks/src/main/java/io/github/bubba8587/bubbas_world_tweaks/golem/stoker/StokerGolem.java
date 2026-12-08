// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.stoker;

import java.util.EnumSet;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerWork.Task;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerWork.Transfer;
import io.github.bubba8587.bubbas_world_tweaks.shared.ai.Attempts;
import io.github.bubba8587.bubbas_world_tweaks.shared.ai.Phases;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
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
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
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
	/** The mind's states (specs/world-tweaks/stoker-golem.md "Mind"). */
	public enum State { IDLE, GOING, WORKING, GIVING_UP, STARTLED, HELD }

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

	private final Phases<State> mind = Phases.of("stoker", State.class)
			.openEnded(State.IDLE, "no trip: strolls by its home until it looks for work again")
			.limit(State.GOING, WorldTweaksTuning.STOKER_TRIP_TICKS, State.IDLE)
			.limit(State.WORKING, 2 * WorldTweaksTuning.STOKER_WORK_TICKS, State.IDLE)
			.limit(State.GIVING_UP, WorldTweaksTuning.STOKER_GIVE_UP_TICKS, State.IDLE)
			.limit(State.STARTLED, WorldTweaksTuning.GOLEM_STARTLED_TICKS, State.IDLE)
			.openEnded(State.HELD, "on a lead or riding: a player is moving it")
			.beat(State.GIVING_UP, WorldTweaksTuning.STOKER_GIVE_UP_TICKS)
			.beat(State.STARTLED, WorldTweaksTuning.GOLEM_STARTLE_BEAT_TICKS)
			.start(State.IDLE);
	private @Nullable Task task;
	private int repath;
	private long nextLook;
	private @Nullable Item lastInput;
	private long litUntil;
	private final Attempts<BlockPos> unreachable = new Attempts<>(WorldTweaksTuning.STOKER_PATH_TRIES, WorldTweaksTuning.STOKER_UNREACHABLE_TICKS);
	private @Nullable BlockPos lookAt;
	private @Nullable Entity startledBy;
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
		if (!level.isClientSide()) {
			this.mind.track(this);
		}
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
		this.goalSelector.addGoal(1, new StartledGoal());
		this.goalSelector.addGoal(2, new StokeGoal());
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

	public State state() {
		return this.mind.state();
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
			this.tickMind(level);
		}
	}

	private static float approach(float value, boolean on) {
		return on ? Math.min(1.0F, value + BLEND_STEP) : Math.max(0.0F, value - BLEND_STEP);
	}

	// --- Mind ---

	private boolean held() {
		return this.isLeashed() || this.isPassenger();
	}

	private void tickMind(ServerLevel level) {
		State before = this.mind.state();
		this.mind.tick();
		if (!this.mind.is(before)) {
			this.timedOut(level, before);
		}
		State state = this.mind.state();
		if (this.held() && state != State.HELD && state != State.STARTLED) {
			this.dropTrip();
			this.mind.go(State.HELD, this.isLeashed() ? "leashed" : "riding");
			return;
		}
		switch (state) {
			case IDLE -> {
				if (!this.mind.settling() && level.getGameTime() >= this.nextLook && this.planWork(level)) {
					this.mind.go(State.GOING, "trip: " + this.task.transfer());
				}
			}
			case GOING, WORKING -> this.tickTrip(level);
			case GIVING_UP -> {
				this.getNavigation().stop();
				if (this.lookAt != null) {
					this.getLookControl().setLookAt(Vec3.atCenterOf(this.lookAt));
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
					this.nextLook = level.getGameTime();
					this.mind.go(State.IDLE, "let go");
				}
			}
		}
	}

	/** A state ran out of time (the mind is already in IDLE): a trip that took too long skips its target; then it looks again at once. */
	private void timedOut(ServerLevel level, State from) {
		if (from == State.GOING && this.task != null) {
			this.unreachable.fail(this.task.pos(), level.getGameTime());
			this.giveUp(level, this.task.pos(), "trip took too long");
			return;
		}
		this.dropTrip();
		this.nextLook = level.getGameTime();
	}

	/** Stops the trip where it is: lids shut, path dropped; what it holds it keeps, and the next plan routes it. */
	private void dropTrip() {
		this.endWork();
		this.getNavigation().stop();
		this.task = null;
	}

	/** It can't do this trip: it stops, looks at the spot a moment with a shrug, then plans again. */
	private void giveUp(ServerLevel level, BlockPos at, String reason) {
		this.dropTrip();
		this.lookAt = at;
		this.nextLook = level.getGameTime();
		this.playSound(SoundEvents.COPPER_GOLEM_ITEM_NO_GET);
		this.mind.go(State.GIVING_UP, reason);
	}

	/** Looks for its next trip (after a finished one, or once the cooldown is up). */
	public boolean planWork(ServerLevel level) {
		long now = level.getGameTime();
		StokerWork.Site site = StokerWork.scan(level, this, pos -> this.unreachable.skipped(pos, now));
		this.setTask(StokerWork.plan(level, this, site));
		if (this.task == null) {
			this.nextLook = now + (site.anyBurning() ? WorldTweaksTuning.STOKER_BUSY_COOLDOWN : WorldTweaksTuning.STOKER_IDLE_COOLDOWN);
		}
		return this.task != null;
	}

	private void setTask(@Nullable Task task) {
		this.task = task;
		this.repath = 0;
	}

	private boolean inReach(BlockPos pos, Vec3 at) {
		AABB box = this.getBoundingBox().move(at.subtract(this.position()));
		return new AABB(pos).inflate(REACH, 0.5, REACH).intersects(box);
	}

	/** The chest or furnace the trip is for is still there, loaded and unlocked (and a chest not blocked, checked every half second). */
	private boolean targetThere(ServerLevel level, Task task) {
		BlockPos pos = task.pos();
		if (!level.isLoaded(pos)) {
			return false;
		}
		BlockEntity entity = level.getBlockEntity(pos);
		if (entity instanceof BaseContainerBlockEntity base && base.isLocked()) {
			return false;
		}
		if (task.transfer().atFurnace) {
			return entity instanceof AbstractFurnaceBlockEntity;
		}
		return entity instanceof ChestBlockEntity && (this.mind.ticksIn() % 10 != 0 || !ChestBlock.isChestBlockedAt(level, pos));
	}

	/** One tick of the current trip: check its target, walk there, work a moment, move the items. */
	private void tickTrip(ServerLevel level) {
		Task task = this.task;
		if (task == null) {
			this.mind.go(State.IDLE, "no trip");
			return;
		}
		if (!this.targetThere(level, task)) {
			this.giveUp(level, task.pos(), (task.transfer().atFurnace ? "furnace" : "chest") + " gone");
			return;
		}
		if (!this.inReach(task.pos(), this.position())) {
			if (this.mind.is(State.WORKING)) {
				this.endWork();
				this.mind.go(State.GOING, "out of reach");
			}
			if (!this.onGround() && !this.isInLiquid()) {
				return;
			}
			if (--this.repath <= 0) {
				this.repath = REPATH_TICKS;
				Path path = this.getNavigation().createPath(task.pos(), 1);
				Node end = path == null ? null : path.getEndNode();
				if (end == null || !path.canReach() && !this.inReach(task.pos(), Vec3.atBottomCenterOf(end.asBlockPos()))) {
					if (this.unreachable.fail(task.pos(), level.getGameTime())) {
						this.giveUp(level, task.pos(), "can't reach it");
					}
					return;
				}
				this.getNavigation().moveTo(path, 1.0);
			}
			return;
		}
		this.getNavigation().stop();
		this.getLookControl().setLookAt(Vec3.atCenterOf(task.pos()));
		if (this.mind.is(State.GOING)) {
			this.unreachable.succeed();
			this.mind.go(State.WORKING, "at the " + (task.transfer().atFurnace ? "furnace" : "chest"));
			this.startWork(level, task);
			return;
		}
		if (this.mind.ticksIn() >= WorldTweaksTuning.STOKER_WORK_TICKS) {
			this.endWork();
			this.finish(level, task);
		}
	}

	private void startWork(ServerLevel level, Task task) {
		this.entityData.set(DATA_ACTION, task.transfer().atFurnace ? ACTION_STOKING : ACTION_RUMMAGING);
		if (!task.transfer().atFurnace) {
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
		switch (task.transfer()) {
			case TAKE_INPUT, TAKE_FUEL -> {
				StokerWork.Chest chest = this.chestAt(level, task.pos());
				ItemStack taken = chest == null || !held.isEmpty() ? ItemStack.EMPTY
						: StokerWork.take(chest.container(), task.slot(), task.item(), task.count());
				if (!taken.isEmpty()) {
					this.hold(taken);
					this.playSound(SoundEvents.COPPER_GOLEM_ITEM_GET);
					if (task.then() != null) {
						next = new Task(task.transfer() == Transfer.TAKE_INPUT ? Transfer.LOAD : Transfer.FUEL, task.then(),
								task.transfer() == Transfer.TAKE_INPUT ? StokerWork.SLOT_INPUT : StokerWork.SLOT_FUEL, taken.getItem(), taken.getCount(), null);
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
						long now = level.getGameTime();
						next = StokerWork.store(StokerWork.scan(level, this, pos -> this.unreachable.skipped(pos, now)), taken);
						replan = next == null;
					}
				}
			}
			case LOAD, FUEL -> {
				StokerWork.Furnace furnace = this.furnaceAt(level, task.pos());
				if (furnace != null && !held.isEmpty()) {
					int before = held.getCount();
					boolean fits = task.transfer() == Transfer.LOAD ? StokerCooking.cooksIn(level, furnace.type(), held) : StokerCooking.fuel(level, held);
					ItemStack left = fits ? StokerWork.putInto(furnace.entity(), task.slot(), held) : held;
					if (left.getCount() < before) {
						if (task.transfer() == Transfer.LOAD) {
							this.lastInput = held.getItem();
						}
						this.loads++;
						io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.awardNear(level, this.position(),
								io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning.ADVANCEMENT_WITNESS_RADIUS, "stoker_loaded");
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
		if (this.task != null) {
			this.mind.go(State.GOING, "trip: " + this.task.transfer());
		} else {
			this.mind.go(State.IDLE, "done");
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

	// --- Being hit ---

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive() && source.is(DamageTypeTags.PANIC_CAUSES)) {
			this.dropTrip();
			this.startledBy = source.getEntity();
			this.mind.go(State.STARTLED, "hit");
		}
		return hurt;
	}

	// --- Containers ---

	@Override
	public boolean hasContainerOpen(ContainerOpenersCounter container, BlockPos blockPos) {
		if (this.openedPos == null || !this.level().isLoaded(this.openedPos)) {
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

	/** Startled, after its beat: vanilla's panic run. */
	private class StartledGoal extends PanicGoal {
		StartledGoal() {
			super(StokerGolem.this, WorldTweaksTuning.GOLEM_PANIC_SPEED);
		}

		@Override
		public boolean canUse() {
			return StokerGolem.this.mind.is(State.STARTLED) && !StokerGolem.this.mind.settling() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return StokerGolem.this.mind.is(State.STARTLED) && super.canContinueToUse();
		}
	}

	/** Holds the body for the mind during a trip (walking, working, giving up), so strolling doesn't pull it away. */
	private class StokeGoal extends Goal {
		StokeGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			State state = StokerGolem.this.mind.state();
			return state == State.GOING || state == State.WORKING || state == State.GIVING_UP;
		}
	}
}
