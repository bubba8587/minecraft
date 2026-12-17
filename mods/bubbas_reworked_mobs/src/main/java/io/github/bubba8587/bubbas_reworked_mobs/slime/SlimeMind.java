// dte:C1,B17,B18
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import java.util.EnumSet;
import java.util.SplittableRandom;
import java.util.UUID;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglin;
import io.github.bubba8587.bubbas_reworked_mobs.captain.WitherCaptain;
import io.github.bubba8587.bubbas_reworked_mobs.sense.Warded;
import io.github.bubba8587.bubbas_reworked_mobs.spider.GiantSpider;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Every;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import io.github.bubba8587.bubbas_reworked_mobs.undead.FireWard;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Slime mind on Phases (specs/slimes.md): same-size merging up to Largest Slime (size 8) and Largest Slime mob absorption. */
public final class SlimeMind {
	public enum State {
		IDLE,
		MERGING,
		ABSORBING,
		WARDED
	}

	private static final Identifier ABSORB_SCALE_ID = BubbasReworkedMobs.id("slime_absorbed_scale");
	private static final Identifier ABSORB_HEALTH_ID = BubbasReworkedMobs.id("slime_absorbed_health");
	private static final TargetingConditions PREY = TargetingConditions.forNonCombat()
			.range(SlimeTuning.ABSORB_SEARCH_RADIUS).selector((entity, level) -> canAbsorb(entity));

	private final Phases<State> phases;
	private final Every scan;
	private @Nullable UUID targetId;
	private int absorbedCount;

	public SlimeMind(Slime slime) {
		SplittableRandom rng = new SplittableRandom(slime.getRandom().nextLong());
		this.phases = Phases.of("slime", State.class)
				.random(rng)
				.openEnded(State.IDLE, "vanilla slime hopping")
				.beat(State.MERGING, SlimeTuning.MERGE_BEAT_TICKS)
				.limit(State.MERGING, SlimeTuning.MERGE_LIMIT_TICKS, State.IDLE)
				.cooldown(State.MERGING, SlimeTuning.MERGE_COOLDOWN_TICKS, SlimeTuning.MERGE_COOLDOWN_TICKS)
				.onExit(State.MERGING, r -> this.targetId = null)
				.beat(State.ABSORBING, SlimeTuning.ABSORB_BEAT_TICKS)
				.limit(State.ABSORBING, SlimeTuning.ABSORB_LIMIT_TICKS, State.IDLE)
				.cooldown(State.ABSORBING, SlimeTuning.ABSORB_COOLDOWN_TICKS, SlimeTuning.ABSORB_COOLDOWN_TICKS)
				.onExit(State.ABSORBING, r -> this.targetId = null)
				.beat(State.WARDED, SlimeTuning.WARDED_BEAT_TICKS)
				.limit(State.WARDED, SlimeTuning.WARDED_LIMIT_TICKS, State.IDLE)
				.start(State.IDLE)
				.track(slime);
		this.scan = new Every(SlimeTuning.MIND_SCAN_TICKS, rng);
	}

	public State state() {
		return this.phases.state();
	}

	public int absorbedCount() {
		return this.absorbedCount;
	}

	public void setAbsorbedCount(Slime slime, int count) {
		this.absorbedCount = Math.max(0, count);
		applyAbsorbModifiers(slime, this.absorbedCount);
	}

	/** Next merged size: 1->2, 2->4, 4->8 (Largest), else -1. */
	public static int nextMergeSize(int size) {
		if (size == 1) {
			return 2;
		}
		if (size == 2) {
			return 4;
		}
		if (size == 4) {
			return SlimeTuning.LARGEST_SIZE;
		}
		return -1;
	}

	/** Whether a Largest Slime can absorb {@code entity}: not players, slimes, bosses, or anything a player keeps. */
	public static boolean canAbsorb(LivingEntity entity) {
		if (!entity.isAlive() || entity.isInvulnerable() || isKept(entity) || entity.isVehicle()) {
			return false;
		}
		return !(entity instanceof Player)
				&& !(entity instanceof AbstractCubeMob)
				&& !(entity instanceof ArmorStand)
				&& !entity.is(ConventionalEntityTypeTags.BOSSES)
				&& !(entity instanceof EnderDragon)
				&& !(entity instanceof WitherBoss)
				&& !(entity instanceof Warden)
				&& !(entity instanceof ElderGuardian)
				&& !(entity instanceof WitherCaptain)
				&& !(entity instanceof BossPiglin)
				&& !(entity instanceof GiantSpider);
	}

