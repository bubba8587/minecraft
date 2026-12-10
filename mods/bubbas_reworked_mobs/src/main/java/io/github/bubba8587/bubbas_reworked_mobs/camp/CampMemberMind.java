// dte:C1,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Attempts;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.zombie.RangedZombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.jspecify.annotations.Nullable;

/** A camp member's mind (specs/monster-camps/minds.md). */
public final class CampMemberMind {
	public enum State {
		HOME, STARING, WALKING_HOME, FIGHTING_BACK, STRANDED
	}

	/** What a stare does this tick. */
	enum Stare {
		WATCH, FIGHT, CHASE_HITTER, WATCH_HITTER, CHASE, WALK_HOME
	}

	/** Mobs carry their mind (mixin/CampMemberMixin). */
	public interface Holder {
		@Nullable CampMemberMind brm$mind();
	}

	/** Vanilla's hurt-by test (HurtByTargetGoal): no creative or spectator players, no allies, not in peaceful. */
	private static final TargetingConditions FOE = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();

	private final Mob mob;
	private final Phases<State> phases;
	private final Attempts<BlockPos> homeTries = new Attempts<>(CampTuning.WALK_HOME_TRIES, CampTuning.STRANDED_TICKS);
	private int hurtSeen;
	private @Nullable LivingEntity attacker;
	private @Nullable LivingEntity glare;
	private int glareTicks;
	private int unseen;
	private int repath;
	private double best;
	private int holdUntil;
	private CampPosts.@Nullable Area guard;
	private @Nullable LivingEntity lastTarget;
	private boolean judging;
	private boolean warded;
	private @Nullable LivingEntity watched;
	private int watchedUnseen;

	public CampMemberMind(Mob mob) {
		this.mob = mob;
		this.hurtSeen = mob.getLastHurtByMobTimestamp();
		this.phases = phases(new SplittableRandom(mob.getRandom().nextLong())).track(mob);
	}

	/** Whether it can shoot now: a ranged mob holding its ranged weapon (a Frostbite without Ice Balls only brawls). */
	private boolean ranged() {
		if (this.mob instanceof RangedZombie thrower) {
			return this.mob.getMainHandItem().is(thrower.getRangedWeaponType());
		}
		return this.mob instanceof RangedAttackMob && this.mob.isHolding(stack -> stack.getItem() instanceof ProjectileWeaponItem);
	}

	/** The states, their limits and beats (specs/monster-camps/minds.md, "States"). */
	static Phases<State> phases(RandomGenerator random) {
		return Phases.of("camp member", State.class)
				.random(random)
				.openEnded(State.HOME, "at its post: its vanilla goals guard, stroll, take shade and fight")
				.then(State.STARING, CampTuning.STARE_MIN_TICKS, CampTuning.STARE_MAX_TICKS, State.WALKING_HOME)
				.beat(State.STARING, CampTuning.STARE_BEAT)
				.limit(State.WALKING_HOME, CampTuning.WALK_HOME_TICKS, State.STRANDED)
				.beat(State.WALKING_HOME, CampTuning.LET_GO_BEAT)
				.limit(State.FIGHTING_BACK, CampTuning.FIGHT_BACK_TICKS, State.WALKING_HOME)
				.beat(State.FIGHTING_BACK, CampTuning.FIGHT_BACK_BEAT)
				.limit(State.STRANDED, CampTuning.STRANDED_TICKS, State.HOME)
				.start(State.HOME);
	}

	/** A stare's next step (specs/monster-camps/minds.md, "States", STARING). */
	static Stare stare(boolean guard, boolean hit, boolean hitInReach, boolean watchedGone, boolean settling, boolean burning, int unseen, boolean farAway, boolean cameBack) {
		if (hit) {
			if (!guard) {
				return Stare.FIGHT;
			}
			return hitInReach ? Stare.CHASE_HITTER : Stare.WATCH_HITTER;
		}
		if (watchedGone) {
			return Stare.WALK_HOME;
		}
		if (settling) {
			return Stare.WATCH;
		}
		if (burning || unseen >= CampTuning.STARE_UNSEEN || farAway) {
			return Stare.WALK_HOME;
		}
		return cameBack && unseen == 0 ? Stare.CHASE : Stare.WATCH;
	}

