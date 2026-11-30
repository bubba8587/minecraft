// dte:C1,A4
package io.github.bubba8587.bubbas_reworked_mobs.enderman;

import java.util.EnumSet;
import java.util.Set;
import java.util.SplittableRandom;

import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Travel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/**
 * A caretaker enderman's mind (specs/endermen/minds.md): its job as a {@link Phases} state, the spot the job is at, and its
 * can't-get-there memory. Not saved: after a reload it starts IDLE and picks a job again (vanilla saves the carried block).
 */
public final class EndermanMind {
	public enum State {
		/** No job: vanilla wandering, a look for work every 1-1.5 s. */
		IDLE,
		/** Walk to {@link #target()} and take the block that doesn't belong there. */
		TAKE,
		/** Jump on the farmland at {@link #target()} until it is dirt again. */
		TRAMPLE,
		/** Carry its block to {@link #target()} and put it there (a cairn's missing block, or a hole its block fills). */
		DELIVER,
		/** A cairn block that can't go in yet: set it down on the ground at {@link #target()}, near its cairn. */
		SET_DOWN,
		/** Carrying a block with nowhere to put it: wanders, looks again each look round, then leaves with it. */
		HOLD,
		/** Stand in the ring around a complete cairn, staring at it (not work: eye contact still angers it). */
		VIGIL,
		/** Leaving with its block: teleports away, waits, then vanishes. */
		LEAVE,
		/** Vanished (removed on entering). */
		GONE,
		/** Staring at an item offered on a cairn's trade pad at {@link #target()} until the trade takes it. */
		TRADE
	}

	/** States the job goal runs (it holds the enderman's movement and gaze). */
	private static final Set<State> ACTING = EnumSet.of(State.TAKE, State.TRAMPLE, State.DELIVER, State.SET_DOWN, State.VIGIL, State.LEAVE, State.TRADE);
	/** Work (E4: eye contact doesn't anger it). */
	private static final Set<State> WORK = EnumSet.of(State.TAKE, State.TRAMPLE, State.DELIVER, State.SET_DOWN, State.LEAVE, State.TRADE);
	/** Jobs at a spot: running out of time gives the spot up. */
	private static final Set<State> AT_A_SPOT = EnumSet.of(State.TAKE, State.TRAMPLE, State.DELIVER, State.SET_DOWN, State.VIGIL);

	private final Enderman enderman;
	private final Phases<State> phases;
	private final Travel<BlockPos> travel = new Travel<>(EndermanTuning.JOB_TRIES, EndermanTuning.JOB_FORGET_TICKS, EndermanTuning.JOB_RETRY_TICKS);
	private @Nullable BlockPos target;
	/** Set while {@link #go} moves it, so an exit hook can tell a time limit from a decision. */
	private boolean deciding;

	public EndermanMind(Enderman enderman) {
		this.enderman = enderman;
		Phases.Builder<State> builder = Phases.of("enderman", State.class)
				.random(new SplittableRandom(enderman.getRandom().nextLong()))
				.openEnded(State.IDLE, "no job: vanilla wandering and a look for work every 1-1.5 s; a kept enderman holds its block here")
				.limit(State.TAKE, EndermanTuning.JOB_TIMEOUT, State.IDLE)
				.limit(State.TRAMPLE, EndermanTuning.JOB_TIMEOUT, State.IDLE)
				.limit(State.DELIVER, EndermanTuning.JOB_TIMEOUT, State.IDLE)
				.limit(State.SET_DOWN, EndermanTuning.JOB_TIMEOUT, State.IDLE)
				.then(State.HOLD, EndermanTuning.HOLD_TICKS, State.LEAVE)
				.then(State.VIGIL, EndermanTuning.VIGIL_TICKS, State.IDLE)
				.then(State.LEAVE, EndermanTuning.LEAVE_BEAT + EndermanTuning.LEAVE_MIN_TICKS,
						EndermanTuning.LEAVE_BEAT + EndermanTuning.LEAVE_MIN_TICKS + EndermanTuning.LEAVE_SPREAD_TICKS, State.GONE)
				.openEnded(State.GONE, "vanished: the enderman is removed as it enters")
				.limit(State.TRADE, EndermanTuning.TRADE_STARE_LIMIT, State.IDLE)
				.onEnter(State.GONE, reason -> vanish())
				.beat(State.IDLE, EndermanTuning.JOB_BEAT)
				.beat(State.LEAVE, EndermanTuning.LEAVE_BEAT);
		for (State job : AT_A_SPOT) {
			builder.beat(job, EndermanTuning.JOB_BEAT).onExit(job, this::leftJob);
		}
		this.phases = builder.start(State.IDLE).track(enderman);
	}