	/** A mob a player keeps: tamed, named, or leashed. */
	public static boolean isKept(LivingEntity entity) {
		if (entity.hasCustomName()) {
			return true;
		}
		if (entity instanceof OwnableEntity ownable && ownable.getOwnerReference() != null) {
			return true;
		}
		return entity instanceof Leashable leashable && leashable.isLeashed();
	}

	/** Whether {@code slime} may merge: old enough, free, and not a kept or display slime. */
	public static boolean canMerge(Slime slime) {
		return slime.isAlive() && !slime.isNoAi() && !isKept(slime) && !slime.isPassenger()
				&& slime.tickCount >= SlimeTuning.MERGE_MIN_AGE_TICKS;
	}

	/** Called when the slime takes valid damage: interrupts merging or absorption back to IDLE. */
	public void onHurt() {
		if (this.phases.is(State.MERGING) || this.phases.is(State.ABSORBING)) {
			this.phases.go(State.IDLE, "hurt");
		}
	}

	/** Server tick, every tick in every state: limits, ward, re-checks of the target, and IDLE scans. */
	public void tick(ServerLevel level, Slime slime) {
		if (!slime.isAlive()) {
			return;
		}
		if (slime.isNoAi()) {
			if (!this.phases.is(State.IDLE)) {
				this.phases.go(State.IDLE, "no ai");
			}
			return;
		}
		this.phases.tick();
		if (Warded.mover(slime, 0) != null) {
			if (!this.phases.is(State.WARDED)) {
				this.phases.go(State.WARDED, "warded");
			}
			return;
		}
		if (this.phases.is(State.WARDED)) {
			this.phases.go(State.IDLE, "ward clear");
		}
		if (this.phases.is(State.MERGING) || this.phases.is(State.ABSORBING)) {
			this.recheck(level, slime);
			return;
		}
		if (this.phases.is(State.IDLE) && !slime.isLeashed() && !slime.isPassenger() && this.scan.due(level.getGameTime())) {
			this.scanForAction(level, slime);
		}
	}

	/** The acting states' world check: drops back to IDLE once the target or the slime can't go on. */
	private void recheck(ServerLevel level, Slime slime) {
		if (slime.isLeashed() || slime.isPassenger()) {
			this.phases.go(State.IDLE, "restrained");
			return;
		}
		Entity target = this.target(level);
		if (this.phases.is(State.MERGING)) {
			if (!(target instanceof Slime partner) || !canMerge(partner)
					|| partner.getSize() != slime.getSize()
					|| slime.distanceToSqr(partner) > SlimeTuning.MERGE_MAX_RANGE * SlimeTuning.MERGE_MAX_RANGE) {
				this.phases.go(State.IDLE, "partner gone");
			}
		} else if (!(target instanceof LivingEntity prey) || !canAbsorb(prey)
				|| slime.getSize() < SlimeTuning.LARGEST_SIZE
				|| slime.distanceToSqr(prey) > SlimeTuning.ABSORB_MAX_RANGE * SlimeTuning.ABSORB_MAX_RANGE) {
			this.phases.go(State.IDLE, "prey gone");
		}
	}

	private @Nullable Entity target(ServerLevel level) {
		return this.targetId != null ? level.getEntity(this.targetId) : null;
	}

