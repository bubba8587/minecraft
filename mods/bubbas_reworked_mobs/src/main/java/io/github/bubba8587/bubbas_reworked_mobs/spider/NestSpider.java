// dte:C1,B18,B19
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedMind;
import io.github.bubba8587.bubbas_reworked_mobs.grip.Gripper;
import io.github.bubba8587.bubbas_reworked_mobs.meter.Meters;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import win.demistorm.stormiespiders.common.entity.mob.Orientation;

/** A spider of a cave nest and its mind (specs/spiders/nests.md). */
public class NestSpider extends Spider implements Gripper {
	/** Whether a sleeper, hung at its anchor, has room: its body clear of blocks (not hung inside the rock). */
	public static boolean fits(net.minecraft.world.level.CollisionGetter level, NestSpider spider) {
		return level.noBlockCollision(null, spider.getBoundingBox().deflate(1.0E-4));
	}

	/** A new sleeper hung from {@code anchor} facing {@code yaw}, not yet added to the level. */
	public static @Nullable NestSpider hanging(Level level, Vec3 anchor, float yaw) {
		NestSpider spider = Spiders.NEST_SPIDER.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
		if (spider != null) {
			spider.snapTo(anchor.x, anchor.y, anchor.z, yaw, 0.0F);
			spider.setYBodyRot(yaw);
			spider.setYHeadRot(yaw);
			spider.hangFrom(anchor);
		}
		return spider;
	}

	public enum Phase {
		SLEEPING, DROPPING, REELING, DANGLING,
		/** Its victim is cocooned below; it has backed off into the nest and waits. */
		WAITING,
		/** Back down at the cocoon, feeding. */
		FEEDING,
		/** Warded off: lets go and climbs straight back up into its nest. */
		WARDED
	}

	private static final EntityDataAccessor<Byte> DATA_PHASE = SynchedEntityData.defineId(NestSpider.class, EntityDataSerializers.BYTE);
	/** Where its thread is tied: the nest ceiling right above where it slept. */
	private static final EntityDataAccessor<BlockPos> DATA_ANCHOR = SynchedEntityData.defineId(NestSpider.class, EntityDataSerializers.BLOCK_POS);

	/** Vanilla's combat rules for who it latches onto and keeps holding: no creative or spectator players, not in peaceful. */
	private static final TargetingConditions GRAB = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
	/** A player near enough to fight when its meal gets away. */
	private static final TargetingConditions NEAR = TargetingConditions.forCombat().range(SpiderTuning.NEST_FIGHT_RANGE).ignoreLineOfSight();

	private final Phases<Phase> phases;
	private @Nullable LivingEntity target;
	private @Nullable LivingEntity victim;
	/** The player it last held, to turn on once its thread snaps. */
	private @Nullable LivingEntity lastHeld;
	private float grip;
	private @Nullable SilkCocoon cocoon;
	private int sentGrip = -1;

