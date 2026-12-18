// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import io.github.bubba8587.bubbas_totems_artifacts.shared.ai.Phases;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** An Echo's mind (specs/totems-artifacts/echoes.md, "The mind"): what it senses each tick and where that leads. */
public final class EchoMind {
	public enum State {
		WAIT, STALK, SEEN, HIDDEN, REAPPEAR, ATTACK, FADE, GONE
	}

	/** What the mind asks its body to do. */
	public interface Body {
		/** Gone from sight: no body, no hits, a sound and a puff where it stood. */
		void vanish();

		/** Looks for a safe spot behind the carrier; on finding one, stands there, seen again, and returns true. */
		boolean reappearBehind();

		/** Starts to dissolve (or, if it is hidden, simply goes). */
		void dissolve();

		/** Leaves the world. */
		void remove();
	}

	/** One tick of what it senses (specs/totems-artifacts/echoes.md, "The mind"). */
	public record Senses(boolean carrierValid, boolean stared, boolean hurt, boolean inReach, boolean landedHit, boolean leaving) {
		public static Senses quiet() {
			return new Senses(true, false, false, false, false, false);
		}
	}

	private final Phases<State> phases;
	private final Body body;
	private final RandomGenerator random;
	private int moment;
	private int sinceContact;
	private int vanishes;
	private final boolean relentless;

	/** A hunting Echo (it starts by stalking), or with {@code waiting} the Finality Echo (it starts by waiting). */
	public EchoMind(Body body, RandomGenerator random, @Nullable Object trackAs, boolean waiting) {
		this.body = body;
		this.random = random;
		this.relentless = waiting;
		Phases<State> built = phases(random, waiting ? State.WAIT : State.STALK);
		this.phases = trackAs != null ? built.track(trackAs) : built;
	}

	private Phases<State> phases(RandomGenerator random, State start) {
		Phases.Builder<State> builder = Phases.of("echo", State.class);
		if (start == State.WAIT) {
			builder.openEnded(State.ATTACK, "the Finality Echo fights until slain or its carrier leaves; out of reach it steps back in behind them (far off, the level's check does)");
		} else {
			builder.limit(State.ATTACK, EchoTuning.ATTACK_MIN_TICKS, EchoTuning.ATTACK_MAX_TICKS, State.FADE);
		}
		return builder
				.random(random)
				.limit(State.WAIT, EchoTuning.WAIT_MAX_TICKS, State.ATTACK)
				.limit(State.STALK, EchoTuning.STALK_MIN_TICKS, EchoTuning.STALK_MAX_TICKS, State.SEEN)
				.then(State.SEEN, EchoTuning.SEEN_TICKS, State.HIDDEN)
				.beat(State.SEEN, EchoTuning.SEEN_TICKS)
				.cooldown(State.SEEN, EchoTuning.VANISH_COOLDOWN_MIN_TICKS, EchoTuning.VANISH_COOLDOWN_MAX_TICKS)
				.limit(State.HIDDEN, EchoTuning.HIDDEN_MAX_TICKS, State.FADE)
				.onEnter(State.HIDDEN, reason -> {
					this.vanishes++;
					this.moment = EchoTuning.HIDDEN_MOMENT_MIN_TICKS
							+ this.random.nextInt(EchoTuning.HIDDEN_MOMENT_MAX_TICKS - EchoTuning.HIDDEN_MOMENT_MIN_TICKS + 1);
					this.body.vanish();
				})
				.then(State.REAPPEAR, EchoTuning.REAPPEAR_TICKS, State.ATTACK)
				.beat(State.REAPPEAR, EchoTuning.REAPPEAR_TICKS)
				.beat(State.ATTACK, EchoTuning.ATTACK_BEAT)
				.onEnter(State.ATTACK, reason -> this.sinceContact = 0)
				.then(State.FADE, EchoTuning.FADE_TICKS, State.GONE)
				.beat(State.FADE, EchoTuning.FADE_TICKS)
				.onEnter(State.FADE, reason -> this.body.dissolve())
				.openEnded(State.GONE, "removed from the world on entry")
				.onEnter(State.GONE, reason -> this.body.remove())
				.start(start);
	}

	public State state() {
		return this.phases.state();
	}

	public boolean is(State state) {
		return this.phases.is(state);
	}

	public boolean settling() {
		return this.phases.settling();
	}

	public int ticksIn() {
		return this.phases.ticksIn();
	}

	public Phases<State> phases() {
		return this.phases;
	}

	/** Times it has vanished. */
	public int vanishes() {
		return this.vanishes;
	}

