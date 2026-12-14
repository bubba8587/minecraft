// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.herding;

import java.util.EnumSet;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.WeakHashMap;

import io.github.bubba8587.bubbas_totems_artifacts.mixin.MobAccessor;
import io.github.bubba8587.bubbas_totems_artifacts.shared.ai.Phases;
import io.github.bubba8587.bubbas_totems_artifacts.shared.ai.Travel;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import io.github.bubba8587.bubbas_totems_artifacts.warding.WardFleeGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A whistled mount's mind: heed, come, then vanilla again (specs/totems-artifacts/herding.md). */
public final class WhistleMind {
	public enum State {
		IDLE, HEED, COME
	}

	private static final Map<Mob, WhistleMind> MINDS = new WeakHashMap<>();

	private final Mob mob;
	private final Phases<State> phases;
	private final Travel<String> travel = new Travel<>(TotemsTuning.WHISTLE_TRIES, TotemsTuning.WHISTLE_COME_TICKS, TotemsTuning.WHISTLE_RETRY_PAUSE);
	private @Nullable ServerPlayer player;
	private boolean teleported;
	private long repathAt;
	private long meetCheckAt;
	/** A swimmer whose player is out of the water meets them at this water block near them. */
	private @Nullable BlockPos meetAt;

	private WhistleMind(Mob mob) {
		this.mob = mob;
		this.phases = Phases.of("whistled mount", State.class)
				.random(new SplittableRandom(mob.getRandom().nextLong()))
				.openEnded(State.IDLE, "not whistled: vanilla moves it")
				.beat(State.HEED, TotemsTuning.WHISTLE_HEED_TICKS)
				.then(State.HEED, TotemsTuning.WHISTLE_HEED_TICKS, State.COME)
				.limit(State.COME, TotemsTuning.WHISTLE_COME_TICKS, State.IDLE)
				.onEnter(State.HEED, r -> heed())
				.onEnter(State.COME, r -> travel.startNew())
				.onExit(State.COME, r -> letGo())
				.start(State.IDLE)
				.track(mob);
	}

	/** This mount's mind, made (and for a goal mount, its hold goal added) the first time. */
	public static WhistleMind of(Mob mob) {
		WhistleMind mind = MINDS.get(mob);
		if (mind == null) {
			mind = new WhistleMind(mob);
			MINDS.put(mob, mind);
			if (mob instanceof PathfinderMob walker && !WardFleeGoal.isBrainDriven(walker)) {
				((MobAccessor) mob).bta$goalSelector().addGoal(TotemsTuning.WHISTLE_GOAL_PRIORITY, new Hold(mind));
			}
		}
		return mind;
	}

	/** Whether this mount is answering a whistle (heeding or coming). */
	public static boolean answering(Mob mob) {
		WhistleMind mind = MINDS.get(mob);
		return mind != null && !mind.phases.is(State.IDLE);
	}

	/** The mind's state, for tests and traces. */
	public static State stateOf(Mob mob) {
		WhistleMind mind = MINDS.get(mob);
		return mind == null ? State.IDLE : mind.phases.state();
	}

	/** Whistled: heed, then come; a mount already answering this player keeps coming. */
	public void call(ServerPlayer caller, boolean cameByTeleport) {
		boolean same = caller == player && !phases.is(State.IDLE);
		player = caller;
		teleported = cameByTeleport;
		meetAt = null;
		meetCheckAt = 0;
		if (!same) {
			phases.go(State.HEED, "whistled");
		}
	}

	/** Every mind in this level, once per tick. */
	static void tickAll(ServerLevel level) {
		for (WhistleMind mind : MINDS.values().toArray(WhistleMind[]::new)) {
			if (mind.mob.level() == level && !mind.mob.isRemoved()) {
				mind.tick(level);
			}
		}
	}

	private void tick(ServerLevel level) {
		phases.tick();
		if (phases.is(State.IDLE)) {
			return;
		}
		String why = whyStop(level);
		if (why != null) {
			phases.go(State.IDLE, why);
			return;
		}
		mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
		if (phases.settling() || phases.is(State.HEED)) {
			return;
		}
		long now = level.getGameTime();
		if (HerdingWhistle.swimmer(mob) && now >= meetCheckAt) {
			meetCheckAt = now + TotemsTuning.WHISTLE_REPATH_TICKS;
			BlockPos meet = player.isInWater() ? null : HerdingWhistle.waterNear(level, player, mob);
			if (meet == null && !player.isInWater()) {
				phases.go(State.IDLE, "no water near the player");
				return;
			}
			if (!java.util.Objects.equals(meet, meetAt)) {
				meetAt = meet;
				travel.startNew();
				clearBrainWalk();
			}
		}
		double reach = TotemsTuning.WHISTLE_ARRIVE + mob.getBbWidth() * 0.5;
		if (mob.distanceToSqr(player) <= reach * reach
				|| meetAt != null && mob.distanceToSqr(Vec3.atCenterOf(meetAt)) <= TotemsTuning.WHISTLE_SHORE_ARRIVE * TotemsTuning.WHISTLE_SHORE_ARRIVE) {
			travel.arrived();
			phases.go(State.IDLE, "arrived");
			return;
		}
		if (WardFleeGoal.isBrainDriven(mob)) {
			brainCome(level);
		} else {
			goalCome(level);
		}
	}