	public static @Nullable CampMemberMind of(Mob mob) {
		return mob instanceof Holder holder ? holder.brm$mind() : null;
	}

	public State state() {
		return this.phases.state();
	}

	public boolean settling() {
		return this.phases.settling();
	}

	/** Let go at the chase leash a moment ago: its home is just its walk area until the hold ends. */
	public boolean holding() {
		return this.mob.tickCount < this.holdUntil;
	}

	/** Tower lookout: holds its post on top of the tower rather than chasing off it. */
	private boolean lookout() {
		return this.mob.entityTags().contains(CampTuning.LOOKOUT_TAG);
	}

	/** Holding its legs still this tick: staring at the leash, settling, or a lookout firing from its tower. */
	public boolean holdingGround() {
		if (this.warded) {
			return false;
		}
		if (this.phases.is(State.STARING)) {
			return true;
		}
		if (this.phases.settling() && (this.phases.is(State.WALKING_HOME) || this.phases.is(State.FIGHTING_BACK))) {
			return true;
		}
		return this.lookout() && this.phases.is(State.HOME) && this.mob.isWithinHome() && this.mob.getTarget() != null;
	}

	/** Runs after vanilla's goal selector so ranged attack goals can fire without stepping past the leash or off a tower. */
	public void afterGoals() {
		if (this.holdingGround()) {
			this.holdStill();
		}
	}

	/** Vanilla's target test (Mob.canAttack): guards stay in sight area, walkers take none, ranged starers keep watched. */
	public boolean mayTarget(LivingEntity target) {
		if (this.judging) {
			return true;
		}
		if (this.phases.is(State.STARING)) {
			return this.ranged() && target == this.watched;
		}
		if (this.guard != null) {
			return this.guard.sees(this.mob.blockPosition()) && this.mob.isWithinHome(target.blockPosition());
		}
		return !this.phases.is(State.WALKING_HOME);
	}

	/** A fair foe by vanilla's hurt-by test, wherever it stands. */
	private boolean fair(ServerLevel level, LivingEntity foe) {
		this.judging = true;
		try {
			return FOE.test(level, this.mob, foe);
		} finally {
			this.judging = false;
		}
	}

	/** Once per mob tick; {@code area} is the member's post (null: an old single-room camp or an outpost). */
	public void tick(ServerLevel level, CampPosts.@Nullable Area area) {
		CampPosts.Area guard = area != null && area.leashed ? area : null;
		this.guard = guard;
		State before = this.phases.state();
		this.phases.tick();
		if (this.phases.state() != before) {
			this.entered(before, this.phases.state());
		}
		if (guard != null && !this.phases.is(State.STARING)) {
			LivingEntity target = this.mob.getTarget();
			LivingEntity lost = target == null ? this.lastTarget : null;
			boolean past = target != null && (!guard.sees(target.blockPosition()) || !guard.sees(this.mob.blockPosition()));
			if (past) {
				this.clearTarget();
			}
			if ((past || lost != null && lost.isAlive() && !guard.sees(lost.blockPosition())) && !guard.walks(this.mob.blockPosition())) {
				this.letGo(past ? target : lost, "let go past its leash");
			}
			this.lastTarget = this.mob.getTarget();
		}
		this.warded = io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.mover(this.mob, 0) != null;
		if (this.warded) {
			return;
		}
		LivingEntity hit = this.newAttacker(level);
		switch (this.phases.state()) {
			case HOME -> this.atHome(guard, hit);
			case STARING -> this.watch(level, guard, hit);
			case WALKING_HOME -> this.walkHome(guard, hit);
			case FIGHTING_BACK -> this.fightBack(level, hit);
			case STRANDED -> this.answer(guard, hit);
		}
		if (this.glareTicks > 0) {
			this.glareTicks--;
			if (this.glare != null && this.glare.isAlive() && this.mob.getTarget() == null) {
				this.mob.getLookControl().setLookAt(this.glare, 30.0F, 30.0F);
			}
		}
	}

