// dte:A4
package io.github.bubba8587.shared.ai;

import java.util.random.RandomGenerator;

/** A scan on an interval with a per-mob random offset, so searches spread over ticks (specs/mob-behavior.md rule 2). */
public final class Every {
	private final int period;
	private final int offset;

	public Every(int period, RandomGenerator random) {
		this.period = Math.max(1, period);
		this.offset = random.nextInt(this.period);
	}

	/** True on one tick in every period, at this mob's own offset. */
	public boolean due(long tick) {
		return Math.floorMod(tick + offset, period) == 0;
	}
}
