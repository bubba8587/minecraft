// dte:C6,B17,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.EnumSet;
import java.util.SplittableRandom;
import java.util.UUID;

import io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook;
import io.github.bubba8587.bubbas_totems_artifacts.shared.ai.Every;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * An Echo (specs/totems-artifacts/echoes.md): a ghostly copy of the player carrying the Totem of Unending, in their
 * skin and armor. It creeps up; stared at, it vanishes and comes back behind them, and then it fights.
 */
public class EchoEntity extends Monster implements EchoMind.Body {
	private static final EntityDataAccessor<ResolvableProfile> DATA_PROFILE = SynchedEntityData.defineId(EchoEntity.class,
			EntityDataSerializers.RESOLVABLE_PROFILE);
	private static final EntityDataAccessor<Boolean> DATA_HIDDEN = SynchedEntityData.defineId(EchoEntity.class, EntityDataSerializers.BOOLEAN);
	/** Vanilla's combat test (no creative or spectator carriers, not in peaceful), without sight or invisibility. */
	private static final TargetingConditions FAIR = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private @Nullable EchoMind mind;
	private @Nullable UUID carrierId;
	private @Nullable Vec3 anchor;
	private boolean waiting;
	/** The tick a stepped-in Echo shows itself (0: none waiting). */
	private int revealAt;
	private boolean hurtThisTick;
	private boolean landedThisTick;
	private final Every repath;
	private final Every spotSearch;