	// states

	private void atHome(CampPosts.@Nullable Area guard, @Nullable LivingEntity hit) {
		if (this.answer(guard, hit) || this.mob.tickCount % 10 != 0) {
			return;
		}
		if (guard != null) {
			if (this.mob.getTarget() == null && !guard.walks(this.mob.blockPosition())) {
				this.go(State.WALKING_HOME, "outside its floor");
			}
			return;
		}
		if (this.lookout()) {
			if (!this.mob.isWithinHome() && !this.homeTries.skipped(this.mob.getHomePosition(), this.mob.level().getGameTime())) {
				this.go(State.WALKING_HOME, "off its lookout post");
			}
			return;
		}
		BlockPos home = this.mob.getHomePosition();
		double away = Math.sqrt(this.mob.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5));
		if (away > CampTuning.LEASH_RANGE && !this.homeTries.skipped(home, this.mob.level().getGameTime())) {
			LivingEntity target = this.mob.getTarget();
			if (target != null && target.isAlive() && this.cameBack(null, target)) {
				return;
			}
			this.letGo(target, "lured " + (int) away + " blocks from home");
		}
	}

	/** At the leash: stares at a target it can see, else walks home. */
	private void letGo(@Nullable LivingEntity target, String reason) {
		if (target != null && target.isAlive() && this.mob.getSensing().hasLineOfSight(target)) {
			this.watched = target;
			this.go(State.STARING, reason + ", watches " + target.getName().getString());
		} else {
			if (this.guard != null) {
				this.holdUntil = this.mob.tickCount + CampTuning.LET_GO_HOLD_TICKS;
			}
			this.go(State.WALKING_HOME, reason);
		}
	}

	private void watch(ServerLevel level, CampPosts.@Nullable Area guard, @Nullable LivingEntity hit) {
		this.holdStill();
		LivingEntity who = this.watched;
		boolean gone = who == null || !who.isAlive() || who.level() != level || !this.fair(level, who);
		boolean farAway = false;
		boolean cameBack = false;
		if (!gone) {
			this.watchedUnseen = this.mob.getSensing().hasLineOfSight(who) ? 0 : this.watchedUnseen + 1;
			double range = this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
			farAway = this.mob.distanceToSqr(who) > range * range;
			cameBack = this.cameBack(guard, who);
		}
		boolean burning = this.mob.isOnFire();
		boolean hitInReach = hit != null && guard != null && guard.sees(hit.blockPosition()) && guard.sees(this.mob.blockPosition());
		switch (stare(guard != null, hit != null, hitInReach, gone, this.phases.settling(), burning, this.watchedUnseen, farAway, cameBack)) {
			case FIGHT -> {
				this.attacker = hit;
				this.go(State.FIGHTING_BACK, "hit by " + hit.getName().getString() + " while staring");
			}
			case CHASE_HITTER -> this.chase(hit, "hit by " + hit.getName().getString() + " within its leash");
			case WATCH_HITTER -> {
				this.watched = hit;
				this.watchedUnseen = 0;
				if (this.ranged()) {
					this.mob.setTarget(hit);
					this.mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, hit);
				}
				this.mob.getLookControl().setLookAt(hit, 30.0F, 30.0F);
			}
			case CHASE -> this.chase(who, who.getName().getString() + " came back");
			case WALK_HOME -> this.go(State.WALKING_HOME, gone ? "nobody to watch"
					: burning ? "burning" : farAway ? "watched " + who.getName().getString() + " go" : "lost sight of " + who.getName().getString());
			case WATCH -> this.mob.getLookControl().setLookAt(who, 30.0F, 30.0F);
		}
	}

	/** Back inside its leash by the come-back margin (a guard: and itself still in its sight area). */
	private boolean cameBack(CampPosts.@Nullable Area guard, LivingEntity who) {
		BlockPos at = who.blockPosition();
		if (guard != null) {
			return guard.sees(this.mob.blockPosition()) && (guard.walks(at) || guard.pastWalk(at) <= CampTuning.CHASE_LEASH - CampTuning.STARE_COME_BACK);
		}
		BlockPos home = this.mob.getHomePosition();
		return who.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) <= sq(CampTuning.LEASH_RANGE - CampTuning.STARE_COME_BACK);
	}

	private void chase(LivingEntity who, String reason) {
		this.go(State.HOME, reason);
		this.holdUntil = 0;
		this.mob.setTarget(who);
		this.mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, who);
	}

	private static double sq(double v) {
		return v * v;
	}

	private void walkHome(CampPosts.@Nullable Area guard, @Nullable LivingEntity hit) {
		BlockPos goal = guard != null ? guard.spot : this.mob.getHomePosition();
		if (guard != null ? guard.walks(this.mob.blockPosition()) : this.mob.isWithinHome()) {
			this.go(State.HOME, "back home");
			return;
		}
		if (guard != null) {
			this.answer(guard, hit);
			if (this.mob.getTarget() != null) {
				this.go(State.HOME, "a foe on its floor");
				return;
			}
		} else if (hit != null) {
			this.attacker = hit;
			this.go(State.FIGHTING_BACK, "hit by " + hit.getName().getString() + " while walking home");
			return;
		} else {
			this.clearTarget();
		}
		if (this.mob.isLeashed() || this.mob.isPassenger()) {
			this.go(State.STRANDED, this.mob.isLeashed() ? "on a lead" : "riding");
			return;
		}
		if (this.phases.settling()) {
			this.holdStill();
			this.mob.getLookControl().setLookAt(goal.getX() + 0.5, this.mob.getEyeY(), goal.getZ() + 0.5);
			return;
		}
		if (--this.repath > 0) {
			return;
		}
		this.repath = CampTuning.WALK_HOME_REPATH;
		double distance = Math.sqrt(this.mob.distanceToSqr(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5));
		boolean closer = distance < this.best - CampTuning.WALK_HOME_PROGRESS;
		if (closer) {
			this.best = distance;
		}
		double speed = guard != null ? 1.0 : CampTuning.WALK_HOME_SPEED;
		boolean pathed = this.mob.getNavigation().moveTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, speed);
		if (closer && pathed) {
			this.homeTries.succeed();
		} else if (this.homeTries.fail(goal, this.mob.level().getGameTime())) {
			this.go(State.STRANDED, pathed ? "no closer to home in " + CampTuning.WALK_HOME_TRIES * CampTuning.WALK_HOME_REPATH / 20 + " s" : "no path home");
		}
	}

	private void fightBack(ServerLevel level, @Nullable LivingEntity hit) {
		if (hit != null) {
			this.attacker = hit;
			this.mob.setTarget(hit); // the latest hitter is its foe
		}
		LivingEntity target = this.mob.getTarget();
		LivingEntity foe = target != null ? target : this.attacker;
		String lost = this.lost(level, foe);
		if (lost != null) {
			this.go(State.WALKING_HOME, lost);
			return;
		}
		if (this.phases.settling()) {
			this.holdStill();
			this.mob.getLookControl().setLookAt(foe, 30.0F, 30.0F);
			return;
		}
		if (target == null) {
			this.mob.setTarget(foe);
			this.mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, foe);
		}
	}

	/** Why a fight back is over, or null while the foe is still one to fight. */
	private @Nullable String lost(ServerLevel level, @Nullable LivingEntity foe) {
		if (foe == null || !foe.isAlive() || foe.level() != level) {
			return "its attacker is gone";
		}
		if (!this.fair(level, foe)) {
			return "its attacker is no foe now";
		}
		double range = this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
		if (this.mob.distanceToSqr(foe) > range * range) {
			return "its attacker got away";
		}
		this.unseen = this.mob.getSensing().hasLineOfSight(foe) ? 0 : this.unseen + 1;
		return this.unseen >= CampTuning.FIGHT_BACK_UNSEEN ? "lost sight of its attacker" : null;
	}

	/**
	 * A hit vanilla's hurt-by won't answer: a surface member fights back, a watchtower lookout returns fire from its
	 * post, and a floor guard holds its post. True when it went to fight back.
	 */
	private boolean answer(CampPosts.@Nullable Area guard, @Nullable LivingEntity hit) {
		if (hit == null || this.mob.getTarget() != null || this.mob.isWithinHome(hit.blockPosition())) {
			return false;
		}
		if (guard != null) {
			if (this.holding() && guard.sees(hit.blockPosition()) && guard.sees(this.mob.blockPosition())) {
				this.holdUntil = 0;
				this.mob.setTarget(hit);
				return false;
			}
			this.glare = hit;
			this.glareTicks = CampTuning.GLARE_TICKS;
			return false;
		}
		if (this.lookout() && this.mob.isWithinHome()) {
			double range = this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
			if (this.mob.distanceToSqr(hit) <= range * range) {
				this.mob.setTarget(hit);
				this.mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, hit);
			} else {
				this.glare = hit;
				this.glareTicks = CampTuning.GLARE_TICKS;
			}
			return false;
		}
		this.attacker = hit;
		this.go(State.FIGHTING_BACK, "hit by " + hit.getName().getString() + " from outside its home");
		return true;
	}

	// transitions

	private void go(State next, String reason) {
		State from = this.phases.state();
		this.phases.go(next, reason);
		if (this.phases.state() != from) {
			this.entered(from, next);
		}
	}

	private void entered(State from, State state) {
		if (from == State.STARING) {
			this.watched = null;
		}
		switch (state) {
			case STARING -> {
				this.watchedUnseen = 0;
				this.glareTicks = 0;
				if (this.ranged() && this.watched != null) {
					this.mob.setTarget(this.watched);
					this.mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, this.watched);
				} else {
					this.clearTarget();
				}
				this.mob.getNavigation().stop();
			}
			case WALKING_HOME -> {
				if (this.guard != null && from == State.STARING) {
					this.holdUntil = this.mob.tickCount + CampTuning.LET_GO_HOLD_TICKS;
				}
				this.attacker = null;
				this.best = Double.MAX_VALUE;
				this.repath = 0;
				this.homeTries.succeed();
				this.clearTarget();
				this.mob.getNavigation().stop();
			}
			case FIGHTING_BACK -> {
				this.unseen = 0;
				this.mob.getNavigation().stop();
				this.mob.playAmbientSound();
			}
			case STRANDED -> this.mob.getNavigation().stop();
			case HOME -> {
			}
		}
	}

	/** A player who hurt it since the last tick and is a fair foe, or null. */
	private @Nullable LivingEntity newAttacker(ServerLevel level) {
		int stamp = this.mob.getLastHurtByMobTimestamp();
		if (stamp == this.hurtSeen) {
			return null;
		}
		this.hurtSeen = stamp;
		LivingEntity by = this.mob.getLastHurtByMob();
		return by instanceof Player && this.fair(level, by) ? by : null;
	}

	/** The beat: no path and no step toward the last one. */
	private void holdStill() {
		this.mob.getNavigation().stop();
		this.mob.getMoveControl().setWait();
		this.mob.setXxa(0.0F);
		this.mob.setZza(0.0F);
	}

	private void clearTarget() {
		this.mob.setTarget(null);
		this.mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
	}
}
