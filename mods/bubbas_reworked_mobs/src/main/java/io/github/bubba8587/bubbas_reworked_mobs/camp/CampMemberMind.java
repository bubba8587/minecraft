// dte:C1,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Attempts;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** A camp member's mind (specs/monster-camps/minds.md). */
public final class CampMemberMind {
	public enum State {
		HOME, WALKING_HOME, FIGHTING_BACK, STRANDED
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

	public CampMemberMind(Mob mob) {
		this.mob = mob;
		this.hurtSeen = mob.getLastHurtByMobTimestamp();
		this.phases = Phases.of("camp member", State.class)
				.openEnded(State.HOME, "at its post: its vanilla goals guard, stroll, take shade and fight")
				.limit(State.WALKING_HOME, CampTuning.WALK_HOME_TICKS, State.STRANDED)
				.beat(State.WALKING_HOME, CampTuning.LET_GO_BEAT)
				.limit(State.FIGHTING_BACK, CampTuning.FIGHT_BACK_TICKS, State.WALKING_HOME)
				.beat(State.FIGHTING_BACK, CampTuning.FIGHT_BACK_BEAT)
				.limit(State.STRANDED, CampTuning.STRANDED_TICKS, State.HOME)
				.start(State.HOME)
				.track(mob);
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

	/**
	 * Vanilla's own target test (Mob.canAttack, asked by every target goal and sensor): a guard only takes targets in
	 * its sight area (its walk area during the hold), and a surface member walking home takes none.
	 */
	public boolean mayTarget(LivingEntity target) {
		if (this.judging) {
			return true;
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
			this.entered(this.phases.state());
		}
		if (guard != null) {
			LivingEntity target = this.mob.getTarget();
			LivingEntity lost = target == null ? this.lastTarget : null;
			boolean past = target != null && (!guard.sees(target.blockPosition()) || !guard.sees(this.mob.blockPosition()));
			if (past) {
				this.clearTarget();
			}
			if ((past || lost != null && lost.isAlive() && !guard.sees(lost.blockPosition())) && !guard.walks(this.mob.blockPosition())) {
				this.holdUntil = this.mob.tickCount + CampTuning.LET_GO_HOLD_TICKS;
				this.go(State.WALKING_HOME, "let go past its leash");
			}
			this.lastTarget = this.mob.getTarget();
		}
		if (io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.mover(this.mob, 0) != null) {
			return;
		}
		LivingEntity hit = this.newAttacker(level);
		switch (this.phases.state()) {
			case HOME -> this.atHome(guard, hit);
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
		BlockPos home = this.mob.getHomePosition();
		double away = Math.sqrt(this.mob.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5));
		if (away > CampTuning.LEASH_RANGE && !this.homeTries.skipped(home, this.mob.level().getGameTime())) {
			this.go(State.WALKING_HOME, "lured " + (int) away + " blocks from home");
		}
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
	 * A hit vanilla's hurt-by won't answer: a surface member fights back, a floor guard holds its post. True when it
	 * went to fight.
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
		this.attacker = hit;
		this.go(State.FIGHTING_BACK, "hit by " + hit.getName().getString() + " from outside its home");
		return true;
	}

	// transitions

	private void go(State next, String reason) {
		State from = this.phases.state();
		this.phases.go(next, reason);
		if (this.phases.state() != from) {
			this.entered(next);
		}
	}

	private void entered(State state) {
		switch (state) {
			case WALKING_HOME -> {
				this.attacker = null;
				this.best = Double.MAX_VALUE;
				this.repath = 0;
				this.homeTries.succeed();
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
	}

	private void clearTarget() {
		this.mob.setTarget(null);
		this.mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
	}
}