	/** The re-checks every tick: the player, then the mount itself. */
	private @Nullable String whyStop(ServerLevel level) {
		if (player == null || player.isRemoved() || !player.isAlive() || player.level() != level) {
			return "player gone";
		}
		if (player.isSpectator()) {
			return "player is a spectator";
		}
		double range = TotemsTuning.WHISTLE_RANGE * 1.5;
		if (mob.distanceToSqr(player) > range * range) {
			return "player out of range";
		}
		if (mob.hurtTime > 0) {
			return "hurt";
		}
		if (mob.isLeashed() || mob.isVehicle() || mob.isPassenger()) {
			return "leashed or ridden";
		}
		if (mob instanceof TamableAnimal pet && pet.isOrderedToSit()) {
			return "told to sit";
		}
		return null;
	}

	private void goalCome(ServerLevel level) {
		long now = level.getGameTime();
		if (now >= repathAt && !mob.getNavigation().isDone()) {
			travel.restart();
		}
		if (now >= repathAt) {
			repathAt = now + TotemsTuning.WHISTLE_REPATH_TICKS;
		}
		Vec3 target = meetAt != null ? Vec3.atBottomCenterOf(meetAt) : player.position();
		Travel.Step step = travel.tick(mob, "player", target, speed(), now);
		if (step == Travel.Step.GAVE_UP) {
			cantGetThere(level);
		}
	}

	private void brainCome(ServerLevel level) {
		Brain<?> brain = mob.getBrain();
		if (mob instanceof Camel camel && camel.isCamelSitting()) {
			camel.standUp();
		}
		Long since = brain.getMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE).orElse(null);
		if (since != null && level.getGameTime() - since > TotemsTuning.WHISTLE_STALL_TICKS) {
			cantGetThere(level);
			return;
		}
		if (!brain.hasMemoryValue(MemoryModuleType.WALK_TARGET)) {
			float speed = (float) speed() * TotemsTuning.WHISTLE_BRAIN_SPEED_SCALE;
			brain.setMemory(MemoryModuleType.WALK_TARGET, meetAt != null
					? new WalkTarget(meetAt, speed, 1)
					: new WalkTarget(new EntityTracker(player, false), speed, 2));
		}
		brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true));
	}

	/** Can't walk there: once per whistle, jump to a spot behind the player and walk from there; otherwise give up. */
	private void cantGetThere(ServerLevel level) {
		if (!teleported && HerdingWhistle.teleportBehind(level, player, mob)) {
			teleported = true;
			travel.startNew();
			clearBrainWalk();
			return;
		}
		phases.go(State.IDLE, "can't get there");
	}

	private double speed() {
		return mob.distanceToSqr(player) > TotemsTuning.WHISTLE_TROT_WITHIN * TotemsTuning.WHISTLE_TROT_WITHIN
				? TotemsTuning.WHISTLE_RUN_SPEED : TotemsTuning.WHISTLE_TROT_SPEED;
	}

	/** The beat: stop, look up, call back. */
	private void heed() {
		mob.getNavigation().stop();
		mob.playAmbientSound();
	}

	/** However coming ends: stop walking and hand the mount back to vanilla. */
	private void letGo() {
		mob.getNavigation().stop();
		clearBrainWalk();
	}

	/** A brain mount's walk and look target and can't-reach memory, cleared (goal mounts have none). */
	private void clearBrainWalk() {
		Brain<?> brain = mob.getBrain();
		if (brain.checkMemory(MemoryModuleType.WALK_TARGET, net.minecraft.world.entity.ai.memory.MemoryStatus.REGISTERED)) {
			brain.eraseMemory(MemoryModuleType.WALK_TARGET);
			brain.eraseMemory(MemoryModuleType.LOOK_TARGET);
			brain.eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
		}
	}

	/** Holds MOVE and LOOK while the mount answers, so its wander, caravan and look goals wait; the mind steers. */
	static final class Hold extends Goal {
		private final WhistleMind mind;

		Hold(WhistleMind mind) {
			this.mind = mind;
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return !mind.phases.is(State.IDLE);
		}
	}
}
