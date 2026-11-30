// dte:C1,B15,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.bosspiglin;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Attempts;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.monster.piglin.PiglinArmPose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Boss Piglin (specs/boss-piglin.md): sits on its outpost's throne while its roster lives, stands up to fight
 * whoever hits him there and goes back to sit, then flees for the portal room and escapes through a lit portal once
 * the roster is gone. Goal-driven on an AbstractPiglin; its brain is only a memory store.
 */
public class BossPiglin extends AbstractPiglin {
	/** His mind's states (specs/boss-piglin.md "Player-action table"). */
	public enum Mind {
		SEATED, FIGHTING, RETURNING, FLEEING, WARDED
	}

	/** Vanilla's hurt-by test (HurtByTargetGoal): no creative or spectator players, no allies, not in peaceful. */
	private static final TargetingConditions FOE = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
	private static final TargetingConditions CORNERED_BY = TargetingConditions.forCombat().range(BossPiglinTuning.CORNER_RANGE).ignoreLineOfSight();
	private static final TargetingConditions FLEES_FROM = TargetingConditions.forCombat().range(BossPiglinTuning.FLEE_DISTANCE).ignoreLineOfSight();

	private static final EntityDataAccessor<Boolean> DATA_SEATED = SynchedEntityData.defineId(BossPiglin.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_FLEEING = SynchedEntityData.defineId(BossPiglin.class, EntityDataSerializers.BOOLEAN);
	/** Running away right now (from a player, for the portal, or warded off), as opposed to just being in fleeing mode. */
	private static final EntityDataAccessor<Boolean> DATA_RUNNING = SynchedEntityData.defineId(BossPiglin.class, EntityDataSerializers.BOOLEAN);
	private static final String SITE_KEY = "bubbas_reworked_mobs:outpost";
	private static final String SEAT_KEY = "bubbas_reworked_mobs:seat";
	private static final String SEAT_YAW_KEY = "bubbas_reworked_mobs:seat_yaw";
	private static final String PORTAL_KEY = "bubbas_reworked_mobs:portal";
	private static final String SEATED_KEY = "bubbas_reworked_mobs:seated";
	private static final String FLEEING_KEY = "bubbas_reworked_mobs:fleeing";

	/** Memories vanilla piglin code and warding read or write on him (anger broadcasts, hunting checks, the avoid target). */
	private static final Brain.Provider<BossPiglin> BRAIN = brainProvider();

	@SuppressWarnings("deprecation")
	private static Brain.Provider<BossPiglin> brainProvider() {
		return Brain.provider(List.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleType.ANGRY_AT, MemoryModuleType.UNIVERSAL_ANGER,
				MemoryModuleType.HUNTED_RECENTLY, MemoryModuleType.AVOID_TARGET, MemoryModuleType.WALK_TARGET, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
				MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER, MemoryModuleType.NEAREST_TARGETABLE_PLAYER_NOT_WEARING_GOLD,
				MemoryModuleType.NEAREST_VISIBLE_ADULT_PIGLINS, MemoryModuleType.NEARBY_ADULT_PIGLINS, MemoryModuleType.LOOK_TARGET),
				List.of(), body -> List.of());
	}

	private @Nullable Long siteId;
	private @Nullable Vec3 seat;
	private float seatYaw;
	private @Nullable BlockPos portal;
	private int cornerTicks;
	private int slapCooldown;
	private @Nullable Goal avoidGoal;
	private @Nullable Goal escapeGoal;
	private java.util.@Nullable Set<Goal> ownGoals;
	private final Phases<Mind> mind;
	private final Attempts<BlockPos> returnTries = new Attempts<>(BossPiglinTuning.RETURN_TRIES, BossPiglinTuning.RETURN_TICKS);
	private @Nullable LivingEntity foe;
	private int hurtSeen;
	private int unseen;
	private int rosterAbsent;
	private int returnRepath;
	private double returnBest;
	private float seatedBlend;
	private float seatedBlendO;
	private float fleeingBlend;
	private float fleeingBlendO;

	public BossPiglin(EntityType<? extends BossPiglin> type, Level level) {
		super(type, level);
		this.xpReward = BossPiglinTuning.XP;
		this.setCanPickUpLoot(false);
		this.mind = Phases.of("boss piglin", Mind.class)
				.openEnded(Mind.SEATED, "on his throne while his roster lives: a resting state; a hit stands him up")
				.limit(Mind.FIGHTING, BossPiglinTuning.FIGHT_TICKS, Mind.RETURNING)
				.beat(Mind.FIGHTING, BossPiglinTuning.STAND_BEAT)
				.limit(Mind.RETURNING, BossPiglinTuning.RETURN_TICKS, Mind.FLEEING)
				.openEnded(Mind.FLEEING, "no throne to keep: he wanders; running is the flee goal's, which stops 3 s after the last player leaves")
				.beat(Mind.FLEEING, BossPiglinTuning.STAND_BEAT)
				.limit(Mind.WARDED, BossPiglinTuning.WARDED_TICKS, Mind.RETURNING)
				.start(Mind.FLEEING);
		if (!level.isClientSide()) {
			this.mind.track(this);
		}
	}

