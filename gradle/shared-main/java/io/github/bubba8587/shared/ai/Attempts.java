// dte:A4
package io.github.bubba8587.shared.ai;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Can't-get-there memory: counts failed tries at a goal, and remembers targets given up on for a while, so a mind
 * gives up and picks something else instead of retrying every tick. specs/mob-behavior.md "Can't get there".
 */
public final class Attempts<K> {
	/** At most this many given-up targets are remembered; the soonest to expire goes first. */
	public static final int MAX_REMEMBERED = 32;

	private final int tries;
	private final int forgetTicks;
	private final Map<K, Long> givenUp = new HashMap<>();
	private int failures;

	/** Give up after this many failures in a row; a target given up on is skipped for forgetTicks. */
	public Attempts(int tries, int forgetTicks) {
		this.tries = tries;
		this.forgetTicks = forgetTicks;
	}

	/** Records a failure at target; true when the tries are used up (the target is then skipped for a while). */
	public boolean fail(K target, long now) {
		failures++;
		if (failures < tries) {
			return false;
		}
		failures = 0;
		if (target != null) {
			remember(target, now + forgetTicks);
		}
		return true;
	}

	/** Gives up on target at once (a time limit ran out): skipped for forgetTicks, the failure count reset. */
	public void giveUp(K target, long now) {
		failures = 0;
		if (target != null) {
			remember(target, now + forgetTicks);
		}
	}

	public void succeed() {
		failures = 0;
	}

	/** Whether this target was given up on recently. */
	public boolean skipped(K target, long now) {
		Iterator<Map.Entry<K, Long>> it = givenUp.entrySet().iterator();
		while (it.hasNext()) {
			if (it.next().getValue() <= now) {
				it.remove();
			}
		}
		return givenUp.containsKey(target);
	}

	public int failures() {
		return failures;
	}

	private void remember(K target, long until) {
		givenUp.put(target, until);
		if (givenUp.size() > MAX_REMEMBERED) {
			K soonest = null;
			long min = Long.MAX_VALUE;
			for (Map.Entry<K, Long> e : givenUp.entrySet()) {
				if (e.getValue() < min && !e.getKey().equals(target)) {
					min = e.getValue();
					soonest = e.getKey();
				}
			}
			givenUp.remove(soonest);
		}
	}
}