	/** Whether it is out of sight and out of reach (no body to see, hit or push). */
	public boolean hidden() {
		return this.phases.is(State.HIDDEN);
	}

	/** Once per mob tick, server side. */
	public void tick(Senses senses) {
		this.phases.tick();
		State state = this.phases.state();
		if (state == State.GONE || state == State.FADE) {
			return;
		}
		if (!senses.carrierValid()) {
			this.phases.go(State.FADE, "its carrier is gone");
			return;
		}
		switch (state) {
			case WAIT -> {
				if (senses.hurt()) {
					this.phases.go(State.ATTACK, "hit while waiting");
				} else if (senses.leaving()) {
					this.phases.go(State.ATTACK, "the carrier tried to leave");
				}
			}
			case STALK -> {
				if (senses.stared()) {
					this.phases.go(State.SEEN, "stared at");
				} else if (senses.hurt()) {
					this.phases.go(State.SEEN, "hit while stalking");
				} else if (senses.inReach()) {
					this.phases.go(State.ATTACK, "reached the carrier unseen");
				}
			}
			case HIDDEN -> {
				if (this.phases.ticksIn() >= this.moment && this.body.reappearBehind()) {
					this.phases.go(State.REAPPEAR, "behind the carrier");
				}
			}
			case REAPPEAR -> {
				if (senses.hurt()) {
					this.phases.go(State.ATTACK, "hit while reappearing");
				}
			}
			case ATTACK -> {
				this.sinceContact = senses.hurt() || senses.landedHit() ? 0 : this.sinceContact + 1;
				if (this.relentless) {
					// The Finality Echo never leaves the fight: out of reach, it steps back in behind its carrier
					if (this.sinceContact >= EchoTuning.NO_CONTACT_TICKS && !this.phases.settling() && this.body.reappearBehind()) {
						this.sinceContact = 0;
					}
				} else if (this.sinceContact >= EchoTuning.NO_CONTACT_TICKS) {
					if (this.vanishes >= EchoTuning.MAX_VANISHES) {
						this.phases.go(State.FADE, "can't reach the carrier, and has vanished enough");
					} else if (this.phases.go(State.SEEN, "can't reach the carrier")) {
						this.sinceContact = 0;
					}
				}
			}
			default -> {
			}
		}
	}

	/** The spots tried behind a player standing at {@code feet} facing {@code yaw}, best first (straight behind, near, level). */
	public static List<BlockPos> behind(Vec3 feet, float yaw) {
		return around(feet, yaw, EchoTuning.BEHIND_ANGLES);
	}

	/** The Finality Echo's spots: behind first, then round the carrier's sides to their front. */
	public static List<BlockPos> anywhereNear(Vec3 feet, float yaw) {
		List<BlockPos> spots = new ArrayList<>(behind(feet, yaw));
		for (BlockPos pos : around(feet, yaw, EchoTuning.FALLBACK_ANGLES)) {
			if (!spots.contains(pos)) {
				spots.add(pos);
			}
		}
		return spots;
	}

	private static List<BlockPos> around(Vec3 feet, float yaw, int[] angles) {
		List<BlockPos> spots = new ArrayList<>();
		for (int angle : angles) {
			double back = Math.toRadians(yaw + 180.0 + angle);
			for (double distance : EchoTuning.BEHIND_DISTANCES) {
				double x = feet.x - Math.sin(back) * distance;
				double z = feet.z + Math.cos(back) * distance;
				for (int dy : EchoTuning.BEHIND_HEIGHTS) {
					BlockPos pos = BlockPos.containing(x, feet.y + dy, z);
					if (!spots.contains(pos)) {
						spots.add(pos);
					}
				}
			}
		}
		return spots;
	}

	/** How far off its body (degrees) the carrier's look may be and still count as a stare, at {@code distance} blocks (vanilla's isLookingAtMe, distance-scaled). */
	public static double stareHalfAngleDegrees(double distance) {
		return Math.toDegrees(Math.acos(1.0 - EchoTuning.STARE_CONE / Math.max(distance, 1.0E-3)));
	}

	/** The Finality Echo back in a fight it was already in (it returns behind its carrier fighting). */
	public void resumeFight(String reason) {
		if (this.phases.is(State.WAIT)) {
			this.phases.go(State.ATTACK, reason);
		}
	}

	/** Banished at once: straight to fading. */
	public void fade(String reason) {
		if (!this.phases.is(State.FADE) && !this.phases.is(State.GONE)) {
			this.phases.go(State.FADE, reason);
		}
	}
}