	public NestSpider(EntityType<? extends NestSpider> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		Phases.Builder<Phase> b = Phases.of("nest spider", Phase.class);
		for (Phase p : Phase.values()) {
			b.onEnter(p, r -> entityData.set(DATA_PHASE, (byte) p.ordinal()));
		}
		phases = b.openEnded(Phase.SLEEPING, "asleep in its nest: no AI until its nest drops it or it's hit")
				.limit(Phase.DROPPING, SpiderTuning.DROP_TICKS, Phase.DANGLING)
				.beat(Phase.DROPPING, SpiderTuning.DROP_BEAT)
				.limit(Phase.REELING, SpiderTuning.REEL_TICKS, Phase.DANGLING)
				.limit(Phase.DANGLING, SpiderTuning.MISS_DANGLE_TICKS + SpiderTuning.DANGLE_GRACE_TICKS, Phase.SLEEPING)
				.then(Phase.WAITING, SpiderTuning.COCOON_WAIT_TICKS, Phase.FEEDING)
				.limit(Phase.FEEDING, SpiderTuning.NEST_FEED_TICKS, Phase.SLEEPING)
				.limit(Phase.WARDED, SpiderTuning.REEL_TICKS, Phase.SLEEPING)
				.onEnter(Phase.SLEEPING, r -> {
					release(false);
					cocoon = null;
					sleep();
				})
				.onEnter(Phase.DANGLING, r -> {
					release(victim != null);
					setDeltaMovement(Vec3.ZERO);
				})
				.onEnter(Phase.WARDED, r -> {
					release(victim != null);
					cocoon = null;
					lastHeld = null;
					setDeltaMovement(Vec3.ZERO);
					playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 1.5F);
				})
				.onEnter(Phase.FEEDING, r -> playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 0.7F))
				.start(Phase.SLEEPING);
		if (!level.isClientSide()) {
			phases.track(this);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PHASE, (byte) Phase.SLEEPING.ordinal());
		builder.define(DATA_ANCHOR, BlockPos.ZERO);
	}

	/** Its phase as both sides see it. */
	public Phase phase() {
		return Phase.values()[entityData.get(DATA_PHASE)];
	}

	/** Its mind, for tests and traces. */
	public Phases<Phase> mind() {
		return phases;
	}

	/** Where its thread is tied: the middle of the underside of the ceiling block it hangs from. */
	public Vec3 anchor() {
		BlockPos ceiling = entityData.get(DATA_ANCHOR);
		return new Vec3(ceiling.getX() + 0.5, ceiling.getY(), ceiling.getZ() + 0.5);
	}

	public @Nullable LivingEntity victim() {
		return victim;
	}

	public float grip() {
		return grip;
	}

	/** For tests: set the grip while it holds. */
	public void setGrip(float value) {
		grip = Math.clamp(value, 0.0F, SpiderTuning.GRIP_FULL);
	}

	/** Puts it to sleep hanging from the ceiling at {@code anchor} (the ceiling block's underside). */
	public void hangFrom(Vec3 anchor) {
		entityData.set(DATA_ANCHOR, BlockPos.containing(anchor));
		go(Phase.SLEEPING, "hung in its nest");
		sleep();
	}

	private void sleep() {
		setNoAi(true);
		setNoGravity(true);
		noPhysics = false;
		setDeltaMovement(Vec3.ZERO);
		Vec3 a = anchor();
		setPos(a.x, a.y - getBbHeight(), a.z);
	}

	public boolean sleeping() {
		return phase() == Phase.SLEEPING;
	}

	@Override
	public String grabbedHintKey() {
		return "bubbas_reworked_mobs.spider.grabbed";
	}

	/** What it can latch onto: players and passive animals by vanilla's combat rules, visible, not riding or ridden (B18). */
	public static boolean grabbable(ServerLevel level, @Nullable LivingEntity spider, LivingEntity entity) {
		return !entity.isInvisible() && !entity.isPassenger() && !entity.isVehicle() && canHold(level, spider, entity);
	}

	/** Still holdable once latched (riding it): alive, a player or an animal, and a fair target (a player who goes creative is let go). */
	public static boolean canHold(ServerLevel level, @Nullable LivingEntity spider, LivingEntity entity) {
		return entity.isAlive() && (entity instanceof Player || entity instanceof Animal) && GRAB.test(level, spider, entity);
	}

	// --- the drop -----------------------------------------------------------------------------------

	/** Lets go of the ceiling and falls on {@code who} (straight down from where it hangs: it has to actually hit). */
	public void drop(@Nullable LivingEntity who) {
		if (!phases.is(Phase.SLEEPING)) {
			return;
		}
		if (io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.from(this) != null
				|| (level() instanceof ServerLevel sl && io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.inWard(sl, blockPosition()))) {
			return;
		}
		target = who;
		setNoAi(true);
		setNoGravity(true);
		playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 1.4F);
		go(Phase.DROPPING, who == null ? "woken" : "dropping on " + who.getName().getString());
		if (who instanceof net.minecraft.server.level.ServerPlayer player) {
			io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(player, "spider_nest_drop");
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		phases.tick();
		if (isRemoved()) {
			return;
		}
		if (!phases.is(Phase.SLEEPING)) {
			// on its thread it isn't falling: nothing may carry over as fall damage when the thread snaps
			resetFallDistance();
		}
		if (!phases.is(Phase.SLEEPING) && !phases.is(Phase.WARDED)) {
			LivingEntity avoid = io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.from(this);
			if (avoid != null || io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.inWard(level, blockPosition())) {
				go(Phase.WARDED, avoid != null ? "warded off by " + avoid.getName().getString() : "warded off");
			}
		}
		switch (phases.state()) {
			case SLEEPING -> {
				setDeltaMovement(Vec3.ZERO);
				if (isVehicle()) {
					ejectPassengers(); // a victim left riding it by a reload
				}
			}
			case DROPPING -> tickDrop(level);
			case REELING -> tickHold(level);
			case WAITING, FEEDING -> tickCocoon(level);
			case WARDED -> tickWarded(level);
			case DANGLING -> {
				setDeltaMovement(Vec3.ZERO);
				if (phases.ticksIn() >= SpiderTuning.MISS_DANGLE_TICKS) {
					breakThread(level);
				}
			}
		}
		sentGrip = Meters.sync(this, Meters.GRIP, victim != null ? grip : 0.0F, sentGrip, SpiderTuning.GRIP_FULL);
	}

	private void tickWarded(ServerLevel level) {
		setDeltaMovement(Vec3.ZERO);
		Vec3 anchor = anchor();
		double top = anchor.y - getBbHeight();
		if (getY() < top) {
			setPos(anchor.x, Math.min(top, getY() + SpiderTuning.REEL_SPEED * 2.0), anchor.z);
		} else {
			setPos(anchor.x, top, anchor.z);
			if (io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.from(this) == null
					&& !io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.inWard(level, blockPosition())) {
				go(Phase.SLEEPING, "back in its nest after scare");
			}
		}
	}

	private void tickDrop(ServerLevel level) {
		setDeltaMovement(Vec3.ZERO);
		if (phases.settling()) {
			return;
		}
		// no AI means no physics of its own: it is moved here, with collision
		AABB box = getBoundingBox().expandTowards(0.0, -SpiderTuning.DROP_SPEED, 0.0);
		LivingEntity hit = null;
		if (target != null && target.isAlive() && target.getBoundingBox().intersects(box) && grabbable(level, this, target)) {
			hit = target;
		} else {
			for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && grabbable(level, this, e))) {
				hit = e;
				break;
			}
		}
		if (hit != null) {
			land(level, hit);
			return;
		}
		// the bottom of the drop: just above the floor, or level with whoever it missed; a miss hangs there on its thread
		boolean floorClose = !level.noCollision(this, getBoundingBox().move(0.0, -SpiderTuning.DROP_SPEED - SpiderTuning.DANGLE_ABOVE_FLOOR, 0.0));
		if (floorClose || (target != null && getY() < target.getY()) || getY() < level.getMinY()) {
			go(Phase.DANGLING, "missed");
			return;
		}
		move(MoverType.SELF, new Vec3(0.0, -SpiderTuning.DROP_SPEED, 0.0));
	}

	/** It landed on {@code who}: a bite, and it latches on if it can. */
	private void land(ServerLevel level, LivingEntity who) {
		who.hurtServer(level, damageSources().mobAttack(this), SpiderTuning.DROP_DAMAGE);
		swingForAttack(InteractionHand.MAIN_HAND);
		if (!grabbable(level, this, who) || !who.startRiding(this, true, true)) {
			go(Phase.DANGLING, "bit " + who.getName().getString() + " but couldn't latch on");
			return;
		}
		victim = who;
		lastHeld = who;
		grip = SpiderTuning.GRIP_START;
		noPhysics = true;
		playSound(SoundEvents.SPIDER_HURT, 1.0F, 0.6F);
		go(Phase.REELING, "latched onto " + who.getName().getString());
	}

	/** Lets go of whoever it holds; with {@code push}, they're pushed off. */
	private void release(boolean push) {
		LivingEntity held = victim;
		victim = null;
		noPhysics = false;
		if (held != null && held.getVehicle() == this) {
			held.stopRiding();
			if (push) {
				// Pushed away, or out the way it faces when hanging straight under
				Vec3 away = held.position().subtract(position()).multiply(1.0, 0.0, 1.0);
				away = away.lengthSqr() < 1.0E-6 ? Vec3.directionFromRotation(0.0F, getYRot()) : away.normalize();
				held.setDeltaMovement(away.scale(SpiderTuning.RECOIL_SPEED));
				held.syncVelocity = true;
			}
		}
	}

	/** The end of its time on the thread: it snaps and it's an ordinary spider from now on. */
	private void breakThread(ServerLevel level) {
		release(false);
		resetFallDistance();
		Meters.sync(this, Meters.GRIP, 0.0F, sentGrip, SpiderTuning.GRIP_FULL);
		playSound(SoundEvents.SPIDER_STEP, 1.0F, 1.6F);
		LivingEntity foe = lastHeld;
		convertTo(EntityTypes.SPIDER, ConversionParams.single(this, true, true), spider -> {
			spider.setNoAi(false);
			spider.setNoGravity(false);
			spider.setPersistenceRequired();
			spider.resetFallDistance(); // only a real fall after release hurts
			SpiderNest.handOff(level, this, spider);
			if (foe instanceof Player player && canHold(level, spider, player)) {
				spider.setTarget(player);
			}
		});
	}

	// --- the hold -------------------------------------------------------------------------------------

	private void tickHold(ServerLevel level) {
		LivingEntity held = victim;
		if (held == null || held.getVehicle() != this) {
			go(Phase.DANGLING, "its victim got off");
			return;
		}
		if (!canHold(level, this, held)) {
			go(Phase.DANGLING, "let go: " + held.getName().getString() + " can't be held now");
			return;
		}
		grip = Math.min(SpiderTuning.GRIP_FULL, grip + SpiderTuning.GRIP_RISE_PER_TICK);
		float tight = Math.clamp((grip - SpiderTuning.GRIP_START) / (SpiderTuning.GRIP_FULL - SpiderTuning.GRIP_START), 0.0F, 1.0F);
		Vec3 anchor = anchor();
		double top = anchor.y - getBbHeight();
		if (getY() >= top) {
			wrap(level, held);
			return;
		}
		setDeltaMovement(0.0, 0.0, 0.0);
		setPos(anchor.x, Math.min(top, getY() + SpiderTuning.REEL_SPEED), anchor.z);
		if (random.nextFloat() < Mth.lerp(tight, SpiderTuning.BITE_CHANCE_PER_TICK, SpiderTuning.BITE_CHANCE_PER_TICK_FULL)) {
			if (held.hurtServer(level, damageSources().mobAttack(this), Mth.lerp(tight, SpiderTuning.BITE_DAMAGE, SpiderTuning.BITE_DAMAGE_FULL))) {
				swingForAttack(InteractionHand.MAIN_HAND);
				playSound(SoundEvents.SPIDER_AMBIENT, 0.8F, 0.7F);
			}
		}
	}

	// --- the cocoon -----------------------------------------------------------------------

	public @Nullable SilkCocoon cocoon() {
		return cocoon;
	}

	/** Up in the nest: it wraps its victim where it hangs, then backs off and waits. */
	private void wrap(ServerLevel level, LivingEntity held) {
		victim = null;
		held.stopRiding();
		noPhysics = false;
		cocoon = SilkCocoon.wrap(level, held, anchor());
		if (cocoon == null) {
			go(Phase.DANGLING, "couldn't wrap " + held.getName().getString());
			return;
		}
		playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 0.5F);
		go(Phase.WAITING, "cocooned " + held.getName().getString());
	}

	private void tickCocoon(ServerLevel level) {
		setDeltaMovement(Vec3.ZERO);
		Vec3 anchor = anchor();
		setPos(anchor.x, anchor.y - getBbHeight(), anchor.z);
		SilkCocoon c = cocoon;
		LivingEntity wrapped = c == null || c.isRemoved() ? null : c.victim();
		if (wrapped == null) {
			cocoon = null;
			// its meal got away (cut free) or is gone: it drops to fight a player near, else goes back to sleep
			if (level.getNearestPlayer(NEAR, this) != null) {
				go(Phase.DANGLING, "its meal got away, a player near");
			} else {
				go(Phase.SLEEPING, "its meal got away");
			}
			return;
		}
		if (phases.is(Phase.FEEDING) && phases.ticksIn() % SpiderTuning.COCOON_FEED_BITE_TICKS == 0
				&& wrapped.hurtServer(level, damageSources().mobAttack(this), SpiderTuning.COCOON_FEED_BITE_DAMAGE)) {
			swingForAttack(InteractionHand.MAIN_HAND);
			playSound(SoundEvents.SPIDER_HURT, 0.6F, 0.6F);
		}
	}

	// --- transitions ------------------------------------------------------------------------------------

	private void go(Phase next, String reason) {
		phases.go(next, reason);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (!hurt || !isAlive()) {
			return hurt;
		}
		if (phases.is(Phase.WAITING) || phases.is(Phase.FEEDING)) {
			cocoon = null;
			go(Phase.DANGLING, "disturbed at its cocoon");
			if (source.getEntity() instanceof Player player) {
				lastHeld = player;
			}
		} else if (phases.is(Phase.SLEEPING) && source.getEntity() instanceof LivingEntity attacker) {
			// woken by a hit (an arrow from below): it drops on whoever shot it
			drop(attacker);
		} else if (victim != null && source.getEntity() != null) {
			grip -= DrownedMind.gripPoints(level, source.getWeaponItem(), damage) * SpiderTuning.GRIP_HIT_FACTOR;
			if (grip <= 0.0F) {
				go(Phase.DANGLING, "its grip broke");
			}
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		release(false);
		super.die(source);
	}

	/** The victim hangs below it, head just under its mouth. */
	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return new Vec3(0.0, -passenger.getBbHeight() - 0.05, 0.0);
	}

	/** Let go: the victim stays where it hangs (and falls from there, or sticks in the nest's cobwebs). */
	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return passenger.position();
	}

	// --- Stormie's Spiders overrides (specs/spiders/stormies.md); added to Spider at runtime, hence no @Override ---

	private static final Orientation UPRIGHT = Orientation.fromNormal(new Vec3(0.0, 1.0, 0.0));

	public Orientation calculateOrientation(float partialTicks) {
		return UPRIGHT;
	}

	public Orientation getOrientation() {
		return UPRIGHT;
	}

	public float getAttachmentOffset(net.minecraft.core.Direction.Axis axis, float partialTicks) {
		return 0.0F;
	}

	public float getVerticalOffset(float partialTicks) {
		return 0.0F;
	}

	public boolean canAttachToSide(net.minecraft.core.Direction side) {
		return false;
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
		return false; // it comes down on a thread
	}

	@Override
	public boolean isPushable() {
		return !sleeping() && super.isPushable();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("NestAnchor", BlockPos.CODEC, entityData.get(DATA_ANCHOR));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		entityData.set(DATA_ANCHOR, input.read("NestAnchor", BlockPos.CODEC).orElseGet(() -> BlockPos.containing(input.getFloatOr("NestAnchorX", (float) getX()),
				input.getFloatOr("NestAnchorY", (float) (getY() + getBbHeight())), input.getFloatOr("NestAnchorZ", (float) getZ()))));
		// saved mid-drop or mid-hold (the victim isn't kept): back to sleep where its thread is tied
		go(Phase.SLEEPING, "loaded");
		sleep();
	}
}