	public EchoEntity(EntityType<? extends EchoEntity> type, Level level) {
		super(type, level);
		this.repath = new Every(10, new SplittableRandom(this.getRandom().nextLong()));
		this.spotSearch = new Every(EchoTuning.SPOT_SEARCH_TICKS, new SplittableRandom(this.getRandom().nextLong()));
		this.xpReward = 0;
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			this.setDropChance(slot, 0.0F);
		}
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, EchoTuning.HEALTH)
				.add(Attributes.ATTACK_DAMAGE, EchoTuning.ATTACK_DAMAGE)
				.add(Attributes.MOVEMENT_SPEED, EchoTuning.MOVEMENT_SPEED)
				.add(Attributes.ARMOR, EchoTuning.BASE_ARMOR)
				.add(Attributes.KNOCKBACK_RESISTANCE, EchoTuning.KNOCKBACK_RESISTANCE)
				.add(Attributes.FOLLOW_RANGE, EchoTuning.FOLLOW_RANGE);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_PROFILE, ResolvableProfile.Static.EMPTY);
		entityData.define(DATA_HIDDEN, false);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new HoldGoal());
		this.goalSelector.addGoal(2, new FightGoal());
	}

	// --- set-up ---

	/** Makes it the carrier's Echo: their skin, a copy of their armor (material, trims, glint, gems), the Echo Sword, the glow. */
	public void mirror(ServerPlayer carrier) {
		this.carrierId = carrier.getUUID();
		this.entityData.set(DATA_PROFILE, ResolvableProfile.createResolved(carrier.getGameProfile()));
		for (EquipmentSlot slot : ARMOR) {
			this.setItemSlot(slot, mirroredArmor(carrier.getItemBySlot(slot)));
		}
		this.setItemSlot(EquipmentSlot.MAINHAND, sword());
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			this.setDropChance(slot, 0.0F);
		}
		SleeperHook.get().markGhostly(this);
		this.setPersistenceRequired();
	}

	/** Wears whatever its carrier wears now, so putting armor on or off after it appears never outwits it. */
	private void keepMirroring() {
		ServerPlayer carrier = carrier();
		if (carrier == null || carrier.level() != this.level()) {
			return;
		}
		for (EquipmentSlot slot : ARMOR) {
			ItemStack worn = carrier.getItemBySlot(slot);
			if (!ItemStack.matches(this.getItemBySlot(slot), worn)) {
				this.setItemSlot(slot, mirroredArmor(worn));
			}
		}
	}

	/** An exact copy of a worn armor piece: enchantments, trims and gems all work on the Echo as on its carrier. */
	public static ItemStack mirroredArmor(ItemStack worn) {
		return worn.copy();
	}

	/** The Echo Sword, for the look: without its attack modifiers, so the Echo's damage stays its own. */
	public static ItemStack sword() {
		ItemStack sword = new ItemStack(io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems.ECHO_SWORD);
		sword.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
		return sword;
	}

	/** The Finality Echo: it waits, watching, until its carrier moves {@link EchoTuning#LEAVE_DISTANCE} from {@code spot}. */
	public void waitAt(Vec3 spot) {
		this.waiting = true;
		this.anchor = spot;
		this.mind = null;
	}

	public ResolvableProfile profile() {
		return this.entityData.get(DATA_PROFILE);
	}

	public boolean isHidden() {
		return this.entityData.get(DATA_HIDDEN);
	}

	public @Nullable UUID carrierId() {
		return this.carrierId;
	}

	/** Its mind, server side (made on first use, so a waiting Echo starts waiting). */
	public EchoMind mind() {
		if (this.mind == null) {
			this.mind = new EchoMind(this, new SplittableRandom(this.getRandom().nextLong()), this, this.waiting);
		}
		return this.mind;
	}

	private @Nullable ServerPlayer carrier() {
		if (this.carrierId == null || !(this.level() instanceof ServerLevel level)) {
			return null;
		}
		Player player = level.getPlayerByUUID(this.carrierId);
		return player instanceof ServerPlayer sp ? sp : null;
	}

	// --- the mind's tick ---

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		EchoMind mind = mind();
		if (mind.is(EchoMind.State.GONE)) {
			return;
		}
		if (this.revealAt > 0 && this.tickCount >= this.revealAt) {
			reveal(level);
		}
		if (this.tickCount % EchoTuning.MIRROR_CHECK_TICKS == 0) {
			keepMirroring();
		}
		if (this.isPassenger()) {
			this.stopRiding();
		}
		ServerPlayer carrier = carrier();
		// The Finality Echo in The Beginning follows its carrier anywhere there (a void rescue included): no distance limit
		boolean bound = this.waiting && BeginningTuning.isBeginning(level);
		boolean valid = carrier != null && carrier.isAlive() && carrier.level() == level && FAIR.test(level, this, carrier)
				&& (bound || this.distanceToSqr(carrier) <= EchoTuning.LOSE_RANGE * EchoTuning.LOSE_RANGE);
		boolean stared = valid && mind.is(EchoMind.State.STALK) && !this.isHidden()
				&& this.isLookingAtMe(carrier, EchoTuning.STARE_CONE, true, false, this.getEyeY(), this.getY() + this.getBbHeight() * 0.5);
		boolean inReach = valid && this.distanceToSqr(carrier) <= EchoTuning.STRIKE_RANGE * EchoTuning.STRIKE_RANGE && this.hasLineOfSight(carrier);
		boolean leaving = valid && this.anchor != null && carrier.position().distanceToSqr(this.anchor) > EchoTuning.LEAVE_DISTANCE * EchoTuning.LEAVE_DISTANCE;
		mind.tick(new EchoMind.Senses(valid, stared, this.hurtThisTick, inReach, this.landedThisTick, leaving));
		this.hurtThisTick = false;
		this.landedThisTick = false;
		if (valid && this.getTarget() != carrier) {
			this.setTarget(carrier);
		}
		if (mind.is(EchoMind.State.FADE) && this.tickCount % 2 == 0) {
			level.sendParticles(ParticleTypes.WHITE_ASH, this.getX(), this.getY() + 1.0, this.getZ(), 6, 0.3, 0.6, 0.3, 0.02);
		}
	}

	// --- the body the mind moves ---

	@Override
	public void vanish() {
		this.getNavigation().stop();
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 1.0, this.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
			level.sendParticles(UnendingParticles.GLINT, this.getX(), this.getY() + 1.0, this.getZ(), 10, 0.3, 0.6, 0.3, 0.03);
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.0F, 1.2F);
		}
		setHidden(true);
	}

	/** The mind's ask, every {@link EchoTuning#SPOT_SEARCH_TICKS} ticks at most. */
	@Override
	public boolean reappearBehind() {
		return this.spotSearch.due(this.level().getGameTime()) && stepIn();
	}

	/**
	 * The fighting Finality Echo, from the level's tick (so it runs where the Echo isn't ticking): with its carrier more than
	 * {@link EchoTuning#REPOSITION_RANGE} off or itself below the void line, it steps back in behind them. Returns whether it did.
	 */
	public boolean stepBackInIfFar() {
		if (!this.waiting || this.mind == null || !this.mind.is(EchoMind.State.ATTACK) || this.mind.settling()) {
			return false;
		}
		ServerPlayer carrier = carrier();
		if (carrier == null || !carrier.isAlive() || carrier.level() != this.level()) {
			return false;
		}
		boolean far = this.distanceToSqr(carrier) > EchoTuning.REPOSITION_RANGE * EchoTuning.REPOSITION_RANGE
				|| this.getY() < BeginningTuning.VOID_RESCUE_Y;
		return far && stepIn();
	}

	/** Whether it is fighting now (server side). */
	public boolean fighting() {
		return this.mind != null && this.mind.is(EchoMind.State.ATTACK);
	}

	private boolean stepIn() {
		ServerPlayer carrier = carrier();
		if (carrier == null || !(this.level() instanceof ServerLevel level)) {
			return false;
		}
		BlockPos spot = spotBehind(level, carrier);
		if (spot == null) {
			return false;
		}
		double x = spot.getX() + 0.5;
		double z = spot.getZ() + 0.5;
		float yaw = (float) (Mth.atan2(carrier.getZ() - z, carrier.getX() - x) * Mth.RAD_TO_DEG) - 90.0F;
		// Moved while still unseen; it shows itself a few ticks later, once clients have caught up with the move
		setHidden(true);
		this.snapTo(x, spot.getY(), z, yaw, 0.0F);
		this.setYHeadRot(yaw);
		this.setYBodyRot(yaw);
		this.getNavigation().stop();
		this.revealAt = this.tickCount + EchoTuning.REVEAL_DELAY_TICKS;
		return true;
	}

	/** Shows itself where it stepped in: the glint, ash and sigh. */
	private void reveal(ServerLevel level) {
		this.revealAt = 0;
		setHidden(false);
		level.sendParticles(UnendingParticles.GLINT, this.getX(), this.getY() + 1.0, this.getZ(), 14, 0.3, 0.7, 0.3, 0.02);
		level.sendParticles(ParticleTypes.WHITE_ASH, this.getX(), this.getY() + 1.0, this.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.2F, 0.7F);
	}

	/**
	 * The first safe spot behind the carrier, or null: a place a mob can stand (vanilla's walkable test and room for its
	 * body), in clear sight of them. The Finality Echo also tries round their sides to their front.
	 */
	private @Nullable BlockPos spotBehind(ServerLevel level, ServerPlayer carrier) {
		Vec3 eye = carrier.getEyePosition();
		java.util.List<BlockPos> spots = this.waiting ? EchoMind.anywhereNear(carrier.position(), carrier.getYRot())
				: EchoMind.behind(carrier.position(), carrier.getYRot());
		for (BlockPos pos : spots) {
			if (!level.isLoaded(pos) || WalkNodeEvaluator.getPathTypeStatic(this, pos) != PathType.WALKABLE) {
				continue;
			}
			Vec3 feet = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			if (!level.noCollision(this, this.getDimensions(this.getPose()).makeBoundingBox(feet))) {
				continue;
			}
			Vec3 chest = feet.add(0.0, 1.2, 0.0);
			if (level.clip(new ClipContext(eye, chest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, carrier)).getType() == HitResult.Type.MISS) {
				return pos;
			}
		}
		return null;
	}

	@Override
	public void dissolve() {
		this.getNavigation().stop();
		if (this.isHidden()) {
			this.discard();
			return;
		}
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(UnendingParticles.GLINT, this.getX(), this.getY() + 1.0, this.getZ(), 12, 0.3, 0.7, 0.3, 0.02);
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.8F, 1.4F);
		}
	}

	@Override
	public void remove() {
		this.discard();
	}

	private void setHidden(boolean hidden) {
		this.entityData.set(DATA_HIDDEN, hidden);
		this.setInvisible(hidden);
	}

	/** Unseen only while hidden: no potion or gem makes it invisible, since the stare needs its body. */
	@Override
	public boolean isInvisible() {
		return this.isHidden();
	}

	// --- hits ---

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (this.mind != null && (this.mind.hidden() || this.mind.is(EchoMind.State.FADE))) {
			return false;
		}
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			this.hurtThisTick = true;
		}
		return hurt;
	}

	/** A third of physical damage, triple of an echo strike (the Witch's shape for magic). */
	@Override
	protected float getDamageAfterMagicAbsorb(DamageSource source, float damage) {
		damage = super.getDamageAfterMagicAbsorb(source, damage);
		EchoDamage.Kind kind = source.is(EchoStrike.ECHO_WEAK_TO) ? EchoDamage.Kind.ECHO_STRIKE
				: source.is(EchoStrike.ECHO_RESISTANT_TO) ? EchoDamage.Kind.PHYSICAL : EchoDamage.Kind.OTHER;
		return EchoDamage.echoTakes(damage, kind);
	}

	/** Whether this is the Finality Echo. */
	public boolean isFinality() {
		return this.waiting;
	}

	/** The Finality Echo, slain by a player, puts the Echo Upgrade template straight into the killer's inventory (the only source). */
	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		if (this.waiting && killedByPlayer) {
			giveTemplate(level, resolveKiller(source));
		}
	}

	/** Into the killer's inventory; full, at their feet (or on the plaza if they stand over the void), never despawning. */
	private void giveTemplate(ServerLevel level, @Nullable ServerPlayer killer) {
		ItemStack stack = new ItemStack(io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE);
		if (killer != null && killer.getInventory().add(stack) && stack.isEmpty()) {
			return;
		}
		ItemEntity template;
		if (killer != null && killer.level() == level && hasSolidGroundBelow(level, killer.blockPosition())) {
			template = killer.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		} else if (killer == null && hasSolidGroundBelow(level, this.blockPosition())) {
			template = this.spawnAtLocation(level, stack);
		} else {
			BlockPos spawn = BeginningSanctuaryBuilder.PLAZA_SPAWN;
			template = new ItemEntity(level, spawn.getX() + 0.5, spawn.getY() + 0.5, spawn.getZ() + 0.5, stack, 0.0, 0.1, 0.0);
			level.addFreshEntity(template);
		}
		if (template != null) {
			template.setUnlimitedLifetime();
		}
	}

	private static boolean hasSolidGroundBelow(ServerLevel level, BlockPos pos) {
		for (int dy = 0; dy <= 4; dy++) {
			BlockPos below = pos.below(dy);
			if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private @Nullable ServerPlayer resolveKiller(DamageSource source) {
		if (source.getEntity() instanceof ServerPlayer sp) {
			return sp;
		}
		return this.getLastHurtByPlayer() instanceof ServerPlayer lp ? lp : null;
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit) {
			this.landedThisTick = true;
			// The Finality Echo's Echo Sword is real: its hits echo like a player's
			if (this.waiting && target instanceof LivingEntity living) {
				EchoStrike.follow(this, living);
			}
		}
		return hit;
	}

	/** Only its own carrier: other players' hits make it vanish, but it never turns on them. */
	@Override
	public boolean canAttack(LivingEntity target) {
		return target.getUUID().equals(this.carrierId) && super.canAttack(target);
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		ServerPlayer killer = resolveKiller(source);
		if (killer != null) {
			if (killer.getUUID().equals(this.carrierId)) {
				UnendingCharge.add(killer, EchoTuning.CHARGE_PER_ECHO);
			}
			if (this.waiting) {
				if (this.level() instanceof ServerLevel level) {
					level.getServer().overworld().setAttached(io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.FINALITY_ECHO_MET, true);
				}
				io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.award(killer, "finality_echo_slain");
			} else {
				io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.award(killer, "echo_slain");
			}
		}
	}

	@Override
	public boolean isPickable() {
		return !this.isHidden() && super.isPickable();
	}

	@Override
	public boolean isPushable() {
		return !this.isHidden() && super.isPushable();
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public boolean shouldDropExperience() {
		return false;
	}

	@Override
	protected int getBaseExperienceReward(ServerLevel level) {
		return 0;
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PLAYER_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return null;
	}

	@Override
	public float getVoicePitch() {
		return 0.6F;
	}

	// --- goals ---

	/** Every state but the fight: creeps toward the carrier while stalking, else stands; always turns its head to them. */
	private final class HoldGoal extends Goal {
		HoldGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return !EchoEntity.this.level().isClientSide() && !mind().is(EchoMind.State.ATTACK) && !mind().is(EchoMind.State.GONE);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			EchoEntity echo = EchoEntity.this;
			LivingEntity carrier = echo.getTarget();
			EchoMind mind = mind();
			boolean creeping = mind.is(EchoMind.State.STALK) && !mind.settling();
			if (creeping && carrier != null) {
				if (echo.repath.due(echo.level().getGameTime()) || echo.getNavigation().isDone()) {
					echo.getNavigation().moveTo(carrier, EchoTuning.STALK_SPEED);
				}
			} else if (!echo.getNavigation().isDone()) {
				echo.getNavigation().stop();
			}
			if (carrier != null && !mind.hidden()) {
				echo.getLookControl().setLookAt(carrier, 30.0F, 30.0F);
			}
		}

		@Override
		public void stop() {
			EchoEntity.this.getNavigation().stop();
		}
	}

	/** The fight: vanilla's melee, once the beat is over. */
	private final class FightGoal extends MeleeAttackGoal {
		FightGoal() {
			super(EchoEntity.this, EchoTuning.CHASE_SPEED, true);
		}

		@Override
		public boolean canUse() {
			return mind().is(EchoMind.State.ATTACK) && !mind().settling() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return mind().is(EchoMind.State.ATTACK) && super.canContinueToUse();
		}
	}
}