	private void scanForAction(ServerLevel level, Slime slime) {
		int size = slime.getSize();
		if (size >= SlimeTuning.LARGEST_SIZE && this.phases.ready(State.ABSORBING)) {
			LivingEntity prey = findAbsorbTarget(level, slime);
			if (prey != null) {
				this.targetId = prey.getUUID();
				this.phases.go(State.ABSORBING, "spotted prey");
				return;
			}
		}
		int nextSize = nextMergeSize(size);
		if (nextSize > 0 && this.phases.ready(State.MERGING) && canMerge(slime)
				&& (nextSize < SlimeTuning.LARGEST_SIZE || !SlimeGeodes.largestNear(level, slime.position()))
				&& slime.getRandom().nextFloat() < SlimeTuning.MERGE_CHANCE) {
			Slime partner = findMergePartner(level, slime);
			if (partner != null) {
				this.targetId = partner.getUUID();
				this.phases.go(State.MERGING, "merge partner");
			}
		}
	}

	private static @Nullable Slime findMergePartner(ServerLevel level, Slime self) {
		AABB box = self.getBoundingBox().inflate(SlimeTuning.MERGE_SEARCH_RADIUS, 4.0, SlimeTuning.MERGE_SEARCH_RADIUS);
		Slime best = null;
		double bestDist = Double.MAX_VALUE;
		for (Slime other : level.getEntitiesOfClass(Slime.class, box,
				s -> s != self && s.getSize() == self.getSize() && canMerge(s))) {
			double d = self.distanceToSqr(other);
			if (d < bestDist) {
				bestDist = d;
				best = other;
			}
		}
		return best;
	}

	private static @Nullable LivingEntity findAbsorbTarget(ServerLevel level, Slime self) {
		AABB box = self.getBoundingBox().inflate(SlimeTuning.ABSORB_SEARCH_RADIUS, 5.0, SlimeTuning.ABSORB_SEARCH_RADIUS);
		return level.getNearestEntity(level.getNearbyEntities(LivingEntity.class, PREY, self, box),
				self.getX(), self.getY(), self.getZ());
	}

	/** Forces this slime into MERGING with {@code partner} (tests). */
	public void startMerge(Slime partner) {
		this.targetId = partner.getUUID();
		this.phases.go(State.MERGING, "test merge");
	}

	/** Forces this Largest Slime into ABSORBING {@code prey} (tests). */
	public void startAbsorb(LivingEntity prey) {
		this.targetId = prey.getUUID();
		this.phases.go(State.ABSORBING, "test absorb");
	}

	private void steerToward(Slime slime, Entity target, double speed) {
		double dx = target.getX() - slime.getX();
		double dz = target.getZ() - slime.getZ();
		float desiredYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
		float steppedYaw = Mth.approachDegrees(slime.getYRot(), desiredYaw, SlimeTuning.STEER_TURN_DEGREES);
		slime.getLookControl().setLookAt(target, 16.0F, 16.0F);
		if (slime instanceof SlimeAccess access) {
			access.brm$steerSlime(steppedYaw, speed);
		}
	}

	private void completeMerge(ServerLevel level, Slime self, Slime partner) {
		int next = nextMergeSize(self.getSize());
		if (next <= 0 || (next >= SlimeTuning.LARGEST_SIZE && SlimeGeodes.largestNear(level, self.position()))) {
			this.phases.go(State.IDLE, "max size");
			return;
		}
		double mx = (self.getX() + partner.getX()) * 0.5;
		double my = Math.max(self.getY(), partner.getY());
		double mz = (self.getZ() + partner.getZ()) * 0.5;
		partner.discard();
		self.setSize(next, true);
		self.setPos(mx, my, mz);
		self.setHealth(self.getMaxHealth());
		level.playSound(null, mx, my, mz, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE,
				1.0F + next * 0.1F, Math.max(0.45F, 1.1F - next * 0.08F));
		level.sendParticles(ParticleTypes.ITEM_SLIME, mx, my + self.getBbHeight() * 0.4, mz,
				16 + next * 4, self.getBbWidth() * 0.4, self.getBbHeight() * 0.3, self.getBbWidth() * 0.4, 0.12);
		this.phases.go(State.IDLE, "merged");
	}