	public State state() {
		return phases.state();
	}

	public boolean is(State state) {
		return phases.is(state);
	}

	/** Where its job is (the block, the farmland, its place in the ring, the trade pad), or null. */
	public @Nullable BlockPos target() {
		return target;
	}

	public int ticksIn() {
		return phases.ticksIn();
	}

	/** True during a state's entry beat: it stands and looks, and doesn't act yet. */
	public boolean settling() {
		return phases.settling();
	}

	/** The job goal runs this state. */
	public boolean acting() {
		return ACTING.contains(phases.state());
	}

	/** E4: while repairing, building or trading it ignores eye contact. */
	public boolean busy() {
		return WORK.contains(phases.state());
	}

	Travel<BlockPos> travel() {
		return travel;
	}

	/** Whether it gave up on this spot recently. */
	public boolean skipped(BlockPos pos, long now) {
		return travel.skipped(pos, now);
	}

	/**
	 * Moves to {@code next} with its job at {@code at} (null for none; IDLE keeps the spot it left, to look back at during
	 * its beat). A new job in the same state passes through IDLE.
	 */
	public void go(State next, @Nullable BlockPos at, String reason) {
		deciding = true;
		if (phases.is(next) && next != State.IDLE && next != State.HOLD) {
			phases.go(State.IDLE, "next job");
		}
		target = at == null ? null : at.immutable();
		phases.go(next, reason);
		deciding = false;
		if (AT_A_SPOT.contains(next)) {
			travel.restart();
		}
	}

	/** The job is done: back to IDLE, its tries at the spot forgotten. */
	public void done(String reason) {
		travel.arrived();
		go(State.IDLE, target, reason);
	}

	/** Gives up on its spot (skipped for a while) and goes back to IDLE. */
	public void giveUp(ServerLevel level, String reason) {
		if (target != null) {
			travel.giveUp(target, level.getGameTime());
		}
		go(State.IDLE, target, reason);
	}

	/** A job ended on its time limit rather than by a decision: its spot is given up. */
	private void leftJob(String reason) {
		if (!deciding && target != null) {
			travel.giveUp(target, enderman.level().getGameTime());
		}
	}

	/** Once per mob tick: counts time, enforces the limits, and drops whatever it can't do now. */
	public void tick(ServerLevel level) {
		phases.tick();
		if (!phases.is(State.IDLE) && !phases.is(State.GONE)) {
			String why = cannot(level);
			if (why != null) {
				go(State.IDLE, target, why);
			}
		}
	}

	/** Why it can't keep at its job now (angry, riding, mob griefing off), or null. */
	@Nullable String cannot(ServerLevel level) {
		LivingEntity foe = enderman.getTarget();
		if (foe != null) {
			return "turned on " + foe.getName().getString();
		}
		if (enderman.isPassenger()) {
			return "riding";
		}
		if (!phases.is(State.TRADE) && !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return "mob griefing is off";
		}
		if (phases.is(State.TRADE) && target != null && EndermanWards.isWarded(level, target)) {
			return "its trade pad is warded";
		}
		return null;
	}

	/** Gone in a puff of portal particles, its block with it. */
	private void vanish() {
		if (enderman.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.PORTAL, enderman.getX(), enderman.getY() + enderman.getBbHeight() * 0.5, enderman.getZ(), 48,
					enderman.getBbWidth() * 0.5, enderman.getBbHeight() * 0.25, enderman.getBbWidth() * 0.5, 0.6);
			level.playSound(null, enderman.getX(), enderman.getY(), enderman.getZ(), SoundEvents.ENDERMAN_TELEPORT, enderman.getSoundSource(), 1.0F, 1.0F);
		}
		enderman.discard();
	}

	/** The mind of a reworked (overworld) enderman, or null for a vanilla one. */
	public static @Nullable EndermanMind of(Enderman enderman) {
		return enderman instanceof EndermanAccess access ? access.brm$enderMind() : null;
	}
}
