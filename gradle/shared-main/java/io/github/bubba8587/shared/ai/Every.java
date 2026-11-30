// dte:A4
package io.github.bubba8587.shared.ai;

import java.util.random.RandomGenerator;

/**
 * A scan on an interval with a per-mob random start, so searches spread over ticks (specs/mob-behavior.md rule 2).
 * Fires once a full period has passed since it last fired, so it works however often it is asked (a goal's canUse
 * runs only every other tick).
 */
public final class Every {
	private final int period;
	private final int offset;
	private long next = Long.MIN_VALUE;

	public Every(int period, RandomGenerator random) {
		this.period = Math.max(1, period);
		this.offset = random.nextInt(this.period);
	}

	/** True at most once per period, the first time at this mob's own offset. */
	public boolean due(long tick) {
		if (next == Long.MIN_VALUE) {
			next = tick + offset;
		}
		if (tick < next) {
			return false;
		}
		next = Math.max(next + period, tick + 1);
		return true;
	}
}