	private void completeAbsorb(ServerLevel level, Slime self, LivingEntity prey) {
		double px = prey.getX();
		double py = prey.getY(0.5);
		double pz = prey.getZ();
		prey.hurtServer(level, level.damageSources().mobAttack(self), Float.MAX_VALUE);
		if (prey.isAlive()) {
			this.phases.go(State.IDLE, "prey survived");
			return;
		}
		this.absorbedCount++;
		applyAbsorbModifiers(self, this.absorbedCount);
		self.heal((float) SlimeTuning.ABSORB_HEALTH_STEP);
		level.playSound(null, self.getX(), self.getY(), self.getZ(),
				SoundEvents.SLIME_ATTACK, SoundSource.HOSTILE, 1.2F, 0.55F);
		level.playSound(null, self.getX(), self.getY(), self.getZ(),
				SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 1.0F, 0.7F);
		level.sendParticles(ParticleTypes.ITEM_SLIME, px, py, pz, 24, 0.5, 0.5, 0.5, 0.12);
		this.phases.go(State.IDLE, "absorbed");
	}

	/** Applies the permanent scale and max-health growth of {@code count} absorbed mobs, each capped. */
	public static void applyAbsorbModifiers(Slime slime, int count) {
		AttributeInstance scale = slime.getAttribute(Attributes.SCALE);
		if (scale != null) {
			scale.removeModifier(ABSORB_SCALE_ID);
			if (count > 0) {
				int stacks = Math.min(count, SlimeTuning.ABSORB_MAX_SCALE_STACKS);
				scale.addPermanentModifier(new AttributeModifier(ABSORB_SCALE_ID,
						stacks * SlimeTuning.ABSORB_SCALE_STEP, AttributeModifier.Operation.ADD_VALUE));
			}
		}
		AttributeInstance hp = slime.getAttribute(Attributes.MAX_HEALTH);
		if (hp != null) {
			hp.removeModifier(ABSORB_HEALTH_ID);
			if (count > 0) {
				hp.addPermanentModifier(new AttributeModifier(ABSORB_HEALTH_ID,
						Math.min(count, SlimeTuning.ABSORB_MAX_HEALTH_STACKS) * SlimeTuning.ABSORB_HEALTH_STEP,
						AttributeModifier.Operation.ADD_VALUE));
			}
		}
	}

	/** Goal driving MERGING and ABSORBING phases while telling the fire ward when active. */
	public static final class SlimeGoal extends Goal implements FireWard.MindAtWork {
		private final Slime slime;
		private final SlimeMind mind;

		public SlimeGoal(Slime slime, SlimeMind mind) {
			this.slime = slime;
			this.mind = mind;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean atWork() {
			return this.mind.state() == State.MERGING || this.mind.state() == State.ABSORBING;
		}

		@Override
		public boolean canUse() {
			return this.atWork();
		}

		@Override
		public boolean canContinueToUse() {
			return this.canUse();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (!(this.slime.level() instanceof ServerLevel level)) {
				return;
			}
			State state = this.mind.state();
			Entity target = this.mind.target(level);
			if (state == State.MERGING && target instanceof Slime partner) {
				if (this.mind.phases.settling()) {
					this.slime.getLookControl().setLookAt(partner, 12.0F, 12.0F);
					if (this.slime.tickCount % 4 == 0) {
						level.sendParticles(ParticleTypes.ITEM_SLIME, this.slime.getX(), this.slime.getY(0.5), this.slime.getZ(),
								3, 0.2, 0.2, 0.2, 0.04);
					}
					return;
				}
				this.mind.steerToward(this.slime, partner, SlimeTuning.MERGE_STEER_SPEED);
				if (this.slime.getBoundingBox().inflate(SlimeTuning.MERGE_TOUCH_MARGIN).intersects(partner.getBoundingBox())) {
					this.mind.completeMerge(level, this.slime, partner);
				}
			} else if (state == State.ABSORBING && target instanceof LivingEntity prey) {
				if (this.mind.phases.settling()) {
					this.slime.getLookControl().setLookAt(prey, 12.0F, 12.0F);
					return;
				}
				this.mind.steerToward(this.slime, prey, SlimeTuning.ABSORB_STEER_SPEED);
				if (this.slime.getBoundingBox().inflate(SlimeTuning.ABSORB_TOUCH_MARGIN).intersects(prey.getBoundingBox())) {
					this.mind.completeAbsorb(level, this.slime, prey);
				}
			}
		}
	}
}