	/** His mind's state (server). */
	public Mind mind() {
		return this.mind.state();
	}

	/** In his mind's entry beat: he stands, grunts and looks, and doesn't act yet. */
	public boolean settling() {
		return this.mind.settling();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, BossPiglinTuning.HEALTH)
				.add(Attributes.MOVEMENT_SPEED, BossPiglinTuning.MOVEMENT_SPEED)
				.add(Attributes.ATTACK_DAMAGE, BossPiglinTuning.ATTACK_DAMAGE)
				.add(Attributes.ATTACK_KNOCKBACK, BossPiglinTuning.ATTACK_KNOCKBACK)
				.add(Attributes.KNOCKBACK_RESISTANCE, BossPiglinTuning.KNOCKBACK_RESISTANCE)
				.add(Attributes.FOLLOW_RANGE, BossPiglinTuning.FOLLOW_RANGE);
	}

	@Override
	protected Brain<BossPiglin> makeBrain(Brain.Packed packedBrain) {
		return BRAIN.makeBrain(this, packedBrain);
	}

	@SuppressWarnings("unchecked")
	@Override
	public Brain<BossPiglin> getBrain() {
		return (Brain<BossPiglin>) super.getBrain();
	}

	// --- state -------------------------------------------------------------------------------------------

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_SEATED, false);
		entityData.define(DATA_FLEEING, false);
		entityData.define(DATA_RUNNING, false);
	}

	public boolean isSeated() {
		return this.entityData.get(DATA_SEATED);
	}

	/** Fleeing, he plans paths over any drop: he can waddle off a cliff. */
	@Override
	public int getMaxFallDistance() {
		return this.isFleeing() ? BossPiglinTuning.FLEE_MAX_FALL : super.getMaxFallDistance();
	}

	/** Seated, he rests on his throne: paths can start from it. */
	@Override
	public boolean onGround() {
		return this.isSeated() || super.onGround();
	}

	public boolean isFleeing() {
		return this.entityData.get(DATA_FLEEING);
	}

	/** The outpost it belongs to (its camp site id), or null for one made by egg or command. */
	public @Nullable Long siteId() {
		return this.siteId;
	}

	/** Where it sits (feet), or null. */
	public @Nullable Vec3 seat() {
		return this.seat;
	}

	/** The portal cell it heads for, or null. */
	public @Nullable BlockPos portal() {
		return this.portal;
	}

	/** Ties it to an outpost: the camp site and its portal (either may be null). */
	public void link(@Nullable Long siteId, @Nullable BlockPos portal) {
		this.siteId = siteId;
		this.portal = portal == null ? null : portal.immutable();
		this.setPersistenceRequired();
	}

	/** Sits it down at {@code seat} facing {@code yaw}. */
	public void seatAt(Vec3 seat, float yaw) {
		this.seat = seat;
		this.seatYaw = yaw;
		this.cornerTicks = 0;
		this.foe = null;
		this.aim(null);
		this.getNavigation().stop();
		this.mind.go(Mind.SEATED, "sat on his throne");
		this.syncMind();
		this.holdSeat();
	}

	/** Gets up off the throne (a step forward when there's room) and starts to flee. */
	public void standUp() {
		this.enter(Mind.FLEEING, "his roster is gone");
	}

	/** Off the seat: gravity back, a step forward when there's room. */
	private void rise() {
		this.setNoGravity(false);
		if (this.seat == null) {
			return;
		}
		for (double step : BossPiglinTuning.STAND_STEPS) {
			Vec3 front = this.inFront(step);
			if (this.level().noCollision(this, this.getDimensions(this.getPose()).makeBoundingBox(front))) {
				this.snapTo(front.x, front.y, front.z, this.seatYaw, 0.0F);
				break;
			}
		}
	}

	/** The floor spot {@code step} blocks in front of his seat. */
	private Vec3 inFront(double step) {
		Direction facing = Direction.fromYRot(this.seatYaw);
		return new Vec3(this.seat.x + facing.getStepX() * step, Mth.floor(this.seat.y), this.seat.z + facing.getStepZ() * step);
	}

	/** Moves his mind to {@code next} and does what entering it takes. */
	private void enter(Mind next, String reason) {
		Mind from = this.mind.state();
		this.mind.go(next, reason);
		if (this.mind.state() != from) {
			this.entered(from, next);
		}
	}

	private void entered(Mind from, Mind next) {
		switch (next) {
			case FIGHTING -> {
				if (from == Mind.SEATED) {
					this.rise();
				}
				this.unseen = 0;
				this.getNavigation().stop();
				this.makeSound(SoundEvents.PIGLIN_ANGRY);
			}
			case RETURNING -> {
				this.aim(null);
				this.returnBest = Double.MAX_VALUE;
				this.returnRepath = 0;
				this.returnTries.succeed();
			}
			case FLEEING -> {
				if (from == Mind.SEATED) {
					this.rise();
				}
				this.foe = null;
				this.aim(null);
				this.getNavigation().stop();
				this.makeSound(SoundEvents.PIGLIN_RETREAT);
			}
			case WARDED -> {
				if (from == Mind.SEATED) {
					this.rise();
				}
				this.foe = null;
				this.aim(null);
				this.makeSound(SoundEvents.PIGLIN_RETREAT);
			}
			case SEATED -> {
			}
		}
		this.syncMind();
	}

	/** Something he should keep away from is in his brain (a Totem of Warding's pulse), and still about. */
	private boolean warded() {
		return io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.from(this) != null;
	}

	/** His target, in the brain memory a piglin's getTarget reads as well as the field. */
	private void aim(@Nullable LivingEntity target) {
		this.setTarget(target);
		if (target == null) {
			this.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
		} else {
			this.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
		}
	}

	/** The synced flags the renderer and the goals read follow his mind. */
	private void syncMind() {
		this.entityData.set(DATA_SEATED, this.mind.is(Mind.SEATED));
		this.entityData.set(DATA_FLEEING, this.mind.is(Mind.FLEEING));
	}

	private void holdSeat() {
		if (this.seat == null) {
			return;
		}
		this.setNoGravity(true);
		this.setDeltaMovement(Vec3.ZERO);
		this.setPos(this.seat);
		this.setYRot(this.seatYaw);
		this.yBodyRot = this.seatYaw;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (this.siteId != null) {
			output.putLong(SITE_KEY, this.siteId);
		}
		output.storeNullable(SEAT_KEY, Vec3.CODEC, this.seat);
		output.putFloat(SEAT_YAW_KEY, this.seatYaw);
		output.storeNullable(PORTAL_KEY, BlockPos.CODEC, this.portal);
		output.putBoolean(SEATED_KEY, this.isSeated());
		output.putBoolean(FLEEING_KEY, this.isFleeing());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.siteId = input.getLong(SITE_KEY).orElse(null);
		this.seat = input.read(SEAT_KEY, Vec3.CODEC).orElse(null);
		this.seatYaw = input.getFloatOr(SEAT_YAW_KEY, 0.0F);
		this.portal = input.read(PORTAL_KEY, BlockPos.CODEC).orElse(null);
		boolean seated = input.getBooleanOr(SEATED_KEY, false) && this.seat != null;
		boolean fleeing = input.getBooleanOr(FLEEING_KEY, false);
		this.mind.go(seated ? Mind.SEATED : fleeing || this.seat == null ? Mind.FLEEING : Mind.RETURNING, "loaded");
		this.syncMind();
	}

	// --- gear --------------------------------------------------------------------------------------------

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason,
			@Nullable SpawnGroupData groupData) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
		var materials = level.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL);
		var patterns = level.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN);
		for (Gear gear : Gear.values()) {
			ItemStack stack = new ItemStack(gear.item);
			stack.set(net.minecraft.core.component.DataComponents.TRIM,
					new ArmorTrim(materials.getOrThrow(gear.material), patterns.getOrThrow(gear.pattern)));
			this.setItemSlot(gear.slot, stack);
			this.setDropChance(gear.slot, 0.0F);
		}
		this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		return data;
	}

	/** Its trimmed gold armour (the loot table drops the same pieces: loot_table/entities/boss_piglin.json). */
	public enum Gear {
		HELMET(EquipmentSlot.HEAD, Items.GOLDEN_HELMET, TrimPatterns.SNOUT, TrimMaterials.NETHERITE),
		CHESTPLATE(EquipmentSlot.CHEST, Items.GOLDEN_CHESTPLATE, TrimPatterns.RIB, TrimMaterials.REDSTONE),
		LEGGINGS(EquipmentSlot.LEGS, Items.GOLDEN_LEGGINGS, TrimPatterns.EYE, TrimMaterials.NETHERITE),
		BOOTS(EquipmentSlot.FEET, Items.GOLDEN_BOOTS, TrimPatterns.RIB, TrimMaterials.GOLD);

		public final EquipmentSlot slot;
		public final Item item;
		public final ResourceKey<TrimPattern> pattern;
		public final ResourceKey<TrimMaterial> material;

		Gear(EquipmentSlot slot, Item item, ResourceKey<TrimPattern> pattern, ResourceKey<TrimMaterial> material) {
			this.slot = slot;
			this.item = item;
			this.pattern = pattern;
			this.material = material;
		}
	}

	// --- piglin --------------------------------------------------------------------------------------

	@Override
	protected boolean canHunt() {
		return false;
	}

	@Override
	public PiglinArmPose getArmPose() {
		return PiglinArmPose.DEFAULT;
	}

	@Override
	protected void playConvertedSound() {
		this.makeSound(SoundEvents.PIGLIN_CONVERTED_TO_ZOMBIFIED);
	}

	@Override
	protected void finishConversion(ServerLevel level) {
		ZombifiedBossPiglin.convert(this, level);
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	// --- sounds --------------------------------------------------------------------------------------

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		if (this.isSeated()) {
			return this.random.nextBoolean() ? SoundEvents.PIGLIN_ANGRY : SoundEvents.PIGLIN_CELEBRATE;
		}
		return this.isFleeing() ? SoundEvents.PIGLIN_RETREAT : SoundEvents.PIGLIN_AMBIENT;
	}

	@Override
	public void playAmbientSound() {
		this.makeSound(this.getAmbientSound());
	}

	@Override
	public int getAmbientSoundInterval() {
		return BossPiglinTuning.SHOUT_INTERVAL;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PIGLIN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.PIGLIN_DEATH;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState blockState) {
		this.playSound(SoundEvents.PIGLIN_STEP, 0.2F, 0.8F);
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * BossPiglinTuning.VOICE_PITCH;
	}

	// --- seated: held in place -------------------------------------------------------------------

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (this.isSeated() && (source.is(DamageTypes.IN_WALL) || source.is(DamageTypeTags.IS_FALL))) {
			return false;
		}
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof Player player) {
			PiglinAi.angerNearbyPiglins(level, player, true);
		}
		return hurt;
	}

	@Override
	public void knockback(double power, double xd, double zd, DamageSource source, float damage, boolean comesFromEffect) {
		if (!this.isSeated()) {
			super.knockback(power, xd, zd, source, damage, comesFromEffect);
		}
	}

	@Override
	public boolean isPushable() {
		return !this.isSeated() && super.isPushable();
	}

	@Override
	protected void tickHeadTurn(float yBodyRotT) {
		if (this.isSeated()) {
			this.yBodyRot = this.getYRot();
		} else {
			super.tickHeadTurn(yBodyRotT);
		}
	}

	// --- AI ------------------------------------------------------------------------------------------

	@Override
	protected void registerGoals() {
		this.ownGoals = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new SitGoal());
		this.goalSelector.addGoal(2, new SlapGoal());
		this.goalSelector.addGoal(2, new FightGoal());
		this.escapeGoal = new EscapeGoal();
		this.goalSelector.addGoal(3, this.escapeGoal);
		this.avoidGoal = new FleeGoal();
		this.goalSelector.addGoal(4, this.avoidGoal);
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, BossPiglinTuning.HIDE_SPEED) {
			@Override
			public boolean canUse() {
				return BossPiglin.this.isFleeing() && !BossPiglin.this.mind.settling() && super.canUse();
			}
		});
		this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
		this.goalSelector.getAvailableGoals().forEach(g -> this.ownGoals.add(g.getGoal()));
	}

	/** A goal that isn't his (a ward's walk-out or flee goal) has taken his legs; null if none. */
	private @Nullable Goal outsideMover() {
		for (var wrapped : this.goalSelector.getAvailableGoals()) {
			if (wrapped.isRunning() && wrapped.getFlags().contains(Goal.Flag.MOVE) && this.ownGoals != null && !this.ownGoals.contains(wrapped.getGoal())) {
				return wrapped.getGoal();
			}
		}
		return null;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		this.getBrain().tick(level, this);
		Mind before = this.mind.state();
		this.mind.tick();
		if (this.mind.state() != before) {
			this.entered(before, this.mind.state());
		}
		this.syncMind();
		if (this.siteId != null && this.tickCount % BossPiglinTuning.ROSTER_CHECK == 0) {
			CampSite site = CampSites.get(level, this.siteId);
			if (site != null) {
				CampSites.seen(level, site, this);
			}
			if (!this.mind.is(Mind.FLEEING) && this.rosterGone(level)) {
				this.enter(Mind.FLEEING, "his roster is gone");
			}
		}
		LivingEntity hit = this.newAttacker(level);
		if (!this.mind.is(Mind.FLEEING) && !this.mind.is(Mind.WARDED)) {
			Goal mover = this.outsideMover();
			if (this.warded()) {
				this.enter(Mind.WARDED, "warded off by " + io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.from(this).getName().getString());
			} else if (mover != null) {
				this.enter(Mind.WARDED, "moved by " + mover.getClass().getSimpleName());
			}
		}
		switch (this.mind.state()) {
			case SEATED -> {
				this.holdSeat();
				if (hit != null) {
					this.foe = hit;
					this.enter(Mind.FIGHTING, "hit on his throne by " + hit.getName().getString());
				}
			}
			case FIGHTING -> this.fight(level, hit);
			case RETURNING -> {
				if (hit != null) {
					this.foe = hit;
					this.enter(Mind.FIGHTING, "hit by " + hit.getName().getString() + " on his way back");
				} else {
					this.walkBack();
				}
			}
			case FLEEING -> {
				if (this.mind.settling()) {
					this.holdStill();
				}
			}
			case WARDED -> {
				if (!this.warded() && this.outsideMover() == null) {
					this.enter(Mind.RETURNING, "the ward let him go");
				}
			}
		}
		this.entityData.set(DATA_RUNNING, this.mind.is(Mind.WARDED) || this.mind.is(Mind.FLEEING) && (this.outsideMover() != null || this.goalSelector.getAvailableGoals().stream()
				.anyMatch(g -> g.isRunning() && (g.getGoal() == this.avoidGoal || g.getGoal() == this.escapeGoal))));
		if (!this.mind.is(Mind.FLEEING)) {
			return;
		}
		Player near = this.cornering(level);
		this.cornerTicks = near == null ? 0 : this.cornerTicks + 1;
		if (this.slapCooldown > 0) {
			this.slapCooldown--;
		}
		if (this.inPortal()) {
			this.escape(level);
		}
	}

	/** Fighting whoever hit him: he lets go when they're gone, no foe now, out of the outpost or out of sight a while. */
	private void fight(ServerLevel level, @Nullable LivingEntity hit) {
		if (hit != null) {
			this.foe = hit;
		}
		LivingEntity foe = this.foe;
		String lost = this.lost(level, foe);
		if (lost != null) {
			this.enter(Mind.RETURNING, lost);
			return;
		}
		if (this.mind.settling()) {
			this.holdStill();
			this.getLookControl().setLookAt(foe, 30.0F, 30.0F);
		} else if (this.getTarget() != foe) {
			this.aim(foe);
		}
	}

	/** Why a fight is over, or null while his attacker is still one to fight. */
	private @Nullable String lost(ServerLevel level, @Nullable LivingEntity foe) {
		if (foe == null || !foe.isAlive() || foe.level() != level) {
			return "his attacker is gone";
		}
		if (!FOE.test(level, this, foe)) {
			return "his attacker is no foe now";
		}
		if (!this.isWithinHome(foe.blockPosition())) {
			return "his attacker left the outpost";
		}
		this.unseen = this.getSensing().hasLineOfSight(foe) ? 0 : this.unseen + 1;
		return this.unseen >= BossPiglinTuning.FIGHT_UNSEEN ? "lost sight of his attacker" : null;
	}

	/** A beat: no path and no step toward the last one. */
	private void holdStill() {
		this.getNavigation().stop();
		this.getMoveControl().setWait();
	}

	/** Back to the spot in front of his throne, then onto it; he gives the throne up when he stops getting closer. */
	private void walkBack() {
		if (this.seat == null) {
			this.enter(Mind.FLEEING, "no throne to go back to");
			return;
		}
		Vec3 front = this.inFront(BossPiglinTuning.STAND_STEPS[0]);
		double distance = Math.sqrt(Mth.square(this.getX() - front.x) + Mth.square(this.getZ() - front.z));
		if (distance <= BossPiglinTuning.SIT_REACH && Math.abs(this.getY() - front.y) < 1.5) {
			this.seatAt(this.seat, this.seatYaw);
			return;
		}
		if (--this.returnRepath > 0) {
			return;
		}
		this.returnRepath = BossPiglinTuning.RETURN_REPATH;
		boolean closer = distance < this.returnBest - BossPiglinTuning.RETURN_PROGRESS;
		if (closer) {
			this.returnBest = distance;
		}
		boolean pathed = this.getNavigation().moveTo(front.x, front.y, front.z, BossPiglinTuning.RETURN_SPEED);
		if (closer && pathed) {
			this.returnTries.succeed();
		} else if (this.returnTries.fail(BlockPos.containing(front), this.level().getGameTime())) {
			this.enter(Mind.FLEEING, pathed ? "no closer to his throne" : "no path to his throne");
		}
	}

	/** A player who hurt him since the last tick and is a fair foe, or null. */
	private @Nullable LivingEntity newAttacker(ServerLevel level) {
		int stamp = this.getLastHurtByMobTimestamp();
		if (stamp == this.hurtSeen) {
			return null;
		}
		this.hurtSeen = stamp;
		LivingEntity by = this.getLastHurtByMob();
		return by instanceof Player && FOE.test(level, this, by) ? by : null;
	}

	/**
	 * Whether his outpost's roster is gone: no member left, or none loaded and alive for ROSTER_GONE_TICKS (a member
	 * off in unloaded chunks doesn't keep him seated; the wait covers chunks still loading).
	 */
	private boolean rosterGone(ServerLevel level) {
		CampSite site = CampSites.get(level, this.siteId);
		if (site == null || site.members().isEmpty()) {
			return true;
		}
		for (UUID id : site.members()) {
			Entity member = level.getEntity(id);
			if (member != null && member.isAlive()) {
				this.rosterAbsent = 0;
				return false;
			}
		}
		this.rosterAbsent += BossPiglinTuning.ROSTER_CHECK;
		return this.rosterAbsent >= BossPiglinTuning.ROSTER_GONE_TICKS;
	}

	private @Nullable Player cornering(ServerLevel level) {
		return level.getNearestPlayer(CORNERED_BY, this);
	}

	private boolean inPortal() {
		var box = this.getBoundingBox().inflate(BossPiglinTuning.PORTAL_REACH, 0.0, BossPiglinTuning.PORTAL_REACH);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (this.level().getBlockState(pos).is(Blocks.NETHER_PORTAL)) {
				return true;
			}
		}
		return false;
	}

	/** Through the portal and gone, loot and all. */
	public void escape(ServerLevel level) {
		level.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY(0.5), this.getZ(), 80, 0.5, 1.0, 0.5, 0.6);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE, 0.6F, 1.2F);
		this.discard();
	}

	/** Whether the portal it heads for is lit. */
	public boolean portalLit() {
		return this.portal != null && this.level().isLoaded(this.portal) && this.level().getBlockState(this.portal).is(Blocks.NETHER_PORTAL);
	}

	// --- client --------------------------------------------------------------------------------------

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			this.seatedBlendO = this.seatedBlend;
			this.fleeingBlendO = this.fleeingBlend;
			this.seatedBlend = Mth.approach(this.seatedBlend, this.isSeated() ? 1.0F : 0.0F, BossPiglinTuning.BLEND_STEP);
			this.fleeingBlend = Mth.approach(this.fleeingBlend, this.entityData.get(DATA_RUNNING) ? 1.0F : 0.0F, BossPiglinTuning.BLEND_STEP);
		}
	}

	/** Client: how seated it looks, 0 to 1. */
	public float seatedBlend(float partialTicks) {
		return Mth.lerp(partialTicks, this.seatedBlendO, this.seatedBlend);
	}

	/** Client: how much it waddles like it's fleeing, 0 to 1. */
	public float fleeingBlend(float partialTicks) {
		return Mth.lerp(partialTicks, this.fleeingBlendO, this.fleeingBlend);
	}

	// --- goals ---------------------------------------------------------------------------------------

	/** On the throne: still, head following the nearest player. */
	private class SitGoal extends Goal {
		SitGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return BossPiglin.this.isSeated();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			BossPiglin.this.getNavigation().stop();
		}

		@Override
		public void tick() {
			BossPiglin boss = BossPiglin.this;
			boss.getNavigation().stop();
			Player player = boss.level().getNearestPlayer(boss.getX(), boss.getY(), boss.getZ(), BossPiglinTuning.LOOK_RANGE, EntitySelector.NO_SPECTATORS);
			if (player != null) {
				boss.getLookControl().setLookAt(player, 30.0F, 30.0F);
			}
		}
	}

	/** Cornered: a slap for the player who won't back off. */
	private class SlapGoal extends Goal {
		SlapGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			BossPiglin boss = BossPiglin.this;
			return boss.isFleeing() && boss.slapCooldown <= 0 && boss.cornerTicks >= BossPiglinTuning.CORNER_TICKS;
		}

		@Override
		public boolean canContinueToUse() {
			return false;
		}

		@Override
		public void start() {
			BossPiglin boss = BossPiglin.this;
			if (!(boss.level() instanceof ServerLevel level)) {
				return;
			}
			Player player = boss.cornering(level);
			boss.cornerTicks = 0;
			boss.slapCooldown = BossPiglinTuning.SLAP_COOLDOWN;
			if (player != null) {
				boss.getLookControl().setLookAt(player, 30.0F, 30.0F);
				boss.lookAt(player, 90.0F, 90.0F);
				boss.swingForAttack(InteractionHand.MAIN_HAND);
				boss.doHurtTarget(level, player);
			}
		}
	}

	/** Hit on his throne: vanilla's melee attack on whoever hit him, after the beat (a piglin's punch). */
	private class FightGoal extends MeleeAttackGoal {
		FightGoal() {
			super(BossPiglin.this, BossPiglinTuning.FIGHT_SPEED, false);
		}

		@Override
		public boolean canUse() {
			return BossPiglin.this.mind.is(Mind.FIGHTING) && !BossPiglin.this.mind.settling() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return BossPiglin.this.mind.is(Mind.FIGHTING) && super.canContinueToUse();
		}
	}

	/** Whether it last gave up on reaching the portal (no path that fits it, or no progress), and is just fleeing. */
	public boolean gaveUpOnPortal() {
		return this.portalGiveUpUntil > this.tickCount;
	}

	private int portalGiveUpUntil;

	/** To the outpost's portal while it's lit; given up for a while when no path fits it or it stops getting closer. */
	private class EscapeGoal extends Goal {
		private int repath;
		private double best;
		private int stalled;

		EscapeGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			BossPiglin boss = BossPiglin.this;
			return boss.isFleeing() && !boss.mind.settling() && !boss.gaveUpOnPortal() && boss.portalLit();
		}

		@Override
		public boolean canContinueToUse() {
			return this.canUse();
		}

		@Override
		public void start() {
			this.repath = 0;
			this.stalled = 0;
			this.best = Double.MAX_VALUE;
		}

		@Override
		public void stop() {
			BossPiglin.this.getNavigation().stop();
		}

		private void giveUp() {
			BossPiglin boss = BossPiglin.this;
			boss.portalGiveUpUntil = boss.tickCount + BossPiglinTuning.PORTAL_GIVE_UP_TICKS;
			boss.getNavigation().stop();
			boss.makeSound(SoundEvents.PIGLIN_ANGRY);
		}

		@Override
		public void tick() {
			BossPiglin boss = BossPiglin.this;
			if (--this.repath > 0 && !boss.getNavigation().isDone()) {
				return;
			}
			this.repath = BossPiglinTuning.PORTAL_REPATH_TICKS;
			BlockPos target = boss.portal;
			double distance = boss.position().distanceTo(Vec3.atBottomCenterOf(target));
			if (distance < this.best - BossPiglinTuning.PORTAL_PROGRESS) {
				this.best = distance;
				this.stalled = 0;
			} else if ((this.stalled += BossPiglinTuning.PORTAL_REPATH_TICKS) >= BossPiglinTuning.PORTAL_STALL_TICKS) {
				this.giveUp();
				return;
			}
			var path = boss.getNavigation().createPath(target, BossPiglinTuning.PORTAL_PATH_ACCURACY);
			if (path == null || !path.canReach()) {
				this.giveUp(); // no way down that fits it (the tunnel is too narrow for him)
				return;
			}
			boss.getNavigation().moveTo(path, BossPiglinTuning.ESCAPE_SPEED);
		}
	}

	/**
	 * Running from players (the nearest within FLEE_DISTANCE, seen or not, and for FLEE_LINGER_TICKS after one drops out).
	 * Each plan scores FLEE_DIRECTIONS spots FLEE_STEP blocks round him, each dropped to what lies below (ground, the foot
	 * of a cliff, a lava lake's surface), by how much farther from the player they are, and takes the best one vanilla's
	 * pathfinder reaches. While running, lava and fire lose their path penalties (panic), so a route can lead over an edge
	 * into lava; he re-plans before a route runs out or when the player closes in, so he doesn't stop between legs.
	 */
	private class FleeGoal extends Goal {
		private static final net.minecraft.world.level.pathfinder.PathType[] PANIC_TYPES = {
				net.minecraft.world.level.pathfinder.PathType.LAVA, net.minecraft.world.level.pathfinder.PathType.FIRE,
				net.minecraft.world.level.pathfinder.PathType.FIRE_IN_NEIGHBOR, net.minecraft.world.level.pathfinder.PathType.DAMAGING,
				net.minecraft.world.level.pathfinder.PathType.DAMAGING_IN_NEIGHBOR };
		private final float[] calmMalus = new float[PANIC_TYPES.length];
		private int repath;
		private int linger;
		private double planFrom;
		private @Nullable Player from;
		private @Nullable Vec3 plannedAt;
		/** Steps it got wedged at (x, z packed with y 0), each until a tick. */
		private final java.util.Map<Long, Integer> stuckAt = new java.util.HashMap<>();

		FleeGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		private @Nullable Player nearest() {
			BossPiglin boss = BossPiglin.this;
			return boss.level() instanceof ServerLevel level ? level.getNearestPlayer(FLEES_FROM, boss) : null;
		}

		@Override
		public boolean canUse() {
			if (!BossPiglin.this.isFleeing() || BossPiglin.this.mind.settling()) {
				return false;
			}
			this.from = this.nearest();
			return this.from != null;
		}

		@Override
		public boolean canContinueToUse() {
			return BossPiglin.this.isFleeing() && this.linger > 0;
		}

		@Override
		public void start() {
			BossPiglin boss = BossPiglin.this;
			this.repath = 0;
			this.plannedAt = null;
			this.linger = BossPiglinTuning.FLEE_LINGER_TICKS;
			for (int i = 0; i < PANIC_TYPES.length; i++) {
				this.calmMalus[i] = boss.getPathfindingMalus(PANIC_TYPES[i]);
				boss.setPathfindingMalus(PANIC_TYPES[i], 0.0F);
			}
		}

		@Override
		public void stop() {
			BossPiglin boss = BossPiglin.this;
			boss.getNavigation().stop();
			for (int i = 0; i < PANIC_TYPES.length; i++) {
				boss.setPathfindingMalus(PANIC_TYPES[i], this.calmMalus[i]);
			}
			this.from = null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			BossPiglin boss = BossPiglin.this;
			Player near = this.nearest();
			if (near != null) {
				this.from = near;
				this.linger = BossPiglinTuning.FLEE_LINGER_TICKS;
			} else {
				this.linger--;
			}
			if (this.from == null) {
				return;
			}
			double distance = horizontal(boss.position(), this.from.position());
			var path = boss.getNavigation().getPath();
			boolean runningOut = path == null || path.isDone() || path.getNodeCount() - path.getNextNodeIndex() <= BossPiglinTuning.FLEE_REPLAN_NODES_LEFT;
			boolean closing = distance < this.planFrom - BossPiglinTuning.FLEE_CLOSING;
			if (--this.repath > 0 && !runningOut && !closing) {
				return;
			}
			this.repath = BossPiglinTuning.FLEE_REPATH_TICKS;
			this.planFrom = distance;
			if (this.plannedAt != null && path != null && !path.isDone()
					&& boss.position().distanceToSqr(this.plannedAt) < BossPiglinTuning.FLEE_STUCK_MOVE * BossPiglinTuning.FLEE_STUCK_MOVE) {
				for (int i = path.getNextNodeIndex(); i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + BossPiglinTuning.FLEE_STUCK_STEPS); i++) { // wedged
					BlockPos step = path.getNodePos(i);
					this.stuckAt.put(BlockPos.asLong(step.getX(), 0, step.getZ()), boss.tickCount + BossPiglinTuning.FLEE_STUCK_TICKS);
				}
			}
			this.plannedAt = boss.position();
			double speed = distance < BossPiglinTuning.FLEE_SPRINT_DISTANCE ? BossPiglinTuning.FLEE_SPRINT : BossPiglinTuning.FLEE_WALK;
			this.plan(boss, this.from.position(), distance, speed);
		}

		/** The reachable spot round him that gains the most distance from {@code threat}. */
		private void plan(BossPiglin boss, Vec3 threat, double distance, double speed) {
			List<BlockPos> spots = new java.util.ArrayList<>();
			for (int i = 0; i < BossPiglinTuning.FLEE_DIRECTIONS; i++) {
				double angle = Math.PI * 2.0 * i / BossPiglinTuning.FLEE_DIRECTIONS;
				BlockPos ground = boss.groundBelow(BlockPos.containing(boss.getX() + Math.cos(angle) * BossPiglinTuning.FLEE_STEP, 0.0,
						boss.getZ() + Math.sin(angle) * BossPiglinTuning.FLEE_STEP));
				if (ground != null) {
					spots.add(ground);
				}
			}
			spots.sort(java.util.Comparator.comparingDouble(p -> -horizontal(Vec3.atBottomCenterOf(p), threat)));
			int tries = 0;
			for (BlockPos spot : spots) {
				if (horizontal(Vec3.atBottomCenterOf(spot), threat) <= distance + BossPiglinTuning.FLEE_MIN_GAIN || tries++ >= BossPiglinTuning.FLEE_PATH_TRIES) {
					break;
				}
				if (this.tryPath(boss, boss.getNavigation().createPath(spot, 0), speed, true)) {
					return;
				}
			}
			Vec3 fallback = net.minecraft.world.entity.ai.util.LandRandomPos.getPosAway(boss, (int) BossPiglinTuning.FLEE_STEP, 7, threat);
			if (fallback != null && this.tryPath(boss, boss.getNavigation().createPath(BlockPos.containing(fallback), 1), speed, false)) {
				return;
			}
			// wedged: any reachable spot clear of the wedge
			tries = 0;
			for (BlockPos spot : spots) {
				if (this.stuckAt.isEmpty() || tries++ >= BossPiglinTuning.FLEE_PATH_TRIES) {
					break;
				}
				if (this.tryPath(boss, boss.getNavigation().createPath(spot, 0), speed, true)) {
					return;
				}
			}
		}

		/** Follows a route (that reaches its end, if asked) unless it steps through a spot it got wedged at lately. */
		private boolean tryPath(BossPiglin boss, net.minecraft.world.level.pathfinder.@Nullable Path path, double speed, boolean reach) {
			if (path == null || reach && !path.canReach() || this.throughStuck(boss, path)) {
				return false;
			}
			boss.getNavigation().moveTo(path, speed);
			return true;
		}

		/** Whether a route steps through a spot it got wedged at lately (the cells he stands on aside: every route starts there). */
		private boolean throughStuck(BossPiglin boss, net.minecraft.world.level.pathfinder.Path path) {
			this.stuckAt.values().removeIf(until -> until < boss.tickCount);
			BlockPos feet = boss.blockPosition();
			for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
				BlockPos node = path.getNodePos(i);
				boolean underHim = Math.abs(node.getX() - feet.getX()) <= 1 && Math.abs(node.getZ() - feet.getZ()) <= 1;
				if (!underHim && this.stuckAt.containsKey(BlockPos.asLong(node.getX(), 0, node.getZ()))) {
					return true;
				}
			}
			return false;
		}

		private static double horizontal(Vec3 a, Vec3 b) {
			double dx = a.x - b.x;
			double dz = a.z - b.z;
			return Math.sqrt(dx * dx + dz * dz);
		}
	}

	/** The standing spot at the bottom of a column (or a lava or water surface there), scanning down from a few blocks above him to FLEE_MAX_FALL below; null if none. */
	private @Nullable BlockPos groundBelow(BlockPos column) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(column.getX(), this.getBlockY() + BossPiglinTuning.FLEE_SCAN_UP, column.getZ());
		int bottom = Math.max(this.level().getMinY(), this.getBlockY() - BossPiglinTuning.FLEE_MAX_FALL);
		boolean air = false;
		for (; at.getY() > bottom; at.move(Direction.DOWN)) {
			BlockState state = this.level().getBlockState(at);
			if (!state.getFluidState().isEmpty()) {
				return air ? at.immutable() : null;
			}
			boolean open = state.getCollisionShape(this.level(), at).isEmpty();
			if (!open && air) {
				return at.above().immutable();
			}
			air = open;
		}
		return null;
	}
	/** Every living boss tied to this outpost (loaded ones). */
	public static List<BossPiglin> of(ServerLevel level, CampSite site) {
		return level.getEntitiesOfClass(BossPiglin.class, net.minecraft.world.phys.AABB.of(site.box()).inflate(32.0),
				b -> b.isAlive() && Long.valueOf(site.id()).equals(b.siteId));
	}
}
